# ExamGuard

A production-grade Android app that detects nearby BLE devices inside exam halls
using RSSI-based distance estimation, a speedometer-style danger gauge, a metal
detector-style radar, and dynamic audio + haptic feedback.

## Features

- **Continuous BLE scanning** via a foreground service (Android 10+).
- **Hybrid distance estimation pipeline**:
  `Raw RSSI → Outlier removal (Modified Z-Score + MAD) → Kalman filter → Moving average → Log-distance path-loss model`
- **Speedometer gauge** (compteur de voiture) with 0-100% danger level.
- **Radar visualization** with concentric rings, sweep beam, expanding pulse, and
  per-device glow dots.
- **Dynamic audio feedback** — beep cadence shortens as distance decreases.
- **Magnetic Scanner (NEW)** — short-range (< 20 cm) detection of inductive
  earpieces and magnetic loops using the phone's magnetometer. Includes a
  vertical bar meter, live waveform, baseline calibration, and adjustable
  sensitivity.
- **Clean Architecture** — domain, data, presentation layers; Hilt-based DI;
  MVVM with Jetpack Compose; Navigation Compose between Home / Radar / Magnetic
  screens.

## Detection modes

| Mode | Range | Detects | Doesn't detect |
|------|-------|---------|----------------|
| **Bluetooth Radar** | 5–30 m | Phones, smart watches, BLE earbuds, hidden Wi-Fi cams | Inductive earpieces, magnetic loops |
| **Magnetic Scanner** | 5–20 cm | Inductive loops, large ferromagnetic items, active speech-band magnetic sources | Anything > 20 cm away, modern HF earpieces |

The two modes are complementary. Recommended protocol: leave Bluetooth Radar
running on the desk during the whole exam; switch to Magnetic Scanner for
hand-held inspection of suspected students.

## Build locally

Requires: Android Studio Giraffe or newer, JDK 17, Android SDK 34.

```bash
./gradlew :app:assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## Build on Codemagic

1. Push this repo to GitHub/GitLab/Bitbucket.
2. In Codemagic: **Add application → choose the repo → pick the `examguard-debug` workflow → Start new build**.
3. The `codemagic.yaml` automatically:
   - Downloads Gradle 8.9
   - Regenerates the wrapper (so the shipped wrapper jar version doesn't matter)
   - Builds the debug APK
   - Uploads it as a build artifact

Typical build time: ~5 minutes on the `linux_x2` instance.

## Project structure

```
app/src/main/java/com/examguard/app/
├── ExamGuardApplication.kt      # Hilt entry point
├── MainActivity.kt              # Compose host
├── core/constants/              # BleConstants
├── data/
│   ├── ble/                     # BleScanner + Impl (low-latency scan, auto-restart)
│   ├── model/                   # BleScanResult
│   └── repository/              # DeviceRepositoryImpl (per-device Kalman state)
├── domain/
│   ├── model/                   # DetectedDevice, ProximityZone
│   ├── repository/              # DeviceRepository interface
│   └── signal/                  # KalmanFilter, MovingAverage, OutlierRemoval, DistanceEstimator
├── presentation/
│   ├── radar/                   # RadarScreen, RadarViewModel, RadarState
│   │   └── components/          # SpeedometerGauge, RadarCanvas, DeviceList
│   └── theme/                   # Color, Type, Theme
├── service/                     # ScanForegroundService
├── audio/                       # AudioFeedbackEngine (ToneGenerator + haptics)
└── di/                          # AppModule (Hilt bindings)
```

## Calibration

The log-distance path-loss model uses a configurable `n` (environmental factor):

| Environment                  | `n` value   |
|------------------------------|-------------|
| Free space / open outdoor    | 2.0         |
| Empty hall                   | 2.5         |
| Classroom with students      | 3.0 (default) |
| Dense indoor / thick walls   | 3.5 – 4.0   |

Change `DistanceEstimator.DEFAULT_PATH_LOSS_EXPONENT` or call
`viewModel.setEnvironmentalFactor(n)` at runtime.

## Permissions

- `BLUETOOTH_SCAN` (with `neverForLocation` flag — Android 12+)
- `BLUETOOTH_CONNECT` (Android 12+)
- `ACCESS_FINE_LOCATION` (Android 10–11 only)
- `FOREGROUND_SERVICE_CONNECTED_DEVICE`
- `POST_NOTIFICATIONS` (Android 13+)
- `VIBRATE`

## License

Proprietary — Ministère de l'Éducation, Tunisia.
