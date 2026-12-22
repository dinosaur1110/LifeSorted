# AGENT.md — LifeSorted Complete Architecture, Domain Rules & Android MCP Guide (`v1.4.0`)

This document gives any AI coding agent or contributor a complete, accurate mental model of **LifeSorted** (`com.lifesorted.app`), its non-negotiable engineering rules, database migrations, business-logic calculators, and all **23 OS-level Gemini AppFunctions**.

---

## 1. Product Vision & Non-Negotiable Engineering Rules

**LifeSorted** is a calm, zero-clutter, 100% offline native Android personal & household management app (`minSdk = 26`, `targetSdk = 36`, `compileSdk = 37`, `AGP 9.1.1`, `Gradle 9.3.1`, Jetpack Compose + Material 3, Room SQLite, Jetpack DataStore, WorkManager).

1. **Zero Data Loss Across Upgrades (Strict Rule):**
   - Users trust LifeSorted with real financial and household records.
   - **NEVER** enable `fallbackToDestructiveMigration()`.
   - Every schema change **must** increment `LifeSortedDatabase` version (`1 -> 2 -> 3 -> 4`), add an explicit SQL `Migration` in `data/local/Migrations.kt` (`MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`), export the JSON schema under `app/schemas/`, and install updates in-place (`adb install -r`).
2. **React-Inspired Small-Component & Hook/Util Separation:**
   - `ui/*/components/`: Small, single-responsibility Compose components containing only presentation & event wiring.
   - `ui/*/state/`: `@Stable` Compose state holders (`remember*FormState`) acting like React custom hooks for dialog/form validation and local UI state.
   - `core/util/` & `domain/*/util/`: Pure, deterministic, Android-free Kotlin calculators (`MilkCalculator`, `SessionPackCalculator`, `ExpenseDashboardCalculator`, `ExpenseForecastCalculator`, `RecurringScheduleUtils`, `DuesCalculator`, `ReminderDecisionUtils`) backed by fast JVM JUnit 4 unit tests.
3. **100% Offline App Binary:**
   - LifeSorted requests **zero `INTERNET` permission** (only optional `POST_NOTIFICATIONS` for local `WorkManager` reminders and system-guarded `BIND_APP_FUNCTION_SERVICE` for OS-level Gemini IPC).
4. **R8 Enum & AppFunctions Safety (`app/proguard-rules.pro`):**
   - Room and DataStore persist enum `.name` values; `-keep enum com.lifesorted.app.** { *; }` and `-keep class com.lifesorted.app.appfunctions.** { *; }` must always remain in `proguard-rules.pro`.

---

## 2. Complete Feature Modules (`v1.4.0`)

### Module 1 — Unified Expense Dashboard (`ui/dashboard/`, `domain/dashboard/`)
- **Default Launch Tab:** Opens immediately on app startup.
- **4 Time Horizons (`DashboardHorizon`):** `Monthly`, `Quarterly`, `Bi-Annual`, and `Yearly`, with `< Period >` navigation.
- **Unified Aggregation (`ExpenseDashboardCalculator.calculateMultiItem`):**
  - Combines all active **Daily Deliveries** (`Qty × Rate`), **Class / Session Packs** (`N-class packs` anchored to their completion/settlement date so packs are never double-counted or split into awkward fractional rupees), **Recurring Household Bills**, and **One-Time Expenses**.
  - Splits totals into **Paid** vs **Pending**, computes **Monthly Average** on multi-month horizons, and renders a proportional horizontal share breakdown (**Where Your Money Goes**).
- **Expected Full-Month Forecast (`ExpenseForecastCalculator.forecastMonth`):**
  - Simulates remaining future days of the target month across all active Daily Deliveries and Class Packs + scheduled Recurring Bills + One-Time Expenses.
- **Outstanding Balances Card:**
  - Displays Personal Liabilities (`"You Owe"`) and Receivables (`"Owed to You"`) separately from household expense run-rate so loans/splits don't distort monthly spending.

### Module 2 — Recurring Bills & One-Time Expenses (`ui/bills/`, `domain/bills/`)
- **Two Modes in One Screen (`Expenses & Bills`):**
  - **Recurring Bills:** `Monthly`, `Quarterly`, `Bi-Annually`, or `Yearly` schedules with presets (*Tuition*, *School Fee*, *Skating*, *Sports/Activity*, *Society Maintenance*, *Wi-Fi*, *Electricity*, *Mobile/DTH*, *Gas*, *Rent/EMI*, *House Help*, *Credit Card*, *Insurance*, *OTT*, or *Custom*).
  - **One-Time Expenses:** Single-occurrence ad-hoc expenses (*Petrol/Travel*, *Home Repair*, *Medical*, *Shopping/Groceries*, or *Custom*) that never repeat in future cycles (`RecurrenceFrequency.ONE_TIME`).
