from fastapi import APIRouter
from pydantic import BaseModel

from app.voice import extract

router = APIRouter()


class ExtractIn(BaseModel):
    transcript: str


@router.post("/extract")
def extract_items(body: ExtractIn):
    """Turn a spoken transcript into structured billing items (NLU stub)."""
    return extract(body.transcript)
