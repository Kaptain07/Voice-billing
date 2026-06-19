# VoiceGST AI — Master Implementation Guide

> **Audience:** Senior engineers and an AI coding agent picking up implementation.
> **Status:** Design + buildable scaffold. Treat MVP sections as authoritative; enterprise-scale sections as the target end-state.
> **Golden rule:** Tax correctness and offline reliability beat feature breadth. Ship the voice → invoice → PDF loop first.

---

## 0. How to Use This Document

This guide is intentionally opinionated so a lower-level engineering AI/team can execute without re-deciding architecture. Each section ends with **Build Tasks** (concrete, checkable) and **Decisions (locked)**.

Priority order for implementation:

1. **Phase 0 (Weeks 1-2):** Scaffolding, CI, local Room DB, hardcoded GST table.
2. **Phase 1 (Weeks 3-8):** Voice → text → entity extraction → inventory match → invoice → PDF (online + offline fallback).
3. **Phase 2 (Weeks 9-12):** Cloud sync, auth, payments QR, reports. = **90-day MVP**.
4. **Phase 3+:** GST auto-update pipeline, analytics, multi-store, AI copilot.

**Hard-truth callouts** appear as `⚠️` and tell you where reality bites.

---

## SECTION 1 — Executive Summary

**Product vision.** A shopkeeper presses one button, speaks naturally ("*Ek kilo aata, do sabun aur ek refined oil cash mein*"), and a GST-compliant invoice + PDF + UPI QR is produced in under 5 seconds, working even with no internet.

**Target market.** ~30M+ Indian MSME retailers: kirana, medical, retail, electronics, hardware, small manufacturers — both GST-registered and non-registered (B2C cash sellers).

**Competitive advantages.**
- Voice-first, multilingual (Hindi, Tamil, Telugu, Marathi, Bengali, Kannada, Malayalam, Gujarati, Punjabi, English, Hinglish) vs. form-heavy incumbents (Vyapar, myBillBook).
- Offline-first invoice generation (most competitors degrade badly offline).
- AI inventory matching from loose spoken terms ("aata" → "Aashirvaad Atta 5kg").

**Business moat (built over time, not day 1).**
- Proprietary code-mixed speech + product-name dataset per shop (correction learning).
- Per-shop inventory embeddings that improve matching nobody else has.
- GST rule-version ledger and audit trail = trust/lock-in for compliance.

**AI differentiation.** LLM-based entity/intent extraction (not regex) + semantic inventory matching + future "AI accountant" answering "*Aaj kitna sale hua?*".

---

## SECTION 2 — System Architecture

```
┌───────────────────────────────────────────────────────────┐
│                     Android App (Kotlin)                    │
│  Compose UI · Room (offline) · WorkManager sync · on-device │
│  STT fallback · on-device PDF · on-device GST calc          │
└───────────────┬───────────────────────────────────────────┘
                │ HTTPS / JSON (REST) · JWT
┌───────────────▼───────────────────────────────────────────┐
│                    API Gateway (Kong/NGINX)                 │
│        Auth · rate-limit · routing · TLS termination        │
└───────────────┬───────────────────────────────────────────┘
   ┌────────────┼────────────┬─────────────┬─────────────┐
   ▼            ▼            ▼             ▼             ▼
┌──────┐  ┌──────────┐  ┌──────────┐  ┌─────────┐  ┌──────────┐
│ Auth │  │  Voice   │  │ Invoice  │  │Inventory│  │ Payments │
│ svc  │  │  AI svc  │  │  svc     │  │  svc    │  │  svc     │
└──────┘  └────┬─────┘  └────┬─────┘  └────┬────┘  └────┬─────┘
               ▼             ▼             ▼            ▼
          ┌─────────┐   ┌─────────┐  ┌──────────┐ ┌──────────┐
          │ STT +   │   │  GST    │  │ Embedding│ │ UPI/PSP  │
          │ LLM NLU │   │ Engine  │  │  store   │ │ adapter  │
          └─────────┘   └────┬────┘  └──────────┘ └──────────┘
                             ▼
   ┌──────────────────────────────────────────────────────┐
   │ Database Layer: PostgreSQL (txn) · Redis (cache/queue) │
   │ Object storage S3 (PDFs, audio) · Vector DB (pgvector) │
   └──────────────────────────────────────────────────────┘
                             ▼
   ┌──────────────────────────────────────────────────────┐
   │ Govt Integrations (deferred): GSTN e-invoice/IRN, HSN  │
   │ datasets, e-way bill — behind validation+approval gate │
   └──────────────────────────────────────────────────────┘
                             ▼
   ┌──────────────────────────────────────────────────────┐
   │ Analytics Layer: event pipeline → warehouse → dashboards│
   └──────────────────────────────────────────────────────┘
```

