# tion-lite-control Specification

## Purpose

Lets users inspect and control Tion Lite breezers over Bluetooth while preserving settings, confirming outcomes, and releasing devices after each operation.

## Requirements

### Requirement: Read Tion Lite status
The application SHALL retrieve and decode current Tion Lite state through its BLE service and characteristics and SHALL report a failed or incomplete response as an error rather than valid status.

#### Scenario: Valid status response arrives
- **WHEN** a status request receives a complete, valid response
- **THEN** the application returns the decoded state for that breezer

#### Scenario: Status response is incomplete or malformed
- **WHEN** the expected response does not arrive before the operation deadline or fails protocol validation
- **THEN** the application reports status as unavailable and does not present the response as current state

### Requirement: Control supported individual settings
The application SHALL provide user-facing controls for power, fan speed from 1 through 6, target supply-air temperature from 0 through 25°C in 1°C increments, and heater enablement. It SHALL NOT expose sound or indicator-light controls in the redesigned user interface.

#### Scenario: Set fan speed
- **WHEN** the user requests a fan speed from 1 through 6
- **THEN** the application sends that speed and requests power on as the reference controller does

#### Scenario: Set target supply-air temperature
- **WHEN** the user requests a target from 0 through 25°C
- **THEN** the application sends the target and identifies it as supply-air heating temperature

#### Scenario: Hide sound and indicator-light controls
- **WHEN** the user views Home or an individual device card
- **THEN** the application exposes controls for temperature, fan speed, heater, and power only
- **AND** it does not expose sound or indicator-light controls

#### Scenario: Reject unsupported setting values
- **WHEN** the user attempts to submit an out-of-range speed or temperature
- **THEN** the application rejects the value before sending a BLE command

### Requirement: Preserve unrelated settings during modification
The application SHALL read fresh device state before a modification and preserve all supported settings not explicitly changed by that operation.

#### Scenario: Change one setting while other settings are active
- **WHEN** the user changes one supported setting
- **THEN** the command retains the other supported settings from the fresh status response

### Requirement: Verify state-changing operations
The application SHALL read device state after a state-changing command and report success only when returned values match the requested setting.

#### Scenario: Device confirms the requested state
- **WHEN** a post-command status response matches the requested values
- **THEN** the operation is marked successful and the returned device state is displayed

#### Scenario: Device returns a different state
- **WHEN** a post-command status response differs from one or more requested values
- **THEN** the operation is reported as a mismatch with expected and actual values

### Requirement: Execute group operations sequentially and independently
The application SHALL execute a group operation against each saved device sequentially and SHALL continue to other devices after an individual failure.

#### Scenario: One device in a group operation fails
- **WHEN** a group command fails for one saved device
- **THEN** the application records that device's failure, continues with remaining devices, and shows per-device results with an aggregate summary

### Requirement: Release BLE resources after operations
The application SHALL serialize BLE operations and close its GATT connection after each device operation, including success, failure, timeout, and cancellation.

#### Scenario: Operation completes or exits exceptionally
- **WHEN** a device operation completes, fails, times out, or is cancelled
- **THEN** the application releases the connection and associated BLE resources

### Requirement: Handle occupied or unavailable devices
The application SHALL report temporary unavailability and SHALL NOT automatically delete Bluetooth bonds or retry indefinitely when another controller may be connected.

#### Scenario: Connection cannot be established
- **WHEN** the breezer cannot be reached or a connection attempt times out
- **THEN** the application reports a meaningful unavailable-device error and releases resources

#### Scenario: An operation has an ambiguous write timeout
- **WHEN** a write may have reached the breezer but its confirmation is not received
- **THEN** the application reads actual state before deciding whether to retry the command
