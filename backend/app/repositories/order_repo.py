from datetime import datetime
from typing import List, Optional
from uuid import uuid4

from sqlalchemy import select
from sqlalchemy.orm import selectinload

from app.models.order import Order, OrderItem
from app.models.product import Product
from app.repositories.base import BaseRepository


class OrderRepository(BaseRepository[Order]):
    def __init__(self, db):
        super().__init__(db, Order)

    async def get_user_orders(self, user_id: int) -> List[Order]:
        """Return all orders for a user with items and product images loaded."""
        result = await self._db.execute(
            select(Order)
            .where(Order.user_id == user_id)
            .options(
                selectinload(Order.items).selectinload(OrderItem.product).selectinload(
                    Product.images
                )
            )
            .order_by(Order.created_at.desc())
        )
        return list(result.scalars().all())

    async def get_user_order(
        self, user_id: int, order_id: int
    ) -> Optional[Order]:
        """Return a specific order belonging to the user with full detail."""
        result = await self._db.execute(
            select(Order)
            .where(
                Order.id == order_id,
                Order.user_id == user_id,
            )
            .options(
                selectinload(Order.items).selectinload(OrderItem.product).selectinload(
                    Product.images
                )
            )
        )
        return result.scalars().first()

    @staticmethod
    def generate_order_number() -> str:
        """Generate a unique, human-readable order number."""
        date_str = datetime.utcnow().strftime("%Y%m%d")
        suffix = uuid4().hex[:6].upper()
        return f"ORD-{date_str}-{suffix}"
