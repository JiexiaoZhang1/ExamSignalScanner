# ExamSignalScanner

[中文](README.md) | [English](README_EN.md)

[![Android CI](https://github.com/JiexiaoZhang1/ExamSignalScanner/actions/workflows/android.yml/badge.svg)](https://github.com/JiexiaoZhang1/ExamSignalScanner/actions/workflows/android.yml)
![Android 9+](https://img.shields.io/badge/Android-9%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2.21-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)
![Offline](https://img.shields.io/badge/data-local--only-0F766E)

ExamSignalScanner is an Android demo for inspecting nearby wireless signals in exam rooms. An inspector creates a room record, runs a timed Wi-Fi and Bluetooth Low Energy (BLE) scan, and stores each signal's name, address, RSSI statistics, frequency band, sample count, and advertisement summary. The current scan is compared only with the previous completed scan for the same room. Newly observed, missing, substantially stronger, possible personal-hotspot, and potentially relevant BLE signals are highlighted for manual review. A target from the latest scan can also be tracked to observe whether its signal is becoming stronger or weaker while the inspector moves.

> [!IMPORTANT]
> This project is an inspection aid, not an automatic cheating detector. A device name, MAC address, or RSSI value cannot establish misuse, ownership, or physical distance. Android scan limits, randomized addresses, walls, people, antenna orientation, and radio interference can all change the result. Every highlighted item requires human review and appropriate local authorization.

## Live Demo

The animation and screenshots below were captured from the real APK running on an Android 16 (API 36) emulator. They are not static mockups.

<p align="center">
  <img src="docs/assets/demo.gif" width="360" alt="ExamSignalScanner demo">
</p>

Full recording: [MP4 demo](docs/assets/demo.mp4)

<table>
  <tr>
    <td align="center"><img src="docs/assets/screenshots/home.png" width="250" alt="Home screen"><br><sub>Environment checks and room entry</sub></td>
    <td align="center"><img src="docs/assets/screenshots/scanning.png" width="250" alt="Active inspection"><br><sub>Timed inspection window</sub></td>
    <td align="center"><img src="docs/assets/screenshots/result-details.png" width="250" alt="Signal details"><br><sub>Detailed fields and review flags</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/assets/screenshots/finder-targets.png" width="250" alt="Finder targets"><br><sub>Target selection from the latest scan</sub></td>
    <td align="center"><img src="docs/assets/screenshots/signal-tracking.png" width="250" alt="Signal tracking"><br><sub>RSSI percentage and trend chart</sub></td>
    <td align="center"><img src="docs/assets/screenshots/room.png" width="250" alt="Room view"><br><sub>Room-scoped inspection history</sub></td>
  </tr>
</table>

## Features

- **Room-scoped history**: room names are matched case-insensitively, with scan counts and latest scan times stored separately.
- **Wi-Fi collection**: records SSID, BSSID, average/maximum/minimum RSSI, frequency, band, capabilities, and sample count.
- **BLE collection**: records device name, address, RSSI statistics, sample count, and up to 160 characters of advertisement bytes in hexadecimal form.
- **Same-room comparison**: each scan is compared only with the previous completed scan for that room.
- **Review flags**: highlights new, missing, stronger, possible personal-hotspot, and suspicious BLE observations, with flagged rows sorted first.
- **Controllable scan window**: the default is 20 seconds; the inspector can stop early or add 10 seconds at a time.
- **Target finder**: tracks a selected Wi-Fi or BLE result for up to 60 seconds and shows dBm, a relative percentage, and a trend line.
- **Local persistence and export**: data is stored in a Room database and can be exported as complete CSV and hierarchical JSON files.
- **Offline operation**: the manifest does not request Internet access, and the app requires no server, account, or API key.

## Workflow

1. On first launch, grant nearby Wi-Fi, precise location, and Bluetooth scanning permissions. Enable location services, Wi-Fi, and Bluetooth.
2. Enter a room number or name, such as `302`.
3. Tap **Start Inspection**. The default window is 20 seconds. Wi-Fi results are read approximately every 5 seconds, while BLE uses low-latency scan callbacks.
4. When the window ends, repeated observations are aggregated into average, maximum, and minimum RSSI values and compared with the previous scan for that room.
5. Expand a row to inspect all captured fields. Orange flags identify items for review; they are not automated findings.
6. Open **Find Signal**, choose a target from the latest scan, and observe the percentage, dBm value, and trend while moving.
7. Use **Export Records** to generate CSV and JSON files for later analysis or archiving.

## Comparison Rules

| Flag | Current implementation | Interpretation and caveat |
| --- | --- | --- |
| New | Present now and absent from the previous scan | It may be a new device, or the previous scan may simply have missed it |
| Disappeared | Present previously and absent now | It may have left or switched off, but throttling or obstruction can produce the same result |
| Stronger | `current rssiMax - previous rssiMax >= 15 dB` | The strongest sample increased substantially; this is not a precise distance measurement |
| Possible personal hotspot | SSID/capability text matches phone or hotspot keywords, or the BSSID has the locally administered bit | A heuristic only; regular access points and randomized addresses can match |
| Suspicious BLE | Name/advertisement text matches earphone, glasses, camera, or watch terms; or an unknown device reaches at least `-55 dBm` | Narrows the review set but cannot identify purpose, ownership, or policy violation |

See the [technical guide](docs/TECHNICAL_GUIDE.md) for exact logic and thresholds.

## Architecture

```mermaid
flowchart LR
    UI["Jetpack Compose UI"] --> VM["AppViewModel / StateFlow"]
    VM --> REPO["SignalRepository"]
    REPO --> SCAN["SignalScanner"]
    SCAN --> WIFI["Android WifiManager"]
    SCAN --> BLE["BluetoothLeScanner"]
    REPO --> DIFF["SignalAggregator + SignalDiffer"]
    REPO --> DB["Room Database"]
    REPO --> EXPORT["CSV / JSON ExportFormatter"]
    DB --> VM
```

The Compose layer renders state and accepts user input. `AppViewModel` owns page state and coroutine jobs. `SignalRepository` coordinates room data, scan sessions, comparisons, and exports. `SignalScanner` calls Android's Wi-Fi and BLE APIs directly, and Room provides local persistence.

## Technology

| Component | Version/purpose |
| --- | --- |
| Kotlin | `2.2.21` |
| Android Gradle Plugin | `8.13.2` |
| Gradle Wrapper | `8.14.3` |
| Jetpack Compose + Material 3 | Declarative UI |
| Lifecycle + StateFlow + Coroutines | State and asynchronous work |
| Room `2.8.4` + KSP | Local relational storage |
| Android `WifiManager` | Wi-Fi scan results |
| Android `BluetoothLeScanner` | Low-latency BLE scanning |
| JUnit 4 | Aggregation, comparison, export, and BLE matching tests |

Build targets: `minSdk 28`, `targetSdk 36`, `compileSdk 36`, Java/Kotlin target 17.

## Installation

### Install the demo APK

1. Open [Releases](https://github.com/JiexiaoZhang1/ExamSignalScanner/releases/latest).
2. Download `ExamSignalScanner-v0.1.0-debug.apk` and `SHA256SUMS.txt`.
3. Verify the SHA-256 checksum, then allow the current browser or file manager to install unknown apps on an Android 9+ device.
4. Install the APK and grant the permissions explained in the app.

The release APK is signed with the Android debug key. It is intended for evaluation and testing, not production distribution or app-store submission.

### Build from source

Install Java 17, Android SDK 36, and suitable Android build tools, then run:

```bash
git clone https://github.com/JiexiaoZhang1/ExamSignalScanner.git
cd ExamSignalScanner
./gradlew test
./gradlew assembleDebug
```

The APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

You can also open the repository root in Android Studio, allow Gradle to sync, and run the `app` configuration.

## Android Permissions

| Permission | Why it is requested |
| --- | --- |
| `ACCESS_FINE_LOCATION` | Required by Android to expose Wi-Fi scan results; the app does not read GPS coordinates |
| `NEARBY_WIFI_DEVICES` | Nearby Wi-Fi permission on Android 13+ |
| `ACCESS_WIFI_STATE` / `CHANGE_WIFI_STATE` | Check Wi-Fi readiness and request a scan refresh |
| `BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT` | BLE scanning and device information on Android 12+ |
| Legacy `BLUETOOTH` / `BLUETOOTH_ADMIN` | Compatibility with Android 11 and earlier |

The project does not declare the `INTERNET` permission. The app does not upload records automatically.

## Data and Exports

The local database is named `exam-signal-scanner.db` and contains four tables: rooms, scan sessions, Wi-Fi records, and BLE records. Foreign-key cascades remove a room's associated sessions and observations when the room is deleted.

Exports are written to the app-specific Documents directory, with internal `files/exports` as a fallback. CSV is convenient for spreadsheet analysis; JSON preserves the `room -> session -> Wi-Fi/BLE` hierarchy. Exports may contain wireless device names and addresses and should be handled as sensitive inspection records.

## Project Layout

```text
app/src/main/java/com/examguard/signalscanner/
├── MainActivity.kt                 # Compose screens and signal visualizations
├── SignalScannerApplication.kt     # Database and repository initialization
├── ui/AppViewModel.kt              # UI state, scanning, and finder jobs
├── scanner/
│   ├── SignalScanner.kt            # Wi-Fi/BLE scanning and tracking
│   ├── PermissionHelper.kt         # Runtime permissions and readiness checks
│   └── BleTargetMatcher.kt         # Address/name/advertisement matching
├── domain/
│   ├── SignalAggregator.kt         # Aggregates samples within a scan window
│   ├── SignalDiffer.kt             # Compares consecutive same-room scans
│   ├── SignalModels.kt             # Domain records and flag constants
│   └── ExportFormatter.kt          # CSV/JSON serialization
└── data/
    ├── Entities.kt                 # Room entities
    ├── SignalDao.kt                # Queries and writes
    ├── AppDatabase.kt              # Database configuration
    └── SignalRepository.kt         # Coordinates scanning and persistence
```

## Tests and CI

Unit tests currently cover:

- Wi-Fi and BLE aggregation across multiple samples;
- new, disappeared, stronger, and heuristic review flags;
- isolation of previous-scan inputs between rooms;
- expected CSV and JSON fields;
- exact BLE address matching and advertisement-similarity fallback for rotating addresses.

```bash
./gradlew test
./gradlew assembleDebug
```

GitHub Actions runs the same checks with Java 17 and Android SDK 36 on pushes and pull requests.

## Known Limitations

- Android throttles active Wi-Fi scans, so repeated short scans may return cached or delayed results.
- BLE addresses may rotate. Advertisement similarity improves continuity but cannot guarantee unique identification.
- RSSI is not distance. Hand position, body obstruction, walls, antenna design, and interference all affect it.
- Keyword rules produce false positives and false negatives, especially with renamed devices, hidden SSIDs, and unnamed BLE devices.
- The current release is local-only. It has no user accounts, cloud backend, multi-device merge, or central administration.
- An emulator can validate UI and Wi-Fi flows, but BLE behavior must be tested on real Android hardware.

Read [Privacy and Limitations](docs/PRIVACY_AND_LIMITATIONS.md) for the full boundary statement.

## Documentation

- [Technical implementation guide](docs/TECHNICAL_GUIDE.md)
- [Live demo and recording guide](docs/DEMO_GUIDE.md)
- [Chinese and English presentation scripts and Q&A](docs/PRESENTATION_SCRIPT.md)
- [Privacy, compliance, and technical limitations](docs/PRIVACY_AND_LIMITATIONS.md)
- [Contributing guide](CONTRIBUTING.md)
- [Security reporting](SECURITY.md)
- [Changelog](CHANGELOG.md)

## Maintainer and Rights

Maintainer: [JiexiaoZhang1](https://github.com/JiexiaoZhang1)

No open-source license is currently granted. Unless the maintainer provides separate written permission, all rights are reserved. Public visibility does not grant permission to copy, modify, or redistribute this project.

