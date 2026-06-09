from typing import Optional

from pydantic import BaseModel, ConfigDict


class AddressCreate(BaseModel):
    address_title: str
    full_name: str
    street: str
    city: str
    country: str
    phone: str
    postcode: str = ""
    is_default: bool = False


class AddressUpdate(BaseModel):
    address_title: Optional[str] = None
    full_name: Optional[str] = None
    street: Optional[str] = None
    city: Optional[str] = None
    country: Optional[str] = None
    phone: Optional[str] = None
    postcode: Optional[str] = None
    is_default: Optional[bool] = None


class AddressOut(BaseModel):
    id: int
    address_title: Optional[str] = None
    full_name: Optional[str] = None
    street: Optional[str] = None
    city: Optional[str] = None
    country: Optional[str] = None
    phone: Optional[str] = None
    postcode: Optional[str] = None
    is_default: bool

    model_config = ConfigDict(from_attributes=True)
