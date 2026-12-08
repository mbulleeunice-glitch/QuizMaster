"""Gestion centralisée des erreurs (tâche MBU-05).

Toutes les erreurs de l'API respectent le format unique imposé par le cahier
des charges (§5) : ``{"detail": "message", "code": "CODE_ERREUR"}``.
"""

import logging
from http import HTTPStatus

from fastapi import FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from starlette.exceptions import HTTPException as StarletteHTTPException

logger = logging.getLogger(__name__)

# Codes métier par défaut associés aux statuts HTTP.
STATUS_CODES: dict[int, str] = {
    400: "BAD_REQUEST",
    401: "UNAUTHORIZED",
    403: "FORBIDDEN",
    404: "NOT_FOUND",
    405: "METHOD_NOT_ALLOWED",
    409: "CONFLICT",
    413: "FILE_TOO_LARGE",
    415: "UNSUPPORTED_MEDIA_TYPE",
    422: "VALIDATION_ERROR",
    429: "TOO_MANY_REQUESTS",
    500: "INTERNAL_ERROR",
    501: "NOT_IMPLEMENTED",
    503: "SERVICE_UNAVAILABLE",
}

# Messages génériques en français (aucun détail technique exposé au client).
DEFAULT_DETAILS: dict[int, str] = {
    400: "Requête invalide.",
    401: "Authentification requise.",
    403: "Accès refusé.",
    404: "Ressource introuvable.",
    405: "Méthode non autorisée.",
    409: "Conflit avec l'état actuel de la ressource.",
    413: "Fichier trop volumineux.",
    415: "Format de fichier non pris en charge.",
    422: "Données invalides.",
    429: "Trop de requêtes, réessayez plus tard.",
    500: "Erreur interne du serveur.",
    501: "Fonctionnalité non implémentée.",
    503: "Service temporairement indisponible.",
}


class AppError(Exception):
    """Erreur applicative portant un statut HTTP et un code métier."""

    def __init__(
        self,
        status_code: int,
        detail: str,
        code: str | None = None,
        headers: dict[str, str] | None = None,
    ) -> None:
        super().__init__(detail)
        self.status_code = status_code
        self.detail = detail
        self.code = code or STATUS_CODES.get(status_code, "HTTP_ERROR")
        self.headers = headers


def error_response(
    status_code: int,
    detail: str,
    code: str,
    headers: dict[str, str] | None = None,
) -> JSONResponse:
    """Construit la réponse JSON d'erreur normalisée."""
    return JSONResponse(
        status_code=status_code,
        content={"detail": detail, "code": code},
        headers=headers,
    )


def _default_detail(status_code: int) -> str:
    return DEFAULT_DETAILS.get(status_code, "Une erreur est survenue.")


def _default_code(status_code: int) -> str:
    return STATUS_CODES.get(status_code, "HTTP_ERROR")


def _format_validation_error(exc: RequestValidationError) -> str:
    """Transforme les erreurs Pydantic en un message lisible et unique."""
    parts: list[str] = []
    for error in exc.errors():
        location = ".".join(str(item) for item in error.get("loc", ()) if item != "body")
        message = str(error.get("msg", "valeur invalide"))
        parts.append(f"{location}: {message}" if location else message)
    if not parts:
        return "Données invalides."
    return "Données invalides : " + " ; ".join(parts[:3])


def register_exception_handlers(app: FastAPI) -> None:
    """Enregistre les gestionnaires d'erreurs globaux sur l'application."""

    @app.exception_handler(AppError)
    async def app_error_handler(request: Request, exc: AppError) -> JSONResponse:
        if exc.status_code >= 500:
            logger.error("AppError %s sur %s : %s", exc.status_code, request.url.path, exc.detail)
        return error_response(exc.status_code, exc.detail, exc.code, exc.headers)

    @app.exception_handler(StarletteHTTPException)
    async def http_error_handler(
        request: Request, exc: StarletteHTTPException
    ) -> JSONResponse:
        detail = exc.detail if isinstance(exc.detail, str) else _default_detail(exc.status_code)
        # Les erreurs internes de Starlette (ex. « Not Found ») sont traduites.
        try:
            if detail == HTTPStatus(exc.status_code).phrase:
                detail = _default_detail(exc.status_code)
        except ValueError:
            pass
        return error_response(
            exc.status_code,
            detail,
            _default_code(exc.status_code),
            getattr(exc, "headers", None),
        )

    @app.exception_handler(RequestValidationError)
    async def validation_error_handler(
        request: Request, exc: RequestValidationError
    ) -> JSONResponse:
        return error_response(422, _format_validation_error(exc), "VALIDATION_ERROR")

    @app.exception_handler(Exception)
    async def unhandled_error_handler(request: Request, exc: Exception) -> JSONResponse:
        # Les détails techniques restent dans les journaux du serveur.
        logger.exception("Erreur non gérée sur %s", request.url.path)
        return error_response(500, _default_detail(500), "INTERNAL_ERROR")
