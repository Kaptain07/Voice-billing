# Performance & Memory Engineering (Android)

Goal: ultra-fast cold start, low memory, instant voice-billing loop on low-end Indian phones
(often 2-3 GB RAM, eMMC storage). These are the locked engineering rules for V1.

## Targets (measured on a low-end device)
| Metric | Target |
|---|---|
| Cold start to interactive | < 1.5 s |
| Voice tap -> invoice draft | < 5 s (STT-bound) |
| GST recompute on edit | < 16 ms (one frame) |
| PDF generate + QR | < 2 s |
| APK size (base) | < 12 MB |
| Steady-state heap (billing) | < 80 MB |

## How we hit them

### Startup
- **Single-activity + Compose**, lazy feature composition; no work on the main thread in `Application`.
- **Hilt** graph is lightweight; Room/Retrofit are `@Singleton` and built lazily on first use.
- No reflection-heavy JSON: Moshi (codegen-ready) over Gson.
- R8 full mode + resource shrinking in release.

### Memory
- **QR bitmaps use RGB_565** (2 bytes/px) instead of ARGB_8888 (4 bytes/px) — half the memory.
- **Bitmaps are recycled** immediately after drawing into the PDF canvas.
- **Paint objects reused** across invoice lines (no per-row allocation).
- **No ZXing/heavy QR lib** on the hot path — a compact pure-Kotlin encoder keeps the dex small.
- Room reads are **Flows** (cold, backpressure-friendly); UI collects with lifecycle awareness.
- Lists use **LazyColumn** (view recycling) and stable keys.

### Speed of the billing loop
- **GST engine is pure, allocation-light BigDecimal math** — deterministic and instant; runs on-device so there's no network on the critical path.
- **Offline-first**: Room is the source of truth; the invoice never waits on a server.
- STT uses **on-device SpeechRecognizer with EXTRA_PREFER_OFFLINE**; server IndicWhisper is an optional accuracy upgrade, not a dependency.
- Recompute-on-edit is O(items) and happens in the ViewModel off the draw path.

### Storage / sync (when C1/I1 land)
- Writes hit Room first, then a **sync queue** drained by WorkManager with constraints
  (network + battery-not-low) so the UI is never blocked and battery is respected.
- Idempotent upserts keyed by `client_uuid` so retries never duplicate invoices.

## Anti-patterns banned in this codebase
- No `Bitmap.Config.ARGB_8888` for QR/large bitmaps unless transparency is required.
- No blocking I/O on Dispatchers.Main.
- No per-frame object allocation in Compose draw or list items.
- No floating-point money math (Decimal/BigDecimal only).
- No network call on the invoice-finalize critical path.