- **Lifecycle Controls (`Pause` / `Stop` / `Resume`):**
  - Pausing (`pausedFromDate`) or Stopping (`stoppedOnDate`) a recurring bill halts future occurrences from that date forward while preserving 100% of past occurrences and payment records.

### Module 3 — Personal Dues (`ui/dues/`, `domain/dues/`)
- Tracks **`OWED_TO_ME`** (receivables) and **`I_OWE`** (liabilities) with person name, ₹ amount, note, optional **Reminder Date**, 3-day **Snooze**, **Settled / Pending** filters, and 1-tap polite **WhatsApp reminder sharing** via Android's native Share Sheet.

### Module 4 — Multi-Item Daily Essentials & Class / Session Packs (`ui/milk/`, `domain/milk/`)
Supports **unlimited custom trackers** side-by-side via `DailyItemSelectorBar`, each configured in one of two `DailyTrackingMode` modes:

1. **`DailyTrackingMode.QUANTITY` — Daily Deliveries (*Milk, Coconut Water, Water Jars, Tiffin, Flowers, Newspaper, Custom*):**
   - Exception-based tracking: every active date (`startDate..today`) defaults to `defaultQuantityKg` unless overridden (`0` = Skipped, or custom decimal quantity).
   - **Custom Billing Cycles (`BillingCycleUtils`):** Supports standard `1st–31st` or custom mid-month cycles like `8th–7th` across month boundaries.
   - **Effective-Dated Rate History (`RateHistorySheet`):** Adding a rate change from date `D` affects **only `D` and future dates**; earlier days in the same cycle or past months continue using the rate active on those dates (`MilkCalculator`).
   - Cycle settlement tracking + WhatsApp-ready rate-split bill summary (`MilkSettlementFormatter`).

2. **`DailyTrackingMode.SESSION_PACK` — Class / Session Packs (*Tuition, Skating, Music, Swimming, Dance, Yoga, Custom*):**
   - Designed for alternate-day or weekday-scheduled classes where **every `N` billable classes = 1 pack fee** (e.g., `12 classes = ₹2,000`).
   - **Weekday Schedule Bitmask (`WeekdayScheduleMask`):** Presets for `Mon · Wed · Fri` (`21`), `Tue · Thu · Sat` (`42`), `Mon – Sat (Sun off)` (`63`), or any custom combination of `Mon..Sun` (Sunday off by default).
   - **4 Day Statuses (`SessionPackCalculator`):**
     - **`✓ Attended` (`ATTENDED`):** Scheduled class day (default on scheduled weekdays `<= today`) or **make-up class** logged on an off-day like Sunday. **Counts `+1` billable class.**
     - **`Skip — Your Leave (Paid)` (`SKIP_PAID`):** Student/user took leave. **Still counts `+1` billable class** toward the pack.
     - **`Off — Instructor Off (Free)` (`INSTRUCTOR_OFF`):** Teacher/instructor cancelled or declared a holiday. **Counts `0` billable classes** and automatically shifts pack completion forward by 1 scheduled class.
     - **`Rest Day` (`REST_DAY`):** Unscheduled weekday (e.g. Sunday) with no make-up class. **Counts `0`.**
   - **Sequential Auto-Rollover & Stable Settlement Keys:**
     - Automatically groups billable classes into `Pack #1`, `Pack #2`, ..., projects the estimated completion date of the active pack, and keys pack settlements by `SessionPackCalculator.settlementKeyForPack(packNumber)` (`LocalDate.ofEpochDay(packNumber)`) so editing dates inside a pack never orphans its paid status.
     - Generates WhatsApp-ready attendance & fee summaries listing exact Attended, Skipped (Paid), and Instructor-Off (Free) dates (`SessionPackFormatter`).

### Module 5 — Settings, Modular Tabs, Themes, Reminders & Data Cleanup (`ui/settings/`)
- **Active Home Screen Tabs (`ModulePreferences`):** Check/uncheck `Expenses`, `Dues`, or `Daily` to hide unused tabs from the bottom bar (`Dashboard` is always active).
- **Theme Mode (`ThemePreferences`):** `System`, `Light`, or `Dark` persisted in DataStore.
- **Local Reminders (`BillingReminderWorker`):** 8:00 PM daily `WorkManager` check notifying on Daily cycle end, Class Pack completion (`N/N` reached), Personal Due reminder dates, and Recurring Bills due today/tomorrow.
- **Manage & Clean Data (`DataCleanupRepository`, `DataCleanupSheet`):**
  - Displays live record counts and lets users selectively clean **some** data (*One-Time Expenses only*, *Recurring Bills*, *Settled Dues only*, *All Dues*, *Daily/Class Calendar Logs & Settlements only*, or *Reset All Daily & Class Trackers*) or **Select All** for a complete fresh start, inside an atomic Room transaction after explicit confirmation.