**Service responsibilities**

| Service | Responsibility | Notes |
|---|---|---|
| Auth | OTP/phone login, JWT issue/refresh, RBAC | Phone-OTP is primary for India |
| Voice AI | Receive audio → STT → NLU JSON | Stateless; GPU-backed STT |
| Invoice | Validate items, call GST engine, persist, render PDF, sign | Source of truth for invoice numbers |
| Inventory | Product CRUD, matching, embeddings, stock | Owns the vector index |
| GST Engine | Pure calculation from versioned rules | No I/O; deterministic; unit-tested hard |
| Payments | UPI QR, reconciliation, settlement webhooks | PSP adapter pattern |
| Analytics | Ingest events, aggregate | Read-only views |

⚠️ **MVP simplification:** Start as a **modular monolith** (one FastAPI/Spring service with internal modules), not real microservices. Split later only when scale demands. Premature microservices will sink a small team.

---

## SECTION 3 — Android Architecture

**Stack (locked):** Kotlin, Jetpack Compose, MVVM + Clean Architecture, Hilt (DI), Room, Retrofit/OkHttp, WorkManager, Kotlin Coroutines/Flow, DataStore.

### Module structure (Gradle multi-module)
```
:app                      // entry, navigation host, DI wiring
:core:designsystem        // Compose theme, components
:core:common              // Result, dispatchers, utils
:core:database            // Room entities, DAOs, migrations
:core:network             // Retrofit, interceptors, DTOs
:core:datastore           // prefs, session
:feature:auth
:feature:onboarding
:feature:inventory
:feature:voicebilling     // the hero feature
:feature:invoice          // preview, PDF, share
:feature:reports
:feature:gstdashboard
:feature:settings
:domain                   // entities, use cases, repo interfaces
:data                     // repo impls, mappers, sync
:gstengine                // pure Kotlin GST calc (shared, testable)
```

### Package structure (per feature module)
```
feature/voicebilling/
  ├─ presentation/   (Screen.kt, ViewModel.kt, UiState.kt, events)
  ├─ domain/         (use cases specific to feature, if any)
  └─ di/             (Hilt module)
```

### Navigation
Single-activity, **Compose Navigation** with a sealed `Screen` route graph. Type-safe args via Kotlin serialization routes. Bottom nav: Billing · Inventory · Reports · Settings. Voice billing is the center FAB.

### State management
- One immutable `UiState` data class per screen, exposed as `StateFlow`.
- UI sends `UiEvent`s to ViewModel; ViewModel emits state + one-shot effects (`Channel`/`SharedFlow`) for nav/toasts.
- `sealed interface UiState { Loading; Success(data); Error(msg) }` pattern.

### Repository pattern (offline-first)
```
VoiceBillingRepository (interface in :domain)
   └─ impl in :data
        ├─ local: Room DAO  (source of truth)
        ├─ remote: Retrofit API
        └─ sync: SyncQueue + WorkManager
Reads → Room (Flow). Writes → Room first, enqueue sync. UI never waits on network.
```

### Error handling
- `sealed class AppResult<out T> { Success; Error(AppError) }`.
- `AppError`: `Network`, `Validation`, `Gst`, `Storage`, `Unknown` — each maps to a localized user message.
- Voice failures degrade gracefully: STT fail → manual text entry; match fail → "choose item" sheet.

**Build Tasks**
- [ ] Create multi-module Gradle skeleton above.
- [ ] Wire Hilt + Compose Navigation single-activity.
- [ ] Implement `:gstengine` as pure Kotlin (no Android deps) with unit tests.
- [ ] Room schema v1 (Section 12) + migrations harness.

---

## SECTION 4 — Voice AI Pipeline

```
Speech Input (mic, 16kHz PCM)
   ↓ VAD trim silence
Noise Reduction (RNNoise / WebRTC NS on device)
   ↓
Language Detection (from STT model output or fastText langid)
   ↓
Speech-to-Text
   ├─ ONLINE:  IndicWhisper / Whisper-large-v3 on server (best accuracy)
   └─ OFFLINE: Android SpeechRecognizer / on-device Whisper-tiny (fallback)
   ↓
Entity Extraction (LLM: products, qty, unit, payment mode)
   ↓
Intent Detection (CREATE_INVOICE | QUERY_SALES | ADD_STOCK | ...)
   ↓
Inventory Matching (fuzzy + embeddings, confidence scored)
   ↓
Tax Classification (HSN → GST slab via GST engine)
   ↓
Invoice Generation (draft → user confirms → finalize)
```

