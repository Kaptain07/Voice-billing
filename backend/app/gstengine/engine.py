"""Pure, deterministic GST calculation engine.

Mirrors implementguide.md §5. No I/O, no globals — same result on server or device.
Decimal math with round-half-up to 2 places, per Indian GST norms.
"""
from __future__ import annotations

from dataclasses import dataclass
from decimal import Decimal, ROUND_HALF_UP
from enum import Enum

TWO_PLACES = Decimal("0.01")
VALID_RATES = {Decimal("0"), Decimal("0.25"), Decimal("3"),
               Decimal("5"), Decimal("12"), Decimal("18"), Decimal("28")}

RULE_VERSION_ID = "gstv-2026-01"  # pinned onto every computed line


class GstScheme(str, Enum):
    REGULAR = "REGULAR"
    COMPOSITION = "COMPOSITION"   # no tax line on invoice
    EXEMPT = "EXEMPT"
    ZERO_RATED = "ZERO_RATED"     # exports / SEZ


@dataclass(frozen=True)
class TaxLine:
    taxable: Decimal
    cgst: Decimal
    sgst: Decimal
    igst: Decimal
    cess: Decimal
    rate: Decimal
    total: Decimal
    rule_version_id: str = RULE_VERSION_ID


def _q(value: Decimal) -> Decimal:
    return value.quantize(TWO_PLACES, rounding=ROUND_HALF_UP)


def compute_tax(
    taxable_value: Decimal,
    gst_rate: Decimal,
    supplier_state: str,
    place_of_supply: str,
    scheme: GstScheme = GstScheme.REGULAR,
    reverse_charge: bool = False,
    cess_rate: Decimal = Decimal("0"),
) -> TaxLine:
    """Compute the tax split for a single line.

    intra-state -> CGST + SGST (rate/2 each); inter-state -> IGST (full rate).
    composition/exempt/zero-rated -> no tax. reverse_charge -> tax shown but payable by recipient
    (still computed here; the invoice flags who pays).
    """
    taxable_value = Decimal(taxable_value)
    gst_rate = Decimal(gst_rate)

    if gst_rate not in VALID_RATES:
        raise ValueError(f"Invalid GST rate: {gst_rate}. Allowed: {sorted(VALID_RATES)}")

    zero = Decimal("0")
    if scheme in (GstScheme.COMPOSITION, GstScheme.EXEMPT, GstScheme.ZERO_RATED):
        return TaxLine(_q(taxable_value), zero, zero, zero, zero,
                       Decimal("0"), _q(taxable_value))

    cess = _q(taxable_value * cess_rate / Decimal("100"))
    intra = supplier_state == place_of_supply

    if intra:
        half = gst_rate / Decimal("2")
        cgst = _q(taxable_value * half / Decimal("100"))
        sgst = _q(taxable_value * half / Decimal("100"))
        igst = zero
    else:
        cgst = zero
        sgst = zero
        igst = _q(taxable_value * gst_rate / Decimal("100"))

    total = _q(taxable_value + cgst + sgst + igst + cess)
    return TaxLine(_q(taxable_value), cgst, sgst, igst, cess, gst_rate, total)
