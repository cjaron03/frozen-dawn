# Proximity tracker checkpoint

## Slice 3, built: 2026-12-16

Owning worktree `/Volumes/SSD/Work/frozen-dawn-proximity-tracker`, branch `feat/proximity-tracker`, cut from `feat/maeve-director` at c08993e8 (the plan's merge, PR 192). Not merged. The plan is [proximity-tracker-plan.md](proximity-tracker-plan.md); the slice table is in [sever-lash.md](sever-lash.md).

Built, creative tab and `/give` only, with no recipe, loot or world generation:
- `defense/TrackerScan`: the pure scan, snow noise and the stillpoint drop. `defense/TrackerWave`: the ping wave's timing.
- `item/ProximityTrackerItem`: the ORSA MT-2 handheld. It covers a 120-degree arc out to 32 blocks and pays 0.5 kW from carried Power Cells. It is never paid for while off or stowed.
- `client/ProximityTrackerScreen` and `client/TrackerScreenPainter`: the live screen on the held tracker's glass, the beep, and the holder's own arm in first person.
- `block/WallTrackerBlock`: a 1 kW grid load scanning 360 degrees out to 24 blocks. Its redstone output is `15 - floor(nearest * 15 / 24)`.
- `block/FloodlightBlock`: the ORSA Floodlight, 400 W with a 24-block beam, and its Sentinel mode.
- `defense/PlayerSteps`: each player's position at the end of the last server tick, so the trackers can tell a walking player.
- Two advancements, `signals_moving` and `game_over_man`.

Commits after the plan: 5fcd3c75 (mockups and beeps), d895cfde, 601cf4a4, 5e7169cc, bbef1ba9, 65375be3 (Tasks 1 to 5), 276b9660 (the playtest world), 8765676b (in-hand mockups), 9c8859dd (the screen on the glass), d99ec3c1 (smaller, in the player's hand), f594ff5e (the review fix).

### Verification
- **Unit tests:** `TrackerScanTest` and `TrackerWaveTest`. `TrackerWaveTest` covers when the wave reaches a distance, when each dot lights and fades, the beep tick and the readout.
- **GameTests:** `ProximityTrackerGameTest`, `WallTrackerGameTest`, `FloodlightGameTest` and `TrackerTouchesGameTest`.
- **Gates on d99ec3c1:**
  - `architectVerify`: 1480 GameTests, all 1182 required Architect cases verified;
  - `architectMonkey`: 1980 GameTests, 500 stress cases passed.
  - Both were run again on the final head before the PR.
- **Playtest save:** "Tracker Check", prepared by `python3 tools/prepare_proximity_tracker_playtest.py` and opened with `./gradlew runClientLab -PfdLabWorld='Tracker Check' --console=plain`. It is in this worktree's `run-lab/saves` and is git-ignored.

### Owner's visual passes
- **Pass 1, 2026-12-15** (verbatim): "ok i think it should be sorta like a ping. like a wave that goes out and it pings the dots you know? also i want it in your and, not some floating thing."
  - This led to the in-hand mockups. The owner approved the wave, pose A and the beep on wave reach on 2026-12-16.
- **Pass 2, on 9c8859dd** (verbatim): "ok check ss, it looks way to big, and maybe have the players hand (all skins included). hold it?"
  - Fixed in d99ec3c1. In first person it is drawn at two thirds the size, lower in the corner. The holder's own arm holds it: their skin, slim or wide, with the sleeve layer.
  - The owner on d99ec3c1: "looks better".
  - Asked about the beep, blips through the glass, the armor stand, the floodlights, snow noise and the item frame: "All look right".

### Rulings made during the build, for the owner to review
- **The floodlight has a sixth blockstate, `ALERT`.**
  - A Sentinel floodlight draws 0 W while dark.
  - A wall tracker going active sets `ALERT` on its Sentinel floodlights at once, and the next grid allocation pays 400 W and lights the beam, within 20 ticks.
  - On the ping that finds the tracker quiet, the light goes dark at once.
- **Snow noise is on the handheld only.** On the wall tracker it would keep Sentinel lights on through most snowfall. The stillpoint glitch applies to both trackers.
  - The review notes a consequence: from phase 3 the weather stays stormy and every biome snows. So the handheld shows 0 to 2 noise dots on almost every ping for much of the game, as the spec says.
- **The glitch is keyed by ping index and entity UUID,** so the client screen and the server's advancement count drop the same blips.
- **The beam runs through `HeldLanternLights`' per-tick pass,** using `HELD_LANTERN_LIGHT` blocks, so cleanup is automatic.
- **Both trackers and the floodlight mine with a pickaxe** (`mineable/pickaxe`, `needs_stone_tool`).
- **Screens with no holder.** A tracker in an item frame or on the ground shows the fan and the wave with no dots, because it is not scanning. In a frame the screen faces out.
  - A tracker stowed while powered keeps the lit look. It is never paid for.
- **Other players' trackers** draw their own scan on the local client, within 64 blocks. Only the holder hears the beeps.
- **The return beep** sounds on the first whole tick at or after the wave reaches the nearest dot, `ceil(distance * 16 / 32)` ticks after the ping. Noise dots count, since the holder cannot tell them apart.

### Opus branch review, c08993e8..d99ec3c1
Opus was chosen because the branch adds grid loads and merges into the long-lived `feat/maeve-director`.
- **Fixed in f594ff5e, each with a failing GameTest first:**
  - **A walking player never blipped on the server.** The server resets a player's old position before anything in the tick looks, and move packets land between ticks. So a player was never moving, and no wall tracker signal, Sentinel light or handheld advancement came from a player. `PlayerSteps` now records each player's position at the end of the tick. Test: `theWallTrackerSeesAWalkingPlayer`.
  - **A mob frozen at the loaded area's edge blipped forever.** A mob whose chunk ticks blocks but not entities keeps its last step, which held a wall tracker active and its Sentinel lights on. Such a mob now counts as still. Test: `aMobWhoseChunkDoesNotTickIsStill`.
- **Deferred minors:**
  - `snowAddsNoiseButNoAdvancement` restores the rain only on its last step. A failed run leaves rain on for that shard's later batches; its `afterwards` helper would cover it.
  - Two `ProximityTrackerGameTest` checks count `scan()`, which includes noise. They would see extra dots if rain leaked from another batch while the test area snows. Asserting on `ping().real()` removes the dependency.
  - The client pings again at once on switch-on or when a remote holder comes into range. Switched on just before a ping, it plays two pings a tick apart, and a backward clock correction across a ping does the same. Pinging only when the ping index rises, from the first aligned ping, fixes both.
  - Breaking or unloading an active wall tracker leaves its lights on `ALERT` for one more grid allocation. That costs one 400 W payment and a second of light.
  - Looking straight up or down points the arc north. Using the holder's yaw for the facing fixes it.
  - The lang keys `item.frozendawn.proximity_tracker.above` and `.below` are no longer used.
  - A player holding live trackers in both hands runs the server ping twice.

### Findings outside this slice
- **First-batch fixture flake.** On a fresh GameTest server, a block entity placed before its chunk's entities finish loading never gets a ticker, and a mob placed there never moves. The tracker tests wait on `GameTestPacing.whenTicking`. `WorkLampGameTest.workLampGridWorksInVacuumAndOrphanedLightReconciles` fails whenever it runs alone in `gameTestQuick`.
- **Shutdown hang.** `gameTestQuick`'s server sometimes hangs at "Saving worlds": `ChunkMap.scheduleUnload` reschedules forever while a chunk holder has `generationRefCount > 0`. It was seen three times, all after every test had passed. Each time only the agent's own server process was stopped.

### Deferred by the plan
- Bloom growth noise: the Bloom has no growth event to hook.
- The Alarm Beacon and Town PA links, until those blocks can be player-run. The Sweep Turret link comes in slice 5.
- Salvage loot and the recipe, in a later slice.
- The defense set's Maeve interplay, in slice 6.

### Next
The owner approves the merge of the PR into `feat/maeve-director`. After it merges, ask whether to remove this worktree and its build output, and whether to keep the "Tracker Check" save.

## Slice 5a, tracker upgrades, built: 2026-12-22

Built with the fence half on `feat/defense-touches`, from Part A of [base-defense-plan.md](base-defense-plan.md). The rulings are there (1 to 9 and 9a to 9f). The fence half is in [arc-fence-checkpoint.md](arc-fence-checkpoint.md).

- **Marks:** trails, a larger dot for big movers, a hollow ring for a player with an ORSA ID Badge.
- **Modes:** Scan, Focus and the base feed from a linked Wall Tracker.
- **Body:** a slide that opens when it is switched on, held in the holder's own hand and skin, with an ORSA boot and a NO POWER screen.
- **For Part B:** `WallTrackerBlockEntity.seen()`, `OrsaIdBadgeItem.carriedBy` and `TrackerDot` are as the plan gives them.

### Playtest save
"Defense Touches Check 2", from `tools/prepare_defense_touches_playtest.py`, in this worktree's git-ignored `run-lab/saves`. Open it with `./gradlew runClientLab -PfdLabWorld='Defense Touches Check 2' --console=plain`; `/function defense_touches_check:controls` brings back its buttons.

### Owner's visual pass, 2026-12-22 (verbatim)
- **On a dark screen with no cell:** "why is the prox sensor now showing anything?" NO POWER was added.
- **On the look:** "idk it still needs to be better", then of two redrawn bodies "idk i still dont like it. maybe a nice pull out animation?", then "i like D. can you also have the player actual hand holding it? and it like applies to whatever skin they have".
- **On the slide:** "animation is way to fast lol. when it flips out so you barely see it". Slowed from 0.33 to 0.9 seconds: "Looks good".
- **On the dots:** "iron golems do not show up on the tracker? check ss for evidence". Fixed in ab016e48, then seen in game: "Golem shows".
- **On the modes:** "good".
- **On the house bank and the third-person pose:** "backup power worked fine, third person looked good".
- **Not seen in game:** the friend ring, which needs a second player. Automated tests cover it.

### Opus branch review, 845416ca..91ebb0ee (both halves)
Opus was chosen because the branch changes client sync and saved block data and merges into the long-lived `feat/maeve-director`.
- **Fixed in ab016e48, each with a failing test first:**
  - **The distance readout crashed the client in a locale with its own digits,** such as Arabic. Test: `theDistanceReadsTheSameInEveryLocale`.
  - **A Wall Tracker still listed someone who had left its dimension,** for up to 2 seconds. Part B's turret aims at that list. Test: `seenForgetsWhoLeftTheDimension`.
- **Deferred minors:**
  - `reporting()` overflows before the first ping. Nothing reaches it today.
  - Idle trackers share one canvas, so two item frames in different modes may show the same glass. Not confirmed.
  - Switching between two slots that both hold trackers does not replay the slide.
