"""Review endpoints."""

from typing import List

from fastapi import APIRouter, Depends, Query, Request, status
from sqlalchemy import func, select, update
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy.orm import selectinload

from app.api.deps import get_current_user
from app.core.exceptions import BadRequestException, ConflictException, NotFoundException
from app.core.limiter import limiter
from app.db.session import get_db
from app.models.order import Order, OrderItem
from app.models.product import Product
from app.models.review import Review
from app.models.user import User
from app.schemas.review import ProductReviewStats, ProductReviewsOut, ReviewCreate, ReviewOut

router = APIRouter(tags=["reviews"])


# ---------------------------------------------------------------------------
# Helpers
# ---------------------------------------------------------------------------

async def _recalculate_product_stats(db: AsyncSession, product_id: int) -> None:
    """Recompute product.rating (avg) and product.review_count from reviews."""
    result = await db.execute(
        select(
            func.avg(Review.rating).label("avg_r"),
            func.count(Review.id).label("cnt"),
        ).where(Review.product_id == product_id)
    )
    row = result.one()
    avg_r = float(row.avg_r or 0.0)
    cnt = int(row.cnt or 0)

    await db.execute(
        update(Product)
        .where(Product.id == product_id)
        .values(rating=round(avg_r, 2), review_count=cnt)
    )


def _to_review_out(review: Review) -> ReviewOut:
    user_name = None
    if review.user:
        user_name = review.user.full_name or review.user.username
    return ReviewOut(
        id=review.id,
        user_id=review.user_id,
        product_id=review.product_id,
        order_id=review.order_id,
        rating=review.rating,
        comment=review.comment,
        created_at=review.created_at,
        user_name=user_name,
    )


# ---------------------------------------------------------------------------
# Submit a review
# ---------------------------------------------------------------------------

@router.post(
    "/reviews",
    response_model=ReviewOut,
    status_code=status.HTTP_201_CREATED,
    summary="Submit a review for a delivered order",
)
@limiter.limit("10/minute")  # prevent review spam
async def submit_review(
    request: Request,
    body: ReviewCreate,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> ReviewOut:
    # Verify order belongs to user and is Delivered
    order_result = await db.execute(
        select(Order)
        .where(Order.id == body.order_id, Order.user_id == current_user.id)
        .options(selectinload(Order.items))
    )
    order = order_result.scalars().first()
    if order is None:
        raise NotFoundException("Order not found")
    if order.status != "Delivered":
        raise BadRequestException("You can only review delivered orders")

    # Verify product is in the order
    product_in_order = any(
        item.product_id == body.product_id for item in order.items
    )
    if not product_in_order:
        raise BadRequestException("Product is not part of this order")

    # Check for duplicate review (same user + order)
    dup = await db.execute(
        select(Review).where(
            Review.user_id == current_user.id,
            Review.order_id == body.order_id,
        )
    )
    if dup.scalars().first() is not None:
        raise ConflictException("You have already reviewed this order")

    review = Review(
        user_id=current_user.id,
        product_id=body.product_id,
        order_id=body.order_id,
        rating=body.rating,
        comment=body.comment or None,
    )
    db.add(review)
    await db.flush()  # assigns review.id

    await _recalculate_product_stats(db, body.product_id)
    await db.commit()

    # Re-fetch with all columns + user relationship eagerly loaded.
    # After commit(), every ORM attribute is expired; accessing any of them
    # (including created_at) triggers lazy IO which fails in async context.
    fresh = await db.execute(
        select(Review)
        .where(Review.id == review.id)
        .options(selectinload(Review.user))
    )
    return _to_review_out(fresh.scalars().one())


# ---------------------------------------------------------------------------
# List reviews for a product (public)
# ---------------------------------------------------------------------------

@router.get(
    "/products/{product_id}/reviews",
    response_model=ProductReviewsOut,
    summary="List reviews for a product",
)
async def get_product_reviews(
    product_id: int,
    page: int = Query(1, ge=1),
    limit: int = Query(10, ge=1, le=50),
    sort: str = Query(
        "relevant",
        description="Sort: relevant | newest | highest | lowest",
    ),
    db: AsyncSession = Depends(get_db),
) -> ProductReviewsOut:
    # Stats
    stats_result = await db.execute(
        select(
            func.avg(Review.rating).label("avg_r"),
            func.count(Review.id).label("cnt"),
        ).where(Review.product_id == product_id)
    )
    stats_row = stats_result.one()
    avg_r = round(float(stats_row.avg_r or 0.0), 2)
    total = int(stats_row.cnt or 0)

    # Star distribution (5→1)
    dist_result = await db.execute(
        select(Review.rating, func.count(Review.id))
        .where(Review.product_id == product_id)
        .group_by(Review.rating)
    )
    distribution: dict[int, int] = {5: 0, 4: 0, 3: 0, 2: 0, 1: 0}
    for r, cnt in dist_result.all():
        distribution[r] = cnt

    # Sorting: "relevant" surfaces reviews that have a written comment first,
    # then by rating then recency; the others are straightforward.
    has_comment = (Review.comment.isnot(None)) & (func.length(func.trim(Review.comment)) > 0)
    if sort == "newest":
        order_by = [Review.created_at.desc()]
    elif sort == "highest":
        order_by = [Review.rating.desc(), Review.created_at.desc()]
    elif sort == "lowest":
        order_by = [Review.rating.asc(), Review.created_at.desc()]
    else:  # relevant (default)
        order_by = [has_comment.desc(), Review.rating.desc(), Review.created_at.desc()]

    # Paginated reviews
    reviews_result = await db.execute(
        select(Review)
        .where(Review.product_id == product_id)
        .options(selectinload(Review.user))
        .order_by(*order_by)
        .offset((page - 1) * limit)
        .limit(limit)
    )
    reviews = list(reviews_result.scalars().all())

    return ProductReviewsOut(
        stats=ProductReviewStats(
            avg_rating=avg_r,
            total=total,
            distribution=distribution,
        ),
        items=[_to_review_out(r) for r in reviews],
        page=page,
        limit=limit,
    )


# ---------------------------------------------------------------------------
# My reviews
# ---------------------------------------------------------------------------

@router.get(
    "/reviews/my",
    response_model=List[ReviewOut],
    summary="List reviews submitted by the current user",
)
async def get_my_reviews(
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db),
) -> List[ReviewOut]:
    result = await db.execute(
        select(Review)
        .where(Review.user_id == current_user.id)
        .options(selectinload(Review.user))
        .order_by(Review.created_at.desc())
    )
    return [_to_review_out(r) for r in result.scalars().all()]
