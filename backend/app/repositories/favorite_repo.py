from typing import List, Optional

from sqlalchemy import select
from sqlalchemy.orm import selectinload

from app.models.favorite import Favorite
from app.models.product import Product
from app.repositories.base import BaseRepository


class FavoriteRepository(BaseRepository[Favorite]):
    def __init__(self, db):
        super().__init__(db, Favorite)

    async def get_user_favorites(
        self, user_id: int, page: int = 1, limit: int = 20
    ) -> List[Favorite]:
        """Return paginated favorites for a user with product details loaded."""
        result = await self._db.execute(
            select(Favorite)
            .where(Favorite.user_id == user_id)
            .options(
                selectinload(Favorite.product).selectinload(Product.images),
                selectinload(Favorite.product).selectinload(Product.sizes),
                selectinload(Favorite.product).selectinload(Product.colors),
            )
            .order_by(Favorite.created_at.desc())
            .offset((page - 1) * limit)
            .limit(limit)
        )
        return list(result.scalars().all())

    async def get(self, user_id: int, product_id: int) -> Optional[Favorite]:
        """Return the favorite entry for a (user, product) pair, or None."""
        result = await self._db.execute(
            select(Favorite).where(
                Favorite.user_id == user_id,
                Favorite.product_id == product_id,
            )
        )
        return result.scalars().first()

    async def get_favorite_ids(self, user_id: int, limit: int = 500) -> List[int]:
        """Return the list of product IDs the user has favorited (capped for safety)."""
        result = await self._db.execute(
            select(Favorite.product_id)
            .where(Favorite.user_id == user_id)
            .limit(limit)
        )
        return list(result.scalars().all())
