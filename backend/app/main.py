"""Point d'entrée de l'API QuizMaster (tâches MBU-01, MBU-03 et MBU-06).

Lancement depuis le dossier ``backend/`` :

    .venv\\Scripts\\python.exe -m uvicorn app.main:app --reload

Documentation interactive générée automatiquement : http://127.0.0.1:8000/docs
"""

import logging
from contextlib import asynccontextmanager

from fastapi import APIRouter, FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.core.config import settings
from app.core.errors import register_exception_handlers
from app.db.database import init_db
from app.exercices.routes_test import router as exercices_router
from app.routers import auth, courses, quizzes, statistics

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s | %(levelname)-8s | %(name)s | %(message)s",
)
logger = logging.getLogger("quizmaster")


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Initialisation exécutée au démarrage et nettoyage à l'arrêt."""
    if settings.secret_key == "dev-secret-a-remplacer-absolument":
        logger.warning(
            "SECRET_KEY de développement utilisée : définissez SECRET_KEY dans "
            "backend/.env avant toute démonstration."
        )
    # En développement uniquement : les migrations sont gérées par EVINA
    # (EVI-05) en production.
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

# Le CORS concerne les clients navigateur (Swagger, tests) ; l'application
# Android native n'est pas soumise au CORS.
_origins = settings.cors_origins_list
app.add_middleware(
    CORSMiddleware,
    allow_origins=_origins,
    allow_credentials=_origins != ["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)

# Format d'erreur unique {"detail", "code"} sur toute l'API (MBU-05).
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


# --- API versionnée ----------------------------------------------------------
api_router = APIRouter(prefix=settings.api_v1_prefix)
api_router.include_router(auth.router)
# Routeurs protégés prêts à recevoir les modules des autres membres.
api_router.include_router(courses.router)
api_router.include_router(quizzes.router)
api_router.include_router(statistics.router)
# Exercices de formation (MBU-02) — peuvent être retirés en production.
api_router.include_router(exercices_router)

app.include_router(api_router)
from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse

from app.errors import AppError
from app.routers import quizzes

app = FastAPI(title="QuizMaster API")


@app.exception_handler(AppError)
async def app_error_handler(request: Request, exc: AppError):
    return JSONResponse(
        status_code=exc.status_code,
        content={"detail": exc.message, "code": exc.code},
    )


app.include_router(quizzes.router)
