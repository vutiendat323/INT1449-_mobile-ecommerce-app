from typing import List, Tuple

from sqlalchemy import func, select, text
from sqlalchemy.orm import selectinload

from app.models.category import Category
from app.models.product import Product, ProductColor, ProductImage, ProductSize
from app.repositories.base import BaseRepository
from app.schemas.product import ProductSearchParams


class ProductRepository(BaseRepository[Product]):
    def __init__(self, db):
        super().__init__(db, Product)

    async def get_with_details(self, product_id: int) -> Product | None:
        """Return product with all relationships eagerly loaded."""
        result = await self._db.execute(
            select(Product)
            .where(Product.id == product_id)
            .options(
                selectinload(Product.images),
                selectinload(Product.sizes),
                selectinload(Product.colors),
                selectinload(Product.category),
            )
        )
        return result.scalars().first()

    async def search(
        self, params: ProductSearchParams
    ) -> Tuple[List[Product], int]:
        """Search products with filters and pagination.

        Returns a tuple of (items, total_count).
        """
        base_query = select(Product)

        # --- Filters ---
        if params.q:
            q = params.q.strip()
            # Use FULLTEXT MATCH … AGAINST for queries ≥ 3 chars (index minimum).
            # Fall back to ILIKE for very short queries (1-2 chars) where FULLTEXT
            # would return nothing due to MySQL's minimum token length.
            if len(q) >= 3:
                base_query = base_query.where(
                    text("MATCH(products.title) AGAINST(:q IN BOOLEAN MODE)")
                ).params(q=f"{q}*")
            else:
                base_query = base_query.where(
                    Product.title.ilike(f"%{q}%")
                )
        if params.category_id is not None:
            base_query = base_query.where(
                Product.category_id == params.category_id
            )
        if params.min_price is not None:
            base_query = base_query.where(Product.price >= params.min_price)
        if params.max_price is not None:
            base_query = base_query.where(Product.price <= params.max_price)

        # --- Count total before pagination ---
        count_result = await self._db.execute(
            select(func.count()).select_from(base_query.subquery())
        )
        total = count_result.scalar_one()

        # --- Sorting ---
        if params.sort == "cheapest":
            base_query = base_query.order_by(Product.price.asc())
        elif params.sort == "expensive":
            base_query = base_query.order_by(Product.price.desc())
        elif params.sort == "rating":
            base_query = base_query.order_by(Product.rating.desc())
        else:  # newest (default)
            base_query = base_query.order_by(Product.created_at.desc())

        # --- Pagination ---
        offset = (params.page - 1) * params.limit
        base_query = base_query.offset(offset).limit(params.limit)

        # --- Eager load images for list view ---
        base_query = base_query.options(selectinload(Product.images))

        result = await self._db.execute(base_query)
        items = list(result.scalars().all())
        return items, total

    async def get_featured(self) -> List[Product]:
        """Return featured products (limit 10) with images loaded."""
        result = await self._db.execute(
            select(Product)
            .where(Product.is_featured.is_(True))
            .order_by(Product.created_at.desc())
            .limit(10)
            .options(selectinload(Product.images))
        )
        return list(result.scalars().all())

    async def get_new_arrivals(self, limit: int = 10) -> List[Product]:
        """Return the newest available products regardless of is_featured flag."""
        result = await self._db.execute(
            select(Product)
            .where(Product.is_available.is_(True))
            .order_by(Product.created_at.desc())
            .limit(limit)
            .options(selectinload(Product.images))
        )
        return list(result.scalars().all())

    async def get_by_category(self, category_id: int, sort: str = "newest") -> List[Product]:
        """Return all products in a category with images loaded.

        sort options: newest | cheapest | expensive | rating
        """
        query = (
            select(Product)
            .where(Product.category_id == category_id)
            .options(selectinload(Product.images))
        )
        if sort == "cheapest":
            query = query.order_by(Product.price.asc())
        elif sort == "expensive":
            query = query.order_by(Product.price.desc())
        elif sort == "rating":
            query = query.order_by(Product.rating.desc())
        else:  # newest (default)
            query = query.order_by(Product.created_at.desc())

        result = await self._db.execute(query)
        return list(result.scalars().all())


class CategoryRepository(BaseRepository[Category]):
    def __init__(self, db):
        super().__init__(db, Category)

    async def get_all(self) -> List[Category]:
        """Return all categories ordered by name."""
        result = await self._db.execute(
            select(Category).order_by(Category.name)
        )
        return list(result.scalars().all())

    async def get_with_product_count(self) -> List[Tuple[Category, int]]:
        """Return each category paired with its product count."""
        result = await self._db.execute(
            select(Category, func.count(Product.id).label("product_count"))
            .outerjoin(Product, Product.category_id == Category.id)
            .group_by(Category.id)
            .order_by(Category.name)
        )
        return [(row[0], row[1]) for row in result.all()]
