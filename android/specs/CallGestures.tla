--------------------------- MODULE CallGestures ---------------------------
(***************************************************************************)
(* Head gestures to answer or decline a ringing call: telephonyCallback in  *)
(* services/LibrePodsService.kt:184 with GestureDetector (core/utils).       *)
(*                                                                          *)
(* FIXED = TRUE models fix/tla-call-gesture-reset: leaving RINGING clears    *)
(* isCallRinging and stops gesture detection whatever the buds are doing.   *)
(*                                                                          *)
(* Left out: the motion stream and the detector's thresholds (a gesture is  *)
(* one step), head tracking start/stop packets, several devices, toasts.    *)
(***************************************************************************)
EXTENDS Naturals

CONSTANTS FIXED

VARIABLES
    call,      \* "idle" | "ringing" | "offhook"
    ringing,   \* isCallRinging
    detecting, \* GestureDetector.isRunning
    inEar,     \* a bud is in an ear and the AirPods are CONNECTED (the lookup at line 230 succeeds)
    acted      \* what a gesture did: "none" | "ok" | "wrong" (acted on a call that is not ringing)

vars == <<call, ringing, detecting, inEar, acted>>

TypeOK ==
    /\ call \in {"idle", "ringing", "offhook"}
    /\ ringing \in BOOLEAN /\ detecting \in BOOLEAN /\ inEar \in BOOLEAN
    /\ acted \in {"none", "ok", "wrong"}

Init == call = "idle" /\ ringing = FALSE /\ detecting = FALSE /\ inEar \in BOOLEAN /\ acted = "none"

(* onCallStateChanged(RINGING), line 186: detection starts if a bud is in *)
Ring ==
    /\ call = "idle"
    /\ call' = "ringing"
    /\ ringing' = TRUE
    /\ detecting' = (detecting \/ inEar)
    /\ UNCHANGED <<inEar, acted>>

(* any other state, line 228: stop only if the in-ear lookup succeeds *)
Leave(to) ==
    /\ call' = to
    /\ IF FIXED
       THEN ringing' = FALSE /\ detecting' = FALSE
       ELSE /\ UNCHANGED ringing
            /\ detecting' = IF ringing /\ inEar THEN FALSE ELSE detecting
    /\ UNCHANGED <<inEar, acted>>

Answer == call = "ringing" /\ Leave("offhook")
HangUp == call \in {"ringing", "offhook"} /\ Leave("idle")

Buds ==
    /\ inEar' = ~inEar
    /\ UNCHANGED <<call, ringing, detecting, acted>>

(* the detector reports a nod or shake: callback (line 195) then stopDetection *)
Gesture ==
    /\ detecting
    /\ detecting' = FALSE
    /\ IF ringing
       THEN /\ acted' = IF call = "ringing" THEN "ok" ELSE "wrong"   \* acceptRingingCall / endCall
            /\ ringing' = FALSE
       ELSE UNCHANGED <<acted, ringing>>
    /\ UNCHANGED <<call, inEar>>

Next == Ring \/ Answer \/ HangUp \/ Buds \/ Gesture

Spec == Init /\ [][Next]_vars

(* A gesture only ever answers or declines a call that is ringing. *)
OnlyRingingCalls == acted # "wrong"
=============================================================================
