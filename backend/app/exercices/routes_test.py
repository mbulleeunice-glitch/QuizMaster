"""Routes d'exercice de prise en main de FastAPI (livrable MBU-02, J2-J3).

Trois routes minimales, testables dans Postman ou Swagger :
- GET  /exercices/ping              (route GET simple)
- POST /exercices/echo              (route POST avec corps JSON)
- GET  /exercices/items/{item_id}   (paramètre d'URL + query string)
"""

from fastapi import APIRouter, Query
from pydantic import BaseModel, Field

router = APIRouter(prefix="/exercices", tags=["Exercices (formation)"])


class EchoRequest(BaseModel):
    message: str = Field(min_length=1, max_length=200)


@router.get("/ping", summary="Vérifier que l'API répond")
def ping() -> dict[str, str]:
    return {"message": "pong"}


@router.post("/echo", status_code=201, summary="Renvoyer le message reçu")
def echo(payload: EchoRequest) -> dict[str, str]:
    return {"message": payload.message}


@router.get("/items/{item_id}", summary="Route avec paramètre d'URL et query string")
def read_item(
    item_id: int,
    q: str | None = Query(default=None, max_length=100),
) -> dict[str, object]:
    return {"item_id": item_id, "q": q}
