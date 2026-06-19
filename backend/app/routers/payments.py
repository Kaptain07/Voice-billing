from fastapi import APIRouter
from pydantic import BaseModel

from app.payments import build_upi_qr

router = APIRouter()


class UpiIn(BaseModel):
    vpa: str
    payee_name: str
    amount: float
    note: str = ""


@router.post("/upi-qr")
def upi_qr(body: UpiIn):
    """Return a UPI intent URI for QR rendering (offline-safe)."""
    return build_upi_qr(body.vpa, body.payee_name, body.amount, body.note)
