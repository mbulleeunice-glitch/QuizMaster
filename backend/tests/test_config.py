"""Tests de configuration : conversion de l'URL Neon en postgresql+psycopg."""

import pytest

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


def test_short_postgres_url_and_pasted_spaces_are_normalised():
    settings = Settings(database_url=" postgres://u:p@hote/base?sslmode=require\n")
    assert settings.database_url == "postgresql+psycopg://u:p@hote/base?sslmode=require"


@pytest.mark.parametrize(
    "cle",
    ["dev-secret-a-remplacer-absolument", "change-me-with-a-long-random-secret", "courte"],
)
def test_weak_secret_key_is_refused_in_production(monkeypatch, cle):
    from fastapi.testclient import TestClient

    from app import main

    monkeypatch.setattr(main.settings, "app_env", "production")
    monkeypatch.setattr(main.settings, "secret_key", cle)
    with pytest.raises(RuntimeError, match="SECRET_KEY"):
        with TestClient(main.app):
            pass


def test_random_secret_key_is_strong():
    assert not Settings(secret_key="k" * 48).is_secret_key_weak
