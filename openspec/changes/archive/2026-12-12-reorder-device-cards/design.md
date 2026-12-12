# Design

## Context

See proposal.md for motivation and specs/device-dashboard/spec.md for the behavior contract. `DevicesScreen` currently renders `state.devices` directly in a keyed `LazyColumn`. Saved mappings and their insertion order are stored together in Preferences DataStore, and the same mapping list drives group operations.

## Goals / Non-Goals

**Goals:**

- Keep the user's Devices presentation order independent from saved mapping order.
- Store order locally and apply it to the visible Devices list as mapping records change.
- Preserve card interactions and existing Home group-operation behavior.

**Non-Goals:**

- Synchronize order across installations or accounts.
- Reorder Home's group card or change group operation sequencing.
- Add a reorder mode; the visible grip is the direct drag affordance.

## Decisions

- Store a separate ordered list of Bluetooth identifiers in the existing Preferences DataStore. This keeps presentation preference out of `SavedTionLiteDevice` and prevents a Devices-only choice from changing the order consumed by Home and group operations. If no order has been saved yet, use the existing mapping order.
- Expose order read/write through the local storage/repository path and pass the resolved order and reorder callback to `DevicesScreen`. Apply the stored identifiers to the current dashboard records: discard identifiers for removed mappings and append current mappings not yet present. A drag drop writes the resulting complete identifier list immediately.
- Keep add, rename, remap, and remove operations consistent with the separate order list. Adds naturally append as unmatched identifiers; rename does not affect identifiers; remap replaces the old identifier in its slot; remove filters it out. Update order and mappings under the existing mutation lock so remap/removal cannot leave dangling order entries.
- Add a visible, separately clickable/drag-target grip to each card header and use it as the only drag origin. Use stable Bluetooth identifiers as LazyColumn keys so card identity and in-flight UI state remain attached during movement. Keep drag recognition scoped to the grip so sliders, switches, buttons, and pull-to-refresh retain their current gestures.
- While a grip drag is active, visually distinguish its card and disable pull-to-refresh until the gesture ends or is cancelled.
- Implement reorder interaction with existing Compose Foundation pointer/list primitives if they support the required auto-scroll and item offset behavior; avoid a new dependency unless the current Compose APIs cannot provide a usable accessible drag interaction.

## Risks / Trade-offs

- [A drag gesture can conflict with nested card controls or pull-to-refresh] → Start dragging only from the visible grip and cover the interaction on the Devices list.
- [Mapping changes can leave stale order identifiers] → Reconcile order against current mappings and update the old-to-new identifier during remap.
- [Drag support can be difficult to operate with assistive technology] → Give the grip a descriptive accessibility label and expose move-up/move-down semantics or actions alongside touch dragging.
- [First launch has no explicit order preference] → Fall back to the pre-existing saved-device order until the user first reorders cards.

## Migration Plan

No migration is needed: the separate order key is optional. Existing installations continue to display saved devices in their current mapping order until a user chooses a new order. Reverting the feature leaves mappings and device operation state intact; the optional order preference can be ignored.
