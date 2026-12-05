# AeroDeck

[![AeroDeck CI](https://github.com/suhsero/AeroDeck/actions/workflows/ci.yml/badge.svg)](https://github.com/suhsero/AeroDeck/actions/workflows/ci.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.5.0-7F52FF?logo=kotlin&logoColor=white)
![Compose Multiplatform](https://img.shields.io/badge/Compose%20Multiplatform-1.13.0-4285F4)
![Ktor](https://img.shields.io/badge/Ktor-3.6.2-087CFA)
![License: MIT](https://img.shields.io/badge/License-MIT-34D399)

**AeroDeck** is an open-source, dual-role **wireless macro deck and real-time PC telemetry dashboard** built from scratch with **Kotlin Multiplatform (KMP)** and **Compose Multiplatform** for the **Kotlin Student Coding Competition (KotlinConf 2027)**.

A single KMP codebase runs on **Desktop JVM** (Windows, macOS, Linux) as an embedded WebSocket Host Server, as a secondary Desktop Client, in **Judge Split Mode**, and on **Android** as a tactile **Liquid Glass** wireless control surface.

> **Demo Video:** `[Demo Video Link Placeholder — Coming Soon]`

---

## 30-Second Judge Quick Start (No Phone Required)

```bash
git clone https://github.com/suhsero/AeroDeck.git
cd AeroDeck
./gradlew :composeApp:run
```

1. In the launch window, click **Judge Mode: Host + Preview Client**.
2. AeroDeck starts the embedded Ktor WebSocket Host Server on the left and automatically pairs a live Client Deck over `127.0.0.1` on the right.
3. Tap any Liquid Glass tile (or switch between **Developer**, **Media & Audio**, and **System** profiles, toggle **Dark Glass / Light Frosted**, or long-press any tile to edit) to see real-time execution logs, RTT sparkline updates, and CPU/RAM telemetry gauges.

*(No physical Android device? Both Desktop and Android also include an offline **Simulated Host Preview** mode.)*

---

## Architecture Overview

```mermaid
flowchart LR
    subgraph Client["Client Deck (Android & Desktop)"]
        UI["Liquid Glass UI (commonMain)"]
        SM["DeckStateMachine"]
        WSClient["DeckClientController (Ktor CIO WS)"]
        Tilt["TiltLightProvider (Sensor / Pointer)"]
        Haptics["HapticEngine (Vibrator / No-op)"]
        UI --> SM --> WSClient
        Tilt --> UI
        SM --> Haptics
    end

    subgraph LAN["Local Area Network"]
        UDP["UDP Broadcast :45678"]
        WSS["WebSocket /ws (DeckPacket JSON)"]
    end

    subgraph Host["Desktop Host Server (JVM)"]
        WSServer["HostServerEngine (Ktor CIO Server)"]
        Exec["ActionExecutor (Robot / Clipboard / Win32 Media)"]
        Telem["SystemTelemetryProvider (OperatingSystemMXBean)"]
        Repo["ProfileRepository (PlatformStorage JSON)"]
        WSServer --> Exec
        Telem --> WSServer
        WSServer --> Repo
    end

    Host -- "LanBeacon" --> UDP
    UDP -- "Auto-Discovery" --> Client
    WSClient <--> WSS <--> WSServer
```

---

## Highlights & Judging Pillars

### 1. Dual-Role Architecture & Effortless Judge Evaluation
- **Desktop Host Mode (JVM):** Launches an embedded Ktor CIO WebSocket server (`0.0.0.0:8765`), broadcasts a UDP LAN beacon on port `45678`, generates a 4-digit session PIN and scannable `aerodeck://connect?...` QR code (rendered on pure Compose `Canvas` via `QrCodeMatrix`), streams 1 Hz CPU/RAM telemetry, displays connected clients, and logs every executed macro with `ACK` status.
- **Client Deck Mode (Android & Desktop):** Auto-discovers hosts over UDP LAN broadcast or accepts manual `IP:port` + PIN / deep-link URI pairing, automatically reconnects with exponential backoff, and adapts its tile grid from 2 columns (narrow portrait phone) to 3–4 columns (landscape phone & desktop).
- **Judge Mode (Single-PC Loopback):** Launch **Judge Mode: Host + Preview Client** on Desktop to run the live Host Dashboard and an auto-connected Client Deck side-by-side over `127.0.0.1` with zero external hardware required.
- **Simulated Host Mode:** Available on both Android and Desktop so evaluators can test the Liquid Glass surfaces, animated telemetry gauges, RTT sparkline, tile editor, tilt lighting, and Android haptics completely offline.

### 2. Action & Macro Engine
Preloaded with three demo-ready profiles (**Developer**, **Media & Audio**, **System**), persisted as JSON and editable in-app:
- **Hotkeys:** `Ctrl+Shift+P`, `Ctrl+C`, `Ctrl+V`, `Alt+Tab`, `Win/Cmd+D`, etc.
- **Text & Code Snippets:** Writes UTF-8 snippets to the host clipboard and triggers native paste (`Ctrl+V` / `Cmd+V`) to avoid keyboard-layout issues.
- **Multi-Step Macros:** Ordered sequences combining snippets, delays (`10ms..10,000ms`), and keystrokes.
- **OS Media & Volume Controls:** Volume Up/Down, Mute, Play/Pause, Next/Previous Track via Win32 `keybd_event` on Windows, `osascript` on macOS, and `pactl`/`playerctl` on Linux.
- **Safe System Launchers & URLs:** `http://`/`https://` browser launch and an allowlisted host command catalog (`terminal`, `calculator`, `notepad`, `explorer`, `task_manager`) gated by a live security toggle on the Host Dashboard.
- **JSON Export / Import & Factory Reset:** Copy, validate, and import `profiles.json` bundles directly inside the app.

### 3. Modern "Liquid Glass" Aesthetic & Bidirectional Telemetry
- **Ambient Mesh Canvas:** Smoothly animated fluid gradient orbs reacting with subtle parallax to device tilt or cursor position.
- **Dark Glass & Light Frosted Themes:** Toggleable at any time across all screens.
- **Liquid Glass Tiles (`LiquidGlassTile`):** Multi-layered translucent fills, tilt/pointer-reactive refractive edge strokes, spring tactile press compression, touch liquid ripples, and a luminous **ACK border pulse** synced with round-trip latency (`ms`) and Android haptic pulses.
- **Live Telemetry Bar:** Animated `Canvas` CPU & RAM radial gauges plus a real-time WebSocket **RTT Sparkline**.

---

## Shared Kotlin Code Breakdown

Measured across `.kt` source files in the repository:

| Source Set | Files | Lines of Code | Share |
|---|---:|---:|---:|
| `composeApp/src/commonMain` (Shared UI, Domain, Network, Data, QR) | 24 | 6,040 | **82.3%** of prod code |
| `composeApp/src/desktopMain` (JVM Host & OS Integrations) | 8 | 890 | 12.1% |
| `composeApp/src/androidMain` (Sensors, Vibrator, MulticastLock) | 8 | 380 | 5.2% |
| `androidApp/src/main` (Thin Android Launcher Activity) | 1 | 32 | 0.4% |
| **Total Production Kotlin** | **41** | **7,342** | **100%** |
| `composeApp/src/commonTest` (Shared Unit Tests) | 4 | 343 | — |

*(Including `commonTest`, shared Kotlin in `commonMain` + `commonTest` accounts for **6,383 / 7,685 lines = 83.1%**.)*

---

## `expect` / `actual` Platform Boundaries

All `expect` declarations live in `composeApp/src/commonMain/kotlin/com/aerodeck/platform/PlatformContracts.kt`:

| `expect` Contract | `desktopMain` (`actual`) | `androidMain` (`actual`) |
|---|---|---|
| `PlatformStorage` | Native app-data dir (`%APPDATA%/AeroDeck`, `~/Library/Application Support/AeroDeck`, `~/.config/aerodeck`) | `context.filesDir/aerodeck` |
| `ActionExecutor` | `java.awt.Robot`, system clipboard paste, Windows Win32 `keybd_event` / `osascript` / `pactl`+`playerctl`, `Desktop.browse`, allowlisted `ProcessBuilder` | Safe local preview feedback stub |
| `SystemTelemetryProvider` | Real JVM/OS CPU & RAM via `com.sun.management.OperatingSystemMXBean` | Device RAM via `ActivityManager` + preview metrics |
| `HapticEngine` | No-op | `VibratorManager` / `Vibrator` (`VibrationEffect` tap, double-pulse ACK, error buzz) |
| `TiltLightProvider` | Normalized pointer hover vector (`LightVector`) | `SensorManager` (`TYPE_GRAVITY` / `TYPE_ACCELEROMETER`) low-pass filtered tilt vector |
| `LanDiscoveryService` | UDP `:45678` broadcast emitter & scanner | UDP `:45678` scanner with `WifiManager.MulticastLock` |
| `HostServerEngine` | Embedded Ktor CIO WebSocket server (`/ws`), PIN auth, 1 Hz telemetry, execution log | Desktop-only status stub |
| `PlatformInfo` | `NetworkInterface` IPv4 enumeration, hostname, clock | Android `Build` metadata, `NetworkInterface`, deep-link `pendingPairingUri` relay |

---

## Getting Started & Commands

### Prerequisites
- **JDK 17+** (tested with Temurin JDK 21)
- **Android SDK** (for building/installing `:androidApp`) with `sdk.dir` configured in `local.properties` or `ANDROID_HOME`

### Run Desktop App (Host / Client / Judge Mode)
```bash
./gradlew :composeApp:run
```
*(Windows PowerShell: `.\gradlew.bat :composeApp:run`)*

### Install & Run on Connected Android Device
```bash
./gradlew :composeApp:installDebug
```
*(Delegates cleanly to `:androidApp:installDebug`; requires USB Debugging enabled.)*

### Run Shared Unit Tests (`commonTest`)
```bash
./gradlew :composeApp:jvmTest
```

### Verify Kotlin Coding Conventions (`ktlint`)
```bash
./gradlew ktlintCheck
```

---

## Repository Structure

```text
AeroDeck/
├── .github/workflows/ci.yml        # GitHub Actions CI (jvmTest, ktlintCheck, Desktop compile)
├── androidApp/                     # Thin Android application launcher & manifest (AGP 9.x)
├── composeApp/
│   └── src/
│       ├── commonMain/kotlin/com/aerodeck/
│       │   ├── domain/             # Immutable models, DeckValidator, PairingUri, QrCodeMatrix
│       │   ├── network/            # DeckPacket protocol, Ktor WS client, DeckStateMachine
│       │   ├── data/               # FactoryPresets & ProfileRepository (JSON persistence)
│       │   ├── platform/           # expect declarations & KeyValueStorage contract
│       │   └── ui/                 # Liquid Glass theme, AmbientMesh, TelemetryBar, QrCodeCard, screens
│       ├── commonTest/             # Shared unit tests (serialization, validation, state machine, QR)
│       ├── desktopMain/            # Ktor CIO host server, AWT Robot, Win32 media, MXBean telemetry
│       └── androidMain/            # SensorManager tilt, Vibrator haptics, MulticastLock discovery
├── gradle/libs.versions.toml       # Centralized version catalog
├── LICENSE                         # MIT License
└── README.md
```

---

## License

AeroDeck is released under the [MIT License](LICENSE).
