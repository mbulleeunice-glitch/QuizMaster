"""Tests du client IA : aucun appel réseau, uniquement le mode simulé."""

import json
from types import SimpleNamespace

import httpx
import pytest

from app.core.config import settings
from app.services import ai_client
from app.services.ai_client import AIError, AIQuotaError, generate_raw_json


def test_mock_mode_returns_valid_json(monkeypatch):
    monkeypatch.setattr(settings, "ai_provider", "mock")

    data = json.loads(generate_raw_json("prompt de test"))

    assert len(data["questions"]) == 5
    for question in data["questions"]:
        assert question["correct_label"] in ("A", "B", "C", "D")
        assert len(question["options"]) == 4
        assert question["advice"] and len(question["advice"]) <= 300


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


def _groq_transport(handler):
    return httpx.MockTransport(handler)


def test_groq_success_returns_content(monkeypatch):
    seen = {}

    def handler(request: httpx.Request) -> httpx.Response:
        seen["url"] = str(request.url)
        seen["auth"] = request.headers.get("Authorization")
        body = json.loads(request.content)
        seen["model"] = body["model"]
        return httpx.Response(200, json={
            "choices": [{"message": {"content": '{"questions": []}'}}]
        })

    monkeypatch.setattr(settings, "groq_api_key", "cle-de-test")
    monkeypatch.setattr(settings, "groq_model", "modele-groq-de-test")

    result = ai_client._generate_with_groq("prompt", transport=_groq_transport(handler))

    assert result == '{"questions": []}'
    assert seen["url"] == ai_client.GROQ_CHAT_COMPLETIONS_URL
    assert seen["auth"] == "Bearer cle-de-test"
    assert seen["model"] == "modele-groq-de-test"


def test_groq_429_raises_quota_error(monkeypatch):
    monkeypatch.setattr(settings, "groq_api_key", "cle-de-test")
    transport = _groq_transport(lambda request: httpx.Response(429, json={}))

    with pytest.raises(AIQuotaError):
        ai_client._generate_with_groq("prompt", transport=transport)


def test_groq_timeout_raises_ai_error(monkeypatch):
    def handler(request):
        raise httpx.ReadTimeout("délai dépassé", request=request)

    monkeypatch.setattr(settings, "groq_api_key", "cle-de-test")

    with pytest.raises(AIError):
        ai_client._generate_with_groq("prompt", transport=_groq_transport(handler))


def test_groq_without_key_raises_ai_error(monkeypatch):
    monkeypatch.setattr(settings, "groq_api_key", None)

    with pytest.raises(AIError):
        ai_client._generate_with_groq("prompt")


def test_provider_selection_groq(monkeypatch):
    monkeypatch.setattr(settings, "ai_provider", "groq")
    monkeypatch.setattr(ai_client, "_generate_with_groq", lambda prompt: "groq-ok")
    assert generate_raw_json("prompt") == "groq-ok"

    monkeypatch.setattr(settings, "ai_provider", "inconnu")
    with pytest.raises(AIError):
        generate_raw_json("prompt")
