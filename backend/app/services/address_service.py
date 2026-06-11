"""Address business logic."""

from typing import List

from sqlalchemy.ext.asyncio import AsyncSession

from app.core.exceptions import NotFoundException
from app.repositories.address_repo import AddressRepository
from app.schemas.address import AddressCreate, AddressOut, AddressUpdate


async def _ensure_default(repo: AddressRepository, user_id: int) -> None:
    """Guarantee the user has a default while they have any address.

    If an edit/delete left them with addresses but none flagged default,
    promote the most recent one (get_user_addresses is ordered
    is_default desc, created_at desc).
    """
    addresses = await repo.get_user_addresses(user_id)
    if addresses and not any(a.is_default for a in addresses):
        await repo.update(addresses[0], {"is_default": True})


async def get_addresses(db: AsyncSession, user_id: int) -> List[AddressOut]:
    """Return all addresses for the user."""
    repo = AddressRepository(db)
    addresses = await repo.get_user_addresses(user_id)
    return [AddressOut.model_validate(a) for a in addresses]


async def create_address(
    db: AsyncSession, user_id: int, req: AddressCreate
) -> AddressOut:
    """Create a new address; clears other defaults if is_default=True."""
    repo = AddressRepository(db)
    if req.is_default:
        await repo.clear_default(user_id)

    data = req.model_dump()
    data["user_id"] = user_id
    address = await repo.create(data)
    return AddressOut.model_validate(address)


async def update_address(
    db: AsyncSession, user_id: int, address_id: int, req: AddressUpdate
) -> AddressOut:
    """Update an address; verifies ownership. Clears other defaults if needed."""
    repo = AddressRepository(db)
    address = await repo.get_user_address(user_id, address_id)
    if address is None:
        raise NotFoundException(f"Address {address_id} not found")

    data = req.model_dump(exclude_none=True)

    if data.get("is_default"):
        await repo.clear_default(user_id)

    address = await repo.update(address, data)
    # Editing the sole default with the box unchecked could leave zero defaults.
    await _ensure_default(repo, user_id)
    return AddressOut.model_validate(address)


async def delete_address(
    db: AsyncSession, user_id: int, address_id: int
) -> None:
    """Delete an address; verifies ownership."""
    repo = AddressRepository(db)
    address = await repo.get_user_address(user_id, address_id)
    if address is None:
        raise NotFoundException(f"Address {address_id} not found")
    await repo.delete(address)
    # Deleting the default should promote another address to default.
    await _ensure_default(repo, user_id)


async def set_default(
    db: AsyncSession, user_id: int, address_id: int
) -> AddressOut:
    """Set an address as the user's default; clears all others."""
    repo = AddressRepository(db)
    address = await repo.get_user_address(user_id, address_id)
    if address is None:
        raise NotFoundException(f"Address {address_id} not found")

    await repo.clear_default(user_id)
    address = await repo.update(address, {"is_default": True})
    return AddressOut.model_validate(address)
