import json
from typing import Any

LABELS = ("A", "B", "C", "D")
NB_QUESTIONS = 5
MAX_EXPLANATION_CHARS = 500
MAX_ADVICE_CHARS = 300


class InvalidQuizError(Exception):
    """La sortie de l'IA ne respecte pas le contrat."""


def _text(value: Any, field: str, max_len: int | None = None) -> str:
    if not isinstance(value, str) or not value.strip():
        raise InvalidQuizError(f"Champ vide ou invalide : {field}")
    # Caractères que PostgreSQL refuse : nul et demi-codets UTF-16 isolés.
    value = value.replace("\x00", "").encode("utf-8", errors="ignore").decode("utf-8").strip()
    if not value:
        raise InvalidQuizError(f"Champ vide ou invalide : {field}")
    if max_len is not None and len(value) > max_len:
        raise InvalidQuizError(f"Champ trop long : {field}")
    return value


def _validate_question(q: Any, index: int) -> dict:
    if not isinstance(q, dict):
        raise InvalidQuizError(f"Question {index} : objet attendu")

    statement = _text(q.get("statement"), f"question {index}.statement")

    options = q.get("options")
    if not isinstance(options, list) or len(options) != 4:
        raise InvalidQuizError(f"Question {index} : 4 propositions attendues")

    contents: dict[str, str] = {}
    for opt in options:
        if not isinstance(opt, dict):
            raise InvalidQuizError(f"Question {index} : proposition mal formée")
        label = opt.get("label")
        if label not in LABELS:
            raise InvalidQuizError(f"Question {index} : label invalide {label!r}")
        if label in contents:
            raise InvalidQuizError(f"Question {index} : label en double {label}")
        contents[label] = _text(opt.get("content"), f"question {index}.option {label}")

    if set(contents) != set(LABELS):
        raise InvalidQuizError(f"Question {index} : labels A, B, C, D requis")

    if len({c.casefold() for c in contents.values()}) != 4:
        raise InvalidQuizError(f"Question {index} : propositions en double")

    correct = q.get("correct_label")
    if correct not in LABELS:
        raise InvalidQuizError(f"Question {index} : correct_label invalide")

    explanation = _text(q.get("explanation"), f"question {index}.explanation", MAX_EXPLANATION_CHARS)
    # advice absent ou vide : InvalidQuizError, donc repli sur le quiz de secours
    # (voir quiz_service.generate_questions).
    advice = _text(q.get("advice"), f"question {index}.advice", MAX_ADVICE_CHARS)

    return {
        "statement": statement,
        "options": [{"label": l, "content": contents[l]} for l in LABELS],
        "correct_label": correct,
        "explanation": explanation,
        "advice": advice,
    }


def parse_and_validate(raw: str) -> list[dict]:
    """Parse la sortie de l'IA et renvoie 5 questions normalisées, ou lève InvalidQuizError."""
    cleaned = raw.strip().removeprefix("```json").removeprefix("```").removesuffix("```").strip()
    try:
        data = json.loads(cleaned)
    except json.JSONDecodeError as exc:
        raise InvalidQuizError("JSON invalide") from exc

    if not isinstance(data, dict) or not isinstance(data.get("questions"), list):
        raise InvalidQuizError("Clé 'questions' manquante")

    questions = data["questions"]
    if len(questions) != NB_QUESTIONS:
        raise InvalidQuizError(f"{NB_QUESTIONS} questions attendues, {len(questions)} reçues")

    # Une seule question invalide fait échouer tout le quiz : pas de quiz partiel
    return [_validate_question(q, i) for i, q in enumerate(questions, start=1)]