"""Tests de configuration : conversion de l'URL Neon en postgresql+psycopg."""

from app.core.config import Settings


def test_postgresql_url_is_converted_to_psycopg():
    settings = Settings(database_url="postgresql://user:pass@host/db")
    assert settings.database_url == "postgresql+psycopg://user:pass@host/db"


def test_psycopg_url_is_unchanged():
    settings = Settings(database_url="postgresql+psycopg://user:pass@host/db")
    assert settings.database_url == "postgresql+psycopg://user:pass@host/db"


def test_dev_secret_key_signalled_at_startup(caplog):
    """Un SECRET_KEY de développement doit être signalé au démarrage."""
    import logging

    from fastapi.testclient import TestClient

    from app.core.config import settings
    from app.main import app

    original = settings.secret_key
    settings.secret_key = "dev-secret-a-remplacer-absolument"
    try:
        with caplog.at_level(logging.WARNING, logger="quizmaster"):
            with TestClient(app):
                pass
    finally:
        settings.secret_key = original
    assert "SECRET_KEY de développement" in caplog.text


def test_sqlite_url_is_unchanged():
    settings = Settings(database_url="sqlite:///./test.db")
    assert settings.database_url == "sqlite:///./test.db"
    assert settings.is_sqlite
