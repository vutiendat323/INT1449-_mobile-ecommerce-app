"""Order business logic."""

from decimal import ROUND_HALF_UP, Decimal
from typing import List

from sqlalchemy import delete, insert, select
from sqlalchemy.ext.asyncio import AsyncSession

from app.core.constants import DELIVERY_FEE, TAX_RATE
from app.core.exceptions import BadRequestException, NotFoundException
from app.models.cart import CartItem
from app.models.order import Order, OrderItem
from app.models.product import Product
from app.models.review import Review
from app.repositories.address_repo import AddressRepository
from app.repositories.order_repo import OrderRepository
from app.schemas.order import OrderItemOut, OrderListItem, OrderOut, PlaceOrderRequest
from app.services import notification_service


async def place_order(
    db: AsyncSession, user_id: int, req: PlaceOrderRequest
) -> OrderOut:
    """Create a new order from the user's cart.

    Steps:
      1. Lock cart rows with SELECT FOR UPDATE (prevents double-order race).
      2. Load product prices in batch.
      3. Re-calculate total from DB product prices (never trust client).
      4. Resolve shipping address.
      5. Generate order number.
      6. Persist Order + OrderItems.
      7. Clear the cart (within same transaction).
      8. Return the full order.
    """
    # 1. Lock cart items to prevent concurrent order placement from same cart
    locked_result = await db.execute(
        select(CartItem)
        .where(CartItem.user_id == user_id)
        .with_for_update()
        .order_by(CartItem.created_at.desc())
    )
    cart_items = list(locked_result.scalars().all())

    if not cart_items:
        raise BadRequestException("Your cart is empty")

    # 2. Lock product rows to prevent concurrent stock depletion race condition.
    #    SELECT FOR UPDATE ensures no other transaction can modify these rows
    #    until we commit — prevents oversell when two users order simultaneously.
    product_ids = [item.product_id for item in cart_items if item.product_id]
    if not product_ids:
        # Every cart line lost its product (deleted → product_id SET NULL). Nothing
        # purchasable — reject rather than create a zero-priced phantom order.
        raise BadRequestException("Cart contains no purchasable products.")
    products_result = await db.execute(
        select(Product)
        .where(Product.id.in_(product_ids))
        .with_for_update()
    )
    product_map: dict[int, Product] = {p.id: p for p in products_result.scalars().all()}

    # 3. Validate stock — reject the whole order if any item is missing/unavailable/out of stock.
    #    A missing product must NOT be silently skipped: that would add a free,
    #    zero-priced line and leave inventory untouched.
    for item in cart_items:
        product = product_map.get(item.product_id)
        if product is None:
            raise BadRequestException(
                "A product in your cart is no longer available."
            )
        if not product.is_available:
            raise BadRequestException(
                f"'{product.title}' is no longer available."
            )
        if product.stock_quantity < item.quantity:
            available = product.stock_quantity
            raise BadRequestException(
                f"Not enough stock for '{product.title}'. "
                f"Requested: {item.quantity}, available: {available}."
            )

    # 4. Server-side total calculation — never trust client values.
    #    Computed with Decimal (money), then quantized to 2 dp. The breakdown
    #    (subtotal + flat delivery fee + percentage tax) MUST match the mobile
    #    client's CartViewModel so the amount shown == the amount charged/stored.
    subtotal = sum(
        (product_map[item.product_id].price * item.quantity for item in cart_items),
        Decimal("0"),
    )
    delivery_fee = DELIVERY_FEE if subtotal > 0 else Decimal("0")
    tax = subtotal * TAX_RATE
    total_price = (subtotal + delivery_fee + tax).quantize(
        Decimal("0.01"), rounding=ROUND_HALF_UP
    )

    # 4. Resolve shipping address
    shipping_address: dict

    if req.address_id is not None:
        addr_repo = AddressRepository(db)
        address = await addr_repo.get_user_address(user_id, req.address_id)
        if address is None:
            raise NotFoundException(
                f"Address {req.address_id} not found"
            )
        shipping_address = {
            "address_title": address.address_title,
            "full_name": address.full_name,
            "street": address.street,
            "city": address.city,
            "country": address.country,
            "phone": address.phone,
            "postcode": address.postcode,
        }
    elif req.shipping_address is not None:
        # ShippingAddressIn is now a Pydantic model — serialize to plain dict for JSON storage
        shipping_address = req.shipping_address.model_dump()
    else:
        addr_repo = AddressRepository(db)
        default_addr = await addr_repo.get_default(user_id)
        if default_addr is None:
            raise BadRequestException(
                "Shipping address required. Provide address_id, shipping_address, or set a default address."
            )
        shipping_address = {
            "address_title": default_addr.address_title,
            "full_name": default_addr.full_name,
            "street": default_addr.street,
            "city": default_addr.city,
            "country": default_addr.country,
            "phone": default_addr.phone,
            "postcode": default_addr.postcode,
        }

    # 5. Generate order number
    order_repo = OrderRepository(db)
    order_number = order_repo.generate_order_number()

    # 6. Create Order record
    # COD: payment collected when delivered → status starts as "Pending"
    order = await order_repo.create(
        {
            "user_id": user_id,
            "order_number": order_number,
            "status": "Ordered",
            "payment_method": req.payment_method,
            "payment_status": "Pending",
            "total_price": total_price,
            "shipping_address": shipping_address,
        }
    )

    # 7. Create OrderItem records with price snapshot
    for item in cart_items:
        await db.execute(
            insert(OrderItem).values(
                order_id=order.id,
                product_id=item.product_id,
                size=item.size,
                color=item.color,
                quantity=item.quantity,
                unit_price=product_map[item.product_id].price,
            )
        )
    await db.flush()

    # 8. Decrement stock — atomic within this transaction, protected by the FOR UPDATE lock above
    for item in cart_items:
        product_map[item.product_id].stock_quantity -= item.quantity

    # 9. Clear cart (still within the same transaction — locked rows deleted atomically)
    await db.execute(delete(CartItem).where(CartItem.user_id == user_id))

    # 10. Push order-placed notification (same transaction, committed below)
    await notification_service.push_order_notification(db, user_id, order_number, "Ordered")

    # 10. Return full order (reload with items)
    full_order = await order_repo.get_user_order(user_id, order.id)
    if full_order is None:
        raise BadRequestException("Failed to retrieve created order")

    return OrderOut.model_validate(full_order)


