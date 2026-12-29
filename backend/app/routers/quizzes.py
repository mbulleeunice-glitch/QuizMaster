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
from fastapi import APIRouter, Depends
from pydantic import BaseModel
from sqlalchemy.orm import Session

from app.database import get_db                       # EVINA
from app.dependencies import get_current_user         # MBULE
from app.errors import AppError
from app.models import Course, Option, Question, Quiz  # EVINA
from app.services.quiz_service import TextTooShortError, generate_questions

router = APIRouter(prefix="/quizzes", tags=["quizzes"])


class GenerateIn(BaseModel):
    course_id: str


@router.post("/generate", status_code=201)
def generate_quiz(body: GenerateIn, db: Session = Depends(get_db), user=Depends(get_current_user)):
    course = (
        db.query(Course)
        .filter(Course.id == body.course_id, Course.user_id == user.id)
        .first()
    )
    if course is None:
        raise AppError(404, "COURS_INTROUVABLE", "Cours introuvable")

    try:
        source, questions = generate_questions(course.extracted_text)
    except TextTooShortError as exc:
        raise AppError(422, "TEXTE_INSUFFISANT", str(exc))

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

        # La réponse ne contient JAMAIS la bonne réponse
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
