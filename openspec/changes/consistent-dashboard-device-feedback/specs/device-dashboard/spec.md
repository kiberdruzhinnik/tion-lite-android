# Spec Delta

## ADDED Requirements

### Requirement: Wait for confirmed status before temperature and fan controls
Home and Devices SHALL keep temperature and fan-speed controls disabled until the status required by that destination is available.

#### Scenario: Individual device status is unknown
- **WHEN** a device has no confirmed status
- **THEN** its temperature and fan-speed controls are disabled and their displayed values are “–”
- **AND** its temperature decrement and increment buttons retain a visible button outline while disabled

#### Scenario: Home group status is incomplete
- **WHEN** at least one mapped device has no confirmed status
- **THEN** Home disables temperature and fan-speed controls and displays “–” for both values

#### Scenario: Required status becomes available
- **WHEN** a device has confirmed status, or every mapped device has confirmed status on Home
- **THEN** the corresponding temperature and fan-speed controls become available and display values derived from that status

### Requirement: Place individual device status and error feedback at the card bottom
Each Devices card SHALL present its operation, status, and error feedback after the Heater and Power controls.

#### Scenario: Device card has status or operation feedback
- **WHEN** a Devices card shows loading, freshness, operation, or error feedback
- **THEN** that feedback appears at the bottom of the card, after the Heater and Power controls
