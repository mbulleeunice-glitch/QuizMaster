"""Modèles SQLAlchemy de QuizMaster (cahier des charges §4).

Tous les modèles sont importés ici afin d'être enregistrés dans les
métadonnées utilisées par ``init_db`` et par Alembic.
"""

from app.models.attempt import Answer, Attempt
from app.models.course import Course
from app.models.quiz import Option, Question, Quiz
from app.models.user import User

__all__ = ["Answer", "Attempt", "Course", "Option", "Question", "Quiz", "User"]
