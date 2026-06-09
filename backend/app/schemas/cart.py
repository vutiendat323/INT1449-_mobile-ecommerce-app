from pydantic import BaseModel, ConfigDict, Field

from app.schemas.product import ProductListItem


class AddToCartRequest(BaseModel):
    product_id: int
    size: str = ""
    color: str = ""
    quantity: int = Field(1, ge=1, le=99)


class UpdateCartRequest(BaseModel):
    quantity: int = Field(..., ge=1, le=99)


class CartItemOut(BaseModel):
    id: int
    product_id: int
    size: str
    color: str
    quantity: int
    product: ProductListItem

    model_config = ConfigDict(from_attributes=True)
