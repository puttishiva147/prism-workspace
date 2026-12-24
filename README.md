# Prism Workspace — from STG
### Universal Multi-Window Workspace for Android

A native Android (Kotlin + Jetpack Compose) multi-application window manager **from STG** that lets users operate **multiple web applications** and **multiple independent authenticated accounts** simultaneously inside **one** Android app — with **real Chromium-level session isolation**, **full-freedom drag/move/resize floating windows**, swipe switching, drag-to-reorder, and **simultaneous 2 / 3 / 4-pane interactive split-screen**.

> **Not a traditional browser.** No omnibox address bar or conventional tab strip.  
> **Not a chatbot.** Each window runs the actual web application in its own isolated session partition.

---

## Key Features

### 1. True Per-Window Session Isolation (Zero Cookie Sharing)
- Uses **AndroidX WebKit `1.16.0`** `ProfileStore` + `WebViewCompat.setProfile(webView, profileName)`.
- Every created window receives a unique, non-default Chromium profile identifier (`uw_win_<uuid>`).
- Each profile maintains its own isolated:
  - Cookie jar (`profile.cookieManager`)
  - DOM `localStorage` / `sessionStorage` / IndexedDB / CacheStorage / Service Workers (`profile.webStorage`)
  - Geolocation permissions (`profile.geolocationPermissions`)
  - HTTP disk cache partition
