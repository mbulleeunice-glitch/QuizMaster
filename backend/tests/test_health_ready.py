"""Tests des sondes de disponibilité : /health (vivant) et /ready (base vérifiée)."""

from app.main import app
from tests.conftest import API


def test_health_ok(client):
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json() == {"status": "ok"}


def test_ready_ok_when_database_answers(client):
    response = client.get("/ready")
    assert response.status_code == 200
    assert response.json() == {"status": "ready", "database": "ok"}


def test_ready_503_when_database_unavailable(client, monkeypatch):
    def base_en_panne():
        raise RuntimeError("connexion refusée (détail interne de test)")

    import app.main as main_module

    monkeypatch.setattr(main_module, "_base_de_donnees_ok", base_en_panne)

    response = client.get("/ready")

    assert response.status_code == 503
    body = response.json()
    assert body == {"status": "not_ready", "database": "unavailable"}
    # Aucune information sensible exposée.
    assert "connexion refusée" not in response.text
    assert "sqlite" not in response.text
    assert "postgresql" not in response.text


def test_health_stays_ok_even_if_database_down(client, monkeypatch):
    import app.main as main_module

    monkeypatch.setattr(main_module, "_base_de_donnees_ok", lambda: (_ for _ in ()).throw(RuntimeError("panne")))
    assert client.get("/health").status_code == 200


def test_api_prefix_unaffected(client):
    assert API == "/api/v1"
    assert app.title
