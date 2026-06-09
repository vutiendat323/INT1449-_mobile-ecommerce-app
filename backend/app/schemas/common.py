from typing import Any, Optional

from pydantic import BaseModel


class StandardResponse(BaseModel):
    """Generic success envelope used by endpoints that return structured data."""

    success: bool = True
    message: str = "OK"
    data: Optional[Any] = None


class ErrorResponse(BaseModel):
    """Uniform error shape returned by all exception handlers."""

    success: bool = False
    code: str
    message: str
