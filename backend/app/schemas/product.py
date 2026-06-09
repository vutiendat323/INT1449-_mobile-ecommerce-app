from typing import List, Optional

from pydantic import BaseModel, ConfigDict


class ProductImageOut(BaseModel):
    id: int
    url: str
    position: int

    model_config = ConfigDict(from_attributes=True)


class ProductSizeOut(BaseModel):
    id: int
    size: str

    model_config = ConfigDict(from_attributes=True)


class ProductColorOut(BaseModel):
    id: int
    hex_color: str

    model_config = ConfigDict(from_attributes=True)


class ProductListItem(BaseModel):
    id: int
    title: str
    seller: Optional[str] = None
    price: float
    old_price: Optional[float] = None
    rating: float
    review_count: int
    stock_quantity: int = 0
    is_available: bool
    is_featured: bool
    images: List[ProductImageOut] = []

    model_config = ConfigDict(from_attributes=True)


class ProductDetail(ProductListItem):
    description: Optional[str] = None
    category_id: int
    sizes: List[ProductSizeOut] = []
    colors: List[ProductColorOut] = []

    model_config = ConfigDict(from_attributes=True)


class CategoryOut(BaseModel):
    id: int
    name: str
    icon_url: Optional[str] = None
    image_url: Optional[str] = None
    product_count: int = 0

    model_config = ConfigDict(from_attributes=True)


class ProductSearchParams(BaseModel):
    q: str = ""
    category_id: Optional[int] = None
    min_price: Optional[float] = None
    max_price: Optional[float] = None
    sort: str = "newest"  # newest | cheapest | expensive | rating
    page: int = 1
    limit: int = 20
