# ble-device-management Specification

## Purpose

Lets users discover Tion Lite breezers, confirm communication, and maintain named device mappings locally on an Android phone.

## Requirements

### Requirement: Discover compatible Tion Lite devices
The application SHALL scan for nearby devices identified as Tion Lite and show each matching device's display name, Android Bluetooth identifier, and signal strength when available.

#### Scenario: Nearby compatible device is found
- **WHEN** the user grants scan permission and starts a scan
- **THEN** the application lists discovered Tion Lite devices with available name, identifier, and RSSI

#### Scenario: Scan finds no compatible devices
- **WHEN** a scan completes without a matching device
- **THEN** the application reports that no compatible device was found and allows another scan

### Requirement: Request Bluetooth permissions only for required operations
The application SHALL explain and request the Android Bluetooth permissions needed for scanning and communicating, with behavior appropriate to the device's Android API level.

#### Scenario: Permission is denied
- **WHEN** the user denies a permission required for the requested Bluetooth operation
- **THEN** the application explains which function is unavailable and offers the system permission flow where permitted

### Requirement: Test communication before saving a device
The application SHALL perform a Tion Lite status communication test for a discovered device before adding or remapping it as a saved device.

#### Scenario: Communication test succeeds
- **WHEN** the user selects a discovered device and the status exchange succeeds
- **THEN** the application allows the user to assign a custom name and save the mapping

#### Scenario: Communication test fails
- **WHEN** the selected device cannot complete a valid status exchange
- **THEN** the application reports the failure and does not save the new or replacement mapping

### Requirement: Persist named Android device mappings
The application SHALL support any number of saved Tion Lite devices with a non-empty custom name, model type, and Android-compatible Bluetooth identifier, and SHALL retain mappings across application launches.

#### Scenario: Add and reload a mapping
- **WHEN** the user saves a successfully tested device with a valid custom name
- **THEN** the device appears in saved devices after the application is restarted

#### Scenario: Duplicate assignment is attempted
- **WHEN** the user assigns an Android Bluetooth identifier already mapped to another saved device
- **THEN** the application rejects the duplicate assignment and identifies the existing mapping

### Requirement: Manage saved device mappings
The application SHALL let users rename, remap, and remove saved devices without deleting Android Bluetooth bonds.

#### Scenario: Rename a saved device
- **WHEN** the user saves a non-empty replacement name for a mapped device
- **THEN** the new name is shown wherever that device is listed

#### Scenario: Remove a saved device
- **WHEN** the user removes a mapping
- **THEN** the application removes its local mapping while leaving the system Bluetooth bond intact

### Requirement: Use Android device identity
The application SHALL store and resolve devices using Android-provided Bluetooth identity and SHALL NOT depend on macOS CoreBluetooth UUIDs or identifiers from the reference configuration.

#### Scenario: A mapping is created on Android
- **WHEN** the user saves a discovered breezer
- **THEN** the mapping uses the Android Bluetooth identifier obtained for that device

### Requirement: Operate offline without an account
Device discovery, mapping, testing, and control SHALL work without account creation, cloud services, Google Play Services, or internet access.

#### Scenario: Phone has no internet connection
- **WHEN** the user uses device management while offline
- **THEN** all available Bluetooth and local mapping functions remain usable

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
