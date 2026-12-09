# Design

## Context

See proposal.md for motivation and the three change specs for externally visible behavior. The workspace has no existing Android project to extend. The supplied archive is a macOS Python/Tkinter app: it uses Bleak for discovery and GATT, `tion_btle.TionLite` for protocol details, and CoreBluetooth UUIDs for saved device identifiers. The wrapper's successful operations read fresh status before writes and verify a new status afterward. The user reports successful use on hardware and BLE discovery, connection, and bonding on a Huawei Mate 70 Pro running EMUI 15.0.0; app-level GATT protocol operation on that phone remains to be verified.

The Lite service and characteristics are `98f00001-3788-83ea-453e-f52244709ddb` (service), `98f00002-3788-83ea-453e-f52244709ddb` (write), and `98f00003-3788-83ea-453e-f52244709ddb` (notify). Reference packet fragments are at most 20 bytes including a marker, matching the default ATT payload. The archive does not validate its constant CRC bytes or correlate responses reliably, so protocol behavior needs stronger validation without silently changing known-good wire output.

## Goals / Non-Goals

**Goals:**

- Keep the Tion Lite codec testable on the JVM without Android framework dependencies.
- Keep Android scanning, pairing, and GATT lifecycles behind a small transport boundary.
- Reproduce supported Lite behavior from the reference while explicitly validating response framing and state changes.
- Keep the installed app local and usable without Google services or network access.

**Non-Goals:**

- Support Tion S3, S4, Bio X, or other protocols.
- Keep a breezer connection alive in the background or provide periodic polling.
- Introduce cloud sync, accounts, telemetry upload, SQLite, dependency injection, or multiple Gradle modules.
- Reuse CoreBluetooth identifiers or hardcode the three device addresses in the reference config.

## Decisions

### One Android application module with a pure Kotlin protocol boundary

Use a conventional single Gradle application module. Keep protocol data types and packet codec in ordinary Kotlin source with no Android imports, then test those parts with local JVM tests. A focused BLE transport owns platform objects and translates scan results and GATT callbacks into suspending operations and notification events. A repository coordinates device sessions and exposes state through `StateFlow`; a `ViewModel` owns screen state; Compose Material 3 renders dashboard and settings. This gives useful test boundaries without creating a multi-module structure for one app.

### Native Android BLE as the initial transport

Use `BluetoothLeScanner` and `BluetoothGatt` directly. The protocol uses one service and three characteristics, and a native implementation avoids an extra runtime library. Implement a serialized GATT operation queue: Android callbacks complete connection, service discovery, CCCD subscription, and each acknowledged write before the next GATT operation begins. Subscribe before the first command and use the app reference's write-with-response behavior as the initial baseline; upstream `tion_btle` uses a different write setting, so confirm that choice on the actual hardware before changing it.

Nordic's Android BLE Library and Kable were considered. Nordic offers a mature queue-oriented wrapper, and Kable offers coroutine/Flow APIs, but both ultimately depend on the Android Bluetooth stack and cannot guarantee an OEM stack fix. Keep them as alternatives if the native callback queue proves too costly or unreliable in the EMUI spike; do not introduce both.

### Port protocol facts, not unreviewed dependency code

Implement the Lite service IDs, header fields, markers (`0x80`, `0x00`, `0x40`, `0xC0`), field offsets, little-endian counters, signed temperatures, and supported settings from the supplied Python controller and the inspected `tion_btle` implementation. Keep encoding and decoding separate. Validate frame lengths, marker order, and response correlation before accepting a response; do not label the reference's constant `0xBB 0xAA` trailer as a verified CRC. Build offline reference vectors by running or inspecting the Python implementation and preserve its exact known-good encoded bytes. Label these as library-reference vectors, not physical captures; hardware traces are not a prerequisite for codec implementation or unit tests.

