from decimal import Decimal
from enum import Enum
from typing import List

# Order pricing — MUST stay in sync with the mobile client's CartViewModel
# breakdown (flat delivery fee + percentage tax on subtotal).
DELIVERY_FEE = Decimal("5.00")
TAX_RATE = Decimal("0.10")


class OrderStatus(str, Enum):
    ORDERED = "Ordered"
    CONFIRMED = "Confirmed"
    SHIPPED = "Shipped"
    DELIVERED = "Delivered"
    CANCELLED = "Cancelled"


# Allowed forward transitions per status
VALID_TRANSITIONS: dict[str, List[str]] = {
    OrderStatus.ORDERED: [OrderStatus.CONFIRMED, OrderStatus.CANCELLED],
    OrderStatus.CONFIRMED: [OrderStatus.SHIPPED, OrderStatus.CANCELLED],
    OrderStatus.SHIPPED: [OrderStatus.DELIVERED],
    OrderStatus.DELIVERED: [],
    OrderStatus.CANCELLED: [],
}
