import logging

from app.core.config import settings
from app.services.ai_client import AIError, AIQuotaError, generate_raw_json
from app.services.fallback import pick_fallback_questions
from app.services.prompt import build_prompt
from app.services.validation import InvalidQuizError, parse_and_validate

logger = logging.getLogger("quizmaster.ai")

MIN_TEXT_CHARS = 300  # en dessous, pas assez de matière pour 5 questions valides


class TextTooShortError(Exception):
    pass


def generate_questions(course_text: str) -> tuple[str, list[dict]]:
    """Renvoie (source, questions) : source vaut 'ai' ou 'fallback'."""
    if len(course_text) < MIN_TEXT_CHARS:
        raise TextTooShortError("Le cours est trop court pour générer 5 questions valides")

    prompt = build_prompt(course_text)

    for attempt in range(1, 3):  # une tentative, puis une seule nouvelle tentative
        try:
            raw = generate_raw_json(prompt)
            return "ai", parse_and_validate(raw)
        except AIQuotaError:
            logger.warning("Quota IA dépassé : bascule immédiate sur le secours")
            break  # pas de nouvelle tentative pour un 429
        except (AIError, InvalidQuizError) as exc:
            logger.warning("Tentative %d échouée : %s", attempt, exc)

    logger.error("Bascule sur le jeu de secours après échecs de l'IA")
    return "fallback", pick_fallback_questions()