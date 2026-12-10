# Tasks

## 1. Dashboard fan-speed and refresh interaction

- [x] 1.1 Remove the adjacent fan-speed number from the shared dashboard control and verify Home and Devices show the selected speed button without a duplicate number or unknown-value placeholder.
- [x] 1.2 Add Material 3 `PullToRefreshBox` to Home and Devices with the default indicator driven by the group-operation state, routing both gestures to refresh all mapped devices; verify through Compose UI tests that each gesture invokes the group refresh action, progress remains visible until completion, and an active group operation cannot be started twice.
- [x] 1.3 Update dashboard UI tests for fan-speed selection, pull-to-refresh behavior, and retained per-card refresh actions; verify the dashboard instrumentation tests pass.
- [x] 1.4 Keep Home card typography aligned with the Devices card through shared card components; use a shared Refresh button with stable width for “Refresh” and “Refreshing…” on Home and Devices, and add UI tests for typography parity and both button-width states.
- [x] 1.5 Match Home group-operation summary typography to the Devices card feedback style and add a regression test for the status text size.
- [x] 1.6 Remove the stale-state-only “Showing last confirmed state” feedback from device cards, keep active operation/error messages visible, and update regression coverage.

## 2. Settings scan interaction

- [x] 2.1 Add Material 3 `PullToRefreshBox` to Settings with the default indicator driven by scan state and scanning disabled while a scan is active; route the gesture through the existing permission-aware scan callback and verify granted permissions start a scan while missing permissions launch the existing permission request flow.
- [x] 2.2 Suppress Settings pull-to-refresh while a scan is active and verify no second scan starts until the current scan finishes.
- [x] 2.3 Update Settings UI tests for pull-triggered scanning, permission handling, and the active-scan case; verify the Settings instrumentation tests pass.
- [x] 2.4 Keep the Settings Scan button the same size in idle and scanning states; show “Scanning…” with the Bluetooth icon for pull-started scans and inline progress for button-started scans; add UI tests for source-specific indicators, equal button size, and completion reset.

## 3. Integration verification

- [x] 3.1 Build the app and run the relevant unit and instrumentation tests; verify Home, Devices, and Settings compile and the pull-to-refresh behaviors and existing explicit actions work together.
- [x] 3.2 Generate the APK launcher icon from a Material wind SVG, package it in Android launcher resources, and configure the application manifest.
- [x] 3.3 Build the debug APK and verify the stale-state feedback and launcher icon resource integration.

## 4. Device management navigation regression

- [x] 4.1 Route all bottom-tab and in-screen Settings navigation through the same start-destination-aware navigation helper so Home and other tabs remain reachable after device pairing/management.
- [x] 4.2 Build the debug APK to confirm the navigation changes compile.
