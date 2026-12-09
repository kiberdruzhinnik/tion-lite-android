# Tasks

## 1. Shared Navigation and Device Route

- [x] 1.1 Add shared Material 3 navigation for Home, Devices, and Settings, with selected-state semantics and bottom navigation on compact windows plus a rail on expanded windows.
- [x] 1.2 Add the Devices route and connect it to the existing dashboard state and per-device refresh/control callbacks without creating a second state owner.

## 2. Home and Individual Device Controls

- [x] 2.1 Extract or expose the existing per-device control card for reuse on Devices while retaining confirmed, pending, stale, unavailable, and error state behavior.
- [x] 2.2 Implement Devices cards with the saved room name, temperature slider and +/- controls, mutually exclusive fan-speed choices 1–6, and heater and power switches.
- [x] 2.3 Add a right-aligned “Refresh” button on each Devices card title row and connect it to refresh only that device, retaining pending/error feedback.
- [x] 2.4 Reduce Home to the fixed All rooms card with group temperature, fan-speed, heater, and power controls; add a right-aligned “Refresh” button on its title row that refreshes every mapped device; remove individual device cards and retain group-operation progress and result feedback.
- [x] 2.5 Remove sound, indicator-light, extended telemetry, and persistent refresh-time UI from Home and Devices while preserving model and protocol fields.

## 3. Settings Device Management

- [x] 3.1 Remove the Settings page heading and back control; keep the shared navigation as the route-level way to leave Settings.
- [x] 3.2 Reorganize Settings into a Nearby devices section followed by Saved devices, retaining permission, scan, empty, error, add/test, remap, rename, and remove flows.

## 4. Material 3 Styling and Semantics

- [x] 4.1 Apply role-based tonal surfaces and visible outlineVariant boundaries to device cards and the Nearby/Saved sections in both system themes.
- [x] 4.2 Keep controls at Material touch-target sizes, expose selected fan speed and control values to accessibility services, and preserve readable layouts with large text and compact widths.

## 5. Integration Review

- [x] 5.1 Build the Android debug variant to confirm the Material 3 navigation and screen changes compile.
- [x] 5.2 Review Home, Devices, and Settings in system light and dark modes against the six attached mockup screenshots, including compact and expanded window layouts.
