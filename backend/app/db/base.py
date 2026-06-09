from sqlalchemy.orm import DeclarativeBase


class Base(DeclarativeBase):
    """Shared declarative base for all SQLAlchemy models.

    Import all model modules here so that Alembic's autogenerate can
    discover every table when it inspects ``Base.metadata``.
    """
    pass


# ---------------------------------------------------------------------------
# Model imports — must come AFTER the Base class definition to avoid circular
# imports.  Add every new model module here.
# ---------------------------------------------------------------------------
from app.models import user  # noqa: F401, E402
from app.models import category  # noqa: F401, E402
from app.models import product  # noqa: F401, E402
from app.models import address  # noqa: F401, E402
from app.models import cart  # noqa: F401, E402
from app.models import order  # noqa: F401, E402
from app.models import favorite  # noqa: F401, E402
