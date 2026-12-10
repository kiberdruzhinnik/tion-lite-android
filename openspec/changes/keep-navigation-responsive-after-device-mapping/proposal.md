# Proposal

## Why

After adding or mapping a device in Settings, a user reported that Home stopped responding to taps while Settings remained selected. The issue was intermittent and tab switching later worked, so the cause is unknown; users still need predictable navigation during and immediately after the Bluetooth communication test used for mapping.

## What Changes

- Require top-level navigation to remain responsive while a device is being tested, added, or remapped, and after the operation completes.
- Add focused coverage for switching to Home and Devices during and after device mapping, including the selected-tab state.
- Investigate and address any UI-thread blocking, pointer interception, or navigation state restoration issue found in the mapping flow.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `device-dashboard`: clarify that top-level navigation remains usable during device mapping communication tests and after add/remap completion.

## Impact

Likely areas are `MainActivity` top-level navigation, Settings mapping UI, and the ViewModel/device communication test flow. No API or dependency change is expected. The reported issue was not reproducible during exploration, so implementation should first establish a regression path around mapping and tab selection.
