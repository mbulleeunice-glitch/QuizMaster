"""Routes des statistiques (BF-10 et BF-11).

Le routeur est protégé par JWT (``get_current_user``).

À implémenter par : EVINA (requêtes d'agrégation) avec relecture de MBULE.
Endpoint attendu (§5.8) :

- GET /statistics : total des tentatives, moyenne, meilleur score, historique

Le squelette est volontairement vide jusqu'à l'intégration.
"""

from fastapi import APIRouter, Depends

from app.core.deps import get_current_user

router = APIRouter(
    prefix="/statistics",
    tags=["Statistiques"],
    dependencies=[Depends(get_current_user)],
)
