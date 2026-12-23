# Proximity Tracker and Floodlight Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task, inline. The owner avoids subagents, except the one branch review at the end. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build defense-set slice 3, creative tab and `/give` only:
- the ORSA MT-2 Proximity Tracker, handheld and wall-mounted;
- the ORSA Floodlight, a powered directional light. It has a Sentinel mode that snaps the light on while a nearby wall tracker sees movement. This is the "Sentinel Floodlight" named in the defense set.

**Architecture:**
- **One pure scan.** A pure scan, `defense/TrackerScan`, turns a list of entity snapshots into blips. The server and the client both run it on the same 2-second ping. The server pays the power, grants the advancements and drives the redstone and floodlights. The client draws the screen and plays the beep.
- **No custom payload.** The client already knows every entity within 32 blocks. The only synced state is two item components and two blockstate properties.
- **The floodlight** is a `GridLight`, as the Work Lamp is. Its beam reuses the suit headlamp's invisible light blocks.

**Tech Stack:** Java 21, NeoForge 1.21.1, JUnit in `src/test`, GameTests in `src/gameTest`, Python 3 for the generated beep and the textures.

**Spec:** the Notion pages "ORSA MT-2 Proximity Tracker" (drafted 2026-10-23) and "Power System" (the ORSA Floodlight row); [sever-lash.md](sever-lash.md), whose slice table lists this as slice 3. The specs' design truth stays on Notion; this plan only says what is built.

**Status:** approved by the owner as written, 2026-12-15, Rulings 1 to 9 included. Drafted 2026-12-12. The owner chose to fold the floodlight into this plan (2026-12-12), then parked it until the descent was done. Rechecked against `feat/maeve-director` at a76277df on 2026-12-15: every class and method it names still exists as described.

**Task 0 rulings (owner, 2026-12-15, "Approve as drawn"):** the mockups in `docs/art/proximity-tracker/` (`make_mockups.py`) and the beeps from `tools/generate_tracker_sounds.py` are approved as drawn. That settles three open points:
- **The HUD panel** sits low left, above the chat line, clear of the held tracker low right. Superseded on 2026-12-16, below.
- **The floodlight on a floor** stands on a short base and aims level, along the placer's horizontal facing. On a wall it aims straight out. So `FACING` is horizontal and a fifth blockstate, `FACE` (floor or wall), tells the two mounts apart. The wall tracker uses the same pair.
- **The beam** keeps `HeadlampBeam`'s sampling (a source every 2 blocks from 4), with its fall-off stretched by `16 / range`. At range 24 that gives light 15 near the lamp, 10 at 20 blocks and 9 at 24. At range 16 it is the headlamp's own beam, unchanged.

**Visual pass 1 rulings (owner, 2026-12-16):** the owner asked for "a wave that goes out and it pings the dots" and "i want it in your and, not some floating thing" (verbatim: the screen belongs on the held tracker). They approved `mockup-wave.png` and `mockup-in-hand.png` (`make_mockups_in_hand.py`):
- **No HUD panel.** The live screen is drawn on the held tracker's glass, in first person, third person, the hotbar and item frames. The glass is 6 x 9 texels, painted as a 48 x 72 canvas at 8 pixels a texel, full-bright.
- **The ping wave.** Every ping a front leaves the holder and crosses the 32 blocks in 16 ticks, with a two-step trailing wake. Each dot lights as the front reaches it, glints for 3 ticks, then dims 16 and 28 ticks after it lit (`defense/TrackerWave`).
- **Height** shows as an amber chevron, up or down, in place of the words. The readout, top right, shows the nearest dot the wave has reached, or `--`.
- **The glitch** shakes the screen's contents a pixel a tick.
- **Pose A,** one hand: raised lower right, the screen tipped toward the eye.
- **The return beep** sounds on the tick the wave reaches the nearest dot, so a close mover answers sooner. Its pitch is unchanged.

