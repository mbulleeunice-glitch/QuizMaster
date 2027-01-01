"""Tests du client IA : aucun appel réseau, uniquement le mode simulé."""

import json
from types import SimpleNamespace

import pytest

from app.core.config import settings
from app.services import ai_client
from app.services.ai_client import AIError, generate_raw_json


def test_mock_mode_returns_valid_json(monkeypatch):
    monkeypatch.setattr(settings, "ai_provider", "mock")

    data = json.loads(generate_raw_json("prompt de test"))

    assert len(data["questions"]) == 5
    for question in data["questions"]:
        assert question["correct_label"] in ("A", "B", "C", "D")
        assert len(question["options"]) == 4


def test_gemini_without_key_raises_ai_error(monkeypatch):
    monkeypatch.setattr(settings, "ai_provider", "gemini")
    monkeypatch.setattr(settings, "gemini_api_key", None)

    with pytest.raises(AIError):
        generate_raw_json("prompt de test")


def test_gemini_uses_the_configured_model(monkeypatch):
    """Vérifie que ``settings.gemini_model`` est bien transmis au fournisseur."""
    seen: dict[str, str] = {}

    class _ModelsFake:
        def generate_content(self, *, model, contents, config):
            seen["model"] = model
            return SimpleNamespace(text="{}")

    class _ClientFake:
        def __init__(self, *, api_key, http_options):
            seen["api_key"] = api_key
            self.models = _ModelsFake()

    monkeypatch.setattr(settings, "ai_provider", "gemini")
    monkeypatch.setattr(settings, "gemini_api_key", "cle-de-test")
    monkeypatch.setattr(settings, "gemini_model", "modele-de-test")
    monkeypatch.setattr(ai_client.genai, "Client", _ClientFake)

    assert generate_raw_json("prompt de test") == "{}"
    assert seen["model"] == "modele-de-test"
    assert seen["api_key"] == "cle-de-test"
