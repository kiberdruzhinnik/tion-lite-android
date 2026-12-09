# Proposal

## Why

The Material 3 redesign screenshots reveal several visible gaps from the approved reference: fan buttons meet at the row boundary, key controls and device actions lack their reference icons, refresh looks like a text link, and Settings content begins too close to the top. These differences make the redesigned screens feel unfinished and reduce the visual consistency between destinations.

## What Changes

- Add vertical separation between fan-speed button rows so their touch targets and outlines remain distinct.
- Add the reference icons to heater and power controls, the scan action, and saved-device entries.
- Present refresh as a visible button consistent with the reference instead of a text-only action.
- Give the Settings list top content spacing consistent with Home and Devices while preserving system-bar insets.
- Align Heater and Power labels consistently with their icons and switches on group and individual device cards.
- Center the Heater and Power control groups within the card footer and separate card sections with reference-matched dividers.
- Add breathing room between Heater/Power labels and switches, and improve Scan button balance and Settings device-card spacing.
- Present Remove mapping with a clear outlined-button affordance like the other Settings actions.
- Give temperature step controls visible button affordances, commit slider changes only on release, and balance vertical insets in the Nearby devices card.
- Use compact button corners and sufficient label padding to match the supplied references across Home, Devices, and Settings.
- Keep the Settings Scan button content-sized with a bounded inline progress indicator, and show Remap room as a button.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `device-dashboard`: Require distinct fan-speed buttons, reference icons on heater/power controls, visible refresh buttons, and consistent top content spacing across destinations.
- `ble-device-management`: Require reference icons for scanning and saved-device entries.

## Impact

- UI: `DashboardScreen.kt`, `DeviceSettingsScreen.kt`, and the shared navigation/inset layout in `MainActivity.kt`.
- Assets: reuse or add local vector resources for the reference icons; no runtime icon dependency is assumed.
- Target baseline: the screenshots match the redesign implemented at commit `28bbc6b` and merged at `origin/main` (`d0960a2`). The checked-out `main` is currently behind that merge, so implementation should be based on the redesigned source.
- No BLE behavior, stored data, or device-control semantics change.