---

## 3. Room Database Schema (`version = 4`) & Migration Chain

| Table | Purpose | Added / Modified |
|---|---|---|
| `daily_item` | Multi-item Daily Delivery & Class Pack configs (`trackingMode`, `scheduledDaysMask`, `packSessionCount`) | `v3` (from `milk_config`), extended in `v4` |
| `daily_item_rate` | Effective-dated unit rates (`QUANTITY`) or pack fees (`SESSION_PACK`) | `v3` (from `rate_history`) |
| `daily_item_override` | Per-date quantity overrides or `overrideStatus` (`ATTENDED`, `SKIP_PAID`, `INSTRUCTOR_OFF`) | `v3` (from `daily_milk_override`), extended in `v4` |
| `daily_item_settlement` | Settled billing cycles or settled Class Packs | `v3` (from `milk_cycle_settlement`) |
| `recurring_expense` | Recurring household bills & `ONE_TIME` expenses + `ACTIVE`/`PAUSED`/`STOPPED` status | `v2` |
| `recurring_expense_payment` | Per-occurrence payment records (`expenseId`, `dueDate`) | `v2` |
| `personal_due` | `OWED_TO_ME` and `I_OWE` entries with optional `reminderDate` & `isSettled` | `v2` |

Exported schemas live in `app/schemas/com.lifesorted.app.data.local.LifeSortedDatabase/{1,2,3,4}.json`.

---

## 4. Native OS-Level Gemini Integration (`androidx.appfunctions:1.0.0` — Android MCP)

LifeSorted exposes **23 typed on-device Android AppFunctions** via `BaseLifeSortedAppFunctionService` (`LifeSortedAppFunctionService`, protected by `android.permission.BIND_APP_FUNCTION_SERVICE` and `res/xml/app_metadata.xml`) so the **Google Gemini Android app** (once linked via **Google Connected Console → `Android MCP`**) can directly read and write LifeSorted records in the background without opening the app UI:

1. `addOneTimeExpense(title, amount, dateIso, isPaid, note)`
2. `addRecurringExpense(title, amount, frequency, startDateIso, isPaid, note)`
3. `markExpensePaid(titleQuery, isPaid)`
4. `changeRecurringExpenseStatus(titleQuery, status)`
5. `deleteExpense(titleQuery)`
6. `addDailyEssentialItem(name, unit, defaultDailyQuantity, ratePerUnit, startDateIso, billingCycleDay)`
7. `logDailyItemQuantity(quantity, itemName, dateIso)`
8. `skipDailyItemDates(itemName, startDateIso, endDateIso)`
9. `resetDailyItemDate(itemName, dateIso)`
10. `addDailyItemRateChange(newRatePerUnit, effectiveFromDateIso, itemName, note)`
11. `updateDailyItemDefaults(itemName, defaultDailyQuantity, billingCycleDay)`
12. `getDailyItemCycleSummary(itemName, cycleOffset, markSettled)`
13. `addPersonalDue(personName, amount, direction, note, reminderDateIso)`
14. `getPersonalDuesSummary()`
15. `settlePersonalDue(personNameQuery)`
16. `snoozePersonalDueReminder(personNameQuery, snoozeDays)`
17. `getExpectedExpenseForecast(monthOffset)`
18. `getHistoricalExpenseSummary(horizon, periodOffset)`
19. `getUpcomingBillsAndDues(daysAhead)`
20. `listConfiguredTrackers()`
21. `addClassSessionPack(name, packSize, packFee, schedulePreset, startDateIso)`
22. `logClassSessionStatus(className, status, dateIso)`
23. `getClassPackSummary(className, markSettled)`

### Local ADB Verification Commands (Android 16/17+)
```powershell
adb shell cmd app_function list-app-functions --package com.lifesorted.app

adb shell cmd app_function execute-app-function `
  --package com.lifesorted.app `
  --function "com.lifesorted.app.appfunctions.BaseLifeSortedAppFunctionService#addClassSessionPack" `
  --parameters '{"name":"Tuition","packSize":12,"packFee":2000.0,"schedulePreset":"MWF"}'
```
