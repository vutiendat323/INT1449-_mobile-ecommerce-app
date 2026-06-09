"""add indexes and is_admin

Revision ID: f7e8d9c0b1a2
Revises: d4e5f6a7b8c9
Create Date: 2026-05-28 00:00:00.000000

"""
from typing import Sequence, Union

import sqlalchemy as sa
from alembic import op


revision: str = "f7e8d9c0b1a2"
down_revision: Union[str, None] = "d4e5f6a7b8c9"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    # Add is_admin column to users (default False for all existing rows)
    op.add_column(
        "users",
        sa.Column("is_admin", sa.Boolean(), nullable=False, server_default="0"),
    )

    # Performance indexes on high-traffic foreign keys
    op.create_index("ix_cart_items_user_id", "cart_items", ["user_id"])
    op.create_index("ix_orders_user_id", "orders", ["user_id"])
    op.create_index("ix_order_items_order_id", "order_items", ["order_id"])
    op.create_index("ix_favorites_user_id", "favorites", ["user_id"])
    op.create_index("ix_addresses_user_id", "addresses", ["user_id"])


def downgrade() -> None:
    op.drop_index("ix_addresses_user_id", table_name="addresses")
    op.drop_index("ix_favorites_user_id", table_name="favorites")
    op.drop_index("ix_order_items_order_id", table_name="order_items")
    op.drop_index("ix_orders_user_id", table_name="orders")
    op.drop_index("ix_cart_items_user_id", table_name="cart_items")
    op.drop_column("users", "is_admin")
