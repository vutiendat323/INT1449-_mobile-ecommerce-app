"""Product and category endpoints."""

from typing import Dict, List, Optional

from fastapi import APIRouter, Depends, Query
from sqlalchemy import func, select
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy.orm import selectinload

from app.db.session import get_db
from app.models.order import Order, OrderItem
from app.models.product import Product, ProductImage
from app.schemas.product import CategoryOut, ProductDetail, ProductListItem, ProductSearchParams
from app.services import product_service

router = APIRouter(tags=["products"])


@router.get(
    "/products/featured",
    response_model=List[ProductListItem],
    summary="List featured products (is_featured=True)",
)
async def get_featured_products(
    db: AsyncSession = Depends(get_db),
) -> List[ProductListItem]:
    return await product_service.get_featured(db)


@router.get(
    "/products/new-arrivals",
    response_model=List[ProductListItem],
    summary="List newest products sorted by creation date (for New Arrivals section)",
)
async def get_new_arrivals(
    limit: int = Query(10, ge=1, le=50),
    db: AsyncSession = Depends(get_db),
) -> List[ProductListItem]:
    """Returns the most recently added available products — regardless of is_featured flag."""
    return await product_service.get_new_arrivals(db, limit)


_BADGES = ["Hot", "New", "Popular"]


@router.get(
    "/products/popular-searches",
    response_model=List[Dict],
    summary="Return popular/trending search keywords (derived from top-ordered products)",
)
async def get_popular_searches(db: AsyncSession = Depends(get_db)) -> List[Dict]:
    """Returns top 6 products by order volume, with their first image URL."""
    result = await db.execute(
        select(
            Product.id,
            Product.title,
            func.count(OrderItem.id).label("order_cnt"),
        )
        .join(OrderItem, OrderItem.product_id == Product.id)
        .group_by(Product.id, Product.title)
        .order_by(func.count(OrderItem.id).desc())
        .limit(6)
    )
    rows = result.all()

    # Fallback to newest products if no orders yet
    if not rows:
        fb = await db.execute(
            select(Product.id, Product.title)
            .order_by(Product.created_at.desc())
            .limit(6)
        )
        rows = [(pid, title, 0) for pid, title in fb.all()]

    # Batch-load first image for each product (one query, not N)
    product_ids = [row[0] for row in rows]
    img_result = await db.execute(
        select(ProductImage.product_id, ProductImage.url)
        .where(ProductImage.product_id.in_(product_ids))
        .order_by(ProductImage.product_id, ProductImage.position)
    )
    # Keep only the first (lowest position) image per product
    first_images: dict[int, str] = {}
    for pid, url in img_result.all():
        if pid not in first_images:
            first_images[pid] = url

    items = []
    for idx, (pid, title, cnt) in enumerate(rows):
        badge = _BADGES[idx % len(_BADGES)]
        count_label = f"{cnt} orders" if cnt else "Trending"
        items.append({
            "keyword": title,
            "count": count_label,
            "badge": badge,
            "image_url": first_images.get(pid),
        })
    return items


@router.get(
    "/products/search-suggestions",
    response_model=List[Dict],
    summary="Return autocomplete suggestions (product cards) matching prefix",
)
async def search_suggestions(
    q: str = Query("", min_length=1),
    limit: int = Query(6, ge=1, le=10),
    db: AsyncSession = Depends(get_db),
) -> List[Dict]:
    """Returns up to `limit` product cards {id, title, price, old_price, image_url}."""
    if not q.strip():
        return []

    result = await db.execute(
        select(Product.id, Product.title, Product.price, Product.old_price)
        .where(Product.title.ilike(f"%{q.strip()}%"), Product.is_available == True)
        .order_by(Product.title)
        .limit(limit)
    )
    rows = result.all()
    if not rows:
        return []

    product_ids = [r[0] for r in rows]
    img_result = await db.execute(
        select(ProductImage.product_id, ProductImage.url)
        .where(ProductImage.product_id.in_(product_ids))
        .order_by(ProductImage.product_id, ProductImage.position)
    )
    first_images: dict[int, str] = {}
    for pid, url in img_result.all():
        if pid not in first_images:
            first_images[pid] = url

    return [
        {
            "id": pid,
            "title": title,
            "price": float(price),
            "old_price": float(old_price) if old_price else None,
            "image_url": first_images.get(pid),
        }
        for pid, title, price, old_price in rows
    ]


@router.get(
    "/products/search",
    response_model=Dict,
    summary="Search and filter products",
)
async def search_products(
    q: str = Query("", description="Search query"),
    category_id: Optional[int] = Query(None, description="Filter by category ID"),
    min_price: Optional[float] = Query(None, description="Minimum price"),
    max_price: Optional[float] = Query(None, description="Maximum price"),
    sort: str = Query("newest", description="Sort: newest | cheapest | expensive | rating"),
    page: int = Query(1, ge=1, description="Page number"),
    limit: int = Query(20, ge=1, le=100, description="Items per page"),
    db: AsyncSession = Depends(get_db),
) -> Dict:
    params = ProductSearchParams(
        q=q,
        category_id=category_id,
        min_price=min_price,
        max_price=max_price,
        sort=sort,
        page=page,
        limit=limit,
    )
    return await product_service.search_products(db, params)


@router.get(
    "/products/{product_id}",
    response_model=ProductDetail,
    summary="Get product detail",
)
async def get_product(
    product_id: int,
    db: AsyncSession = Depends(get_db),
) -> ProductDetail:
    return await product_service.get_product(db, product_id)


@router.get(
    "/categories",
    response_model=List[CategoryOut],
    summary="List all categories with product counts",
)
async def get_categories(
    db: AsyncSession = Depends(get_db),
) -> List[CategoryOut]:
    return await product_service.get_categories(db)


@router.get(
    "/categories/{category_id}/products",
    response_model=List[ProductListItem],
    summary="List products in a category with optional sorting",
)
async def get_products_by_category(
    category_id: int,
    sort: str = Query(
        "newest",
        description="Sort order: newest | cheapest | expensive | rating (Best Sellers)",
    ),
    db: AsyncSession = Depends(get_db),
) -> List[ProductListItem]:
    return await product_service.get_products_by_category(db, category_id, sort=sort)
