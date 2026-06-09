from datetime import datetime
from typing import Optional

from pydantic import BaseModel, ConfigDict, Field


class ReviewCreate(BaseModel):
    order_id: int
    product_id: int
    rating: int = Field(ge=1, le=5)
    comment: Optional[str] = Field(default=None, max_length=1000)


class ReviewOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    user_id: int
    product_id: Optional[int]
    order_id: Optional[int]
    rating: int
    comment: Optional[str]
    created_at: datetime
    user_name: Optional[str] = None


class ProductReviewStats(BaseModel):
    avg_rating: float
    total: int
    distribution: dict[int, int]  # {5: N, 4: N, 3: N, 2: N, 1: N}


class ProductReviewsOut(BaseModel):
    stats: ProductReviewStats
    items: list[ReviewOut]
    page: int
    limit: int


class AdminReviewOut(ReviewOut):
    product_title: Optional[str] = None
    user_email: Optional[str] = None
