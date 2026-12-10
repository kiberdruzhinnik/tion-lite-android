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

### Requirement: Keep Home and Devices card presentation consistent
The Home group card SHALL use the same typography styles and sizes as the corresponding content on the Devices page, using the Devices card as the reference. Refresh buttons on Home and Devices SHALL retain the same width when their label changes between “Refresh” and “Refreshing…”.

#### Scenario: User compares Home and Devices card typography
- **WHEN** the user views the same room name and device controls on Home and Devices
- **THEN** the card title and shared control labels use the same typography styles and sizes

#### Scenario: A refresh starts from Home or Devices
- **WHEN** a refresh button changes its label from “Refresh” to “Refreshing…” on either page
- **THEN** the button retains its idle-state width

#### Scenario: Home shows a group-operation result
- **WHEN** Home displays a group-operation summary beside corresponding device feedback on Devices
- **THEN** the summary text uses the same body typography size as the Devices feedback text

### Requirement: Omit stale-state-only card feedback
Device cards SHALL NOT display a standalone “Showing last confirmed state” label when rendering a stale confirmed status. Active operation feedback and error messages SHALL remain visible.

#### Scenario: Device status is stale without an active operation or error
- **WHEN** a device card displays its last confirmed status with stale freshness and no active operation or error
- **THEN** the card does not display a stale-state label

#### Scenario: Device status is stale during an operation
- **WHEN** a device card displays its last confirmed status while an operation is active
- **THEN** the operation feedback remains visible and no stale-state label is displayed
