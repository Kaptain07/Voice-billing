"""VoiceGST AI backend — modular monolith entrypoint.

Keeps modules internal (auth/voice/invoice/inventory/gstengine) per implementguide.md §2.
No external API keys required to run the core loop.
"""
from fastapi import FastAPI

from app.routers import health, voice, inventory, invoices, payments

app = FastAPI(
    title="VoiceGST AI",
    version="0.1.0",
    description="Voice-first GST billing backend (MVP scaffold).",
)

app.include_router(health.router)
app.include_router(voice.router, prefix="/v1/voice", tags=["voice"])
app.include_router(inventory.router, prefix="/v1/inventory", tags=["inventory"])
app.include_router(invoices.router, prefix="/v1/invoices", tags=["invoices"])
app.include_router(payments.router, prefix="/v1/payments", tags=["payments"])


@app.on_event("startup")
def _startup():
    from app.db import init_db
    init_db()


@app.get("/")
def root():
    return {"service": "voicegst-ai", "status": "ok", "docs": "/docs"}
