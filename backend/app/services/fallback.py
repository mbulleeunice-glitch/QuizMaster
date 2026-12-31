import json
import random
from functools import lru_cache
from pathlib import Path

FALLBACK_PATH = Path(__file__).resolve().parent.parent / "fallback" / "quiz_secours.json"


@lru_cache(maxsize=1)
def _load_all() -> list[dict]:
    with FALLBACK_PATH.open(encoding="utf-8") as f:
        return json.load(f)["quizzes"]


def pick_fallback_questions() -> list[dict]:
    return random.choice(_load_all())["questions"]