# Spec Delta

## ADDED Requirements

### Requirement: Reorder device cards on Devices
The Devices destination SHALL let users arrange individual device cards in a custom order by dragging a visible grip on each card.

#### Scenario: User reorders device cards
- **WHEN** the user drags a card's grip to another position in the Devices list
- **THEN** the list displays the cards in the chosen order
- **AND** the card's controls remain available through their existing interactions

#### Scenario: User can identify the card being dragged
- **WHEN** the user starts dragging a card's grip
- **THEN** the dragged card is visually distinguished from the other cards until the drag ends

#### Scenario: Dragging a card does not trigger pull-to-refresh
- **WHEN** the user drags a card's grip vertically on the Devices list
- **THEN** the card reordering gesture takes precedence over pull-to-refresh
- **AND** pull-to-refresh remains available after the drag ends

### Requirement: Remember device card order
The application SHALL preserve the user's Devices card order across app restarts without changing the order or behavior of Home's group controls.

#### Scenario: User returns to Devices after restarting the app
- **WHEN** the user has reordered cards and later reopens the app
- **THEN** the Devices destination displays the saved devices in the last chosen order
- **AND** Home's All rooms controls continue to apply to all saved devices

#### Scenario: Saved devices change after an order is chosen
- **WHEN** a device is added, renamed, remapped, or removed
- **THEN** an added device appears after the existing ordered cards, a renamed or remapped device retains its position, and a removed device no longer appears
