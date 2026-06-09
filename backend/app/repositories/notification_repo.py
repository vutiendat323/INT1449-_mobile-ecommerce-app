from typing import List, Optional, Tuple

from sqlalchemy import func, select, update
from sqlalchemy.ext.asyncio import AsyncSession

from app.models.notification import Notification
from app.repositories.base import BaseRepository


class NotificationRepository(BaseRepository[Notification]):
    def __init__(self, db: AsyncSession):
        super().__init__(db, Notification)

    async def get_user_notifications(
        self, user_id: int, page: int = 1, limit: int = 20
    ) -> Tuple[List[Notification], int, int]:
        """Return (items, total, unread_count) for a user."""
        base = select(Notification).where(Notification.user_id == user_id)

        total_result = await self._db.execute(
            select(func.count()).select_from(base.subquery())
        )
        total = total_result.scalar_one()

        unread_result = await self._db.execute(
            select(func.count()).where(
                Notification.user_id == user_id, Notification.is_read == False
            )
        )
        unread_count = unread_result.scalar_one()

        items_result = await self._db.execute(
            base.order_by(Notification.created_at.desc())
            .offset((page - 1) * limit)
            .limit(limit)
        )
        return list(items_result.scalars().all()), total, unread_count

    async def get_by_id_and_user(
        self, notification_id: int, user_id: int
    ) -> Optional[Notification]:
        result = await self._db.execute(
            select(Notification).where(
                Notification.id == notification_id,
                Notification.user_id == user_id,
            )
        )
        return result.scalars().first()

    async def mark_read(self, notification_id: int, user_id: int) -> None:
        await self._db.execute(
            update(Notification)
            .where(
                Notification.id == notification_id,
                Notification.user_id == user_id,
            )
            .values(is_read=True)
        )
        await self._db.commit()

    async def mark_all_read(self, user_id: int) -> int:
        """Mark all unread notifications as read. Returns affected row count."""
        result = await self._db.execute(
            update(Notification)
            .where(Notification.user_id == user_id, Notification.is_read == False)
            .values(is_read=True)
        )
        await self._db.commit()
        return result.rowcount
