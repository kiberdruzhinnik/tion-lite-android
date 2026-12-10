# Proposal

## Why

The All rooms card currently shows in-progress and error feedback between its header and temperature controls, while completed group results appear at the bottom. This inconsistent placement interrupts the control layout and differs from individual device cards, which keep feedback after Heater and Power.

## What Changes

- Place Home group-operation, status, and error feedback after the Heater and Power controls, matching individual device cards.
- Keep aggregate results and per-device failures in that same bottom feedback area.
- Show the feedback divider only when the bottom area contains feedback.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `device-dashboard`: Require Home All rooms operation, status, and error feedback to appear at the bottom of its card, after Heater and Power, consistent with individual device cards.

## Impact

- `DashboardScreen.kt`: Home group-card feedback composition and placement.
- `DashboardScreenTest.kt`: assertions for feedback order and visibility in active, error, and completed group-operation states.
- No API, dependency, or persistence changes.
