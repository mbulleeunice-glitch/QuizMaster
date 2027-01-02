"""Tests de l'authentification (MBU-04 et MBU-05).

Couvre l'inscription, la connexion, le hachage bcrypt, la protection JWT et le
format d'erreur normalisé.
"""

from datetime import datetime, timedelta, timezone

import jwt
import pytest
from sqlalchemy import select

from app.core.config import settings
from app.core.security import verify_password
from app.db.database import SessionLocal
from app.models.user import User
from tests.conftest import API, USER_PAYLOAD


def test_docs_accessible(client):
    """MBU-01 : la documentation Swagger est disponible."""
    response = client.get("/docs")
    assert response.status_code == 200


def test_health(client):
    assert client.get("/health").json() == {"status": "ok"}


def test_register_creates_user(client):
    response = client.post(f"{API}/auth/register", json=USER_PAYLOAD)
    assert response.status_code == 201
    body = response.json()
    assert body["email"] == USER_PAYLOAD["email"]
    assert body["full_name"] == USER_PAYLOAD["full_name"]
    assert body["id"]
    assert body["created_at"]
    # Aucune donnée sensible ne doit être renvoyée.
    assert "password" not in body
    assert "password_hash" not in body


def test_register_normalizes_email(client):
    payload = {**USER_PAYLOAD, "email": "Etudiant@SUPPTIC.cm"}
    response = client.post(f"{API}/auth/register", json=payload)
    assert response.status_code == 201
    assert response.json()["email"] == "etudiant@supptic.cm"


def test_register_rejects_duplicate_email(client, registered_user):
    response = client.post(f"{API}/auth/register", json=USER_PAYLOAD)
    assert response.status_code == 409
    assert response.json()["code"] == "EMAIL_ALREADY_EXISTS"
    assert set(response.json()) == {"detail", "code"}


def test_register_rejects_short_password(client):
    payload = {**USER_PAYLOAD, "password": "court"}
    response = client.post(f"{API}/auth/register", json=payload)
    assert response.status_code == 422
    assert response.json()["code"] == "VALIDATION_ERROR"
    assert set(response.json()) == {"detail", "code"}


def test_register_rejects_invalid_email(client):
    payload = {**USER_PAYLOAD, "email": "pas-un-email"}
    response = client.post(f"{API}/auth/register", json=payload)
    assert response.status_code == 422
    assert response.json()["code"] == "VALIDATION_ERROR"


def test_password_is_hashed_in_database(client, registered_user):
    """Critère TST-01 : le mot de passe n'apparaît jamais en clair en base."""
    with SessionLocal() as db:
        user = db.scalar(select(User).where(User.email == registered_user["email"]))
        assert user is not None
        assert user.password_hash != registered_user["password"]
        assert user.password_hash.startswith("$2")
        assert verify_password(registered_user["password"], user.password_hash)


def test_login_returns_jwt(client, registered_user):
    response = client.post(
        f"{API}/auth/login",
        json={
            "email": registered_user["email"],
            "password": registered_user["password"],
        },
    )
    assert response.status_code == 200
    body = response.json()
    assert body["token_type"] == "bearer"
    assert body["expires_in"] == settings.access_token_expire_minutes * 60
    assert body["access_token"].count(".") == 2  # structure JWT

    payload = jwt.decode(
        body["access_token"],
        settings.secret_key,
        algorithms=[settings.algorithm],
    )
    assert payload["sub"] == registered_user["id"]


def test_login_is_case_insensitive_on_email(client, registered_user):
    response = client.post(
        f"{API}/auth/login",
        json={
            "email": registered_user["email"].upper(),
            "password": registered_user["password"],
        },
    )
    assert response.status_code == 200


@pytest.mark.parametrize(
    "email,password",
    [
        ("etudiant@supptic.cm", "MauvaisMotDePasse"),
        ("inconnu@supptic.cm", "MotDePasse2026"),
    ],
)
def test_login_rejects_bad_credentials(client, registered_user, email, password):
    response = client.post(f"{API}/auth/login", json={"email": email, "password": password})
    assert response.status_code == 401
    assert response.json()["code"] == "INVALID_CREDENTIALS"
    assert set(response.json()) == {"detail", "code"}


def test_protected_route_requires_token(client):
    """Critère MBU-05 / TST-03 : 401 sans jeton, au format normalisé."""
    response = client.get(f"{API}/auth/me")
    assert response.status_code == 401
    assert response.json()["code"] == "NOT_AUTHENTICATED"
    assert response.headers.get("WWW-Authenticate") == "Bearer"
    assert set(response.json()) == {"detail", "code"}


def test_protected_route_with_valid_token(client, registered_user, auth_headers):
    response = client.get(f"{API}/auth/me", headers=auth_headers)
    assert response.status_code == 200
    assert response.json()["id"] == registered_user["id"]
    assert "password_hash" not in response.json()


def test_protected_route_with_invalid_token(client):
    response = client.get(
        f"{API}/auth/me", headers={"Authorization": "Bearer jeton.invalide.ici"}
    )
    assert response.status_code == 401
    assert response.json()["code"] == "INVALID_TOKEN"


def test_protected_route_with_expired_token(client, registered_user):
    now = datetime.now(timezone.utc)
    expired = jwt.encode(
        {
            "sub": registered_user["id"],
            "type": "access",
            "iat": now - timedelta(hours=2),
            "exp": now - timedelta(hours=1),
        },
        settings.secret_key,
        algorithm=settings.algorithm,
    )
    response = client.get(
        f"{API}/auth/me", headers={"Authorization": f"Bearer {expired}"}
    )
    assert response.status_code == 401
    assert response.json()["code"] == "TOKEN_EXPIRED"


def test_unknown_route_uses_error_format(client):
    response = client.get(f"{API}/route-inexistante")
    assert response.status_code == 404
    assert response.json()["code"] == "NOT_FOUND"
    assert set(response.json()) == {"detail", "code"}


def test_register_removes_nul_from_name(client):
    payload = {**USER_PAYLOAD, "full_name": "Evina\x00 Mbaho"}
    response = client.post(f"{API}/auth/register", json=payload)
    assert response.status_code == 201
    assert response.json()["full_name"] == "Evina Mbaho"
