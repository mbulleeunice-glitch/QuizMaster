"""Tests des routes ``/courses`` (EVI-04, contrat d'API §4)."""

import uuid

import pytest

from app.core.config import settings
from app.db.database import SessionLocal
from app.models import Course
from tests.conftest import API
from tests.factories import make_course, make_user
from tests.test_extraction import make_docx, make_pdf

UPLOAD = f"{API}/courses/upload"


def upload(client, headers, name="cours.md", content=b"# TCP\nContenu", title="Réseaux L2"):
    return client.post(
        UPLOAD, headers=headers, files={"file": (name, content)}, data={"title": title}
    )


@pytest.mark.parametrize(
    "name,content,file_type",
    [
        ("cours.md", b"# TCP", "md"),
        ("COURS.PDF", make_pdf("Cours TCP"), "pdf"),
        ("cours.docx", make_docx("Cours TCP"), "docx"),
    ],
    # Sans identifiant court, pytest reprend les octets du PDF/DOCX dans le
    # nom de test et dépasse la limite de 32767 caractères d'une variable
    # d'environnement (PYTEST_CURRENT_TEST).
    ids=["md", "pdf", "docx"],
)
def test_upload_accepts_supported_formats(client, auth_headers, name, content, file_type):
    response = upload(client, auth_headers, name, content)
    assert response.status_code == 201, response.text
    body = response.json()
    assert set(body) == {"id", "title", "file_type", "char_count", "created_at"}
    assert body["file_type"] == file_type
    assert body["title"] == "Réseaux L2"


def test_upload_stores_truncated_text_and_full_length(client, auth_headers, registered_user):
    length = settings.max_text_chars + 500
    body = upload(client, auth_headers, content=b"a" * length).json()
    assert body["char_count"] == length
    with SessionLocal() as db:
        course = db.get(Course, uuid.UUID(body["id"]))
        assert len(course.extracted_text) == settings.max_text_chars
        assert str(course.user_id) == registered_user["id"]
        assert course.original_filename == "cours.md"


@pytest.mark.parametrize(
    "kwargs,status,code",
    [
        ({"name": "virus.exe"}, 415, "UNSUPPORTED_MEDIA_TYPE"),
        ({"name": "sans_extension"}, 415, "UNSUPPORTED_MEDIA_TYPE"),
        ({"content": b" \n "}, 422, "VALIDATION_ERROR"),
        ({"title": "   "}, 422, "VALIDATION_ERROR"),
        ({"title": "x" * 201}, 422, "VALIDATION_ERROR"),
        ({"name": "faux.pdf", "content": b"pas un pdf"}, 422, "VALIDATION_ERROR"),
    ],
)
def test_upload_rejects_invalid_input(client, auth_headers, kwargs, status, code):
    response = upload(client, auth_headers, **kwargs)
    assert response.status_code == status
    assert response.json()["code"] == code
    assert client.get(f"{API}/courses", headers=auth_headers).json()["total"] == 0


def test_upload_size_limit(client, auth_headers):
    limit = settings.max_upload_size_mb * 1024 * 1024
    assert upload(client, auth_headers, content=b"a" * limit).status_code == 201
    response = upload(client, auth_headers, content=b"a" * (limit + 1))
    assert response.status_code == 413
    assert response.json()["code"] == "FILE_TOO_LARGE"


def test_list_returns_newest_first_and_only_own_courses(client, auth_headers):
    with SessionLocal() as db:
        make_course(db, make_user(db).id, title="Cours d'un autre")
        db.commit()
    for title in ("Premier", "Second"):
        upload(client, auth_headers, title=title)

    body = client.get(f"{API}/courses", headers=auth_headers).json()
    assert body["total"] == 2
    assert [item["title"] for item in body["items"]] == ["Second", "Premier"]
    assert set(body["items"][0]) == {"id", "title", "file_type", "created_at"}


def test_courses_require_authentication(client):
    assert client.get(f"{API}/courses").status_code == 401
    assert upload(client, {}).status_code == 401
