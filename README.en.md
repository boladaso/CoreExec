<div align="center">

# `>_` CoreExec

**Android Shell Script Manager featuring Root, built-in local Wireless ADB (LADB), Shizuku, boot automation, and real-time execution logs.**

<p>
  <a href="README.md">🇧🇷 Português</a> &nbsp;|&nbsp; 🇺🇸 <strong>English</strong>
</p>

<p>
  <img src="https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Android-7.0%2B%20(API%2024--36)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android" />
  <img src="https://img.shields.io/badge/Modes-Root%20%7C%20LADB%20%7C%20Shizuku-10B981?style=for-the-badge" alt="Execution Modes" />
  <img src="https://img.shields.io/badge/Version-1.0-0F172A?style=for-the-badge" alt="Version 1.0" />
</p>

</div>

---

## About the Project

**CoreExec** is a native Android application built with **Kotlin + Jetpack Compose (Material 3)** featuring a dark cyber-terminal UI, designed to create, organize, auto-run on boot, and execute shell scripts directly on-device — **with or without root**.

It integrates multiple execution engines (Root via `libsu`, **built-in local Wireless ADB / LADB**, Shizuku, and standard `ProcessBuilder`), supporting everything from quick diagnostics to advanced system tweaks (`wm size`, `wm density`, cache cleanup, system properties, and scripts).

---

## Screenshots

| Home Screen | LADB Pairing (Wireless ADB) | Execution Console |
| :---: | :---: | :---: |
| <img src="docs/screenshots/home.png" width="260" alt="CoreExec Home Screen" /> | <img src="docs/screenshots/ladb_connect.png" width="260" alt="LADB Connect Dialog" /> | <img src="docs/screenshots/console_logs.png" width="260" alt="Execution Console Logs" /> |

> *Note: The images above are illustrative UI mockups modeled closely after the app's Jetpack Compose screens and color palette (`docs/screenshots/`). They can be swapped for live device captures at any time.*

---

## Key Features

