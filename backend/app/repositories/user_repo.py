from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession

from app.models.user import User
from app.repositories.base import BaseRepository


class UserRepository(BaseRepository[User]):
    """Repository for the ``users`` table.

    Adds email / username look-ups on top of the generic CRUD helpers
    provided by :class:`BaseRepository`.
    """

    def __init__(self, db: AsyncSession) -> None:
        super().__init__(db, User)

    # ------------------------------------------------------------------
    # Custom finders
    # ------------------------------------------------------------------
    async def get_by_email(self, email: str) -> User | None:
        result = await self._db.execute(
            select(User).where(User.email == email)
        )
        return result.scalars().first()

    async def get_by_username(self, username: str) -> User | None:
        result = await self._db.execute(
            select(User).where(User.username == username)
        )
        return result.scalars().first()

    async def get_by_provider(self, provider: str, provider_sub: str) -> User | None:
        """Look up a user previously linked to a social provider."""
        result = await self._db.execute(
            select(User).where(
                User.auth_provider == provider,
                User.provider_sub == provider_sub,
            )
        )
        return result.scalars().first()

    async def email_exists(self, email: str) -> bool:
        return await self.get_by_email(email) is not None

    async def username_exists(self, username: str) -> bool:
        return await self.get_by_username(username) is not None
