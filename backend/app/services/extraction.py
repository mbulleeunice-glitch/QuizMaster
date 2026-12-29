"""Extraction du texte des cours importés (PDF, DOCX, Markdown)."""

import logging
from io import BytesIO

from docx import Document
from pypdf import PdfReader

from app.core.config import settings
from app.core.errors import AppError

logger = logging.getLogger(__name__)


def extract_text(content: bytes, file_type: str) -> str:
    """Extrait le texte d'un fichier pdf, docx ou md, tronqué à MAX_TEXT_CHARS."""
    if file_type == "pdf":
        try:
            reader = PdfReader(BytesIO(content))
            raw = "\n".join((page.extract_text() or "") for page in reader.pages)
        except Exception as exc:
            logger.warning("Extraction PDF impossible : %s", exc)
            raise AppError(422, "Le fichier est illisible, corrompu ou protégé.", "VALIDATION_ERROR") from exc
    elif file_type == "docx":
        try:
            doc = Document(BytesIO(content))
            raw = "\n".join(paragraph.text for paragraph in doc.paragraphs)
        except Exception as exc:
            logger.warning("Extraction DOCX impossible : %s", exc)
            raise AppError(422, "Le fichier est illisible, corrompu ou protégé.", "VALIDATION_ERROR") from exc
    elif file_type == "md":
        raw = content.decode("utf-8", errors="replace")
    else:
        raise AppError(415, "Format non supporté (pdf, docx ou md).", "FORMAT_NON_SUPPORTE")

    raw = raw.replace("\x00", "").encode("utf-8", errors="ignore").decode("utf-8")
    lines = [line.strip() for line in raw.splitlines() if line.strip()]
    text = "\n".join(lines)[: settings.max_text_chars]

    if not text:
        raise AppError(422, "Aucun texte exploitable n'a été extrait.", "TEXTE_VIDE")
    return text