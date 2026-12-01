# Connection lifecycle

One AirPods device's `ConnectionState` and its AACP socket.

## State

| Variable | Where | Meaning |
| --- | --- | --- |
| `_connectionState` | AppleDevice.kt:58 | DISCONNECTED, AVAILABLE, CONNECTING, CONNECTED, DISCONNECTING |
| `socket` | AACPManager.kt:75 | the AACP L2CAP socket; `isConnected` stays true after the peer closes it |
| `readerJob`, `initJob` | AACPManager.kt:77-78 | reader loop and init packets of the current socket |
| `connectLock` | AppleDevice.kt:140 | held by `connect()` |
| lane | LibrePodsService.kt:107 | `connectionDispatcher`, one job at a time, in order |

## Writers and transitions

| Event | Code | Effect |
| --- | --- | --- |
| ACL_CONNECTED / UUID | LibrePodsService.kt:492-516 | `onDeviceConnected` (:377): return if CONNECTED (:378), else lane job "connect unless CONNECTED" (:428-441) |
| ACL_DISCONNECTED | :500 → :444 | lane job `disconnect()` |
| takeover, proximity card, ACTION_CONNECT, auto-connect | :109, :276, :332, :664, :739, :750 | lane job `connect()` |
| Connect button | DeviceListScreen.kt:229 | `connect()` on `Dispatchers.IO`, **off the lane** |
| Disconnect button | AppleSettingsScreen.kt:579 → AppleViewModel.kt:147 | `disconnect()` on `Dispatchers.IO`, **off the lane** |
| `connect()` | AppleDevice.kt:147-172 | under `connectLock`: CONNECTING; `aacp.connect()`; CONNECTED or DISCONNECTED |
| `aacp.connect()` | AACPManager.kt:150-233 | "already connected" if `socket.isConnected` (:151); new socket (:156); `socket.connect()` blocks (:165); new reader and init job on the local socket (:179-228) |
| `disconnect()` | AppleDevice.kt:174-198 | **no lock**: DISCONNECTING; `aacp.disconnect()` cancels jobs, closes, `socket = null` (AACPManager.kt:1026-1037); DISCONNECTED |
| BLE advert | BLEManager.kt:472 | DISCONNECTED → AVAILABLE; `observeConnectionState` may queue a connect (LibrePodsService.kt:652-665) |
| BLE timeout | BLEManager.kt:105-110 | AVAILABLE → DISCONNECTED |
| reader EOF / read error | AACPManager.kt:198-211 | reader exits; nothing else changes |

## Spec

`Connection.tla`: a lane worker and a UI worker run `connect()` (steps
C1-C5) and `disconnect()` (D1-D3) at the granularity above; the environment
raises and drops the link, the BLE writes, takeovers and the two buttons.

Properties: `ConnectedHasSocket` and `SocketIsReported` (with nothing in
flight, CONNECTED iff the socket is open) and `DeadChannelRecovers`
(liveness: a CONNECTED device whose AACP channel died with the link still up
is eventually reconnected or reported as not connected), with weak fairness
on the lane and the workers.

Left out: init packets and packet handling, ATT, audio profiles, several
devices, `createDevice`, the cache reload in `onDeviceConnected` (see
StateObserver), and the check-then-act windows in the BLE writes (atomic
here; they are a few statements on one thread).

Bounds: lane queue of 2 (the environment waits while it is full; no job is
dropped).

## Results

| Config | Code | Result |
| --- | --- | --- |
| `Connection_bug.cfg` | a0a552a | `ConnectedHasSocket` violated, 12 states |
| `Connection_eof.cfg` | fixed + EOF with the link up | `DeadChannelRecovers` violated (candidate, below) |
| `Connection.cfg` | fork/tla-fixes | all properties hold, 7,617 distinct states |

### Bug: a UI disconnect during a lane connect leaves CONNECTED without a socket (fixed)

Trace: ACL up queues a connect; the user taps Disconnect; the lane's
`connect()` opens the socket (AACPManager.kt:165) and starts its reader;
`disconnect()` on the IO thread cancels that reader, closes the socket, sets
`socket = null` and DISCONNECTED; the lane then sets CONNECTED
(AppleDevice.kt:164). The device shows as connected, `onDeviceConnected`
skips it (LibrePodsService.kt:378), and every send fails on a null socket
until the link drops. On API levels without `BluetoothDevice.disconnect()`
the link stays up, so it does not recover. The window is between
`socket.connect()` returning and the CONNECTED write, so it is rare. The same
race exists with the Connect button against a lane `disconnect()`.
fork/android introduced it by moving these calls off the main thread (upstream
ran all of them on the main thread). Fix: `fix/tla-connect-disconnect-lock`,
`disconnect()` takes `connectLock`. No JVM test: `AppleDevice` needs a real
`BluetoothDevice`.

### Candidate, not confirmed: AACP channel closed with the link up

If the AirPods close the AACP channel while the ACL link stays up, the reader
exits (AACPManager.kt:206-211) but nothing changes the state; `aacp.connect()`
then answers "Already connected" because `isConnected` is still true (:151),
and `onDeviceConnected` skips CONNECTED devices. The device would stay
CONNECTED with a dead channel until the link drops. Whether AirPods ever do
this without dropping the link could not be checked without a device. Not
fixed.
