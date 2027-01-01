"""Modèle de la table ``courses`` (EVI-03)."""

import uuid
from datetime import datetime

from sqlalchemy import CheckConstraint, DateTime, ForeignKey, Integer, String, Text, Uuid
from sqlalchemy.orm import Mapped, mapped_column

from app.db.database import Base
from app.models.user import utcnow


class Course(Base):
    __tablename__ = "courses"
    __table_args__ = (
        CheckConstraint("file_type IN ('pdf', 'docx', 'md')", name="ck_courses_file_type"),
        CheckConstraint("char_count > 0", name="ck_courses_char_count"),
    )

    id: Mapped[uuid.UUID] = mapped_column(Uuid, primary_key=True, default=uuid.uuid4)
    user_id: Mapped[uuid.UUID] = mapped_column(
        ForeignKey("users.id", ondelete="CASCADE"), nullable=False, index=True
    )
    title: Mapped[str] = mapped_column(String(200), nullable=False)
    original_filename: Mapped[str] = mapped_column(String(255), nullable=False)
    file_type: Mapped[str] = mapped_column(String(10), nullable=False)
    # Texte transmis à l'IA, limité à MAX_TEXT_CHARS.
    extracted_text: Mapped[str] = mapped_column(Text, nullable=False)
    # Longueur du texte complet du document, avant troncature.
    char_count: Mapped[int] = mapped_column(Integer, nullable=False)
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, default=utcnow
    )
