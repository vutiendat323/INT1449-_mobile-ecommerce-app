"""Auth & user-profile endpoints.

Controller layer: thin wrappers that validate input via Pydantic, delegate
all business logic to ``auth_service``, and return a standardised response.
"""

from fastapi import APIRouter, BackgroundTasks, Depends, Request, status
from app.services import email_service
from sqlalchemy.ext.asyncio import AsyncSession

from app.api.deps import get_current_user
from app.core.limiter import limiter
from app.db.session import get_db
from app.models.user import User
from app.schemas.auth import ForgotPasswordRequest, LoginRequest, RefreshRequest, RegisterRequest, ResetPasswordRequest, SocialLoginRequest, TokenResponse
from app.schemas.common import StandardResponse
from app.schemas.user import ChangePasswordRequest, UpdateProfileRequest, UserProfile
from app.services import auth_service

router = APIRouter(prefix="/auth", tags=["auth"])


# ---------------------------------------------------------------------------
# Registration
# ---------------------------------------------------------------------------
@router.post(
    "/register",
    response_model=TokenResponse,
    status_code=status.HTTP_201_CREATED,
    summary="Register a new user account",
)
@limiter.limit("3/minute")
async def register(
    request: Request,
    req: RegisterRequest,
    db: AsyncSession = Depends(get_db),
) -> TokenResponse:
    return await auth_service.register(db, req)


# ---------------------------------------------------------------------------
# Login
# ---------------------------------------------------------------------------
@router.post(
    "/login",
    response_model=TokenResponse,
    status_code=status.HTTP_200_OK,
    summary="Authenticate and obtain a JWT access token",
)
@limiter.limit("5/minute")
async def login(
    request: Request,
    req: LoginRequest,
    db: AsyncSession = Depends(get_db),
) -> TokenResponse:
    return await auth_service.login(db, req)


# ---------------------------------------------------------------------------
# Google Sign-In — verify ID token, create/link account, issue our own JWT
# ---------------------------------------------------------------------------
@router.post(
    "/google",
    response_model=TokenResponse,
    status_code=status.HTTP_200_OK,
    summary="Authenticate with a Google ID token",
)
@limiter.limit("10/minute")
async def google_login(
    request: Request,
    req: SocialLoginRequest,
    db: AsyncSession = Depends(get_db),
) -> TokenResponse:
    return await auth_service.google_login(db, req)


# ---------------------------------------------------------------------------
# Refresh — exchange a refresh token for a new access+refresh pair
# ---------------------------------------------------------------------------
@router.post(
    "/refresh",
    response_model=TokenResponse,
    status_code=status.HTTP_200_OK,
    summary="Exchange a refresh token for a new token pair",
)
@limiter.limit("10/minute")
async def refresh(
    request: Request,
    req: RefreshRequest,
    db: AsyncSession = Depends(get_db),
) -> TokenResponse:
    return await auth_service.refresh_tokens(db, req)


# ---------------------------------------------------------------------------
# Forgot password
# ---------------------------------------------------------------------------
@router.post(
    "/forgot-password",
    response_model=StandardResponse,
    status_code=status.HTTP_200_OK,
    summary="Request a password reset link",
)
@limiter.limit("3/minute")
async def forgot_password(
    request: Request,
    req: ForgotPasswordRequest,
    background_tasks: BackgroundTasks,
    db: AsyncSession = Depends(get_db),
) -> StandardResponse:
    email, otp = await auth_service.forgot_password(db, req)
    # Send email in the background — response returns immediately, SMTP runs after.
    if otp is not None:
        background_tasks.add_task(email_service.send_reset_otp, email, otp)
    return StandardResponse(message=email)


# ---------------------------------------------------------------------------
# Reset password (verify OTP + set new password)
# ---------------------------------------------------------------------------
@router.post(
    "/reset-password",
    response_model=StandardResponse,
    status_code=status.HTTP_200_OK,
    summary="Verify OTP and set a new password",
)
@limiter.limit("5/minute")
async def reset_password(
    request: Request,
    req: ResetPasswordRequest,
    db: AsyncSession = Depends(get_db),
) -> StandardResponse:
    await auth_service.reset_password(db, req)
    return StandardResponse(message="Đặt lại mật khẩu thành công")


# ---------------------------------------------------------------------------
# Profile — GET
# ---------------------------------------------------------------------------
@router.get(
    "/me",
    response_model=UserProfile,
    status_code=status.HTTP_200_OK,
    summary="Retrieve the authenticated user's profile",
)
async def get_me(
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> UserProfile:
    return await auth_service.get_profile(db, current_user.id)


# ---------------------------------------------------------------------------
# Profile — UPDATE
# ---------------------------------------------------------------------------
@router.put(
    "/me",
    response_model=UserProfile,
    status_code=status.HTTP_200_OK,
    summary="Update the authenticated user's profile",
)
async def update_me(
    req: UpdateProfileRequest,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> UserProfile:
    return await auth_service.update_profile(db, current_user.id, req)


# ---------------------------------------------------------------------------
# Change password
# ---------------------------------------------------------------------------
@router.put(
    "/me/password",
    response_model=StandardResponse,
    status_code=status.HTTP_200_OK,
    summary="Change the authenticated user's password",
)
async def change_password(
    req: ChangePasswordRequest,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> StandardResponse:
    await auth_service.change_password(db, current_user.id, req)
    return StandardResponse(message="Password updated successfully")
