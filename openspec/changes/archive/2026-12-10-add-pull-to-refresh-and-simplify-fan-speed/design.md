# Design

## Context

Home and Devices are Compose destinations backed by `LazyColumn`; Home already exposes a group refresh callback, and the ViewModel already implements sequential `refreshAll()`. Settings also uses a `LazyColumn`, with a screen-local permission check before calling the ViewModel scan action. See proposal.md for motivation and the capability deltas for required behavior.

## Goals / Non-Goals

**Goals:**

- Add a consistent pull gesture to each destination while retaining current explicit action buttons.
- Reuse existing refresh, scan, permission, and feedback paths.
- Keep the selected fan-speed button as the sole current-speed indicator.
- Avoid presenting a separate stale-state label when the card already shows the last confirmed control state; retain active-operation and error messages.
- Use a Material wind SVG as the source for the APK launcher mark and package it in Android's vector/adaptive icon resource format.
- Route opening Settings and selecting bottom tabs through the same saved-state navigation path, anchored to the graph's actual start destination.

**Non-Goals:**

- Change BLE protocol operations, sequencing, device persistence, or scan duration.
- Add a new refresh or scanning dependency.

## Decisions

- Use the public Material 3 `PullToRefreshBox` around each existing scrollable content region, with the default themed indicator. The resolved Material 3 1.5.0 API provides `enabled` and `threshold` parameters; no dependency or opt-in change is needed. This keeps the gesture tied to each destination's scroll position and preserves list behavior. A custom nested-scroll implementation was considered but would duplicate gesture and indicator handling.
- Wire both Home and Devices pull callbacks to the existing group refresh action. Drive the Material refresh indicator from the real group-operation state so it remains visible until the refresh completes. Devices keeps its per-card refresh buttons; the pull gesture is a separate all-devices action.
- Route Settings pull through the same permission gate used by the Scan button. Track whether the active scan was started by pull-to-refresh in screen-local state: `PullToRefreshBox` receives `isRefreshing` only for pull-started scans. Both scan states change the Scan button label to “Scanning…”; pull-started scans retain its Bluetooth icon, and button-started scans use inline progress. Reserve button content width for the longest state label so idle and scanning states have identical geometry. Keep both controls disabled against duplicate scans while `state.scanning` is true.
- Remove the text value from the shared fan-speed control and retain selection semantics on the chosen speed button. Unknown status is conveyed by having no selected button; no numeric placeholder is needed beside the label.
- Keep Home and Devices card typography coupled through shared title and control composables, using the Devices card as the visual reference. Reuse a shared refresh action button on both pages and reserve content width for “Refreshing…” so the idle and busy labels do not resize it.
- Exclude `DeviceFreshness.STALE` by itself from card feedback visibility and text. Freshness remains represented by the existing control state; active operation feedback and errors continue to render.
- Convert the Material wind SVG into an Android VectorDrawable for the adaptive launcher foreground. Use the app's dark surface with a lavender mark; the app's minimum Android version supports adaptive icons.
- Use the Devices card’s `bodySmall` style for the Home group-operation summary so status and feedback text has a consistent size between destinations.

## Risks / Trade-offs

- [Pull gestures can be less discoverable than buttons] → Keep the existing explicit Refresh and Scan buttons.
- [A scan may be requested while another non-scan Bluetooth operation is active] → Reuse the existing operation gate and scan failure/progress feedback; the gesture itself is suppressed during a scan, as required.
- [An incorrectly wired refresh state could hide or strand the indicator] → Derive indicator visibility from the existing operation state and cover completion and failure in UI tests.
- [The scan can finish or permission can be denied while pull-started state is set] → Clear the source flag when scanning completes or permission is denied.

## Migration Plan

No data migration is required. The behavior can be rolled back with the screen changes; existing manual refresh and scan actions remain available.