### Component detail
- **Noise reduction:** WebRTC NS on device before upload; saves bandwidth and improves STT.
- **STT:** send compressed Opus audio to Voice AI svc; return transcript + per-word confidence + detected lang.
- **Entity extraction (the smart part):** prompt an LLM with the transcript + shop's product vocabulary to return strict JSON:
```json
{ "intent":"CREATE_INVOICE",
  "payment_mode":"cash",
  "items":[{"raw":"aata","qty":1,"unit":"kg"},
           {"raw":"sabun","qty":2,"unit":"pcs"},
           {"raw":"refined oil","qty":1,"unit":"pcs"}]}
```
Use function-calling / JSON-mode to guarantee parseable output. Never regex-parse free Hinglish.

### Model tradeoffs

| Option | Accuracy (Indic, code-mix) | Cost | Offline | Notes |
|---|---|---|---|---|
| OpenAI Whisper API | High | $$ per min | No | Easiest start, English+Hindi strong |
| Whisper-large-v3 self-host | High | GPU infra | Server-only | Best control, needs GPU |
| **IndicWhisper (AI4Bharat)** | **Highest for Indic** | GPU infra | Server-only | **Recommended for Indic langs** |
| Gemini / GPT-4o audio | High + NLU in one call | $$$ | No | Can do STT+extraction together; vendor lock |
| Android SpeechRecognizer | Medium | Free | **Yes** | MVP offline fallback only |
| On-device Whisper-tiny/base | Low-Medium | Free | **Yes** | Heavier APK, slower on low-end phones |

**Decision (locked):** Online path = **IndicWhisper (server) + LLM extraction**. Offline path = **Android SpeechRecognizer + on-device lightweight rule/LLM extraction**. ⚠️ Low-end Android hardware is the real constraint — keep offline path cheap.

**Build Tasks**
- [ ] Audio capture + Opus encode + VAD on device.
- [ ] `POST /voice/transcribe` returning transcript+confidence+lang.
- [ ] `POST /voice/extract` (or combined) returning the strict JSON above.
- [ ] Offline fallback wiring + UI to confirm/correct extracted items.

---

## SECTION 5 — GST Engine (CRITICAL)

This is the legal core. It must be **deterministic, versioned, and auditable**.

### Capabilities
CGST, SGST, IGST, reverse charge, composition scheme, exempt / nil-rated / zero-rated, mixed supply, composite supply, place-of-supply rules, state-specific logic, e-commerce TCS logic.

### Core rule: intra vs inter-state
```
place_of_supply == supplier_state  →  CGST + SGST (rate/2 each)
place_of_supply != supplier_state  →  IGST (full rate)
export / SEZ                        →  zero-rated (0%, with/without LUT)
composition dealer                  →  no tax line on invoice; pays fixed % separately
reverse charge                      →  tax payable by recipient; flag on invoice
```

### Calculation flow
```
GST Rule Repository (versioned, immutable)
   ↓
Rule Validation (schema + sanity: rate ∈ {0,0.25,3,5,12,18,28}, dates valid)
   ↓
Tax Calculation Engine (pure function: line → taxable value → tax split)
   ↓
Audit Logs (input snapshot + rule_version_id + output)
   ↓
Invoice Output (immutable; pins rule_version_id)
```

### Storage & versioning
- Rules stored as **immutable versioned rows**: `gst_rule_versions(id, effective_from, effective_to, source, approved_by, checksum)` + `gst_rules(version_id, hsn_prefix, rate, cess, category)`.
- **Every invoice stores the `rule_version_id` used.** Re-printing an old invoice must reproduce identical tax. Never mutate rates in place.
- Rounding: round tax per line to 2 decimals using "round half up"; invoice total rounding adjustment field (`round_off`) per GST norms.

### Reference signature (`:gstengine`, pure Kotlin)
```kotlin
data class TaxLine(val taxable: BigDecimal, val cgst: BigDecimal,
                   val sgst: BigDecimal, val igst: BigDecimal,
                   val cess: BigDecimal, val rate: BigDecimal,
                   val ruleVersionId: String)

fun computeTax(
  taxableValue: BigDecimal, hsn: String,
  supplierState: String, placeOfSupply: String,
  scheme: GstScheme, reverseCharge: Boolean,
  rules: GstRuleSet  // a specific immutable version
): TaxLine
```
Keep it **side-effect free** so it runs identically on device (offline) and server. Ship the rule set to the device and pin its version.

