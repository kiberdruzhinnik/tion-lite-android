# Manual device validation

Validation notes are based on results reported by the user on a Huawei Mate 70 Pro running EMUI 15.0.0. No Bluetooth identifiers are recorded here.

## Confirmed

- The app launches and follows the system light and dark theme.
- Scanning finds all three Tion Lite breezers after granting Nearby Devices and Location permissions.
- Two currently accessible breezers were added and refreshed successfully.
- The user reports that individual power, fan speed, target supply-air temperature, heater, indicator light, and sound checks passed on both accessible breezers, and the original settings were restored.
- A device status refresh succeeded with Wi-Fi and mobile data disabled.
- After closing and reopening the app, both saved identifiers remained unchanged, rescans matched those identifiers, and both devices reconnected without pairing again.
- A refresh completed while the app was backgrounded; after returning, another refresh reconnected successfully.
- Group refresh succeeded for the two accessible breezers with an aggregate result of 2 succeeded and 0 failed.
- Group fan-speed change succeeded on both accessible breezers, the selected value was verified by refresh, and the original individual speeds were restored.
- Group target supply-air temperature change succeeded on both accessible breezers, was verified by refresh, and the original individual targets were restored.
- Group indicator-light change succeeded on both accessible breezers, was verified by refresh, and the original individual states were restored.
- Group sound-setting change succeeded on both accessible breezers, was verified by refresh, and the original individual states were restored.
- Group heater-setting change succeeded on both accessible breezers, was verified by refresh, and the original individual states were restored.
- Group power-off and power-on operations succeeded on both accessible breezers; refresh confirmed both states.
- Follow-up UI issue: individual On/Off controls render the last confirmed state as a filled button and the other choice as outlined; the user confirmed this now works on the Mate 70 Pro.

## Waived at the user's request

- Control checks on the third breezer, which was inaccessible during testing.
- Physical busy-controller contention and timeout/cancellation scenarios. Fake-transport tests cover these paths, and backgrounding followed by a successful reconnection passed on hardware.
- Physical group partial-failure behavior. Both accessible breezers remained in range at approximately 3 meters, so no mappings or bonds were removed to force a failure; fake-transport tests cover per-device failure isolation.
