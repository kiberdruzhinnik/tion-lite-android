# Proposal

## Why

The existing macOS Python controller successfully operates the user's Tion Lite breezers, while the official Tion Smart application cannot discover them on the user's Huawei Mate 70 Pro. A native, offline Android app would provide the same direct BLE control on the phone without Google Play Services, while keeping the protocol behavior testable and freeing each breezer after an operation.

## What Changes

- Add native Android device discovery, communication testing, and persistent named device mappings for any number of Tion Lite breezers.
- Add individual and sequential group operations for status, power, fan speed, target supply-air temperature, heater, light, and sound; verify changes by reading actual device state.
- Add a mobile dashboard and settings screen that show telemetry with clear loading, stale, unavailable, and operation-result states.
- Implement the Tion Lite framing and state codec in platform-independent Kotlin, using the supplied Python controller and upstream `tion_btle` implementation as the protocol behavior reference. Use offline vectors derived from that implementation; physical response captures are not a prerequisite. Keep BLE transport Android-specific and close GATT resources after each session.
- Keep the app fully offline and independent of Google Play Services. Other Tion models, cloud services, and background/permanent BLE connections remain out of scope.

## Capabilities

### New Capabilities

- `ble-device-management`: Scan for Tion Lite devices, test communication, and manage persisted names and Android-side identifiers.
- `tion-lite-control`: Read and modify Tion Lite state, preserve unrelated settings, verify writes, and report per-device and group outcomes.
- `device-dashboard`: Present mapped devices, verified controls, telemetry, freshness, and operation state in a mobile-first interface.

### Modified Capabilities

None.

## Impact

The project workspace currently contains no Android source or build files; implementation will establish a Kotlin/Gradle Android application. Expected areas include the Android BLE transport and permissions, a pure Kotlin protocol codec, repository/ViewModel state, DataStore persistence, and Compose Material 3 screens. The supplied Python project and `tion_btle` are the offline protocol references; macOS CoreBluetooth identifiers are not reused. Physical validation remains a later integration step on the Mate 70 Pro running EMUI 15.0.0 and on the breezers, but is not required to implement the codec or its reference-based unit tests.
