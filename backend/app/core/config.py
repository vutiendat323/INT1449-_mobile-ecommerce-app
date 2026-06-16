from typing import List

from pydantic_settings import BaseSettings


class Settings(BaseSettings):
    DATABASE_URL: str
    SECRET_KEY: str
    ALGORITHM: str = "HS256"
    ACCESS_TOKEN_EXPIRE_MINUTES: int = 60  # 1 hour — short-lived; clients use refresh token
    REFRESH_TOKEN_EXPIRE_MINUTES: int = 60 * 24 * 30  # 30 days

    # Cloudinary — Signed Direct Upload
    CLOUDINARY_CLOUD_NAME: str = ""
    CLOUDINARY_API_KEY: str = ""
    CLOUDINARY_API_SECRET: str = ""

    # SMTP — Email sending
    SMTP_HOST: str = "smtp.gmail.com"
    SMTP_PORT: int = 587
    SMTP_USER: str = ""
    SMTP_PASSWORD: str = ""
    SMTP_FROM_NAME: str = "Kutuku"

    # Social login — OAuth provider credentials
    # Google: the OAuth 2.0 **Web** client ID. Used as the audience when verifying
    # the ID token the Android app sends. Must match the client ID the app requests
    # the token for (GoogleSignInOptions.requestIdToken).
    GOOGLE_CLIENT_ID: str = ""
    # Facebook (reserved — not wired yet)
    FACEBOOK_APP_ID: str = ""
    FACEBOOK_APP_SECRET: str = ""

    # CORS — comma-separated list of allowed origins, or "*" for development
    CORS_ORIGINS: str = "*"

    @property
    def cors_origins(self) -> List[str]:
        if self.CORS_ORIGINS == "*":
            return ["*"]
        return [o.strip() for o in self.CORS_ORIGINS.split(",") if o.strip()]

    class Config:
        env_file = ".env"


settings = Settings()
