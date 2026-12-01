--------------------------- MODULE IslandWindow ---------------------------
(***************************************************************************)
(* The island overlay: presentation/overlays/IslandWindow.kt (show, close,  *)
(* the 4.5 s auto-close timer, keepOpen, updateContext, cleanupAndRemoveView)*)
(* with the close animation in IslandContent.kt:107-149 that calls onClosed.*)
(*                                                                          *)
(* FIXED = TRUE models fix/tla-island-lifecycle: show(keepOpen = true)       *)
(* cancels a pending auto-close, and updateContext stops the lifecycle owner *)
(* of the view it replaces and only re-adds a view that was showing.        *)
(*                                                                          *)
(* Left out: COMPACT/EXPANDED sizes and drag gestures (changeState), the    *)
(* keepCompactVisible setting (the timer is modeled as closing), window     *)
(* params, settings updates, ProximityCardWindow (same updateContext shape, *)
(* re-adds only when visible; see IslandWindow.md).                         *)
(***************************************************************************)
EXTENDS Naturals

CONSTANTS FIXED, MaxOwners

VARIABLES
    state,     \* islandState: "open" (COMPACT/EXPANDED) | "close"
    attached,  \* composeView is added to the window manager
    hasView,   \* composeView != null
    owners,    \* lifecycle owners started and never stopped (including the current one)
    current,   \* the current owner is started
    timer,     \* an auto-close runnable is posted
    keep,      \* the last show() asked to keep the island open
    animating  \* the close animation runs and will call onClosed

vars == <<state, attached, hasView, owners, current, timer, keep, animating>>

TypeOK ==
    /\ state \in {"open", "close"} /\ attached \in BOOLEAN /\ hasView \in BOOLEAN
    /\ owners \in 0..MaxOwners /\ current \in BOOLEAN /\ timer \in BOOLEAN
    /\ keep \in BOOLEAN /\ animating \in BOOLEAN

Init ==
    /\ state = "close" /\ attached = FALSE /\ hasView = FALSE
    /\ owners = 0 /\ current = FALSE /\ timer = FALSE /\ keep = FALSE /\ animating = FALSE

(* lifecycleOwner?.start(); windowManager.addView(...) *)
Attach ==
    /\ attached' = TRUE
    /\ IF current THEN UNCHANGED <<owners, current>>
       ELSE owners' = owners + 1 /\ current' = TRUE

(* show(), IslandWindow.kt:173 *)
Show(k) ==
    /\ owners < MaxOwners
    /\ hasView' = TRUE
    /\ state' = "open"
    /\ animating' = FALSE   \* the LaunchedEffect for CLOSE is cancelled by the new key
    /\ IF attached THEN UNCHANGED <<attached, owners, current>> ELSE Attach
    /\ keep' = k
    /\ timer' = IF k THEN (IF FIXED THEN FALSE ELSE timer) ELSE TRUE

(* close(), line 355: CLOSE, the content animates and then calls onClosed *)
Close ==
    /\ state' = "close"
    /\ timer' = FALSE
    /\ animating' = attached
    /\ UNCHANGED <<attached, hasView, owners, current, keep>>

(* the auto-close runnable, line 344 (keepCompactVisible off) *)
Timer ==
    /\ timer
    /\ timer' = FALSE
    /\ state' = "close"
    /\ animating' = attached
    /\ UNCHANGED <<attached, hasView, owners, current, keep>>

(* onClosed -> cleanupAndRemoveView, line 366 *)
Closed ==
    /\ animating /\ state = "close"
    /\ animating' = FALSE
    /\ attached' = FALSE /\ hasView' = FALSE
    /\ owners' = IF current THEN owners - 1 ELSE owners
    /\ current' = FALSE
    /\ UNCHANGED <<state, timer, keep>>

(* updateContext(), line 109: remove the view, make a new one (and owner), add it *)
UpdateContext ==
    /\ owners < MaxOwners
    /\ LET stopOld == FIXED /\ current
           reAdd == IF FIXED THEN state = "open" ELSE TRUE
           owners1 == IF stopOld THEN owners - 1 ELSE owners
       IN /\ hasView' = TRUE
          /\ IF reAdd
             THEN /\ attached' = TRUE /\ owners' = owners1 + 1 /\ current' = TRUE
                  /\ animating' = (state = "close")  \* a CLOSE view animates to width 0 and calls onClosed
             ELSE /\ attached' = FALSE /\ owners' = owners1 /\ current' = FALSE
                  /\ animating' = FALSE
    /\ UNCHANGED <<state, timer, keep>>

Next == Show(TRUE) \/ Show(FALSE) \/ Close \/ Timer \/ Closed \/ UpdateContext

Spec == Init /\ [][Next]_vars

(* show(keepOpen = true) stays open until someone closes it. *)
KeepOpenHonored == (keep /\ state = "open") => ~timer

(* Every started lifecycle owner is the current one or has been stopped. *)
NoLeakedOwner == owners <= (IF current THEN 1 ELSE 0)
=============================================================================
