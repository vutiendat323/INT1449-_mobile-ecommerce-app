from datetime import datetime
from typing import TYPE_CHECKING, List, Optional

from sqlalchemy import DateTime, ForeignKey, Index, Integer, Numeric, String, func
from sqlalchemy.orm import Mapped, mapped_column, relationship
from sqlalchemy.dialects.postgresql import JSONB
from sqlalchemy import JSON

from app.db.base import Base

if TYPE_CHECKING:
    from app.models.user import User
    from app.models.product import Product
    from app.models.review import Review


class Order(Base):
    __tablename__ = "orders"

    id: Mapped[int] = mapped_column(Integer, primary_key=True, autoincrement=True)
    user_id: Mapped[int] = mapped_column(
        Integer, ForeignKey("users.id", ondelete="CASCADE"), nullable=False
    )
    order_number: Mapped[str] = mapped_column(
        String(32), unique=True, nullable=False
    )
    status: Mapped[str] = mapped_column(
        String(20), nullable=False, default="Ordered"
    )
    # Payment method: COD (Cash on Delivery) is the only supported method for now
    payment_method: Mapped[str] = mapped_column(
        String(32), nullable=False, server_default="COD"
    )
    # COD: Pending (collect when delivered) → Paid | Online: Paid immediately
    payment_status: Mapped[str] = mapped_column(
        String(20), nullable=False, server_default="Pending"
    )
    total_price: Mapped[float] = mapped_column(Numeric(10, 2), nullable=False)
    shipping_address: Mapped[dict] = mapped_column(JSON, nullable=False)
    created_at: Mapped[datetime] = mapped_column(
        DateTime, server_default=func.now(), nullable=False
    )
    updated_at: Mapped[Optional[datetime]] = mapped_column(
        DateTime, onupdate=func.now(), nullable=True
    )

    user: Mapped["User"] = relationship("User", back_populates="orders")
    reviews: Mapped[List["Review"]] = relationship("Review", back_populates="order")
    items: Mapped[List["OrderItem"]] = relationship(
        "OrderItem",
        back_populates="order",
        cascade="all, delete-orphan",
    )

    __table_args__ = (Index("ix_orders_user_id", "user_id"),)

    def __repr__(self) -> str:  # pragma: no cover
        return f"<Order id={self.id} order_number={self.order_number!r} status={self.status!r}>"


class OrderItem(Base):
    __tablename__ = "order_items"

    id: Mapped[int] = mapped_column(Integer, primary_key=True, autoincrement=True)
    order_id: Mapped[int] = mapped_column(
        Integer, ForeignKey("orders.id", ondelete="CASCADE"), nullable=False
    )
    product_id: Mapped[int] = mapped_column(
        Integer, ForeignKey("products.id", ondelete="SET NULL"), nullable=True
    )
    size: Mapped[str] = mapped_column(String(20), nullable=False, default="")
    color: Mapped[str] = mapped_column(String(20), nullable=False, default="")
    quantity: Mapped[int] = mapped_column(Integer, nullable=False)
    unit_price: Mapped[float] = mapped_column(Numeric(10, 2), nullable=False)

    order: Mapped["Order"] = relationship("Order", back_populates="items")
    product: Mapped[Optional["Product"]] = relationship(
        "Product", back_populates="order_items"
    )

    __table_args__ = (Index("ix_order_items_order_id", "order_id"),)

    def __repr__(self) -> str:  # pragma: no cover
        return f"<OrderItem id={self.id} order_id={self.order_id} product_id={self.product_id}>"
