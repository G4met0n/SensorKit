# SensorKit

**100% offline** native Android sensor toolkit built with **Kotlin** and **Jetpack Compose (Material 3)**.

- **Package ID**: `com.meatproxy.sensorkit`
- **Version**: `1.0.0` (`versionCode = 1`)
- **Min / Target SDK**: Android 8.0 (API 26) / Android 15 (API 35)
- **Network Permissions**: **None** (`INTERNET` and `ACCESS_NETWORK_STATE` are intentionally omitted)

## Included Modules

### Motion & Orientation
- **Compass** — Magnetic azimuth & 16-point cardinal heading with animated dial, tilt bubble, and accuracy/calibration indicator
- **Spirit Level** — 2D bullseye & horizontal tube inclinometer, `°` / `%` slope grade toggle, Zero/Tare calibration, and haptic level-lock feedback
- **Accelerometer** — Raw (with gravity) & Linear (vibration) modes, `m/s²` / `g` units, peak tracker, and 3-axis live waveform chart
- **Gyroscope** — 3-axis angular velocity (`°/s` / `rad/s`), magnitude, and live waveform chart
- **Step Counter** — Hardware pedometer with session count, reboot total, and cadence *(requests `ACTIVITY_RECOGNITION` on API 29+ only when opened)*

### Environment
- **Light Meter** — Illuminance (`lx` / `fc`), arc gauge, environment classification, and live chart
- **Barometer & Altimeter** — Atmospheric pressure (`hPa` / `inHg` / `mmHg`), barometric altitude (`m` / `ft`), Zero Relative Altitude tare, and QNH sea-level pressure adjustment
- **Proximity** — Near/Far visual indicator, distance (`cm` / `in`), and hardware max range
- **Ambient Climate** — Hardware ambient temperature, relative humidity, and offline Magnus-Tetens dew point calculation (when supported by device hardware)

### Acoustic & Field
- **Sound Level Meter** — Offline microphone decibel (`dB`) meter with arc gauge, calibration offset slider, and live waveform *(requests `RECORD_AUDIO` only when opened; audio is never saved)*
- **Magnetometer / Metal Detector** — Magnetic flux density (`µT` / `mG`), X/Y/Z axes, anomaly gauge, and baseline tare
- **Offline GPS / GNSS** — Direct `GPS_PROVIDER` + `GnssStatus` satellite receiver showing WGS84 Decimal & DMS coordinates, speed, altitude, bearing, accuracy, and per-constellation satellite counts (GPS, GLONASS, Galileo, BeiDou) *(requests location permission only when opened)*

### Diagnostics
- **Raw Sensor Inspector** — Searchable list of every onboard hardware & composite sensor with expandable live channel values and hardware specs

## Settings & Privacy
- **Themes**: Live-switching **White** (Light), **Black** (Dark), and **AMOLED** (True `#000000`) themes
- **Units & Sampling**: Metric / Imperial toggle and Normal / Balanced / Fast sampling rate controls
- **On-Demand Permissions**: Zero runtime permissions are requested on startup; optional hardware permissions are requested only when opening their specific module and released immediately upon leaving.

## Download APK
Download the prebuilt debug APK from the [Releases](../../releases) page or directly from [`apk/SensorKit-v1.0.0-debug.apk`](apk/SensorKit-v1.0.0-debug.apk).

## Build from Source
```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

## Contributing
Contributions, bug reports, and feature requests are welcome! See [CONTRIBUTING.md](CONTRIBUTING.md) for guidelines on building locally, running unit tests, and opening pull requests.

## License
Licensed under the [MIT License](LICENSE).
