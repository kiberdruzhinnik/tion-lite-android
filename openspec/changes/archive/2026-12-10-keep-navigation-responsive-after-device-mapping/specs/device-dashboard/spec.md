# Spec Delta

## MODIFIED Requirements

### Requirement: Keep the interface usable during Bluetooth work
Bluetooth operations, including device mapping communication tests, SHALL run without blocking dashboard interaction rendering, and the interface SHALL provide navigation between dashboard and device settings.

#### Scenario: Bluetooth operation is in progress
- **WHEN** a scan, refresh, control operation, or mapping communication test is active
- **THEN** the interface remains responsive and displays progress for the affected operation

#### Scenario: User navigates during device mapping
- **WHEN** the user selects Home or Devices while a discovered device is being tested for addition or remapping
- **THEN** the selected destination is shown and its navigation item is visibly and accessibly selected

#### Scenario: User navigates after device mapping
- **WHEN** an add or remap operation completes successfully
- **THEN** the user can select Home or Devices from Settings and the selected destination is shown
