"""Development seed endpoint — only active when ENV=development."""

import os

from fastapi import APIRouter, Depends, status
from sqlalchemy import delete, select
from sqlalchemy.ext.asyncio import AsyncSession

from app.core.exceptions import ForbiddenException
from app.core.security import hash_password
from app.db.session import get_db
from app.models.category import Category
from app.models.notification import Notification
from app.models.order import Order, OrderItem
from app.models.product import Product, ProductColor, ProductImage, ProductSize
from app.models.user import User

router = APIRouter(prefix="/dev", tags=["dev"])


@router.post(
    "/seed",
    status_code=status.HTTP_200_OK,
    summary="Seed the database with sample data (development only)",
)
async def seed(db: AsyncSession = Depends(get_db)) -> dict:
    env = os.getenv("ENV", "development")
    if env != "development":
        raise ForbiddenException("Seed endpoint is only available in development environment")

    # Clear existing data in dependency order
    await db.execute(delete(OrderItem))
    await db.execute(delete(Order))
    await db.execute(delete(Product))
    await db.execute(delete(Category))
    await db.flush()

    # ------------------------------------------------------------------
    # Categories
    # ------------------------------------------------------------------
    category_data = [
        {
            "name": "Electronics",
            "icon_url": "https://picsum.photos/seed/electronics-icon/64/64",
            "image_url": "https://loremflickr.com/400/300/electronics?lock=1",
        },
        {
            "name": "Clothing",
            "icon_url": "https://picsum.photos/seed/clothing-icon/64/64",
            "image_url": "https://loremflickr.com/400/300/clothing?lock=1",
        },
        {
            "name": "Home & Garden",
            "icon_url": "https://picsum.photos/seed/home-icon/64/64",
            "image_url": "https://loremflickr.com/400/300/garden?lock=1",
        },
    ]

    categories: list[Category] = []
    for data in category_data:
        cat = Category(**data)
        db.add(cat)
        categories.append(cat)

    await db.flush()  # assign IDs

    # ------------------------------------------------------------------
    # Products
    # ------------------------------------------------------------------
    product_specs = [
        {
            "title": "Wireless Noise-Cancelling Headphones",
            "seller": "SoundMax Store",
            "description": "Premium over-ear headphones with 30-hour battery life and active noise cancellation.",
            "price": 149.99,
            "old_price": 199.99,
            "category_index": 0,
            "rating": 4.8,
            "review_count": 1240,
            "is_available": True,
            "is_featured": True,
            "images": [
                {"url": "https://loremflickr.com/400/400/headphones?lock=1", "position": 0},
                {"url": "https://loremflickr.com/400/400/headphones?lock=2", "position": 1},
                {"url": "https://loremflickr.com/400/400/headphones?lock=3", "position": 2},
                {"url": "https://loremflickr.com/400/400/headphones?lock=4", "position": 3},
            ],
            "sizes": [],
            "colors": ["#1C1C1E", "#FFFFFF", "#1D3557"],
        },
        {
            "title": "Smart Watch Pro",
            "seller": "TechGear Official",
            "description": "Track your fitness, receive notifications, and more. Water-resistant up to 50m.",
            "price": 249.00,
            "old_price": None,
            "category_index": 0,
            "rating": 4.5,
            "review_count": 873,
            "is_available": True,
            "is_featured": True,
            "images": [
                {"url": "https://loremflickr.com/400/400/watch?lock=1", "position": 0},
                {"url": "https://loremflickr.com/400/400/watch?lock=2", "position": 1},
                {"url": "https://loremflickr.com/400/400/watch?lock=3", "position": 2},
                {"url": "https://loremflickr.com/400/400/watch?lock=4", "position": 3},
            ],
            "sizes": [],
            "colors": ["#000000", "#C0C0C0", "#FFD700"],
        },
        {
            "title": "Classic Fit Oxford Shirt",
            "seller": "Urban Threads",
            "description": "Timeless Oxford button-down shirt crafted from 100% cotton. Perfect for any occasion.",
            "price": 49.95,
            "old_price": 69.95,
            "category_index": 1,
            "rating": 4.3,
            "review_count": 512,
            "is_available": True,
            "is_featured": False,
            "images": [
                {"url": "https://loremflickr.com/400/400/shirt?lock=1", "position": 0},
                {"url": "https://loremflickr.com/400/400/shirt?lock=2", "position": 1},
                {"url": "https://loremflickr.com/400/400/shirt?lock=3", "position": 2},
                {"url": "https://loremflickr.com/400/400/shirt?lock=4", "position": 3},
            ],
            "sizes": ["XS", "S", "M", "L", "XL", "XXL"],
            "colors": ["#FFFFFF", "#87CEEB", "#2F4F4F"],
        },
        {
            "title": "Premium Running Sneakers",
            "seller": "StridePro Sports",
            "description": "Lightweight mesh upper with responsive foam cushioning for peak performance.",
            "price": 89.99,
            "old_price": 119.99,
            "category_index": 1,
            "rating": 4.6,
            "review_count": 394,
            "is_available": True,
            "is_featured": True,
            "images": [
                {"url": "https://loremflickr.com/400/400/sneakers?lock=1", "position": 0},
                {"url": "https://loremflickr.com/400/400/sneakers?lock=2", "position": 1},
                {"url": "https://loremflickr.com/400/400/sneakers?lock=3", "position": 2},
                {"url": "https://loremflickr.com/400/400/sneakers?lock=4", "position": 3},
            ],
            "sizes": ["38", "39", "40", "41", "42", "43", "44", "45"],
            "colors": ["#FF4500", "#000080", "#808080"],
        },
        {
            "title": "Bamboo Cutting Board Set",
            "seller": "EcoHome Kitchen",
            "description": "Set of 3 eco-friendly bamboo cutting boards in small, medium, and large sizes.",
            "price": 34.99,
            "old_price": None,
            "category_index": 2,
            "rating": 4.7,
            "review_count": 218,
            "is_available": True,
            "is_featured": False,
            "images": [
                {"url": "https://loremflickr.com/400/400/cuttingboard?lock=1", "position": 0},
                {"url": "https://loremflickr.com/400/400/cuttingboard?lock=2", "position": 1},
                {"url": "https://loremflickr.com/400/400/cuttingboard?lock=3", "position": 2},
                {"url": "https://loremflickr.com/400/400/cuttingboard?lock=4", "position": 3},
            ],
            "sizes": [],
            "colors": [],
        },
        {
            "title": "Ceramic Plant Pot Collection",
            "seller": "Green Living Co.",
            "description": "Set of 4 minimalist ceramic pots in graduating sizes, perfect for succulents and herbs.",
            "price": 28.00,
            "old_price": 39.00,
            "category_index": 2,
            "rating": 4.4,
            "review_count": 156,
            "is_available": True,
            "is_featured": False,
            "images": [
                {"url": "https://loremflickr.com/400/400/flowerpot?lock=1", "position": 0},
                {"url": "https://loremflickr.com/400/400/flowerpot?lock=2", "position": 1},
                {"url": "https://loremflickr.com/400/400/flowerpot?lock=3", "position": 2},
                {"url": "https://loremflickr.com/400/400/flowerpot?lock=4", "position": 3},
            ],
            "sizes": [],
            "colors": ["#F5F5DC", "#8B7355", "#4A4A4A"],
        },
    ]

    products_created = 0
    for spec in product_specs:
        product = Product(
            title=spec["title"],
            seller=spec.get("seller"),
            description=spec["description"],
            price=spec["price"],
            old_price=spec["old_price"],
            category_id=categories[spec["category_index"]].id,
            # Start with real, empty review stats (0). The aggregate is driven by
            # actual Review rows and recomputed when users submit reviews — no fakes.
            rating=0.0,
            review_count=0,
            is_available=spec["is_available"],
            is_featured=spec["is_featured"],
            # Stock so checkout works out of the box; without this, products default
            # to 0 stock and every order fails the "Not enough stock" check.
            stock_quantity=100,
        )
        db.add(product)
        await db.flush()  # get product.id

        for img_data in spec["images"]:
            db.add(
                ProductImage(
                    product_id=product.id,
                    url=img_data["url"],
                    position=img_data["position"],
                )
            )

        for size_str in spec["sizes"]:
            db.add(ProductSize(product_id=product.id, size=size_str))

        for hex_color in spec["colors"]:
            db.add(ProductColor(product_id=product.id, hex_color=hex_color))

        products_created += 1

    await db.flush()

    # ------------------------------------------------------------------
    # Demo notifications — added for every non-admin user in the system
    # ------------------------------------------------------------------
    users_result = await db.execute(
        select(User).where(User.is_admin == False, User.is_active == True)
    )
    regular_users = users_result.scalars().all()

    _demo_notifs = [
        dict(
            title="Welcome to Kutuku! 🎉",
            message="Thanks for joining Kutuku. Start exploring our latest collections!",
            type="SYSTEM",
            action_label="Browse now",
            action_link="home",
            is_read=True,
        ),
        dict(
            title="Flash Sale — Up to 50% Off! 🔥",
            message="Limited time offer on Electronics and Clothing. Don't miss out — sale ends tonight.",
            type="PROMO",
            action_label="Shop sale",
            action_link="search?sale=true",
            is_read=True,
        ),
        dict(
            title="New Arrivals Just For You 🛍️",
            message="We've added fresh items in your favourite categories. Check them out before they sell out.",
            type="PROMO",
            action_label="See new arrivals",
            action_link="search?new=true",
            is_read=False,
        ),
    ]

    notifs_created = 0
    for user in regular_users:
        await db.execute(
            delete(Notification).where(Notification.user_id == user.id)
        )
        for nd in _demo_notifs:
            db.add(Notification(user_id=user.id, **nd))
            notifs_created += 1

    await db.commit()

    return {
        "message": "seeded",
        "categories": len(categories),
        "products": products_created,
        "notifications": notifs_created,
    }


@router.post(
    "/bootstrap-admin",
    status_code=status.HTTP_200_OK,
    summary="Create default admin account (dev only, only works when no admin exists)",
)
async def bootstrap_admin(db: AsyncSession = Depends(get_db)) -> dict:
    """Creates admin@kutuku.com / admin123 with is_admin=True.

    Safe to call multiple times — no-ops if admin already exists.
    Only available in development environment.
    """
    env = os.getenv("ENV", "development")
    if env != "development":
        raise ForbiddenException("Bootstrap endpoint is only available in development")

    # Find by email OR username — handles partial existing records
    result = await db.execute(
        select(User).where(
            (User.email == "admin@kutuku.com") | (User.username == "admin")
        )
    )
    admin = result.scalars().first()

    if admin is None:
        admin = User(
            username="admin",
            email="admin@kutuku.com",
            hashed_password=hash_password("admin123"),
            full_name="Admin",
            is_admin=True,
            is_active=True,
        )
        db.add(admin)
    else:
        # Ensure both flags are correct regardless of how the user was created
        admin.is_admin = True
        admin.is_active = True

    await db.commit()
    return {
        "message": "Admin ready",
        "email": admin.email,
        "username": admin.username,
        "is_admin": admin.is_admin,
    }