**Build Tasks**
- [ ] Implement `computeTax` + 50+ unit tests (intra/inter/exempt/RCM/composition/rounding edge cases).
- [ ] Seed a v1 HSN→rate table (curated, human-approved) bundled with app + server.
- [ ] Persist `rule_version_id` on every invoice line.

---

## SECTION 6 — GST Data Sources & Safe Update Pipeline

⚠️ **There is no clean public real-time GST rate API.** Rates change via CBIC notifications (PDF/circulars). So treat updates as **curated, human-approved data drops**, never live auto-trust.

```
Sources: CBIC notifications · GSTN HSN master · curated HSN/rate datasets · tax circulars
   ↓ (1) Detect: scheduled scrape/feed flags a candidate change
   ↓ (2) Download: fetch raw notification + structured diff
   ↓ (3) Validate: schema check + rate sanity + diff review report
   ↓ (4) HUMAN APPROVAL GATE  ← mandatory, signed-off by compliance owner
   ↓ (5) Publish: create new immutable rule_version, set effective_from
   ↓ (6) Distribute: clients pull new version on next sync; old invoices untouched
```

**Compliance strategy:** system never auto-applies external data to live tax math. A staged `proposed → reviewed → approved → published` workflow with full audit (who/when/source checksum). Clients validate checksum + signature before adopting a rule version.

**Build Tasks**
- [ ] `gst_rule_versions` lifecycle states + approval audit fields.
- [ ] Admin review screen showing diff before approval.
- [ ] Signed rule-bundle download + checksum verify on device.

---

## SECTION 7 — Inventory Intelligence Engine

Goal: map loose spoken term → correct SKU. "aata" → {Aashirvaad Atta 5kg, Fortune Atta 10kg} → pick best / ask user.

**Layered matching (cheap → expensive):**
1. **Exact/alias match** on normalized text (per-shop alias table, transliteration-normalized).
2. **Fuzzy match** (Levenshtein/Jaro-Winkler + phonetic for Indic transliteration).
3. **Semantic match** (embeddings: embed product names + spoken term, cosine similarity via pgvector / on-device ANN).
4. **Confidence score** combines the above. Thresholds:
   - `>= 0.85` auto-select.
   - `0.55–0.85` show top-3 chips for 1-tap confirm.
   - `< 0.55` open search/add-new sheet.
5. **Correction learning:** every user correction writes a `(spoken_term → chosen_sku)` alias for that shop, raising future confidence. This is the moat.

⚠️ Multiple SKUs of same product (5kg vs 10kg) need a disambiguation UX, not a guess. Default to last-used SKU for that term per shop.

**Build Tasks**
- [ ] `product_aliases` table + normalization util (transliteration aware).
- [ ] Fuzzy matcher + embedding matcher with combined score.
- [ ] Disambiguation bottom sheet + correction-write-back.

---

## SECTION 8 — Invoice Engine

**Invoice types:** GST (B2B with buyer GSTIN), retail/B2C, credit note, debit note. Non-GST businesses get a simple bill (no tax lines).

**Generation flow:** validated items → GST engine → totals → persist (immutable, sequential per-shop invoice number) → render PDF → optional digital signature → QR → audit entry.

**Artifacts**
- **PDF:** on-device renderer (Android `PdfDocument`/`itext`-equivalent) so it works offline; server can re-render canonical copy. Template: header (shop+GSTIN), buyer, line items (HSN, qty, rate, taxable, CGST/SGST/IGST), totals, round-off, amount-in-words, UPI QR, signature, footer.
- **QR:** UPI intent QR for payment + (later) GST e-invoice QR (signed IRN) when GSTN integrated.
- **Digital signature:** sign PDF hash; store signature + cert ref. For e-invoicing, IRN/signed QR comes from GSTN IRP (deferred).
- **Audit trail:** append-only `audit_logs` with before/after + actor + device.

**Storage strategy:** invoice metadata in Postgres; PDF in S3 (`s3://invoices/{shop_id}/{yyyy}/{mm}/{invoice_id}.pdf`); local copy cached on device; immutable + WORM-style retention (8 years per Indian tax law).

**Build Tasks**
- [ ] Sequential, gap-free invoice numbering per shop (offline-safe: prefix by device + reconcile on sync, OR reserve ranges).
- [ ] On-device PDF template + QR embed.
- [ ] Credit/debit note linkage to original invoice.

---

## SECTION 9 — Payments

