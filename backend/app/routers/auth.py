"""Routes d'authentification (tâches MBU-04 et MBU-05).

- ``POST /auth/register`` crée un compte (mot de passe haché bcrypt).
- ``POST /auth/login`` vérifie les identifiants et délivre un jeton JWT.
- ``GET  /auth/me`` est protégée et sert de référence pour les autres modules.
"""

import logging

from fastapi import APIRouter, Depends, status
from sqlalchemy import func, select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.core.deps import get_current_user
from app.core.errors import AppError
from app.core.security import (
    DUMMY_PASSWORD_HASH,
    create_access_token,
    hash_password,
    verify_password,
)
from app.db.database import get_db
from app.models.user import User
from app.schemas.auth import LoginRequest, RegisterRequest, TokenResponse, UserResponse

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/auth", tags=["Authentification"])

AUTH_HEADERS = {"WWW-Authenticate": "Bearer"}


@router.post(
    "/register",
    response_model=UserResponse,
    status_code=status.HTTP_201_CREATED,
    summary="Créer un compte",
    responses={
        409: {"description": "Un compte existe déjà avec cette adresse e-mail."},
        422: {"description": "Données invalides (mot de passe trop court, e-mail mal formé...)."},
    },
)
def register(payload: RegisterRequest, db: Session = Depends(get_db)) -> User:
    """Inscrit un nouvel utilisateur."""
    email = payload.email.lower()

    existing = db.scalar(select(User).where(func.lower(User.email) == email))
    if existing is not None:
        raise AppError(
            409,
            "Un compte existe déjà avec cette adresse e-mail.",
            "EMAIL_ALREADY_EXISTS",
        )

    user = User(
        email=email,
        password_hash=hash_password(payload.password),
        full_name=payload.full_name,
    )
    db.add(user)
    try:
        db.commit()
    except IntegrityError:
        # Protection contre deux inscriptions simultanées avec le même e-mail.
        db.rollback()
        raise AppError(
            409,
            "Un compte existe déjà avec cette adresse e-mail.",
            "EMAIL_ALREADY_EXISTS",
        )
    db.refresh(user)
    logger.info("Nouveau compte créé : %s", user.email)
    return user


@router.post(
    "/login",
    response_model=TokenResponse,
    summary="Obtenir un jeton JWT",
    responses={
        401: {"description": "Adresse e-mail ou mot de passe incorrect."},
        422: {"description": "Données invalides."},
    },
)
def login(payload: LoginRequest, db: Session = Depends(get_db)) -> TokenResponse:
    """Authentifie l'utilisateur et renvoie un jeton valable 60 minutes."""
    user = db.scalar(select(User).where(func.lower(User.email) == payload.email.lower()))

    if user is None:
        # Vérification factice pour garder un temps de réponse comparable.
        verify_password(payload.password, DUMMY_PASSWORD_HASH)
        raise AppError(
            401,
            "Adresse e-mail ou mot de passe incorrect.",
            "INVALID_CREDENTIALS",
            headers=AUTH_HEADERS,
        )

    if not verify_password(payload.password, user.password_hash):
        raise AppError(
            401,
            "Adresse e-mail ou mot de passe incorrect.",
            "INVALID_CREDENTIALS",
            headers=AUTH_HEADERS,
        )

    token, expires_in = create_access_token(subject=str(user.id))
    logger.info("Connexion réussie : %s", user.email)
    return TokenResponse(access_token=token, expires_in=expires_in)


@router.get(
    "/me",
    response_model=UserResponse,
    summary="Profil de l'utilisateur connecté",
    responses={401: {"description": "Jeton manquant, invalide ou expiré."}},
)
def read_current_user(current_user: User = Depends(get_current_user)) -> User:
    """Renvoie le profil de l'utilisateur authentifié (route protégée)."""
    return current_user
