"""Admin-only endpoints for the Kutuku Dashboard.

All routes require authentication AND admin role: the `require_admin`
dependency enforces `current_user.is_admin`.
"""

from typing import Any, Dict, List, Optional

from fastapi import APIRouter, Depends, Query, status
from pydantic import BaseModel, ConfigDict, Field
from sqlalchemy import func, select, update
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy.orm import selectinload

from app.api.deps import get_current_user
from app.core.constants import VALID_TRANSITIONS, OrderStatus
from app.core.exceptions import BadRequestException, ConflictException, ForbiddenException, NotFoundException
from app.db.session import get_db
from app.models.category import Category
from app.models.order import Order, OrderItem
from app.models.product import Product, ProductColor, ProductImage, ProductSize
from app.models.review import Review
from app.models.user import User
from app.services import notification_service, order_service
from app.schemas.product import CategoryOut, ProductDetail, ProductListItem
from app.schemas.review import AdminReviewOut

router = APIRouter(prefix="/admin", tags=["admin"])


# ---------------------------------------------------------------------------
# Auth dependency stub — replace with real role check later
# ---------------------------------------------------------------------------

async def require_admin(current_user: User = Depends(get_current_user)) -> User:
    if not current_user.is_admin:
        raise ForbiddenException("Admin access required")
    return current_user


# ---------------------------------------------------------------------------
# Schemas
# ---------------------------------------------------------------------------

class ProductCreateRequest(BaseModel):
    title: str = Field(..., min_length=1, max_length=255)
    description: Optional[str] = Field(default=None, max_length=2000)
    seller: Optional[str] = Field(default=None, max_length=255)
    price: float = Field(..., gt=0)
    old_price: Optional[float] = Field(default=None, gt=0)
    category_id: int
    rating: float = Field(default=0.0, ge=0, le=5)
    review_count: int = Field(default=0, ge=0)
    stock_quantity: int = Field(default=0, ge=0)
    is_available: bool = True
    is_featured: bool = False
    image_urls: List[str] = []
    sizes: List[str] = []
    colors: List[str] = []


class ProductUpdateRequest(BaseModel):
    title: Optional[str] = Field(default=None, min_length=1, max_length=255)
    description: Optional[str] = Field(default=None, max_length=2000)
    seller: Optional[str] = Field(default=None, max_length=255)
    price: Optional[float] = None
    old_price: Optional[float] = None
    category_id: Optional[int] = None
    rating: Optional[float] = None
    review_count: Optional[int] = None
    stock_quantity: Optional[int] = Field(default=None, ge=0)
    is_available: Optional[bool] = None
    is_featured: Optional[bool] = None
    image_urls: Optional[List[str]] = None
    sizes: Optional[List[str]] = None
    colors: Optional[List[str]] = None


class CategoryCreateRequest(BaseModel):
    name: str
    icon_url: Optional[str] = None
    image_url: Optional[str] = None


class CategoryUpdateRequest(BaseModel):
    name: Optional[str] = None
    icon_url: Optional[str] = None
    image_url: Optional[str] = None


class OrderStatusUpdateRequest(BaseModel):
    status: str  # Ordered | Confirmed | Shipped | Delivered | Cancelled


class AdminOrderItem(BaseModel):
    id: int
    product_id: Optional[int] = None
    size: str
    color: str
    quantity: int
    unit_price: float
    product: Optional[ProductListItem] = None

    model_config = ConfigDict(from_attributes=True)


class AdminOrderOut(BaseModel):
    id: int
    order_number: str
    status: str
    payment_method: str = "COD"
    payment_status: str = "Pending"
    total_price: float
    shipping_address: Dict[str, Any]
    created_at: Any
    updated_at: Optional[Any] = None
    user_id: int
    user_email: Optional[str] = None
    user_name: Optional[str] = None
    items: List[AdminOrderItem] = []

    model_config = ConfigDict(from_attributes=True)


class AdminUserOut(BaseModel):
    id: int
    username: str
    email: str
    full_name: Optional[str] = None
    phone: Optional[str] = None
    avatar_url: Optional[str] = None
    is_active: bool
    created_at: Any
    order_count: int = 0
    total_spent: float = 0.0

    model_config = ConfigDict(from_attributes=True)


class DashboardStats(BaseModel):
    total_revenue: float
    total_orders: int
    total_products: int
    total_users: int
    pending_orders: int
    recent_orders: List[AdminOrderOut] = []
    revenue_by_month: List[Dict[str, Any]] = []
    orders_by_status: Dict[str, int] = {}


