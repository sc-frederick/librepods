# State observer: ear detection and conversation awareness

`observeAppleState` (LibrePodsService.kt:693) reacts to changes of one
`StateFlow<AppleState>` per device. The AACP reader thread, the BLE handler
on the main thread and the cache reload in `onDeviceConnected` all write that
flow. Its reactions drive ear detection (pause/play, audio profiles, island),
conversation-awareness volume, the proximity card, widgets and the
notification.

## State

| Variable | Where | Meaning |
| --- | --- | --- |
| `device.state` | AppleDevice.kt:49 | the live `AppleState` |
| `previousState` | LibrePodsService.kt:695 | what the collector last handled |
| `initialVolume` | MediaController.kt:35 | volume to restore after a conversation; `null` = none |
| volume ramp | MediaController.kt:425-444 | generation counter; a newer ramp stops older ones |
| `iPausedTheMedia` etc. | MediaController.kt:37-48 | media takeover flags (not modeled) |

## Writers

| Writer | Code | Fields |
| --- | --- | --- |
| AACP battery | AACPManager.kt:322-361 | `battery` |
| AACP ear detection | :389-397 | `componentState` |
| AACP conversation awareness | :401-411 | `conversationAwarenessState` |
| AACP control command | :364-388 | `controlStates` |
| AACP disconnect | :1026-1056 | `battery` statuses, `controlStates`, head tracking, heart rate, in one update |
| BLE advert | BLEManager.kt:424-494 | `battery`, `primaryComponent`, `state`, `caseLidOpen`, `componentState` (only when not CONNECTED), back to back |
| cache reload on connect | LibrePodsService.kt:391-425 | replaces the whole state with `AppleState()` plus cached capabilities, keys and control states |

## The collector

LibrePodsService.kt:709-969 is a `when` with branches in this order:
accessory `state`, `caseLidOpen`, `capabilities`, `battery`,
`componentState`, `controlStates`, `conversationAwarenessState`, heart rate,
recording. Only the first branch whose field differs runs; then
`previousState = state` (:970). A `StateFlow` collector only sees the latest
value when it gets to run, so changes written close together reach it as one
change.

Conversation awareness (:898-924): 1 → `startSpeaking()` (record the volume
if none) and duck; 2 → same with the reduced level; 3 → duck only; 6-9 →
`stopSpeaking()` (restore, if a volume was recorded).

Ear detection (:844-871, :1370-1452): presence NONE/PARTIAL/FULL; FULL or
PARTIAL to NONE pauses with `force = true` and, with "disconnect when not
wearing", turns the audio profiles off.

## Spec

`StateObserver.tla`: the flow as four fields (accessory state, battery, ear
presence, conversation awareness); writers change one field per step, the
reload resets all of them; the collector compares with `previousState` and
runs the first differing branch (or, fixed, all of them). The volume is
"ducked" or not plus whether a volume was recorded.

Properties: `EarHandled` (once the collector caught up, it acted on the
current ear presence), `VolumeRestored` (once it caught up with a "volume
back" state, the volume is back) and `NoSpuriousPause` (ear detection never
pauses on an ear state that no sensor reported).

Constants: `FIX_WHEN` (handle every changed field), `FIX_RELOAD` (the reload
keeps BLE's fields), `CA_CONFLATE` (two conversation-awareness packets can
reach the collector as one change; off by default because they come seconds
apart).

Left out: lid and proximity card, capabilities, control states, heart rate,
recording, island and A2DP effects other than the pause, the volume ramp
(a duck or restore is one step), conversation-awareness states 2, 8 and 9
(2 acts like 1; 6-9 like 7), several devices, and the media-takeover flags.

## Results

| Config | FIX_WHEN | FIX_RELOAD | CA_CONFLATE | Result |
| --- | --- | --- | --- | --- |
| `StateObserver_bug_ca.cfg` | no | no | no | `VolumeRestored` violated, 8 states |
| `StateObserver_bug_ear.cfg` | no | no | no | `EarHandled` violated, 5 states |
| `StateObserver_whenonly.cfg` | yes | no | no | `NoSpuriousPause` violated, 6 states |
| `StateObserver_caconflate.cfg` | yes | yes | yes | `VolumeRestored` violated (candidate, below) |
| `StateObserver.cfg` | yes | yes | no | all hold, 2,560 distinct states |

### Bug: the first-match `when` drops every other change in an emission (fixed)

`StateObserver_bug_ca`: conversation awareness 1 ducks the volume; a BLE
advert changes the accessory state and a "volume back" packet arrives before
the collector runs; the collector runs only the accessory-state branch and
then remembers the new state, so `stopSpeaking()` never runs and the music
stays ducked. `StateObserver_bug_ear`: an accessory-state change and the ears
reach the collector together; ear detection never runs (no island, no audio
profiles, no auto play). The BLE handler writes battery, state, lid and ears
back to back on the main thread (BLEManager.kt:424-494), so when one advert
changes several fields the collector usually sees them as one change; with
the screen off the scanner now delivers 10 s batches, which merges even
more.
Fix: `fix/tla-state-observer-drops` checks each field on its own. No JVM
test: the collector lives in the service, and `:app` has no unit tests.

### Bug: the cache reload on connect resets the ears (fixed, same branch)

`StateObserver_whenonly` shows why the first fix needs this one: BLE reports
the buds in the ears; ACL connects; the reload sets the state to
`AppleState()` plus the cache (LibrePodsService.kt:411-419), so the ears read
NONE; the collector, now handling the ears, pauses with `force = true`
(:1422) and, with "disconnect when not wearing", turns the audio profiles off
just as the AirPods connect, until the first AACP ear packet turns them back
on. Today the `when` usually hides this, because the accessory state changes
in the same emission and wins. Fix: the reload keeps BLE's fields
(accessory state, lid, ears, batteries, primary bud) and builds the state in
one update (`AppleDevice.loadInitialState` overload taking a transform).

### Candidate, not confirmed: a conversation that starts at state 3

Conversation-awareness state 3 ducks without recording the volume to restore
(LibrePodsService.kt:915-919). If the first state the collector sees in a
conversation is 3, the following "volume back" finds no recorded volume and
the music stays ducked. With the observer fix this needs 1 and 3 merged into
one emission (`StateObserver_caconflate`) or a connection that starts in the
middle of a conversation; whether AirPods send 3 first in that case could not
be checked. Calling `startSpeaking()` for 3 too (as the fork already does for
2) would close it. Not fixed.

### Candidate, not confirmed: disconnecting mid-conversation

`AACPManager.disconnect()` does not reset `conversationAwarenessState`, and
nothing calls `stopSpeaking()` when the AirPods disconnect while ducked. The
ducked level then stays as the AirPods' volume, and the first "1" of the next
connection is no change. Restoring correctly depends on how Android keeps
per-device volume across the reconnect, which needs a device to check. Not
fixed.
