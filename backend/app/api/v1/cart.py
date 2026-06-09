"""Shopping cart endpoints."""

from typing import Dict, List

from fastapi import APIRouter, Depends, Request, status
from sqlalchemy.ext.asyncio import AsyncSession

from app.api.deps import get_current_user
from app.core.limiter import limiter
from app.db.session import get_db
from app.models.user import User
from app.schemas.cart import AddToCartRequest, CartItemOut, UpdateCartRequest
from app.services import cart_service

router = APIRouter(prefix="/cart", tags=["cart"])


@router.get(
    "/count",
    response_model=Dict,
    summary="Get the number of items in the cart",
)
async def get_cart_count(
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> Dict:
    count = await cart_service.get_cart_count(db, current_user.id)
    return {"count": count}


@router.get(
    "",
    response_model=List[CartItemOut],
    summary="List all items in the cart",
)
async def get_cart(
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> List[CartItemOut]:
    return await cart_service.get_cart(db, current_user.id)


@router.post(
    "",
    response_model=CartItemOut,
    status_code=status.HTTP_201_CREATED,
    summary="Add an item to the cart",
)
@limiter.limit("60/minute")  # prevent cart spam / bot flooding
async def add_to_cart(
    request: Request,
    req: AddToCartRequest,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> CartItemOut:
    return await cart_service.add_to_cart(db, current_user.id, req)


@router.patch(
    "/{item_id}",
    response_model=CartItemOut,
    summary="Update the quantity of a cart item",
)
@limiter.limit("60/minute")
async def update_cart_item(
    request: Request,
    item_id: int,
    req: UpdateCartRequest,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> CartItemOut:
    return await cart_service.update_cart_item(db, current_user.id, item_id, req)


@router.delete(
    "/{item_id}",
    status_code=status.HTTP_204_NO_CONTENT,
    summary="Remove a single item from the cart",
)
async def remove_cart_item(
    item_id: int,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> None:
    await cart_service.remove_cart_item(db, current_user.id, item_id)


@router.delete(
    "",
    status_code=status.HTTP_204_NO_CONTENT,
    summary="Clear all items from the cart",
)
async def clear_cart(
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> None:
    await cart_service.clear_cart(db, current_user.id)