```
Invoice total → generate UPI QR (upi://pay?pa=<vpa>&pn=<shop>&am=<amt>&tn=<inv#>)
   ↓ customer pays via any UPI app
   ↓ PSP webhook (Razorpay/Cashfree/PhonePe) → Payments svc
   ↓ reconcile: match txn ref ↔ invoice → mark PAID
   ↓ settlement tracking: payout batch → bank, status timeline
```

- **UPI:** static VPA QR works offline (no callback) — mark paid manually; dynamic QR via PSP gives auto-reconciliation (needs internet).
- **Reconciliation:** match on amount + note(invoice#) + txn id; flag mismatches.
- **Settlement:** track PSP payout batches → bank credit; expose in reports.

⚠️ PSP integration needs business KYC; for MVP support **static UPI QR + manual "mark paid"**, add PSP auto-reconciliation in Phase 2.

**Build Tasks**
- [ ] UPI QR generation from shop VPA.
- [ ] Payment status model (PENDING/PAID/PARTIAL/FAILED).
- [ ] PSP webhook adapter interface (impl one PSP).

---

## SECTION 10 — Offline-First Design

```
Offline Voice Billing (on-device STT fallback + on-device GST + on-device PDF)
   ↓ write to Local DB (Room) = source of truth
   ↓ enqueue mutation in Sync Queue (op, entity, payload, base_version)
   ↓ on connectivity (WorkManager) → push queue to server
   ↓ Conflict Resolution
   ↓ Cloud Sync (pull server changes, reconcile)
```

- **Sync queue:** ordered, idempotent ops with client-generated UUIDs (so create-while-offline works).
- **Conflict resolution:** invoices are immutable once finalized → no conflict (append-only). Inventory/stock uses **last-write-wins + server reconciliation** for quantities (or CRDT-style counters for stock). Master data (products) LWW with `updated_at`.
- **Invoice numbering offline:** reserve per-device number ranges or use `devicePrefix-seq` then map to canonical on sync to stay gap-free.

**Decision (locked):** Room is the single source of truth on device; UI reads Room only; network is a background sync detail.

**Build Tasks**
- [ ] `sync_queue` table + WorkManager periodic + on-connectivity trigger.
- [ ] Idempotent push API (`upsert` by client UUID).
- [ ] Conflict policy per entity documented in code.

---

## SECTION 11 — Security & Threat Model

**Encryption at rest:** Android — Room encrypted via SQLCipher; secrets in Android Keystore. Server — disk encryption + column encryption for GSTIN/PAN/phone.
**Encryption in transit:** TLS 1.2+; certificate pinning in app.
**Key management:** server KMS (AWS KMS/Vault); device keys in Keystore (hardware-backed).
**Device security:** biometric/PIN unlock option; detect rooted device warning; auto-lock.
**RBAC:** roles `OWNER`, `MANAGER`, `CASHIER` — cashier can bill but not edit GST profile/export.
**Audit trails:** append-only, tamper-evident (hash chain) for invoices and GST rule changes.
**Fraud prevention:** anomaly flags (sudden discount spikes, voided-invoice patterns), rate-limit invoice voids, immutable finalized invoices.

**Threat model (STRIDE-lite)**

| Threat | Vector | Mitigation |
|---|---|---|
| Spoofing | Stolen JWT | Short-lived JWT + refresh, device binding |
| Tampering | Edited invoice/tax | Immutable invoices, hash-chain audit |
| Repudiation | "I didn't create that" | Signed audit log w/ actor+device |
| Info disclosure | GSTIN/phone leak | Column encryption, RBAC, TLS |
| DoS | Voice endpoint abuse | Rate limits, audio size caps |
| Elevation | Cashier → owner | Server-side RBAC checks, never trust client |

**Build Tasks**
- [ ] SQLCipher + Keystore wiring.
- [ ] Cert pinning + JWT refresh flow.
- [ ] Hash-chained audit log.

---

## SECTION 12 — Database Design

⚠️ Schema below is the **server (Postgres)** model; the Android Room schema mirrors it with `sync_status` + `client_uuid` columns added.

```sql
-- USERS & ORG
users(id PK, phone UNIQUE, name, role, created_at)
businesses(id PK, owner_user_id FK, legal_name, trade_name, state_code,
           is_gst_registered BOOL, composition_scheme BOOL, created_at)
gst_profiles(id PK, business_id FK, gstin UNIQUE, pan, place_of_supply_state,
             effective_from, status)
user_business(user_id FK, business_id FK, role)   -- RBAC mapping

-- CATALOG
products(id PK, business_id FK, name, hsn, unit, sale_price NUMERIC,
         gst_rate NUMERIC, sku, barcode, is_active, updated_at)
product_aliases(id PK, business_id FK, product_id FK, spoken_term,
                source ENUM('user','seed'), weight NUMERIC)
inventory(id PK, product_id FK, business_id FK, qty_on_hand NUMERIC,
          reorder_level, updated_at)

-- TRANSACTIONS (immutable once finalized)
invoices(id PK, business_id FK, invoice_no, type ENUM('B2B','B2C','CN','DN'),
         buyer_name, buyer_gstin, place_of_supply, status ENUM('DRAFT','FINAL','VOID'),
         subtotal, total_cgst, total_sgst, total_igst, total_cess,
         round_off, grand_total, rule_version_id, payment_status,
         created_at, finalized_at, client_uuid UNIQUE)
invoice_items(id PK, invoice_id FK, product_id FK, description, hsn,
              qty, unit, rate, taxable_value, cgst, sgst, igst, cess,
              gst_rate, rule_version_id)
payments(id PK, invoice_id FK, method ENUM('CASH','UPI','CARD'),
         amount, status, psp_txn_ref, paid_at, settled_at)

-- VOICE & AUDIT
voice_logs(id PK, business_id FK, audio_url, transcript, detected_lang,
           confidence, extracted_json JSONB, invoice_id FK NULL, created_at)
audit_logs(id PK, business_id FK, actor_user_id, entity_type, entity_id,
           action, before JSONB, after JSONB, prev_hash, hash, created_at)

-- GST RULES (versioned, immutable)
gst_rule_versions(id PK, effective_from, effective_to, source, checksum,
                  state ENUM('PROPOSED','APPROVED','PUBLISHED'),
                  approved_by, created_at)
gst_rules(id PK, version_id FK, hsn_prefix, rate, cess, category)

-- SYNC & ANALYTICS
sync_queue(id PK, business_id FK, op, entity_type, entity_id, payload JSONB,
           client_uuid, status, created_at)         -- (device-side primarily)
analytics_daily(business_id FK, date, total_sales, invoice_count,
                gst_collected, top_product_id)        -- materialized
```

**Indexes**
- `invoices(business_id, created_at)`, `invoices(client_uuid)` unique, `invoice_items(invoice_id)`.
- `products(business_id, is_active)`, `product_aliases(business_id, spoken_term)`.
- `payments(invoice_id)`, `audit_logs(business_id, created_at)`.
- pgvector index on product-name embeddings (separate table `product_embeddings`).

**Scaling strategy:** partition `invoices`/`invoice_items`/`audit_logs` by `business_id` hash then by month; read replicas; Redis cache for product/GST lookups; archive PDFs to cold S3 after 1 year.

---

## SECTION 13 — API Design

**Conventions:** REST, JSON, `/v1` prefix, JWT `Authorization: Bearer`, idempotency via `client_uuid`. Errors use RFC-7807-style problem JSON.

```
POST /v1/auth/otp/request      {phone}
POST /v1/auth/otp/verify       {phone, otp} → {access, refresh}
POST /v1/auth/refresh          {refresh}

POST /v1/voice/transcribe      (multipart audio) → {transcript,lang,confidence}
POST /v1/voice/extract         {transcript, shop_id} → {intent, items[]}

GET  /v1/inventory             → products[]
POST /v1/inventory             {name,hsn,price,gst_rate,unit}
POST /v1/inventory/match       {term} → {candidates[{product_id,score}]}

POST /v1/invoices              {client_uuid,type,items[],buyer,payment_mode}
GET  /v1/invoices/{id}
GET  /v1/invoices/{id}/pdf     → signed S3 URL
POST /v1/invoices/{id}/void
POST /v1/invoices/sync         {ops[]}   (offline queue push, idempotent)

GET  /v1/reports/daily?date=
GET  /v1/reports/gst?period=
GET  /v1/gst/rule-version/latest → {version_id, checksum, effective_from}
```

**Request example**
```json
POST /v1/invoices
{ "client_uuid":"a1b2-...", "type":"B2C", "payment_mode":"cash",
  "items":[{"product_id":42,"qty":1},{"product_id":7,"qty":2}] }
```
**Response example**
```json
{ "id":1001, "invoice_no":"INV-2026-0001", "grand_total":312.50,
  "total_cgst":13.40, "total_sgst":13.40, "rule_version_id":"gstv-2026-04",
  "pdf_url":"https://.../INV-2026-0001.pdf", "payment_status":"PENDING" }
```
**Error**
```json
{ "type":"validation_error", "title":"Missing GST rate",
  "detail":"product_id 42 has no gst_rate", "status":422 }
```

**Auth:** phone-OTP → JWT (access 15m / refresh 30d, device-bound).
**Rate limits:** voice endpoints 30/min/shop; others 120/min. Return `429` + `Retry-After`.
**Versioning:** URL `/v1`; additive changes only within a version.

---

## SECTION 14 — AI Features Roadmap

| Phase | Capability | What ships |
|---|---|---|
| 1 | **Voice Billing** | Speak → invoice → PDF → QR. The hero loop. |
| 2 | **Inventory Intelligence** | Semantic matching, correction learning, low-stock alerts. |
| 3 | **AI Accountant** | Auto-categorize sales, GST liability summaries, anomaly flags. |
| 4 | **AI GST Assistant** | "Is item pe kitna GST?", filing-ready exports (GSTR-1/3B prep). |
| 5 | **Autonomous Business Copilot** | "*Aaj kitna sale hua?*" → spoken answer; reorder suggestions; demand forecasting. |

Each phase reuses the same NLU + intent router; only new intents + data products are added.

---

## SECTION 15 — UX Design

**Design principles:** one-thumb operation, huge mic button, minimal text, voice-first, works for low-literacy users, instant feedback.

| Screen | Purpose | Key elements |
|---|---|---|
| Splash | Brand + load session | logo, auto-route |
| Onboarding | Explain voice billing | 3 slides, language pick |
| Login | Phone OTP | phone field, OTP, big CTA |
| Store Setup | Shop + GST profile | name, state, GSTIN optional, composition toggle |
| Inventory | Manage products | list, add, voice-add, low-stock badges |
| **Voice Billing** | Hero screen | giant mic FAB, live transcript, animated waveform, extracted item chips |
| Invoice Preview | Confirm before finalize | editable line items, tax breakdown, total, Finalize |
| Invoice/Share | After finalize | PDF preview, UPI QR, WhatsApp share |
| Reports | Sales/GST | date filter, totals, charts |
| GST Dashboard | Liability view | CGST/SGST/IGST collected, period selector |
| Settings | Profile, lang, roles | logout, device security |

**Primary user journey (the demo):**
1. Open app → Billing tab (default).
2. Tap mic → speak "*ek kilo aata, do sabun cash mein*".
3. Live transcript + chips appear (Aashirvaad Atta 5kg ×1, Lifebuoy ×2).
4. Low-confidence item → tap chip → pick correct SKU (learned for next time).
5. Tap Finalize → invoice + PDF + UPI QR in <5s.
6. Tap WhatsApp share → done.

**Wireframe note (Voice Billing):** top = shop name; center = pulsing mic (idle) → waveform (recording) → spinner (processing); below = transcript line; bottom = item chips + running total + Finalize button. Errors show inline retry, never a dead end.

---

## SECTION 16 — Analytics

| Dashboard | Metrics | Source |
|---|---|---|
| Daily Sales | revenue, invoice count, avg ticket | `invoices` daily rollup |
| Monthly Revenue | trend, MoM growth | `analytics_daily` |
| GST Liability | CGST/SGST/IGST collected, payable | invoice tax totals |
| Top Products | qty + revenue ranking | `invoice_items` |
| Inventory Health | low stock, dead stock, reorder | `inventory` |
| Voice Usage | sessions, STT accuracy, correction rate | `voice_logs` |
| Customer Trends | repeat buyers, peak hours | `invoices` |

Pipeline: app events + DB CDC → event stream → daily materialized aggregates (`analytics_daily`) → dashboard reads. Keep MVP analytics as simple SQL rollups; add a warehouse only at scale.

---

## SECTION 17 — Deployment Architecture

```
Android App → Play Store
Clients → CDN (static/PDF) → API Gateway → Load Balancer
   → App tier (Kubernetes pods: monolith → later microservices)
   → PostgreSQL (primary + replicas) · Redis · pgvector
   → S3 object storage (PDFs, audio)
   → GPU node pool (STT) 
   → Monitoring (Prometheus/Grafana) · Logging (ELK/Loki) · Tracing (OTel)
   → DR: cross-region backups, PITR, runbooks
```

**Scaling path**

| Users | Setup |
|---|---|
| 100 | Single VM monolith + managed Postgres + S3. No k8s. |
| 1,000 | 2-3 app instances behind LB, Redis cache, daily backups. |
| 10,000 | k8s, read replica, autoscaling, dedicated STT GPU node. |
| 100,000 | Split Voice/Invoice services, partitioned DB, multi-AZ, CDN. |
| 1,000,000 | Microservices, sharded DB by business_id, multi-region, queue-based async, warehouse for analytics. |

⚠️ Don't build the 1M setup on day 1. Start at the "100 users" row.

---

## SECTION 18 — Monetization

| Tier | Price (₹/mo) | Limits | Target |
|---|---|---|---|
| Free | 0 | 1 user, 50 invoices/mo, basic voice | Trial / micro shops |
| Starter | ~199 | 1 shop, unlimited invoices, PDF+QR | Single kirana |
| Professional | ~499 | 3 users, reports, GST exports, multi-lang | Growing retail |
| Enterprise | custom | multi-store, API, priority STT, e-invoicing | Chains/manufacturers |

**Margins:** main variable cost is STT (GPU/API per minute) + storage. Keep margins healthy by (a) on-device offline STT for free tier, (b) caching/short audio, (c) batching. Target 70%+ gross margin at Starter+ once STT is self-hosted.

---

## SECTION 19 — Implementation Plan

**90-day MVP**
- Weeks 1-2: scaffolding (modules, CI, Room, GST engine pure-Kotlin + tests, seed HSN table).
- Weeks 3-5: voice capture → STT (online) → LLM extraction → confirm UI.
- Weeks 6-7: inventory matching + invoice finalize + on-device PDF + UPI QR.
- Weeks 8-9: auth (phone OTP), cloud sync, offline fallback.
- Weeks 10-11: reports + GST dashboard (basic), settings/RBAC.
- Week 12: hardening, Play Store internal track, pilot with 5 shops.

**6-month roadmap:** PSP auto-reconciliation, correction-learning loop, multi-language coverage (all 11), GST rule-update approval pipeline, WhatsApp share, analytics rollups.

**12-month roadmap:** AI Accountant + GST Assistant (Phase 3-4), multi-store, GSTN e-invoicing (IRN), enterprise tier, scale to 10k+ shops.

**Team (lean):** 1 Android lead, 1 Android dev, 1 backend, 1 AI/ML (voice+NLU), 1 part-time GST/compliance advisor, 1 designer, 1 PM. Scale up after pilot.

**Budget (indicative):** core salaries + GPU/STT infra (largest variable) + cloud + Play Store + compliance review. Keep infra lean by self-hosting STT only after volume justifies it.

**Risk analysis**

| Risk | Impact | Mitigation |
|---|---|---|
| STT accuracy on code-mixed/noisy speech | High | IndicWhisper + confirm UI + correction learning |
| GST rule errors → legal | High | Versioned rules, human approval, audit, pin version per invoice |
| Offline complexity | Med | Room as source of truth, immutable invoices, idempotent sync |
| Low-end device performance | Med | Lightweight offline path, server-side heavy lifting |
| STT cost erodes margin | Med | On-device free tier, self-host at scale |
| Invoice number gaps offline | Med | Device range reservation + reconcile |

**Technical dependencies:** IndicWhisper/Whisper, an LLM with JSON mode (Gemini/GPT), pgvector, a PSP (Razorpay/Cashfree), Android Keystore/SQLCipher, S3, k8s (later).

---

## Appendix A — Starter Scaffold (docs + skills)

Recommended repo layout to scaffold immediately:
```
voicegst-ai/
├─ android/                 # the Kotlin app (modules from Section 3)
├─ backend/                 # modular monolith (FastAPI or Spring Boot)
│   ├─ auth/ voice/ invoice/ inventory/ payments/ gstengine/
│   └─ migrations/
├─ docs/                    # this guide + per-module specs
├─ infra/                   # docker-compose (dev), k8s manifests (later)
└─ skills/                  # automation scripts
     ├─ setup_project.sh
     ├─ build_backend.sh
     ├─ build_android.sh
     ├─ build_speech_module.sh
     ├─ build_gst_engine.sh
     ├─ build_invoice_parser.sh
     ├─ build_inventory_engine.sh
     ├─ build_pdf_generator.sh
     ├─ seed_demo_data.sh
     ├─ dockerize.sh
     └─ deploy.sh
```

**Local dev infra (`infra/docker-compose.yml`) should include:** Postgres (+pgvector), Redis, MinIO (S3-compatible), and the backend service. This is the "infra to test" — a developer runs `docker compose up` and gets the full backend locally.

## Appendix B — Definition of Done (MVP)
- [ ] Speak in Hindi/Hinglish → correct invoice in <5s online and offline.
- [ ] GST math verified by 50+ unit tests + a CA spot-check.
- [ ] PDF generates offline with UPI QR.
- [ ] Data syncs to cloud without dupes or invoice-number gaps.
- [ ] Encrypted at rest + in transit; RBAC enforced server-side.
- [ ] Piloted with ≥5 real shops, NPS captured.
