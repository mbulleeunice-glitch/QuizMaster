import json

import pytest

from app.services.validation import InvalidQuizError, parse_and_validate


def _question(**overrides):
    q = {
        "statement": "Quel groupe caractérise un alcool ?",
        "options": [
            {"label": "A", "content": "Carbonyle"},
            {"label": "B", "content": "Hydroxyle"},
            {"label": "C", "content": "Amine"},
            {"label": "D", "content": "Ester"},
        ],
        "correct_label": "B",
        "explanation": "L'alcool possède un groupe hydroxyle -OH.",
        "advice": "Relisez la famille des alcools et notez le groupe -OH.",
    }
    q.update(overrides)
    return q


def _payload(questions):
    return json.dumps({"questions": questions})


def test_valid_quiz_is_accepted():
    result = parse_and_validate(_payload([_question() for _ in range(5)]))
    assert len(result) == 5


def test_code_fence_is_tolerated():
    raw = "```json\n" + _payload([_question() for _ in range(5)]) + "\n```"
    assert len(parse_and_validate(raw)) == 5


@pytest.mark.parametrize("raw", [
    "pas du json",
    _payload([_question() for _ in range(4)]),                     # 4 questions
    _payload([_question() for _ in range(6)]),                     # 6 questions
    _payload([_question(correct_label="E")] + [_question() for _ in range(4)]),
    _payload([_question(explanation="")] + [_question() for _ in range(4)]),
    _payload([_question(explanation="x" * 501)] + [_question() for _ in range(4)]),
    _payload([_question(advice="")] + [_question() for _ in range(4)]),
    _payload([_question(advice="x" * 301)] + [_question() for _ in range(4)]),
    _payload([{k: v for k, v in _question().items() if k != "advice"}] + [_question() for _ in range(4)]),
])
def test_invalid_quiz_is_rejected(raw):
    with pytest.raises(InvalidQuizError):
        parse_and_validate(raw)


def test_duplicate_options_are_rejected():
    q = _question(options=[
        {"label": "A", "content": "Même"},
        {"label": "B", "content": "même"},
        {"label": "C", "content": "Amine"},
        {"label": "D", "content": "Ester"},
    ])
    with pytest.raises(InvalidQuizError):
        parse_and_validate(_payload([q] + [_question() for _ in range(4)]))

def test_characters_refused_by_postgresql_are_removed():
    import json

    from app.services.ai_client import _mock_response

    data = json.loads(_mock_response())
    data["questions"][0]["statement"] = "a\x00b\ud800 ?"
    assert parse_and_validate(json.dumps(data))[0]["statement"] == "ab ?"
