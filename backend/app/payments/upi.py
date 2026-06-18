"""UPI payment helper (implementguide.md §9).

Builds a standard UPI intent URI. A static-VPA QR works fully offline
(mark paid manually); PSP dynamic QR + reconciliation is a Phase-2 swap.
"""
from __future__ import annotations

from urllib.parse import quote


def build_upi_qr(vpa: str, payee_name: str, amount: float, note: str = "") -> dict:
    uri = (
        f"upi://pay?pa={quote(vpa)}"
        f"&pn={quote(payee_name)}"
        f"&am={amount:.2f}"
        f"&cu=INR"
    )
    if note:
        uri += f"&tn={quote(note)}"
    return {"upi_uri": uri, "amount": round(amount, 2), "vpa": vpa}
