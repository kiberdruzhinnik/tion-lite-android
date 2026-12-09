# Spec Delta

## ADDED Requirements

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
