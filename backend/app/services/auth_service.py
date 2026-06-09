"""Authentication & user-profile business logic.

All public functions accept an ``AsyncSession`` as their first argument and
delegate every DB operation to :class:`UserRepository`.  No raw SQL or
SQLAlchemy constructs live here.
"""

import random
import string
from datetime import datetime, timedelta, timezone

from sqlalchemy.ext.asyncio import AsyncSession

from app.core.config import settings
from app.core.exceptions import (
    BadRequestException,
    ConflictException,
    NotFoundException,
    UnauthorizedException,
)
from app.core.security import (
    create_access_token,
    create_refresh_token,
    decode_token,
    hash_password,
    verify_password,
)
from app.repositories.user_repo import UserRepository
from app.schemas.auth import ForgotPasswordRequest, LoginRequest, RefreshRequest, RegisterRequest, ResetPasswordRequest, TokenResponse
from app.schemas.user import ChangePasswordRequest, UpdateProfileRequest, UserProfile
from app.services import email_service


# ---------------------------------------------------------------------------
# Helpers
# ---------------------------------------------------------------------------
def _build_token_response(user) -> TokenResponse:  # type: ignore[return]
    claims = {"sub": str(user.id)}
    return TokenResponse(
        access_token=create_access_token(claims),
        refresh_token=create_refresh_token(claims),
        token_type="bearer",
        expires_in=settings.ACCESS_TOKEN_EXPIRE_MINUTES * 60,
        user_id=user.id,
        username=user.username,
        email=user.email,
    )


async def refresh_tokens(db: AsyncSession, req: RefreshRequest) -> TokenResponse:
    """Validate a refresh token and issue a fresh access+refresh pair (rotation).

    Raises
    ------
    UnauthorizedException
        If the token is missing/expired, is not a refresh token, or the user is
        gone/disabled.
    """
    payload = decode_token(req.refresh_token)
    if payload is None or payload.get("type") != "refresh":
        raise UnauthorizedException("Invalid or expired refresh token")
    try:
        user_id = int(payload.get("sub"))
    except (TypeError, ValueError):
        raise UnauthorizedException("Invalid refresh token")

    repo = UserRepository(db)
    user = await repo.get_by_id(user_id)
    if user is None or not user.is_active:
        raise UnauthorizedException("User no longer exists or is disabled")
    return _build_token_response(user)


# ---------------------------------------------------------------------------
# Auth operations
# ---------------------------------------------------------------------------
async def register(db: AsyncSession, req: RegisterRequest) -> TokenResponse:
    """Create a new user account and return an access token.

    Raises
    ------
    ConflictException
        If the email or username is already taken.
    """
    repo = UserRepository(db)

    if await repo.email_exists(req.email):
        raise ConflictException(f"Email '{req.email}' is already registered")

    if await repo.username_exists(req.username):
        raise ConflictException(f"Username '{req.username}' is already taken")

    user = await repo.create(
        {
            "username": req.username,
            "email": req.email,
            "hashed_password": hash_password(req.password),
            "full_name": req.full_name,
            "is_active": True,
        }
    )
    return _build_token_response(user)


async def login(db: AsyncSession, req: LoginRequest) -> TokenResponse:
    """Validate credentials and return an access token.

    Raises
    ------
    UnauthorizedException
        If the email is not found or the password is wrong.
    """
    repo = UserRepository(db)
    user = await repo.get_by_email(req.email)

    if user is None or not verify_password(req.password, user.hashed_password):
        raise UnauthorizedException("Invalid email or password")

    if not user.is_active:
        raise UnauthorizedException("Account is disabled")

    return _build_token_response(user)


# ---------------------------------------------------------------------------
# Profile operations
# ---------------------------------------------------------------------------
async def get_profile(db: AsyncSession, user_id: int) -> UserProfile:
    """Return the profile of the user identified by *user_id*.

    Raises
    ------
    NotFoundException
        If no user with *user_id* exists.
    """
    repo = UserRepository(db)
    user = await repo.get_by_id(user_id)
    if user is None:
        raise NotFoundException("User not found")
    return UserProfile.model_validate(user)


async def update_profile(
    db: AsyncSession, user_id: int, req: UpdateProfileRequest
) -> UserProfile:
    """Update mutable profile fields and return the updated profile.

    Only the fields provided in the request (non-None) are changed.

    Raises
    ------
    NotFoundException
        If no user with *user_id* exists.
    """
    repo = UserRepository(db)
    user = await repo.get_by_id(user_id)
    if user is None:
        raise NotFoundException("User not found")

    # Only update fields that were explicitly provided
    update_data = req.model_dump(exclude_none=True)
    if update_data:
        user = await repo.update(user, update_data)

    return UserProfile.model_validate(user)


async def forgot_password(
    db: AsyncSession, req: ForgotPasswordRequest
) -> tuple[str, str | None]:
    """Generate a 6-digit OTP and persist it.

    Returns (email, otp_or_None).  The caller is responsible for sending the
    email asynchronously (via BackgroundTasks) so the HTTP response is not
    delayed by SMTP latency.  Always returns success to prevent email enumeration.
    """
    repo = UserRepository(db)
    user = await repo.get_by_email(req.email)
    if user is None:
        return req.email, None

    otp = "".join(random.choices(string.digits, k=6))
    expires_at = datetime.now(timezone.utc) + timedelta(minutes=15)
    await repo.update(user, {
        "reset_otp": otp,
        "reset_otp_expires_at": expires_at,
    })
    return req.email, otp


async def reset_password(db: AsyncSession, req: ResetPasswordRequest) -> None:
    """Verify OTP and set the new password.

    Raises
    ------
    BadRequestException
        If the OTP is wrong, expired, or the email does not exist.
    """
    repo = UserRepository(db)
    user = await repo.get_by_email(req.email)

    # Basic existence checks first
    if user is None or user.reset_otp is None or user.reset_otp_expires_at is None:
        raise BadRequestException("Mã OTP không hợp lệ hoặc chưa được yêu cầu.")

    # Check expiry BEFORE OTP match — gives a clearer "expired" message
    expires = user.reset_otp_expires_at
    if expires.tzinfo is None:
        expires = expires.replace(tzinfo=timezone.utc)
    if datetime.now(timezone.utc) > expires:
        raise BadRequestException("Mã OTP đã hết hạn. Vui lòng nhấn 'Gửi lại mã'.")

    # Now check OTP correctness
    if user.reset_otp != req.otp:
        raise BadRequestException("Mã OTP không đúng. Vui lòng kiểm tra lại email.")

    await repo.update(user, {
        "hashed_password": hash_password(req.new_password),
        "reset_otp": None,
        "reset_otp_expires_at": None,
    })


async def change_password(
    db: AsyncSession, user_id: int, req: ChangePasswordRequest
) -> None:
    """Change the user's password after verifying the current one.

    Raises
    ------
    NotFoundException
        If no user with *user_id* exists.
    BadRequestException
        If *new_password* and *confirm_password* do not match.
    UnauthorizedException
        If *current_password* does not match the stored hash.
    """
    repo = UserRepository(db)
    user = await repo.get_by_id(user_id)
    if user is None:
        raise NotFoundException("User not found")

    # Validate that the two new-password fields agree
    try:
        req.validate_match()
    except ValueError as exc:
        raise BadRequestException(str(exc)) from exc

    if not verify_password(req.current_password, user.hashed_password):
        raise UnauthorizedException("Current password is incorrect")

    await repo.update(user, {"hashed_password": hash_password(req.new_password)})
