# Spec Delta

## ADDED Requirements

### Requirement: Separate nearby discovery from saved mappings in Settings
The Settings destination SHALL present nearby device discovery and saved device mappings as separately titled, visually distinct sections, with nearby discovery before saved mappings.

#### Scenario: User opens Settings
- **WHEN** the user opens Settings
- **THEN** the page shows a Nearby devices section and a Saved devices section when mappings exist
- **AND** each section is visually distinct from the page and from the other section
- **AND** global navigation replaces a page-level back control and heading

#### Scenario: A compatible device is found
- **WHEN** a scan finds a compatible Tion Lite device
- **THEN** the device and its add or remap actions appear in Nearby devices
- **AND** existing mappings and their rename or removal actions remain in Saved devices
