# Tasks

## 1. Dashboard Controls

- [x] 1.1 Add visible vertical spacing between the two fan-speed button rows; verify a Compose UI layout assertion shows a positive gap between the row bounds.
- [x] 1.2 Add heater and power vector icons while retaining text labels and accessible control semantics; verify both controls remain labeled and render the expected icons in the dashboard UI.
- [x] 1.3 Change Home and Devices refresh actions to outlined buttons while preserving their callbacks and progress states; verify each refresh action remains clickable and visually matches the reference.
- [x] 1.4 Align Heater and Power icons, single-line labels, and switches in group and individual device cards while keeping mixed-state accessibility intact.
- [x] 1.5 Apply compact 8 dp corners and reference-like label padding to dashboard fan-speed, temperature-step, and refresh buttons.
- [x] 1.6 Center Heater and Power icon-label-switch groups in their equal footer areas on group and individual device cards.
- [x] 1.7 Add aligned dividers between the header and Temperature section, and between Fan speed and the Heater/Power footer.
- [x] 1.8 Add visible spacing between Heater/Power labels and their switches without disturbing centered footer alignment.
- [x] 1.9 Render temperature decrement and increment actions as padded buttons while preserving their bounds and enabled behavior.
- [x] 1.10 Bind the slider thumb to the local preview so it follows drag updates; send the displayed rounded temperature only on handle release.

## 2. Settings Presentation

- [x] 2.1 Add a Bluetooth scan icon and device icons to saved-device entries using local vector assets; verify scan and saved-device labels/details remain visible and their icons render in the Settings UI.
- [x] 2.2 Add top content padding to the Settings list while retaining the existing safe-drawing inset; verify the first section has the same top breathing room as Home and Devices without entering the status bar.
- [x] 2.3 Apply compact 8 dp corners and clear content padding to Settings action buttons.
- [x] 2.4 Make the Scan action content-sized and keep its 18 dp progress indicator and scanning label inline within the button.
- [x] 2.5 Present Remap room as an outlined button while preserving the current mapping callback and behavior.
- [x] 2.6 Widen the Scan button with equal left/right padding and center its icon-label group while keeping scanning feedback inline.
- [x] 2.7 Add consistent vertical spacing between content elements and actions in discovered-device and saved-device cards.
- [x] 2.8 Present Remove mapping as an outlined button while preserving its existing callback and behavior.
- [x] 2.9 Center the Nearby devices title and Scan button with equal top and bottom card insets when no feedback content is visible.

## 3. Integration Review

- [x] 3.1 Review Home, Devices, and Settings against the supplied light and dark references at compact width and large text scale; verify controls remain separated, legible, and reachable.
- [x] 3.2 Build the debug variant from the redesign merge or a descendant and verify the updated screens and vector resources compile together.
- [x] 3.3 Review Home, Devices, and Settings against the new references in light and dark themes, including the scanning state and compact-width label alignment.
