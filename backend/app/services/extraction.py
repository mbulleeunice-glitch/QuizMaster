from io import BytesIO

from docx import Document
from pypdf import PdfReader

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