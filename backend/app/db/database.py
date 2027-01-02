"""Connexion SQLAlchemy et session par requête (tâche MBU-03).

EVINA (EVI-04) peut remplacer/compléter ce module ; le contrat reste le même :
``get_db`` fournit une session et la ferme systématiquement.
"""

from collections.abc import Generator

from sqlalchemy import create_engine, event
from sqlalchemy.orm import DeclarativeBase, Session, sessionmaker

from app.core.config import settings

# SQLite exige check_same_thread=False pour être utilisé depuis les threads
# de FastAPI/Uvicorn.
# PostgreSQL : pas de requêtes préparées côté serveur, incompatibles avec
# certains pools de connexions (URL « pooler » de Neon, PgBouncer).
connect_args = (
    {"check_same_thread": False} if settings.is_sqlite else {"prepare_threshold": None}
)
engine = create_engine(
    settings.database_url,
    connect_args=connect_args,
    pool_pre_ping=not settings.is_sqlite,
)

SessionLocal = sessionmaker(
    bind=engine,
    autoflush=False,
    autocommit=False,
    expire_on_commit=False,
)


class Base(DeclarativeBase):
    """Classe de base des modèles SQLAlchemy."""


def get_db() -> Generator[Session, None, None]:
    """Dépendance FastAPI : fournit une session puis la referme."""
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()


def init_db() -> None:
    """Crée les tables manquantes sur SQLite (développement local).

    Sur PostgreSQL, le schéma est géré uniquement par Alembic (EVI-05) :
    ``alembic upgrade head``. Créer les tables ici ferait échouer la migration.
    """
    if not settings.is_sqlite:
        return

    # Import nécessaire pour enregistrer les modèles dans les métadonnées.
    from app import models  # noqa: F401

    Base.metadata.create_all(bind=engine)


if settings.is_sqlite:

    @event.listens_for(engine, "connect")
    def _enable_sqlite_foreign_keys(dbapi_connection, connection_record) -> None:
        """Active les contraintes de clés étrangères sur SQLite."""
        cursor = dbapi_connection.cursor()
        cursor.execute("PRAGMA foreign_keys=ON")
        cursor.close()
