"""Authentication & user-profile business logic.

All public functions accept an ``AsyncSession`` as their first argument and
delegate every DB operation to :class:`UserRepository`.  No raw SQL or
SQLAlchemy constructs live here.
"""

import random
import re
import string
from datetime import datetime, timedelta, timezone

from fastapi.concurrency import run_in_threadpool
from google.auth.exceptions import GoogleAuthError
from google.auth.transport import requests as google_requests
from google.oauth2 import id_token as google_id_token
from sqlalchemy.exc import IntegrityError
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
from app.schemas.auth import ForgotPasswordRequest, LoginRequest, RefreshRequest, RegisterRequest, ResetPasswordRequest, SocialLoginRequest, TokenResponse
from app.schemas.user import ChangePasswordRequest, UpdateProfileRequest, UserProfile
from app.services import email_service

_GOOGLE_ISSUERS = ("accounts.google.com", "https://accounts.google.com")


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

    # ``hashed_password is None`` for social-only accounts (no local password set):
    # treat as invalid credentials instead of letting bcrypt choke on None.
    if user is None or user.hashed_password is None or not verify_password(
        req.password, user.hashed_password
    ):
        raise UnauthorizedException("Invalid email or password")

    if not user.is_active:
        raise UnauthorizedException("Account is disabled")

    return _build_token_response(user)


# ---------------------------------------------------------------------------
# Social login (Google now; Facebook reuses _social_login later)
# ---------------------------------------------------------------------------
def _verify_google_id_token(token: str) -> dict:
    """Verify a Google ID token's signature, expiry and audience.

    Blocking (fetches Google's public certs) — call via ``run_in_threadpool``.
    Raises ``ValueError`` on any verification failure.
    """
    request = google_requests.Request()
    return google_id_token.verify_oauth2_token(token, request, settings.GOOGLE_CLIENT_ID)


async def _generate_unique_username(repo: UserRepository, email: str) -> str:
    """Derive a unique username from the email local-part for a new social account."""
    base = re.sub(r"[^a-zA-Z0-9_.]", "", email.split("@", 1)[0]) or "user"
    base = base[:50]
    if len(base) < 3:
        base = (base + "user")[:50]
    if not await repo.username_exists(base):
        return base
    for i in range(1, 100000):
        candidate = f"{base}{i}"[:64]
        if not await repo.username_exists(candidate):
            return candidate
    raise ConflictException("Could not generate a unique username")


async def _social_login(
    db: AsyncSession,
    *,
    provider: str,
    sub: str,
    email: str,
    email_verified: bool,
    full_name: str | None = None,
    avatar_url: str | None = None,
) -> TokenResponse:
    """Resolve a social identity to a local account and issue a token pair.

    1. Already linked to (provider, sub) → log in.
    2. Email matches an existing account → auto-link the provider and log in
       (existing password, if any, is preserved). Only allowed when the
       provider asserts the email is verified, otherwise this would let anyone
       who controls an *unverified* address take over the matching account.
    3. Otherwise → create a new social-only account.
    """
    repo = UserRepository(db)

    user = await repo.get_by_provider(provider, sub)
    if user is not None:
        if not user.is_active:
            raise UnauthorizedException("Account is disabled")
        return _build_token_response(user)

    # Not linked yet. Refuse to trust an unverified email for matching/creation.
    if not email_verified:
        raise UnauthorizedException("Email address is not verified by the provider")

    existing = await repo.get_by_email(email)
    if existing is not None:
        if not existing.is_active:
            raise UnauthorizedException("Account is disabled")
        # Auto-link: attach the provider identity to the existing account.
        updates: dict = {"auth_provider": provider, "provider_sub": sub}
        if avatar_url and not existing.avatar_url:
            updates["avatar_url"] = avatar_url
        user = await repo.update(existing, updates)
        return _build_token_response(user)

    # Brand-new account. Guard against a concurrent first login racing us to the
    # same email/username unique constraint: on conflict, roll back and re-fetch.
    try:
        user = await repo.create(
            {
                "username": await _generate_unique_username(repo, email),
                "email": email,
                "hashed_password": None,
                "full_name": full_name,
                "avatar_url": avatar_url,
                "auth_provider": provider,
                "provider_sub": sub,
                "is_active": True,
            }
        )
    except IntegrityError:
        await db.rollback()
        user = await repo.get_by_provider(provider, sub) or await repo.get_by_email(email)
        if user is None:
            raise
        if not user.is_active:
            raise UnauthorizedException("Account is disabled")

    return _build_token_response(user)


async def google_login(db: AsyncSession, req: SocialLoginRequest) -> TokenResponse:
    """Verify a Google ID token and log the user in (creating/linking as needed).

    Raises
    ------
    BadRequestException
        If Google login is not configured on the server.
    UnauthorizedException
        If the ID token is invalid, expired, has the wrong audience/issuer, or
        is missing required claims.
    """
    if not settings.GOOGLE_CLIENT_ID:
        raise BadRequestException("Google login is not configured")

    try:
        payload = await run_in_threadpool(_verify_google_id_token, req.id_token)
    except (ValueError, GoogleAuthError):
        # Bad signature/expiry/audience, or a transport error fetching Google's
        # certs — either way the token can't be trusted. Treat as unauthorized.
        raise UnauthorizedException("Invalid Google ID token")

    if payload.get("iss") not in _GOOGLE_ISSUERS:
        raise UnauthorizedException("Invalid Google ID token issuer")

    sub = payload.get("sub")
    email = payload.get("email")
    if not sub or not email:
        raise UnauthorizedException("Google ID token is missing required claims")

    return await _social_login(
        db,
        provider="google",
        sub=sub,
        email=email,
        email_verified=bool(payload.get("email_verified")),
        full_name=payload.get("name"),
        avatar_url=payload.get("picture"),
    )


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

    # Social-only accounts have no current password to verify against.
    if user.hashed_password is None:
        raise BadRequestException(
            "This account has no password. Use 'Forgot password' to set one."
        )

    if not verify_password(req.current_password, user.hashed_password):
        raise UnauthorizedException("Current password is incorrect")

    await repo.update(user, {"hashed_password": hash_password(req.new_password)})