# ---------------------------------------------------------------------------
# Dashboard Stats
# ---------------------------------------------------------------------------

@router.get("/stats", response_model=DashboardStats, summary="Dashboard statistics")
async def get_dashboard_stats(
    db: AsyncSession = Depends(get_db),
    _admin: User = Depends(require_admin),
) -> DashboardStats:
    total_revenue_row = await db.execute(
        select(func.coalesce(func.sum(Order.total_price), 0))
    )
    total_revenue = float(total_revenue_row.scalar_one())

    total_orders_row = await db.execute(select(func.count(Order.id)))
    total_orders = total_orders_row.scalar_one()

    total_products_row = await db.execute(select(func.count(Product.id)))
    total_products = total_products_row.scalar_one()

    total_users_row = await db.execute(select(func.count(User.id)))
    total_users = total_users_row.scalar_one()

    pending_row = await db.execute(
        select(func.count(Order.id)).where(Order.status == "Ordered")
    )
    pending_orders = pending_row.scalar_one()

    recent_result = await db.execute(
        select(Order)
        .options(
            selectinload(Order.items).selectinload(OrderItem.product).selectinload(Product.images),
            selectinload(Order.user),
        )
        .order_by(Order.created_at.desc())
        .limit(10)
    )
    recent_orders_orm = list(recent_result.scalars().all())
    recent_orders = []
    for o in recent_orders_orm:
        items = [AdminOrderItem.model_validate(i) for i in o.items]
        recent_orders.append(AdminOrderOut(
            id=o.id,
            order_number=o.order_number,
            status=o.status,
            total_price=float(o.total_price),
            shipping_address=o.shipping_address,
            created_at=o.created_at,
            updated_at=o.updated_at,
            user_id=o.user_id,
            user_email=o.user.email if o.user else None,
            user_name=o.user.full_name or o.user.username if o.user else None,
            items=items,
        ))

    status_result = await db.execute(
        select(Order.status, func.count(Order.id)).group_by(Order.status)
    )
    orders_by_status = {row[0]: row[1] for row in status_result.all()}

    revenue_result = await db.execute(
        select(
            func.date_format(Order.created_at, "%Y-%m").label("month"),
            func.sum(Order.total_price).label("revenue"),
            func.count(Order.id).label("orders"),
        )
        .group_by(func.date_format(Order.created_at, "%Y-%m"))
        .order_by(func.date_format(Order.created_at, "%Y-%m"))
        .limit(12)
    )
    revenue_by_month = [
        {"month": row[0], "revenue": float(row[1] or 0), "orders": row[2]}
        for row in revenue_result.all()
    ]

    return DashboardStats(
        total_revenue=total_revenue,
        total_orders=total_orders,
        total_products=total_products,
        total_users=total_users,
        pending_orders=pending_orders,
        recent_orders=recent_orders,
        revenue_by_month=revenue_by_month,
        orders_by_status=orders_by_status,
    )


# ---------------------------------------------------------------------------
# Product Management
# ---------------------------------------------------------------------------

@router.get("/products", response_model=Dict, summary="List all products (admin)")
async def admin_list_products(
    q: str = Query("", description="Search query"),
    category_id: Optional[int] = Query(None),
    is_featured: Optional[bool] = Query(None),
    is_available: Optional[bool] = Query(None),
    page: int = Query(1, ge=1),
    limit: int = Query(20, ge=1, le=100),
    db: AsyncSession = Depends(get_db),
    _admin: User = Depends(require_admin),
) -> Dict:
    query = select(Product).options(
        selectinload(Product.images),
        selectinload(Product.sizes),
        selectinload(Product.colors),
    )
    if q:
        query = query.where(Product.title.ilike(f"%{q}%"))
    if category_id is not None:
        query = query.where(Product.category_id == category_id)
    if is_featured is not None:
        query = query.where(Product.is_featured == is_featured)
    if is_available is not None:
        query = query.where(Product.is_available == is_available)

    count_result = await db.execute(select(func.count()).select_from(query.subquery()))
    total = count_result.scalar_one()

    query = query.order_by(Product.created_at.desc())
    query = query.offset((page - 1) * limit).limit(limit)
    result = await db.execute(query)
    products = list(result.scalars().all())

    return {
        "items": [ProductDetail.model_validate(p) for p in products],
        "total": total,
        "page": page,
        "limit": limit,
    }


