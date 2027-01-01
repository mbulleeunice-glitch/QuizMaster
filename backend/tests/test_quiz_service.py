"""Tests de ``generate_questions`` : réessais IA puis repli sur le secours."""

import json

import pytest

from app.services import quiz_service
from app.services.ai_client import AIError, AIQuotaError
from app.services.quiz_service import TextTooShortError, generate_questions

# Assez de matière pour dépasser la longueur minimale (300 caractères).
COURSE_TEXT = "Le protocole TCP contrôle la congestion et garantit la livraison. " * 10


def valid_payload() -> str:
    questions = [
        {
            "statement": f"Question {index} ?",
            "options": [
                {"label": label, "content": f"Proposition {label} de la question {index}"}
                for label in "ABCD"
            ],
            "correct_label": "A",
            "explanation": "Explication de test.",
            "advice": "Conseil de révision de test.",
        }
        for index in range(1, 6)
    ]
    return json.dumps({"questions": questions})


def install_fake_ai(monkeypatch, *results) -> list:
    """Fait renvoyer ``results`` successivement par ``generate_raw_json``.

    Une exception dans ``results`` est levée par le faux client. La dernière
    valeur est répétée si l'appel est répété.
    """
    calls: list[str] = []

    def fake(prompt: str) -> str:
        calls.append(prompt)
        result = results[min(len(calls) - 1, len(results) - 1)]
        if isinstance(result, Exception):
            raise result
        return result

    monkeypatch.setattr(quiz_service, "generate_raw_json", fake)
    return calls


def test_valid_json_on_first_try_is_ai(monkeypatch):
    calls = install_fake_ai(monkeypatch, valid_payload())

    source, questions = generate_questions(COURSE_TEXT)

    assert source == "ai"
    assert len(questions) == 5
    assert len(calls) == 1


def test_invalid_then_valid_json_is_ai_with_two_calls(monkeypatch):
    calls = install_fake_ai(monkeypatch, "ceci n'est pas du JSON", valid_payload())

    source, questions = generate_questions(COURSE_TEXT)

    assert source == "ai"
    assert len(questions) == 5
    assert len(calls) == 2


def test_invalid_json_twice_falls_back_with_two_calls(monkeypatch):
    calls = install_fake_ai(monkeypatch, "toujours invalide", "encore invalide")

    source, questions = generate_questions(COURSE_TEXT)

    assert source == "fallback"
    assert len(questions) == 5
    assert len(calls) == 2


def test_quota_error_falls_back_after_a_single_call(monkeypatch):
    calls = install_fake_ai(monkeypatch, AIQuotaError("quota dépassé"))

    source, questions = generate_questions(COURSE_TEXT)

    assert source == "fallback"
    assert len(questions) == 5
    assert len(calls) == 1


def test_timeout_then_valid_json_is_ai(monkeypatch):
    calls = install_fake_ai(monkeypatch, AIError("délai dépassé"), valid_payload())

    source, questions = generate_questions(COURSE_TEXT)

    assert source == "ai"
    assert len(calls) == 2


def test_missing_advice_falls_back(monkeypatch):
    """Sans advice, la validation échoue et le quiz de secours prend le relais."""
    payload = json.loads(valid_payload())
    for question in payload["questions"]:
        del question["advice"]
    calls = install_fake_ai(monkeypatch, json.dumps(payload))

    source, questions = generate_questions(COURSE_TEXT)

    assert source == "fallback"
    assert len(calls) == 2
    assert all(q.get("advice") for q in questions)


def test_fallback_questions_all_have_advice():
    payload = json.loads(valid_payload())
    # Le jeu de secours doit fournir un advice à ses 10 questions.
    from app.services.fallback import pick_fallback_questions
    questions = pick_fallback_questions()
    assert questions
    assert all(q.get("advice") and len(q["advice"]) <= 300 for q in questions)
    assert payload["questions"][0]["advice"]


def test_short_text_is_rejected_without_calling_the_ai(monkeypatch):
    calls = install_fake_ai(monkeypatch, valid_payload())

    with pytest.raises(TextTooShortError):
        generate_questions("Trop court.")

    assert calls == []
