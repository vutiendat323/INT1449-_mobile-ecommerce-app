"""add social auth (google/facebook) columns to users

Revision ID: k0l1m2n3o4p5
Revises: j9k0l1m2n3o4
Create Date: 2026-06-15 10:00:00.000000

"""
from typing import Sequence, Union

import sqlalchemy as sa
from alembic import op

revision: str = "k0l1m2n3o4p5"
down_revision: Union[str, None] = "j9k0l1m2n3o4"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    # Track which provider an account authenticates through. Existing rows are
    # all email+password, so default to "local".
    op.add_column(
        "users",
        sa.Column("auth_provider", sa.String(16), nullable=False, server_default="local"),
    )
    # The provider's stable user id (Google "sub", Facebook id). NULL for local accounts.
    op.add_column(
        "users",
        sa.Column("provider_sub", sa.String(255), nullable=True),
    )
    op.create_index("ix_users_provider_sub", "users", ["provider_sub"])
    # Social-only accounts have no local password, so the column must allow NULL.
    op.alter_column(
        "users",
        "hashed_password",
        existing_type=sa.String(255),
        nullable=True,
    )


def downgrade() -> None:
    # Rows with a NULL password cannot be represented once the column is NOT NULL
    # again; backfill with an empty string so the ALTER does not fail.
    op.execute("UPDATE users SET hashed_password = '' WHERE hashed_password IS NULL")
    op.alter_column(
        "users",
        "hashed_password",
        existing_type=sa.String(255),
        nullable=False,
    )
    op.drop_index("ix_users_provider_sub", table_name="users")
    op.drop_column("users", "provider_sub")
    op.drop_column("users", "auth_provider")
