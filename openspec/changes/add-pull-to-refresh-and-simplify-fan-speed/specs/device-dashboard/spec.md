# Spec Delta

## ADDED Requirements

### Requirement: Indicate current fan speed through the selected control
The Home and Devices cards SHALL indicate the current fan speed through the selected speed button without repeating its number beside the “Fan speed” label.

#### Scenario: User views a device with confirmed status
- **WHEN** Home or Devices displays a device with confirmed fan-speed status
- **THEN** the corresponding fan-speed button is selected and the “Fan speed” label has no adjacent numeric value

#### Scenario: User views a device without confirmed status
- **WHEN** Home or Devices displays a device whose status is unknown
- **THEN** no fan-speed button is selected and the “Fan speed” label has no adjacent numeric placeholder

### Requirement: Refresh all mapped devices with pull-to-refresh
Home and Devices SHALL refresh the status of all mapped devices when the user performs a pull-to-refresh gesture on the destination.

#### Scenario: User pulls to refresh Home
- **WHEN** the user performs pull-to-refresh on Home
- **THEN** the application refreshes every mapped device and shows the existing operation progress and outcomes

#### Scenario: User pulls to refresh Devices
- **WHEN** the user performs pull-to-refresh on Devices
- **THEN** the application refreshes every mapped device and shows the existing operation progress and outcomes

#### Scenario: A group operation is already running
- **WHEN** the user performs pull-to-refresh on Home or Devices while a group operation is running
- **THEN** the gesture does not start another group operation
