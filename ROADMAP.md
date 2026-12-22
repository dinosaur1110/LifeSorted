# LifeSorted — Product Roadmap (v1.3+)

Planned post-launch features, designed to build cleanly on top of the `v1.2` Room database via non-destructive SQL migrations (`MIGRATION_2_3`, etc.).

*(Note: **One-Time / Ad-Hoc Expenses** shipped in `v1.2.0`!)*

---

## 1. Multiple Daily Essential Items (`v1.3`)
- **Goal:** Track more than one daily delivery side-by-side (e.g., **Milk** + **Coconut Water** + **Water Jars** + **Tiffin**), each with its own start date, unit (`kg`, `L`, `pc`, `jar`), default daily quantity, billing cycle (`1st–31st` or `8th–7th`), and effective-dated rate history.
- **Design Plan:**
  - Top item switcher pill bar inside the **Daily** tab (`[ Milk ] [ Coconut Water ] [ + Add Item ]`).
  - Migration `v2 → v3`: promote `milk_config`, `rate_history`, `daily_milk_override`, and `milk_cycle_settlement` to carry `itemId` (`DEFAULT 1` for the user's existing item so 100% of `v1.1` history migrates seamlessly).

## 3. Gemini Voice & Chat Assistant + Android 16 `AppFunctions` (`v1.3`)
- **Goal:** Natural-language queries & 1-sentence logging across all modules.
- **Planned Intents (17+):**
  - *Forecast & Analytics:* `"What is my expected expense this month?"`, `"What was my expense last quarter / this year?"`
  - *Daily Essentials:* `"Add 1.5 kg milk today"`, `"Skip coconut water tomorrow"`, `"Milk price is ₹80 from tomorrow"`
  - *Bills & One-Time Expenses:* `"Add recurring mobile bill ₹1,500 monthly starting today"`, `"Log one-time AC service ₹1,200 today"`
  - *Personal Dues:* `"Rahul owes me ₹2,500 for dinner, remind me Friday"`, `"Mark Aman's due settled"`
- **Architecture:** Shared `LifeSortedToolExecutor` powering In-App Voice/Chat (BYO Gemini API key + offline intent parser fallback) and Android 16 system `@AppFunction` integration.

## 4. Home-Screen Widgets & Staff Attendance (`v1.4+`)
- **Jetpack Glance Widgets:** 1-tap *"Skip Tomorrow's Delivery"* & *"This Month's Expense"* home-screen widgets.
- **House Help / Staff Module:** Attendance calendar, advance/leave deductions, and monthly salary settlement summary.
