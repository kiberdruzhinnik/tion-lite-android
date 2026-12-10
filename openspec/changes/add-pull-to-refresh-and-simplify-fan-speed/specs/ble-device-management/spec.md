# Spec Delta

## ADDED Requirements

### Requirement: Start a nearby-device scan with Settings pull-to-refresh
Settings SHALL start a nearby-device scan when the user performs pull-to-refresh, using the same permission handling as the Scan action.

#### Scenario: User pulls to scan with permissions granted
- **WHEN** the user performs pull-to-refresh on Settings and scan permissions are granted
- **THEN** the application starts a nearby-device scan and shows the scan progress and results

#### Scenario: User pulls to scan without required permissions
- **WHEN** the user performs pull-to-refresh on Settings and required scan permissions are missing
- **THEN** the application requests those permissions using the existing scan permission flow

#### Scenario: A scan is already running
- **WHEN** the user performs pull-to-refresh on Settings while a scan is running
- **THEN** the gesture is ignored and does not start another scan
