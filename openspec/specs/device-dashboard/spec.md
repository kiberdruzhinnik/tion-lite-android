# device-dashboard Specification

## Purpose

Gives users a clear mobile view of each mapped Tion Lite breezer, its verified controls, relevant telemetry, and the freshness or outcome of Bluetooth operations.

## Requirements

### Requirement: Show mapped devices and group controls
The dashboard SHALL show controls for all saved devices and individual device cards using each device's custom name.

#### Scenario: One or more devices are saved
- **WHEN** the user opens the dashboard
- **THEN** the dashboard shows an all-devices control area and a separate card for each saved device

#### Scenario: No devices are saved
- **WHEN** the user opens the dashboard with no mappings
- **THEN** the dashboard explains that devices can be added from settings

### Requirement: Reflect verified device state
The dashboard SHALL distinguish unknown, loading, stale, unavailable, and successfully refreshed state and SHALL NOT display a pending command as confirmed device state.

#### Scenario: State-changing operation is pending
- **WHEN** a command has been sent but verification has not completed
- **THEN** the dashboard shows a pending operation while retaining the last confirmed state as unverified or stale

#### Scenario: State-changing operation is verified
- **WHEN** a post-command status confirms the requested values
- **THEN** the dashboard updates controls to the returned state and marks it as refreshed

#### Scenario: Status cannot be retrieved
- **WHEN** refresh fails or a device is unavailable
- **THEN** the dashboard preserves prior values as stale when available and shows the failure status

### Requirement: Present Lite telemetry with accurate labels
The dashboard SHALL present available Tion Lite power, fan speed, inlet and outlet air temperatures, supply-air target, heater setting, light, sound, filter counter and warning, electronics temperature, operating counters, device-reported data field, and device type without implying unsupported measurement semantics.

#### Scenario: Temperature values are shown
- **WHEN** a valid status contains inlet, outlet, and target values
- **THEN** the dashboard labels them as air temperature values and identifies the target as supply-air heating temperature rather than room temperature

#### Scenario: Heating activity is shown
- **WHEN** the application presents the Python library's inferred heating activity
- **THEN** it labels the value as an estimate and distinguishes it from the heater-enabled setting

#### Scenario: Filter service data is shown
- **WHEN** the application presents remaining filter service life
- **THEN** it identifies the value as a device counter and separately displays the replacement warning flag when available

#### Scenario: Device response field is shown
- **WHEN** the application presents the raw device response error field
- **THEN** it does not label the library's constant response code as a hardware error or claim unverified semantics for the raw field

### Requirement: Show refresh time and operation outcome
The dashboard SHALL show the last successful refresh time for each device and clear progress, per-device results, and aggregate results for group actions.

#### Scenario: Refresh succeeds
- **WHEN** a device status refresh succeeds
- **THEN** the dashboard records and displays its local last-successful-refresh timestamp

#### Scenario: Group operation has mixed results
- **WHEN** some devices succeed and others fail in a group operation
- **THEN** the dashboard shows each device's outcome and an aggregate success and failure summary

### Requirement: Keep the interface usable during Bluetooth work
Bluetooth operations SHALL run without blocking dashboard interaction rendering, and the interface SHALL provide navigation between dashboard and device settings.

#### Scenario: Bluetooth operation is in progress
- **WHEN** a scan, refresh, or control operation is active
- **THEN** the interface remains responsive and displays progress for the affected operation

### Requirement: Follow system appearance preferences
The application SHALL support light and dark appearance based on the Android system theme.

#### Scenario: System theme changes
- **WHEN** the system appearance preference changes
- **THEN** the application presents an accessible light or dark color scheme consistent with that preference
