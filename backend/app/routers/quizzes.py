"""Routes des quiz (BF-06 à BF-09).

Le routeur est protégé par JWT (``get_current_user``).

À implémenter par : OLAMA (génération IA + secours), EVINA (persistance) et
MBULE (intégration, MBU-06). Endpoints attendus (§5.5 à §5.7) :

- POST /quizzes/generate     : génère un quiz de 5 questions
- GET  /quizzes/{id}         : récupère un quiz sans les bonnes réponses
- POST /quizzes/{id}/submit  : soumet les réponses et renvoie la correction

Le squelette est volontairement vide jusqu'à l'intégration des services.
"""

from fastapi import APIRouter, Depends

from app.core.deps import get_current_user

router = APIRouter(
    prefix="/quizzes",
    tags=["Quiz"],
    dependencies=[Depends(get_current_user)],
)
