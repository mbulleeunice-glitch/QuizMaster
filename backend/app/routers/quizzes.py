import uuid
from decimal import Decimal

from fastapi import APIRouter, Depends
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.core.deps import get_current_user
from app.core.errors import AppError
from app.db.database import get_db
from app.models import Answer, Attempt, Course, Option, Question, Quiz
from app.schemas.quiz import GenerateIn, QuizOut, QuizSubmitIn, QuizSubmitOut
from app.services.quiz_service import TextTooShortError, generate_questions

router = APIRouter(prefix="/quizzes", tags=["quizzes"])


def _get_quiz(db: Session, quiz_id: str, user_id: uuid.UUID) -> Quiz:
    """Charge un quiz appartenant à l'utilisateur, sinon 404 NOT_FOUND."""
    try:
        qid = uuid.UUID(quiz_id)
    except (ValueError, AttributeError):
        raise AppError(404, "Quiz introuvable", "NOT_FOUND")
    quiz = db.query(Quiz).filter(Quiz.id == qid, Quiz.user_id == user_id).first()
    if quiz is None:
        raise AppError(404, "Quiz introuvable", "NOT_FOUND")
    return quiz


@router.get("/{quiz_id}", response_model=QuizOut)
def get_quiz(quiz_id: str, db: Session = Depends(get_db), user=Depends(get_current_user)):
    """Renvoie le quiz de l'utilisateur, sans aucune bonne réponse."""
    quiz = _get_quiz(db, quiz_id, user.id)
    questions = []
    for q in quiz.questions:
        questions.append({
            "id": str(q.id),
            "position": q.position,
            "statement": q.statement,
            "options": [{"label": o.label, "content": o.content} for o in q.options],
        })
    return {"id": str(quiz.id), "title": quiz.title, "source": quiz.source, "questions": questions}


@router.post("/{quiz_id}/submit", response_model=QuizSubmitOut)
def submit_quiz(quiz_id: str, body: QuizSubmitIn, db: Session = Depends(get_db), user=Depends(get_current_user)):
    """Corrige la tentative : score, pourcentage et bonne réponse par question."""
    quiz = _get_quiz(db, quiz_id, user.id)
    questions = list(quiz.questions)
    if len(questions) == 0:
        raise AppError(400, "Quiz invalide", "BAD_REQUEST")
    qmap = {q.id: q for q in questions}
    if len(body.answers) != len(questions):
        raise AppError(400, "Nombre de réponses incorrect", "BAD_REQUEST")
    seen = set()
    for a in body.answers:
        if a.question_id not in qmap:
            raise AppError(400, "Question inconnue", "BAD_REQUEST")
        if a.question_id in seen:
            raise AppError(400, "Réponse dupliquée", "BAD_REQUEST")
        seen.add(a.question_id)
        opt_labels = {o.label for o in qmap[a.question_id].options}
        if a.option_label not in opt_labels:
            raise AppError(400, "Option invalide", "BAD_REQUEST")

    score = 0
    corrections = []
    answer_rows = []
    for a in body.answers:
        q = qmap[a.question_id]
        correct_opt = next(o for o in q.options if o.is_correct)
        chosen_opt = next(o for o in q.options if o.label == a.option_label)
        is_correct = (chosen_opt.id == correct_opt.id)
        if is_correct:
            score += 1
        corrections.append({
            "question_id": q.id,
            "correct_label": correct_opt.label,
            "is_correct": is_correct,
            "explanation": q.explanation,
            "advice": None if is_correct else (q.advice or None),
        })
        answer_rows.append((q.id, chosen_opt.id, is_correct))

    total = len(questions)
    percentage = (Decimal(score * 100) / Decimal(total)).quantize(Decimal("0.01"))

    attempt = Attempt(user_id=user.id, quiz_id=quiz.id, score=score, total=total, percentage=percentage)
    db.add(attempt)
    try:
        db.flush()
    except IntegrityError:
        db.rollback()
        raise AppError(409, "Quiz déjà soumis", "ALREADY_SUBMITTED")
    for qid, optid, ic in answer_rows:
        db.add(Answer(attempt_id=attempt.id, question_id=qid, option_id=optid, is_correct=ic))
    db.commit()
    db.refresh(attempt)

    return {
        "attempt_id": attempt.id,
        "score": attempt.score,
        "total": attempt.total,
        "percentage": float(percentage),
        "corrections": corrections,
    }


@router.post("/generate", response_model=QuizOut, status_code=201)
def generate_quiz(body: GenerateIn, db: Session = Depends(get_db), user=Depends(get_current_user)):
    """Génère 5 questions sur un cours de l'utilisateur (IA ou secours)."""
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

    # Rend la connexion au pool : l'appel à l'IA peut durer une minute et
    # plusieurs générations simultanées épuiseraient les connexions.
    db.commit()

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
            advice=q.get("advice", ""),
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