The upstream `TionAPI/tion_python` repository identifies its code as LGPL-3.0. The Kotlin codec is an independent implementation that follows the Python library's documented and executable behavior; do not copy or mechanically translate source. Record the library's provenance and license in project documentation, and review applicable obligations before any source reuse. The app must not require a Python runtime. See [upstream repository](https://github.com/TionAPI/tion_python), [`lite.py`](https://github.com/TionAPI/tion_python/blob/master/tion_btle/lite.py), and [`light_family.py`](https://github.com/TionAPI/tion_python/blob/master/tion_btle/light_family.py).

### Use short, serialized, verified BLE sessions

Expose one app-wide operation gate so scans and GATT sessions do not compete. Each operation opens a connection, discovers services, enables notifications, reads current state, performs the optional command, reads back the result, and closes GATT in `finally`. Bound every wait with an operation deadline. Cleanup must still run when the coroutine is cancelled. Do not use auto-connect, a permanent connection, or an always-on service. For an ambiguous write timeout, reconnect and read state before deciding whether a repeat is needed; never retry indefinitely when another controller may hold the breezer.

For bonding, first use the already-established Android bond if present. If an encrypted GATT operation triggers a bond requirement, use Android's system-managed bonding path and wait for the bond-state transition. Do not remove or reset bonds automatically. A successful bond is not treated as proof that Tion Lite status packets decode correctly.

### Persist Android-side mappings in DataStore

Store a serialized collection of `SavedDevice` records in Preferences/DataStore: Android Bluetooth identifier, custom name, model type (`Lite`), and user preferences. Do not migrate the supplied CoreBluetooth UUID values. Detect duplicate identifiers before save. Keep last successful refresh in runtime device state unless product requirements later call for persisting it; current telemetry should be visibly stale after process restart until refreshed.

Android's `BluetoothDevice.address` is the mapping key. Verify its behavior across scans, bonding, disconnects, and app restarts on the target breezers. If an existing identifier no longer resolves, require the user to scan, test, and explicitly remap the device; do not silently merge devices or invent an advertisement-based identity. This keeps mappings correct even if the peripheral's pre-bond address rotates.

### Request platform permissions by Android version

Declare and request `BLUETOOTH_SCAN` and `BLUETOOTH_CONNECT` at runtime on Android 12/API 31 and later. On older supported versions, request foreground location permission when required for scanning; no background-location permission is needed because the app does not scan in the background. Use `neverForLocation` only if the app does not derive location and after confirming that Tion Lite advertisements are not filtered on EMUI. Android documents that this flag can filter some BLE beacons: [Bluetooth permissions](https://developer.android.com/develop/connectivity/bluetooth/bt-permissions).

Use minSdk 26 (Android 8.0) as the initial support floor; the primary device on EMUI 15 is newer. Keep target SDK aligned with the current Android distribution requirements when packaging. At proposal time Android's current documented stable toolchain is AGP 9.5.0 with Kotlin 2.4.10; current Compose setup uses BOM 2026.12.00 and requires compileSdk 37 / AGP 9 for Compose 1.12. Recheck the stable compatibility matrix when implementation starts rather than using dynamic dependency versions. [AGP compatibility](https://developer.android.com/build/releases/about-agp) · [Compose setup](https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler).

### Keep UI state confirmed and foreground-first

Expose each device's last confirmed state, freshness, active operation, and error separately. The ViewModel updates confirmed settings only from a status response; pending UI state is separate. Render settings and dashboard as two Compose destinations using system light/dark theme. Do not add a foreground service for these short operations. If the UI is backgrounded, allow the in-flight operation to finish within its deadline or cancel and clean up; refresh state on return rather than assuming an interrupted write did or did not apply.

### Validate protocol separately from physical BLE behavior

Use local JVM tests against offline vectors derived from the Python reference implementation for packet encoding/decoding, signed temperature boundaries, flag extraction, little-endian counters, fragment boundaries, malformed sequences, response correlation, and unrelated-setting preservation. Mark these as reference-based tests, not hardware verification. Treat the reference's `0xBB 0xAA` trailer as opaque unless its checksum meaning is demonstrated; checksum verification is not part of this change. Use fake transport tests for repository sequencing, timeout, cancellation cleanup, verification mismatch, and group failure isolation. Compose UI tests cover state display and navigation. Physical validation on the Mate 70 Pro / EMUI 15.0.0 and all three breezers covers scanning, Android identifier behavior across bonding and restarts, service discovery, notification setup, every control, resource release, reconnection, and group partial failure. Build and install the APK without Play services and without network access.

## Risks / Trade-offs

- [The reference response assembler has weak frame checks and the trailer's checksum semantics are unverified] → Use offline library-reference vectors, strict length/sequence checks, and later hardware integration validation; do not present reference-based unit tests as hardware verification.
- [The same breezer may be unavailable while Tion Smart or another central is connected] → Keep sessions short, report unavailable/busy errors, and avoid repeated retries or bond deletion.
- [Android address stability may vary with peripheral privacy addresses] → Validate across bond and restart; if an identifier changes, require explicit tested remapping rather than guessing device identity.
- [Huawei battery management may stop work if the application is backgrounded] → Keep normal actions short and foreground-first; test background/return behavior on EMUI and provide user guidance only if testing shows it is needed.
- [The upstream protocol source is LGPL-3.0] → Keep the Kotlin implementation independently written, use the Python library as a behavioral reference, preserve provenance, and review obligations before any source reuse.
- [A BLE library could reduce callback plumbing but add dependency and API constraints] → Begin with the native queue and adopt one wrapper only if a documented spike demonstrates a concrete reliability or maintenance benefit.

## Migration Plan

There is no existing Android application or user data to migrate in this workspace. Build a debug APK for direct device testing, verify the saved mapping format locally, then produce a signed release APK for installation outside Google Play. Rollback consists of uninstalling the app; this removes its local DataStore mappings but must not remove Android Bluetooth bonds. Provide an export path only if later requested.
