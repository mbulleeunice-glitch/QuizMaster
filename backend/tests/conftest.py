"""Fixtures partagées des tests du backend.

L'environnement est configuré AVANT l'import de l'application : les tests
utilisent une base SQLite temporaire et une clé JWT de test, jamais la base de
développement.
"""

import os
import tempfile
from pathlib import Path

_TEST_DIR = Path(tempfile.mkdtemp(prefix="quizmaster-tests-"))
# TEST_DATABASE_URL permet de rejouer la suite sur un PostgreSQL JETABLE (ses
# tables sont supprimées à chaque test) ; SQLite temporaire sinon.
os.environ["DATABASE_URL"] = (
    os.environ.get("TEST_DATABASE_URL")
    or f"sqlite:///{(_TEST_DIR / 'test.db').as_posix()}"
)
os.environ["SECRET_KEY"] = "test-secret-key-not-for-production"
os.environ["ACCESS_TOKEN_EXPIRE_MINUTES"] = "60"
# Les tests n'appellent jamais Gemini : mode simulé imposé par la suite.
os.environ["AI_PROVIDER"] = "mock"

import pytest  # noqa: E402
from fastapi.testclient import TestClient  # noqa: E402

from app.core.config import settings  # noqa: E402
from app.db.database import Base, engine  # noqa: E402
from app.main import app  # noqa: E402
from app.models import User  # noqa: E402,F401  (enregistre le modèle)

API = settings.api_v1_prefix

USER_PAYLOAD = {
    "email": "etudiant@supptic.cm",
    "password": "MotDePasse2026",
    "full_name": "Victoire Olama",
}


@pytest.fixture(autouse=True)
def clean_database():
    """Repart d'une base vide avant chaque test."""
    Base.metadata.drop_all(bind=engine)
    Base.metadata.create_all(bind=engine)
    yield
    Base.metadata.drop_all(bind=engine)


@pytest.fixture
def client():
    """Client de test FastAPI (le lifespan crée les tables)."""
    with TestClient(app) as test_client:
        yield test_client


@pytest.fixture
def registered_user(client) -> dict[str, str]:
    """Crée un compte de test et renvoie les données saisies + son id."""
    response = client.post(f"{API}/auth/register", json=USER_PAYLOAD)
    assert response.status_code == 201, response.text
    return {**USER_PAYLOAD, "id": response.json()["id"]}


@pytest.fixture
def auth_headers(client, registered_user) -> dict[str, str]:
    """Connecte l'utilisateur de test et renvoie l'en-tête Authorization."""
    response = client.post(
        f"{API}/auth/login",
        json={
            "email": registered_user["email"],
            "password": registered_user["password"],
        },
    )
    assert response.status_code == 200, response.text
    token = response.json()["access_token"]
    return {"Authorization": f"Bearer {token}"}
