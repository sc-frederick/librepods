# BLE scan control

`core/bluetooth/ble/BLEManager.kt` decides which BLE scan the radio runs
(fast while the screen is on, low power while it is off), restarts it within
Android's start budget, and times out AirPods that stop advertising. The
timeout state feeds `getCandidateDevicesForProxConnect()`, which picks
AirPods for phone and media takeovers.

## State

| Variable | Where | Meaning |
| --- | --- | --- |
| `wanted` | BLEManager.kt:81 | `start()` called, `stop()` not |
| `screenOn` | :82 | last screen state passed in |
| `running` | :83 | the profile the code believes is scanning (`null` = none) |
| `applyJob` | :85 | one pending "apply the wanted profile" job |
| `flushJob` | :84 | flush loop of a fast scan |
| `recentStarts` | :86 | starts in the last 30 s |
| `lastSeenMap` | :70 | per device, wall time of the last advert |
| connection state | AppleDevice | `DISCONNECTED`/`AVAILABLE` written by the scanner and the checker |
| (platform) | | whether a scan is really registered for `scanCallback`; Bluetooth on/off |

## Transitions

| Event | Code | Effect |
| --- | --- | --- |
| service start | LibrePodsService.kt:291, :300 | `setScreenOn(isInteractive)`, `start()`: `wanted = true`, timeout checker, `scheduleApply(0)` |
| screen on/off | LibrePodsService.kt:533-534 → BLEManager.kt:162 | `scheduleApply(0)` on, `scheduleApply(10 s)` off; replaces any pending job (:172) |
| scan settings | :298, :303 | `scheduleApply(0)` |
| apply job fires | :173-177, :203 | waits for the start budget (:182), then if wanted and the profile differs: `stopScan()`, `startScan()` |
| `stopScan()` | :274 | cancels flush; **returns without telling the platform when `running == null`** (:277) |
| `startScan()` | :213 | no scanner (Bluetooth off) → return (:215); records a start (:244); platform start; exception → retry in 30 s (:249); `running = profile` (:252); refreshes `lastSeenMap` (:258); flush loop if needed |
| `onScanFailed` | :129 | ignored for `ALREADY_STARTED`; else `running = null`, retry in 30 s. Posted to the main looper by the platform |
| `stop()` | :148 | `wanted = false`, cancels the job, `stopScan()`, cancels the checker |
| advert | :361, :472 | `lastSeenMap[mac] = now`; `DISCONNECTED → AVAILABLE` |
| checker | :92-117 | every timeout/2: `AVAILABLE` and `now - lastSeen > timeout` → `DISCONNECTED` |
| Bluetooth off/on | (not handled before the fix) | the platform drops the scan |

## Spec

`BleScan.tla`: one device; scan profiles `none`/`fast`/`slow`; the pending
job as `none`/`now`/`grace`/`retry`; the start window as a counter that a
"30 s pass" step resets; registration failure posts `onScanFailed`; the
platform silently refuses a sixth start in a window. Device freshness is
abstract: an advert makes it fresh, time makes it stale, the checker marks a
stale device timed out.

Properties: `BudgetOK` (never more than 4 starts per window),
`NoGhostCandidate` (a timed-out device is not fresh until it advertises
again), `NoScanWhenUnwanted`, `BeliefMatches` (with nothing pending,
`running` is what the platform runs), and `Converges` (liveness: if scanning
is wanted with Bluetooth on and the screen settles, the radio ends up on the
right profile), with weak fairness on the apply job, `onScanFailed` delivery
and time passing.

Left out: real durations (10 s grace, 30 s retry, report delays), the flush
loop, scan mode/report delay values (a settings change behaves like an
immediate reschedule), several devices, RPA/IRK resolution and advert
contents, and the unsynchronized `lastSeenMap` (see candidates).

Bounds: `MaxStarts = 4`, `PlatformLimit = 5`, `MaxFailures = 1`.

## Results

| Config | Code | Result |
| --- | --- | --- |
| `BleScan_bug_ghost.cfg` | a0a552a | `NoGhostCandidate` violated, 8 states |
| `BleScan_bug_bt.cfg` | a0a552a | `BeliefMatches` violated, 5 states (`BudgetOK` holds) |
| `BleScan_bug_live.cfg` | a0a552a | `Converges` violated (Bluetooth off then on, stutters) |
| `BleScan_stalefail.cfg` | fixed + late `onScanFailed` | `NoScanWhenUnwanted` violated, 7 states (candidate, below) |
| `BleScan.cfg` | fork/tla-fixes | all properties hold, 3,080 distinct states |

### Bug: a scan restart revives AirPods that timed out (fixed)

Trace: start; fast scan; advert; the checker times the device out; the screen
turns off and on again; `startScan()` sets `lastSeen = now` for every device
ever seen (BLEManager.kt:258). The device now counts as fresh for a full
timeout, so `getCandidateDevicesForProxConnect()` (:611-631) offers it for a
takeover although it is gone (in the case, out of range, battery dead). A
call that wakes the screen does exactly this: the screen-on restart and the
`attemptConnect("phone")` from the ring (LibrePodsService.kt:188) land
together. Fix: `fix/tla-ble-ghost-candidate` refreshes only devices still
fresh under the old scan's timeout. Regression test:
`LastSeenAfterRestartTest` (fails on the old rule).

### Bug: the scan stays dead after Bluetooth is turned off and on (fixed)

Trace: start; scan runs; Bluetooth off (the platform drops the scan; `running`
still says `fast`); Bluetooth on. Nothing calls `applyProfile()`, and a later
screen-on is a no-op because `screenOn` did not change (:164) or the wanted
profile equals the stale `running` (:207). On fork/android the next screen-off
plus 10 s restarts it; upstream never does. Fix: `fix/tla-ble-bt-toggle`
(adapter state receiver in the service; on fork/tla-fixes
`onBluetoothStateChanged` forgets the scan on `STATE_OFF` and reschedules on
`STATE_ON`).

### Bug: saved scan settings are ignored after a service start (fixed)

Not a TLC trace; found mapping the inputs. `BLEManager` is built with
`SCAN_MODE_BALANCED` and 500 ms (LibrePodsService.kt:142-143), and
`observeAppSettings()` (:675) only forwards changes made while the service
runs. With default settings the scan ran at 500 ms while BLE settings showed
250 ms. Fix: `fix/tla-ble-settings-at-start`. Note: this makes the default
screen-on report delay 250 ms, as the settings screen already claims.

### Candidate, not confirmed: late `onScanFailed` leaves a scan running

`BleScan_stalefail.cfg`: a start fails and the platform posts `onScanFailed`;
before the main thread delivers it, another apply stops nothing (`running`
was set at :252) and starts a new scan; the late callback then sets
`running = null` (:136), so the next `stopScan()` returns early (:277) and
`stop()` leaves the radio scanning. It needs a registration failure and a
second apply within one main-looper turn. Not reproduced; not fixed. Calling
`bleScanner.stopScan()` regardless of `running` would close it.

### Candidate, not confirmed: `lastSeenMap` is a plain `LinkedHashMap`

Adverts write it on the main thread (:361) while `startScan()` runs
`replaceAll` on `Dispatchers.IO` (:258); inserting a device's first entry
during `replaceAll` throws `ConcurrentModificationException` in the apply
job. The window is microseconds and only on a device's first advert. Not
reproduced; not fixed.
