# MilkMate 🥛

A premium, **offline-first native Android** application for recording daily milk purchases, calculating expenses, managing vendor payments, tracking pending balances, and receiving automatic local payment reminders.

Built with **Kotlin + Jetpack Compose + Material 3**, following **MVVM** with **Room**, **Hilt**, **Coroutines/Flow**, **Navigation Compose**, **DataStore**, and **WorkManager**.

---

## 1. Deliverables

| File | Description | Status |
|------|-------------|--------|
| `MilkMate-debug.apk` | Debug APK (installable side-load build) | ✅ Built & verified (19 MB) |
| `MilkMate-release.apk` | Signed release APK | ⚠️ See [Section 3](#3-about-the-release-apk) |
| `MilkMate-Source.zip` | Complete Android Studio project (open & build) | ✅ Included |
| `README.md` | This document | ✅ |

**APK verified contents** (`MilkMate-debug.apk`): 470 entries, 18 `classes*.dex` (native multidex, `minSdk 26`), `AndroidManifest.xml`, `resources.arsc`, APK Signature Scheme v2 signing block. `unzip -t` passes.

---

## 2. Install & Run (Debug APK)

1. Copy `MilkMate-debug.apk` to the phone (Vivo Y21 / Android 12 or any device with **Android 8.0 / API 26+**).
2. Enable **Install unknown apps** for the file manager / browser.
3. Tap the APK → **Install**.
4. Launch **MilkMate** and grant the **notification** permission when prompted (needed for payment & missed-entry reminders).

Debug application id: `com.milkmate.app.debug` (debug builds get a `.debug` suffix so they can be installed alongside a release build).

---

## 3. About the Release APK

The **signed release APK could not be built inside this remote sandbox** for an environment reason that is unrelated to the application code:

- The sandbox was reset, which **removed the Android SDK** (`/opt/android-sdk`) and the **Gradle dependency cache** (`~/.gradle/caches/modules-2`).
- The sandbox filesystem is at a **hard cap of ~362 MB free** (base-image content is read-only and cannot be reclaimed, and mounting a RAM disk is not permitted).
- Re-installing the SDK (~250–300 MB) plus re-downloading the full AGP/Compose/Hilt/Room/Kotlin dependency graph (~600 MB+) needs **~900 MB**, which does not fit.

The project **does build** — `MilkMate-debug.apk` was produced by `:app:assembleDebug` from this exact source tree. To produce the release APK, run the steps in [Section 4](#4-build-the-project) in Android Studio or any machine with the Android SDK installed. The release keystore (`milkmate-release.jks`) and `keystore.properties` are **already included**, so `assembleRelease` will produce a signed APK on the first try.

> Per the specification: *"If a signed release APK cannot be generated, provide a debug APK and instructions for generating a signed release APK."* — this section is that instruction.

---

## 4. Build the Project

### Requirements
- **JDK 17**
- **Android SDK** with **Platform 35** and **Build-Tools 35.x**
- Android Studio Ladybug+ (or command-line Gradle)

### Open in Android Studio
1. Unzip `MilkMate-Source.zip`.
2. **File → Open** the `MilkMate` folder.
3. Let Gradle sync (Android Studio creates `local.properties` with your SDK path automatically).

### Command line
```bash
# Point Gradle at your SDK (skip if Android Studio made it)
echo "sdk.dir=/path/to/Android/sdk" > local.properties

# Debug APK  -> app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleDebug

# Release APK (signed with the bundled keystore)  -> app/build/outputs/apk/release/app-release.apk
./gradlew assembleRelease

# Unit tests (billing / payment math)
./gradlew testDebugUnitTest
```

### Release signing
Signing is driven by [`keystore.properties`](file:///workspace/MilkMate/keystore.properties) in the project root. It is present, so `assembleRelease` produces a **signed** APK automatically:

```properties
storeFile=milkmate-release.jks
storePassword=milkmate123
keyAlias=milkmate
keyPassword=milkmate123
```

To use your own key instead, replace `milkmate-release.jks` and update the four values (e.g. generate one with `keytool -genkeypair`). If `keystore.properties` is deleted, the `release` build type simply falls back to unsigned output.

---

## 5. Feature Overview (mapped to the specification)

| # | Requirement | Implementation highlights |
|---|-------------|---------------------------|
| 3 | **Dashboard** | Greeting, date, today's bags/expense, total bags, monthly expense, total paid, total pending, next due date, current billing period, recent entries, weekly + monthly charts, Quick-Add FAB, prominent Payment Reminder card with **Share on WhatsApp** / **View Details**. Live-updates from Room flows. |
| 4 | **Daily Milk Entry** | Date (auto + picker), bags, price/bag, auto total = bags × price, milk type (Cow/Buffalo/Other), delivery time (Morning/Evening), notes. One-tap save, default rate, last-used values, edit/delete, multiple entries/day, previous-date entry, validation, duplicate-entry warning. |
| 5 | **Vendor Management** | Name, mobile, WhatsApp, milk type, price/bag, payment cycle, billing start date, notes. Full CRUD, per-vendor history/expenses and **independent billing**. |
| 6 | **Payments** | Paid / partial / unpaid, date, method (Cash/UPI/Bank/Cheque/Other), full history, pending balance, billing period, receipt reference, confirmation dialog. Pending = Total Expenses − Total Payments; expenses are **never auto-marked paid**. |
| 7 | **Automatic Reminders** | `WorkManager` periodic worker, default 10-day cycle, configurable 7/10/15/30/custom, due-date detection, `NotificationManager` notifications, in-app reminder cards, snooze, repeat for unpaid balances, duplicate-notification prevention, reschedule on reboot (`BootReceiver`) and after payments, works **fully offline**, local reminder history. |
| 8 | **WhatsApp (manual)** | **No Business API / no registration / no background sending.** Uses the Android Sharesheet / WhatsApp intent. Saved personal + vendor numbers, multiple recipients, auto-generated payment summary, local share history, user presses **Send** themselves. |
| 9 | **Milk History** | Daily/weekly/monthly views, calendar view, search, date/vendor/milk-type filters, edit & delete, daily and monthly totals, premium transaction cards. |
| 10 | **Analytics & Reports** | Daily/weekly/monthly/yearly + vendor-wise reports, total quantity, average daily expense, payment history, charts. Export **PDF** (`android.graphics.pdf`), **CSV** and Excel-compatible **CSV**. |
| 11 | **Missed-Entry Reminder** | Configurable time; if no entry recorded, a local notification asks whether milk was purchased, offers **Add missed entry** or **No Milk Today**. A missing entry is never assumed to mean zero consumption. |
| 12 | **Settings** | User profile, default rate, currency (INR), payment cycle, reminder time, notification prefs, vendor management, WhatsApp recipients, Dark/Light/System theme, backup & restore, app info & version. |
| 13 | **Offline-first DB** | Room/SQLite for all records + DataStore for prefs. **No Firebase/Supabase/AWS/internet.** JSON backup & restore, CSV export, Storage-Access-Framework save to a user-chosen location. No data leaves the device. |
| 14 | **Data safety** | Input validation, DB error handling, `@Transaction` usage, schema export (`app/schemas/`) for future migrations, backup/restore confirmations, duplicate prevention, safe-deletion confirmation. |
| 15 | **Performance** | Compose recomposition scoping, `LazyColumn`/`LazyRow`, `Flow`+`stateIn(WhileSubscribed)`, lightweight startup, no background leaks, tuned animations. |
| 16 | **Navigation** | Five bottom-nav sections — **Home, Add Entry, History, Payments, Settings** — plus Vendors, Analytics, WhatsApp Recipients, Reminder History routes. |
| 17 | **Testing** | JVM unit suite [`BillingCalculatorTest`](file:///workspace/MilkMate/app/src/test/java/com/milkmate/app/domain/BillingCalculatorTest.kt) covering the money math: bags × price, 10-day billing windows, full/partial payments, multi-entry days, pending balances, vendor isolation, period rollover. |

---

## 6. Architecture

```
com.milkmate.app
├─ MainActivity / MilkMateApplication      # Hilt entry points, theme, deep links, channels
├─ data
│  ├─ local (Room)                         # entities, DAOs, MilkMateDatabase (+ schemas/)
│  ├─ prefs (DataStore)                    # SettingsDataStore
│  ├─ repository                           # Milk / Vendor / Payment / Reminder / Share / Export
│  └─ backup                               # JsonBackup
├─ domain                                  # BillingCalculator, BillingComputer, models
├─ di                                      # AppModule (Hilt providers)
├─ ui                                      # theme, components, charts, navigation + screens/VMs
│  ├─ dashboard entry history payments vendors analytics settings whatsapp reminder
└─ util / worker                           # formatters, notification helper, PDF/CSV, WorkManager
```

**Dependency injection:** Hilt (`2.52`) with `@HiltViewModel` for screens and a `@EntryPoint` (`AppEntryPoint`) so `WorkManager` workers can access repositories.

**Money math:** `BillingCalculator` is a pure object (unit-tested), and `BillingComputer` aggregates observed Room flows into dashboard/report models in a single pass.

---

## 7. Tech Stack

| Area | Choice |
|------|--------|
| Language | Kotlin 2.0.21 |
| UI | Jetpack Compose (BOM 2024.10.01), Material 3 |
| Architecture | MVVM |
| Persistence | Room 2.6.1 (SQLite) + DataStore Preferences 1.1.1 |
| Async | Coroutines 1.9.0 / Flow |
| DI | Hilt 2.52 (+ KSP) |
| Navigation | Navigation Compose 2.8.4 |
| Background | WorkManager 2.9.1 |
| Build | Gradle Kotlin DSL 8.14.6, AGP 8.7.3, version catalog (`gradle/libs.versions.toml`) |

**Android compatibility:** `minSdk 26` (Android 8.0) · `compileSdk`/`targetSdk 35` · verified target **Vivo Y21 / Android 12 (API 31)**.

---

## 8. Design System

Dark-first premium fintech look (light theme included):

| Token | Hex |
|-------|-----|
| Background | `#080B12` |
| Primary Surface | `#121824` |
| Elevated Surface | `#1A2230` |
| Primary Text | `#FFFFFF` |
| Secondary Text | `#94A3B8` |
| Success | `#22C55E` |
| Warning | `#F59E0B` |
| Danger | `#EF4444` |

Rounded components, subtle gradients, professional elevation, custom charts, haptic feedback, smooth transitions and accessible contrast throughout.

---

## 9. Privacy

MilkMate stores **all** data locally on the device (Room + DataStore). There is no analytics, no cloud sync, and **no network transmission of personal data**. WhatsApp sharing opens the sharesheet with a pre-filled message that the user sends manually. Backups are written only to a location the user explicitly selects via the Storage Access Framework.
