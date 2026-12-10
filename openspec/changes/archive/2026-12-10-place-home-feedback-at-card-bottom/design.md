# Design

## Context

See proposal.md for motivation and specs/device-dashboard/spec.md for the behavior contract. Individual device cards already render feedback after their Heater and Power controls. The Home All rooms card currently renders live operation/error text before Temperature, while aggregate group outcomes are already rendered after the switches.

## Goals / Non-Goals

**Goals:**
- Give every Home group feedback state one consistent position after Heater and Power.
- Preserve progress, aggregate counts, and per-device failures.
- Avoid repeating a per-device failure when a completed group result already contains it.

**Non-Goals:**
- Change group-operation execution, device status semantics, or feedback wording.
- Change feedback placement on individual Devices cards.

## Decisions

- Render one conditional feedback section at the bottom of the All rooms card, following ControlSwitches. It contains active operation feedback while a group operation is running, and the aggregate result with per-device failures when the operation completes.
- When a completed group result is present, use its per-device failures as the error detail source. Show a standalone group error message only when there is no completed result to avoid showing the same failure both as a generic message and in the per-device list.
- Show the footer divider only when the feedback section has content, matching the individual device-card behavior.
- Keep feedback as ordinary card content rather than anchoring it to the physical screen bottom; the card grows naturally when messages appear.

## Risks / Trade-offs

- Moving active feedback below the controls makes the card taller during an operation, but keeps controls in a stable order and matches the individual-card layout.

## Migration Plan

No data or API migration is needed. Roll back by restoring the previous feedback placement in the Home card.
