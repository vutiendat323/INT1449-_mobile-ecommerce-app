from typing import Any, Generic, Type, TypeVar

from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession

from app.db.base import Base

ModelT = TypeVar("ModelT", bound=Base)


class BaseRepository(Generic[ModelT]):
    """Async generic repository providing basic CRUD operations.

    Subclasses receive a concrete *model* class at construction time so
    that the generic ``select(self._model)`` pattern stays DRY.
    """

    def __init__(self, db: AsyncSession, model: Type[ModelT]) -> None:
        self._db = db
        self._model = model

    # ------------------------------------------------------------------
    # Read
    # ------------------------------------------------------------------
    async def get_by_id(self, id: int) -> ModelT | None:
        """Return the row with *id* or ``None`` if it does not exist."""
        result = await self._db.execute(
            select(self._model).where(self._model.id == id)  # type: ignore[attr-defined]
        )
        return result.scalars().first()

    # ------------------------------------------------------------------
    # Write
    # ------------------------------------------------------------------
    async def create(self, data: dict[str, Any]) -> ModelT:
        """Persist a new row built from *data* and return the ORM instance."""
        instance = self._model(**data)
        self._db.add(instance)
        await self._db.flush()   # populate server-side defaults (id, created_at, …)
        await self._db.refresh(instance)
        return instance

    async def update(self, instance: ModelT, data: dict[str, Any]) -> ModelT:
        """Apply *data* to *instance* in place, flush, and return it."""
        for key, value in data.items():
            setattr(instance, key, value)
        self._db.add(instance)
        await self._db.flush()
        await self._db.refresh(instance)
        return instance

    async def delete(self, instance: ModelT) -> None:
        """Delete *instance* from the database."""
        await self._db.delete(instance)
        await self._db.flush()
