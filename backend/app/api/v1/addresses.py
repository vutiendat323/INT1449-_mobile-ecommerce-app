"""Address management endpoints."""

from typing import List

from fastapi import APIRouter, Depends, status
from sqlalchemy.ext.asyncio import AsyncSession

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models.user import User
from app.schemas.address import AddressCreate, AddressOut, AddressUpdate
from app.services import address_service

router = APIRouter(prefix="/addresses", tags=["addresses"])


@router.get(
    "",
    response_model=List[AddressOut],
    summary="List user's saved addresses",
)
async def get_addresses(
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> List[AddressOut]:
    return await address_service.get_addresses(db, current_user.id)


@router.post(
    "",
    response_model=AddressOut,
    status_code=status.HTTP_201_CREATED,
    summary="Create a new address",
)
async def create_address(
    req: AddressCreate,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> AddressOut:
    return await address_service.create_address(db, current_user.id, req)


@router.put(
    "/{address_id}",
    response_model=AddressOut,
    summary="Update an existing address",
)
async def update_address(
    address_id: int,
    req: AddressUpdate,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> AddressOut:
    return await address_service.update_address(db, current_user.id, address_id, req)


@router.delete(
    "/{address_id}",
    status_code=status.HTTP_204_NO_CONTENT,
    summary="Delete an address",
)
async def delete_address(
    address_id: int,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> None:
    await address_service.delete_address(db, current_user.id, address_id)


@router.patch(
    "/{address_id}/default",
    response_model=AddressOut,
    summary="Set an address as the default",
)
async def set_default_address(
    address_id: int,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> AddressOut:
    return await address_service.set_default(db, current_user.id, address_id)
