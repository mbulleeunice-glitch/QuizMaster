"""Routes des statistiques (BF-10 et BF-11).

- ``GET /statistics`` : total des tentatives, moyenne, meilleur score et
  historique de l'utilisateur connecté.
"""

from fastapi import APIRouter, Depends
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.core.deps import get_current_user
from app.db.database import get_db
from app.models import Attempt, Quiz, User
from app.schemas.statistics import HistoryItem, StatisticsResponse

router = APIRouter(
    prefix="/statistics",
    tags=["Statistiques"],
    dependencies=[Depends(get_current_user)],
)


@router.get("", response_model=StatisticsResponse, summary="Historique et statistiques")
def read_statistics(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> StatisticsResponse:
    """Agrège les tentatives de l'utilisateur, de la plus récente à la plus ancienne."""
    total, average, best = db.execute(
        select(
            func.count(Attempt.id),
            func.avg(Attempt.percentage),
            func.max(Attempt.percentage),
        ).where(Attempt.user_id == current_user.id)
    ).one()
    rows = db.execute(
        select(Attempt.quiz_id, Quiz.title, Attempt.percentage, Attempt.submitted_at)
        .join(Quiz, Quiz.id == Attempt.quiz_id)
        .where(Attempt.user_id == current_user.id)
        .order_by(Attempt.submitted_at.desc(), Attempt.id)
    ).all()
    return StatisticsResponse(
        total_attempts=total,
        average_percentage=round(float(average or 0), 2),
        best_percentage=float(best or 0),
        history=[HistoryItem(**row._mapping) for row in rows],
    )
