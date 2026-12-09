# Spec Delta

## MODIFIED Requirements

### Requirement: Control supported individual settings
The application SHALL provide user-facing controls for power, fan speed from 1 through 6, target supply-air temperature from 0 through 25°C in 1°C increments, and heater enablement. It SHALL NOT expose sound or indicator-light controls in the redesigned user interface.

#### Scenario: Set fan speed
- **WHEN** the user requests a fan speed from 1 through 6
- **THEN** the application sends that speed and requests power on as the reference controller does

#### Scenario: Set target supply-air temperature
- **WHEN** the user requests a target from 0 through 25°C
- **THEN** the application sends the target and identifies it as target supply-air temperature

#### Scenario: Hide sound and indicator-light controls
- **WHEN** the user views Home or an individual device card
- **THEN** the application exposes controls for temperature, fan speed, heater, and power only
- **AND** it does not expose sound or indicator-light controls

#### Scenario: Reject unsupported setting values
- **WHEN** the user attempts to submit an out-of-range speed or temperature
- **THEN** the application rejects the value before sending a BLE command
