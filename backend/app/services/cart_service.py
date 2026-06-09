"""Cart business logic."""

from typing import List

from sqlalchemy.ext.asyncio import AsyncSession

from app.core.exceptions import BadRequestException, NotFoundException
from app.repositories.cart_repo import CartRepository
from app.repositories.product_repo import ProductRepository
from app.schemas.cart import AddToCartRequest, CartItemOut, UpdateCartRequest


async def get_cart(db: AsyncSession, user_id: int) -> List[CartItemOut]:
    """Return the user's cart items with product details."""
    repo = CartRepository(db)
    items = await repo.get_user_cart(user_id)
    return [CartItemOut.model_validate(item) for item in items]


async def add_to_cart(
    db: AsyncSession, user_id: int, req: AddToCartRequest
) -> CartItemOut:
    """Add a product to the cart or increment quantity if already present.

    Validates product existence and availability. Caps quantity at 99.
    """
    # 1. Verify product exists and is available
    prod_repo = ProductRepository(db)
    product = await prod_repo.get_with_details(req.product_id)
    if product is None:
        raise NotFoundException(f"Product {req.product_id} not found")
    if not product.is_available:
        raise BadRequestException("Product is not available")

    # 2. Validate size against the product's available sizes (if product has sizes)
    if product.sizes:
        valid_sizes = {s.size for s in product.sizes}
        if not req.size or req.size not in valid_sizes:
            raise BadRequestException(
                f"Invalid size '{req.size}'. Available: {', '.join(sorted(valid_sizes))}"
            )

    # 3. Validate color against the product's available colors (if product has colors)
    if product.colors:
        valid_colors = {c.hex_color for c in product.colors}
        if not req.color or req.color not in valid_colors:
            raise BadRequestException(
                f"Invalid color '{req.color}'. "
                f"Available: {', '.join(sorted(valid_colors))}"
            )

    cart_repo = CartRepository(db)

    # 2. Check if same combo already in cart
    existing = await cart_repo.get_item(
        user_id, req.product_id, req.size, req.color
    )

    # 3. Stock check — desired total (already-in-cart + requested) must fit available stock
    current_in_cart = existing.quantity if existing is not None else 0
    if current_in_cart + req.quantity > product.stock_quantity:
        raise BadRequestException(
            f"Not enough stock for '{product.title}'. "
            f"Requested: {current_in_cart + req.quantity}, available: {product.stock_quantity}."
        )

    if existing is not None:
        new_qty = min(existing.quantity + req.quantity, 99)
        await cart_repo.update(existing, {"quantity": new_qty})
        # Reload with product details
        item = await cart_repo.get_user_cart_item(user_id, existing.id)
    else:
        item = await cart_repo.create(
            {
                "user_id": user_id,
                "product_id": req.product_id,
                "size": req.size,
                "color": req.color,
                "quantity": req.quantity,
            }
        )
        # Reload with product details
        item = await cart_repo.get_user_cart_item(user_id, item.id)

    if item is None:
        raise BadRequestException("Failed to retrieve cart item after creation")

    return CartItemOut.model_validate(item)


async def update_cart_item(
    db: AsyncSession, user_id: int, item_id: int, req: UpdateCartRequest
) -> CartItemOut:
    """Update the quantity of a cart item; verifies ownership."""
    repo = CartRepository(db)
    item = await repo.get_user_cart_item(user_id, item_id)
    if item is None:
        raise NotFoundException(f"Cart item {item_id} not found")

    # Stock check — requested quantity must not exceed available stock
    if item.product is not None and req.quantity > item.product.stock_quantity:
        raise BadRequestException(
            f"Not enough stock for '{item.product.title}'. "
            f"Requested: {req.quantity}, available: {item.product.stock_quantity}."
        )

    await repo.update(item, {"quantity": req.quantity})
    # Reload to get fresh data with relationships
    item = await repo.get_user_cart_item(user_id, item_id)
    if item is None:
        raise NotFoundException(f"Cart item {item_id} not found")

    return CartItemOut.model_validate(item)


async def remove_cart_item(
    db: AsyncSession, user_id: int, item_id: int
) -> None:
    """Remove a single cart item; verifies ownership."""
    repo = CartRepository(db)
    item = await repo.get_user_cart_item(user_id, item_id)
    if item is None:
        raise NotFoundException(f"Cart item {item_id} not found")
    await repo.delete(item)


async def clear_cart(db: AsyncSession, user_id: int) -> None:
    """Delete all cart items for the user."""
    repo = CartRepository(db)
    await repo.clear_user_cart(user_id)


async def get_cart_count(db: AsyncSession, user_id: int) -> int:
    """Return the number of distinct items in the user's cart."""
    repo = CartRepository(db)
    return await repo.count(user_id)
