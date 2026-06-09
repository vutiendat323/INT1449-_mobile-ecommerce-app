from typing import List, Optional

from sqlalchemy import delete, func, select
from sqlalchemy.orm import selectinload

from app.models.cart import CartItem
from app.models.product import Product
from app.repositories.base import BaseRepository


class CartRepository(BaseRepository[CartItem]):
    def __init__(self, db):
        super().__init__(db, CartItem)

    async def get_user_cart(self, user_id: int) -> List[CartItem]:
        """Return all cart items for a user with product details eagerly loaded."""
        result = await self._db.execute(
            select(CartItem)
            .where(CartItem.user_id == user_id)
            .options(
                selectinload(CartItem.product).selectinload(Product.images),
                selectinload(CartItem.product).selectinload(Product.sizes),
                selectinload(CartItem.product).selectinload(Product.colors),
            )
            .order_by(CartItem.created_at.desc())
        )
        return list(result.scalars().all())

    async def get_item(
        self,
        user_id: int,
        product_id: int,
        size: str,
        color: str,
    ) -> Optional[CartItem]:
        """Return cart item matching exact (user, product, size, color)."""
        result = await self._db.execute(
            select(CartItem).where(
                CartItem.user_id == user_id,
                CartItem.product_id == product_id,
                CartItem.size == size,
                CartItem.color == color,
            )
        )
        return result.scalars().first()

    async def get_user_cart_item(
        self, user_id: int, item_id: int
    ) -> Optional[CartItem]:
        """Return a specific cart item that belongs to the user."""
        result = await self._db.execute(
            select(CartItem)
            .where(
                CartItem.id == item_id,
                CartItem.user_id == user_id,
            )
            .options(
                selectinload(CartItem.product).selectinload(Product.images),
                selectinload(CartItem.product).selectinload(Product.sizes),
                selectinload(CartItem.product).selectinload(Product.colors),
            )
        )
        return result.scalars().first()

    async def count(self, user_id: int) -> int:
        """Return the total number of cart items for the user."""
        result = await self._db.execute(
            select(func.count()).where(CartItem.user_id == user_id)
        )
        return result.scalar_one()

    async def clear_user_cart(self, user_id: int) -> None:
        """Delete all cart items for the user."""
        await self._db.execute(
            delete(CartItem).where(CartItem.user_id == user_id)
        )
