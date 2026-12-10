# Design

## Context

See proposal.md for motivation. The existing dashboard renders Home group controls and individual Devices cards in `DashboardScreen`. Both destinations share control composables, while each device card composes its own status and operation feedback below the Heater and Power footer.

## Goals / Non-Goals

**Goals:**
- Keep control availability tied to confirmed status and make unknown values explicit.
- Keep card feedback and empty-state actions visually consistent across destinations.
- Produce a separate installable debug app and a manually triggered artifact build.

**Non-Goals:**
- Change Bluetooth protocol behavior, persistence, or release signing.
- Add automatic APK builds on push or pull request events.

## Decisions

- Derive Home group temperature and fan availability from complete status coverage; individual card controls require that card's confirmed status. Shared control composables receive nullable values and render a dash when unknown.
- Keep device feedback after the control footer and render the separator only when feedback is present. This avoids a lone divider when a fresh card has no message.
- Reuse the Home empty-state action copy and `DashboardButtonShape` on Devices so the two entry points remain aligned.
- Apply a `.debug` application ID suffix and debug manifest label, preserving the release app identity. Build the debug variant with a workflow that only responds to `workflow_dispatch` and uploads the APK.

## Risks / Trade-offs

- A user may temporarily see disabled controls while status is unavailable → keep Refresh available so status can be requested.
- Debug and production builds install as separate apps → this is intentional for side-by-side testing.
- Manually triggered artifacts can become stale → include the commit SHA in the artifact name.

## Migration Plan

No data migration is required. Install the debug APK alongside the production app. Run the GitHub Actions workflow manually to produce a fresh artifact.
