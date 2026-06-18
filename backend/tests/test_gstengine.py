"""GST engine unit tests — the legally critical part (implementguide.md §5)."""
from decimal import Decimal

import pytest

from app.gstengine import compute_tax, GstScheme


def test_intra_state_splits_cgst_sgst():
    tl = compute_tax(1000, 18, "KA", "KA")
    assert tl.cgst == Decimal("90.00")
    assert tl.sgst == Decimal("90.00")
    assert tl.igst == Decimal("0")
    assert tl.total == Decimal("1180.00")


def test_inter_state_uses_igst():
    tl = compute_tax(1000, 18, "KA", "MH")
    assert tl.igst == Decimal("180.00")
    assert tl.cgst == Decimal("0")
    assert tl.total == Decimal("1180.00")


def test_five_percent_slab():
    tl = compute_tax(250, 5, "KA", "KA")
    assert tl.cgst == Decimal("6.25")
    assert tl.sgst == Decimal("6.25")
    assert tl.total == Decimal("262.50")


def test_exempt_has_no_tax():
    tl = compute_tax(500, 0, "KA", "KA", scheme=GstScheme.EXEMPT)
    assert tl.cgst == tl.sgst == tl.igst == Decimal("0")
    assert tl.total == Decimal("500.00")


def test_composition_has_no_tax_line():
    tl = compute_tax(500, 12, "KA", "KA", scheme=GstScheme.COMPOSITION)
    assert tl.total == Decimal("500.00")


def test_invalid_rate_rejected():
    with pytest.raises(ValueError):
        compute_tax(100, 7, "KA", "KA")


def test_rule_version_pinned():
    tl = compute_tax(100, 5, "KA", "KA")
    assert tl.rule_version_id.startswith("gstv-")
