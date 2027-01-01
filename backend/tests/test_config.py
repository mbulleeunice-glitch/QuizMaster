"""Tests de configuration : conversion de l'URL Neon en postgresql+psycopg."""

from app.core.config import Settings


def test_postgresql_url_is_converted_to_psycopg():
    settings = Settings(database_url="postgresql://user:pass@host/db")
    assert settings.database_url == "postgresql+psycopg://user:pass@host/db"


def test_psycopg_url_is_unchanged():
    settings = Settings(database_url="postgresql+psycopg://user:pass@host/db")
    assert settings.database_url == "postgresql+psycopg://user:pass@host/db"


def test_sqlite_url_is_unchanged():
    settings = Settings(database_url="sqlite:///./test.db")
    assert settings.database_url == "sqlite:///./test.db"
    assert settings.is_sqlite
