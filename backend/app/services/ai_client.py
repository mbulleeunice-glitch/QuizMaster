import json

import httpx
from google import genai
from google.genai import errors as genai_errors
from google.genai import types

from app.core.config import settings


class AIError(Exception):
    """Erreur réseau, délai dépassé ou erreur du fournisseur."""


class AIQuotaError(AIError):
    """Quota dépassé (HTTP 429)."""


# URL du fournisseur Groq, compatible avec l'API OpenAI (documentation Groq).
GROQ_CHAT_COMPLETIONS_URL = "https://api.groq.com/openai/v1/chat/completions"


def _mock_response() -> str:
    questions = [
        {
            "statement": f"Question de test {i} ?",
            "options": [{"label": l, "content": f"Proposition {l} de la question {i}"} for l in "ABCD"],
            "correct_label": "A",
            "explanation": "Explication de test.",
            "advice": "Relisez le passage du cours correspondant à cette question de test.",
        }
        for i in range(1, 6)
    ]
    return json.dumps({"questions": questions}, ensure_ascii=False)


def _generate_with_groq(prompt: str, transport: httpx.BaseTransport | None = None) -> str:
    """Appel Groq via httpx (aucun nouveau SDK), mêmes règles d'erreur que Gemini."""
    if not settings.groq_api_key:
        raise AIError("Clé Groq absente de la configuration")
    try:
        with httpx.Client(
            transport=transport,
            timeout=settings.ai_timeout_seconds,
        ) as client:
            response = client.post(
                GROQ_CHAT_COMPLETIONS_URL,
                headers={
                    "Authorization": f"Bearer {settings.groq_api_key}",
                    "Content-Type": "application/json",
                },
                json={
                    "model": settings.groq_model,
                    "messages": [{"role": "user", "content": prompt}],
                    "temperature": 0.4,
                    "response_format": {"type": "json_object"},
                },
            )
    except httpx.TimeoutException as exc:
        raise AIError("Service d'IA injoignable (délai dépassé)") from exc
    except httpx.HTTPError as exc:
        raise AIError("Service d'IA injoignable") from exc

    if response.status_code == 429:
        raise AIQuotaError("Quota Groq dépassé")
    if response.status_code != 200:
        raise AIError(f"Erreur Groq ({response.status_code})")
    try:
        content = response.json()["choices"][0]["message"]["content"]
    except (ValueError, KeyError, IndexError, TypeError) as exc:
        raise AIError("Réponse Groq mal formée") from exc
    if not content:
        raise AIError("Réponse vide du service d'IA")
    return content


def _generate_with_gemini(prompt: str) -> str:
    if not settings.gemini_api_key:
        raise AIError("Clé Gemini absente de la configuration")

    client = genai.Client(
        api_key=settings.gemini_api_key,
        http_options=types.HttpOptions(timeout=settings.ai_timeout_seconds * 1000),
    )
    try:
        response = client.models.generate_content(
            model=settings.gemini_model,
            contents=prompt,
            config=types.GenerateContentConfig(
                response_mime_type="application/json",
                temperature=0.4,
            ),
        )
    except genai_errors.APIError as exc:
        if exc.code == 429:
            raise AIQuotaError("Quota Gemini dépassé") from exc
        raise AIError(f"Erreur Gemini ({exc.code})") from exc
    except Exception as exc:  # délai dépassé, réseau coupé
        raise AIError("Service d'IA injoignable") from exc

    if not response.text:
        raise AIError("Réponse vide du service d'IA")
    return response.text


def generate_raw_json(prompt: str) -> str:
    # settings.ai_provider vient déjà de la variable d'environnement AI_PROVIDER
    # (pydantic-settings) : c'est la seule source de vérité.
    provider = (settings.ai_provider or "").lower()
    if provider == "mock":
        return _mock_response()
    if provider == "groq":
        return _generate_with_groq(prompt)
    if provider == "gemini":
        return _generate_with_gemini(prompt)
    raise AIError(f"Fournisseur d'IA inconnu : {provider!r}")
