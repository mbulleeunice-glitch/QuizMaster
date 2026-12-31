"""Tests de ``GET /quizzes/{id}`` (contrat d'API §5)."""

import uuid

from app.db.database import SessionLocal
from tests.conftest import API
from tests.factories import make_course, make_quiz, make_user


def make_quiz_for(user_id) -> str:
    """Crée un quiz appartenant à ``user_id`` et renvoie son identifiant."""
    with SessionLocal() as db:
        quiz = make_quiz(db, make_course(db, user_id))
        db.commit()
        return str(quiz.id)


def test_get_quiz_returns_questions_without_answers(client, auth_headers, registered_user):
    quiz_id = make_quiz_for(uuid.UUID(registered_user["id"]))

    response = client.get(f"{API}/quizzes/{quiz_id}", headers=auth_headers)

    assert response.status_code == 200, response.text
    body = response.json()
    assert set(body) == {"id", "title", "source", "questions"}
    assert body["id"] == quiz_id
    assert len(body["questions"]) == 5
    assert [q["position"] for q in body["questions"]] == [1, 2, 3, 4, 5]
    for question in body["questions"]:
        assert set(question) == {"id", "position", "statement", "options"}
        for option in question["options"]:
            assert set(option) == {"label", "content"}
    # Ni la bonne réponse ni le verdict d'une question ne sortent du serveur.
    assert "correct_label" not in response.text
    assert "is_correct" not in response.text


def test_get_quiz_of_another_user_is_404(client, auth_headers):
    with SessionLocal() as db:
        quiz_id = str(make_quiz(db, make_course(db, make_user(db).id)).id)
        db.commit()

    response = client.get(f"{API}/quizzes/{quiz_id}", headers=auth_headers)

    assert response.status_code == 404
    assert response.json()["code"] == "NOT_FOUND"


def test_get_quiz_with_invalid_id_is_404(client, auth_headers):
    response = client.get(f"{API}/quizzes/pas-un-uuid", headers=auth_headers)
    assert response.status_code == 404
    assert response.json()["code"] == "NOT_FOUND"


def test_get_quiz_requires_authentication(client, registered_user):
    quiz_id = make_quiz_for(uuid.UUID(registered_user["id"]))
    assert client.get(f"{API}/quizzes/{quiz_id}").status_code == 401
