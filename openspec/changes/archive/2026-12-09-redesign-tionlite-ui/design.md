# Design

## Context

See `proposal.md` for motivation and `specs/` for user-visible requirements. `MainActivity` currently exposes Dashboard and Settings routes inside a `NavHost`. `DashboardScreen` owns the all-device group controls and private per-device cards. `DeviceSettingsScreen` owns Bluetooth permission, scan, discovered-device add/remap, and saved-device rename/remove interactions. `TionLiteDashboardState` already provides each saved device's confirmed status, freshness, action, and error state. The existing Material 3 dependency is BOM-managed, and `TionLiteTheme` already selects the default light or dark scheme from the Android system appearance.

The six screenshots below are the approved reference layouts. Dark-theme Superdesign previews are also linked: [Home](https://p.superdesign.dev/draft/412d5f28-0dd8-40f0-8122-abc037d500fd), [Devices](https://p.superdesign.dev/draft/f15ca863-6727-43f0-92f9-3be0a1607d04), and [Settings](https://p.superdesign.dev/draft/665016e3-590e-4363-b4bf-a1a6297d2bf4). Light previews: [Home](https://p.superdesign.dev/draft/3d8b672e-41f7-4394-9854-31e126891434), [Devices](https://p.superdesign.dev/draft/b5c0a9b1-0734-415e-aadf-dcc668ecad3c), and [Settings](https://p.superdesign.dev/draft/b091758a-1162-437c-a5a5-e206b5b5977b).

The attached screenshots preserve the approved base layouts. The later-approved refresh action is an additive update represented in the Home and Devices Superdesign drafts: place a visible “Refresh” button at the right end of every card title row, with the title remaining at the left. “All rooms” refreshes all mapped devices; a device card refreshes only its device.

### Home — Light

![Approved Home light mockup](references/home-light.png)

### Home — Dark

![Approved Home dark mockup](references/home-dark.png)

### Devices — Light

![Approved Devices light mockup](references/devices-light.png)

### Devices — Dark

![Approved Devices dark mockup](references/devices-dark.png)

### Settings — Light

![Approved Settings light mockup](references/settings-light.png)

### Settings — Dark

![Approved Settings dark mockup](references/settings-dark.png)

## Goals / Non-Goals

**Goals:**

- Keep BLE state and operations owned by the existing view model and repository while changing only the screen organization.
- Reuse the current per-device control behavior on a dedicated Devices destination and keep Home focused on group actions.
- Use Material 3 `NavigationBar` on compact windows and `NavigationRail` on expanded windows, with the selected destination reflected in navigation semantics.
- Give device cards and Settings sections a `surfaceContainer` fill and `outlineVariant` boundary, and use the existing Material 3 light/dark schemes.
- Keep the 1–6 fan speed choice mutually exclusive and retain visible/accessible selected state.

**Non-Goals:**

- Change the BLE protocol, control verification, group-operation sequencing, permission policy, local device persistence, or device-mapping semantics.
- Add runtime wallpaper-derived color generation or a new UI dependency; the approved references use the existing Material 3 default purple roles.
- Add new device telemetry or expose sound/indicator-light controls.

## Decisions

1. **Put shared navigation around the route content in `MainActivity`.** Add a Devices destination and keep the navigation scaffold above the existing route content so it remains persistent through Home, Devices, and Settings. Use a bottom bar for compact windows and a rail for expanded windows. This avoids duplicating navigation in each screen and keeps Settings free of its old back/title row. The alternative—placing navigation in each screen—would duplicate selected-state logic and make transitions inconsistent.

2. **Separate aggregate and individual controls by route, not by backend state.** Home continues to use the existing group callbacks and shows only the All rooms card. Devices receives the existing list of `DeviceDashboardState` entries and individual callbacks. Extract or expose the per-device card and control primitives so both routes use the same verified-state, pending, stale, and error behavior. This avoids adding another state owner or duplicating Bluetooth commands.

   Put a text “Refresh” button on the right side of each card's title row. Wire the Home action to the existing refresh-all callback and each Devices action to the corresponding device refresh callback. Keep actions at least 48 dp high and show the existing pending/error feedback for the affected operation.

3. **Keep Settings interactions and reorder their presentation.** Retain permission requests, scan status, discovered device testing, add/remap, and saved-device rename/remove callbacks. Place discovery in the Nearby devices card before the Saved devices card; remove the page-level heading/back row because global navigation replaces it. Keep empty, permission, scan, and error states adjacent to the section they describe.

4. **Use Material 3 role-driven containers and controls.** Keep `TionLiteTheme`'s system light/dark selection and default schemes. Use `surfaceContainer` and `outlineVariant` for distinct device and Settings cards, Material 3 switches for heater/power, sliders for temperature, and mutually exclusive Material 3 button choices for fan speed. The alternative of retaining the current same-as-page card surface was rejected because the approved designs require visible card boundaries in both themes.

5. **Keep status data in the model but out of the default control-card layout.** Do not remove telemetry, timestamps, sound, or indicator-light fields from status and setting models; they may still be needed for protocol behavior and preserving unrelated values. Render concise pending/error feedback only when relevant, without persistent telemetry or last-refresh subtitles. This keeps the user-facing scope narrow without changing device communication.

## Risks / Trade-offs

- [Moving per-device cards may accidentally change verified-state behavior] → Reuse the existing card logic and `DeviceDashboardState`; do not derive displayed confirmed values from pending control drafts.
- [Persistent navigation reduces vertical room on phones] → Use the standard compact Material 3 navigation bar, respect system insets, and keep scroll content padded above it.
- [Hiding sound and indicator-light controls removes direct access to those settings] → Keep the protocol fields intact and preserve them during unrelated changes, as required by the existing control behavior.
- [Tonal card separation may be subtle under user font scaling or contrast settings] → Use both `surfaceContainer` and `outlineVariant`, keep section spacing, and verify light and dark modes at compact and expanded widths.

## Migration Plan

No persisted data or protocol migration is required. Introduce the shared navigation and Devices route, move the existing per-device UI to that route, then reduce Home to group controls and reorganize Settings. Rollback is a UI-only code revert; saved device mappings remain unchanged.
