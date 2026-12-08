import os
from dataclasses import dataclass
from dotenv import load_dotenv

load_dotenv()


@dataclass(frozen=True)
class Settings:
    gemini_api_key: str = os.getenv("GEMINI_API_KEY", "")
    gemini_model: str = os.getenv("GEMINI_MODEL", "gemini-2.5-flash")
    ai_provider: str = os.getenv("AI_PROVIDER", "gemini")  # "gemini" ou "mock"
    ai_timeout_seconds: int = int(os.getenv("AI_TIMEOUT_SECONDS", "30"))
    max_text_chars: int = int(os.getenv("MAX_TEXT_CHARS", "12000"))
    max_upload_bytes: int = 5 * 1024 * 1024  # 5 Mo (hypothèse H3)


settings = Settings()