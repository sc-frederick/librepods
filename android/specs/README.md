# State machine specs

TLA+ models of the app's implicit state machines, written to find lifecycle
and concurrency bugs (method: find the machine, map it with code evidence,
model-check small bounds with TLC, confirm each counterexample in the code).
Each machine has a map (`<Machine>.md`), a spec (`<Machine>.tla`) and a
config for the fixed code (`<Machine>.cfg`). Configs named `<Machine>_*.cfg`
reproduce the counterexamples against the code before the fixes.

Line numbers in the maps refer to `fork/android` at a0a552a.

| Machine | Map | Result on a0a552a | Result after fixes |
| --- | --- | --- | --- |
| BLE scan control | [BleScan.md](BleScan.md) | 3 properties fail | passes |
| Connection lifecycle | [Connection.md](Connection.md) | `ConnectedHasSocket` fails | passes |
| State observer, ear detection, conversation awareness | [StateObserver.md](StateObserver.md) | `VolumeRestored`, `EarHandled` fail | passes |
| Head gestures during calls | [CallGestures.md](CallGestures.md) | `OnlyRingingCalls` fails | passes |
| Island overlay | [IslandWindow.md](IslandWindow.md) | `KeepOpenHonored`, `NoLeakedOwner` fail | passes |

A passing model only covers what it models; each map says what it leaves out.

## Running TLC

Needs JDK 11+ and `tla2tools.jar` from a
[TLA+ release](https://github.com/tlaplus/tlaplus/releases) (checked with
1.8.0).

```sh
cd android/specs
java -cp tla2tools.jar tlc2.TLC -deadlock -config BleScan.cfg BleScan.tla
java -cp tla2tools.jar tlc2.TLC -deadlock -config BleScan_bug_ghost.cfg BleScan.tla
```

`-deadlock` turns off deadlock checking: the models stop when the
environment has nothing left to do, which is not a bug.
