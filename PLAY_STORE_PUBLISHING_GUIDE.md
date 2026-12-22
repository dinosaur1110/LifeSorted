# Google Play Store & Gemini Deployment Guide — `LifeSorted: Everyday Peace` (`v1.4.0`)

Everything required to publish **`LifeSorted: Everyday Peace`** on Google Play and connect its **23 native Android AppFunctions (Android MCP)** to the **Google Gemini app** is ready.

---

## 1. Ready-to-Upload Files on Your Machine

| Asset | Exact Local Path | Where to Upload in Play Console |
|---|---|---|
| **Signed App Bundle (`.aab`)** | `D:\Dev\LifeSorted\app\build\outputs\bundle\release\app-release.aab` | **Testing → Internal testing** (and Closed/Production) + **Connected Console** |
| **Shareable Signed APK (`.apk`)** | `D:\Dev\LifeSorted\playstore-assets\LifeSorted-v1.4.0.apk` | Direct ~2.1 MB APK for sharing via WhatsApp / Google Drive |
| **App Icon (`512 × 512` PNG)** | `D:\Dev\LifeSorted\playstore-assets\app-icon-512x512.png` | **Grow users → Store presence → Main store listing → App icon** |
| **Feature Graphic (`1024 × 500` PNG)** | `D:\Dev\LifeSorted\playstore-assets\feature-graphic-1024x500.png` | **Main store listing → Feature graphic** |
| **Privacy Policy (HTML)** | `D:\Dev\LifeSorted\docs\privacy-policy.html` | Host via GitHub Pages (`/docs`) → paste URL in **App content → Privacy policy** |
| **Upload Keystore Backup (`.jks`)** | `D:\Android\keystore\lifesorted-upload-key.jks` | Keep backed up safely (never commit to Git) |

---

## 2. Copy-Paste Store Listing Copy (`LifeSorted: Everyday Peace`)

### App Name *(26 / 30 characters)*
```text
LifeSorted: Everyday Peace
```

### Short Description *(79 / 80 characters)*
```text
Everyday peace of mind for household bills, classes, daily deliveries & dues.
```

### Full Description *(~2,350 / 4,000 characters)*
```text
Household life comes with dozens of moving parts — daily milk and coconut water deliveries, alternate-day tuition or skating classes, monthly utility bills, ad-hoc expenses, and money lent or borrowed between friends.

LifeSorted: Everyday Peace brings everything together in one calm, clutter-free, 100% offline home on your phone — so nothing slips through the cracks and your mind stays clear.

DESIGNED FOR PEACE OF MIND
• 100% Offline & Private: No sign-up, no bank linking, no ads, and zero cloud tracking. Every record stays privately on your device.
• Calm, Modular Interface: Keep only the tabs you actually use (Expenses, Dues, Daily & Classes) and hide the rest anytime in Settings.
• Serene Light & Dark Themes: Soft sage-neutral Material 3 design crafted for effortless daily check-ins.

EVERYTHING YOUR HOUSEHOLD NEEDS, SORTED

1. Calm Expense Dashboard
• See where your money goes across Monthly, Quarterly, Bi-Annual, or Yearly views with Paid vs Pending clarity.
• Keeps Personal Dues ("Owed to You" & "You Owe") in a separate Outstanding Balances card so loans or splits never distort your true household spending.

2. Class & Session Pack Tracker (Tuition, Skating, Music, Yoga & More)
• Built for real-world class packs where N classes = 1 fee (e.g., 12 classes on Mon · Wed · Fri, Sunday off).
• Clearly separates Attended classes (+1), Student Skip / Paid Leave (+1), and Instructor Off / Free Holiday (0 — automatically shifts pack completion forward), plus make-up classes on off-days.
• Share clean, 1-tap WhatsApp attendance & fee summaries with tutors or coaches.

3. Multi-Item Daily Essentials (Milk, Coconut Water, Water Jars, Tiffin & Custom)
• Exception-based tracking: set your default daily quantity once and only tap when you skip or change a day.
• Supports custom billing cycles (1st–31st, 8th–7th, etc.) and effective-dated rate changes that never alter past months.
• Instant rate-split breakdowns and WhatsApp-ready monthly settlement summaries.

4. Recurring Bills & One-Time Expenses
• Track repeating household bills (Monthly, Quarterly, Bi-Annually, Yearly) alongside one-time expenses (Petrol, Repairs, Medical, Groceries).
• Pause or Stop any recurring bill anytime without losing past payment history.

5. Personal Dues ("Owed to Me" & "I Owe")
• Track money lent or borrowed with optional follow-up reminder dates, snooze controls, and polite 1-tap WhatsApp nudges.

6. Ready for Android Gemini AppFunctions & Easy Data Cleanup
• Built with native Android AppFunctions for seamless OS-level assistant actions on supported Android devices.
• Granular Data Cleanup lets you clear test entries, old logs, or settled items anytime while keeping active trackers intact.
```

