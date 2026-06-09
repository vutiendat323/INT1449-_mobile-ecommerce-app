"""add seller to products

Revision ID: b1f2e3d4c5a6
Revises: ac3a9861c7eb
Create Date: 2026-05-27 10:00:00.000000

"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = 'b1f2e3d4c5a6'
down_revision: Union[str, None] = 'ac3a9861c7eb'
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.add_column('products', sa.Column('seller', sa.String(length=255), nullable=True))


def downgrade() -> None:
    op.drop_column('products', 'seller')
