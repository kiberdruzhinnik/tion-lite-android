# device-dashboard Specification

## Purpose

Gives users a clear mobile view of each mapped Tion Lite breezer, its verified controls, relevant telemetry, and the freshness or outcome of Bluetooth operations.

## Requirements

### Requirement: Show mapped devices and group controls
The application SHALL provide all-room controls on Home and individual controls for each mapped device on the Devices destination, using each device's custom name.

#### Scenario: One or more devices are saved on Home
- **WHEN** the user opens Home with one or more saved devices
- **THEN** Home shows one fixed “All rooms” card with temperature, fan speed, heater, and power controls that apply to the saved devices as a group
- **AND** Home does not show individual device cards
- **AND** the All rooms title row has a “Refresh” action on its right that refreshes every mapped device

#### Scenario: One or more devices are saved on Devices
- **WHEN** the user opens Devices with one or more saved devices
- **THEN** the application shows one clearly separated card per saved device, titled with its custom name
- **AND** each card provides temperature, fan speed from 1 through 6, heater, and power controls for that device
- **AND** each card's title row has a “Refresh” action on its right that refreshes only that device

#### Scenario: User refreshes device state
- **WHEN** the user selects “Refresh” on All rooms or on an individual device card
- **THEN** the application refreshes status for all mapped devices on All rooms, or only the selected device on Devices
- **AND** the action shows the existing relevant pending or error feedback while retaining the last confirmed state

#### Scenario: No devices are saved
- **WHEN** the user opens Home or Devices with no saved mappings
- **THEN** the application explains that devices can be added from Settings and provides navigation to Settings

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
The Home and Devices control views SHALL show the primary controls defined by this change and SHALL NOT include extended telemetry, device-type details, or persistent refresh-time subtitles. Operation progress, stale state, and failures remain visible when relevant to an active or failed operation.

#### Scenario: User views Home or Devices
- **WHEN** the user opens Home or an individual device card
- **THEN** the control view presents temperature, fan speed, heater, and power without extended telemetry or a persistent last-refresh timestamp

#### Scenario: Device control is pending or fails
- **WHEN** a device operation is in progress or fails
- **THEN** the affected device shows concise progress or error feedback while retaining the last confirmed state

#### Scenario: Supply-air target is described
- **WHEN** the target-temperature control is identified to assistive technology
- **THEN** it is identified as a supply-air target and not as measured room temperature

### Requirement: Show refresh time and operation outcome
The Home and Devices destinations SHALL show active operation progress, per-device outcomes when relevant, and an aggregate result for group actions without displaying a persistent last-successful-refresh timestamp in the control cards.

#### Scenario: Refresh succeeds
- **WHEN** a device status refresh succeeds
- **THEN** the application updates the confirmed device state and does not add a persistent last-refresh subtitle to the control card

#### Scenario: Group operation has mixed results
- **WHEN** some devices succeed and others fail in a group operation
- **THEN** the application shows each device's outcome where that device is listed and an aggregate success and failure summary on Home

### Requirement: Keep the interface usable during Bluetooth work
Bluetooth operations SHALL run without blocking dashboard interaction rendering, and the interface SHALL provide navigation between dashboard and device settings.

#### Scenario: Bluetooth operation is in progress
- **WHEN** a scan, refresh, or control operation is active
- **THEN** the interface remains responsive and displays progress for the affected operation

### Requirement: Navigate between Home, Devices, and Settings
The application SHALL provide persistent, clearly labeled top-level navigation between Home, Devices, and Settings and identify the selected destination.

#### Scenario: User changes destinations
- **WHEN** the user selects Home, Devices, or Settings
- **THEN** the corresponding destination is shown and its navigation item is visibly and accessibly selected

### Requirement: Follow system appearance preferences
The application SHALL support light and dark appearance based on the Android system theme.

#### Scenario: System theme changes
- **WHEN** the system appearance preference changes
- **THEN** the application presents an accessible light or dark color scheme consistent with that preference
