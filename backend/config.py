"""
Configuration module — loads all settings from environment variables.
"""

import os
from pydantic_settings import BaseSettings
from dotenv import load_dotenv

load_dotenv()


class Settings(BaseSettings):
    # Supabase
    supabase_url: str = os.getenv("SUPABASE_URL", "")
    supabase_service_key: str = os.getenv("SUPABASE_SERVICE_KEY", "")
    supabase_storage_bucket: str = os.getenv("SUPABASE_STORAGE_BUCKET", "resumes")

    # JWT
    jwt_secret: str = os.getenv("JWT_SECRET", "change-me-to-a-secure-secret-at-least-32-chars")
    jwt_expire_days: int = int(os.getenv("JWT_EXPIRE_DAYS", "7"))
    jwt_algorithm: str = "HS256"

    # OpenRouter LLM
    openrouter_api_key: str = os.getenv("OPENROUTER_API_KEY", "")
    openrouter_model: str = os.getenv("OPENROUTER_MODEL", "nvidia/nemotron-3-super-120b-a12b:free")

    # Embedding
    embedding_model: str = os.getenv("EMBEDDING_MODEL", "all-MiniLM-L6-v2")

    # CORS
    allowed_origins: str = os.getenv(
        "ALLOWED_ORIGINS",
        "http://10.0.2.2:8000,http://localhost:3000,http://localhost:8000"
    )

    @property
    def cors_origins(self) -> list[str]:
        return [origin.strip() for origin in self.allowed_origins.split(",") if origin.strip()]

    class Config:
        env_file = ".env"
        extra = "ignore"


settings = Settings()
