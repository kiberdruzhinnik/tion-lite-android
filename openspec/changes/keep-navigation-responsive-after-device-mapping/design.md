# Design

## Context

See proposal.md for motivation. `MainActivity` hosts the top-level Home, Devices, and Settings destinations. Settings mapping is launched from the ViewModel as a coroutine and reports progress and completion through dashboard state. The user's latest report isolates a Home-specific route problem immediately after pairing; Devices still navigates successfully.

## Goals / Non-Goals

**Goals:**
- Keep top-level navigation taps actionable while add/remap communication tests run and after they complete.
- Add regression coverage for navigating from Settings to Home and Devices during and after mapping.
- Fix the concrete cause if investigation finds blocking work, touch interception, or a route/state restoration defect.

**Non-Goals:**
- Change device discovery, communication-test, persistence, or mapping semantics.
- Change the navigation destinations or introduce a new navigation framework.

## Decisions

- Use the actual Home, Devices, and Settings composables in regression tests for mapping progress and successful pairing. The previous placeholder tests were insufficient to exercise the reported screen.
- Inspect the mapping operation and screen composition for main-thread blocking and pointer interception while exercising navigation. Bluetooth work is coroutine-based in the current ViewModel/client path, but the end-to-end user report warrants verifying the actual UI interaction.
- Home is the graph's start destination and is already on the back stack when Settings is opened. Return to that existing entry with `popBackStack` when Home is selected; retain the current save/restore navigation behavior for the other destinations.

## Risks / Trade-offs

- [The original failure may remain intermittent and escape automated reproduction] -> Cover navigation during and after the operation, verify selected destination and visible screen, and retain a manual device check if automation cannot reproduce the timing.
- [A test may prove route selection changes without detecting a visually covered destination] -> Assert both selected navigation item and destination content.

## Migration Plan

No data or API migration is expected. Keep the fix within the existing Android navigation and mapping flow; reverting the UI correction restores the previous behavior.

## Investigation Results

The earlier regression tests used placeholder text for Home, Devices, and Settings; they did not render the actual pairing screen and therefore did not faithfully cover the reported interaction. The user has now reproduced the issue immediately after pairing: Home leaves Settings selected, while Devices navigates successfully. The Settings pairing UI does not disable the navigation bar, and the work runs in a ViewModel coroutine. The navigation handler treats Home like other destinations by navigating to the graph's start route with saved-state restoration, even though Home is already present on the back stack. Cover the real screens and use direct back-stack navigation for Home.
