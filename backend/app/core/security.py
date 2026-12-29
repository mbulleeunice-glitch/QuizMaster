"""Hachage des mots de passe et génération/vérification des jetons JWT.

Tâche MBU-04 : le mot de passe n'est jamais stocké ni renvoyé en clair.
Tâche MBU-05 : la route protégée décode le jeton et retrouve l'utilisateur.
"""

from datetime import datetime, timedelta, timezone

import bcrypt
import jwt

from app.core.config import settings

# Limite technique de bcrypt : 72 octets. Testé en amont par les schémas
# Pydantic pour renvoyer une erreur 422 explicite.
BCRYPT_MAX_BYTES = 72


def hash_password(password: str) -> str:
    """Hache un mot de passe avec bcrypt (sel aléatoire inclus)."""
    raw = password.encode("utf-8")
    if len(raw) > BCRYPT_MAX_BYTES:
        raise ValueError("Le mot de passe dépasse la limite de 72 octets de bcrypt.")
    return bcrypt.hashpw(raw, bcrypt.gensalt()).decode("utf-8")


def verify_password(password: str, password_hash: str) -> bool:
    """Vérifie un mot de passe en clair contre son hachage bcrypt."""
    try:
        return bcrypt.checkpw(password.encode("utf-8"), password_hash.encode("utf-8"))
    except (ValueError, TypeError):
        # Hachage absent ou corrompu : on refuse l'authentification.
        return False


def create_access_token(subject: str) -> tuple[str, int]:
    """Crée un jeton d'accès signé.

    :param subject: identifiant de l'utilisateur (champ ``sub`` du JWT).
    :return: (jeton encodé, durée de validité en secondes).
    """
    expires_delta = timedelta(minutes=settings.access_token_expire_minutes)
    now = datetime.now(timezone.utc)
    payload = {
        "sub": subject,
        "type": "access",
        "iat": now,
        "exp": now + expires_delta,
    }
    token = jwt.encode(payload, settings.secret_key, algorithm=settings.algorithm)
    return token, int(expires_delta.total_seconds())


def decode_access_token(token: str) -> dict:
    """Décode et valide un jeton JWT.

    Lève ``jwt.ExpiredSignatureError`` si le jeton est expiré et
    ``jwt.InvalidTokenError`` s'il est malformé ou mal signé.
    """
    return jwt.decode(
        token,
        settings.secret_key,
        algorithms=[settings.algorithm],
        options={"require": ["exp", "sub"]},
    )


# Hachage factice utilisé pour garder un temps de réponse constant lorsque
# l'e-mail saisi n'existe pas (limite l'énumération de comptes).
DUMMY_PASSWORD_HASH = "$2b$12$SsXO5jeDrDCJo2M0wkerW.j1a70E0BxzfnEPc81WoOz/kFvp3gzKu"
