"""Tests de l'extraction de texte."""

from io import BytesIO

import pytest
from docx import Document
from pypdf import PdfWriter

from app.core.errors import AppError
from app.services.extraction import extract_text


def make_docx(*paragraphs: str) -> bytes:
    document = Document()
    for paragraph in paragraphs:
        document.add_paragraph(paragraph)
    buffer = BytesIO()
    document.save(buffer)
    return buffer.getvalue()


def make_pdf(text: str) -> bytes:
    """Construit un PDF minimal d'une page contenant ``text`` (ASCII)."""
    stream = f"BT /F1 12 Tf 72 720 Td ({text}) Tj ET".encode()
    objects = [
        b"<< /Type /Catalog /Pages 2 0 R >>",
        b"<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
        b"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Contents 4 0 R "
        b"/Resources << /Font << /F1 5 0 R >> >> >>",
        b"<< /Length %d >>\nstream\n%s\nendstream" % (len(stream), stream),
        b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>",
    ]
    pdf, offsets = b"%PDF-1.4\n", []
    for number, body in enumerate(objects, start=1):
        offsets.append(len(pdf))
        pdf += b"%d 0 obj\n%s\nendobj\n" % (number, body)
    xref = len(pdf)
    pdf += b"xref\n0 6\n0000000000 65535 f \n"
    pdf += b"".join(b"%010d 00000 n \n" % offset for offset in offsets)
    return pdf + b"trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n%d\n%%%%EOF" % xref


def test_extracts_markdown_without_blank_lines():
    assert extract_text("# Réseaux\n\n  TCP \x00\n".encode(), "md") == "# Réseaux\nTCP"


def test_extracts_docx():
    assert extract_text(make_docx("Le modèle OSI", "", "Sept couches"), "docx") == (
        "Le modèle OSI\nSept couches"
    )


def test_extracts_pdf():
    assert extract_text(make_pdf("Le protocole TCP"), "pdf") == "Le protocole TCP"


def test_scanned_pdf_without_text_is_rejected():
    writer = PdfWriter()
    writer.add_blank_page(width=100, height=100)
    buffer = BytesIO()
    writer.write(buffer)
    with pytest.raises(AppError) as error:
        extract_text(buffer.getvalue(), "pdf")
    assert error.value.status_code == 422


@pytest.mark.parametrize("file_type", ["pdf", "docx"])
def test_corrupted_file_is_rejected(file_type):
    with pytest.raises(AppError) as error:
        extract_text(b"contenu invalide", file_type)
    assert (error.value.status_code, error.value.code) == (422, "VALIDATION_ERROR")


def test_extracts_docx_tables_in_document_order():
    doc = Document()
    doc.add_paragraph("Avant")
    table = doc.add_table(rows=2, cols=2)
    table.cell(0, 0).merge(table.cell(0, 1)).text = "Protocoles"
    table.cell(1, 0).text = "TCP"
    table.cell(1, 1).text = "Orienté connexion"
    doc.add_paragraph("Après")
    buffer = BytesIO()
    doc.save(buffer)
    assert extract_text(buffer.getvalue(), "docx") == (
        "Avant\nProtocoles\nTCP | Orienté connexion\nAprès"
    )
