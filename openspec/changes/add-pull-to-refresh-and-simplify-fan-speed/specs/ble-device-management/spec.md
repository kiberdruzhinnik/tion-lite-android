# Spec Delta

## ADDED Requirements

### Requirement: Start a nearby-device scan with Settings pull-to-refresh
Settings SHALL start a nearby-device scan when the user performs pull-to-refresh, using the same permission handling as the Scan action. The Scan button SHALL retain the same size in idle and scanning states. Both scan entry points SHALL change its label to “Scanning…”; the button SHALL retain the Bluetooth icon for pull-started scans and show inline progress for button-started scans. The pull-to-refresh indicator SHALL animate only for pull-started scans.

#### Scenario: User pulls to scan with permissions granted
- **WHEN** the user performs pull-to-refresh on Settings and scan permissions are granted
- **THEN** the application starts a nearby-device scan and shows the pull-to-refresh indicator and scan results
- **AND** the Scan button changes its label to “Scanning…” while retaining the Bluetooth icon without inline progress animation
- **AND** the Scan button keeps the same size as its idle state

#### Scenario: User starts a scan with the Scan button
- **WHEN** the user taps Scan and scan permissions are granted
- **THEN** the Scan button changes its label to “Scanning…” and shows its inline scanning progress until the scan completes
- **AND** the pull-to-refresh indicator does not animate
- **AND** the Scan button keeps the same size as its idle state

#### Scenario: User pulls to scan without required permissions
- **WHEN** the user performs pull-to-refresh on Settings and required scan permissions are missing
- **THEN** the application requests those permissions using the existing scan permission flow

#### Scenario: A scan is already running
- **WHEN** the user performs pull-to-refresh on Settings while a scan is running
- **THEN** the gesture is ignored and does not start another scan
