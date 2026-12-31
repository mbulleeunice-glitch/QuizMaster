"""Routes des cours (BF-03 à BF-05).

- ``POST /courses/upload`` : importe un document et enregistre son texte.
- ``GET  /courses``        : liste les cours de l'utilisateur connecté.

Le fichier d'origine n'est pas conservé : seul son texte est enregistré.
"""

import logging
from pathlib import PurePath

from fastapi import APIRouter, Depends, File, Form, UploadFile, status
from sqlalchemy import select
from sqlalchemy.orm import Session, load_only

from app.core.config import settings
from app.core.deps import get_current_user
from app.core.errors import AppError
from app.db.database import get_db
from app.models import Course, User
from app.schemas.course import CourseCreated, CourseList
from app.services.extraction import extract_text

logger = logging.getLogger(__name__)

router = APIRouter(
    prefix="/courses",
    tags=["Cours"],
    dependencies=[Depends(get_current_user)],
)

FILE_TYPES = {".pdf": "pdf", ".docx": "docx", ".md": "md"}


@router.post(
    "/upload",
    response_model=CourseCreated,
    status_code=status.HTTP_201_CREATED,
    summary="Importer un cours",
    responses={
        413: {"description": "Fichier trop volumineux."},
        415: {"description": "Format différent de PDF, DOCX ou Markdown."},
        422: {"description": "Titre invalide ou aucun texte exploitable."},
    },
)
def upload_course(
    file: UploadFile = File(description="PDF, DOCX ou Markdown"),
    title: str = Form(max_length=200),
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> Course:
    """Extrait le texte du document et l'associe à l'utilisateur connecté."""
    title = " ".join(title.replace("\x00", "").split())
    if not title:
        raise AppError(422, "Le titre du cours est obligatoire.")

    filename = PurePath((file.filename or "").replace("\x00", "")).name
    file_type = FILE_TYPES.get(PurePath(filename).suffix.lower())
    if file_type is None:
        raise AppError(415, "Format non pris en charge (PDF, DOCX ou Markdown).")

    # Un octet de plus que la limite suffit à détecter un fichier trop gros.
    max_bytes = settings.max_upload_size_mb * 1024 * 1024
    content = file.file.read(max_bytes + 1)
    if len(content) > max_bytes:
        raise AppError(413, f"Le fichier dépasse {settings.max_upload_size_mb} Mo.")

    text = extract_text(content, file_type)
    course = Course(
        user_id=current_user.id,
        title=title,
        original_filename=filename[-255:],
        file_type=file_type,
        extracted_text=text[: settings.max_text_chars],
        char_count=len(text),
    )
    db.add(course)
    db.commit()
    logger.info("Cours %s importé (%s, %d caractères)", course.id, file_type, len(text))
    return course


@router.get("", response_model=CourseList, summary="Lister ses cours")
def list_courses(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> dict[str, object]:
    """Renvoie les cours de l'utilisateur, du plus récent au plus ancien."""
    items = db.scalars(
        select(Course)
        # Le texte extrait est volumineux et inutile dans la liste.
        .options(load_only(Course.title, Course.file_type, Course.created_at))
        .where(Course.user_id == current_user.id)
        .order_by(Course.created_at.desc(), Course.id)
    ).all()
    return {"total": len(items), "items": items}
