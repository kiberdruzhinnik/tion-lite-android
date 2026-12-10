# Design

## Context

See proposal.md for motivation. `MainActivity` hosts the top-level Home, Devices, and Settings destinations. Settings mapping is launched from the ViewModel as a coroutine and reports progress and completion through dashboard state. Exploration found no explicit navigation disablement tied to mapping, and the report was intermittent, so the implementation should identify the failure mechanism before changing navigation behavior.

## Goals / Non-Goals

**Goals:**
- Keep top-level navigation taps actionable while add/remap communication tests run and after they complete.
- Add regression coverage for navigating from Settings to Home and Devices during and after mapping.
- Fix the concrete cause if investigation finds blocking work, touch interception, or a route/state restoration defect.

**Non-Goals:**
- Change device discovery, communication-test, persistence, or mapping semantics.
- Change the navigation destinations or introduce a new navigation framework.

## Decisions

- Start with a regression test around the existing navigation flow and mapping progress states. The issue is not currently reproducible, and changing route management without a failing case could conceal the cause or introduce back-stack regressions.
- Inspect the mapping operation and screen composition for main-thread blocking and pointer interception while exercising navigation. Bluetooth work is coroutine-based in the current ViewModel/client path, but the end-to-end user report warrants verifying the actual UI interaction.
- Preserve the existing navigation model unless the regression test demonstrates a route restoration defect. A targeted correction is lower risk than replacing the shared bottom navigation behavior used by all destinations.

## Risks / Trade-offs

- [The original failure may remain intermittent and escape automated reproduction] -> Cover navigation during and after the operation, verify selected destination and visible screen, and retain a manual device check if automation cannot reproduce the timing.
- [A test may prove route selection changes without detecting a visually covered destination] -> Assert both selected navigation item and destination content.

## Migration Plan

No data or API migration is expected. Keep the fix within the existing Android navigation and mapping flow; reverting the UI correction restores the previous behavior.

## Investigation Results

The two `MainNavigationTest` cases passed: they switch from Settings to Home and Devices with mapping in progress, then after a successful-save state, and assert the selected tab and destination content. Source inspection found that mapping uses a `viewModelScope` coroutine and does not disable or intercept the top-level navigation. The original failure was not reproduced, so no navigation behavior change is justified by the available evidence. A real-screen follow-up run could not complete because the API 37 emulator's QEMU threads hung and the device disconnected. The full UI suite stopped after 20 of 30 tests; the two new navigation tests had passed before the disconnect.
