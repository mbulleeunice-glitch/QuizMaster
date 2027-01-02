"""Configuration centrale de l'API QuizMaster (tâche MBU-03).

Toutes les valeurs sensibles (clé JWT, URL de la base, clés d'IA) sont lues
depuis l'environnement ou depuis le fichier ``backend/.env``. Aucune valeur
secrète ne doit être codée en dur ni versionnée (voir cahier des charges §6.2
et §7).
"""

from functools import lru_cache
from pathlib import Path

from pydantic import field_validator
from pydantic_settings import BaseSettings, SettingsConfigDict

# Racine du dossier backend/ : sert à résoudre .env et la base SQLite locale
# quel que soit le répertoire depuis lequel on lance Uvicorn.
BACKEND_DIR = Path(__file__).resolve().parents[2]

# Valeurs visibles dans le dépôt : n'importe qui pourrait signer des jetons avec.
EXAMPLE_SECRET_KEYS = {
    "dev-secret-a-remplacer-absolument",
    "change-me-with-a-long-random-secret",
}


class Settings(BaseSettings):
    """Paramètres de l'application, surchargeables par variables d'environnement."""

    model_config = SettingsConfigDict(
        env_file=BACKEND_DIR / ".env",
        env_file_encoding="utf-8",
        case_sensitive=False,
        extra="ignore",
    )

    # --- Application ---------------------------------------------------------
    app_name: str = "QuizMaster API"
    app_version: str = "1.0.0"
    # Environnement explicite : development (défaut), test ou production.
    # Sert à distinguer les configurations (avertissements renforcés en prod).
    app_env: str = "development"
    debug: bool = True
    api_v1_prefix: str = "/api/v1"

    # --- Sécurité / JWT (cahier des charges §7) ------------------------------
    # Valeur de développement : elle déclenche un avertissement au démarrage.
    secret_key: str = "dev-secret-a-remplacer-absolument"
    algorithm: str = "HS256"
    access_token_expire_minutes: int = 60  # 60 minutes imposées par le CDC
    password_min_length: int = 8

    # --- Base de données -----------------------------------------------------
    # PostgreSQL en cible ; SQLite par défaut pour développer sans serveur.
    database_url: str = f"sqlite:///{(BACKEND_DIR / 'quizmaster.db').as_posix()}"

    # --- CORS ----------------------------------------------------------------
    # Liste séparée par des virgules. L'application Android n'est pas concernée
    # par le CORS ; ce réglage sert à Swagger et aux tests navigateur.
    cors_origins: str = "*"

    # --- Import de documents (hypothèse H3 du CDC) ---------------------------
    max_upload_size_mb: int = 5
    max_text_chars: int = 12_000

    # --- Intelligence artificielle (utilisée par le module d'OLAMA) ----------
    ai_provider: str = "gemini"
    # Modèle réellement disponible pour les nouveaux comptes Google
    # (gemini-2.5-flash renvoie désormais 404 NOT_FOUND).
    gemini_model: str = "gemini-3.5-flash-lite"
    gemini_api_key: str | None = None
    groq_api_key: str | None = None
    # Modèle vérifié dans la documentation Groq (remplace llama-3.1-8b-instant,
    # déprécié) : voir documentation/prompt_ia.md.
    groq_model: str = "openai/gpt-oss-20b"
    ai_timeout_seconds: float = 30.0

    @field_validator("database_url", mode="after")
    @classmethod
    def _normaliser_url_postgres(cls, value: str) -> str:
        """Neon fournit ``postgresql://`` : SQLAlchemy exige le pilote psycopg.

        Les espaces ou sauts de ligne laissés par un copier-coller sont retirés.
        """
        value = value.strip()
        for prefixe in ("postgresql://", "postgres://"):
            if value.startswith(prefixe):
                return "postgresql+psycopg://" + value[len(prefixe):]
        return value

    @property
    def cors_origins_list(self) -> list[str]:
        """Retourne la liste des origines autorisées."""
        origins = [origin.strip() for origin in self.cors_origins.split(",") if origin.strip()]
        return origins or ["*"]

    @property
    def is_sqlite(self) -> bool:
        return self.database_url.startswith("sqlite")

    @property
    def is_production(self) -> bool:
        return self.app_env.strip().lower() == "production"

    @property
    def is_secret_key_weak(self) -> bool:
        """Clé d'exemple publiée dans le dépôt, ou trop courte pour HS256 (32 octets)."""
        return self.secret_key in EXAMPLE_SECRET_KEYS or len(self.secret_key.encode()) < 32


@lru_cache
def get_settings() -> Settings:
    """Construit (une seule fois) l'objet de configuration."""
    return Settings()


settings = get_settings()
