# VoiceGST AI — Repository Audit Report

> Method: code read as source of truth, then compared to `implementguide.md` / `process.md` / `memory.json`.
> Scope lens: **V1 MVP** (voice → GST invoice → PDF → WhatsApp share → UPI → reports), Hindi/English/Hinglish, offline.
> Verdict: docs are accurate; nothing contradicts code. Project is an early, clean scaffold — not yet runnable end-to-end on a device.

## 1. Existing Modules

### Backend (`backend/`, FastAPI modular monolith)
| Module | File(s) | State |
|---|---|---|
| GST engine | `app/gstengine/engine.py`, `rules.py` | Real, deterministic `Decimal` math; versioned HSN→rate |
| Voice NLU | `app/voice/extractor.py` | Deterministic Hindi/Hinglish stub (no LLM yet) |
| Inventory | `app/inventory/matcher.py` | difflib fuzzy match + confidence bands; demo catalog only |
| Payments | `app/payments/upi.py` | UPI intent URI builder |
| API | `app/routers/*` | health, voice/extract, inventory(/match), invoices, payments/upi-qr |
| Tests | `tests/*` | engine, extractor, matcher, rules, payments |
| Persistence | — | **In-memory dict only. No Postgres.** |

### Android (`android/`, Kotlin + Compose)
| Module | State |
|---|---|
| `:gstengine` | Pure Kotlin BigDecimal engine + 2 tests (mirrors backend) |
| `:domain` | Models, repo interfaces, `BuildInvoiceUseCase` + test |
| `:core:database` | Room entities/DAOs (products, invoices) |
| `:core:network` | Retrofit API mirroring `/v1` |
| `:data` | Offline-first repo impls + on-device NLU fallback |
| `:app` | Hilt, single-activity, Compose Navigation (billing only) |
| `:feature:voicebilling` | Hero screen + ViewModel; **mic uses a hardcoded sample phrase** |
| Missing modules | inventory, invoice, reports, settings features; no real STT; no PDF; no auth |

## 2. Build Status
| Question | Answer |
|---|---|
| Backend starts? | **Yes** (`docker compose up`); endpoints respond; tests pass locally |
| Android compiles? | **Likely, but unverified** — no Gradle wrapper committed, no `local.properties`/SDK in this env; needs Android Studio sync. `material-icons-extended` needs a version via BOM (OK). Risk noted below. |
| End-to-end on device? | **No** — STT not wired, no PDF/share, no persistence |

## 3. Architecture Review
**Strengths**
- Clean module boundaries; features depend on `:domain` interfaces, not `:data`.
- GST logic isolated, deterministic, decimal-only, unit-tested on both client and server.
- Offline-first intent is real (Room as source of truth, network fallback in repo).

**Anti-patterns / risks / debt**
| Item | Severity | Note |
|---|---|---|
| Backend invoice store is in-memory | High | Data lost on restart; not production path |
| No Gradle wrapper (`gradlew`) committed | High | CI/other agents can't build Android deterministically |
| STT is a hardcoded sample string | High | Core feature not actually exercised |
| No auth/JWT, no encryption | High | Security requirements unmet (acceptable for first device test, not launch) |
| `InvoiceRepositoryImpl` not implemented | Medium | Interface exists; no impl/DI binding |
| No persistence of `rule_version_id`/snapshot server-side | Medium | Required by your GST reproducibility rule |
| Duplicated NLU logic (backend + Android) | Low | Acceptable (offline parity), keep in sync |
| No `customers`/`businesses` tables anywhere | Medium | Needed for B2B GSTIN + store profile |

## 4. Missing Features vs MVP
Legend: ✅ done · 🟡 partial · ❌ missing

| MVP area | Status | Gap |
|---|---|---|
| Business setup (store + GST profile) | ❌ | No screens, no tables |
| Inventory CRUD | 🟡 | Room DAO + match exist; no UI, no real catalog, no stock edit |
| Voice billing | 🟡 | Pipeline wired logically; **no real STT capture** |
| GST engine (CGST/SGST/IGST, HSN, B2B/B2C) | ✅ | In-scope items done; B2B GSTIN field missing in flow |
| Invoice + PDF + share + print | 🟡 | Math/model done; **no PDF, no share** |
| UPI QR + payment status | 🟡 | URI builder done; no QR bitmap, no status tracking |
| Reports (daily/monthly/GST/top) | ❌ | None |
| Offline (local db, sync queue, conflict) | 🟡 | Room + fallback exist; **no sync queue/worker** |
| Security (encryption, JWT, audit) | ❌ | None |

## 5. Risk Assessment
| Rank | Risk | Mitigation |
|---|---|---|
| **Critical** | Real STT accuracy on Hinglish in noisy shops | Server IndicWhisper + on-device fallback + mandatory confirm screen |
| **Critical** | No persistence → invoices not durable | Move backend to Postgres (Supabase) now |
| **High** | Android not verifiably buildable (no wrapper) | Commit Gradle wrapper + `libs.versions.toml`; verify in CI/Studio |
| **High** | GST reproducibility not persisted server-side | Store `rule_version_id` + calc snapshot per invoice |
| **Medium** | Security debt (no auth/encryption) | Phone OTP + JWT + SQLCipher before pilot |
| **Low** | NLU duplicated across stacks | Keep contract identical; shared test fixtures |

## 6. Recommendation
Proceed to MVP build in this order (see `MASTER_BACKLOG.md`):
1. Persistence (Supabase Postgres) + business/inventory/invoice tables.
2. Real STT capture on device + confirm screen.
3. PDF + WhatsApp share + UPI QR bitmap.
4. Reports.
5. Auth + encryption + sync queue.
Keep everything on branch `docs/voicegst-implement-guide` (single-branch policy) → MR !1.
