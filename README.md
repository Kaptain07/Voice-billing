# VoiceGST AI

Voice-first, GST-compliant billing for Indian small businesses. Speak naturally, get a GST invoice.

This repo currently contains:
- **`implementguide.md`** — the full master design (19 sections).
- **`backend/`** — a runnable FastAPI modular monolith (GST engine, invoice, inventory match, voice extraction stub).
- **`infra/`** — `docker-compose` dev stack (Postgres + Redis + MinIO + backend).
- **`skills/`** — automation scripts.

## Quick start (run it live, locally)

```bash
# 1. start the full stack (Postgres, Redis, MinIO, backend API)
cd infra && docker compose up --build

# 2. seed demo inventory
bash ../skills/seed_demo_data.sh

# 3. open the API docs
open http://localhost:8000/docs
```

### Try the core loop without a UI
```bash
# extract items from a spoken sentence (stub NLU; deterministic)
curl -s -X POST localhost:8000/v1/voice/extract \
  -H 'content-type: application/json' \
  -d '{"transcript":"ek kilo aata aur do sabun cash mein"}' | jq

# create a GST invoice and see CGST/SGST/IGST math
curl -s -X POST localhost:8000/v1/invoices \
  -H 'content-type: application/json' \
  -d '{"client_uuid":"demo-1","supplier_state":"KA","place_of_supply":"KA",
       "items":[{"name":"Aashirvaad Atta 5kg","hsn":"1101","qty":1,"rate":250,"gst_rate":5},
                {"name":"Lifebuoy Soap","hsn":"3401","qty":2,"rate":30,"gst_rate":18}]}' | jq
```

## Deploy
See `skills/deploy.sh`. It builds the backend image and is ready to push to any container host
(Railway / Render / Fly.io / your k8s). Live hosting requires your own provider credentials.

## Status
MVP scaffold. The GST engine is real and unit-tested. STT/LLM extraction is a deterministic stub
so the loop runs offline with no external keys; swap in IndicWhisper + an LLM per `implementguide.md` §4.
