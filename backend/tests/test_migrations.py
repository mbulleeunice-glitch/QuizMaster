"""Tests des migrations Alembic (EVI-05) sur une base SQLite vierge."""

import os
import subprocess
import sys
from pathlib import Path

BACKEND_DIR = Path(__file__).resolve().parents[1]


def _alembic(database: Path, *args: str) -> None:
    result = subprocess.run(
        [sys.executable, "-m", "alembic", *args],
        cwd=BACKEND_DIR,
        env={**os.environ, "DATABASE_URL": f"sqlite:///{database.as_posix()}"},
        capture_output=True,
        text=True,
    )
    assert result.returncode == 0, result.stdout + result.stderr


def test_migrations_match_models_and_are_reversible(tmp_path):
    database = tmp_path / "migrations.db"
    _alembic(database, "upgrade", "head")
    # Échoue si un modèle a changé sans migration correspondante.
    _alembic(database, "check")
    _alembic(database, "downgrade", "base")
