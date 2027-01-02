"""Point d'entrée de l'API QuizMaster."""

import logging
from contextlib import asynccontextmanager

from fastapi import APIRouter, FastAPI
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from sqlalchemy import text

from app.core.config import settings
from app.core.errors import register_exception_handlers
from app.db.database import engine, init_db
from app.exercices.routes_test import router as exercices_router
from app.routers import auth, courses, quizzes, statistics

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s | %(levelname)-8s | %(name)s | %(message)s",
)
logger = logging.getLogger("quizmaster")


@asynccontextmanager
async def lifespan(app: FastAPI):
    if settings.secret_key == "dev-secret-a-remplacer-absolument":
        logger.warning(
            "SECRET_KEY de développement utilisée : définissez SECRET_KEY dans "
            "backend/.env avant toute démonstration."
        )
    if settings.is_production and settings.debug:
        logger.warning(
            "Environnement production avec DEBUG activé : définissez DEBUG=false "
            "sur le service déployé."
        )
    if settings.is_production and len(settings.secret_key.encode()) < 32:
        logger.warning("SECRET_KEY de moins de 32 octets : en choisir une plus longue.")
    if settings.is_production and settings.is_secret_key_public:
        raise RuntimeError(
            "SECRET_KEY de développement ou d'exemple interdite en production : "
            "définissez SECRET_KEY dans les variables d'environnement du service."
        )
    if settings.is_production and settings.is_sqlite:
        raise RuntimeError(
            "DATABASE_URL doit pointer vers PostgreSQL (Neon) en production, "
            "pas vers SQLite."
        )
    init_db()
    logger.info("API QuizMaster prête — documentation : /docs")
    yield


app = FastAPI(
    title=settings.app_name,
    version=settings.app_version,
    description=(
        "Backend REST de QuizMaster : authentification JWT, cours, quiz générés "
        "par IA, correction et statistiques. Les routes sont versionnées sous "
        f"`{settings.api_v1_prefix}`."
    ),
    lifespan=lifespan,
    docs_url="/docs",
    redoc_url="/redoc",
    openapi_url="/openapi.json",
)

_origins = settings.cors_origins_list
app.add_middleware(
    CORSMiddleware,
    allow_origins=_origins,
    allow_credentials=_origins != ["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)

register_exception_handlers(app)


@app.get("/", tags=["Santé"], summary="Informations générales sur l'API")
def root() -> dict[str, str]:
    return {
        "name": settings.app_name,
        "version": settings.app_version,
        "status": "ok",
        "docs": "/docs",
    }


@app.get("/health", tags=["Santé"], summary="Sonde de santé")
def health() -> dict[str, str]:
    return {"status": "ok"}


def _base_de_donnees_ok() -> bool:
    """Vérifie la disponibilité de la base par une requête minimale."""
    with engine.connect() as connexion:
        connexion.execute(text("SELECT 1"))
    return True


@app.get("/ready", tags=["Santé"], summary="Prêt à traiter les requêtes (base vérifiée)")
def ready():
    """200 si le backend et sa base répondent, 503 sinon.

    Aucune information sensible (identifiants, URL de connexion, clés)
    n'est exposée : seul l'état binaire de la dépendance est renvoyé.
    """
    try:
        _base_de_donnees_ok()
    except Exception:  # base injoignable : détail technique réservé aux logs
        logger.warning("Sonde /ready : base de données injoignable", exc_info=True)
        return JSONResponse(status_code=503, content={"status": "not_ready", "database": "unavailable"})
    return {"status": "ready", "database": "ok"}


api_router = APIRouter(prefix=settings.api_v1_prefix)
api_router.include_router(auth.router)
api_router.include_router(courses.router)
api_router.include_router(quizzes.router)
api_router.include_router(statistics.router)
api_router.include_router(exercices_router)

app.include_router(api_router)