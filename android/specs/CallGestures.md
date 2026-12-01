# Head gestures during calls

`telephonyCallback` in LibrePodsService.kt:184-240 lets a nod accept and a
shake decline a ringing call, using `GestureDetector` (core/utils) fed by
the AirPods' motion stream.

## State and transitions

| Variable | Where | Meaning |
| --- | --- | --- |
| `isCallRinging` | LibrePodsService.kt:182 | set on RINGING (:187); cleared only by a gesture (:220) |
| `GestureDetector.isRunning` | GestureDetector.kt:59 | started by `detectHeadGestures` (AppleDevice.kt:333); stopped by `stopDetection()` or after one gesture (GestureDetector.kt:79-83) |
| head tracking | AppleDevice.kt:289-330 | sensor stream on/off |

| Event | Code | Effect |
| --- | --- | --- |
| RINGING | :186-227 | `isCallRinging = true`; if a CONNECTED device has a bud in an ear: start head tracking and detection |
| any other call state | :228-238 | only if `isCallRinging` and a CONNECTED device **has a bud in an ear**: `stopHeadTracking()`. `isCallRinging` is never cleared here |
| gesture | :195-225 | if `isCallRinging`: nod → `acceptRingingCall`, shake → `endCall()`; clear the flag; stop head tracking |

## Spec

`CallGestures.tla`: call state idle/ringing/offhook, the flag, detection
running, whether the in-ear lookup succeeds, and what a gesture did.
Property `OnlyRingingCalls`: a gesture only answers or declines a call that
is ringing.

Left out: the motion stream and thresholds (a gesture is one step), the head
tracking packets, several devices, toasts. It assumes the AirPods keep
streaming motion after detection was left running, which the code requests
and never cancels in this path.

## Results

| Config | Code | Result |
| --- | --- | --- |
| `CallGestures_bug.cfg` | a0a552a | `OnlyRingingCalls` violated, 5 states |
| `CallGestures.cfg` | fork/tla-fixes | holds, 18 distinct states |

### Bug: a shake after answering on the phone hangs up the call (fixed)

Trace: the call rings with a bud in an ear (detection starts); the user takes
the buds out and answers on the phone; leaving RINGING finds no device with a
bud in an ear, so detection keeps running and `isCallRinging` stays true; the
buds go back in and the next shake reaches the callback, which calls
`telecomManager.endCall()` on the call in progress. Fix:
`fix/tla-call-gesture-reset` clears the flag whenever the call leaves
RINGING and stops head tracking on the connected AirPods without the in-ear
condition. Reproduced by walking the code; no JVM test (service code).
