"""Versioned GST rule repository (implementguide.md §5/§6).

Immutable, human-approved rule sets. Invoices pin a `rule_version_id` so reprints
reproduce identical tax. MVP loads from a bundled constant; swap the loader for a
DB/signed-bundle source without changing the interface.
"""
from __future__ import annotations

from dataclasses import dataclass
from decimal import Decimal


@dataclass(frozen=True)
class RuleVersion:
    version_id: str
    effective_from: str
    state: str  # PROPOSED | APPROVED | PUBLISHED
    checksum: str


_RULES = {
    "1101": Decimal("5"),    # atta / flour
    "1507": Decimal("5"),    # refined oil
    "3401": Decimal("18"),   # soap
    "8517": Decimal("18"),   # phones
    "3004": Decimal("12"),   # medicines
}

_PUBLISHED = RuleVersion(
    version_id="gstv-2026-01",
    effective_from="2026-01-01",
    state="PUBLISHED",
    checksum="seed-v1",
)


def latest_version() -> RuleVersion:
    return _PUBLISHED


def rate_for_hsn(hsn: str):
    """Resolve a GST rate by longest matching HSN prefix. None if unknown."""
    hsn = (hsn or "").strip()
    for length in range(len(hsn), 1, -1):
        if hsn[:length] in _RULES:
            return _RULES[hsn[:length]]
    return None
