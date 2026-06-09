from typing import List, Optional

from sqlalchemy import select, update

from app.models.address import Address
from app.repositories.base import BaseRepository


class AddressRepository(BaseRepository[Address]):
    def __init__(self, db):
        super().__init__(db, Address)

    async def get_user_addresses(self, user_id: int) -> List[Address]:
        """Return all addresses for a user, defaults first."""
        result = await self._db.execute(
            select(Address)
            .where(Address.user_id == user_id)
            .order_by(Address.is_default.desc(), Address.created_at.desc())
        )
        return list(result.scalars().all())

    async def get_user_address(
        self, user_id: int, address_id: int
    ) -> Optional[Address]:
        """Return a specific address only if it belongs to the user."""
        result = await self._db.execute(
            select(Address).where(
                Address.id == address_id,
                Address.user_id == user_id,
            )
        )
        return result.scalars().first()

    async def clear_default(self, user_id: int) -> None:
        """Set is_default=False for all of the user's addresses."""
        await self._db.execute(
            update(Address)
            .where(Address.user_id == user_id)
            .values(is_default=False)
        )

    async def get_default(self, user_id: int) -> Optional[Address]:
        """Return the user's default address, or None."""
        result = await self._db.execute(
            select(Address).where(
                Address.user_id == user_id,
                Address.is_default.is_(True),
            )
        )
        return result.scalars().first()
