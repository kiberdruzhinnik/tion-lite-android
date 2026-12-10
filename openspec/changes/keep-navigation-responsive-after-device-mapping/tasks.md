# Tasks

## 1. Reproduce and isolate the navigation failure

- [x] 1.1 Add an Android UI regression test that exercises Settings navigation to Home and Devices while add/remap communication testing is active, and assert both destination content and selected navigation item are displayed.
- [x] 1.2 Extend the regression test to navigate from Settings after add/remap completes, and verify Home and Devices remain selectable and show the mapped device state.
- [x] 1.3 Exercise the mapping progress/success states with the navigation regression tests and inspect the UI and coroutine paths for main-thread blocking, touch interception, or route restoration defects; document that the reported failure was not reproduced and no cause was found.

## 2. Correct and verify navigation responsiveness

- [x] 2.1 Verify the regression test from task 1.1 passes; because no cause was reproduced and navigation is not gated during mapping, document that no behavioral fix is justified rather than changing mapping or navigation semantics speculatively.
- [x] 2.2 Verify the post-mapping navigation regression from task 1.2 and run the relevant Android UI tests; both new navigation cases passed, although the full UI suite was interrupted by emulator failure.