- **Multi-engine execution:**
  - **Root (`UID 0`)** powered by [`libsu`](https://github.com/topjohnwu/libsu) with `FLAG_MOUNT_MASTER`, configurable timeout, and Base64-encoded temporary script execution in `/data/local/tmp/` (preserving `$0`, heredocs, and shell functions).
  - **Built-in local LADB / Wireless ADB (`UID 2000`)** — no PC or companion app required — using bundled `libadb.so` binaries (`arm64-v8a` & `armeabi-v7a`) paired with [`dadb`](https://github.com/mobile-dev-inc/dadb).
  - **Shizuku (`UID 2000`)** support when the Shizuku service is running and granted permission.
  - **Standard User** fallback via `ProcessBuilder("sh", "-c", ...)` for unprivileged scripts.
- **Android 11+ friendly pairing UX:**
  - Enter **pairing port & 6-digit code directly from the notification shade** (`RemoteInput`), avoiding dismissal of the *Wireless Debugging* dialog when switching apps.
  - Native **Picture-in-Picture (PiP)**, **Split-Screen**, and **Floating Window** support with a compact scrollable pairing dialog.
  - Optional **1-tap Root TCP 5555 activation** for rooted devices.
- **Boot Automation:** `BootReceiver` automatically runs scripts marked for startup on `BOOT_COMPLETED` / `QUICKBOOT_POWERON`.
- **Real-time Console Logs:** view `STDOUT`, `STDERR`, exit code, log filters, execution time in milliseconds, plus copy and re-run controls.
- **Organization & Built-in Templates:**
  - Local persistence with **Room**, instant search, and filter chips (`All`, `Root`, `Boot`).
  - Default example scripts seeded on first launch (*System Info*, *Connectivity Test*, *Cache Cleanup (Root)*, and *Boot Log*).
  - Quick editor templates (*Nubia SM8750 Thermal & Perf*, *Stretched Screen MC5*, *Reset Resolution*, *Ping DNS*, and *Hardware Info*).

---

## Usage

### Root Mode
1. Grant superuser access (Magisk, KernelSU, or ReSukiSU) when prompted.
2. The **`ROOT`** status badge will appear in the top bar.
3. Create or pick a script marked as **Root** and tap **Execute**.

### Non-Root Mode (LADB / Wireless Debugging)
1. Tap the Wi-Fi status badge (`WI-FI OFF`) in the top bar.
2. Tap **Open Dev Options** and enable **Wireless Debugging**.
3. To type the pairing code without closing the Settings dialog, use:
   - **Notification:** tap *Notification* inside CoreExec and reply directly from the notification shade.
   - **Split-Screen / Floating Window / PiP:** keep Settings and CoreExec visible side-by-side.
4. Enter **Pairing Port**, **6-digit Code**, and **Main Connection Port**, then tap **PAIR & ACTIVATE VIA LADB**.
5. Once connected, the badge switches to **`LADB ON` (`UID 2000`)**.

---

## Architecture & Project Structure

Follows **MVVM** with reactive UI state via `StateFlow` and local persistence powered by **Room**:

```text
app/src/main/
├── jniLibs/
│   ├── arm64-v8a/libadb.so              # Native ADB binary for local pairing/connection
│   └── armeabi-v7a/libadb.so
└── java/com/example/
    ├── CoreExecApplication.kt           # App initialization & local container
    ├── MainActivity.kt                  # Edge-to-edge UI, theme, and Picture-in-Picture support
    ├── data/
    │   ├── local/                       # Room: AppDatabase, ScriptDao, ScriptEntity
    │   └── repository/                  # ScriptRepository
    ├── execution/
    │   ├── ExecutionResult.kt           # Execution result model (stdout, stderr, exitCode, time)
    │   ├── LadbConnector.kt             # Local pairing/connect & shell via libadb.so + dadb
    │   ├── ShellExecutor.kt             # Routing: Root (libsu) / LADB / Shizuku / User
    │   └── ShizukuExecutor.kt           # Shizuku service integration
    ├── receiver/
    │   ├── BootReceiver.kt              # Automatic boot-time script execution
    │   ├── PairingNotificationHelper.kt # RemoteInput notification for Wi-Fi ADB pairing
    │   └── PairingNotificationReceiver.kt
    └── ui/
        ├── CoreExecViewModel.kt         # UI state, filtering, execution, and logs
        ├── screens/HomeScreen.kt        # Main list, search, filters, and status badges
        ├── components/                  # ScriptCard, ScriptEditorDialog, WirelessAdbDialog,
        │                                # ExecutionLogsSheet, and AboutDialog
        └── theme/                       # Cyber-terminal palette (Color.kt, Theme.kt, Type.kt)
```

---

## Tech Stack & Dependencies

| Category | Technology / Library | Version |
| :--- | :--- | :--- |
| Language | Kotlin | `2.2.10` |
| UI & Design | Jetpack Compose (BOM) + Material 3 | `2024.09.00` |
| Architecture | MVVM + Lifecycle + StateFlow | `2.8.7` |
| Local DB | Room + KSP | `2.7.0` / `2.3.5` |
| Concurrency | Kotlin Coroutines | `1.10.2` |
| Root Shell | `com.github.topjohnwu.libsu:core` | `5.2.2` |
| Local ADB | `dev.mobile:dadb` + `libadb.so` (LADB) | `1.2.6` |
| Shizuku | `dev.rikka.shizuku:api` & `provider` | `13.1.5` |
| Build Tooling | Android Gradle Plugin / Java | `9.1.1` / `11` |

**App Specs:** `minSdk 24` (Android 7.0) · `targetSdk 36` · `compileSdk 36.1` · `applicationId`: `com.aistudio.coreexec.rxmty`

**Declared Permissions:**
- `RECEIVE_BOOT_COMPLETED` — runs scripts flagged for execution at device startup.
- `POST_NOTIFICATIONS` — displays the interactive pairing notification for Wireless ADB.
- `SYSTEM_ALERT_WINDOW` — supports floating-window pairing workflows.

---

## Building from Source

```bash
# 1. Clone the repository
git clone https://github.com/<your-username>/<your-repo>.git
cd <your-repo>

# 2. Build the debug APK with Gradle
./gradlew assembleDebug
```

The APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.
You can also open the project directly in **Android Studio** (with JDK 11+ and Android SDK 36 installed).

> **Note on native libraries:** `app/build.gradle.kts` enables `jniLibs { useLegacyPackaging = true }` so `libadb.so` is extracted at install time and can be executed locally by `LadbConnector`.

---

## Safety Disclaimer

Scripts executed under **Root (`UID 0`)** or **ADB (`UID 2000`)** can modify sensitive system settings (resolution, DPI, services, and kernel parameters). **Always review any script before running it** — especially when enabling automatic execution on boot.

---

## Credits & Acknowledgments

- [`tytydraco/LADB`](https://github.com/tytydraco/LADB) — reference and `libadb.so` native binary for local ADB pairing.
- [`topjohnwu/libsu`](https://github.com/topjohnwu/libsu) — root shell execution library.
- [`mobile-dev-inc/dadb`](https://github.com/mobile-dev-inc/dadb) — Kotlin/JVM ADB client library.
- [`RikkaApps/Shizuku`](https://github.com/RikkaApps/Shizuku) — non-root privileged shell API.

---

<div align="center">
  Developed by <strong>Azeitão</strong> · v1.0
</div>