async def get_orders(db: AsyncSession, user_id: int) -> List[OrderListItem]:
    """Return all orders for the user, newest first, with per-item my_rating."""
    repo = OrderRepository(db)
    orders = await repo.get_user_orders(user_id)

    # Batch-fetch all reviews by this user — keyed by (order_id, product_id)
    review_rows = await db.execute(
        select(Review.order_id, Review.product_id, Review.rating)
        .where(Review.user_id == user_id)
    )
    review_map: dict[tuple[int, int], float] = {
        (r.order_id, r.product_id): float(r.rating) for r in review_rows.all()
    }

    result: list[OrderListItem] = []
    for order in orders:
        items_out: list[OrderItemOut] = []
        for item in order.items:
            item_out = OrderItemOut.model_validate(item)
            if item.product_id is not None:
                item_out = item_out.model_copy(
                    update={"my_rating": review_map.get((order.id, item.product_id))}
                )
            items_out.append(item_out)
        order_out = OrderListItem.model_validate(order)
        order_out = order_out.model_copy(update={"items": items_out})
        result.append(order_out)
    return result


async def get_order(
    db: AsyncSession, user_id: int, order_id: int
) -> OrderOut:
    """Return a specific order; verifies ownership and raises 404 if not found."""
    repo = OrderRepository(db)
    order = await repo.get_user_order(user_id, order_id)
    if order is None:
        raise NotFoundException(f"Order {order_id} not found")
    return OrderOut.model_validate(order)


async def restock_order_items(db: AsyncSession, order_id: int) -> None:
    """Return reserved stock to products when an order is cancelled.

    Mirrors the stock decrement in place_order(). Locks product rows
    FOR UPDATE to stay safe under concurrent stock changes. Called from BOTH
    cancel paths (user cancel_order + admin status update). Restock happens
    exactly once because VALID_TRANSITIONS forbids re-cancelling an order.
    """
    items_result = await db.execute(
        select(OrderItem).where(OrderItem.order_id == order_id)
    )
    items = list(items_result.scalars().all())
    product_ids = [it.product_id for it in items if it.product_id]
    if not product_ids:
        return
    products_result = await db.execute(
        select(Product).where(Product.id.in_(product_ids)).with_for_update()
    )
    product_map: dict[int, Product] = {p.id: p for p in products_result.scalars().all()}
    for it in items:
        if it.product_id in product_map:
            product_map[it.product_id].stock_quantity += it.quantity


async def cancel_order(
    db: AsyncSession, user_id: int, order_id: int
) -> OrderOut:
    """Cancel an order that belongs to the user.

    Only orders with status Ordered or Confirmed can be cancelled.
    Shipped / Delivered / Cancelled orders are rejected.
    """
    repo = OrderRepository(db)
    order = await repo.get_user_order(user_id, order_id)
    if order is None:
        raise NotFoundException(f"Order {order_id} not found")

    # Lock the order row FOR UPDATE and re-read its status inside the lock so two
    # concurrent cancels (e.g. user tap + admin status change) cannot both pass
    # the guard and restock inventory twice.
    locked = await db.execute(
        select(Order.status).where(Order.id == order_id).with_for_update()
    )
    current_status = locked.scalar_one_or_none()

    cancellable = {"Ordered", "Confirmed"}
    if current_status not in cancellable:
        raise BadRequestException(
            f"Cannot cancel an order with status '{current_status}'. "
            f"Only {', '.join(sorted(cancellable))} orders can be cancelled."
        )

    order.status = "Cancelled"
    # Return reserved stock to inventory (symmetric with the decrement in place_order)
    await restock_order_items(db, order.id)
    await notification_service.push_order_notification(
        db, user_id, order.order_number, "Cancelled"
    )
    await db.commit()
    await db.refresh(order)
    return OrderOut.model_validate(order)
