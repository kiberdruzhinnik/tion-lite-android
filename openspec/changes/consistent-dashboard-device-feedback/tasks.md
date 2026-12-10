# Tasks

## 1. Align unknown temperature and fan states

- [x] 1.1 Update Home and Devices control rendering so temperature and fan speed show “–” and remain disabled until the required confirmed status is available; require every mapped device status for Home group controls, and verify loading, partial, and ready states in dashboard UI tests.
- [x] 1.2 Keep temperature decrement and increment button outlines visible while disabled, and verify the disabled controls retain their button bounds and visual affordance in dashboard UI tests.

## 2. Align device-card feedback placement

- [x] 2.1 Move per-device loading, freshness, operation, and error feedback below Heater and Power controls, and verify the feedback order in dashboard UI tests for loading and failed refresh states.
- [x] 2.2 Run the dashboard UI test suite and verify existing confirmed-state, operation-feedback, and control interaction behavior remains intact.

## 3. Build a test APK manually

- [x] 3.1 Add a manual-only GitHub Actions workflow that builds the debug APK without release signing credentials, uploads it as a downloadable artifact, and verify the workflow YAML plus APK package ID and label.

## 4. Match empty-state actions

- [x] 4.1 Match the Devices empty-state Settings button shape and explanatory text to Home.
- [x] 4.2 Hide the separator below Heater and Power when the device card has no feedback to display.
