"""Dépendances FastAPI transverses (tâche MBU-05).

``get_current_user`` protège une route : sans jeton valide, l'API répond 401
au format d'erreur normalisé.
"""

import uuid

from fastapi import Depends
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from jwt import ExpiredSignatureError, InvalidTokenError
from sqlalchemy.orm import Session

from app.core.errors import AppError
from app.core.security import decode_access_token
from app.db.database import get_db
from app.models.user import User

# auto_error=False : on gère nous-mêmes l'absence de jeton pour renvoyer le
# format {"detail", "code"} au lieu du message par défaut de FastAPI.
bearer_scheme = HTTPBearer(
    auto_error=False,
    description="Jeton JWT renvoyé par POST /api/v1/auth/login",
)

UNAUTHORIZED_HEADERS = {"WWW-Authenticate": "Bearer"}


def get_current_user(
    credentials: HTTPAuthorizationCredentials | None = Depends(bearer_scheme),
    db: Session = Depends(get_db),
) -> User:
    """Retourne l'utilisateur authentifié à partir du jeton Bearer."""
    if credentials is None or not credentials.credentials:
        raise AppError(
            401,
            "Jeton d'authentification manquant.",
            "NOT_AUTHENTICATED",
            headers=UNAUTHORIZED_HEADERS,
        )

    try:
        payload = decode_access_token(credentials.credentials)
    except ExpiredSignatureError:
        raise AppError(
            401,
            "Le jeton a expiré, veuillez vous reconnecter.",
            "TOKEN_EXPIRED",
            headers=UNAUTHORIZED_HEADERS,
        )
    except InvalidTokenError:
        raise AppError(
            401,
            "Jeton d'authentification invalide.",
            "INVALID_TOKEN",
            headers=UNAUTHORIZED_HEADERS,
        )

    try:
        user_id = uuid.UUID(str(payload.get("sub")))
    except (TypeError, ValueError):
        raise AppError(
            401,
            "Jeton d'authentification invalide.",
            "INVALID_TOKEN",
            headers=UNAUTHORIZED_HEADERS,
        )

    user = db.get(User, user_id)
    if user is None:
        # Compte supprimé entre-temps : le jeton n'est plus valable.
        raise AppError(
            401,
            "Jeton d'authentification invalide.",
            "INVALID_TOKEN",
            headers=UNAUTHORIZED_HEADERS,
        )
    return user
