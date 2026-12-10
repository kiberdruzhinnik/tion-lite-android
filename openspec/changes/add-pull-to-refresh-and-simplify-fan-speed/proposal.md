# Proposal

## Why

The dashboard repeats the current fan speed in text even though the selected speed button already communicates it. Users also have to find explicit action buttons to refresh device state or scan nearby devices, so standard pull-to-refresh gestures would make those operations quicker to reach.

## What Changes

- Remove the current speed number beside “Fan speed” on Home and Devices while retaining the selected fan-speed button as the value indicator.
- Add pull-to-refresh on Home and Devices to refresh all mapped devices.
- Add pull-to-refresh on Settings to start a nearby-device scan through the existing permission flow.
- Ignore pull-to-refresh on Settings while a scan is already running.
- Keep scan progress feedback on the action that started it: Settings pull shows the pull indicator and changes the Scan button to “Scanning…” with its Bluetooth icon; tapping Scan changes the button to “Scanning…” with inline progress. Keep the Scan and Scanning button geometry the same.
- Match Home card typography to the Devices card, using Devices as the reference; keep each Refresh button the same width when its label changes to “Refreshing…”.
- Match Home group-operation summary text to the Devices card feedback typography so Home status lines do not appear larger.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `device-dashboard`: remove redundant fan-speed text and support pull-to-refresh of all mapped devices on Home and Devices.
- `ble-device-management`: support starting a nearby-device scan with Settings pull-to-refresh, respecting scan permissions and ignoring the gesture during an active scan.

## Impact

Affected areas are the Compose Home, Devices, and Settings screens and their existing ViewModel callbacks. No protocol or persistence changes are expected; refresh, scan, permission, and operation feedback behavior will reuse existing operations.
