# VoiceGST Android App

Kotlin + Jetpack Compose, MVVM + Clean Architecture, Hilt DI, Room (offline-first),
WorkManager sync. Module layout per `implementguide.md` §3.

## Modules
```
:app                 entry, navigation host, DI wiring
:core:designsystem   Compose theme + reusable components
:core:common         Result/AppError, dispatchers, utils
:core:database       Room entities, DAOs (offline source of truth)
:core:network        Retrofit API + DTOs
:domain              entities, use cases, repository interfaces
:data                repository impls, mappers, sync
:gstengine           pure-Kotlin GST math (no Android deps, unit-tested)
:feature:voicebilling  hero screen: speak -> items -> invoice
:feature:inventory     product catalog
:feature:invoice       preview + PDF + UPI QR
```

## Why this structure
Feature modules depend on `:domain` (interfaces) not `:data` (impls), so features stay
isolated and an agent can build one feature without breaking others. `:gstengine` is pure
Kotlin so the SAME tax code runs on device (offline) and can be shared with the backend logic.

## Build
Open `android/` in Android Studio (Giraffe+), let Gradle sync, run `:app`.
The app talks to the backend at `BuildConfig.API_BASE` (default `http://10.0.2.2:8000` for emulator).
