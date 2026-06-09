"""add payment_method and payment_status to orders

Revision ID: h7i8j9k0l1m2
Revises: g6h7i8j9k0l1
Create Date: 2026-05-29 14:00:00.000000

"""
from typing import Sequence, Union

import sqlalchemy as sa
from alembic import op

revision: str = "h7i8j9k0l1m2"
down_revision: Union[str, None] = "g6h7i8j9k0l1"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.add_column(
        "orders",
        sa.Column("payment_method", sa.String(32), nullable=False, server_default="COD"),
    )
    op.add_column(
        "orders",
        sa.Column("payment_status", sa.String(20), nullable=False, server_default="Pending"),
    )


def downgrade() -> None:
    op.drop_column("orders", "payment_status")
    op.drop_column("orders", "payment_method")
