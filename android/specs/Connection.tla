---------------------------- MODULE Connection ----------------------------
(***************************************************************************)
(* AirPods connection lifecycle: ConnectionState in core/devices/          *)
(* AppleDevice.kt, the AACP socket in AACPManager.connect/disconnect, the   *)
(* single-lane connectionDispatcher in services/LibrePodsService.kt, the    *)
(* BLE AVAILABLE/timeout writes in BLEManager, and the two UI buttons that  *)
(* call connect()/disconnect() off the lane (DeviceListScreen.kt:229,       *)
(* AppleViewModel.kt:147).                                                  *)
(*                                                                          *)
(* FIXED = TRUE models fix/tla-connect-disconnect-lock (disconnect() takes  *)
(* the same lock as connect()).                                             *)
(*                                                                          *)
(* Left out: init packets, the reader's packet handling, ATT, A2DP/HFP,     *)
(* more than one device, the DB load in onDeviceConnected (StateObserver),  *)
(* createDevice, and the microsecond check-then-act windows of the BLE      *)
(* writes (modeled as atomic).                                              *)
(***************************************************************************)
EXTENDS Naturals, Sequences

CONSTANTS FIXED,
          EOF_WITHOUT_ACL,  \* the AirPods may close AACP while the ACL link stays (unconfirmed)
          QLen              \* bound on the lane queue

States == {"DISCONNECTED", "AVAILABLE", "CONNECTING", "CONNECTED", "DISCONNECTING"}
Workers == {"lane", "ui"}

VARIABLES
    cs,       \* AppleDevice._connectionState
    sock,     \* AACPManager.socket: "none" | "pending" (created, connecting) | "open"
    eof,      \* the reader has exited (peer closed or read failed); isConnected stays TRUE
    acl,      \* the Bluetooth link to the AirPods is up
    queue,    \* jobs waiting on connectionDispatcher
    pc,       \* per worker: program counter
    op,       \* per worker: the operation it runs
    ok,       \* per worker: result of socket.connect()
    lock      \* holder of AppleDevice.connectLock, or "none"

vars == <<cs, sock, eof, acl, queue, pc, op, ok, lock>>

TypeOK ==
    /\ cs \in States
    /\ sock \in {"none", "pending", "open"}
    /\ eof \in BOOLEAN /\ acl \in BOOLEAN
    /\ queue \in Seq({"conn", "connIf", "disc"}) /\ Len(queue) <= QLen
    /\ pc \in [Workers -> {"idle", "c1", "c2", "c3", "c4", "c5", "d1", "d2", "d3"}]
    /\ op \in [Workers -> {"none", "conn", "connIf", "disc"}]
    /\ ok \in [Workers -> BOOLEAN]
    /\ lock \in Workers \cup {"none"}

Init ==
    /\ cs = "DISCONNECTED" /\ sock = "none" /\ eof = FALSE
    /\ acl = FALSE /\ queue = <<>>
    /\ pc = [w \in Workers |-> "idle"] /\ op = [w \in Workers |-> "none"]
    /\ ok = [w \in Workers |-> FALSE] /\ lock = "none"

\* The bound disables the environment while the queue is full; it never drops a job.
Enqueue(job) == Len(queue) < QLen /\ queue' = Append(queue, job)

----------------------------------------------------------------------------
(* Environment *)

(* ACL_CONNECTED (or UUID) -> onDeviceConnected, LibrePodsService.kt:377:   *)
(* returns on the main thread if CONNECTED, else queues "connect unless     *)
(* connected" (line 428).                                                   *)
AclUp ==
    /\ ~acl /\ acl' = TRUE
    /\ Len(queue) < QLen
    /\ IF cs # "CONNECTED" THEN Enqueue("connIf") ELSE UNCHANGED queue
    /\ UNCHANGED <<cs, sock, eof, pc, op, ok, lock>>

(* ACL_DISCONNECTED -> onDeviceDisconnected (line 444) queues disconnect().  *)
(* The AACP channel dies with the link.                                     *)
AclDown ==
    /\ acl /\ acl' = FALSE
    /\ eof' = (sock = "open")
    /\ Enqueue("disc")
    /\ UNCHANGED <<cs, sock, pc, op, ok, lock>>

(* The reader sees EOF while the link stays up (AACPManager.kt:206). *)
PeerCloses ==
    /\ EOF_WITHOUT_ACL /\ acl /\ sock = "open" /\ ~eof
    /\ eof' = TRUE
    /\ UNCHANGED <<cs, sock, acl, queue, pc, op, ok, lock>>

(* BLE advert: DISCONNECTED -> AVAILABLE (BLEManager.kt:472); the observer  *)
(* in observeConnectionState (line 652) may then queue a connect.           *)
BleSeen ==
    /\ cs = "DISCONNECTED"
    /\ cs' = "AVAILABLE"
    /\ \/ Enqueue("conn")
       \/ UNCHANGED queue
    /\ UNCHANGED <<sock, eof, acl, pc, op, ok, lock>>

(* timeout checker: AVAILABLE -> DISCONNECTED (BLEManager.kt:105) *)
BleTimeout ==
    /\ cs = "AVAILABLE"
    /\ cs' = "DISCONNECTED"
    /\ UNCHANGED <<sock, eof, acl, queue, pc, op, ok, lock>>

(* proximity card, phone/media takeover: connectInBackground (line 109) *)
Takeover ==
    /\ Enqueue("conn")
    /\ UNCHANGED <<cs, sock, eof, acl, pc, op, ok, lock>>

----------------------------------------------------------------------------
(* Workers. "lane" takes jobs from the queue; "ui" is a button press on      *)
(* Dispatchers.IO.                                                          *)

LaneTake ==
    /\ pc["lane"] = "idle" /\ queue # <<>>
    /\ LET job == Head(queue) IN
       /\ queue' = Tail(queue)
       /\ op' = [op EXCEPT !["lane"] = job]
       /\ pc' = [pc EXCEPT !["lane"] =
                    IF job = "disc" THEN "d1"
                    ELSE IF job = "connIf" /\ cs = "CONNECTED" THEN "idle"
                    ELSE "c1"]
    /\ UNCHANGED <<cs, sock, eof, acl, ok, lock>>

(* DeviceListScreen.kt:229 shows Connect for AVAILABLE and DISCONNECTED *)
UiConnect ==
    /\ pc["ui"] = "idle" /\ cs \in {"AVAILABLE", "DISCONNECTED"}
    /\ pc' = [pc EXCEPT !["ui"] = "c1"] /\ op' = [op EXCEPT !["ui"] = "conn"]
    /\ UNCHANGED <<cs, sock, eof, acl, queue, ok, lock>>

(* AppleSettingsScreen.kt:579: Disconnect is always shown *)
UiDisconnect ==
    /\ pc["ui"] = "idle"
    /\ pc' = [pc EXCEPT !["ui"] = "d1"] /\ op' = [op EXCEPT !["ui"] = "disc"]
    /\ UNCHANGED <<cs, sock, eof, acl, queue, ok, lock>>

(* ---- AppleDevice.connect(), synchronized(connectLock), AppleDevice.kt:147 ---- *)
C1(w) == \* take the lock, CONNECTING
    /\ pc[w] = "c1" /\ lock = "none"
    /\ lock' = w
    /\ cs' = "CONNECTING"
    /\ pc' = [pc EXCEPT ![w] = "c2"]
    /\ UNCHANGED <<sock, eof, acl, queue, op, ok>>

C2(w) == \* AACPManager.connect(): "Already connected" if isConnected, else a new socket
    /\ pc[w] = "c2"
    /\ IF sock = "open"
       THEN /\ ok' = [ok EXCEPT ![w] = TRUE] /\ pc' = [pc EXCEPT ![w] = "c5"]
            /\ UNCHANGED <<sock, eof>>
       ELSE /\ sock' = "pending" /\ eof' = FALSE
            /\ pc' = [pc EXCEPT ![w] = "c3"] /\ UNCHANGED ok
    /\ UNCHANGED <<cs, acl, queue, op, lock>>

C3(w) == \* socket.connect() returns or throws (also throws once the socket is closed)
    /\ pc[w] = "c3"
    /\ IF sock = "pending" /\ acl
       THEN /\ sock' = "open" /\ ok' = [ok EXCEPT ![w] = TRUE] /\ pc' = [pc EXCEPT ![w] = "c4"]
       ELSE /\ ok' = [ok EXCEPT ![w] = FALSE] /\ pc' = [pc EXCEPT ![w] = "c5"] /\ UNCHANGED sock
    /\ UNCHANGED <<cs, eof, acl, queue, op, lock>>

C4(w) == \* heart-rate session, initJob, readerJob on the local socket (AACPManager.kt:175-228)
    /\ pc[w] = "c4"
    /\ eof' = (sock # "open")   \* a reader on a socket that was closed meanwhile exits at once
    /\ pc' = [pc EXCEPT ![w] = "c5"]
    /\ UNCHANGED <<cs, sock, acl, queue, op, ok, lock>>

C5(w) == \* CONNECTED or DISCONNECTED, release the lock (AppleDevice.kt:164)
    /\ pc[w] = "c5"
    /\ cs' = IF ok[w] THEN "CONNECTED" ELSE "DISCONNECTED"
    /\ lock' = "none"
    /\ pc' = [pc EXCEPT ![w] = "idle"] /\ op' = [op EXCEPT ![w] = "none"]
    /\ UNCHANGED <<sock, eof, acl, queue, ok>>

(* ---- AppleDevice.disconnect(), AppleDevice.kt:174; no lock before the fix ---- *)
D1(w) ==
    /\ pc[w] = "d1"
    /\ IF FIXED THEN lock = "none" /\ lock' = w ELSE UNCHANGED lock
    /\ cs' = "DISCONNECTING"
    /\ pc' = [pc EXCEPT ![w] = "d2"]
    /\ UNCHANGED <<sock, eof, acl, queue, op, ok>>

D2(w) == \* aacp.disconnect(): cancel jobs, close, socket = null; bluetoothDevice.disconnect()
    /\ pc[w] = "d2"
    /\ sock' = "none" /\ eof' = FALSE
    /\ pc' = [pc EXCEPT ![w] = "d3"]
    /\ UNCHANGED <<cs, acl, queue, op, ok, lock>>

D3(w) ==
    /\ pc[w] = "d3"
    /\ cs' = "DISCONNECTED"
    /\ lock' = IF FIXED THEN "none" ELSE lock
    /\ pc' = [pc EXCEPT ![w] = "idle"] /\ op' = [op EXCEPT ![w] = "none"]
    /\ UNCHANGED <<sock, eof, acl, queue, ok>>

Worker(w) == C1(w) \/ C2(w) \/ C3(w) \/ C4(w) \/ C5(w) \/ D1(w) \/ D2(w) \/ D3(w)

Env == AclUp \/ AclDown \/ PeerCloses \/ BleSeen \/ BleTimeout \/ Takeover \/ UiConnect \/ UiDisconnect

Next == Env \/ LaneTake \/ \E w \in Workers : Worker(w)

Fairness ==
    /\ WF_vars(LaneTake)
    /\ \A w \in Workers : WF_vars(Worker(w))

Spec == Init /\ [][Next]_vars /\ Fairness

----------------------------------------------------------------------------
Quiet == queue = <<>> /\ \A w \in Workers : pc[w] = "idle"

(* When nothing is in flight, CONNECTED means there is an open AACP socket. *)
ConnectedHasSocket == Quiet => (cs = "CONNECTED" => sock = "open")

(* When nothing is in flight, an open socket is reported as CONNECTED. *)
SocketIsReported == Quiet => (sock = "open" /\ ~eof => cs = "CONNECTED")

(* A CONNECTED device whose AACP channel is dead while the link is up is     *)
(* eventually reconnected or reported as not connected.                     *)
DeadChannelRecovers ==
    [](cs = "CONNECTED" /\ eof /\ acl => <>(~eof \/ cs # "CONNECTED" \/ ~acl))
=============================================================================
