"""Schémas Pydantic des quiz (contrat d'API §5)."""

import uuid
from typing import Literal

from pydantic import BaseModel, ConfigDict


class OptionOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    label: str
    content: str


class QuestionOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: uuid.UUID
    position: int
    statement: str
    options: list[OptionOut]


class QuizOut(BaseModel):
    id: uuid.UUID
    title: str
    source: str
    questions: list[QuestionOut]


class AnswerIn(BaseModel):
    question_id: uuid.UUID
    option_label: Literal["A", "B", "C", "D"]


class QuizSubmitIn(BaseModel):
    answers: list[AnswerIn]


class CorrectionOut(BaseModel):
    question_id: uuid.UUID
    correct_label: str
    is_correct: bool
    explanation: str
    # Conseil présent uniquement pour les questions fausses, null sinon.
    advice: str | None = None


class QuizSubmitOut(BaseModel):
    attempt_id: uuid.UUID
    score: int
    total: int
    percentage: float
    corrections: list[CorrectionOut]


class GenerateIn(BaseModel):
    course_id: str
