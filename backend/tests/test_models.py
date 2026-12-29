"""Tests du schéma de données (EVI-03) : contraintes et suppressions en cascade."""

import pytest
from sqlalchemy import func, select
from sqlalchemy.exc import IntegrityError

from app.db.database import SessionLocal
from app.models import Answer, Attempt, Course, Option, Question, Quiz, User
from tests.factories import make_attempt, make_course, make_quiz, make_user


@pytest.fixture
def db():
    with SessionLocal() as session:
        yield session


@pytest.fixture
def quiz(db):
    return make_quiz(db, make_course(db, make_user(db).id))


def test_quiz_has_ordered_questions_and_options(db, quiz):
    db.commit()
    db.expire_all()
    loaded = db.get(Quiz, quiz.id)
    assert [q.position for q in loaded.questions] == [1, 2, 3, 4, 5]
    assert [o.label for o in loaded.questions[0].options] == ["A", "B", "C", "D"]


def test_only_one_correct_option_per_question(db, quiz):
    quiz.questions[0].options[0].is_correct = True  # B est déjà correcte
    with pytest.raises(IntegrityError):
        db.flush()


def test_question_position_is_unique_in_quiz(db, quiz):
    db.add(Question(quiz_id=quiz.id, position=1, statement="?", explanation="."))
    with pytest.raises(IntegrityError):
        db.flush()


def test_quiz_cannot_be_submitted_twice(db, quiz):
    make_attempt(db, quiz, score=3)
    with pytest.raises(IntegrityError):
        make_attempt(db, quiz, score=5)


def test_score_cannot_exceed_total(db, quiz):
    with pytest.raises(IntegrityError):
        db.add(Attempt(user_id=quiz.user_id, quiz_id=quiz.id, score=6, total=5, percentage=100))
        db.flush()


def test_unknown_file_type_is_rejected(db):
    course = make_course(db, make_user(db).id)
    course.file_type = "exe"
    with pytest.raises(IntegrityError):
        db.flush()


def test_deleting_user_removes_all_their_data(db, quiz):
    attempt = make_attempt(db, quiz, score=1)
    question = quiz.questions[0]
    db.add(
        Answer(
            attempt_id=attempt.id,
            question_id=question.id,
            option_id=question.options[1].id,
            is_correct=True,
        )
    )
    db.commit()
    user_id = quiz.user_id
    db.expunge_all()

    db.delete(db.get(User, user_id))
    db.commit()
    for model in (Course, Quiz, Question, Option, Attempt, Answer):
        assert db.scalar(select(func.count()).select_from(model)) == 0, model.__tablename__
