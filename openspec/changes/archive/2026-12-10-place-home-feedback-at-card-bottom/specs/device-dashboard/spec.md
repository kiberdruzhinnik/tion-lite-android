# Spec Delta

## ADDED Requirements

### Requirement: Place Home group feedback at the card bottom
The Home All rooms card SHALL present group-operation, status, and error feedback after the Heater and Power controls, consistent with individual device cards.

#### Scenario: Group operation or status feedback is shown
- **WHEN** the All rooms card displays active progress, status, an error, an aggregate outcome, or per-device failures
- **THEN** all such feedback appears in the card's bottom section after the Heater and Power controls

#### Scenario: Home group card has no feedback
- **WHEN** the All rooms card has no operation, status, or error feedback to display
- **THEN** it does not show a separator below the Heater and Power controls