@router.post(
    "/products",
    response_model=ProductDetail,
    status_code=status.HTTP_201_CREATED,
    summary="Create a new product",
)
async def admin_create_product(
    req: ProductCreateRequest,
    db: AsyncSession = Depends(get_db),
    _admin: User = Depends(require_admin),
) -> ProductDetail:
    product = Product(
        title=req.title,
        description=req.description,
        seller=req.seller,
        price=req.price,
        old_price=req.old_price,
        category_id=req.category_id,
        rating=req.rating,
        review_count=req.review_count,
        stock_quantity=req.stock_quantity,
        is_available=req.is_available,
        is_featured=req.is_featured,
    )
    db.add(product)
    await db.flush()

    for i, url in enumerate(req.image_urls):
        db.add(ProductImage(product_id=product.id, url=url, position=i))

    for size_str in req.sizes:
        db.add(ProductSize(product_id=product.id, size=size_str))

    for color_hex in req.colors:
        db.add(ProductColor(product_id=product.id, hex_color=color_hex))

    await db.commit()

    result = await db.execute(
        select(Product)
        .where(Product.id == product.id)
        .options(
            selectinload(Product.images),
            selectinload(Product.sizes),
            selectinload(Product.colors),
        )
    )
    return ProductDetail.model_validate(result.scalars().first())


@router.put(
    "/products/{product_id}",
    response_model=ProductDetail,
    summary="Update a product",
)
async def admin_update_product(
    product_id: int,
    req: ProductUpdateRequest,
    db: AsyncSession = Depends(get_db),
    _admin: User = Depends(require_admin),
) -> ProductDetail:
    result = await db.execute(
        select(Product)
        .where(Product.id == product_id)
        .options(
            selectinload(Product.images),
            selectinload(Product.sizes),
            selectinload(Product.colors),
        )
    )
    product = result.scalars().first()
    if product is None:
        raise NotFoundException(f"Product {product_id} not found")

    for field in ["title", "description", "seller", "price", "old_price",
                  "category_id", "rating", "review_count", "stock_quantity",
                  "is_available", "is_featured"]:
        val = getattr(req, field)
        if val is not None:
            setattr(product, field, val)

    if req.image_urls is not None:
        for img in product.images:
            await db.delete(img)
        await db.flush()
        for i, url in enumerate(req.image_urls):
            db.add(ProductImage(product_id=product.id, url=url, position=i))

    if req.sizes is not None:
        for s in product.sizes:
            await db.delete(s)
        await db.flush()
        for size_str in req.sizes:
            db.add(ProductSize(product_id=product.id, size=size_str))

    if req.colors is not None:
        for c in product.colors:
            await db.delete(c)
        await db.flush()
        for color_hex in req.colors:
            db.add(ProductColor(product_id=product.id, hex_color=color_hex))

    await db.commit()

    result2 = await db.execute(
        select(Product)
        .where(Product.id == product_id)
        .options(
            selectinload(Product.images),
            selectinload(Product.sizes),
            selectinload(Product.colors),
        )
    )
    return ProductDetail.model_validate(result2.scalars().first())


@router.delete(
    "/products/{product_id}",
    status_code=status.HTTP_204_NO_CONTENT,
    summary="Delete a product",
)
async def admin_delete_product(
    product_id: int,
    db: AsyncSession = Depends(get_db),
    _admin: User = Depends(require_admin),
) -> None:
    result = await db.execute(select(Product).where(Product.id == product_id))
    product = result.scalars().first()
    if product is None:
        raise NotFoundException(f"Product {product_id} not found")
    await db.delete(product)
    await db.commit()


# ---------------------------------------------------------------------------
# Category Management
# ---------------------------------------------------------------------------

@router.post(
    "/categories",
    response_model=CategoryOut,
    status_code=status.HTTP_201_CREATED,
    summary="Create a new category",
)
async def admin_create_category(
    req: CategoryCreateRequest,
    db: AsyncSession = Depends(get_db),
    _admin: User = Depends(require_admin),
) -> CategoryOut:
    existing = await db.execute(select(Category).where(Category.name == req.name))
    if existing.scalars().first():
        raise ConflictException(f"Category '{req.name}' already exists")

    category = Category(name=req.name, icon_url=req.icon_url, image_url=req.image_url)
    db.add(category)
    await db.commit()
    await db.refresh(category)
    out = CategoryOut.model_validate(category)
    out.product_count = 0
    return out


