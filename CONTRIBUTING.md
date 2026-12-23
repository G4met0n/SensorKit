# Contributing to SensorKit

Thank you for your interest in contributing to SensorKit!

## Prerequisites
- Android Studio (or Android SDK with API 35 installed)
- JDK 21

## Building & Running Tests

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build a debug APK
./gradlew assembleDebug
```

## Guidelines
- **100% offline & on-demand permissions:** Keep `INTERNET` and `ACCESS_NETWORK_STATE` omitted, and only request optional hardware permissions (microphone, location, activity recognition) when the user opens the relevant tool.
- **No personal data or secrets:** Never commit signing keystores (`*.jks`, `*.keystore`), `local.properties`, or personal location/device data.
- **Pull requests:** Fork the repository, create a feature branch, add or update unit tests for your changes, verify `./gradlew testDebugUnitTest` passes, and open a pull request describing what changed and why.