---

## 3. Step-by-Step Deployment Checklist

### Phase A — Fast Track (5 Minutes): Deploy to **Internal Testing** & Test Gemini Immediately
*(Internal Testing skips Google's review queue and the 14-day wait so your package goes live for your account right away!)*

1. **Create App in Play Console:**
   - Go to [play.google.com/console](https://play.google.com/console) → **Create app**.
   - App name: `LifeSorted: Everyday Peace` | App | Free → **Create app**.
2. **Add Yourself as an Internal Tester:**
   - Left menu → **Testing → Internal testing → Testers** tab.
   - Click **Create email list** → Name: `My Testers` → enter your phone's Gmail address (press **Enter**) → **Save changes** → check the list box and click **Save**.
3. **Publish `app-release.aab` to Internal Testing:**
   - Switch to **Releases** tab → **Create new release**.
   - Under *Play App Signing*, click **Choose signing key → Use Google-generated key**.
   - Upload `D:\Dev\LifeSorted\app\build\outputs\bundle\release\app-release.aab`.
   - Release notes: `v1.4.0 — Everyday Peace release with Class Packs, Daily Essentials, Expenses, Dues & Android AppFunctions`
   - Click **Next → Save and publish**.
4. **Join Internal Test on Your Phone:**
   - Back on **Internal testing → Testers**, click **Copy link** under *How testers join your test*.
   - Open that link on your Samsung phone, tap **Accept invite**, and install from Google Play *(note: uninstall the local ADB debug copy first since Play signs with Google's Play Signing key)*.
5. **Link to Gemini in Google Connected Console (`Android MCP`):**
   - Sign in to **Google Connected Console (Connected Apps Platform)** with the same Google account.
   - Click **Create app** → Name: `LifeSorted` → Connection type: **`Android MCP`**.
   - Link package **`com.lifesorted.app`** from Play Console, add your Gmail as preview tester, and select your `v1.4.0` bundle.
   - Open the **Google Gemini app** on your phone and say:
     - *"@LifeSorted add 2500 rupees for petrol today"*
     - *"@LifeSorted add Tuition class pack of 12 classes for 2000 rupees"*

---

### Phase B — Public Store Listing & Production Rollout
1. **Host Privacy Policy URL:**
   - Push repo to GitHub (`https://github.com/dinosaur1110/LifeSorted`) → GitHub **Settings → Pages → Branch `main` / `/docs`** → live URL: `https://dinosaur1110.github.io/LifeSorted/privacy-policy.html`.
2. **Complete `Monitor and improve → Policy and programs → App content`:**
   - **Privacy Policy:** Paste URL above.
   - **App Access:** *All functionality is available without special access.*
   - **Ads:** *No, my app does not contain ads.*
   - **Content Rating:** *Utility / Productivity / Finance* → answer **No** to all sensitive items.
   - **Target Audience:** **18 and over**.
   - **Data Safety:** *Does your app collect or share any required user data types?* → **No** (zero `INTERNET` permission, 100% offline).
   - **Advertising ID / Government App:** **No**.
   - **Financial Features:** Select **Budgeting and expense management** only (confirm no real-money transfers or loans).
3. **Complete `Grow users → Store presence → Main store listing`:**
   - Paste App Name, Short Description, and Full Description from Section 2 above.
   - Upload `app-icon-512x512.png`, `feature-graphic-1024x500.png`, and 4 phone screenshots (Dashboard, Class Pack Calendar, Expenses, Personal Dues).
4. **Promote Release:**
   - Personal accounts created after Nov 2023: Promote your Internal release to **Closed testing** with 12 family/friends testers for 14 days, then click **Apply for Production**.
