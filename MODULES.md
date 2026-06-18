# Module Map — pick up any one without touching the rest

VoiceGST is built as **isolated modules with simple seams**. Each has one job and a stable
interface, so you (or another agent) can change one module independently.

| Module | Path | Owns | Stable interface | Swap-in upgrade |
|---|---|---|---|---|
| GST Engine | `backend/app/gstengine/` | tax math | `compute_tax(...) -> TaxLine` | versioned rule DB (§6) |
| Voice NLU | `backend/app/voice/` | transcript → items | `extract(transcript) -> dict` | IndicWhisper + LLM JSON-mode (§4) |
| Inventory | `backend/app/inventory/` | term → SKU | `match(term) -> {band, candidates}` | pgvector embeddings (§7) |
| Invoice API | `backend/app/routers/invoices.py` | orchestrates engine | REST `/v1/invoices` | Postgres store (§12) |
| Infra | `infra/docker-compose.yml` | local stack | `docker compose up` | k8s manifests (§17) |

## Contracts (do not break these)
- **NLU output:** `{intent, payment_mode, items:[{raw, qty, unit}], transcript}`
- **Match output:** `{band: auto|suggest|manual, candidates:[{id,name,hsn,rate,gst_rate,score}]}`
- **Invoice math:** every line carries `rule_version_id`; intra-state = CGST+SGST, inter = IGST.

## How an agent extends a module
1. Read the module's docstring + the matching section in `implementguide.md`.
2. Change only that module; keep the interface signature identical.
3. Run `cd backend && pytest -q` — all module tests must stay green.
4. Tests live in `backend/tests/` mirroring module names.

## Roadmap hooks (where the next agent plugs in)
- Real STT: replace `voice/extractor.py:extract` body; keep return shape.
- Real rates: replace the constant table in `gstengine` with a versioned rule loader.
- Real catalog: replace `inventory/DEMO_CATALOG` + add embedding search.
- Persistence: replace `invoices.py:_STORE` with a repository + Postgres.
- Android app: scaffold `android/` per implementguide.md §3 (separate task).
