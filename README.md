# Convention

A modern **offline-first** Android app (Kotlin · Jetpack Compose Material 3 · Room)
for tracking group/party costs and worker deductions.

The UI borrows the **ArtCraft Launcher** design language — adapted, not copied:
near-black navy background, sharp rectangular cards with hairline borders,
editorial uppercase labels, numbered sections (`01 / …`), white primary
buttons, and outlined status tags. Colour appears only in icons and chips.

## What's implemented (step 1)

- **Project setup** — Gradle Kotlin DSL, `compileSdk`/`targetSdk` 34, `minSdk` 26,
  JDK 17, Compose BOM 2024.06.00, Room 2.6.1 (KSP), DataStore Preferences.
- **GitHub Actions** — `.github/workflows/build-apk.yml` builds on every push
  (JDK 17 + Android SDK 34), runs `./gradlew assembleDebug`, and uploads
  `app-debug.apk` as a downloadable artifact.
- **Top app bar** — "Convention" title + currency selector (`DA` default, `€`, `$`),
  persisted with DataStore Preferences.
- **Convention tab** — summary card with the total combined balance across all
  active parties, then a scrollable list of parties showing name, member count
  (`4 members`) and total accumulated cost (right-aligned). White `+` FAB opens
  the *Add Party* dialog (name + member count, with a −/+ stepper).
- **Workers tab** — summary card of total worker deductions, then a list of
  workers showing name, optional base monthly salary, total consumed costs and
  remaining net pay (`Base − Consumed`, only when a base salary is set;
  shown in amber as `OVERDRAWN` when negative). White `+` FAB opens the
  *Add Worker* dialog (name + optional base monthly salary).
- **Offline-first** — parties and workers live in a Room database
  (`convention.db`); the UI observes them via `Flow`/`StateFlow`, so it works
  fully with no network.

## Money model

Amounts are stored as whole-unit `Long`s (no floating point):
`PartyEntity.totalAccumulatedCost`, `WorkerEntity.baseMonthlySalary`,
`WorkerEntity.totalConsumedCosts`. Display formatting (DA suffix, €/$ prefix)
is centralised in `util/CurrencyFormatter.kt`.

## Build locally

Requires JDK 17 and the Android SDK (API 34). Put `sdk.dir=…` in
`local.properties` (or set `ANDROID_HOME`), then:

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## Build via GitHub Actions

Push this folder to a GitHub repo and open the **Build APK** action:
when the run finishes, download `app-debug.apk` from the run's Artifacts.

## Structure

```
app/src/main/java/com/convention/app/
├── ConventionApplication.kt      # Room DB + repositories wiring
├── MainActivity.kt
├── data/
│   ├── Entities.kt               # Party/Worker, CostEntryEntity, SettlementEntity
│   ├── Daos.kt                   # Party/Worker/CostEntry/Settlement DAOs (Flows)
│   ├── AppDatabase.kt            # convention.db (v2 + 1→2 migration)
│   ├── ConventionRepository.kt   # ledger ops, settle/undo transactions
│   ├── SettlementSnapshot.kt     # JSON snapshot (de)serialisation
│   └── CurrencyRepository.kt     # AppCurrency { DA, EUR, USD } in DataStore
├── ui/
│   ├── ConventionApp.kt          # Scaffold, top bar, tabs, currency + history
│   ├── ConventionScreen.kt       # Convention tab + party cards (3-dot menu)
│   ├── WorkersScreen.kt          # Workers tab + worker cards (3-dot menu)
│   ├── DetailScreen.kt           # account detail, daily ledger, bottom actions
│   ├── ReceiptScreen.kt          # paper-style receipt (live + settled)
│   ├── HistoryScreen.kt          # Past Settlements archive (+ PDF export)
│   ├── SettingsScreen.kt         # currency + JSON backup export/import
│   ├── ConventionViewModel.kt
│   ├── components/               # chips, tags, cards, dialogs, cost sheets
│   └── theme/                    # ArtCraft-style dark palette, sharp shapes
├── util/CurrencyFormatter.kt
└── util/DateFormatting.kt
```
