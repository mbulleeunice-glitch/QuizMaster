"""Schémas Pydantic des cours (contrat d'API §4)."""

import uuid
from datetime import datetime
from typing import Literal

from pydantic import BaseModel, ConfigDict


class CourseItem(BaseModel):
    """Élément de ``GET /courses``."""

    model_config = ConfigDict(from_attributes=True)

    id: uuid.UUID
    title: str
    file_type: Literal["pdf", "docx", "md"]
    created_at: datetime


class CourseCreated(CourseItem):
    """Réponse de ``POST /courses/upload``."""

    char_count: int


class CourseList(BaseModel):
    """Réponse de ``GET /courses``."""

    total: int
    items: list[CourseItem]
