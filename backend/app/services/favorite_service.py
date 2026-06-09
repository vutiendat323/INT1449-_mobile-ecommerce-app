"""Favorite business logic."""

from typing import Dict, List

from sqlalchemy.ext.asyncio import AsyncSession

from app.core.exceptions import NotFoundException
from app.repositories.favorite_repo import FavoriteRepository
from app.repositories.product_repo import ProductRepository
from app.schemas.product import ProductListItem


async def get_favorites(
    db: AsyncSession, user_id: int, page: int = 1, limit: int = 20
) -> List[ProductListItem]:
    """Return the products the user has favorited (paginated)."""
    repo = FavoriteRepository(db)
    favorites = await repo.get_user_favorites(user_id, page=page, limit=limit)
    return [ProductListItem.model_validate(fav.product) for fav in favorites]


async def get_favorite_ids(db: AsyncSession, user_id: int) -> List[int]:
    """Return the product IDs the user has favorited."""
    repo = FavoriteRepository(db)
    return await repo.get_favorite_ids(user_id)


async def add_favorite(
    db: AsyncSession, user_id: int, product_id: int
) -> None:
    """Add a product to favorites; idempotent (no error if already favorited)."""
    prod_repo = ProductRepository(db)
    product = await prod_repo.get_by_id(product_id)
    if product is None:
        raise NotFoundException(f"Product {product_id} not found")

    fav_repo = FavoriteRepository(db)
    existing = await fav_repo.get(user_id, product_id)
    if existing is None:
        await fav_repo.create({"user_id": user_id, "product_id": product_id})


async def remove_favorite(
    db: AsyncSession, user_id: int, product_id: int
) -> None:
    """Remove a product from favorites; raises 404 if not favorited."""
    repo = FavoriteRepository(db)
    favorite = await repo.get(user_id, product_id)
    if favorite is None:
        raise NotFoundException(
            f"Product {product_id} is not in your favorites"
        )
    await repo.delete(favorite)


async def toggle_favorite(
    db: AsyncSession, user_id: int, product_id: int
) -> Dict:
    """Toggle favorite status; returns {"favorited": bool}."""
    prod_repo = ProductRepository(db)
    product = await prod_repo.get_by_id(product_id)
    if product is None:
        raise NotFoundException(f"Product {product_id} not found")

    fav_repo = FavoriteRepository(db)
    existing = await fav_repo.get(user_id, product_id)

    if existing is None:
        await fav_repo.create({"user_id": user_id, "product_id": product_id})
        return {"favorited": True}
    else:
        await fav_repo.delete(existing)
        return {"favorited": False}
