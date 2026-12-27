# Car Presence Detection — Kotlin Multiplatform (`com.baishakhee.carvision`)

Native Kotlin / Compose Multiplatform rewrite of the local drive-thru/vehicle presence and dwell time monitor. Built entirely with Kotlin, Jetpack Compose, Kotlin Coroutines, LiteRT (TensorFlow Lite), SQLite, and JNA/Media Foundation/CameraX. **No Flutter engine, Dart runtime, Flutter camera plugin, or cloud servers are used.**

---

## 📋 Table of Contents
1. [Architecture & Targets](#-architecture--targets)
2. [Package Name & Identifiers](#-package-name--identifiers)
3. [Monitoring Slots (Vehicle 1–4)](#-monitoring-slots-vehicle-14)
4. [Prerequisites & Environment Setup](#-prerequisites--environment-setup)
5. [Android Instructions](#-android-instructions)
6. [Windows Desktop Instructions (Build, Run & MSI)](#-windows-desktop-instructions-build-run--msi)
7. [Responsive UI Layout Tiers & Screens](#-responsive-ui-layout-tiers--screens)
8. [📸 UI Previews & Screenshots Gallery](#-ui-previews--screenshots-gallery)
9. [Workflow & Features](#-workflow--features)
10. [Test Status & Validation Results](#-test-status--validation-results)
11. [Source Layout](#-source-layout)

---

## 📱 Architecture & Targets

- **Android (API 24+)**: Supports phone, tablet, and Android TV/box devices. Uses **CameraX** for system-exposed cameras and a direct **USB Host / libuvc native bridge** for UVC USB webcams. Targets `arm64-v8a`, `armeabi-v7a`, and `x86_64`.
- **Windows x64 (Desktop / Laptop)**: Uses **Media Foundation** video devices (built-in webcams and USB UVC cameras) via JNA and a native C++ runtime (`carvision_camera.dll`).
- **Adaptive UI**: Automatically adapts to narrow mobile screens, tablets, and wide desktop windows with an expanded navy sidebar, KPI summary cards, live camera preview with bounding boxes, ROI editor, and local dwell history.

---

## 🏷️ Package Name & Identifiers

- **Application ID / Namespace**: `com.baishakhee.carvision`
- **Compose Resources Package**: `com.baishakhee.carvision.resources`
- **Desktop Main Class**: `com.baishakhee.carvision.DesktopMainKt`
- **Database Schema**: SQLite (`pitstop_kmp.sqlite` / `pitstop.sqlite`) storing monitor settings and visit logs.

---

## 🚗 Monitoring Slots (Vehicle 1–4)

The application monitors four distinct monitoring slots: **Vehicle 1**, **Vehicle 2**, **Vehicle 3**, and **Vehicle 4** (previously referred to as Pitstops 1–4). 
- Only the **currently selected vehicle slot** receives live detections and dwell tracking.
- Existing database records and exported CSV files remain fully compatible, using the `Vehicle` column header and numbering. A "Vehicle" here names a selected monitoring slot/zone, not a persistent vehicle identity or license plate.

---

## ⚙️ Prerequisites & Environment Setup

- **Android Studio** with Kotlin Multiplatform support.
- **JDK 17** (x64).
- **Android SDK 35**, **Android NDK 26.3.11579264**, and **SDK CMake 3.22.1** (installable via Android Studio SDK Manager).
- **Visual Studio 2022** (for Windows desktop development) with workloads:
  - *Desktop development with C++*
  - *Windows SDK*
  - *CMake* (must be available in PATH or run via Visual Studio Developer PowerShell).

---

## 🤖 Android Instructions

1. Connect your Android device or start an emulator with Developer Options and USB debugging enabled.
2. Open the project root in Android Studio and let Gradle sync.
3. Build and install the debug APK:
   ```powershell
   .\gradlew.bat :composeApp:assembleDebug
   .\gradlew.bat :composeApp:installDebug
   ```
4. Grant camera and USB OTG permissions when prompted on the device.

---

## 🪟 Windows Desktop Instructions (Build, Run & MSI)

Windows live capture requires the native camera DLL (`carvision_camera.dll`), which is built from source using CMake and MSVC.

### 1. Build the Native Windows Camera DLL
Open a **Visual Studio Developer PowerShell** (with CMake and MSVC on PATH) at the project root and run:
```powershell
powershell -ExecutionPolicy Bypass -File .\build-windows-native.ps1
```
*This compiles the UVC/Media Foundation C++ backend and outputs `native/runtime/windows-x64/carvision_camera.dll`.*

### 2. Run the Desktop App
```powershell
.\gradlew.bat -PdesktopOnly :composeApp:run
```

### 3. Package Windows MSI Installer
```powershell
.\gradlew.bat -PdesktopOnly :composeApp:packageMsi
```

---

## 🖥️ Responsive UI Layout Tiers & Screens

The shared Compose UI is structured around an adaptive layout:
- **Desktop (1100 dp and wider):** Expanded navy sidebar, four KPI cards, two-column live monitor and status, compact vehicle grid and dwell table. Opens maximized on Windows but is fully resizable.
- **Tablet (660–1099 dp):** Compact top bar, four summary cards, large feed, inline status/start-stop controls, vehicle tiles, and bottom navigation.
- **Mobile (below 660 dp):** Top menu, Live/Vehicles switcher, camera controls, compact active status and timer, other vehicles, and a fixed five-item bottom navigation. Content scrolls smoothly on small screens.

### All Six Screens:
1. **Dashboard**: Overview cards, live preview, and recent activity.
2. **Live Monitor**: Expanded live camera stream, ROI overlay, and connection controls.
3. **Vehicles**: Slot selector (Vehicle 1–4) and active status.
4. **Dwell History**: Search, vehicle + status filters, pagination, and completed-session CSV export.
5. **Reports**: Real local session counts and analytics by vehicle slot.
6. **Settings**: Confidence threshold, entry/clear delays, camera rotation, and visual Region of Interest (ROI) editor.

---

## 📸 UI Previews & Screenshots Gallery

Here are actual rendered Compose previews across devices and screens:

### 🖥️ Desktop & Tablet Layouts
<details>
<summary><b>View Desktop & Tablet Screenshots (Click to expand)</b></summary>

| Desktop Dashboard (1440×1000) | Tablet Dashboard (800×1200) |
| :---: | :---: |
| ![Desktop Dashboard](docs/previews/desktop.png) | ![Tablet Dashboard](docs/previews/tablet.png) |

</details>

---

### 📱 Mobile & Standby Layouts
<details>
<summary><b>View Mobile & Standby Screenshots (Click to expand)</b></summary>

| Mobile View (390×844) | Small Mobile View (320×720) | Mobile Standby |
| :---: | :---: | :---: |
| ![Mobile View](docs/previews/mobile.png) | ![Small Mobile View](docs/previews/small-mobile.png) | ![Mobile Standby](docs/previews/mobile-standby.png) |

</details>

---

### 🎛️ Feature Screens (Live, Vehicles, History, Reports, Settings)
<details>
<summary><b>View Feature Screen Screenshots (Click to expand)</b></summary>

| Live Monitor | Vehicles Selection | Dwell History |
| :---: | :---: | :---: |
| ![Live Monitor](docs/previews/live.png) | ![Vehicles](docs/previews/pitstops.png) | ![History](docs/previews/history.png) |

| Reports Analytics | Settings & ROI Editor |
| :---: | :---: |
| ![Reports](docs/previews/reports.png) | ![Settings](docs/previews/settings.png) |

</details>

---

## 🔄 Workflow & Features

1. **Camera Discovery**: Attach your camera before launching. Click refresh to list available system and USB UVC cameras.
2. **Vehicle Selection**: Choose between **Vehicle 1**, **Vehicle 2**, **Vehicle 3**, or **Vehicle 4**.
3. **Region of Interest (ROI)**: Adjust normalization bounds (left, right, top, bottom) in Settings.
4. **AI Detection**: Local SSD MobileNet/COCO LiteRT model runs at 300×300 RGB UINT8 with 2 CPU threads. Detects cars, motorcycles, buses, and trucks (default 45% confidence threshold).
5. **Dwell State Machine**: 
   - 2 seconds of continuous presence confirms arrival and starts session timing.
   - 2 seconds of continuous absence confirms departure and completes the session.
   - Interruption handling: switching vehicle slots, changing settings, or disconnects cleanly finish or suspend sessions without fabricating departures.
6. **Export**: Export completed sessions to CSV format with dwell durations.

---

## ✅ Test Status & Validation Results

To run the desktop test suite (validating domain state machines, SQLite round-trips, UI headless Compose rendering, and LiteRT model inference):
```powershell
.\gradlew.bat -PdesktopOnly :composeApp:desktopTest
```

### Validation Log:
- **PASS**: Kotlin/JVM smoke test of the shared domain source using Kotlin compiler 2.2.21 — two-second entry and exit confirmation, selected Vehicle 1–4 attribution, dwell duration excluding clear delay, interrupted sessions, packed RGB conversion, rotation, and region membership.
- **PASS**: Compiled shared MVVM, JNI/JNA bridge declarations, settings codec, and desktop adapters with Kotlin/JVM. Actual bundled SSD MobileNet model via LiteRT C API detected a car in test references; blank frames do not trigger vehicle presence.
- **PASS**: Real SQLite JDBC read/write round-trip test for selected vehicle slot, storing and retrieving completed dwell records.
- **PASS**: Compiled shared UI, MVVM, and domain code with Kotlin 2.2.21 / Compose compiler against Compose 1.9.1 / Material3 1.9.0, using desktop Skia bitmap adapters.
- **PASS**: Off-screen headless Compose rendering verified at 1440×1000, 800×1200, 390×844, and 320×720, plus mobile standby state.
- **PASS**: ComposeScene pointer navigation tested successfully across Dashboard, Live Monitor, Vehicles, History, Reports, and Settings.
- **PASS**: Native Windows camera DLL (`carvision_camera.dll`) build script successfully executed with MSVC 2022 and CMake.

---

## 📂 Source Layout

- `composeApp/src/commonMain`: Compose UI, shared state machine, MVVM controller (`PitstopViewModel`), domain models, and detector interfaces.
- `composeApp/src/androidMain`: Android Activity (`MainActivity`), CameraX, USB host receiver, LiteRT Java interpreter, Android SQLite, and storage-access framework.
- `composeApp/src/desktopMain`: Windows camera gateway, JNA bindings, SQLite JDBC, and file chooser.
- `composeApp/src/jvmSharedMain`: Shared JNA native bridges, settings codec (`SettingsCodec`), and database schema definitions.
- `native/uvc`: Licensed native camera C/C++ implementation.
- `native/runtime`: Bundled LiteRT CPU runtime and compiled Windows native camera DLL.