@router.put(
    "/categories/{category_id}",
    response_model=CategoryOut,
    summary="Update a category",
)
async def admin_update_category(
    category_id: int,
    req: CategoryUpdateRequest,
    db: AsyncSession = Depends(get_db),
    _admin: User = Depends(require_admin),
) -> CategoryOut:
    result = await db.execute(select(Category).where(Category.id == category_id))
    category = result.scalars().first()
    if category is None:
        raise NotFoundException(f"Category {category_id} not found")

    if req.name is not None:
        category.name = req.name
    if req.icon_url is not None:
        category.icon_url = req.icon_url
    if req.image_url is not None:
        category.image_url = req.image_url

    await db.commit()
    await db.refresh(category)

    count_result = await db.execute(
        select(func.count(Product.id)).where(Product.category_id == category_id)
    )
    count = count_result.scalar_one()
    out = CategoryOut.model_validate(category)
    out.product_count = count
    return out


@router.delete(
    "/categories/{category_id}",
    status_code=status.HTTP_204_NO_CONTENT,
    summary="Delete a category",
)
async def admin_delete_category(
    category_id: int,
    db: AsyncSession = Depends(get_db),
    _admin: User = Depends(require_admin),
) -> None:
    result = await db.execute(select(Category).where(Category.id == category_id))
    category = result.scalars().first()
    if category is None:
        raise NotFoundException(f"Category {category_id} not found")
    await db.delete(category)
    await db.commit()


# ---------------------------------------------------------------------------
# Order Management
# ---------------------------------------------------------------------------

@router.get("/orders", response_model=Dict, summary="List all orders (admin)")
async def admin_list_orders(
    status_filter: Optional[str] = Query(None, alias="status"),
    page: int = Query(1, ge=1),
    limit: int = Query(20, ge=1, le=100),
    db: AsyncSession = Depends(get_db),
    _admin: User = Depends(require_admin),
) -> Dict:
    query = (
        select(Order)
        .options(
            selectinload(Order.items).selectinload(OrderItem.product).selectinload(Product.images),
            selectinload(Order.user),
        )
    )
    if status_filter:
        query = query.where(Order.status == status_filter)

    count_result = await db.execute(select(func.count()).select_from(query.subquery()))
    total = count_result.scalar_one()

    query = query.order_by(Order.created_at.desc())
    query = query.offset((page - 1) * limit).limit(limit)
    result = await db.execute(query)
    orders = list(result.scalars().all())

    orders_out = []
    for o in orders:
        items = [AdminOrderItem.model_validate(i) for i in o.items]
        orders_out.append(AdminOrderOut(
            id=o.id,
            order_number=o.order_number,
            status=o.status,
            payment_method=o.payment_method,
            payment_status=o.payment_status,
            total_price=float(o.total_price),
            shipping_address=o.shipping_address,
            created_at=o.created_at,
            updated_at=o.updated_at,
            user_id=o.user_id,
            user_email=o.user.email if o.user else None,
            user_name=o.user.full_name or o.user.username if o.user else None,
            items=items,
        ))

    return {"items": orders_out, "total": total, "page": page, "limit": limit}


@router.patch(
    "/orders/{order_id}/status",
    response_model=AdminOrderOut,
    summary="Update order status",
)
async def admin_update_order_status(
    order_id: int,
    req: OrderStatusUpdateRequest,
    db: AsyncSession = Depends(get_db),
    _admin: User = Depends(require_admin),
) -> AdminOrderOut:
    try:
        new_status = OrderStatus(req.status)
    except ValueError:
        valid = ", ".join(s.value for s in OrderStatus)
        raise BadRequestException(f"Invalid status. Must be one of: {valid}")

    result = await db.execute(
        select(Order)
        .where(Order.id == order_id)
        .options(
            selectinload(Order.items).selectinload(OrderItem.product).selectinload(Product.images),
            selectinload(Order.user),
        )
        # Lock the order row so a concurrent user-cancel can't also restock.
        .with_for_update(of=Order)
    )
    order = result.scalars().first()
    if order is None:
        raise NotFoundException(f"Order {order_id} not found")

    allowed = VALID_TRANSITIONS.get(order.status, [])
    if new_status not in allowed:
        raise BadRequestException(
            f"Cannot transition from '{order.status}' to '{new_status}'. "
            f"Allowed: {[s for s in allowed] or 'none'}"
        )

    order.status = new_status.value
    # COD: when order is marked Delivered → payment is collected → mark as Paid
    if new_status.value == "Delivered" and order.payment_method == "COD":
        order.payment_status = "Paid"
    # Cancelling returns reserved stock to inventory (same helper as user cancel path)
    if new_status == OrderStatus.CANCELLED:
        await order_service.restock_order_items(db, order.id)
    # Push notification to the customer about their order status change
    await notification_service.push_order_notification(
        db, order.user_id, order.order_number, new_status.value
    )
    await db.commit()
    await db.refresh(order)

    items = [AdminOrderItem.model_validate(i) for i in order.items]
    return AdminOrderOut(
        id=order.id,
        order_number=order.order_number,
        status=order.status,
        total_price=float(order.total_price),
        shipping_address=order.shipping_address,
        created_at=order.created_at,
        updated_at=order.updated_at,
        user_id=order.user_id,
        user_email=order.user.email if order.user else None,
        user_name=order.user.full_name or order.user.username if order.user else None,
        items=items,
    )


