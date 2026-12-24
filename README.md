# Prism Workspace (from STG) — Release APKs

## Latest Release: `v2.2.0` (`versionCode = 4`)
- **File:** `PrismWorkspace-release.apk`
- **Size:** `1,800,585` bytes (1.8 MB)
- **Package:** `com.universalworkspace.app`
- **Min / Target / Compile SDK:** `26 / 35 / 36`
- **SHA-256:** `5d6453d7740bda23e5d65cacaf96896808d569ab4443df2f8cd2b1325aab6b5a`
- **Signing:** APK Signature Scheme v2 verified (local debug keystore fallback)

### What's New in `v2.2.0`
- **Optional Multi-Account Workspace (Normal Windows Untouched):** Existing Normal Windows keep their exact profile, cookies, browsing behavior, and controls.
- **Persistent Platform Account Registry (`platform_accounts`):** Unlimited isolated accounts per platform (`ChatGPT – Account 1/2/3`, `Claude – Account 1/2`, `Gemini – Account 1`, custom apps).
- **Fixed & Flexible Assignment Modes:** Assign an account permanently (`FIXED`) or switch between saved accounts anytime directly from the window header pill (`FLEX`) with per-`(window, account)` state snapshots.
- **Window Lock (`isLocked`):** Lock windows against accidental account switches, drag reordering, or deletion.
- **Safe Non-Destructive Room Migration (`MIGRATION_2_3`):** Strictly additive schema upgrade; closing a Multi-Account Window never logs out or deletes its underlying account.