**Branch:** `feat/proximity-tracker` in `/Volumes/SSD/Work/frozen-dawn-proximity-tracker`, cut from `feat/maeve-director` once this plan has merged. The build session starts in that worktree and works there. PR into `feat/maeve-director`. The branch review runs on Opus, because the branch adds a power-network load and merges into a long-lived branch.

## Found while planning

- **The floodlight was never built.** The Power System spec has an ORSA Floodlight: directional, light 15 along a beam up to 24 blocks, 0.4 kW, invisible light blocks along the beam. Its branch `feat/work-lamp-floodlight` merged as PR 115 with only the Work Lamp and Battery Lantern. Notion's Power System page marks it DONE in one table and PLANNED in another; PLANNED is right.
- **The "Sentinel Floodlight" has no spec.** It is named only in the defense-set lists on the Lash and tracker pages. This plan defines it as the ORSA Floodlight's Sentinel mode (Ruling 6).
- **The Alarm Beacon and Town PA are town props.** Both run from the apocalypse phase (on until phase 4) with no power, switch or input. Linking a tracker to them would change what they are. So they wait (Ruling 8), and the wall tracker's redstone covers player-built alarms.
- **The headlamp already draws a beam.** `HeadlampBeam.project` lays light along a ray, but its range is fixed at 16. The floodlight needs 24.
- **Maeve's side is slice 6.** `sever-lash.md` gives the Maeve interplay for the whole defense set its own later slice. This plan builds none of it (Ruling 9).

## Global Constraints

- **Creative-only** (AGENTS.md). Creative tab and `/give` only: no recipe, no salvage loot and no world generation. The spec's salvage and recipe come in a later slice.
- **A blip is just a blip.** The scan never tells kinds apart. Players, animals, Architects, the Blind Architect, items and falling blocks all draw the same dot, with no colour, size or label difference.
- **Stationary things do not show.**
- **Power is real.** The handheld pays from carried Power Cells through `PowerCellItem.pay`, as the Lash does. The wall tracker and floodlight are grid loads. With no power, nothing scans or lights.
- **Text.** All player-facing strings come from lang keys. The screen shows numbers, `ABOVE` and `BELOW` only.
- **Rules for every branch.** Never edit MACS. Never open the Notion page "SEALED: Sequel Seed". Never edit, stage or switch branches in the main checkout.

## Rulings

1. **The scan.** `defense/TrackerScan.blips(List<Mover> movers, Vec3 origin, @Nullable Vec3 facing, double arcDegrees, double range): List<Blip>`, pure.
   - **`Mover`** is `record Mover(Vec3 pos, Vec3 lastPos, double width, double height, boolean alwaysCounts)`.
   - **`Blip`** is `record Blip(double distance, double bearingDegrees, Height height)`, with `enum Height { LEVEL, ABOVE, BELOW }`.
   - **Moving** means the entity moved at least 0.05 blocks since the last tick (`pos` against `lastPos`). Now 0.045: see ruling 9f in [base-defense-plan.md](base-defense-plan.md).
   - **Size.** It must be bigger than a rabbit (`width × height > 0.2`), unless `alwaysCounts`. That flag is set for item and falling-block entities only.
   - **The arc** is centred on `facing`, measured on the horizontal plane. A null facing means 360 degrees.
   - **Height.** `ABOVE` when the blip is more than 2 blocks higher, `BELOW` when more than 2 lower, otherwise `LEVEL`.
   - **Through walls.** It reads through blocks: nothing checks line of sight.
