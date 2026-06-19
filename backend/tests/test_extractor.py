from app.voice import extract


def test_parses_hinglish_billing_phrase():
    out = extract("ek kilo aata aur do sabun cash mein")
    assert out["intent"] == "CREATE_INVOICE"
    assert out["payment_mode"] == "cash"
    names = [i["raw"] for i in out["items"]]
    assert "aata" in names
    assert "sabun" in names
    qty = {i["raw"]: i["qty"] for i in out["items"]}
    assert qty["aata"] == 1 and qty["sabun"] == 2
