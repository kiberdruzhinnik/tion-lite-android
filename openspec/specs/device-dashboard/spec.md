# device-dashboard Specification

## Purpose

Gives users a clear mobile view of each mapped Tion Lite breezer, its verified controls, relevant telemetry, and the freshness or outcome of Bluetooth operations.

## Requirements

### Requirement: Show mapped devices and group controls
The application SHALL provide all-room controls on Home and individual controls for each mapped device on the Devices destination, using each device's custom name.

#### Scenario: One or more devices are saved on Home
- **WHEN** the user opens Home with one or more saved devices
- **THEN** Home shows one fixed “All rooms” card with temperature, fan speed, heater, and power controls that apply to the saved devices as a group
- **AND** Home does not show individual device cards
- **AND** the All rooms title row has a “Refresh” action on its right that refreshes every mapped device

#### Scenario: One or more devices are saved on Devices
- **WHEN** the user opens Devices with one or more saved devices
- **THEN** the application shows one clearly separated card per saved device, titled with its custom name
- **AND** each card provides temperature, fan speed from 1 through 6, heater, and power controls for that device
- **AND** each card's title row has a “Refresh” action on its right that refreshes only that device

#### Scenario: User refreshes device state
- **WHEN** the user selects “Refresh” on All rooms or on an individual device card
- **THEN** the application refreshes status for all mapped devices on All rooms, or only the selected device on Devices
- **AND** the action shows the existing relevant pending or error feedback while retaining the last confirmed state

#### Scenario: No devices are saved
- **WHEN** the user opens Home or Devices with no saved mappings
- **THEN** the application explains that devices can be added from Settings and provides navigation to Settings

### Requirement: Reflect verified device state
The dashboard SHALL distinguish unknown, loading, stale, unavailable, and successfully refreshed state and SHALL NOT display a pending command as confirmed device state.

#### Scenario: State-changing operation is pending
- **WHEN** a command has been sent but verification has not completed
- **THEN** the dashboard shows a pending operation while retaining the last confirmed state as unverified or stale

#### Scenario: State-changing operation is verified
- **WHEN** a post-command status confirms the requested values
- **THEN** the dashboard updates controls to the returned state and marks it as refreshed

#### Scenario: Status cannot be retrieved
- **WHEN** refresh fails or a device is unavailable
- **THEN** the dashboard preserves prior values as stale when available and shows the failure status

### Requirement: Present Lite telemetry with accurate labels
The Home and Devices control views SHALL show the primary controls defined by this change and SHALL NOT include extended telemetry, device-type details, or persistent refresh-time subtitles. Operation progress, stale state, and failures remain visible when relevant to an active or failed operation.

#### Scenario: User views Home or Devices
- **WHEN** the user opens Home or an individual device card
- **THEN** the control view presents temperature, fan speed, heater, and power without extended telemetry or a persistent last-refresh timestamp

#### Scenario: Device control is pending or fails
- **WHEN** a device operation is in progress or fails
- **THEN** the affected device shows concise progress or error feedback while retaining the last confirmed state

#### Scenario: Supply-air target is described
- **WHEN** the target-temperature control is identified to assistive technology
- **THEN** it is identified as a supply-air target and not as measured room temperature

### Requirement: Show refresh time and operation outcome
The Home and Devices destinations SHALL show active operation progress, per-device outcomes when relevant, and an aggregate result for group actions without displaying a persistent last-successful-refresh timestamp in the control cards.

#### Scenario: Refresh succeeds
- **WHEN** a device status refresh succeeds
- **THEN** the application updates the confirmed device state and does not add a persistent last-refresh subtitle to the control card

#### Scenario: Group operation has mixed results
- **WHEN** some devices succeed and others fail in a group operation
- **THEN** the application shows each device's outcome where that device is listed and an aggregate success and failure summary on Home

### Requirement: Keep the interface usable during Bluetooth work
Bluetooth operations, including device mapping communication tests, SHALL run without blocking dashboard interaction rendering, and the interface SHALL provide navigation between dashboard and device settings.

#### Scenario: Bluetooth operation is in progress
- **WHEN** a scan, refresh, control operation, or mapping communication test is active
- **THEN** the interface remains responsive and displays progress for the affected operation

#### Scenario: User navigates during device mapping
- **WHEN** the user selects Home or Devices while a discovered device is being tested for addition or remapping
- **THEN** the selected destination is shown and its navigation item is visibly and accessibly selected

#### Scenario: User navigates after device mapping
- **WHEN** an add or remap operation completes successfully
- **THEN** the user can select Home or Devices from Settings and the selected destination is shown

### Requirement: Navigate between Home, Devices, and Settings
The application SHALL provide persistent, clearly labeled top-level navigation between Home, Devices, and Settings and identify the selected destination.

#### Scenario: User changes destinations
- **WHEN** the user selects Home, Devices, or Settings
- **THEN** the corresponding destination is shown and its navigation item is visibly and accessibly selected

### Requirement: Follow system appearance preferences
The application SHALL support light and dark appearance based on the Android system theme.

#### Scenario: System theme changes
- **WHEN** the system appearance preference changes
- **THEN** the application presents an accessible light or dark color scheme consistent with that preference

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

### Requirement: Wait for confirmed status before temperature and fan controls
Home and Devices SHALL keep temperature and fan-speed controls disabled until the status required by that destination is available.

#### Scenario: Individual device status is unknown
- **WHEN** a device has no confirmed status
- **THEN** its temperature and fan-speed controls are disabled and their displayed values are “–”
- **AND** its temperature decrement and increment buttons retain a visible button outline while disabled

#### Scenario: Home group status is incomplete
- **WHEN** at least one mapped device has no confirmed status
- **THEN** Home disables temperature and fan-speed controls and displays “–” for both values

#### Scenario: Required status becomes available
- **WHEN** a device has confirmed status, or every mapped device has confirmed status on Home
- **THEN** the corresponding temperature and fan-speed controls become available and display values derived from that status

### Requirement: Place individual device status and error feedback at the card bottom
Each Devices card SHALL present its operation, status, and error feedback after the Heater and Power controls.

#### Scenario: Device card has status or operation feedback
- **WHEN** a Devices card shows loading, freshness, operation, or error feedback
- **THEN** that feedback appears at the bottom of the card, after the Heater and Power controls

#### Scenario: Device card has no feedback
- **WHEN** a Devices card has no status, operation, or error feedback to display
- **THEN** it does not show a separator line below the Heater and Power controls

### Requirement: Place Home group feedback at the card bottom
The Home All rooms card SHALL present group-operation, status, and error feedback after the Heater and Power controls, consistent with individual device cards.

#### Scenario: Group operation or status feedback is shown
- **WHEN** the All rooms card displays active progress, status, an error, an aggregate outcome, or per-device failures
- **THEN** all such feedback appears in the card's bottom section after the Heater and Power controls

#### Scenario: Home group card has no feedback
- **WHEN** the All rooms card has no operation, status, or error feedback to display
- **THEN** it does not show a separator below the Heater and Power controls

### Requirement: Keep empty-state actions consistent across destinations
The Home and Devices empty states SHALL use the same Settings action shape and explanatory label.

#### Scenario: No devices are saved
- **WHEN** the Home or Devices destination has no saved devices
- **THEN** it shows the same explanatory text and matching Settings button styling as the other destination
