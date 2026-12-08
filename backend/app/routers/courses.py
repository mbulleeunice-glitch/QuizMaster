"""Routes des cours (BF-03 à BF-05).

Le routeur est déjà protégé par JWT : toute route ajoutée ici hérite de la
dépendance ``get_current_user``.

À implémenter par : EVINA (persistance) et OLAMA (extraction du texte) /
NGWA (client Android). Endpoints attendus (cahier des charges §5.3 et §5.4) :

- POST /courses/upload : multipart (file, title), 201 / 413 / 415 / 422
- GET  /courses        : liste des cours de l'utilisateur connecté

Le squelette est volontairement vide : il évite d'exposer des routes qui
renverraient de fausses réponses avant l'intégration (tâche MBU-06).
"""

from fastapi import APIRouter, Depends

from app.core.deps import get_current_user

router = APIRouter(
    prefix="/courses",
    tags=["Cours"],
    dependencies=[Depends(get_current_user)],
)
