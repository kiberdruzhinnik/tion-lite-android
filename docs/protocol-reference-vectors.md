# Tion Lite Offline Reference Vectors

These vectors capture deterministic behavior of the upstream Python `TionLite` implementation. They are **not** BLE captures and do not demonstrate that the represented status payload came from a physical breezer.

The vectors were generated from [`tion_btle/lite.py`](https://github.com/TionAPI/tion_python/blob/7c077081a9b63e4583a85801b8b4c7cd1019a25b/tion_btle/lite.py), [`light_family.py`](https://github.com/TionAPI/tion_python/blob/7c077081a9b63e4583a85801b8b4c7cd1019a25b/tion_btle/light_family.py), and [`tion.py`](https://github.com/TionAPI/tion_python/blob/7c077081a9b63e4583a85801b8b4c7cd1019a25b/tion_btle/tion.py) at revision `7c077081a9b63e4583a85801b8b4c7cd1019a25b`. The LGPL-3.0 Python source was invoked with minimal mocked BLE classes; it was not copied into the Android project. Setting-request randomness was fixed to make output reproducible. The status payload below is synthetic test input passed to the library decoder.

The machine-readable vectors are in [`reference-vectors.json`](../app/src/test/resources/tion-lite/reference-vectors.json).

## Field offsets in the decoded Lite status payload

Offsets are zero-based in the response payload after the Python library's fragment collector removes the 15-byte protocol header and the final two trailer bytes.

| Offset | Width | Meaning in the Python implementation |
| --- | ---: | --- |
| 0 | 1 byte | Flags: power bit 0, sound bit 1, light bit 2, filter warning bit 4, CO₂ auto-control bit 5, heater bit 6, heater-present bit 7 |
| 2 | 1 byte | Mode code |
| 3 | 1 byte | Target heater/supply-air temperature |
| 4 | 1 byte | Fan speed |
| 5 | 1 byte | Intake temperature, signed 8-bit representation |
| 6 | 1 byte | Outlet temperature, signed 8-bit representation |
| 7 | 1 byte | Electronics temperature |
| 8–10 | 3 bytes | Electronics operating time, unsigned little-endian seconds, converted to days |
| 16–19 | 4 bytes | Filter counter, unsigned little-endian seconds, converted to days |
| 20–23 | 4 bytes | Device operating time, unsigned little-endian seconds, converted to days |
| 28 | 1 byte | Library field exposed as `error_code`; hardware meaning is unverified |

The reference decoder reads byte 2 directly as the mode and does not decode every payload byte into a documented physical measurement. Unassigned bytes are intentionally left unspecified here. The `0xbb 0xaa` trailer is preserved as an opaque constant; no CRC semantics are asserted.

## Sanitization

These vectors contain protocol bytes and synthetic values only. They contain no Bluetooth addresses, saved device identifiers, room names, or personal data. The fixed request identifiers and deterministic random values exist only to make tests stable.
