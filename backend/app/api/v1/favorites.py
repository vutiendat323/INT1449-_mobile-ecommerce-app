"""Favorites endpoints."""

from typing import Dict, List

from fastapi import APIRouter, Depends, Query, status
from sqlalchemy.ext.asyncio import AsyncSession

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models.user import User
from app.schemas.product import ProductListItem
from app.services import favorite_service

router = APIRouter(prefix="/favorites", tags=["favorites"])


@router.get(
    "",
    response_model=List[ProductListItem],
    summary="List the user's favorite products",
)
async def get_favorites(
    page: int = Query(1, ge=1),
    limit: int = Query(20, ge=1, le=100),
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> List[ProductListItem]:
    return await favorite_service.get_favorites(db, current_user.id, page=page, limit=limit)


@router.get(
    "/ids",
    response_model=List[int],
    summary="Get IDs of the user's favorite products",
)
async def get_favorite_ids(
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> List[int]:
    return await favorite_service.get_favorite_ids(db, current_user.id)


@router.post(
    "/{product_id}",
    response_model=Dict,
    status_code=status.HTTP_201_CREATED,
    summary="Add a product to favorites",
)
async def add_favorite(
    product_id: int,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> Dict:
    await favorite_service.add_favorite(db, current_user.id, product_id)
    return {"favorited": True}


@router.delete(
    "/{product_id}",
    status_code=status.HTTP_204_NO_CONTENT,
    summary="Remove a product from favorites",
)
async def remove_favorite(
    product_id: int,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> None:
    await favorite_service.remove_favorite(db, current_user.id, product_id)


@router.post(
    "/{product_id}/toggle",
    response_model=Dict,
    summary="Toggle favorite status for a product",
)
async def toggle_favorite(
    product_id: int,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> Dict:
    return await favorite_service.toggle_favorite(db, current_user.id, product_id)
