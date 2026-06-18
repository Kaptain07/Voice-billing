from app.payments import build_upi_qr


def test_upi_uri_has_amount_and_vpa():
    out = build_upi_qr("shop@upi", "My Shop", 312.5, "INV-1")
    assert out["upi_uri"].startswith("upi://pay?pa=shop%40upi")
    assert "am=312.50" in out["upi_uri"]
    assert out["amount"] == 312.5
