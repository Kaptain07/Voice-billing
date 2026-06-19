"""ORM models for MVP (C1). Essential tables only — no 30-table sprawl.

Reproducibility rule: every invoice stores rule_version_id + a calc snapshot (JSON),
so reprints reproduce identical tax forever.
"""
from __future__ import annotations

import datetime as dt

from sqlalchemy import (Boolean, DateTime, Float, ForeignKey, Integer, JSON,
                        Numeric, String)
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.db import Base


class Business(Base):
    __tablename__ = "businesses"
    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    legal_name: Mapped[str] = mapped_column(String(200))
    gstin: Mapped[str | None] = mapped_column(String(15), nullable=True)
    state_code: Mapped[str] = mapped_column(String(2), default="KA")
    phone: Mapped[str | None] = mapped_column(String(15), nullable=True)
    upi_vpa: Mapped[str | None] = mapped_column(String(100), nullable=True)
    gst_scheme: Mapped[str] = mapped_column(String(20), default="REGULAR")


class Product(Base):
    __tablename__ = "products"
    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    business_id: Mapped[int] = mapped_column(ForeignKey("businesses.id"), index=True)
    name: Mapped[str] = mapped_column(String(200), index=True)
    hsn: Mapped[str] = mapped_column(String(8), default="")
    unit: Mapped[str] = mapped_column(String(10), default="pcs")
    mrp: Mapped[float] = mapped_column(Float, default=0.0)
    sale_price: Mapped[float] = mapped_column(Float, default=0.0)
    gst_rate: Mapped[float] = mapped_column(Float, default=0.0)
    stock: Mapped[float] = mapped_column(Float, default=0.0)
    sku: Mapped[str | None] = mapped_column(String(50), nullable=True)


class Invoice(Base):
    __tablename__ = "invoices"
    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    business_id: Mapped[int] = mapped_column(ForeignKey("businesses.id"), index=True, default=1)
    client_uuid: Mapped[str] = mapped_column(String(64), unique=True, index=True)
    invoice_no: Mapped[str] = mapped_column(String(40), index=True)
    type: Mapped[str] = mapped_column(String(8), default="B2C")
    buyer_name: Mapped[str | None] = mapped_column(String(200), nullable=True)
    buyer_gstin: Mapped[str | None] = mapped_column(String(15), nullable=True)
    subtotal: Mapped[float] = mapped_column(Numeric(12, 2))
    total_cgst: Mapped[float] = mapped_column(Numeric(12, 2))
    total_sgst: Mapped[float] = mapped_column(Numeric(12, 2))
    total_igst: Mapped[float] = mapped_column(Numeric(12, 2))
    grand_total: Mapped[float] = mapped_column(Numeric(12, 2))
    rule_version_id: Mapped[str] = mapped_column(String(20))
    calc_snapshot: Mapped[dict] = mapped_column(JSON)  # reproducibility
    payment_status: Mapped[str] = mapped_column(String(10), default="PENDING")
    created_at: Mapped[dt.datetime] = mapped_column(DateTime, default=dt.datetime.utcnow, index=True)
    items: Mapped[list["InvoiceItem"]] = relationship(back_populates="invoice", cascade="all, delete-orphan")


class InvoiceItem(Base):
    __tablename__ = "invoice_items"
    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    invoice_id: Mapped[int] = mapped_column(ForeignKey("invoices.id"), index=True)
    name: Mapped[str] = mapped_column(String(200))
    hsn: Mapped[str] = mapped_column(String(8), default="")
    qty: Mapped[float] = mapped_column(Float)
    rate: Mapped[float] = mapped_column(Float)
    taxable: Mapped[float] = mapped_column(Numeric(12, 2))
    cgst: Mapped[float] = mapped_column(Numeric(12, 2))
    sgst: Mapped[float] = mapped_column(Numeric(12, 2))
    igst: Mapped[float] = mapped_column(Numeric(12, 2))
    gst_rate: Mapped[float] = mapped_column(Float)
    invoice: Mapped["Invoice"] = relationship(back_populates="items")


class Payment(Base):
    __tablename__ = "payments"
    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    invoice_id: Mapped[int] = mapped_column(ForeignKey("invoices.id"), index=True)
    method: Mapped[str] = mapped_column(String(10), default="UPI")
    amount: Mapped[float] = mapped_column(Numeric(12, 2))
    status: Mapped[str] = mapped_column(String(10), default="PENDING")


class VoiceLog(Base):
    __tablename__ = "voice_logs"
    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    transcript: Mapped[str] = mapped_column(String(500))
    extracted_json: Mapped[dict] = mapped_column(JSON)
    created_at: Mapped[dt.datetime] = mapped_column(DateTime, default=dt.datetime.utcnow)
