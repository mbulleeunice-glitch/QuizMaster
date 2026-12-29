"""Extraction du texte des cours importés (PDF, DOCX, Markdown).

Repris du module d'OLAMA (OLA-03, branche ``backend``) et adapté au socle
commun : ``app.core.errors``, codes d'erreur du contrat d'API et fichiers
illisibles.
"""

import logging
from io import BytesIO

from docx import Document
from pypdf import PdfReader

from app.core.errors import AppError

logger = logging.getLogger(__name__)


def _read_raw_text(content: bytes, file_type: str) -> str:
    if file_type == "pdf":
        reader = PdfReader(BytesIO(content))
        return "\n".join((page.extract_text() or "") for page in reader.pages)
    if file_type == "docx":
        return "\n".join(p.text for p in Document(BytesIO(content)).paragraphs)
    if file_type == "md":
        return content.decode("utf-8-sig", errors="replace")
    raise AppError(415, "Format non pris en charge (PDF, DOCX ou Markdown).")


def extract_text(content: bytes, file_type: str) -> str:
    """Renvoie le texte complet du document, sans lignes vides."""
    try:
        raw = _read_raw_text(content, file_type)
    except AppError:
        raise
    except Exception as exc:  # fichier corrompu ou protégé par mot de passe
        logger.warning("Extraction impossible (%s) : %s", file_type, exc)
        raise AppError(422, "Le fichier est illisible, corrompu ou protégé.") from exc

    # PostgreSQL refuse le caractère nul et les demi-codets isolés, que
    # certains PDF contiennent.
    raw = raw.replace("\x00", "").encode("utf-8", errors="ignore").decode("utf-8")
    text = "\n".join(line.strip() for line in raw.splitlines() if line.strip())
    if not text:
        raise AppError(422, "Aucun texte exploitable n'a été trouvé dans le fichier.")
    return text
from app.config import settings
from app.errors import AppError


def extract_text(content: bytes, file_type: str) -> str:
    """Extrait le texte d'un fichier pdf, docx ou md, tronqué à MAX_TEXT_CHARS."""
    if file_type == "pdf":
        reader = PdfReader(BytesIO(content))
        raw = "\n".join((page.extract_text() or "") for page in reader.pages)
    elif file_type == "docx":
        doc = Document(BytesIO(content))
        raw = "\n".join(paragraph.text for paragraph in doc.paragraphs)
    elif file_type == "md":
        raw = content.decode("utf-8", errors="replace")
    else:
        raise AppError(415, "FORMAT_NON_SUPPORTE", "Format non supporté (pdf, docx ou md)")

    lines = [line.strip() for line in raw.splitlines() if line.strip()]
    text = "\n".join(lines)[: settings.max_text_chars]

    if not text:
        raise AppError(422, "TEXTE_VIDE", "Aucun texte exploitable n'a été extrait")
    return text
