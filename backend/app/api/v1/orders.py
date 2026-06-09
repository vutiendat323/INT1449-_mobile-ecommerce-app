"""Order endpoints."""

from typing import List

from fastapi import APIRouter, Depends, Request, status
from sqlalchemy.ext.asyncio import AsyncSession

from app.api.deps import get_current_user
from app.core.limiter import limiter
from app.db.session import get_db
from app.models.user import User
from app.schemas.order import OrderListItem, OrderOut, PlaceOrderRequest
from app.services import order_service

router = APIRouter(prefix="/orders", tags=["orders"])


@router.post(
    "",
    response_model=OrderOut,
    status_code=status.HTTP_201_CREATED,
    summary="Place a new order from cart",
)
@limiter.limit("10/minute")  # prevent order spam / click-jacking
async def place_order(
    request: Request,
    req: PlaceOrderRequest,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> OrderOut:
    return await order_service.place_order(db, current_user.id, req)


@router.get(
    "",
    response_model=List[OrderListItem],
    summary="List all orders for the current user",
)
async def get_orders(
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> List[OrderListItem]:
    return await order_service.get_orders(db, current_user.id)


@router.get(
    "/{order_id}",
    response_model=OrderOut,
    summary="Get a specific order by ID",
)
async def get_order(
    order_id: int,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> OrderOut:
    return await order_service.get_order(db, current_user.id, order_id)


@router.patch(
    "/{order_id}/cancel",
    response_model=OrderOut,
    summary="Cancel an order (Ordered or Confirmed only)",
)
@limiter.limit("5/minute")  # prevent cancel/re-order abuse
async def cancel_order(
    request: Request,
    order_id: int,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> OrderOut:
    return await order_service.cancel_order(db, current_user.id, order_id)
