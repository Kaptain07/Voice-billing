from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)


def test_invoice_persists_and_is_idempotent():
    payload = {"client_uuid": "test-persist-1",
               "items": [{"name": "Atta", "hsn": "1101", "qty": 1, "rate": 250, "gst_rate": 5}]}
    r1 = client.post("/v1/invoices", json=payload)
    assert r1.status_code == 200
    inv1 = r1.json()
    assert inv1["grand_total"] == 262.50
    # same client_uuid -> same invoice (idempotent), not a duplicate
    r2 = client.post("/v1/invoices", json=payload)
    assert r2.json()["invoice_no"] == inv1["invoice_no"]
    # fetch back
    r3 = client.get("/v1/invoices/test-persist-1")
    assert r3.status_code == 200
    assert r3.json()["rule_version_id"].startswith("gstv-")


def test_payment_status_update():
    client.post("/v1/invoices", json={"client_uuid": "test-pay-1",
        "items": [{"name": "Soap", "hsn": "3401", "qty": 2, "rate": 30, "gst_rate": 18}]})
    r = client.post("/v1/invoices/test-pay-1/payment", json={"status": "PAID"})
    assert r.status_code == 200
    assert r.json()["payment_status"] == "PAID"
