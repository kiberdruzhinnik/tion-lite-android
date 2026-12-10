# Proposal

## Why

Home and Devices currently communicate unavailable controls differently: Home can show a default temperature and enabled controls before all device states are known, while Devices disables controls but still displays fallback values. Device cards also place status and error messages above the controls, making feedback harder to compare with Home's operation summary. Aligning these states will prevent commands based on unknown values and make feedback easier to find.

## What Changes

- Keep temperature and fan-speed controls disabled on both destinations until usable status data is available; display “–” for their values while data is unavailable.
- Require confirmed status from every mapped device before enabling Home group temperature and fan-speed controls.
- Preserve a visible button outline for disabled temperature increment and decrement actions.
- Place per-device status and error feedback at the bottom of each Devices card, after Heater and Power controls.
- Match the Devices empty-state Settings action shape and explanatory label to Home.
- Show the separator above Devices card feedback only when there is feedback to display.
- Add a manually dispatched GitHub Actions workflow that builds and uploads the debug APK for testing without release signing credentials.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `device-dashboard`: Define consistent unavailable/loading control states and the placement of device status and error feedback.

## Impact

- Affects `DashboardScreen` rendering for Home and Devices, including temperature and fan-speed values, enabled states, and feedback placement.
- Adds a manual-only Android debug APK build workflow under `.github/workflows/`.
- Updates the `device-dashboard` behavioral specification. No protocol, persistence, or API changes are expected.
