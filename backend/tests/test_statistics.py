"""Tests de ``GET /statistics`` (contrat d'API §6)."""

import uuid
from datetime import datetime, timezone

from app.db.database import SessionLocal
from tests.conftest import API
from tests.factories import make_attempt, make_course, make_quiz, make_user

URL = f"{API}/statistics"


def test_statistics_without_attempt(client, auth_headers):
    response = client.get(URL, headers=auth_headers)
    assert response.status_code == 200
    assert response.json() == {
        "total_attempts": 0,
        "average_percentage": 0,
        "best_percentage": 0,
        "history": [],
    }


def test_statistics_aggregate_only_own_attempts(client, auth_headers, registered_user):
    with SessionLocal() as db:
        user_id = uuid.UUID(registered_user["id"])
        for day, score in enumerate((3, 4, 3), start=1):
            quiz = make_quiz(db, make_course(db, user_id, title=f"Cours {day}"))
            make_attempt(db, quiz, score, datetime(2026, 11, day, tzinfo=timezone.utc))
        other = make_quiz(db, make_course(db, make_user(db).id))
        make_attempt(db, other, score=5)
        db.commit()

    body = client.get(URL, headers=auth_headers).json()
    assert body["total_attempts"] == 3
    assert body["average_percentage"] == 66.67
    assert body["best_percentage"] == 80
    assert [item["title"] for item in body["history"]] == [
        "Quiz : Cours 3",
        "Quiz : Cours 2",
        "Quiz : Cours 1",
    ]
    assert set(body["history"][0]) == {"quiz_id", "title", "percentage", "submitted_at"}


def test_statistics_require_authentication(client):
    assert client.get(URL).status_code == 401
