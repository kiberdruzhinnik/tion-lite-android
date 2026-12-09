# Spec Delta

## ADDED Requirements

### Requirement: Keep fan-speed buttons visually distinct
The application SHALL keep each fan-speed button visibly separated from adjacent buttons, including between rows, so controls do not appear joined or overlapping.

#### Scenario: User views fan-speed choices
- **WHEN** the application displays fan speeds 1 through 6
- **THEN** each button has visible spacing from the buttons beside it and in the neighboring row

### Requirement: Identify heater and power controls with icons
The application SHALL show a recognizable icon with the text label for each heater and power switch while retaining the label for accessibility.

#### Scenario: User views heater and power controls
- **WHEN** Home or Devices displays heater and power switches
- **THEN** each switch is accompanied by its corresponding heater or power icon and a readable text label

### Requirement: Present refresh actions as buttons
The application SHALL give refresh actions a visible button affordance in the title row of the All rooms and individual device cards.

#### Scenario: User views a refresh action
- **WHEN** a refresh action is available on Home or Devices
- **THEN** it is displayed as a button rather than text-only link styling and remains associated with the card it refreshes

### Requirement: Align heater and power control labels
The application SHALL keep the Heater and Power icons, labels, and switches visually aligned in both the All rooms and individual device cards. Labels SHALL remain on one line at supported compact widths, and any mixed state SHALL remain available to assistive technology.

#### Scenario: User views group or device controls
- **WHEN** Home or Devices displays Heater and Power controls
- **THEN** both labels align with their corresponding switches without wrapping or shifting the neighboring control

### Requirement: Match reference button shape and padding
Dashboard buttons SHALL use compact rounded corners and sufficient content padding so labels are comfortably inset and buttons do not appear pill-shaped.

#### Scenario: User views dashboard actions
- **WHEN** a fan-speed, temperature step, or refresh button is displayed
- **THEN** its corner radius and text insets match the supplied dashboard reference

### Requirement: Separate device card sections and center footer controls
Device cards SHALL use a divider between the title and refresh row and the Temperature section, and another divider between Fan speed and the Heater/Power footer. Heater and Power control groups SHALL be centered within their respective halves of the footer so labels sit evenly between their icons and switches, with visible spacing between each label and its toggle.

#### Scenario: User views a device card
- **WHEN** Home or Devices displays the All rooms or an individual device card
- **THEN** the header and control sections are separated by visible dividers, and Heater and Power groups appear centered and aligned in the footer

### Requirement: Present temperature step controls as buttons
The temperature decrement and increment actions SHALL have a visible button affordance instead of appearing as standalone text labels.

#### Scenario: User adjusts temperature in steps
- **WHEN** a device card displays temperature decrement and increment actions
- **THEN** the “−” and “+” actions are rendered as padded buttons and retain their existing bounds and callbacks

### Requirement: Commit slider temperature changes on release
Dragging the temperature slider SHALL update only the local preview. The application SHALL send the selected temperature after the user releases the slider handle.

#### Scenario: User drags the temperature slider
- **WHEN** the user moves the slider handle
- **THEN** the displayed preview follows the handle without sending device updates
- **AND WHEN** the user releases the handle
- **THEN** the application sends the displayed rounded temperature once
