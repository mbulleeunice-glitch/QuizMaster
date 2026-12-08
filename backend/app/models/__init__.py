"""Modèles SQLAlchemy de QuizMaster.

Ce module expose le modèle ``User`` nécessaire à l'authentification.
EVINA (EVI-03) ajoutera les six autres tables du cahier des charges (§4) :
courses, quizzes, questions, options, attempts et answers.
"""

from app.models.user import User

__all__ = ["User"]
