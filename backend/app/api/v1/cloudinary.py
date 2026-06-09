"""Cloudinary Signed Direct Upload helpers.

Flow:
  1. Frontend calls GET /cloudinary/signature?folder=... to get signed params.
  2. Frontend POSTs the file + signed params DIRECTLY to Cloudinary CDN.
  3. Cloudinary returns the secure_url which the frontend stores in the DB.

No file bytes ever pass through this server — only a tiny HMAC signature.
"""

import hashlib
import time
from typing import Optional

from fastapi import APIRouter, Depends
from pydantic import BaseModel

from app.api.deps import get_current_user
from app.core.config import settings
from app.core.exceptions import BadRequestException
from app.models.user import User

router = APIRouter(prefix="/cloudinary", tags=["cloudinary"])


class SignatureResponse(BaseModel):
    signature: str
    timestamp: int
    api_key: str
    cloud_name: str
    folder: str
    upload_url: str
    # Eager transformation applied on upload (thumbnail + WebP)
    eager: str
    eager_async: bool


class DestroyRequest(BaseModel):
    public_id: str


class DestroyResponse(BaseModel):
    result: str


def _sign(params: dict[str, str], api_secret: str) -> str:
    """SHA-1 sign Cloudinary params (alphabetical, no api_key/file/resource_type/type)."""
    excluded = {"api_key", "file", "resource_type", "type"}
    body = "&".join(
        f"{k}={v}"
        for k, v in sorted(params.items())
        if k not in excluded and v is not None
    )
    return hashlib.sha1(f"{body}{api_secret}".encode()).hexdigest()


@router.get(
    "/signature",
    response_model=SignatureResponse,
    summary="Get signed params for a direct Cloudinary upload",
)
async def get_upload_signature(
    folder: Optional[str] = "kutuku/products",
    _user: User = Depends(get_current_user),
) -> SignatureResponse:
    """Return the timestamp + HMAC signature needed for a signed direct upload.

    The client should POST these params (plus the file) directly to:
      https://api.cloudinary.com/v1_1/{cloud_name}/image/upload
    """
    if not settings.CLOUDINARY_API_SECRET:
        raise BadRequestException("Cloudinary is not configured on this server")

    # Sanitise folder — allow only alphanumeric, slash, underscore, hyphen
    safe_folder = "".join(c for c in (folder or "kutuku/misc") if c.isalnum() or c in "/_-")
    if not safe_folder:
        safe_folder = "kutuku/misc"

    ts = int(time.time())
    eager_transformation = "c_fill,w_800,h_800,q_auto,f_auto"

    params: dict[str, str] = {
        "folder": safe_folder,
        "timestamp": str(ts),
        "eager": eager_transformation,
        "eager_async": "false",
    }

    sig = _sign(params, settings.CLOUDINARY_API_SECRET)

    return SignatureResponse(
        signature=sig,
        timestamp=ts,
        api_key=settings.CLOUDINARY_API_KEY,
        cloud_name=settings.CLOUDINARY_CLOUD_NAME,
        folder=safe_folder,
        upload_url=f"https://api.cloudinary.com/v1_1/{settings.CLOUDINARY_CLOUD_NAME}/image/upload",
        eager=eager_transformation,
        eager_async=False,
    )


@router.post(
    "/destroy",
    response_model=DestroyResponse,
    summary="Delete an asset from Cloudinary by public_id",
)
async def destroy_asset(
    req: DestroyRequest,
    _user: User = Depends(get_current_user),
) -> DestroyResponse:
    """Generate a signed destroy request and execute it server-side.

    This keeps the API secret off the client entirely.
    Uses httpx (async) to call the Cloudinary destroy endpoint.
    """
    try:
        import httpx  # optional dep — only needed for destroy
    except ImportError:
        raise BadRequestException("httpx not installed; cannot delete from Cloudinary")

    if not settings.CLOUDINARY_API_SECRET:
        raise BadRequestException("Cloudinary is not configured")

    ts = int(time.time())
    params = {"public_id": req.public_id, "timestamp": str(ts)}
    sig = _sign(params, settings.CLOUDINARY_API_SECRET)

    async with httpx.AsyncClient(timeout=10) as client:
        resp = await client.post(
            f"https://api.cloudinary.com/v1_1/{settings.CLOUDINARY_CLOUD_NAME}/image/destroy",
            data={
                "public_id": req.public_id,
                "timestamp": ts,
                "api_key": settings.CLOUDINARY_API_KEY,
                "signature": sig,
            },
        )

    data = resp.json()
    return DestroyResponse(result=data.get("result", "error"))
