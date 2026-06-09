from typing import Optional

from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession

from app.core.exceptions import NotFoundException
from app.models.notification import Notification
from app.models.user import User
from app.repositories.notification_repo import NotificationRepository
from app.schemas.notification import (
    NotificationListOut,
    NotificationOut,
    NotificationPreferencesOut,
    NotificationPreferencesUpdate,
)

# ── Notification templates per order status ───────────────────────────────────

_STATUS_TEMPLATES: dict[str, tuple[str, str]] = {
    "Ordered": (
        "Order Placed Successfully! 🛍️",
        "Your order has been placed and is being processed. We'll notify you once it's confirmed.",
    ),
    "Confirmed": (
        "Order Confirmed ✅",
        "Great news! Your order has been confirmed by the seller and is being prepared.",
    ),
    "Shipped": (
        "Your Package Is On The Way 🚚",
        "Your order has been shipped! Track your package to see the live delivery status.",
    ),
    "Delivered": (
        "Order Delivered! 📦",
        "Your order has been delivered. Enjoy your purchase! Don't forget to leave a review.",
    ),
    "Cancelled": (
        "Order Cancelled",
        "Your order has been cancelled. If you didn't request this, please contact support.",
    ),
}

_STATUS_TYPES: dict[str, str] = {
    "Ordered":   "ORDER",
    "Confirmed": "ORDER",
    "Shipped":   "SHIPPING",
    "Delivered": "DELIVERED",
    "Cancelled": "ORDER",
}

# Maps a notification type to the per-user preference column that gates it.
# A type not listed here is always allowed (subject to the master toggle).
_TYPE_TO_PREF: dict[str, str] = {
    "ORDER":     "notif_payment",
    "SHIPPING":  "notif_tracking",
    "DELIVERED": "notif_complete_order",
}


async def push_order_notification(
    db: AsyncSession,
    user_id: int,
    order_number: str,
    status: str,
) -> None:
    """Create an order-lifecycle notification for the given user.

    Called from order_service and admin order-status update.
    Silently no-ops for unknown status values.
    """
    template = _STATUS_TEMPLATES.get(status)
    if template is None:
        return

    notif_type = _STATUS_TYPES.get(status, "SYSTEM")

    # Respect the user's notification preferences before creating anything.
    result = await db.execute(select(User).where(User.id == user_id))
    user = result.scalars().first()
    if user is not None:
        if not user.notif_enabled:
            return  # master toggle off → suppress everything
        pref_field = _TYPE_TO_PREF.get(notif_type)
        if pref_field is not None and not getattr(user, pref_field, True):
            return  # this category is disabled for the user

    title, message = template
    notif = Notification(
        user_id=user_id,
        title=title,
        message=f"Order #{order_number}: {message}",
        type=notif_type,
        is_read=False,
    )
    db.add(notif)
    # Caller is responsible for commit — we only add to the session.


async def get_preferences(db: AsyncSession, user_id: int) -> NotificationPreferencesOut:
    result = await db.execute(select(User).where(User.id == user_id))
    user = result.scalars().first()
    if user is None:
        raise NotFoundException(f"User {user_id} not found")
    return NotificationPreferencesOut.model_validate(user)


async def update_preferences(
    db: AsyncSession, user_id: int, req: NotificationPreferencesUpdate
) -> NotificationPreferencesOut:
    result = await db.execute(select(User).where(User.id == user_id))
    user = result.scalars().first()
    if user is None:
        raise NotFoundException(f"User {user_id} not found")

    data = req.model_dump(exclude_none=True)
    for field, value in data.items():
        setattr(user, field, value)
    await db.commit()
    await db.refresh(user)
    return NotificationPreferencesOut.model_validate(user)


async def get_notifications(
    db: AsyncSession, user_id: int, page: int, limit: int
) -> NotificationListOut:
    repo = NotificationRepository(db)
    items, total, unread_count = await repo.get_user_notifications(user_id, page, limit)
    return NotificationListOut(
        items=[NotificationOut.model_validate(n) for n in items],
        total=total,
        unread_count=unread_count,
        page=page,
        limit=limit,
    )


async def mark_read(db: AsyncSession, user_id: int, notification_id: int) -> None:
    repo = NotificationRepository(db)
    notif = await repo.get_by_id_and_user(notification_id, user_id)
    if notif is None:
        raise NotFoundException(f"Notification {notification_id} not found")
    await repo.mark_read(notification_id, user_id)


async def mark_all_read(db: AsyncSession, user_id: int) -> dict:
    repo = NotificationRepository(db)
    count = await repo.mark_all_read(user_id)
    return {"marked_read": count}