# ---------------------------------------------------------------------------
# User Management
# ---------------------------------------------------------------------------

@router.get("/users", response_model=Dict, summary="List all users (admin)")
async def admin_list_users(
    q: str = Query("", description="Search by name/email"),
    page: int = Query(1, ge=1),
    limit: int = Query(20, ge=1, le=100),
    db: AsyncSession = Depends(get_db),
    _admin: User = Depends(require_admin),
) -> Dict:
    query = select(User)
    if q:
        query = query.where(
            (User.email.ilike(f"%{q}%")) | (User.full_name.ilike(f"%{q}%")) | (User.username.ilike(f"%{q}%"))
        )

    count_result = await db.execute(select(func.count()).select_from(query.subquery()))
    total = count_result.scalar_one()

    query = query.order_by(User.created_at.desc())
    query = query.offset((page - 1) * limit).limit(limit)
    result = await db.execute(query)
    users = list(result.scalars().all())

    # Batch-load order counts + total spent in a single query (fix N+1)
    user_ids = [u.id for u in users]
    order_counts: dict[int, int] = {}
    total_spents: dict[int, float] = {}
    if user_ids:
        agg_result = await db.execute(
            select(
                Order.user_id,
                func.count(Order.id).label("cnt"),
                func.coalesce(func.sum(Order.total_price), 0).label("spent"),
            )
            .where(Order.user_id.in_(user_ids))
            .group_by(Order.user_id)
        )
        for row in agg_result.all():
            order_counts[row[0]] = row[1]
            total_spents[row[0]] = float(row[2])

    users_out = [
        AdminUserOut(
            id=u.id,
            username=u.username,
            email=u.email,
            full_name=u.full_name,
            phone=u.phone,
            avatar_url=u.avatar_url,
            is_active=u.is_active,
            created_at=u.created_at,
            order_count=order_counts.get(u.id, 0),
            total_spent=total_spents.get(u.id, 0.0),
        )
        for u in users
    ]

    return {"items": users_out, "total": total, "page": page, "limit": limit}


@router.get("/users/{user_id}", response_model=Dict, summary="Get user detail with order history")
async def admin_get_user(
    user_id: int,
    db: AsyncSession = Depends(get_db),
    _admin: User = Depends(require_admin),
) -> Dict:
    result = await db.execute(select(User).where(User.id == user_id))
    user = result.scalars().first()
    if user is None:
        raise NotFoundException(f"User {user_id} not found")

    orders_result = await db.execute(
        select(Order)
        .where(Order.user_id == user_id)
        .options(
            selectinload(Order.items).selectinload(OrderItem.product).selectinload(Product.images)
        )
        .order_by(Order.created_at.desc())
        .limit(20)
    )
    orders = list(orders_result.scalars().all())

    agg = await db.execute(
        select(
            func.count(Order.id),
            func.coalesce(func.sum(Order.total_price), 0),
        ).where(Order.user_id == user_id)
    )
    agg_row = agg.one()
    order_count, total_spent = int(agg_row[0]), float(agg_row[1])

    orders_out = []
    for o in orders:
        items = [AdminOrderItem.model_validate(i) for i in o.items]
        orders_out.append(AdminOrderOut(
            id=o.id,
            order_number=o.order_number,
            status=o.status,
            payment_method=o.payment_method,
            payment_status=o.payment_status,
            total_price=float(o.total_price),
            shipping_address=o.shipping_address,
            created_at=o.created_at,
            updated_at=o.updated_at,
            user_id=o.user_id,
            items=items,
        ).model_dump())

    return {
        "id": user.id,
        "username": user.username,
        "email": user.email,
        "full_name": user.full_name,
        "phone": user.phone,
        "avatar_url": user.avatar_url,
        "is_active": user.is_active,
        "created_at": user.created_at,
        "order_count": order_count,
        "total_spent": total_spent,
        "notif_payment": user.notif_payment,
        "notif_tracking": user.notif_tracking,
        "notif_complete_order": user.notif_complete_order,
        "notif_enabled": user.notif_enabled,
        "recent_orders": orders_out,
    }


