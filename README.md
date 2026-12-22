# LifeSorted

A calm, minimal, offline-first Android app for recurring household management.

**Phase 1** delivers the complete **Milk Tracker** module with a modular, feature-sliced MVVM + Repository architecture ready for future modules (personal dues/ledger, water jars, flowers, staff attendance, bills/reminders), Jetpack Glance home-screen widgets, and Android AppFunctions.

## Features (Phase 1 — Milk Tracker)

- **Flexible Billing Cycles (`1st–31st` or Custom like `8th–7th`)**
  - Choose any billing cycle start day (`1..31`, defaulting to `1st to end of month`).
  - Continuous calendar grid, cycle header (`< 8 Dec 2026 – 7 Jan 2027 >`), rate-period breakdown, and WhatsApp share summary all adapt automatically across month/year boundaries.
- **Exception-Based Daily Tracking**
  - Configure a **Start Date** (dates prior are disabled and excluded from all totals) and a **Default Daily Quantity (kg)**.
  - Only overrides (modified quantities and skipped days `0 kg`) are stored in Room.
- **Effective-Dated Rate History (₹/kg)**
  - Add, view, edit, and delete rate changes.
  - Rate changes apply **strictly from their effective date forward** — earlier dates in the same cycle and previous cycles always keep their historical rate.
- **Fast 1-Tap Calendar Editing**
  - Subtle visual states for default, modified, skipped, upcoming, disabled, month-boundary tags, and rate-change dates.
  - Material 3 `ModalBottomSheet` with 1-tap Skip, `-0.5` / `+0.5` / `1` / `1.5` / `2` chips, custom decimal quantity, reset to default, and live day-cost preview.
- **Cycle Settlement & WhatsApp Share**
  - Automatically splits calculations by rate period whenever the rate changes mid-cycle.
  - One-tap **Share Summary** via Android Share Sheet (`Intent.ACTION_SEND`).
- **Calm Material 3 Light & Dark Theme**
  - Persisted via `DataStore` Preferences (System / Light / Dark), with a quick toggle in the top bar and full selector in Settings.

## Package Structure (Core + Feature-Sliced)

```text
app/src/main/java/com/lifesorted/app/
├── LifeSortedApp.kt
├── MainActivity.kt
├── di/AppContainer.kt
├── core/
│   └── util/ (BillingCycleUtils, DateUtils, DecimalInputUtils, Formatters)
├── data/
│   ├── local/
│   │   ├── Converters.kt, LifeSortedDatabase.kt, Migrations.kt
│   │   └── milk/
│   │       ├── entity/ (MilkConfig, RateHistory, DailyMilkOverride)
│   │       └── dao/ (MilkConfigDao, RateHistoryDao, DailyMilkOverrideDao)
│   ├── preferences/ThemePreferences.kt
│   └── repository/MilkRepositoryImpl.kt
├── domain/
│   ├── settings/ThemeMode.kt
│   └── milk/
│       ├── model/MilkModels.kt
│       ├── repository/MilkRepository.kt
│       └── util/ (MilkCalculator, MilkCalendarGridUtils, MilkSettlementFormatter)
└── ui/
    ├── theme/ (Color, Type, Theme)
    ├── common/ (LifeSortedCard, LifeSortedDatePickerDialog, BillingCycleDayDialog, DateFieldButton, CycleDayFieldButton, DecimalTextField, ShareUtils)
    ├── navigation/ (LifeSortedNavHost, LifeSortedDestination, LifeSortedTopBar, LifeSortedBottomBar)
    ├── milk/
    │   ├── MilkTrackerScreen.kt, MilkTrackerViewModel.kt, MilkTrackerUiState.kt
    │   ├── state/ (DayEditState, OnboardingFormState, CalendarDayVisuals)
    │   └── components/ (MonthSwitcherHeader, SummaryHeaderCard, MilkCalendarGrid, CalendarDayCell, CalendarLegendRow, DayEditBottomSheet, DayEditHeader, DayCostPreviewCard, DayQuickAdjustChips, MonthlyBreakdownCard, OnboardingDialog)
    └── settings/
        ├── SettingsScreen.kt, RateHistorySheet.kt, RateEntryDialog.kt
        ├── state/ (SettingsFormState, RateEntryFormState)
        └── components/ (AppearanceCard, MilkDefaultsCard, RateHistoryLinkCard, RateHistoryItemRow)
```

## Build & Test

```powershell
$env:JAVA_HOME = 'C:\Program Files (x86)\Android\openjdk\jdk-17.0.8.101-hotspot'
$env:GRADLE_USER_HOME = 'D:\Android\.gradle'
$env:ANDROID_HOME = 'D:\Android\Sdk'
.\gradlew.bat testDebugUnitTest assembleDebug
```
