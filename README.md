# Finance Growth (v1.0.0)

**Finance Growth** is a lightweight, 100% offline, privacy-first Android personal finance and **Udhaar (Len-Den)** manager built with Kotlin, Jetpack Compose (Material 3), Room, and DataStore.

## Key Features
- **Bilingual (English & हिन्दी):** First-launch language onboarding, switchable anytime in Settings (About stays in English).
- **Home Dashboard:** `Today | This Month | All Time` Income & Expense toggle, 1-tap Eye (`👁`) privacy balance hide mode, custom Sources with 1-tap Source Passbook view, and live Monthly Budget alerts (80% & 100%).
- **Fast Entries:** Shows live source balances inside dropdowns, 1-tap recent title suggestions, and inline `+` sum support (e.g., `45+120+35`).
- **Dedicated Udhaar (Len-Den) Tab:** Separate accounting linked to your sources (with an optional toggle to skip balance changes for old/past Udhaar), person search, edit support, WhatsApp/Text reminder sharing, smart due-date alerts, 1-tap full or partial settlement, and Settled History.
- **Google Files-Style History & Reports:** Month-grouped headers with monthly totals, 4-way sorting (`Newest`, `Oldest`, `Highest ₹`, `Lowest ₹`), **Multi-Month**, **Single Day**, **Date Range (`From → To`)**, **Type**, and **Source** filters, Category Expense Breakdown, and PDF Report export.
- **Long-Press Multi-Select Delete:** Long-press any transaction or Udhaar to select multiple items, see their live total, and choose via checkbox whether to **also update source balances** or delete from the list only.
- **Built-In PIN & Fingerprint Lock:** Thumb-friendly bottom keypad, dynamic PIN dots, verify-on-tick (`✓`), old-PIN verification for changing or disabling lock, auto-lock on background, and optional Biometric unlock.
- **Privacy First:** Zero internet, zero ads, zero SMS or Storage permissions.

## Build Single APK via GitHub Actions
1. Push this repository to GitHub.
2. Open the **Actions** tab and wait for **Build Finance Growth APK** to finish.
3. Download **`FinanceGrowth-APK`** from the Artifacts section and install `app-debug.apk`.
