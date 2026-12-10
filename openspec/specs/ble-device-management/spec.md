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

### Requirement: Identify the scan action with an icon
The Settings destination SHALL show a recognizable Bluetooth scan icon with the scan action while retaining its text label.

#### Scenario: User views the nearby-device scan action
- **WHEN** Settings is ready to scan for nearby Tion Lite devices
- **THEN** the scan button displays a Bluetooth scan icon and a readable text label

### Requirement: Identify saved devices with an icon
The Settings destination SHALL show a recognizable device icon with each saved device entry while keeping the device name and mapping details readable.

#### Scenario: User views saved device mappings
- **WHEN** one or more mappings are shown in Settings
- **THEN** each saved-device entry includes a device icon and preserves its name and management actions

### Requirement: Keep Settings content clear of the system status bar
The Settings destination SHALL provide top content spacing consistent with the other primary destinations while respecting the system status-bar inset.

#### Scenario: User opens Settings
- **WHEN** the Settings destination is displayed
- **THEN** its first content section begins below the status bar with top breathing room consistent with Home and Devices

### Requirement: Give Settings buttons compact shapes and clear padding
Settings action buttons, including Remove mapping, SHALL use compact rounded corners and enough content padding to keep labels inset from their borders, matching the supplied reference. Remove mapping SHALL use an outlined-button affordance.

#### Scenario: User views Settings actions
- **WHEN** scan, add, rename, save, or remap actions are displayed
- **THEN** each action has a visible button affordance with compact corners and readable label padding
- **AND** Remove mapping appears as an outlined button and retains its current behavior

### Requirement: Keep Scan compact while scanning
The Scan button SHALL size to its icon and label with equal horizontal padding on both sides, center the icon-label group, and keep its scanning indicator inline and no larger than the button's icon.

#### Scenario: User starts a scan
- **WHEN** Settings is scanning for nearby devices
- **THEN** a compact inline progress indicator and the Scanning label remain inside the same Scan button without increasing its width beyond its content

### Requirement: Space Settings device-card content
Discovered-device and saved-device cards SHALL separate their content fields and action rows with consistent vertical spacing so controls do not appear crowded together.

#### Scenario: User manages a device in Settings
- **WHEN** a discovered or saved device card displays fields and actions
- **THEN** the fields and action buttons have visible spacing between them, consistent with the device-card layout

### Requirement: Balance the Nearby devices card header inset
The Nearby devices title and Scan button SHALL be centered on the same vertical axis within their card header, with equal top and bottom content insets when no scan feedback is shown.

#### Scenario: User opens Settings with no scan feedback
- **WHEN** the Nearby devices card displays only its title and Scan button
- **THEN** the header row is vertically centered and the top and bottom card insets are equal

### Requirement: Present Remap room as a button
The discovered-device mapping action SHALL present Remap room as a button with the same clear affordance as other outlined Settings actions and preserve its existing mapping behavior.

#### Scenario: User maps a discovered device to a saved room
- **WHEN** a compatible discovered device can be remapped
- **THEN** Remap room is displayed as a button beside Add new device and invokes the existing remap action

### Requirement: Start a nearby-device scan with Settings pull-to-refresh
Settings SHALL start a nearby-device scan when the user performs pull-to-refresh, using the same permission handling as the Scan action. The Scan button SHALL retain the same size in idle and scanning states. Both scan entry points SHALL change its label to “Scanning…”; the button SHALL retain the Bluetooth icon for pull-started scans and show inline progress for button-started scans. The pull-to-refresh indicator SHALL animate only for pull-started scans.

#### Scenario: User pulls to scan with permissions granted
- **WHEN** the user performs pull-to-refresh on Settings and scan permissions are granted
- **THEN** the application starts a nearby-device scan and shows the pull-to-refresh indicator and scan results
- **AND** the Scan button changes its label to “Scanning…” while retaining the Bluetooth icon without inline progress animation
- **AND** the Scan button keeps the same size as its idle state

#### Scenario: User starts a scan with the Scan button
- **WHEN** the user taps Scan and scan permissions are granted
- **THEN** the Scan button changes its label to “Scanning…” and shows its inline scanning progress until the scan completes
- **AND** the pull-to-refresh indicator does not animate
- **AND** the Scan button keeps the same size as its idle state

#### Scenario: User pulls to scan without required permissions
- **WHEN** the user performs pull-to-refresh on Settings and required scan permissions are missing
- **THEN** the application requests those permissions using the existing scan permission flow

#### Scenario: A scan is already running
- **WHEN** the user performs pull-to-refresh on Settings while a scan is running
- **THEN** the gesture is ignored and does not start another scan
