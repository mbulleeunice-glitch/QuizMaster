import uuid

from fastapi import APIRouter, Depends
from pydantic import BaseModel
from sqlalchemy.orm import Session

from app.core.deps import get_current_user
from app.core.errors import AppError
from app.db.database import get_db
from app.models import Course, Option, Question, Quiz
from app.services.quiz_service import TextTooShortError, generate_questions

router = APIRouter(prefix="/quizzes", tags=["quizzes"])


class GenerateIn(BaseModel):
    course_id: str


@router.post("/generate", status_code=201)
def generate_quiz(body: GenerateIn, db: Session = Depends(get_db), user=Depends(get_current_user)):
    try:
        course_uuid = uuid.UUID(body.course_id)
    except ValueError:
        raise AppError(404, "Cours introuvable", "NOT_FOUND")

    course = (
        db.query(Course)
        .filter(Course.id == course_uuid, Course.user_id == user.id)
        .first()
    )
    if course is None:
        raise AppError(404, "Cours introuvable", "NOT_FOUND")

    try:
        source, questions = generate_questions(course.extracted_text)
    except TextTooShortError as exc:
        raise AppError(422, str(exc), "VALIDATION_ERROR")

    quiz = Quiz(user_id=user.id, course_id=course.id, title=f"Quiz : {course.title}", source=source)
    db.add(quiz)
    db.flush()

    response_questions = []
    for position, q in enumerate(questions, start=1):
        question = Question(
            quiz_id=quiz.id,
            position=position,
            statement=q["statement"],
            explanation=q["explanation"],
        )
        db.add(question)
        db.flush()

        for opt in q["options"]:
            db.add(Option(
                question_id=question.id,
                label=opt["label"],
                content=opt["content"],
                is_correct=(opt["label"] == q["correct_label"]),
            ))

        response_questions.append({
            "id": str(question.id),
            "position": position,
            "statement": q["statement"],
            "options": [{"label": o["label"], "content": o["content"]} for o in q["options"]],
        })

    db.commit()

    return {
        "id": str(quiz.id),
        "title": quiz.title,
        "source": source,
        "questions": response_questions,
    }
