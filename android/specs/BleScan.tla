---------------------------- MODULE BleScan ----------------------------
(***************************************************************************)
(* BLE scan control in core/bluetooth/ble/BLEManager.kt, with the one      *)
(* AirPods device whose adverts it tracks for the timeout checker and for  *)
(* getCandidateDevicesForProxConnect().                                    *)
(*                                                                         *)
(* FIXED = FALSE models fork/android (a0a552a); FIXED = TRUE models the    *)
(* code on fork/tla-fixes (fix/tla-ble-ghost-candidate, fix/tla-ble-bt-toggle)*)
(*                                                                         *)
(* Left out: real time (delays are "the job may fire later"), the 10 s     *)
(* grace length, report delays and the flush loop, scan mode settings      *)
(* (updateScanMode/updateReportDelay behave like a screen-on reschedule),  *)
(* more than one device, IRK/RPA resolution, advert contents, and the      *)
(* data race on lastSeenMap (see BleScan.md).                              *)
(***************************************************************************)
EXTENDS Naturals

CONSTANTS FIXED,          \* model the fixed code
          STALE_FAIL,     \* onScanFailed may be delivered after a later start (candidate, unconfirmed)
          MaxStarts,      \* MAX_STARTS_PER_WINDOW (4)
          PlatformLimit,  \* Android refuses the 6th start in 30 s (5)
          MaxFailures     \* bound on registration failures, keeps liveness meaningful

