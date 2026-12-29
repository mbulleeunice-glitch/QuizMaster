"""Schémas Pydantic des statistiques (contrat d'API §6)."""

import uuid
from datetime import datetime

from pydantic import BaseModel


class HistoryItem(BaseModel):
    """Un quiz soumis par l'utilisateur."""

    quiz_id: uuid.UUID
    title: str
    percentage: float
    submitted_at: datetime


class StatisticsResponse(BaseModel):
    """Réponse de ``GET /statistics`` (moyenne et meilleur score à 0 sans tentative)."""

    total_attempts: int
    average_percentage: float
    best_percentage: float
    history: list[HistoryItem]
