"""Tests de ``POST /quizzes/generate`` (contrat d'API §5)."""

import uuid

from app.db.database import SessionLocal
from tests.conftest import API
from tests.factories import make_course, make_user

GENERATE = f"{API}/quizzes/generate"

# Assez de matière pour dépasser la longueur minimale exigée (300 caractères).
COURSE_TEXT = "# Réseaux\n" + (
    "Le protocole TCP garantit la livraison fiable des paquets grâce aux accusés de réception. "
    * 10
)


def upload_course(client, headers, text=COURSE_TEXT, title="Réseaux L2") -> str:
    """Importe un cours Markdown et renvoie son identifiant."""
    response = client.post(
        f"{API}/courses/upload",
        headers=headers,
        files={"file": ("cours.md", text.encode())},
        data={"title": title},
    )
    assert response.status_code == 201, response.text
    return response.json()["id"]


def test_generate_returns_five_questions_without_answers(client, auth_headers):
    course_id = upload_course(client, auth_headers)

    response = client.post(GENERATE, headers=auth_headers, json={"course_id": course_id})

    assert response.status_code == 201, response.text
    body = response.json()
    assert set(body) == {"id", "title", "source", "questions"}
    assert body["source"] == "ai"
    assert body["title"] == "Quiz : Réseaux L2"
    assert len(body["questions"]) == 5
    assert [q["position"] for q in body["questions"]] == [1, 2, 3, 4, 5]
    for question in body["questions"]:
        assert set(question) == {"id", "position", "statement", "options"}
        assert [o["label"] for o in question["options"]] == ["A", "B", "C", "D"]
        for option in question["options"]:
            assert set(option) == {"label", "content"}
    # La bonne réponse ne doit jamais transiter vers le client.
    assert "correct" not in response.text
    assert "is_correct" not in response.text


def test_generate_requires_authentication(client):
    response = client.post(GENERATE, json={"course_id": str(uuid.uuid4())})
    assert response.status_code == 401
    assert response.json()["code"] == "NOT_AUTHENTICATED"


def test_generate_with_unknown_or_invalid_course_is_404(client, auth_headers):
    for course_id in (str(uuid.uuid4()), "pas-un-uuid"):
        response = client.post(GENERATE, headers=auth_headers, json={"course_id": course_id})
        assert response.status_code == 404, response.text
        assert response.json()["code"] == "NOT_FOUND"


def test_generate_refuses_another_users_course(client, auth_headers):
    with SessionLocal() as db:
        course = make_course(db, make_user(db).id, title="Cours d'un autre")
        db.commit()

    response = client.post(GENERATE, headers=auth_headers, json={"course_id": str(course.id)})

    assert response.status_code == 404
    assert response.json()["code"] == "NOT_FOUND"


def test_generate_with_too_short_course_is_422(client, auth_headers):
    course_id = upload_course(client, auth_headers, text="# TCP\nTrop court")

    response = client.post(GENERATE, headers=auth_headers, json={"course_id": course_id})

    assert response.status_code == 422
    assert response.json()["code"] == "VALIDATION_ERROR"
