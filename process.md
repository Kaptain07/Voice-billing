# VoiceGST AI — Process & Decision Log

This file lets ANY engineer or agent continue the work elsewhere. It records what exists,
what was decided and WHY, what's stubbed, and what's next. Pair it with `memory.json`
(machine-readable) and `MODULES.md` (interfaces).

## Current state (branch: `docs/voicegst-implement-guide`, MR !1 -> main)

### Backend (`backend/`, FastAPI modular monolith) — RUNNABLE
- `app/gstengine/` real CGST/SGST/IGST math + versioned HSN->rate loader.
- `app/voice/` deterministic Hindi/Hinglish NLU stub (no API key).
- `app/inventory/` fuzzy matcher with confidence bands.
- `app/payments/` UPI intent URI builder.
- `app/routers/` `/v1/voice/extract`, `/v1/inventory(/match)`, `/v1/invoices`, `/v1/payments/upi-qr`, `/health`.
- `tests/` pytest for engine, extractor, matcher, rules, payments.
- Run: `cd infra && docker compose up --build` -> http://localhost:8000/docs

### Android (`android/`, Kotlin + Compose) — SCAFFOLD COMPILE-READY
- Multi-module Gradle (`:app :domain :data :core:* :gstengine :feature:voicebilling`).
- `:gstengine` pure-Kotlin tax engine = backend parity (offline math).
- `:domain` models, repository interfaces, `BuildInvoiceUseCase`.
- `:core:database` Room (offline source of truth), `:core:network` Retrofit.
- `:data` offline-first repos + on-device NLU fallback.
- `:app` single-activity, Hilt DI, Compose Navigation.
- `:feature:voicebilling` hero screen + ViewModel (UiState pattern).
- Open `android/` in Android Studio, sync, run `:app`.

### Infra / CI
- `infra/docker-compose.yml`: Postgres+pgvector, Redis, MinIO, backend.
- `.gitlab-ci.yml`: pytest job (manual + allow_failure because project has no runner yet).
- `skills/`: setup, build, seed, deploy scripts.

## Key decisions and WHY (with alternatives weighed)

1. **Kotlin native Android, NOT Flutter.**
   - Why: the product's hardest parts are deep Android-platform features — on-device
     `SpeechRecognizer`, audio capture, background `WorkManager` sync, hardware-backed
     Keystore/SQLCipher, offline PDF rendering. These are first-class in native Kotlin
     and only reachable through plugins/bridges in Flutter.
   - Alternative (Flutter): great for fast cross-platform UI and a future iOS build with
     one codebase. Rejected for v1 because (a) voice/STT + secure storage + background
     sync are exactly where Flutter needs native plugins anyway, (b) the user explicitly
     asked for an Android app, (c) low-end-device performance is more predictable on native.
   - Revisit if: iOS becomes a near-term requirement — then evaluate Flutter or KMP
     (Kotlin Multiplatform) reusing `:gstengine` and `:domain` as shared modules.

2. **Modular monolith backend first, not microservices.** Small team; premature service
   splitting adds ops cost with no benefit at MVP scale. Split later by load.

3. **Offline-first with Room as single source of truth.** Indian kirana shops lose
   connectivity constantly; the invoice must generate fully on-device. Network is a
   background sync detail, never on the UI critical path.

4. **Shared pure GST engine on both client and server.** Same deterministic Decimal/BigDecimal
   math means offline and online invoices match to the paisa. Tax errors are a legal risk,
   so the engine is isolated, versioned, and unit-tested on both sides.

5. **Versioned, human-approved GST rules.** Never auto-trust government data. Each invoice
   pins `rule_version_id` so reprints reproduce identical tax (audit-safe).

6. **Deterministic NLU stub now, IndicWhisper + LLM later.** Lets the full loop run with no
   API keys/cost during prototyping. Production swaps ONE function (`extract`) per the
   stable contract — no other module changes.

7. **Static UPI QR for MVP payments.** Works offline; PSP dynamic QR + auto-reconciliation
   (needs KYC + internet) is a Phase-2 swap behind the same `payments` interface.

## What is stubbed / not done (next pickups)
- Real STT capture wiring (audio -> SpeechRecognizer/Whisper) in the app.
- Real LLM entity extraction on the backend.
- Postgres persistence (backend currently in-memory store); Room<->server sync queue.
- On-device PDF render + share; invoice preview screen; inventory screen.
- Auth (phone OTP + JWT), RBAC, encryption (SQLCipher/Keystore).
- Embeddings/pgvector semantic matching + correction learning.
- Analytics rollups, reports, GST dashboard.

## How to continue elsewhere
1. Read `memory.json` for the structured task graph + status.
2. Read `MODULES.md` for stable interfaces (don't break contracts).
3. Read `implementguide.md` for the full design per section.
4. Keep all work on `docs/voicegst-implement-guide` (single branch -> merges to main via MR !1).
5. Run backend tests (`bash skills/build_backend.sh`) and Android unit tests before committing.
