# Island overlay

`presentation/overlays/IslandWindow.kt` shows the island as a system
overlay; `IslandContent.kt` animates it and calls `onClosed` when a close
animation finishes. `ProximityCardWindow.kt` has the same structure.

## State and transitions

| Variable | Where | Meaning |
| --- | --- | --- |
| `islandState` | IslandWindow.kt:103 | COMPACT, EXPANDED, CLOSE |
| `composeView`, `lifecycleOwner` | :73-74 | the overlay view and the lifecycle that keeps its composition alive (`DisposeOnViewTreeLifecycleDestroyed`, :286) |
| `autoCloseRunnable` | :76-77 | the 4.5 s auto-close |

| Event | Code | Effect |
| --- | --- | --- |
| `show(keepOpen)` | :173-248 | sets state; adds the view (starting the owner) if detached; `resetTimer()` unless `keepOpen` (:247), which leaves an earlier timer pending |
| auto-close | :341-353 | COMPACT if "keep compact visible", else `close()` |
| `close()` | :355-364 | cancels the timer, state CLOSE |
| close animation done | IslandContent.kt:146-148 | `onClosed` → `cleanupAndRemoveView()` (:366): remove view, stop owner, null both |
| `updateContext()` | :109-139 (accessibility service connects or goes away, LibrePodsApplication.kt:88-92) | removes the view, **makes a new view and owner without stopping the old owner** (:127, :283), then always adds the new view, even when the island is closed |

ProximityCardWindow.kt:79-111 does the same in `updateContext()`, but only
re-adds the view when the card is visible.

## Spec

`IslandWindow.tla`: island open/closed, attached, view present, number of
started-and-not-stopped owners, timer pending, the last `keepOpen`, and a
pending close animation. Properties: `KeepOpenHonored` (an island shown with
`keepOpen` has no pending auto-close) and `NoLeakedOwner` (only the current
owner may be started).

Left out: COMPACT vs EXPANDED, drags and `changeState`, "keep compact
visible" (the timer closes), window params and settings, and the proximity
card (same `updateContext` shape, fixed the same way).

Bounds: at most 3 started owners.

## Results

| Config | Code | Result |
| --- | --- | --- |
| `IslandWindow_bug.cfg` | a0a552a | `KeepOpenHonored` violated, 3 states |
| `IslandWindow_bug_leak.cfg` | a0a552a | `NoLeakedOwner` violated, 3 states |
| `IslandWindow.cfg` | fork/tla-fixes | both hold, 8 distinct states |

### Bug: an earlier auto-close closes a kept-open island (fixed)

Trace: ear detection shows the island (timer posted); within 4.5 s the user
opens island settings, which shows it with `keepOpen = true`
(IslandSettingsScreen.kt:72-75); the old timer fires and closes the preview.

### Bug: `updateContext()` leaks the old composition (fixed)

Trace: the island is shown (owner started); the accessibility service
connects; `updateContext()` replaces view and owner without stopping the old
owner, whose composition is never disposed. Each accessibility service
change leaks one composition (and the context it holds); the proximity card
leaks the same way when it is visible.

Fix for both: `fix/tla-island-lifecycle`. `show(keepOpen = true)` cancels a
pending auto-close; `updateContext()` stops the old owner and only re-adds an
island that was showing; `stop()` ignores an owner that never started. Both
reproduced by walking the code; no JVM test (`:app` has none, and the windows
need a real `WindowManager`).