2. **The ping.** Every 40 ticks of game time (`gameTime % 40 == 0`), on both sides.
   - **Noise.** While it snows at the holder (`level.isRaining()` and the biome's precipitation there is snow), the ping adds 0 to 2 noise blips at random bearings, 4 to 24 blocks out. A noise blip is indistinguishable from a real one. Noise does not scale with phase in this slice.
   - **Glitch.** Within 24 blocks of a `StillpointCoreBlock` or an `AggregateEntity`, each blip is dropped with chance 1/2, and the screen jitters for that ping.
   - **Bloom growth noise waits.** The Bloom has no growth event to hook; it is listed as deferred in the handback.
3. **The handheld.** `item/ProximityTrackerItem`, `Proximity Tracker`, stack size 1.
   - **Switching.** Use toggles it on and off (`ModDataComponents.TRACKER_ON`). It works while on and held in either hand.
   - **Power.** 0.5 kW: it pays 25 J a tick through `PowerCellItem.pay`. The server sets `TRACKER_POWERED` only when it changes. A full cell lasts about 16 minutes.
   - **Range.** A forward arc of 120 degrees, 32 blocks, on the holder's look direction.
   - **The screen** is on the tracker's own glass (pass 1 rulings, above). It shows:
     - the arc as a fan, with the ping wave crossing it;
     - each blip as a dot, lit by the wave, fading until the next ping;
     - the nearest reached blip's distance in whole metres;
     - an amber chevron beside a blip above or below.
   - **The beep.** Each ping plays `item.proximity_tracker.ping`. If there is a blip, `item.proximity_tracker.return` follows when the wave reaches the nearest one, its pitch rising from 0.8 at 32 blocks to 1.6 at 0. Both sounds are heard only by the holder.
4. **The wall tracker.** `block/WallTrackerBlock` with `WallTrackerBlockEntity`, `Wall Tracker`, placed on a wall or floor with a facing.
   - **Range and power.** 360 degrees, 24 blocks. It is a grid load of 1 kW as a `PoweredMachine` that always wants power. It takes a priority slot beside the Plumb Line in `PowerNetworks`.
   - **State.** It keeps its last ping's nearest distance and blip count, and sets the blockstate `ACTIVE` while it has at least one blip.
   - **Redstone.** Its signal is `15 − floor(nearest × 15 / 24)`: 0 with no blip, 15 at point blank. It updates on each ping.
   - **No screen.** Its face shows a lit lens when powered and blinks on a ping. It has no blip display.
5. **The floodlight.** `block/FloodlightBlock`, `Floodlight`, a `GridLight`, with `FACING`, `ENABLED`, `LIT` and `SENTINEL` blockstates.
   - **Power.** 400 W while lit.
   - **The beam.** Light 15 along its facing, up to 24 blocks, laid with `HeadlampBeam.project(level, eye, direction, range)`. That is a new overload; the existing call keeps range 16. The beam re-projects when a block in it changes and is cleared when the light goes out or is broken.
   - **Switching.** Use with an empty hand toggles `ENABLED`. Sneak-use toggles `SENTINEL`.
6. **Sentinel mode.**
   - **Lit when** enabled and powered, and any `ACTIVE` wall tracker on the same power network lies within 16 blocks.
   - **Unlit** within one ping of the last such tracker going quiet.
   - **Aim.** It does not swivel; it lights along its placed facing.
   - **Outside Sentinel mode,** an enabled, powered floodlight is simply on.
7. **Advancements,** under `frozendawn:root`, from lang keys, with toast and no chat:
   - **`signals_moving`, "Signal's Moving".** A handheld ping finds a blip within 5 blocks whose entity the holder has no line of sight to.
   - **`game_over_man`, "Game Over, Man".** A handheld ping finds more than 8 blips.

   Noise blips never count toward either.
8. **Links that wait.**
   - The Alarm Beacon and Town PA links wait until those blocks can be player-run.
   - The Sweep Turret link comes in slice 5.
9. **Maeve waits.** Slice 6 owns all of the defense set's Maeve interplay. This slice builds none of it:
   - Architects moving between pings;
   - the Blind Architect hearing the ping;
   - Hearth groups splitting.

   Nothing here edits `maeve/` or `entity/architect/`.

## Review Focus

1. **A still thing showing, or a mover hiding.** A grounded mob, an idle player or a block must never blip; a walking one always must. Task 1's unit tests pin the move threshold, size and `alwaysCounts`.
2. **The two sides disagreeing.** The client's screen and the server's redstone must see the same blips from the same ping. Task 1's tests pin `TrackerScan` as pure. Task 3's GameTest checks the server's ping lands on `gameTime % 40 == 0`.
3. **A floodlight that never goes out.** Breaking, unpowering or disabling the light, or a quiet tracker, must clear every light block it laid. Task 4's GameTests check that no light block of its beam is left behind.
4. **Draining power when off.** A switched-off or stowed handheld must not pay. Task 2's GameTest checks a cell's energy is unchanged after 200 ticks switched off, and after 200 ticks switched on in a chest.
5. **Noise counted as proof.** A snow blip must never earn an advancement. Task 5's GameTest runs a snowing ping with no movers and checks neither advancement is granted.

---

### Task 0: Mockups and sound

- [x] **Step 1: Draw** at 16 pixels per block, Minecraft style, nothing smoothed:
  - the handheld in hand, first and third person;
  - its HUD panel with three blips, one marked `ABOVE`;
  - the wall tracker on a wall and on a floor, unpowered, powered and blinking;
  - the floodlight on a wall and a floor, off and lit, with its beam across a dark cave.
- [x] **Step 2: Make the beeps.** A script `tools/generate_tracker_sounds.py` synthesizes `ping.ogg` and `return.ogg`: a short electronic ping and a softer return. The script is committed and its output is deterministic. Play both for the owner at three pitches (0.8, 1.2 and 1.6).
- [x] **Step 3: Record** the owner's rulings in this plan's Status. Nothing below starts before they approve.

### Task 1: The scan

**Files:**
- Create: `src/main/java/com/frozendawn/defense/TrackerScan.java`
- Test: `src/test/java/com/frozendawn/defense/TrackerScanTest.java`

**Interfaces:**
- Produces: `TrackerScan.blips`, `Mover`, `Blip` and `Height` as in Ruling 1; `TrackerScan.PING_TICKS = 40`; `TrackerScan.isPing(long gameTime): boolean`.

- [ ] **Step 1: Write the failing tests.**
  - `aStillMoverIsNoBlip`: moving 0.04 blocks gives no blip; 0.05 gives one.
  - `aRabbitIsTooSmall`: 0.4 by 0.5 gives none; 0.6 by 0.9 gives one.
  - `itemsAndFallingBlocksAlwaysCount`: a 0.25 by 0.25 mover with `alwaysCounts` gives a blip.
  - `theArcIsCentredOnFacing`: with a 120-degree arc, bearings of 59 degrees count and 61 do not. A null facing counts every bearing.
  - `rangeIsInclusive`: at range 32, a mover at 32.0 counts and one at 32.01 does not.
  - `heightIsAboveOrBelowPastTwo`: +2 is `LEVEL`, +2.1 is `ABOVE`, −2.1 is `BELOW`.
  - `pingsEveryFortyTicks`: `isPing(0)` and `isPing(40)` are true; `isPing(39)` is false.
- [ ] **Step 2: Run** `./gradlew test --tests '*TrackerScanTest*'` and expect it to fail.
- [ ] **Step 3: Implement** `TrackerScan`, with no `Level` access.
- [ ] **Step 4: Run** it and expect it to pass.
- [ ] **Step 5: Commit** `feat: add the proximity tracker's scan`.

### Task 2: The handheld

**Files:**
- Create: `src/main/java/com/frozendawn/item/ProximityTrackerItem.java`, `src/main/java/com/frozendawn/client/ProximityTrackerHud.java`, the item model and texture, `sounds/item/proximity_tracker/{ping,return}.ogg`
- Modify: `ModItems`, `ModDataComponents` (`TRACKER_ON`, `TRACKER_POWERED`), `ModSounds`, `sounds.json`, `en_us.json`, the creative tab
- Test: `src/gameTest/java/com/frozendawn/defense/ProximityTrackerGameTest.java`

**Interfaces:**
- Consumes: `TrackerScan`; `PowerCellItem.pay(Player, int)`.
- Produces: `ProximityTrackerItem.WATTS = 500`, `RANGE = 32`, `ARC_DEGREES = 120`; `ProximityTrackerItem.movers(Level, Entity holder, double range): List<TrackerScan.Mover>`, shared with the wall tracker.

- [ ] **Step 1: Write the failing GameTests.**
  - `theTrackerPaysOnlyWhenOnAndHeld`: a charged cell is unchanged after 200 ticks switched off. It is also unchanged after 200 ticks switched on in a chest. It loses 25 J a tick when switched on in hand.
  - `theTrackerSeesAWalkingMobThroughAWall`: a mob walking 10 blocks ahead, behind stone, gives one blip on the next ping. The same mob standing still gives none.
  - `theTrackerIgnoresWhatIsBehind`: a mob walking 10 blocks behind the holder gives no blip.
- [ ] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=theTrackerPays,theTrackerSees,theTrackerIgnores` and expect them to fail.
- [ ] **Step 3: Implement** Ruling 3. Then the HUD and the beep, which are client only and checked in the owner's pass.
- [ ] **Step 4: Run** them and expect them to pass.
- [ ] **Step 5: Commit** `feat: add the handheld proximity tracker`.

### Task 3: The wall tracker

**Files:**
- Create: `src/main/java/com/frozendawn/block/WallTrackerBlock.java`, `src/main/java/com/frozendawn/block/WallTrackerBlockEntity.java`, its models, textures and loot table (drops itself)
- Modify: `ModBlocks`, `ModBlockEntities`, `ModItems`, `PowerNetworks` (its priority slot), `en_us.json`, the creative tab
- Test: `src/gameTest/java/com/frozendawn/defense/WallTrackerGameTest.java`

**Interfaces:**
- Consumes: `TrackerScan`, `ProximityTrackerItem.movers`; `PoweredMachine`.
- Produces: `WallTrackerBlock.ACTIVE`; `WallTrackerBlockEntity.nearest(): OptionalDouble`; `WallTrackerBlockEntity.RANGE = 24`, `WATTS = 1000`.

- [ ] **Step 1: Write the failing GameTests.**
  - `theWallTrackerSignalsByDistance`: a mob walking 12 blocks away gives signal 8 (`15 − floor(12 × 15 / 24)`); with no mover, the signal is 0 and `ACTIVE` is false.
  - `theWallTrackerNeedsPower`: on a network with no supply, a walking mob gives no signal.
  - `theWallTrackerPingsOnTheClock`: its state changes only on ticks where `TrackerScan.isPing` is true.
- [ ] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=theWallTracker` and expect it to fail.
- [ ] **Step 3: Implement** Ruling 4.
- [ ] **Step 4: Run** it and expect it to pass, with the existing power-network GameTests unchanged.
- [ ] **Step 5: Commit** `feat: add the wall tracker`.

### Task 4: The floodlight and Sentinel mode

**Files:**
- Create: `src/main/java/com/frozendawn/block/FloodlightBlock.java`, its models, textures and loot table
- Modify: `HeadlampBeam` (the range overload), `ModBlocks`, `ModItems`, `en_us.json`, the creative tab
- Test: `src/gameTest/java/com/frozendawn/defense/FloodlightGameTest.java`

**Interfaces:**
- Consumes: `GridLight`; `HeadlampBeam`; `WallTrackerBlock.ACTIVE`; the power network's membership query, as `GridLight` callers already use it.
- Produces: `HeadlampBeam.project(ServerLevel, Vec3, Vec3, int range)`; `FloodlightBlock.WATTS = 400`, `RANGE = 24`.

- [ ] **Step 1: Write the failing GameTests.**
  - `theFloodlightLightsTwentyFourBlocks`: an enabled, powered floodlight facing a 30-block dark tunnel leaves light at least 9 at 20 blocks and none past 24.
  - `theFloodlightCleansUp`: after it is broken, unpowered or disabled, no light block of its beam remains.
  - `sentinelFollowsAnActiveTracker`: in Sentinel mode the light is out until a same-network wall tracker within 16 blocks goes `ACTIVE`. It is lit within 20 ticks of that (one grid allocation) and out within one ping plus 20 ticks after the tracker goes quiet.
  - `sentinelIgnoresAnotherNetwork`: an `ACTIVE` tracker on a different network does not light it.
  - `theHeadlampKeepsItsRange`: the existing three-argument `project` still stops at 16.
- [ ] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=theFloodlight,sentinel,theHeadlampKeeps` and expect them to fail.
- [ ] **Step 3: Implement** Rulings 5 and 6.
- [ ] **Step 4: Run** them and expect them to pass, with the existing headlamp and Work Lamp GameTests unchanged.
- [ ] **Step 5: Commit** `feat: add the floodlight and its sentinel mode`.

### Task 5: Noise, glitch and advancements

**Files:**
- Modify: `ProximityTrackerItem`, `WallTrackerBlockEntity`, `ProximityTrackerHud`
- Create: `advancement/signals_moving.json`, `advancement/game_over_man.json`
- Test: `src/gameTest/java/com/frozendawn/defense/TrackerTouchesGameTest.java`

**Interfaces:**
- Consumes: `WorldTickHandler.grantAdvancement`.
- Produces: `TrackerScan.noise(RandomSource, int count): List<Blip>`, tagged so callers can leave them out of the advancement counts.

- [ ] **Step 1: Write the failing GameTests.**
  - `snowAddsNoiseButNoAdvancement`: a snowing ping with no movers yields up to 2 blips, and neither advancement is granted.
  - `theStillpointDropsBlips`: beside a `StillpointCoreBlock`, over 20 pings with 4 walking mobs, between 30% and 70% of blips are dropped.
  - `signalsMovingNeedsNoSight`: a walking mob 4 blocks away behind stone grants `signals_moving`. The same mob in plain sight does not.
  - `gameOverManCountsNine`: 9 walking mobs grant `game_over_man`; 8 do not.
- [ ] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=snowAdds,theStillpointDrops,signalsMoving,gameOverMan` and expect them to fail.
- [ ] **Step 3: Implement** Rulings 2 and 7.
- [ ] **Step 4: Run** them and expect them to pass.
- [ ] **Step 5: Commit** `feat: add tracker noise, the stillpoint glitch and two advancements`.

### Task 6: Playtest, gates and handback

- [ ] **Step 1: Write** `tools/prepare_proximity_tracker_playtest.py`. It writes the save "Tracker Check", creative, with advancement popups off except this slice's two and difficulty preselected, as AGENTS.md requires. It holds:
  - a cave with a wall tracker and two Sentinel floodlights on one powered network;
  - a pen of walking animals behind a stone wall;
  - a still armor stand;
  - a snow biome.
- [ ] **Step 2: Run both gates,** `./gradlew architectVerify` and then `./gradlew architectMonkey`, in the background.
- [ ] **Step 3: Launch** `./gradlew runClientLab -PfdLabWorld='Tracker Check' --console=plain` in the background. The owner checks:
  - the screen in hand and the beep;
  - blips through the wall, and none for the armor stand;
  - the floodlights snapping on as the animals move;
  - the noise in snow.
- [ ] **Step 4: Fix** what the pass finds, each with a failing test first.
- [ ] **Step 5: Branch review.** Dispatch the Opus review, see **Branch**. Fix real findings, each with a failing test first.
- [ ] **Step 6: Hand back.**
  - In `docs/sever-lash.md`, mark slice 3 built and note the floodlight.
  - Add a `docs/proximity-tracker-checkpoint.md` listing the deferrals: Bloom noise, the Alarm Beacon and PA links, salvage and recipe, and Maeve (slice 6).
  - Commit, run both gates on the final head, and offer the PR.
