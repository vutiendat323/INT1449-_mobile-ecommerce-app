from datetime import datetime
from typing import Any, Dict, List, Optional

from pydantic import BaseModel, ConfigDict, Field, model_validator

from app.schemas.product import ProductListItem


class ShippingAddressIn(BaseModel):
    """Validated inline shipping address (used when address_id is not provided)."""
    full_name: str = Field(..., min_length=1, max_length=128)
    phone: str = Field(..., min_length=7, max_length=32)
    street: str = Field(..., min_length=1, max_length=255)
    city: str = Field(..., min_length=1, max_length=128)
    country: str = Field(default="Vietnam", max_length=64)
    postcode: str = Field(default="", max_length=20)
    address_title: str = Field(default="Home", max_length=64)


VALID_PAYMENT_METHODS = {"COD"}  # extend when online payments added


class PlaceOrderRequest(BaseModel):
    address_id: Optional[int] = None
    shipping_address: Optional[ShippingAddressIn] = None
    payment_method: str = Field(default="COD", description="COD = Cash on Delivery")

    @model_validator(mode="after")
    def validate_request(self) -> "PlaceOrderRequest":
        if self.address_id is None and self.shipping_address is None:
            raise ValueError("Either address_id or shipping_address must be provided")
        if self.payment_method not in VALID_PAYMENT_METHODS:
            raise ValueError(
                f"Unsupported payment method '{self.payment_method}'. "
                f"Available: {', '.join(sorted(VALID_PAYMENT_METHODS))}"
            )
        return self


class OrderItemOut(BaseModel):
    id: int
    product_id: Optional[int] = None
    size: str
    color: str
    quantity: int
    unit_price: float
    product: Optional[ProductListItem] = None
    my_rating: Optional[float] = None  # populated by service, not ORM

    model_config = ConfigDict(from_attributes=True)


class OrderOut(BaseModel):
    id: int
    order_number: str
    status: str
    payment_method: str = "COD"
    payment_status: str = "Pending"
    total_price: float
    shipping_address: Dict[str, Any]
    created_at: datetime
    items: List[OrderItemOut] = []

    model_config = ConfigDict(from_attributes=True)


class OrderListItem(BaseModel):
    id: int
    order_number: str
    status: str
    payment_method: str = "COD"
    payment_status: str = "Pending"
    total_price: float
    created_at: datetime
    items: List[OrderItemOut] = []

    model_config = ConfigDict(from_attributes=True)
