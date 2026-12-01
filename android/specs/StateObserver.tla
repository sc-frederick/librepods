--------------------------- MODULE StateObserver ---------------------------
(***************************************************************************)
(* The service's reaction to AppleState changes: observeAppleState in      *)
(* services/LibrePodsService.kt:693, fed by one StateFlow that the AACP     *)
(* reader, the BLE scanner and onDeviceConnected's cache reload all write.  *)
(* Covers the ear-detection pause and the conversation-awareness volume     *)
(* (MediaController.startSpeaking/duckVolume/stopSpeaking).                 *)
(*                                                                          *)
(* A StateFlow collector sees only the latest value when it gets to run     *)
(* (conflation), so several writes can reach it as one change.              *)
(*                                                                          *)
(* FIX_WHEN and FIX_RELOAD together model fix/tla-state-observer-drops:     *)
(* every changed aspect is handled (not only the first branch of the when), *)
(* and the cache reload on connect keeps the live state instead of          *)
(* resetting it to AppleState().                                            *)
(*                                                                          *)
(* Left out: lid/proximity card, capabilities, control states, heart rate,  *)
(* recording, island and A2DP side effects other than the pause, the        *)
(* volume ramp itself (a duck/restore is one step), states 2/8/9 of         *)
(* conversation awareness (2 behaves like 1, 6..9 like 7), and more than    *)
(* one device.                                                              *)
(***************************************************************************)
EXTENDS Naturals

CONSTANTS FIX_WHEN,     \* handle every changed aspect, not only the first when branch
          FIX_RELOAD,   \* the cache reload on connect keeps the live state
          CA_CONFLATE   \* two conversation-awareness packets may reach the collector as one change

Rec(a, b, e, c) == [acc |-> a, bat |-> b, ear |-> e, ca |-> c]
Default == Rec("U", 0, "N", 0)   \* AppleState() for these fields

VARIABLES
    cur,        \* device.state.value
    prev,       \* the collector's previousState
    connected,  \* AACP connected (BLE only writes componentState while not connected)
    worn,       \* the buds are really in the ears
    ducked,     \* the music volume is lowered for conversation awareness
    initial,    \* MediaController.initialVolume != null
    earActed,   \* the ear presence the collector last acted on
    sensorEar,  \* the ear presence last reported by BLE or AACP
    spurious    \* the collector paused (force) on an ear state no sensor reported

vars == <<cur, prev, connected, worn, ducked, initial, earActed, sensorEar, spurious>>

TypeOK ==
    /\ cur \in [acc : {"U", "I"}, bat : {0, 1}, ear : {"N", "F"}, ca : {0, 1, 3, 7}]
    /\ prev \in [acc : {"U", "I"}, bat : {0, 1}, ear : {"N", "F"}, ca : {0, 1, 3, 7}]
    /\ connected \in BOOLEAN /\ worn \in BOOLEAN
    /\ ducked \in BOOLEAN /\ initial \in BOOLEAN
    /\ earActed \in {"N", "F"} /\ sensorEar \in {"N", "F"} /\ spurious \in BOOLEAN

Init ==
    /\ cur = Default /\ prev = Default
    /\ connected = FALSE /\ worn = FALSE
    /\ ducked = FALSE /\ initial = FALSE
    /\ earActed = "N" /\ sensorEar = "N" /\ spurious = FALSE

Others == <<connected, worn, ducked, initial, earActed, sensorEar, spurious>>

(* ---- writers ---- *)

(* BLE advert: accessory state byte (BLEManager.kt:446) or battery (424) *)
BleAcc ==
    /\ cur' = [cur EXCEPT !.acc = IF @ = "U" THEN "I" ELSE "U"]
    /\ UNCHANGED <<prev>> /\ UNCHANGED Others

Battery == \* BLE battery (BLEManager.kt:424) or AACP BATTERY_INFO (AACPManager.kt:322)
    /\ cur' = [cur EXCEPT !.bat = 1 - @]
    /\ UNCHANGED <<prev>> /\ UNCHANGED Others

PutInOrTakeOut ==
    /\ worn' = ~worn
    /\ UNCHANGED <<cur, prev, connected, ducked, initial, earActed, sensorEar, spurious>>

(* componentState from BLE while not connected (BLEManager.kt:476) or from *)
(* AACP EAR_DETECTION while connected (AACPManager.kt:389)                 *)
EarReport ==
    /\ cur.ear # (IF worn THEN "F" ELSE "N")
    /\ cur' = [cur EXCEPT !.ear = IF worn THEN "F" ELSE "N"]
    /\ sensorEar' = cur'.ear
    /\ UNCHANGED <<prev, connected, worn, ducked, initial, earActed, spurious>>

(* AACP CONVERSATION_AWARENESS (AACPManager.kt:401): 1 started speaking,   *)
(* 3 stopped, 7 volume back. Without CA_CONFLATE a packet only arrives once *)
(* the collector has seen the previous one (they are seconds apart).        *)
CaNext(c) == CASE c = 0 -> {1}
               [] c = 1 -> {3, 7}
               [] c = 3 -> {1, 7}
               [] c = 7 -> {1}
CaPacket ==
    /\ connected
    /\ CA_CONFLATE \/ prev.ca = cur.ca
    /\ \E c \in CaNext(cur.ca) : cur' = [cur EXCEPT !.ca = c]
    /\ UNCHANGED <<prev>> /\ UNCHANGED Others

(* ACL up: lane connect() succeeds, and onDeviceConnected reloads the cache *)
(* (LibrePodsService.kt:391-419): loadInitialState(AppleState().copy(...)). *)
Connect ==
    /\ ~connected
    /\ connected' = TRUE
    /\ cur' = IF FIX_RELOAD THEN cur ELSE Default
    /\ UNCHANGED <<prev, worn, ducked, initial, earActed, sensorEar, spurious>>

(* AACPManager.disconnect (line 1026): battery statuses become DISCONNECTED *)
Disconnect ==
    /\ connected
    /\ connected' = FALSE
    /\ cur' = [cur EXCEPT !.bat = 1 - @]
    /\ UNCHANGED <<prev, worn, ducked, initial, earActed, sensorEar, spurious>>

(* ---- the collector, LibrePodsService.kt:697-970 ---- *)
Aspects == <<"acc", "bat", "ear", "ca">>   \* order of the when branches
Differs(a) == prev[a] # cur[a]
FirstDiff == CHOOSE i \in 1..4 : Differs(Aspects[i]) /\ \A j \in 1..(i - 1) : ~Differs(Aspects[j])
Handled(a) ==
    /\ Differs(a)
    /\ IF FIX_WHEN THEN TRUE ELSE Aspects[FirstDiff] = a

Collect ==
    /\ prev # cur
    /\ prev' = cur
    \* processComponentStateChange (line 1370): FULL -> NONE pauses with force
    /\ IF Handled("ear")
       THEN /\ earActed' = cur.ear
            /\ spurious' = (spurious \/ (prev.ear = "F" /\ cur.ear = "N" /\ sensorEar = "F"))
       ELSE UNCHANGED <<earActed, spurious>>
    \* conversation awareness (line 898)
    /\ IF Handled("ca")
       THEN CASE cur.ca = 1 -> initial' = TRUE /\ ducked' = TRUE       \* startSpeaking + duckVolume
              [] cur.ca = 3 -> ducked' = TRUE /\ UNCHANGED initial    \* duckVolume only
              [] cur.ca = 7 -> IF initial                              \* stopSpeaking
                               THEN ducked' = FALSE /\ initial' = FALSE
                               ELSE UNCHANGED <<ducked, initial>>
              [] OTHER -> UNCHANGED <<ducked, initial>>
       ELSE UNCHANGED <<ducked, initial>>
    /\ UNCHANGED <<cur, connected, worn, sensorEar>>

Next == BleAcc \/ Battery \/ PutInOrTakeOut \/ EarReport \/ CaPacket \/ Connect \/ Disconnect \/ Collect

Spec == Init /\ [][Next]_vars /\ WF_vars(Collect)

----------------------------------------------------------------------------
Caught == prev = cur

(* Once the collector has caught up it has acted on the current ear presence. *)
EarHandled == Caught => earActed = cur.ear

(* Once the collector has caught up with "volume back", the volume is back. *)
VolumeRestored == (Caught /\ cur.ca = 7) => ~ducked

(* Ear detection never pauses because of a state the code made up. *)
NoSpuriousPause == ~spurious
=============================================================================
