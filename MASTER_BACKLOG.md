# VoiceGST AI — Master Backlog (V1 MVP)

Single-branch: `docs/voicegst-implement-guide` → MR !1. Code is source of truth.
Complexity: S (hours) · M (1-2 days) · L (3-5 days).

## MVP CRITICAL (must ship for V1)

### C1 — Backend persistence on Supabase Postgres
- **Desc:** Replace in-memory invoice store with Postgres. Tables: users, businesses, products, customers, invoices, invoice_items, payments, gst_rules, voice_logs.
- **Files:** `backend/app/db.py` (new), `backend/app/models.py` (new), `backend/app/routers/invoices.py`, `infra/docker-compose.yml`, `.env.example`.
- **Deps:** Supabase project URL + keys (user-provided).
- **Complexity:** M
- **Acceptance:** Invoice survives restart; every invoice row stores `rule_version_id` + calc snapshot (JSON).

### C2 — Real STT capture on Android
- **Desc:** Wire `android.speech.SpeechRecognizer` (offline-capable) to `VoiceBillingViewModel.onTranscript`; mic permission flow; waveform/processing states.
- **Files:** `feature/voicebilling/*`, `app/AndroidManifest.xml` (RECORD_AUDIO done).
- **Deps:** none (server Whisper is a later swap).
- **Complexity:** M
- **Acceptance:** Speaking a Hindi/Hinglish phrase fills transcript + item chips with no hardcoded string.

### C3 — Confirm + Invoice Preview screen
- **Desc:** Editable item list, qty/price edit, B2C/B2B toggle (+ buyer GSTIN), live CGST/SGST/IGST + total, Finalize.
- **Files:** new `:feature:invoice`.
- **Complexity:** M
- **Acceptance:** 95%+ accuracy after user confirmation; finalize persists invoice locally + enqueues sync.

### C4 — PDF generation + WhatsApp share + print
- **Desc:** On-device `PdfDocument` GST invoice template (header/GSTIN, items, HSN, tax breakdown, total, UPI QR, amount-in-words); share intent (WhatsApp) + print.
- **Files:** new `:feature:invoice` (pdf/), `:core:common`.
- **Complexity:** L
- **Acceptance:** PDF generates offline in <2s and shares to WhatsApp.

### C5 — UPI QR bitmap + payment status
- **Desc:** Render `upi://` URI as QR bitmap; track PENDING/PARTIAL/PAID (manual mark).
- **Files:** `:feature:invoice`, backend `payments`.
- **Complexity:** S
- **Acceptance:** Scannable QR for invoice amount; status editable and persisted.

### C6 — Business + GST profile setup
- **Desc:** Store name, GSTIN, address, state, phone, UPI ID; GST profile Regular/Composition/Non-GST.
- **Files:** new `:feature:settings`, backend `businesses`.
- **Complexity:** M
- **Acceptance:** Profile drives invoice header + intra/inter-state tax (supplier state).

### C7 — Inventory CRUD UI
- **Desc:** List/add/edit products (SKU, name, HSN, GST rate, MRP, selling price, stock). Voice-add optional.
- **Files:** new `:feature:inventory`.
- **Complexity:** M
- **Acceptance:** Products persist; appear as match candidates in voice billing.

### C8 — Reports
- **Desc:** Daily sales, monthly sales, GST summary (CGST/SGST/IGST collected), top products.
- **Files:** new `:feature:reports`, backend `/v1/reports/*`.
- **Complexity:** M
- **Acceptance:** Numbers reconcile with stored invoices.

### C9 — Gradle wrapper + version catalog
- **Desc:** Commit `gradlew`, `gradle/wrapper/*`, `libs.versions.toml` so the app builds deterministically and CI can compile it.
- **Files:** `android/gradle/*`, `android/gradlew*`.
- **Complexity:** S
- **Acceptance:** `./gradlew :gstengine:test` runs in CI.

## MVP IMPORTANT

### I1 — Offline sync queue + WorkManager
- Room write → `sync_queue` → idempotent push by `client_uuid`; pull server changes. Conflict: invoices immutable, products LWW.
- Complexity: L · Acceptance: create offline, reconnect, server has it once.

### I2 — Auth (phone OTP + JWT)
- Supabase Auth (phone) → JWT on API. RBAC OWNER/CASHIER later.
- Complexity: M · Acceptance: API rejects unauthenticated calls.

### I3 — Server STT (IndicWhisper/Whisper) + LLM extraction
- Swap NLU stub behind existing `/v1/voice/extract` contract; keep on-device fallback.
- Complexity: L · Acceptance: accuracy beats stub on a Hinglish test set.

## POST MVP (explicitly deferred per user)
AI accountant, forecasting, lending, copilot, multi-store, e-invoicing/e-way bill, reverse charge, composite supply, exports, advanced analytics, chatbot, marketplace.

## TECH DEBT
- TD1: De-duplicate NLU via shared test fixtures.
- TD2: Replace difflib matcher with embeddings (pgvector) post-MVP.
- TD3: Bind `InvoiceRepositoryImpl` + add tests.

## SECURITY
- S1: SQLCipher for Room; Android Keystore for secrets.
- S2: TLS + cert pinning; input validation on all endpoints.
- S3: Append-only audit log for invoices; PII (GSTIN/phone) handling.

## PERFORMANCE
- P1: Invoice generation <5s end-to-end (measure STT + extract + render).
- P2: PDF render <2s on low-end device.
