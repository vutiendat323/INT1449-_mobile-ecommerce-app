"""fulltext search index and field constraints

Revision ID: e5f6a7b8c9d0
Revises: f7e8d9c0b1a2
Create Date: 2026-05-28 12:00:00.000000

"""
from typing import Sequence, Union

import sqlalchemy as sa
from alembic import op

revision: str = "e5f6a7b8c9d0"
down_revision: Union[str, None] = "a1b2c3d4e5f6"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    # FULLTEXT index on products.title for fast full-text search.
    # Replaces the previous ILIKE full-table-scan for queries against large catalogs.
    op.execute(
        "ALTER TABLE products ADD FULLTEXT INDEX ix_products_title_fulltext (title)"
    )

    # Enforce sane max lengths on open-ended text fields to prevent abuse.
    op.alter_column(
        "products", "description",
        existing_type=sa.Text(),
        type_=sa.String(2000),
        existing_nullable=True,
    )
    op.alter_column(
        "reviews", "comment",
        existing_type=sa.Text(),
        type_=sa.String(1000),
        existing_nullable=True,
    )


def downgrade() -> None:
    op.execute("ALTER TABLE products DROP INDEX ix_products_title_fulltext")
    op.alter_column(
        "products", "description",
        existing_type=sa.String(2000),
        type_=sa.Text(),
        existing_nullable=True,
    )
    op.alter_column(
        "reviews", "comment",
        existing_type=sa.String(1000),
        type_=sa.Text(),
        existing_nullable=True,
    )
