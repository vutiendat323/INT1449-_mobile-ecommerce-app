from datetime import datetime
from typing import List, Optional

from pydantic import BaseModel, ConfigDict


class NotificationOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    title: str
    message: str
    type: str
    sender_avatar_url: Optional[str]
    action_label: Optional[str]
    action_link: Optional[str]
    is_read: bool
    created_at: datetime


class NotificationListOut(BaseModel):
    items: List[NotificationOut]
    total: int
    unread_count: int
    page: int
    limit: int


class NotificationPreferencesOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    notif_payment: bool
    notif_tracking: bool
    notif_complete_order: bool
    notif_enabled: bool


class NotificationPreferencesUpdate(BaseModel):
    notif_payment: Optional[bool] = None
    notif_tracking: Optional[bool] = None
    notif_complete_order: Optional[bool] = None
    notif_enabled: Optional[bool] = None
