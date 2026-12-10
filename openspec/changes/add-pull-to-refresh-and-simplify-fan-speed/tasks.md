# Tasks

## 1. Dashboard fan-speed and refresh interaction

- [x] 1.1 Remove the adjacent fan-speed number from the shared dashboard control and verify Home and Devices show the selected speed button without a duplicate number or unknown-value placeholder.
- [x] 1.2 Add Material 3 `PullToRefreshBox` to Home and Devices with the default indicator driven by the group-operation state, routing both gestures to refresh all mapped devices; verify through Compose UI tests that each gesture invokes the group refresh action, progress remains visible until completion, and an active group operation cannot be started twice.
- [x] 1.3 Update dashboard UI tests for fan-speed selection, pull-to-refresh behavior, and retained per-card refresh actions; verify the dashboard instrumentation tests pass.

## 2. Settings scan interaction

- [x] 2.1 Add Material 3 `PullToRefreshBox` to Settings with the default indicator driven by scan state and scanning disabled while a scan is active; route the gesture through the existing permission-aware scan callback and verify granted permissions start a scan while missing permissions launch the existing permission request flow.
- [x] 2.2 Suppress Settings pull-to-refresh while a scan is active and verify no second scan starts until the current scan finishes.
- [x] 2.3 Update Settings UI tests for pull-triggered scanning, permission handling, and the active-scan case; verify the Settings instrumentation tests pass.
- [ ] 2.4 Keep Settings scan progress on its initiating control and add UI tests proving pull-started scans do not animate the Scan button, while button-started scans do not animate pull-to-refresh; verify both source-specific states and completion reset.

## 3. Integration verification

- [x] 3.1 Build the app and run the relevant unit and instrumentation tests; verify Home, Devices, and Settings compile and the pull-to-refresh behaviors and existing explicit actions work together.
