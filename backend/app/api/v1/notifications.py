"""Notification endpoints."""

from fastapi import APIRouter, Depends, Query, status
from sqlalchemy.ext.asyncio import AsyncSession

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models.user import User
from app.schemas.notification import (
    NotificationListOut,
    NotificationPreferencesOut,
    NotificationPreferencesUpdate,
)
from app.services import notification_service

router = APIRouter(prefix="/notifications", tags=["notifications"])


@router.get(
    "/preferences",
    response_model=NotificationPreferencesOut,
    summary="Get the current user's notification preferences",
)
async def get_preferences(
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> NotificationPreferencesOut:
    return await notification_service.get_preferences(db, current_user.id)


@router.put(
    "/preferences",
    response_model=NotificationPreferencesOut,
    summary="Update the current user's notification preferences",
)
async def update_preferences(
    req: NotificationPreferencesUpdate,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> NotificationPreferencesOut:
    return await notification_service.update_preferences(db, current_user.id, req)


@router.get(
    "",
    response_model=NotificationListOut,
    summary="List notifications for the current user",
)
async def list_notifications(
    page: int = Query(1, ge=1),
    limit: int = Query(20, ge=1, le=100),
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> NotificationListOut:
    return await notification_service.get_notifications(db, current_user.id, page, limit)


@router.patch(
    "/{notification_id}/read",
    status_code=status.HTTP_204_NO_CONTENT,
    summary="Mark a single notification as read",
)
async def mark_read(
    notification_id: int,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> None:
    await notification_service.mark_read(db, current_user.id, notification_id)


@router.patch(
    "/read-all",
    summary="Mark all notifications as read",
)
async def mark_all_read(
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> dict:
    return await notification_service.mark_all_read(db, current_user.id)
