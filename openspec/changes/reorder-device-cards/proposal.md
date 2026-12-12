# Proposal

## Why

Users with multiple saved breezers cannot arrange the Devices page around their rooms or preferred access order. Letting users choose the card order and remembering it across app restarts makes frequently used devices easier to find.

## What Changes

- Allow users to reorder individual device cards on the Devices destination by dragging a visible grip.
- Persist the chosen order across app restarts, while leaving Home's All rooms group controls and saved-device behavior unchanged.
- Append newly added devices after the existing ordered cards; retain a device's position when its name changes.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `device-dashboard`: Specify draggable, persistent ordering for individual cards on Devices.

## Impact

- `DevicesScreen` and its list/card interaction in `app/src/main/java/app/tionlite/controller/ui/DashboardScreen.kt`.
- Local device persistence and dashboard state wiring, using the existing Preferences DataStore-backed storage in `app/src/main/java/app/tionlite/controller/device/DeviceStorage.kt`.
- Existing dashboard UI and repository persistence coverage; no new runtime dependency is assumed.
