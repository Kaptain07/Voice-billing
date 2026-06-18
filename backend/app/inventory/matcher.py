"""Inventory matching — layered fuzzy match per implementguide.md §7.

MVP: normalized exact/alias + difflib ratio. Swap in embeddings (pgvector) later.
"""
from __future__ import annotations

import difflib

# tiny in-memory demo catalog: spoken_term hints -> product
DEMO_CATALOG = [
    {"id": 1, "name": "Aashirvaad Atta 5kg", "hsn": "1101", "rate": 250.0,
     "gst_rate": 5.0, "aliases": ["aata", "atta", "flour"]},
    {"id": 2, "name": "Fortune Atta 10kg", "hsn": "1101", "rate": 480.0,
     "gst_rate": 5.0, "aliases": ["aata", "atta", "flour"]},
    {"id": 3, "name": "Lifebuoy Soap", "hsn": "3401", "rate": 30.0,
     "gst_rate": 18.0, "aliases": ["sabun", "soap"]},
    {"id": 4, "name": "Fortune Refined Oil 1L", "hsn": "1507", "rate": 150.0,
     "gst_rate": 5.0, "aliases": ["refined oil", "oil", "tel"]},
]

AUTO_SELECT = 0.85
SUGGEST = 0.55


def _norm(text: str) -> str:
    return " ".join(text.lower().strip().split())


def match(term: str, catalog=None):
    """Return ranked candidates with a confidence score and a decision band."""
    catalog = catalog or DEMO_CATALOG
    t = _norm(term)
    scored = []
    for p in catalog:
        names = [p["name"]] + p.get("aliases", [])
        best = max(difflib.SequenceMatcher(None, t, _norm(n)).ratio() for n in names)
        # alias exact hit is a strong signal
        if t in [_norm(a) for a in p.get("aliases", [])]:
            best = max(best, 0.9)
        scored.append({**p, "score": round(best, 3)})
    scored.sort(key=lambda x: x["score"], reverse=True)
    top = scored[0]["score"] if scored else 0.0
    band = "auto" if top >= AUTO_SELECT else "suggest" if top >= SUGGEST else "manual"
    return {"band": band, "candidates": scored[:3]}