# ---------------------------------------------------------------------------
# Review Management
# ---------------------------------------------------------------------------

@router.get("/reviews", response_model=Dict, summary="List all reviews (admin)")
async def admin_list_reviews(
    product_id: Optional[int] = Query(None),
    rating: Optional[int] = Query(None, ge=1, le=5),
    page: int = Query(1, ge=1),
    limit: int = Query(20, ge=1, le=100),
    db: AsyncSession = Depends(get_db),
    _admin: User = Depends(require_admin),
) -> Dict:
    query = (
        select(Review)
        .options(
            selectinload(Review.user),
            selectinload(Review.product),
        )
    )
    if product_id is not None:
        query = query.where(Review.product_id == product_id)
    if rating is not None:
        query = query.where(Review.rating == rating)

    count_q = select(func.count()).select_from(query.subquery())
    total = (await db.execute(count_q)).scalar_one()

    query = query.order_by(Review.created_at.desc()).offset((page - 1) * limit).limit(limit)
    reviews = list((await db.execute(query)).scalars().all())

    items = [
        AdminReviewOut(
            id=r.id,
            user_id=r.user_id,
            product_id=r.product_id,
            order_id=r.order_id,
            rating=r.rating,
            comment=r.comment,
            created_at=r.created_at,
            user_name=r.user.full_name or r.user.username if r.user else None,
            user_email=r.user.email if r.user else None,
            product_title=r.product.title if r.product else None,
        )
        for r in reviews
    ]

    return {"items": [i.model_dump() for i in items], "total": total, "page": page, "limit": limit}


@router.delete(
    "/reviews/{review_id}",
    status_code=status.HTTP_204_NO_CONTENT,
    summary="Delete a review (admin)",
)
async def admin_delete_review(
    review_id: int,
    db: AsyncSession = Depends(get_db),
    _admin: User = Depends(require_admin),
) -> None:
    result = await db.execute(select(Review).where(Review.id == review_id))
    review = result.scalars().first()
    if review is None:
        raise NotFoundException(f"Review {review_id} not found")

    product_id = review.product_id
    await db.delete(review)
    await db.flush()

    if product_id is not None:
        agg = await db.execute(
            select(
                func.avg(Review.rating).label("avg_r"),
                func.count(Review.id).label("cnt"),
            ).where(Review.product_id == product_id)
        )
        row = agg.one()
        await db.execute(
            update(Product)
            .where(Product.id == product_id)
            .values(
                rating=round(float(row.avg_r or 0.0), 2),
                review_count=int(row.cnt or 0),
            )
        )

    await db.commit()


# ---------------------------------------------------------------------------
# Admin Role Management
# ---------------------------------------------------------------------------

class ToggleAdminRequest(BaseModel):
    is_admin: bool


@router.patch(
    "/users/{user_id}/role",
    response_model=Dict,
    summary="Grant or revoke admin role for a user",
)
async def admin_toggle_role(
    user_id: int,
    req: ToggleAdminRequest,
    db: AsyncSession = Depends(get_db),
    current_admin: User = Depends(require_admin),
) -> Dict:
    """Grant or revoke admin for a user. Admins cannot demote themselves."""
    if user_id == current_admin.id and not req.is_admin:
        raise BadRequestException("You cannot remove your own admin role")

    result = await db.execute(select(User).where(User.id == user_id))
    user = result.scalars().first()
    if user is None:
        raise NotFoundException(f"User {user_id} not found")

    user.is_admin = req.is_admin
    await db.commit()

    return {
        "id": user.id,
        "email": user.email,
        "username": user.username,
        "is_admin": user.is_admin,
        "message": f"Admin role {'granted' if req.is_admin else 'revoked'} for {user.email}",
    }
