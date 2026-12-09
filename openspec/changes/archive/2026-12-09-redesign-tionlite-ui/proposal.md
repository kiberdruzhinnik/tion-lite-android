# Proposal

## Why

The current app combines whole-home and per-device controls on Dashboard and exposes device discovery and mapping without the clear three-destination structure in the approved mockups. Implementing the approved Material 3 redesign will make the primary all-room controls, individual device management, and device setup easier to find while retaining the existing Bluetooth behavior.

## What Changes

- Add persistent Material 3 navigation for Home, Devices, and Settings, adapting to available window width.
- Make Home a single “All rooms” control card for temperature, fan speed, heater, and power.
- Move individual device controls into a Devices destination with distinct cards for each saved device.
- Add a visible “Refresh” action on the right side of each control-card title row: All rooms refreshes all mapped devices, and each Devices card refreshes its own device.
- Keep the control cards focused on the approved mockup content; show operation progress and errors when relevant without adding persistent telemetry or refresh-time subtitles.
- Restructure Settings into clearly separated Nearby devices and Saved devices sections; remove its page heading and back button while retaining scan, test/add, remap, rename, and remove actions.
- Remove sound and indicator-light controls from the UI while preserving existing protocol and device behavior.
- Apply Material 3 light and dark color roles with the existing system appearance preference and visually distinct tonal surfaces for cards and sections.
- Keep screenshots of the approved light and dark mockups with the change as implementation references.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `device-dashboard`: Separate all-room controls on Home from individual device controls on Devices; add the three-destination navigation model.
- `ble-device-management`: Present nearby discovery and saved mappings in distinct Settings sections while preserving mapping operations.
- `tion-lite-control`: Limit visible controls to temperature, fan speed, heater, and power; retain sound and indicator-light support outside the redesigned user interface.

## Impact

- Android UI: `MainActivity.kt`, `DashboardScreen.kt`, `DeviceSettingsScreen.kt`, and a new per-device Devices screen.
- Existing view-model, repository, Bluetooth scanning, and control operations remain the source of device state and actions.
- Mockup references: `references/home-light.png`, `references/devices-light.png`, `references/settings-light.png`, and the corresponding `*-dark.png` screenshots.
