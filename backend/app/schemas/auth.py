"""Schémas Pydantic de l'authentification (tâche MBU-04).

Les schémas d'entrée valident les données avant tout accès à la base ; les
schémas de sortie garantissent que ``password_hash`` ne fuit jamais.
"""

import uuid
from datetime import datetime
from typing import Literal

from pydantic import BaseModel, ConfigDict, EmailStr, Field, field_validator


def _check_password_bytes(value: str) -> str:
    """Vérifie la limite de 72 octets imposée par bcrypt."""
    if len(value.encode("utf-8")) > 72:
        raise ValueError("le mot de passe ne doit pas dépasser 72 octets")
    return value


class RegisterRequest(BaseModel):
    """Corps de ``POST /auth/register``."""

    email: EmailStr = Field(description="Adresse e-mail unique")
    password: str = Field(min_length=8, max_length=128, description="8 caractères minimum")
    full_name: str = Field(min_length=2, max_length=120, description="Nom complet")

    @field_validator("password")
    @classmethod
    def validate_password(cls, value: str) -> str:
        return _check_password_bytes(value)

    @field_validator("full_name")
    @classmethod
    def validate_full_name(cls, value: str) -> str:
        # PostgreSQL refuse le caractère nul dans un texte.
        cleaned = " ".join(value.replace("\x00", "").split())
        if len(cleaned) < 2:
            raise ValueError("le nom complet est trop court")
        return cleaned


class LoginRequest(BaseModel):
    """Corps de ``POST /auth/login``."""

    email: EmailStr
    password: str = Field(min_length=1, max_length=128)


class UserResponse(BaseModel):
    """Représentation publique d'un utilisateur (jamais de mot de passe)."""

    model_config = ConfigDict(from_attributes=True)

    id: uuid.UUID
    email: EmailStr
    full_name: str
    created_at: datetime


class TokenResponse(BaseModel):
    """Réponse de ``POST /auth/login``."""

    access_token: str
    token_type: Literal["bearer"] = "bearer"
    expires_in: int
