"""Extraction du texte des cours importés (PDF, DOCX, Markdown)."""

import logging
from collections.abc import Iterator
from io import BytesIO

from docx import Document
from docx.table import Table
from pypdf import PdfReader

from app.core.config import settings
from app.core.errors import AppError

logger = logging.getLogger(__name__)


def _docx_lines(container) -> Iterator[str]:
    """Parcourt paragraphes et tableaux (même imbriqués) dans l'ordre du document."""
    for block in container.iter_inner_content():
        if isinstance(block, Table):
            for row in block.rows:
                # Une cellule fusionnée apparaît plusieurs fois dans la ligne.
                cells = list({id(cell._tc): cell for cell in row.cells}.values())
                texts = [" ".join(" ".join(_docx_lines(cell)).split()) for cell in cells]
                yield " | ".join(text for text in texts if text)
        else:
            yield block.text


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
            raw = "\n".join(_docx_lines(doc))
        except Exception as exc:
            logger.warning("Extraction DOCX impossible : %s", exc)
            raise AppError(422, "Le fichier est illisible, corrompu ou protégé.", "VALIDATION_ERROR") from exc
    elif file_type == "md":
        raw = content.decode("utf-8", errors="replace")
    else:
        raise AppError(415, "Format non supporté (pdf, docx ou md).", "FORMAT_NON_SUPPORTE")

    raw = raw.replace("\x00", "").encode("utf-8", errors="ignore").decode("utf-8")
    lines = [line.strip() for line in raw.splitlines() if line.strip()]
    text = "\n".join(lines)

    if not text:
        raise AppError(422, "Aucun texte exploitable n'a été extrait.", "VALIDATION_ERROR")
    return text