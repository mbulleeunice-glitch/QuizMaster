"""Fabriques de données pour les tests de persistance."""

from datetime import datetime
from decimal import Decimal

from app.models import Attempt, Course, Option, Question, Quiz, User


def make_user(db, email="autre@supptic.cm") -> User:
    user = User(email=email, password_hash="hash-de-test", full_name="Autre Étudiant")
    db.add(user)
    db.flush()
    return user


def make_course(db, user_id, title="Réseaux L2") -> Course:
    course = Course(
        user_id=user_id,
        title=title,
        original_filename="cours.md",
        file_type="md",
        extracted_text="Texte du cours",
        char_count=14,
    )
    db.add(course)
    db.flush()
    return course


def make_quiz(db, course: Course) -> Quiz:
    quiz = Quiz(
        user_id=course.user_id,
        course_id=course.id,
        title=f"Quiz : {course.title}",
        source="ai",
        questions=[
            Question(
                position=position,
                statement=f"Question {position} ?",
                explanation="Explication.",
                advice="Conseil de révision pour cette question.",
                options=[
                    Option(label=label, content=f"Choix {label}", is_correct=label == "B")
                    for label in "ABCD"
                ],
            )
            for position in range(1, 6)
        ],
    )
    db.add(quiz)
    db.flush()
    return quiz


def make_attempt(db, quiz: Quiz, score: int, submitted_at: datetime | None = None) -> Attempt:
    attempt = Attempt(
        user_id=quiz.user_id,
        quiz_id=quiz.id,
        score=score,
        total=5,
        percentage=Decimal(score * 100) / 5,
    )
    if submitted_at is not None:
        attempt.submitted_at = submitted_at
    db.add(attempt)
    db.flush()
    return attempt
