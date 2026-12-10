# application-navigation Specification

## Purpose

Defines how users move between primary app destinations while managing connected devices.

## Requirements

### Requirement: Keep primary destinations reachable after device management
The Home, Devices, and Settings destinations SHALL remain reachable from the primary navigation after pairing or managing a device in Settings.

#### Scenario: User returns Home after pairing a device
- **WHEN** the user pairs a device in Settings and selects Home in the primary navigation
- **THEN** the Home destination is displayed

#### Scenario: User switches to Devices after pairing a device
- **WHEN** the user pairs a device in Settings and selects Devices in the primary navigation
- **THEN** the Devices destination is displayed
