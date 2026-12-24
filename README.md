# Prism Workspace (from STG) — Release APKs

## Latest Release: `v2.1.0` (`versionCode = 3`)
- **File:** `PrismWorkspace-release.apk`
- **Size:** `1,767,817` bytes (1.7 MB)
- **Package:** `com.universalworkspace.app`
- **Min / Target / Compile SDK:** `26 / 35 / 36`
- **SHA-256:** `b31a8fc8d4e13b0482ccf0704c1b34c60e7918a07ac7ed0589bd923305a25041`
- **Signing:** APK Signature Scheme v2 verified (local debug keystore fallback)

### What's New in `v2.1.0`
- **Persistent AI Windows:** Closing Prism never deletes windows, signs out accounts, or wipes cookies.
- **In-App Home Shortcuts Screen:** Dedicated Anodized Instrument card grid showing every saved AI account (`SIGNED IN` / `WARM` / `OPEN` / `SAVED`), isolated profile tag, and one-tap restore.
- **Real Android Launcher Shortcuts:** Dynamic app-icon shortcuts + one-tap **Pin to Phone Home** with custom obsidian/vermilion icons.
- **Immediate Cookie Flushing:** Per-profile `cookieManager.flush()` on page finish, window park, and `onPause()`.
- **Non-Destructive Room Migration (`MIGRATION_1_2`):** Existing `v1`/`v2.0.0` installations upgrade cleanly with zero data loss.
- **Safe Park vs. Explicit Permanent Removal:** Closing defaults to **Save to Home (Keep Login)**.
