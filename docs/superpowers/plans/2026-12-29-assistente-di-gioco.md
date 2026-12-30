# inGameAssistant Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** App Android che, sopra i giochi scelti, offre una tendina laterale per aprire altre app in finestra fluttuante.

**Architecture:** Logica pura e testabile in `core/`; adattatori Android sottili (`AssistantService`, overlay, `MainActivity`). Un servizio in primo piano legge gli eventi di utilizzo e mostra o toglie la barra.

**Tech Stack:** Kotlin, AGP 9.5.3, Gradle 9.9.4, View di sistema, JUnit 4.13.2.

**Spec:** `docs/superpowers/specs/2026-12-29-assistente-di-gioco-design.md`

## Global Constraints
- minSdk = targetSdk = compileSdk = 36; package `io.github.bozinsky2023.ingameassistant`.
- Barra 15 × 180 dp, centro a 1/3 dall'alto.
- Testi in italiano e inglese; nessuna dipendenza runtime oltre alla stdlib.
- Nessuna chiave o password nella repository.

## Review Focus
1. Finestra fluttuante sopra il gioco: la barra deve restare (Task 1).
2. Due istanze della stessa Activity: lo stop della prima non chiude la seconda (Task 1).
3. Orologio spostato indietro: il riconoscimento riparte (Task 1).
4. App preferita disinstallata: sparisce dalla tendina senza errori (Task 1).
5. Display basso in orizzontale: la barra resta tutta nello schermo (Task 1).

### Task 1: Progetto e logica pura
**Files:** Gradle, `app/src/main/java/.../core/*.kt`, `app/src/test/java/.../core/*Test.kt`

**Produces:**
- `Box(left, top, right, bottom)`; `BarGeometry.barBounds(width, height, density): Box`; `BarGeometry.floatingBounds(width, height): Box`
- `SwipeDetector(thresholdPx)`: `down(x, y)`, `move(x, y): Boolean`, `up(x, y): Boolean` (true = apri)
- `UsageEvent(packageName, className, type, time)`; `ForegroundTracker(homePackages)`: `apply(events)`, `isVisible(pkg)`, `visibleAmong(pkgs)`, `reset()`, `lastTime`
- `AppLists.recents(events, exclude, launchable, limit)`, `AppLists.toggle(list, pkg)`, `AppLists.installedOnly(list, launchable)`
- `LaunchSpec.forManufacturer(name): LaunchSpec(windowingMode, useBounds, booleanExtras)`

- [x] Test, implementazione, `gradle testDebugUnitTest` verde, commit

### Task 2: Servizio, barra, tendina, lancio
**Files:** `AssistantService.kt`, `BootReceiver.kt`, `EdgeBar.kt`, `Drawer.kt`, `FloatingLauncher.kt`, `AppCatalog.kt`, `Prefs.kt`, `UsageReader.kt`, risorse
- [x] Implementazione, `gradle assembleDebug` riuscito, lint senza errori, commit

### Task 3: Menù
**Files:** `MainActivity.kt`, `Permissions.kt`, layout
- [x] Autorizzazioni, elenco giochi, "Mostra tutte le app"; build e lint verdi; commit

### Task 4: Prova su emulatore in GitHub Actions
**Files:** `.github/workflows/test.yml`, `ci/e2e.sh`
- [ ] Verifica: niente barra sulla Home; barra sull'app scelta; swipe apre la tendina; tocco apre l'app in freeform; barra corretta in orizzontale

### Task 5: Firma e pubblicazione
**Files:** `.github/workflows/release.yml`, `dist/`, `README.md`
- [ ] Chiave in una cartella dell'utente fuori dal repo; `apksigner verify` positivo; tag → Release con APK
