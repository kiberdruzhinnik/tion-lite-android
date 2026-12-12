# Tasks

## 1. Persist device presentation order

- [x] 1.1 Add an optional ordered Bluetooth-identifier preference and repository read/write support; verify it survives reopening the file-backed DataStore and falls back to saved-device order when absent.
- [x] 1.2 Reconcile order during add, rename, remap, and remove operations, preserving remapped devices' slots and appending new devices; verify each mapping mutation leaves the expected order and Home's saved-device order unchanged.

## 2. Add accessible card reordering

- [x] 2.1 Pass the persisted Devices order and reorder callback through dashboard state wiring; verify Devices renders identifiers in the resolved order while Home continues using the saved mapping list.
- [x] 2.2 Add a visible accessible grip and drag-to-reorder behavior scoped to the grip, including list auto-scroll and move-up/move-down accessibility actions; verify card controls, pull-to-refresh, and drag interactions do not interfere.
- [x] 2.3 Persist each completed drag order and cover reorder, restart restoration, and add/remap/remove behavior in focused UI tests; verify the dashboard UI test suite passes.
- [ ] 2.4 Visually distinguish the card during grip dragging and disable pull-to-refresh for the duration of the gesture; verify the drag state clears on drop/cancel and pull-to-refresh still works afterward.

## 3. Integration verification

- [x] 3.1 Run the relevant repository and dashboard test suites plus the debug build; verify the change introduces no failures and the Devices order remains independent of Home group operations.
