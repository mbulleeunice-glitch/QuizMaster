"""Tests des trois routes d'exercice (livrable MBU-02)."""

from tests.conftest import API


def test_ping(client):
    response = client.get(f"{API}/exercices/ping")
    assert response.status_code == 200
    assert response.json() == {"message": "pong"}


def test_echo(client):
    response = client.post(f"{API}/exercices/echo", json={"message": "bonjour"})
    assert response.status_code == 201
    assert response.json() == {"message": "bonjour"}


def test_echo_validates_body(client):
    response = client.post(f"{API}/exercices/echo", json={})
    assert response.status_code == 422
    assert response.json()["code"] == "VALIDATION_ERROR"


def test_url_and_query_parameter(client):
    response = client.get(f"{API}/exercices/items/7", params={"q": "quiz"})
    assert response.status_code == 200
    assert response.json() == {"item_id": 7, "q": "quiz"}


def test_url_parameter_type_is_validated(client):
    response = client.get(f"{API}/exercices/items/abc")
    assert response.status_code == 422
    assert response.json()["code"] == "VALIDATION_ERROR"
