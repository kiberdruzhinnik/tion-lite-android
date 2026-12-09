# Tion Lite Protocol Provenance

The upstream `TionAPI/tion_python` repository is licensed under GNU LGPL version 3. Its source and license are available at <https://github.com/TionAPI/tion_python> and <https://github.com/TionAPI/tion_python/blob/master/LICENSE>.

## Implementation decision

The Android protocol codec will be an independently written Kotlin implementation based on the observable Tion Lite wire format and the supplied controller / upstream `tion_btle` behavior. Offline reference vectors may be generated from the Python implementation and are not physical captures. No upstream Python source, comments, tests, or fixture arrays are copied or translated into this project. The upstream repository is not an application dependency, and the Android app does not require a Python runtime.

This is an implementation provenance record, not a legal conclusion about the status of protocol facts or any future implementation. Keep the Kotlin code original and use reference vectors to compare wire behavior, rather than translating upstream functions line by line. Physical response traces are deferred to device integration validation and are not required to implement or unit-test the codec.

## Before any upstream source reuse

Do not copy, translate, adapt, or vendor upstream source or tests unless the reuse is explicitly reviewed first. That review must determine the applicable LGPL-3.0 obligations for the chosen form of distribution and add the required copyright and license notices and source/relinking information before release. No upstream license notice is needed in the app for source that is not included; if the implementation decision changes, update this record and the app's third-party notices before distributing it.
