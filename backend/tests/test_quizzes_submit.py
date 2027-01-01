"""Tests de ``POST /quizzes/{id}/submit`` (contrat d'API §5)."""

import uuid
from decimal import Decimal

from app.db.database import SessionLocal
from app.models import Answer, Attempt
from tests.conftest import API
from tests.factories import make_course, make_quiz, make_user

# Dans tests/factories.py, la bonne réponse de chaque question est « B ».
CORRECT_LABEL = "B"


def create_quiz(user_id) -> str:
    """Crée un quiz appartenant à ``user_id`` et renvoie son identifiant."""
    with SessionLocal() as db:
        quiz = make_quiz(db, make_course(db, user_id))
        db.commit()
        return str(quiz.id)


def question_ids(client, headers, quiz_id) -> list[str]:
    body = client.get(f"{API}/quizzes/{quiz_id}", headers=headers).json()
    return [question["id"] for question in body["questions"]]


def answers_for(client, headers, quiz_id, chosen_label=CORRECT_LABEL) -> list[dict]:
    return [
        {"question_id": qid, "option_label": chosen_label}
        for qid in question_ids(client, headers, quiz_id)
    ]


def test_submit_scores_and_returns_corrections(client, auth_headers, registered_user):
    quiz_id = create_quiz(uuid.UUID(registered_user["id"]))
    payload = answers_for(client, auth_headers, quiz_id)
    # Une seule réponse fausse sur cinq.
    payload[-1]["option_label"] = "A"

    response = client.post(f"{API}/quizzes/{quiz_id}/submit", headers=auth_headers, json={"answers": payload})

    assert response.status_code == 200, response.text
    body = response.json()
    assert set(body) == {"attempt_id", "score", "total", "percentage", "corrections"}
    assert body["score"] == 4
    assert body["total"] == 5
    assert body["percentage"] == 80.0
    assert len(body["corrections"]) == 5
    for index, correction in enumerate(body["corrections"]):
        assert set(correction) == {"question_id", "correct_label", "is_correct", "explanation", "advice"}
        assert correction["question_id"] == payload[index]["question_id"]
        assert correction["correct_label"] == CORRECT_LABEL
        assert correction["is_correct"] == (index < 4)
        assert correction["explanation"]
        # advice uniquement pour la question fausse (la dernière, index 4)
        assert correction["advice"] == ("Conseil de révision pour cette question." if index == 4 else None)

    with SessionLocal() as db:
        attempt = db.query(Attempt).one()
        assert attempt.score == 4
        assert attempt.total == 5
        assert attempt.percentage == Decimal("80.00")
        assert db.query(Answer).count() == 5
        assert sum(1 for answer in db.query(Answer).all() if answer.is_correct) == 4


def test_submit_twice_is_409(client, auth_headers, registered_user):
    quiz_id = create_quiz(uuid.UUID(registered_user["id"]))
    payload = answers_for(client, auth_headers, quiz_id)
    url = f"{API}/quizzes/{quiz_id}/submit"

    first = client.post(url, headers=auth_headers, json={"answers": payload})
    assert first.status_code == 200, first.text

    second = client.post(url, headers=auth_headers, json={"answers": payload})
    assert second.status_code == 409
    assert second.json()["code"] == "ALREADY_SUBMITTED"


def test_submit_another_users_quiz_is_404(client, auth_headers):
    with SessionLocal() as db:
        quiz_id = str(make_quiz(db, make_course(db, make_user(db).id)).id)
        db.commit()

    payload = [{"question_id": str(uuid.uuid4()), "option_label": "A"} for _ in range(5)]
    response = client.post(f"{API}/quizzes/{quiz_id}/submit", headers=auth_headers, json={"answers": payload})

    assert response.status_code == 404
    assert response.json()["code"] == "NOT_FOUND"


def test_submit_incomplete_answers_is_400(client, auth_headers, registered_user):
    quiz_id = create_quiz(uuid.UUID(registered_user["id"]))
    payload = answers_for(client, auth_headers, quiz_id)[:-1]

    response = client.post(f"{API}/quizzes/{quiz_id}/submit", headers=auth_headers, json={"answers": payload})

    assert response.status_code == 400
    assert response.json()["code"] == "BAD_REQUEST"


def test_submit_requires_authentication(client, registered_user):
    quiz_id = create_quiz(uuid.UUID(registered_user["id"]))
    payload = [{"question_id": quiz_id, "option_label": "A"} for _ in range(5)]
    response = client.post(f"{API}/quizzes/{quiz_id}/submit", json={"answers": payload})
    assert response.status_code == 401