- **3 Claude windows = 3 completely separate Claude accounts.**  
- **2 ChatGPT windows = 2 completely separate ChatGPT accounts.**  
- **Duplicating a window** always allocates a brand-new `profileName` so the clone starts as an isolated session.
- **Two-phase safe deletion:** Deleting a window immediately wipes its profile data and removes it from Room, then queues the profile name in `pending_profile_deletions`. On the next cold app start (before any WebView initializes that profile), `ProfileStore.deleteProfile(name)` removes the Chromium directory cleanly (avoiding Chromium's `kInUse` `IllegalStateException`).
- **Honest fallback:** If a device's installed Android System WebView does not report `WebViewFeature.MULTI_PROFILE`, the app displays a clear update banner rather than silently falling back to a shared global cookie jar.
- **Live Isolation Self-Test:** Built into **Settings → Session Isolation Engine → Run Live Isolation Self-Test**, inspecting `WebViewFeature.MULTI_PROFILE`, non-default profile names, zero duplicate mappings, distinct `CookieManager` object identities per window, and `DELETE_BROWSING_DATA` support.

### 2. Simultaneous Multi-Window Split-Screen
All visible panes are **genuinely live, simultaneously interactive WebViews** (never static previews or screenshots):
- **Single Focus** (`1×1`)
- **2-Pane Vertical** (`Top / Bottom`)
- **2-Pane Horizontal** (`Left / Right`)
- **3-Pane Top Wide** (`Top Full + 2 Bottom`)
- **3-Pane Left Wide** (`Left Full + 2 Right`)
- **3-Pane Stacked** (`3 Rows`)
- **4-Pane Grid** (`2×2`)
- **Interactive draggable dividers** with safe clamping (`0.22`–`0.78`) and persistent ratios saved in DataStore.
- Per-pane controls: active focus indicator, isolation badge, back/reload, swap window, maximize/restore, mobile/desktop layout toggle, open in system browser, duplicate isolated, clear *only this window's* data.

### 3. Swipe-Based Navigation (Gesture Conflict Safe)
- **Indicator & Edge Swipe** *(default)*: Swipe the color-coded window strip or thin left/right screen edges to switch windows without interfering with scrolling, code blocks, or horizontal carousels inside web apps.
- **Full Horizontal Pager**: Smooth Compose `HorizontalPager` with warm adjacent pages (`beyondViewportPageCount = 1`).
- **Buttons Only**: For uninterrupted canvas/chart interactions.

### 4. Universal Application Directory
Preloaded AI & productivity workspaces (plus custom HTTPS apps):
- **AI Workspaces:** Claude, ChatGPT, Google Gemini, Perplexity, Grok, DeepSeek, Microsoft Copilot, Mistral Le Chat
- **Productivity:** Notion, GitHub, Linear, Slack Web, Figma, Wikipedia
- **Custom Apps:** Add **any** HTTPS website URL with custom name, category, and accent color. No arbitrary window or account limit is imposed in code.

### 5. Multi-Account Workspace & Flexible Window Assignment *(v2.2.0 — Optional & Separate)*
- **Normal Windows Stay 100% Untouched:** All existing Normal Windows preserve their original profile, browsing behavior, cookies, navigation, and controls.
- **Persistent Platform Account Registry (`platform_accounts`):** Maintain unlimited isolated accounts per platform (e.g., `ChatGPT – Account 1/2/3`, `Claude – Account 1/2`, `Gemini – Account 1`, custom apps), each backed by its own Chromium `ProfileStore` partition.
- **Two Creation Options:** In **Index** (`DirectoryScreen`), keep tapping **ADD** for a standard Normal Window, or tap **+ MULTI-ACCT** to open a separate Multi-Account Window (selecting a saved account or creating a new one inline).
- **Fixed vs. Flexible Assignment Modes:**
  - **Fixed Mode (`FIXED`):** Permanently binds a window to a specific account across restarts.
  - **Flexible Mode (`FLEX`):** Switch between saved accounts anytime directly from the window header pill or `Account Assignment` sheet with per-`(window, account)` state snapshots (`windowId__acct__accountId`).
- **Window Lock (`isLocked`):** Lock a window to prevent accidental account switching, drag reordering, or deletion.
- **Non-Destructive Room Migration (`MIGRATION_2_3`):** Strictly additive migration adding `platform_accounts` and defaulted columns (`isMultiAccountWindow = 0`, `assignedAccountId = NULL`). Deleting a Multi-Account Window never logs out or deletes the underlying saved account.

### 6. Persistent AI Windows & Home Screen Shortcuts *(v2.1.0)*
- **Never deletes signed-in windows on exit:** Closing Prism, pausing the app, or rebooting your phone never signs out accounts or deletes saved windows.
- **Automatic Home Screen shortcut cards:** Every created and signed-in AI account (e.g., `Claude – Account 1`, `ChatGPT – Account 2`, `Gemini – Account 1`) stays pinned on the **Home** screen with its status (`SIGNED IN`, `WARM`, `OPEN`, `SAVED`), isolated profile tag (`P·XXXXXX`), and last-active timestamp.
- **One-tap restoration:** Reopening Prism lands on **Home** by default (configurable in *System → Open Home Shortcuts on Launch*). Tapping any card restores that account's isolated window and session immediately.
- **Real Android launcher shortcuts:** Syncs dynamic app-icon shortcuts (`ShortcutManagerCompat`) and lets users pin individual account shortcut icons directly onto their phone's home screen with custom Anodized Instrument iconography.
- **Immediate cookie flushing:** Calls `profile.cookieManager.flush()` on page finish, window park, and `onPause()` so persistent auth cookies are committed to disk before Android kills the process.
- **Safe Park vs. Explicit Permanent Removal:** Closing a window defaults to **Save to Home (Keep Login)**; permanent deletion requires an explicit secondary confirmation dialog.
- **Non-destructive Room Migration (`MIGRATION_1_2`):** Existing `v1` / `v2.0.0` installations upgrade cleanly without wiping any saved windows or sessions.

### 6. Lifecycle, Memory & Restoration
- **Live `WebViewPool`:** Detaches and reparents live `WebView` instances across Single / Split / Maximize / Overview transitions with **no unnecessary reloads**.
- **Adaptive Memory Management:** Reads device RAM via `ActivityManager.MemoryInfo` and gracefully saves & sleeps least-recently-used *hidden* background windows under memory pressure (`onTrimMemory` or user-selected budget) while keeping their isolated login cookies intact on disk.
- **Atomic State Persistence:** Serializes compact WebView navigation state via `WebViewCompat.saveState()` (512 KB cap per window) into internal `filesDir/window_states/` with temp-file atomic rename.
- **Metadata & Settings:** Stored in Room v2 (`workspace_windows`, `custom_platforms`, `pending_profile_deletions`, `download_records`) and Jetpack DataStore Preferences.

### 7. Compatibility, Privacy & Security
- **File uploads:** Wired via `onShowFileChooser` + `ActivityResultContracts.StartActivityForResult`.
- **Authenticated downloads:** Uses `DownloadManager` with cookies read **exclusively** from the originating window's `profile.cookieManager.getCookie(url)`.
- **Same-profile popups (`window.open` / `target="_blank"`):** Opens a child dialog `WebView` bound to the **exact same `profileName`** as its opener.
- **Permissions:** Camera, Microphone, and Location requests show a native Android confirmation dialog; nothing is silently auto-granted.
- **SSL & HTTPS safety:** `usesCleartextTraffic="false"`, `MIXED_CONTENT_NEVER_ALLOW`, SSL errors strictly cancelled.
- **No cloud backup of sessions:** `android:allowBackup="false"` with explicit `backup_rules.xml` and `data_extraction_rules.xml` exclusions.
- **Zero telemetry / zero secret logging:** Never logs cookies, auth tokens, query strings, passwords, or conversation content.
- **Provider login restrictions:** Some providers (notably Google Sign-In) explicitly restrict authentication inside embedded WebViews (`disallowed_useragent`). Prism never spoofs credentials or bypasses provider protections. When detected, a clear native recovery card offers **Retry**, **Open in System Browser (Custom Tabs)**, or **Clear This Window's Data**.

---

## Project Structure

```
universal-workspace/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   ├── schemas/                             # Exported Room schemas (1.json, 2.json)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── res/
│       │   └── java/com/universalworkspace/app/
│       │       ├── PrismApplication.kt        # DI + startup deferred profile deletion
│       │       ├── MainActivity.kt            # Compose host, shortcut intents, responsive nav
│       │       ├── WorkspaceViewModel.kt      # State orchestration, cookie flush, shortcuts
│       │       ├── data/
│       │       │   ├── Models.kt              # Domain models, LayoutMath, UrlUtils, FreeformBounds
│       │       │   ├── PlatformCatalog.kt     # Built-in AI & productivity web apps
│       │       │   ├── WorkspaceDatabase.kt   # Room v2 + MIGRATION_1_2
│       │       │   ├── AppPreferencesRepository.kt # DataStore settings & layout state
│       │       │   └── WorkspaceRepository.kt # CRUD, park/restore, isolated duplication
│       │       ├── session/
│       │       │   ├── ProfileManager.kt      # AndroidX WebKit ProfileStore, flush & audit
│       │       │   └── WindowStateStore.kt    # Atomic internal state snapshots
│       │       ├── shortcuts/
│       │       │   └── LauncherShortcutHelper.kt # Dynamic & pinned Android home shortcuts
│       │       ├── webview/
│       │       │   ├── WebViewPool.kt         # LRU live WebView pool & onTrimMemory handler
│       │       │   └── WorkspaceWebClients.kt # WebViewClient & WebChromeClient
│       │       └── ui/
│       │           ├── theme/Theme.kt         # Anodized Instrument (Obsidian + Vermilion)
│       │           ├── components/
│       │           │   ├── PlatformLogo.kt    # Optical-prism mark, STG badge, platform tiles
│       │           │   ├── CommonComponents.kt
│       │           │   └── WebWindowPane.kt
│       │           └── screens/
│       │               ├── HomeShortcutsScreen.kt # Persistent AI account shortcuts grid
│       │               ├── WorkspaceScreen.kt
│       │               ├── FreeformWorkspaceView.kt
│       │               ├── WindowManagerScreen.kt
│       │               ├── DirectoryScreen.kt
│       │               └── SettingsScreen.kt
│       └── test/
│           └── java/com/universalworkspace/app/
│               └── WorkspaceUnitTests.kt      # Unit tests for isolation, URL safety, math, shortcuts
├── gradle/libs.versions.toml
├── build.gradle.kts
└── settings.gradle.kts
```

---

## Build & Setup

### Requirements
- Android Studio (2025.x / 2026.x) or JDK 17+
- Android SDK `compileSdk 36`, `minSdk 26`, `targetSdk 35`
- Device with updated **Android System WebView** (supporting `MULTI_PROFILE`, Chromium 122+ recommended)

### Build Commands
```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Build release APK (uses keystore.properties if present, else local debug keystore fallback)
./gradlew assembleRelease
```

### Production Release Signing
Create `keystore.properties` in the project root (never commit to Git):
```properties
storeFile=/path/to/your-release-key.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=YOUR_KEY_ALIAS
keyPassword=YOUR_KEY_PASSWORD
```

---

## Known Limitations & Honest Notes
1. **Google / SSO Embedded Login Restrictions:** Google OAuth enforces `disallowed_useragent` in embedded WebViews. Email/password or email magic-link logins work directly inside isolated profiles; for SSO flows that reject WebView, Prism provides a legitimate Custom Tabs fallback rather than attempting to bypass provider security checks.
2. **Process-level Profile Deletion Timing:** Chromium prevents deleting a profile while its `AwBrowserContext` is active in the current process (`kInUse`). Prism immediately wipes cookies/storage on close and finishes removing the Chromium profile directory on the next cold launch before any WebView initializes.
3. **Device RAM Constraints:** Each live isolated Chromium WebView consumes memory. While no arbitrary app-level window limit is enforced, the adaptive `WebViewPool` suspends oldest *hidden* windows under memory pressure so foreground windows remain responsive.
4. **Hardware Device Acceptance Testing (Tests A–H):** Full live-account authentication tests against Claude, ChatGPT, and Gemini, plus physical-device testing (Test H), must be executed on an Android phone with real user accounts and current Android System WebView.

---

## Acceptance Test Checklist
- [ ] **Test A:** Create 3 Claude windows, log into 3 distinct accounts (or verify distinct profile IDs via *Run Live Isolation Self-Test* & distinct cookies on test origins).
- [ ] **Test B:** Create 2 ChatGPT windows and verify separate authenticated sessions.
- [ ] **Test C:** Open Claude, ChatGPT, and Gemini simultaneously in `3-Pane Top Wide` or `3-Pane Stacked`.
- [ ] **Test D:** Scroll and type independently inside all 3 visible split-screen panes simultaneously.
- [ ] **Test E:** Switch between windows via indicator strip / edge swipe / pager without page reloads.
- [ ] **Test F:** Force-close and reopen the app; confirm windows, layout ratios, and supported persistent sessions restore.
- [ ] **Test G:** Use *Settings → Individual Session Data → Clear* on one account and confirm remaining accounts stay logged in.
- [ ] **Test H:** Install and verify on a physical Android device running current Android System WebView.
