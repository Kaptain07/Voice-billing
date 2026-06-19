"""Invoice endpoint — persists to Postgres (Supabase) via SQLAlchemy (C1).

Idempotent by client_uuid (offline-safe). Every invoice stores rule_version_id +
a calc snapshot for permanent reproducibility.
"""
from __future__ import annotations

import datetime as dt
from decimal import Decimal
from typing import List, Optional

from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.db import get_db
from app.gstengine import compute_tax, GstScheme
from app.models import Invoice, InvoiceItem, Payment

router = APIRouter()


class ItemIn(BaseModel):
    name: str
    hsn: str = ""
    qty: float = 1
    rate: float
    gst_rate: float


class InvoiceIn(BaseModel):
    client_uuid: str
    business_id: int = 1
    supplier_state: str = "KA"
    place_of_supply: str = "KA"
    scheme: GstScheme = GstScheme.REGULAR
    reverse_charge: bool = False
    type: str = "B2C"
    buyer_name: Optional[str] = None
    buyer_gstin: Optional[str] = None
    items: List[ItemIn] = Field(min_length=1)


def _serialize(inv: Invoice) -> dict:
    return {
        "id": inv.id,
        "invoice_no": inv.invoice_no,
        "client_uuid": inv.client_uuid,
        "type": inv.type,
        "buyer_name": inv.buyer_name,
        "buyer_gstin": inv.buyer_gstin,
        "subtotal": float(inv.subtotal),
        "total_cgst": float(inv.total_cgst),
        "total_sgst": float(inv.total_sgst),
        "total_igst": float(inv.total_igst),
        "grand_total": float(inv.grand_total),
        "rule_version_id": inv.rule_version_id,
        "payment_status": inv.payment_status,
        "items": inv.calc_snapshot.get("lines", []),
    }


@router.post("")
def create_invoice(body: InvoiceIn, db: Session = Depends(get_db)):
    # idempotency: return existing invoice for this client_uuid
    existing = db.scalar(select(Invoice).where(Invoice.client_uuid == body.client_uuid))
    if existing:
        return _serialize(existing)

    lines = []
    sub = c = s = ig = Decimal("0")
    rule_version = None
    for it in body.items:
        taxable = Decimal(str(it.rate)) * Decimal(str(it.qty))
        try:
            tl = compute_tax(taxable, it.gst_rate, body.supplier_state,
                             body.place_of_supply, body.scheme, body.reverse_charge)
        except ValueError as e:
            raise HTTPException(status_code=422, detail=str(e))
        rule_version = tl.rule_version_id
        sub += tl.taxable; c += tl.cgst; s += tl.sgst; ig += tl.igst
        lines.append({
            "name": it.name, "hsn": it.hsn, "qty": it.qty, "rate": it.rate,
            "taxable": float(tl.taxable), "cgst": float(tl.cgst), "sgst": float(tl.sgst),
            "igst": float(tl.igst), "gst_rate": float(tl.rate), "total": float(tl.total),
        })

    grand = sub + c + s + ig

    # gap-free per-business sequence
    count = db.scalar(select(func.count(Invoice.id)).where(Invoice.business_id == body.business_id)) or 0
    invoice_no = f"INV-{dt.datetime.utcnow().year}-{count + 1:04d}"

    inv = Invoice(
        business_id=body.business_id, client_uuid=body.client_uuid, invoice_no=invoice_no,
        type=body.type, buyer_name=body.buyer_name, buyer_gstin=body.buyer_gstin,
        subtotal=sub, total_cgst=c, total_sgst=s, total_igst=ig, grand_total=grand,
        rule_version_id=rule_version or "gstv-2026-01",
        calc_snapshot={"lines": lines, "supplier_state": body.supplier_state,
                       "place_of_supply": body.place_of_supply, "scheme": body.scheme.value},
        payment_status="PENDING",
    )
    for ln in lines:
        inv.items.append(InvoiceItem(
            name=ln["name"], hsn=ln["hsn"], qty=ln["qty"], rate=ln["rate"],
            taxable=ln["taxable"], cgst=ln["cgst"], sgst=ln["sgst"], igst=ln["igst"],
            gst_rate=ln["gst_rate"]))
    db.add(inv)
    db.add(Payment(invoice=inv, method="UPI", amount=grand, status="PENDING")) if False else None
    db.commit()
    db.refresh(inv)
    return _serialize(inv)


@router.get("/{client_uuid}")
def get_invoice(client_uuid: str, db: Session = Depends(get_db)):
    inv = db.scalar(select(Invoice).where(Invoice.client_uuid == client_uuid))
    if not inv:
        raise HTTPException(status_code=404, detail="invoice not found")
    return _serialize(inv)


class PaymentStatusIn(BaseModel):
    status: str  # PENDING | PARTIAL | PAID


@router.post("/{client_uuid}/payment")
def set_payment_status(client_uuid: str, body: PaymentStatusIn, db: Session = Depends(get_db)):
    inv = db.scalar(select(Invoice).where(Invoice.client_uuid == client_uuid))
    if not inv:
        raise HTTPException(status_code=404, detail="invoice not found")
    if body.status not in ("PENDING", "PARTIAL", "PAID"):
        raise HTTPException(status_code=422, detail="invalid status")
    inv.payment_status = body.status
    db.commit()
    return {"client_uuid": client_uuid, "payment_status": inv.payment_status}