VARIABLES
    wanted,    \* BLEManager.wanted
    screenOn,  \* BLEManager.screenOn
    btOn,      \* adapter state (not tracked by the code before the fix)
    running,   \* BLEManager.running: the profile the code believes is scanning
    radio,     \* the scan the platform actually runs for our callback
    pending,   \* applyJob: "none" | "now" | "grace" | "retry"
    starts,    \* starts inside the current 30 s window (recentStarts and the platform's count)
    failQ,     \* an onScanFailed is posted to the main thread
    failures,  \* registration failures so far
    \* one device, as lastSeenMap and the timeout checker see it
    inRange,   \* the AirPods are advertising near the phone
    everSeen,  \* lastSeen > 0
    fresh,     \* now - lastSeen <= timeoutDuration
    timedOut   \* the checker set AVAILABLE -> DISCONNECTED and no advert came since

vars == <<wanted, screenOn, btOn, running, radio, pending, starts, failQ, failures,
          inRange, everSeen, fresh, timedOut>>
devVars == <<inRange, everSeen, fresh, timedOut>>

Profiles == {"none", "fast", "slow"}
Desired == IF screenOn THEN "fast" ELSE "slow"

TypeOK ==
    /\ wanted \in BOOLEAN /\ screenOn \in BOOLEAN /\ btOn \in BOOLEAN
    /\ running \in Profiles /\ radio \in Profiles
    /\ pending \in {"none", "now", "grace", "retry"}
    /\ starts \in 0..PlatformLimit
    /\ failQ \in BOOLEAN /\ failures \in 0..MaxFailures
    /\ inRange \in BOOLEAN /\ everSeen \in BOOLEAN /\ fresh \in BOOLEAN /\ timedOut \in BOOLEAN

Init ==
    /\ wanted = FALSE /\ screenOn \in BOOLEAN /\ btOn \in BOOLEAN
    /\ running = "none" /\ radio = "none" /\ pending = "none"
    /\ starts = 0 /\ failQ = FALSE /\ failures = 0
    /\ inRange \in BOOLEAN /\ everSeen = FALSE /\ fresh = FALSE /\ timedOut = FALSE

(* stopScan(), BLEManager.kt:274 returns before calling the platform when    *)
(* running == null (line 277), whatever the radio is doing. Unchanged by the *)
(* fixes; it only matters on the unconfirmed STALE_FAIL path.               *)
StopRadio(r) == IF running = "none" THEN r ELSE "none"

\* lastSeenMap.replaceAll at BLEManager.kt:258
Bump == IF FIXED THEN fresh ELSE everSeen

(* start(), BLEManager.kt:142 *)
Start ==
    /\ ~wanted
    /\ wanted' = TRUE
    /\ pending' = "now"
    /\ UNCHANGED <<screenOn, btOn, running, radio, starts, failQ, failures>> /\ UNCHANGED devVars

(* stop(), BLEManager.kt:148: cancels applyJob, stopScan() *)
Stop ==
    /\ wanted
    /\ wanted' = FALSE
    /\ pending' = "none"
    /\ running' = "none"
    /\ radio' = IF btOn THEN StopRadio(radio) ELSE "none"
    /\ UNCHANGED <<screenOn, btOn, starts, failQ, failures>> /\ UNCHANGED devVars

(* setScreenOn(), BLEManager.kt:162 *)
Screen ==
    /\ screenOn' = ~screenOn
    /\ pending' = IF screenOn' THEN "now" ELSE "grace"
    /\ UNCHANGED <<wanted, btOn, running, radio, starts, failQ, failures>> /\ UNCHANGED devVars

(* The applyJob body: delay(after); delay(startBudgetWait()); applyProfile()  *)
(* BLEManager.kt:170-211. The budget wait is "fire only while starts < Max".  *)
Fire ==
    /\ pending # "none"
    /\ starts < MaxStarts
    \* onScanFailed is posted to the main looper; without STALE_FAIL it is
    \* delivered before the next applyJob runs.
    /\ STALE_FAIL \/ ~failQ
    /\ pending' = "none"
    /\ UNCHANGED <<wanted, screenOn, btOn>>
    /\ IF ~wanted \/ Desired = running
       THEN UNCHANGED <<running, radio, starts, failQ, failures>> /\ UNCHANGED devVars
       ELSE IF ~btOn
            \* stopScan() then startScan() finds no bluetoothLeScanner (line 215)
            THEN /\ running' = "none" /\ radio' = "none"
                 /\ UNCHANGED <<starts, failQ, failures>> /\ UNCHANGED devVars
            ELSE LET r0 == StopRadio(radio) IN
                 /\ starts' = starts + 1
                 /\ \/ \* platform accepts; if a scan is still registered for the
                       \* callback it answers SCAN_FAILED_ALREADY_STARTED, which is ignored
                       /\ starts < PlatformLimit
                       /\ radio' = IF r0 = "none" THEN Desired ELSE r0
                       /\ running' = Desired
                       /\ fresh' = Bump
                       /\ UNCHANGED <<failQ, failures, inRange, everSeen, timedOut>>
                    \/ \* registration fails: onScanFailed is posted, startScan() returns
                       \* normally and sets running (line 252)
                       /\ failures < MaxFailures
                       /\ failures' = failures + 1
                       /\ radio' = r0
                       /\ running' = Desired
                       /\ failQ' = TRUE
                       /\ fresh' = Bump
                       /\ UNCHANGED <<inRange, everSeen, timedOut>>
                    \/ \* scanning too frequently: silently nothing (never with the budget)
                       /\ starts >= PlatformLimit
                       /\ radio' = r0 /\ running' = Desired
                       /\ UNCHANGED <<failQ, failures>> /\ UNCHANGED devVars

(* onScanFailed(), BLEManager.kt:129 *)
ScanFailed ==
    /\ failQ
    /\ failQ' = FALSE
    /\ running' = "none"
    /\ pending' = "retry"
    /\ UNCHANGED <<wanted, screenOn, btOn, radio, starts, failures>> /\ UNCHANGED devVars

(* The adapter turns off: the platform drops every scan. The fix listens for   *)
(* ACTION_STATE_CHANGED (LibrePodsService adapterStateReceiver) and calls     *)
(* BLEManager.onBluetoothStateChanged: forget the scan on STATE_OFF,           *)
(* scheduleApply(0) on STATE_ON.                                              *)
BtOff ==
    /\ btOn
    /\ btOn' = FALSE
    /\ radio' = "none"
    /\ running' = IF FIXED THEN "none" ELSE running
    /\ pending' = IF FIXED THEN "none" ELSE pending   \* the fix also cancels applyJob
    /\ UNCHANGED <<wanted, screenOn, starts, failQ, failures>> /\ UNCHANGED devVars

BtOnAct ==
    /\ ~btOn
    /\ btOn' = TRUE
    /\ pending' = IF FIXED THEN "now" ELSE pending
    /\ UNCHANGED <<wanted, screenOn, running, radio, starts, failQ, failures>> /\ UNCHANGED devVars

(* 30 s pass: the oldest starts leave the window *)
WindowPasses ==
    /\ starts > 0
    /\ starts' = 0
    /\ UNCHANGED <<wanted, screenOn, btOn, running, radio, pending, failQ, failures>> /\ UNCHANGED devVars

(* ---- the device ---- *)
Move ==
    /\ inRange' = ~inRange
    /\ UNCHANGED <<everSeen, fresh, timedOut>>
    /\ UNCHANGED <<wanted, screenOn, btOn, running, radio, pending, starts, failQ, failures>>

(* handleResolvedAppleBudsAdvertisement: lastSeenMap[mac] = now, DISCONNECTED -> AVAILABLE *)
Advert ==
    /\ radio # "none" /\ inRange
    /\ everSeen' = TRUE /\ fresh' = TRUE /\ timedOut' = FALSE
    /\ UNCHANGED inRange
    /\ UNCHANGED <<wanted, screenOn, btOn, running, radio, pending, starts, failQ, failures>>

(* time passes without an advert *)
Age ==
    /\ fresh
    /\ fresh' = FALSE
    /\ UNCHANGED <<inRange, everSeen, timedOut>>
    /\ UNCHANGED <<wanted, screenOn, btOn, running, radio, pending, starts, failQ, failures>>

(* startTimeoutChecker(), BLEManager.kt:92: AVAILABLE and stale -> DISCONNECTED *)
Checker ==
    /\ everSeen /\ ~fresh /\ ~timedOut
    /\ timedOut' = TRUE
    /\ UNCHANGED <<inRange, everSeen, fresh>>
    /\ UNCHANGED <<wanted, screenOn, btOn, running, radio, pending, starts, failQ, failures>>

Next ==
    \/ Start \/ Stop \/ Screen \/ Fire \/ ScanFailed \/ BtOff \/ BtOnAct \/ WindowPasses
    \/ Move \/ Advert \/ Age \/ Checker

Fairness ==
    /\ WF_vars(Fire) /\ WF_vars(ScanFailed) /\ WF_vars(WindowPasses)

Spec == Init /\ [][Next]_vars /\ Fairness

----------------------------------------------------------------------------
(* Safety *)

\* Never more starts in a window than Android allows (the 6th is silently refused).
BudgetOK == starts < PlatformLimit

\* getCandidateDevicesForProxConnect() calls a device fresh only if an advert
\* actually arrived since the checker declared it gone.
NoGhostCandidate == timedOut => ~fresh

\* Once stop() has run, nothing scans for us.
NoScanWhenUnwanted == ~wanted => radio = "none"

\* With nothing pending, what the code believes runs is what runs.
BeliefMatches ==
    (wanted /\ btOn /\ pending = "none" /\ ~failQ) => running = radio

(* Liveness: if the inputs settle with scanning wanted and Bluetooth on, the  *)
(* radio ends up scanning with the profile for the screen state.             *)
Converges ==
    \A s \in BOOLEAN :
        <>[](wanted /\ btOn /\ screenOn = s) => <>[](radio = (IF s THEN "fast" ELSE "slow"))
=============================================================================
