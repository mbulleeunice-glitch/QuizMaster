import json

from google import genai
from google.genai import errors as genai_errors
from google.genai import types

from app.core.config import settings


class AIError(Exception):
    """Erreur réseau, délai dépassé ou erreur du fournisseur."""


class AIQuotaError(AIError):
    """Quota dépassé (HTTP 429)."""


def _mock_response() -> str:
    questions = [
        {
            "statement": f"Question de test {i} ?",
            "options": [{"label": l, "content": f"Proposition {l} de la question {i}"} for l in "ABCD"],
            "correct_label": "A",
            "explanation": "Explication de test.",
        }
        for i in range(1, 6)
    ]
    return json.dumps({"questions": questions}, ensure_ascii=False)


def generate_raw_json(prompt: str) -> str:
    if settings.ai_provider == "mock":
        return _mock_response()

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