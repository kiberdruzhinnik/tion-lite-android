# Tasks

## 1. Android project foundation

- [x] 1.1 Establish a single-module Kotlin Android application with Gradle Kotlin DSL, Compose Material 3, navigation, coroutines, StateFlow, DataStore, serialization, JUnit, and Compose UI testing; verify stable compatible versions with a successful debug build.
- [x] 1.2 Set minSdk 26, target the current stable Android SDK, and confirm the dependency graph has no Google Play Services, cloud, or backend requirement; verify the APK builds offline after dependencies are cached.

## 2. Tion Lite protocol codec

- [x] 2.1 Review upstream LGPL-3.0 obligations and record whether implementation is an independent codec or uses upstream source; verify required notices are present before any source reuse.
- [x] 2.2 Inspect the supplied Python controller and `tion_btle` implementation and document sanitized offline request/response vectors and known field offsets; verify vectors are derived from the library behavior, contain no saved device identifiers, and are not labeled as physical captures.
- [x] 2.3 Implement pure Kotlin status and setting frame encoding, including explicit unsigned-byte conversion, signed temperatures, bit flags, and little-endian counters; verify golden encoded frames match the Python library reference vectors.
- [x] 2.4 Implement fragment assembly and response validation for single, first, middle, and last packets without claiming unverified CRC semantics; verify boundary, ordering, truncation, malformed-frame, and response-correlation unit tests pass.
- [x] 2.5 Implement Lite status decoding and setting merge validation; verify tests cover supported values, telemetry field mapping, signed temperature limits, and preservation of unrelated settings.

## 3. Android BLE transport and device management

- [x] 3.1 Implement a native Android BLE scanner for the Lite service/name criteria and present identifier and RSSI; request Nearby Devices plus foreground location for API 31+ compatibility without `neverForLocation`, and foreground location on API 26-30.
- [x] 3.2 Implement serialized GATT connection, service discovery, notification/CCCD setup, and acknowledged characteristic writes; verify a transport test confirms callbacks complete in order and notifications reach the protocol assembler.
- [x] 3.3 Add deadline handling and cancellation-safe GATT cleanup for success and failure paths; verify fake-transport tests cover disconnect/close after timeout, exception, and cancellation.
- [x] 3.4 Implement DataStore-backed device mappings with custom names, Lite model type, Android identifier, duplicate prevention, rename, remap, and removal without bond deletion; verify mapping tests cover persistence, duplicate rejection, and explicit re-test before remapping.
- [x] 3.5 On the Mate 70 Pro with EMUI 15.0.0, observe Android identifiers across scan, bond, disconnect, and restart; verify mappings reconnect or require an explicit tested remap when the identifier changes. The two accessible breezers retained their identifiers and reconnected without repairing after app restart.

## 4. Individual and group control

- [x] 4.1 Implement repository status and setting operations with fresh-state merge, write, post-write status verification, and categorized errors; verify fake-transport tests cover verified success, mismatch, malformed response, and ambiguous write timeout.
- [x] 4.2 Implement sequential all-device operations with per-device isolation and aggregate outcomes; verify tests show later devices are attempted after one device fails.
- [x] 4.3 Implement the app-wide BLE operation gate and foreground-first operation state; verify tests show overlapping operations serialize and no operation retains a GATT connection afterward.

## 5. Dashboard and device settings UI

- [x] 5.1 Implement ViewModel StateFlow state for mapped devices, confirmed values, freshness, progress, and errors; verify unit tests distinguish pending operations from confirmed state.
- [x] 5.2 Build the Compose dashboard with group controls, individual cards, all requested Lite controls, telemetry labels, refresh timestamps, and per-device/group results; verify Compose UI tests cover empty, loading, stale, unavailable, and verified states.
- [x] 5.3 Build the Compose device settings screen for scanning, testing, adding, renaming, remapping, and removing devices; verify UI tests cover permission denial, no scan results, test failure, and successful mapping.
- [x] 5.4 Add light and dark system theme support and ensure Bluetooth work does not block rendering; verify Compose UI tests cover both themes and operation progress.

## 6. Physical integration and installable APK

- [x] 6.1 Install the debug APK directly on the Mate 70 Pro running EMUI 15.0.0 without Play services or internet access; verify launch, permission flows, scan, and status retrieval on the two currently accessible breezers, including a successful refresh with Wi-Fi and mobile data disabled.
- [x] 6.2 Validate individual controls, repeated operations, bond reuse, and post-operation reconnection on the two accessible breezers; the user waived checks against the inaccessible third breezer.
- [x] 6.3 Validate resource release and error handling with fake transports; backgrounding and subsequent reconnection passed on hardware. The user waived physical busy-controller, cancellation, and timeout scenarios.
- [x] 6.4 Validate sequential group refresh/control and per-device failure isolation with fake transports; group operations passed on both accessible breezers. The user waived the physical partial-failure scenario because both devices remained in range.
- [x] 6.5 Provide an installable APK and document the release signing setup without committing signing keys; verify the APK signature and direct installation on the target phone.
