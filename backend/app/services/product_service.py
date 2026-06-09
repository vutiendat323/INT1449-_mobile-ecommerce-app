"""Product and category business logic."""

from typing import Dict, List

from sqlalchemy.ext.asyncio import AsyncSession

from app.core.exceptions import NotFoundException
from app.repositories.product_repo import CategoryRepository, ProductRepository
from app.schemas.product import CategoryOut, ProductDetail, ProductListItem, ProductSearchParams


async def get_featured(db: AsyncSession) -> List[ProductListItem]:
    """Return featured products as list items."""
    repo = ProductRepository(db)
    products = await repo.get_featured()
    return [ProductListItem.model_validate(p) for p in products]


async def get_new_arrivals(db: AsyncSession, limit: int = 10) -> List[ProductListItem]:
    """Return newest available products sorted by created_at DESC."""
    repo = ProductRepository(db)
    products = await repo.get_new_arrivals(limit)
    return [ProductListItem.model_validate(p) for p in products]


async def search_products(
    db: AsyncSession, params: ProductSearchParams
) -> Dict:
    """Search and filter products; return paginated result envelope."""
    repo = ProductRepository(db)
    items, total = await repo.search(params)
    return {
        "items": [ProductListItem.model_validate(p) for p in items],
        "total": total,
        "page": params.page,
        "limit": params.limit,
    }


async def get_product(db: AsyncSession, product_id: int) -> ProductDetail:
    """Return full product detail; raises 404 if not found."""
    repo = ProductRepository(db)
    product = await repo.get_with_details(product_id)
    if product is None:
        raise NotFoundException(f"Product {product_id} not found")
    return ProductDetail.model_validate(product)


async def get_categories(db: AsyncSession) -> List[CategoryOut]:
    """Return all categories with their product counts."""
    repo = CategoryRepository(db)
    rows = await repo.get_with_product_count()
    result = []
    for category, count in rows:
        cat_out = CategoryOut.model_validate(category)
        cat_out.product_count = count
        result.append(cat_out)
    return result


async def get_products_by_category(
    db: AsyncSession, category_id: int, sort: str = "newest"
) -> List[ProductListItem]:
    """Return products belonging to a category; raises 404 if category not found."""
    cat_repo = CategoryRepository(db)
    category = await cat_repo.get_by_id(category_id)
    if category is None:
        raise NotFoundException(f"Category {category_id} not found")

    prod_repo = ProductRepository(db)
    products = await prod_repo.get_by_category(category_id, sort=sort)
    return [ProductListItem.model_validate(p) for p in products]
