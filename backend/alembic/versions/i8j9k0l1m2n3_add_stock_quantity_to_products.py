"""add stock_quantity to products

Revision ID: i8j9k0l1m2n3
Revises: h7i8j9k0l1m2
Create Date: 2026-05-30 10:00:00.000000

"""
from typing import Sequence, Union

import sqlalchemy as sa
from alembic import op

revision: str = "i8j9k0l1m2n3"
down_revision: Union[str, None] = "h7i8j9k0l1m2"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    # Add stock_quantity with server_default=100 so existing products are
    # immediately available to order (not stuck at 0/out-of-stock).
    # Adjust the default to match your actual inventory later via admin.
    op.add_column(
        "products",
        sa.Column("stock_quantity", sa.Integer, nullable=False, server_default="100"),
    )


def downgrade() -> None:
    op.drop_column("products", "stock_quantity")
