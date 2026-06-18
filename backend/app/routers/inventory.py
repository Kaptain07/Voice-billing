from fastapi import APIRouter
from pydantic import BaseModel

from app.inventory import match, DEMO_CATALOG

router = APIRouter()


class MatchIn(BaseModel):
    term: str


@router.get("")
def list_products():
    return {"products": DEMO_CATALOG}


@router.post("/match")
def match_term(body: MatchIn):
    """Match a loose spoken term to catalog SKUs with confidence bands."""
    return match(body.term)
