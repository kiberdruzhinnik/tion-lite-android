# Design

## Context

See `proposal.md` for motivation and `specs/` for the user-visible requirements. The target UI is the Material 3 redesign from commit `28bbc6b`, merged by `origin/main` at `d0960a2`. In that source, `FanSpeedControl` creates two rows with horizontal spacing but no vertical gap; refresh uses `TextButton`; `ControlSwitch` has no icon slot; and the Settings `LazyColumn` has no top content padding. The shared activity already applies the top safe-drawing inset. Existing drawable assets include airflow, home, and tune vectors, and the app has no separate Material icon dependency.

The checked-out `main` is behind the redesign merge. Implementation must first be based on the redesign source so that the screen structure and callbacks described here exist.

## Goals / Non-Goals

**Goals:**

- Match the supplied reference's control affordances while retaining the redesign's navigation and state behavior.
- Keep visual spacing reliable at compact widths and with larger text.
- Keep labels visible and accessible when icons are added.
- Use local resources and existing Material 3 components without adding a runtime dependency.

**Non-Goals:**

- Change destinations, BLE operations, device mappings, control semantics, or the confirmed/pending state model.
- Redesign unrelated card colors, typography, telemetry, or navigation behavior.

## Decisions

1. **Separate the two fan-speed rows vertically.** Add explicit vertical spacing between rows as well as the existing horizontal spacing. A fixed 8 dp gap follows the reference and prevents adjacent outlines from reading as one joined control. Avoid relying on button shape or border insets to create separation, since those can vary with component defaults.

2. **Use local vector drawables for missing icons.** Add or reuse vector assets for heater, power, and Bluetooth scanning; reuse the airflow icon for saved-device identity where it matches the reference. Keep the existing text labels and give the icons decorative semantics when the adjacent label already names the control. This avoids adding a dependency solely for a few glyphs and keeps light/dark tinting under the existing Material theme.

3. **Use an outlined Material button for refresh.** Replace the text-only treatment with an `OutlinedButton` in the existing title row, preserving the callback, enabled state, and refresh progress text. This matches the reference's visible button boundary while keeping the title and action in one card header.

4. **Add top content padding to Settings, not another status-bar inset.** Keep the shared `safeDrawing` top inset in the activity and add list content padding matching the other destinations. This gives Settings breathing room below the status bar without applying the inset twice or changing bottom navigation handling.

5. **Keep the existing behavior owners.** Make changes within the current dashboard and settings composables and shared layout. Reuse existing callbacks and state. Do not move scan, refresh, or control logic into a new component or state holder.

6. **Align Heater and Power controls as fixed, single-line groups.** Keep the two controls at equal width, but allocate each label only the space it needs and prevent wrapping. Display the concise labels “Heater” and “Power”; leave a clear gap between each label and switch, and expose mixed state through switch semantics so a longer suffix cannot shift the second control.

7. **Use compact button shapes with explicit label insets.** Apply a shared 8 dp corner shape to the action and fan-speed buttons, and set content padding where defaults leave labels too close to the edge. Keep buttons content-sized unless the reference shows a full-width action.

8. **Keep scanning feedback inside the compact Scan action.** Use a small progress indicator at the same 18 dp scale as the Bluetooth icon, inline with “Scanning…”. Keep the button width driven by its content, center the icon-label group, and use equal horizontal padding on both sides. Present Remap room as an outlined button beside Add new device and preserve the existing callback.

9. **Separate device-card sections with dividers.** Add a divider below the header row, before Temperature, and another between Fan speed and the Heater/Power footer. Keep consistent horizontal insets so the lines align with the card's content.

10. **Center footer control groups.** Center Heater and Power control groups in equal halves of the footer while keeping each icon, single-line label, and switch aligned as one group.

11. **Space Settings device-card contents.** Give discovered and saved device card columns consistent vertical spacing between their details, editable fields, mapping controls, and action rows. Retain horizontal spacing between adjacent action buttons. Use outlined buttons for secondary actions such as Remove mapping.

12. **Give temperature steps button affordance.** Render decrement and increment actions as compact outlined buttons with clear padding and retain the existing minimum/maximum enabled states.

13. **Keep the temperature thumb controlled by its local preview.** Bind the slider's value to the local draft so its thumb follows each drag update. Keep device-setting callbacks out of the drag handler and invoke the existing callback once on release, using the rounded value displayed in the preview.

14. **Balance the Nearby devices header insets.** Center the title and Scan action in one vertically aligned row. Use symmetric card padding and avoid an unconditional spacer below the row when no scan feedback exists.

## Risks / Trade-offs

- [A fixed gap may feel large on very narrow screens] → Use the same compact 8 dp spacing as the existing horizontal button spacing and keep each button weighted to the available width.
- [Icons can reduce room for text in compact controls] → Keep concise labels, use the reference-size icons, and verify at large font scale and narrow width.
- [Applying work on stale `main` would miss the redesigned screens] → Start implementation from the redesign merge at `origin/main` or an equivalent descendant before editing.

## Migration Plan

No data or protocol migration is required. Update the redesigned UI source and vector assets, then compare Home, Devices, and Settings with the supplied light and dark references. Rollback is a UI-only revert.
