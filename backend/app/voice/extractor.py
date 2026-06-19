"""Deterministic voice/NLU extraction stub per implementguide.md §4.

No external keys required. Parses simple Hindi/Hinglish billing phrases into the
strict JSON contract. Replace with IndicWhisper + LLM JSON-mode for production.
"""
from __future__ import annotations

import re

# spoken number words -> int (Hindi/Hinglish + english)
NUM = {
    "ek": 1, "do": 2, "teen": 3, "char": 4, "chaar": 4, "paanch": 5, "panch": 5,
    "one": 1, "two": 2, "three": 3, "four": 4, "five": 5,
}
UNITS = {"kilo": "kg", "kg": "kg", "litre": "l", "liter": "l", "packet": "pcs", "piece": "pcs"}
PAYMENT = {"cash": "cash", "upi": "upi", "card": "card", "udhaar": "credit", "credit": "credit"}
STOP = {"aur", "and", "mein", "me", "pe", "par"}


def extract(transcript: str) -> dict:
    words = re.findall(r"[a-zA-Z\u0900-\u097F]+", transcript.lower())
    payment_mode = "cash"
    for w in words:
        if w in PAYMENT:
            payment_mode = PAYMENT[w]

    items = []
    i = 0
    while i < len(words):
        w = words[i]
        if w in NUM:
            qty = NUM[w]
            unit = "pcs"
            name_parts = []
            j = i + 1
            while j < len(words):
                nxt = words[j]
                if nxt in NUM or nxt in PAYMENT:
                    break
                if nxt in UNITS:
                    unit = UNITS[nxt]
                elif nxt in STOP:
                    if name_parts:
                        break
                else:
                    name_parts.append(nxt)
                j += 1
            if name_parts:
                items.append({"raw": " ".join(name_parts), "qty": qty, "unit": unit})
            i = j
        else:
            i += 1

    return {
        "intent": "CREATE_INVOICE",
        "payment_mode": payment_mode,
        "items": items,
        "transcript": transcript,
    }
