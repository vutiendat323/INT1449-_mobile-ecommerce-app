from fastapi import Depends
from fastapi.security import OAuth2PasswordBearer
from sqlalchemy.ext.asyncio import AsyncSession

from app.core.exceptions import UnauthorizedException
from app.core.security import decode_token
from app.db.session import get_db
from app.models.user import User
from app.repositories.user_repo import UserRepository

# The tokenUrl points at the login endpoint so the interactive Swagger UI
# can fetch a token and send it automatically.
oauth2_scheme = OAuth2PasswordBearer(tokenUrl="/api/v1/auth/login")


async def get_current_user(
    token: str = Depends(oauth2_scheme),
    db: AsyncSession = Depends(get_db),
) -> User:
    """FastAPI dependency that validates the Bearer token and returns the
    corresponding :class:`User` ORM instance.

    Raises
    ------
    UnauthorizedException
        If the token is missing, malformed, expired, or the user no longer
        exists.
    """
    payload = decode_token(token)
    if payload is None:
        raise UnauthorizedException("Token is invalid or expired")

    if payload.get("type") != "access":
        raise UnauthorizedException("A non-access token was used for authentication")

    user_id_raw = payload.get("sub")
    if user_id_raw is None:
        raise UnauthorizedException("Token payload is missing 'sub' claim")

    try:
        user_id = int(user_id_raw)
    except (TypeError, ValueError):
        raise UnauthorizedException("Token 'sub' claim is not a valid user ID")

    repo = UserRepository(db)
    user = await repo.get_by_id(user_id)
    if user is None:
        raise UnauthorizedException("User associated with this token no longer exists")

    if not user.is_active:
        raise UnauthorizedException("User account is disabled")

    return user
