"""add notification preferences to users

Revision ID: j9k0l1m2n3o4
Revises: i8j9k0l1m2n3
Create Date: 2026-06-08 10:00:00.000000

"""
from typing import Sequence, Union

import sqlalchemy as sa
from alembic import op

revision: str = "j9k0l1m2n3o4"
down_revision: Union[str, None] = "i8j9k0l1m2n3"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    # Per-user notification toggles. Default all ON so existing users keep
    # receiving notifications exactly as before this migration.
    op.add_column(
        "users",
        sa.Column("notif_payment", sa.Boolean, nullable=False, server_default="1"),
    )
    op.add_column(
        "users",
        sa.Column("notif_tracking", sa.Boolean, nullable=False, server_default="1"),
    )
    op.add_column(
        "users",
        sa.Column("notif_complete_order", sa.Boolean, nullable=False, server_default="1"),
    )
    op.add_column(
        "users",
        sa.Column("notif_enabled", sa.Boolean, nullable=False, server_default="1"),
    )


def downgrade() -> None:
    op.drop_column("users", "notif_enabled")
    op.drop_column("users", "notif_complete_order")
    op.drop_column("users", "notif_tracking")
    op.drop_column("users", "notif_payment")
