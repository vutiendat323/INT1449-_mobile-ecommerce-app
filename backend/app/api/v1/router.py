from fastapi import APIRouter

from app.api.v1 import addresses, admin, auth, cart, cloudinary, favorites, notifications, orders, products, reviews, seed

api_router = APIRouter()

api_router.include_router(auth.router)
api_router.include_router(products.router)
api_router.include_router(addresses.router)
api_router.include_router(cart.router)
api_router.include_router(orders.router)
api_router.include_router(favorites.router)
api_router.include_router(reviews.router)
api_router.include_router(notifications.router)
api_router.include_router(seed.router)
api_router.include_router(admin.router)
api_router.include_router(cloudinary.router)
