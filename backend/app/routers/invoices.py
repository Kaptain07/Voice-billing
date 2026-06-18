"""Invoice endpoint — wires GST engine + (optionally) inventory match.

In-memory store for the MVP scaffold. Replace `_STORE` with Postgres per
implementguide.md §12 without changing the request/response contract.
"""
from __future__ import annotations

from decimal import Decimal
from typing import List, Optional

from fastapi import APIRouter, HTTPException
from pydantic import BaseModel, Field

from app.gstengine import compute_tax, GstScheme

router = APIRouter()

_STORE: dict[str, dict] = {}
_SEQ = {"n": 0}


class ItemIn(BaseModel):
    name: str
    hsn: str = ""
    qty: float = 1
    rate: float
    gst_rate: float


class InvoiceIn(BaseModel):
    client_uuid: str
    supplier_state: str = "KA"
    place_of_supply: str = "KA"
    scheme: GstScheme = GstScheme.REGULAR
    reverse_charge: bool = False
    buyer_name: Optional[str] = None
    buyer_gstin: Optional[str] = None
    items: List[ItemIn] = Field(min_length=1)


@router.post("")
def create_invoice(body: InvoiceIn):
    # idempotency by client_uuid (offline-safe, implementguide.md §10)
    if body.client_uuid in _STORE:
        return _STORE[body.client_uuid]

    lines, sub, c, s, ig, cs = [], Decimal("0"), Decimal("0"), Decimal("0"), Decimal("0"), Decimal("0")
    for it in body.items:
        taxable = Decimal(str(it.rate)) * Decimal(str(it.qty))
        try:
            tl = compute_tax(taxable, it.gst_rate, body.supplier_state,
                             body.place_of_supply, body.scheme, body.reverse_charge)
        except ValueError as e:
            raise HTTPException(status_code=422, detail=str(e))
        sub += tl.taxable; c += tl.cgst; s += tl.sgst; ig += tl.igst; cs += tl.cess
        lines.append({
            "name": it.name, "hsn": it.hsn, "qty": it.qty, "rate": it.rate,
            "taxable": float(tl.taxable), "cgst": float(tl.cgst), "sgst": float(tl.sgst),
            "igst": float(tl.igst), "cess": float(tl.cess), "gst_rate": float(tl.rate),
            "total": float(tl.total), "rule_version_id": tl.rule_version_id,
        })

    grand = sub + c + s + ig + cs
    _SEQ["n"] += 1
    inv = {
        "id": _SEQ["n"],
        "invoice_no": f"INV-2026-{_SEQ['n']:04d}",
        "buyer_name": body.buyer_name,
        "buyer_gstin": body.buyer_gstin,
        "items": lines,
        "subtotal": float(sub),
        "total_cgst": float(c), "total_sgst": float(s),
        "total_igst": float(ig), "total_cess": float(cs),
        "grand_total": float(grand),
        "reverse_charge": body.reverse_charge,
        "payment_status": "PENDING",
        "client_uuid": body.client_uuid,
    }
    _STORE[body.client_uuid] = inv
    return inv


@router.get("/{client_uuid}")
def get_invoice(client_uuid: str):
    if client_uuid not in _STORE:
        raise HTTPException(status_code=404, detail="invoice not found")
    return _STORE[client_uuid]
