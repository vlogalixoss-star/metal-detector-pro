# Metal Detector Pro

Native Android application built with Kotlin and Jetpack Compose.

## Build with GitHub Actions

1. Push this repository to the `main` branch.
2. Open **Actions → Android CI & Release Build**.
3. Download the `metal-detector-pro-debug` artifact to install and test the APK.
4. To create a signed Play Store APK/AAB, configure these GitHub repository secrets:
   - `RELEASE_KEYSTORE_BASE64`: Base64-encoded upload keystore.
   - `STORE_PASSWORD`: keystore password.
   - `KEY_PASSWORD`: upload-key password.
   - `KEY_ALIAS`: upload-key alias (optional; defaults to `upload`).
   - `ADMOB_APP_ID`, `ADMOB_BANNER_ID`, `ADMOB_INTERSTITIAL_ID`, `ADMOB_REWARDED_ID`: required production AdMob identifiers for the signed Release job.

Debug builds always use Google's official test ad identifiers. The signed Release job runs only when both upload-signing secrets and all production AdMob identifiers are present. Otherwise CI still builds, lints and tests the Debug APK and clearly skips Release artifacts rather than producing a Play Store package with test ads or an unsigned package.

## Detection limitations

- Phone mode reads the device's actual three-axis magnetometer and detects magnetic-field changes. It cannot identify gold, silver or copper, and it does not measure target distance.
- External audio mode requires Android to expose a real external audio-input route. A headphone output jack by itself is not an input.
- USB enumeration and BLE GATT connection do not imply that a detector's proprietary telemetry is readable. Bluetooth Classic offers a standard SPP transport attempt for paired devices, but a model-specific decoder must still be implemented and tested before target data can be interpreted or a device marked compatible.
- Manufacturer profiles in the app are candidate connection notes and are marked as awaiting physical hardware verification.

## Package

Application ID: `com.metal.detector.pro`

Android namespace remains `com.example` to preserve the existing source and resource package layout.

## Repair notes (December 2026)

- Glass cards now provide a consistent high-contrast foreground color for nested Compose text and controls.
- Phone magnetometer alert threshold is more responsive while retaining a noise deadband and hysteresis.
- The phone detection screen displays the instantaneous horizontal magnetic-field vector angle in the phone sensor coordinate frame. It is **not** a compass bearing to a buried object or a metal-location indicator.
- Alert patterns have distinct synthesized envelopes, safe `AudioTrack` cleanup, and a preview control in Settings.
- Robolectric tests use API 35 to avoid the previously observed API 36 test-runtime issue; the app still compiles against Android API 36.

A full Android Gradle build and Robolectric run must still be completed in an environment able to download the Gradle distribution and Android dependencies. Physical sensor/audio behavior also requires testing on a real device.
