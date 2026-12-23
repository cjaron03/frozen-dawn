# Sweep Turret Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task, inline. The owner avoids subagents, except the one branch review at the end. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build defense-set slice 5, creative tab and `/give` only: the ORSA ST-9 Sweep Turret, a Sever Lash on a powered mount that sweeps its beam across whatever a linked Wall Tracker sees moving.

**Architecture:**
- **One block, one block entity.** `SweepTurretBlockEntity` is a grid load. Each tick it picks a target from its trackers' last ping, turns its head, and fires if the grid paid for it.
- **Pure rules.** `defense/SweepAim` (arc, target choice, sweep angle) and `defense/TurretHeat` hold the arithmetic with no `Level` access.
- **Shared Lash code.** The beam reuses `BeamSweep`, `Sear`, `LashWorldEffects` and the Lash's client drawing. The Lash itself must not change in play.

**Tech Stack:** Java 21, NeoForge 1.21.1, JUnit in `src/test`, GameTests in `src/gameTest`, Python 3 for the generated sounds and textures.

**Spec:** the Notion page "ORSA ST-9 Sweep Turret"; [sever-lash.md](sever-lash.md), whose slice table lists this as slice 5. The spec's design truth stays on Notion; this plan only says what is built.

**Status:** awaiting the owner's approval. Nothing is built until this plan is approved and merged.

**Branch:** `feat/sweep-turret` in `/Volumes/SSD/Work/frozen-dawn-sweep-turret`, cut from `feat/maeve-director` once this plan has merged. The build session starts in that worktree and works there. PR into `feat/maeve-director`. The branch review runs on Opus, because the branch changes the grid's load order, shares code with the Lash, and merges into a long-lived branch.

## Found while planning

- **The Wall Tracker forgets who it saw.** Its ping keeps only the nearest distance and a count. The turret needs the entities, so the tracker must expose its last ping (Ruling 2).
- **The grid pays a load in full or not at all.** Loads of equal rank are served in position order, so a 40 kW turret could take the power its own tracker runs on (Ruling 6).
- **The Lash's block damage needs a player.** `LashWorldEffects.land` checks build permission through one. A turret has none standing there (Ruling 9).
- **The spec's damage is out of date.** It says 8 a second against a Lash of 6. The owner since raised the Lash to 12, and [sever-lash.md](sever-lash.md) says to raise the turret with it (Ruling 4).
- **The spec contradicts itself on ice walls.** It wants line of sight, and it wants the beam to cut through the player's own ice. Ruling 3 settles it.
- **The badge is an ordinary item.** It has no wear slot, so "wearing" it has to mean carrying it (Ruling 3).

## Global Constraints

- **Creative-only** (AGENTS.md). Creative tab and `/give` only: no recipe, no loot and no world generation. `FabricatorGameTest` uses `sweep_turret` as an unknown blueprint id; it must stay unknown.
- **Power is real.** With no power, the turret neither turns nor fires.
- **The Lash is unchanged.** Its damage, heat, world effects, beam and sounds stay as they are, and its existing tests pass unedited.
- **No chunk loading.** Finding trackers, targets, ports and radiators reads loaded chunks only.
- **Text.** All player-facing strings come from lang keys.
- **Rules for every branch.** Never open the Notion page "SEALED: Sequel Seed". Never edit, stage or switch branches in the main checkout. Nothing in the `entity/` Architect classes or `maeve/` changes; `isStunnable()` is only read.

## Rulings

1. **The block** (`block/SweepTurretBlock`, `SweepTurretBlockEntity`).
   - It mounts on a floor or a wall, placed as the Floodlight is, and drops itself. It is a `PoweredMachine` and a Binder endpoint with a 16-block link range.
   - **It is placed switched off.** An empty hand arms and disarms it, and passes when a Conduit Binder is held.
   - A `STATUS` blockstate drives its lamp: `off`, `no_power`, `watching`, `firing`, `overheated`.
2. **Seeing.** It uses every paid Wall Tracker on its own network within 16 blocks. Each tracker keeps the entities of its last ping, unsaved.
   - A ping comes every 2 s and reaches 24 blocks, past the turret's 16. The turret follows seen entities between pings, so something seen at 20 blocks is engaged as it crosses 16.
   - Whatever holds still at a ping leaves the list. Standing still therefore saves you within 2 s.
3. **Choosing a target.** The nearest seen living entity that:
   - is within 16 blocks, and within 45 degrees of the turret's facing both sideways and up or down;
   - is in line of sight. Blocks the beam flashes away at once (snow, ice, frosted ice) do not block sight, so **it cuts through your own ice wall**. Everything else blocks it, packed and blue ice included;
   - is not a spectator or a creative player, and not **a player carrying an ORSA ID Badge** anywhere in the inventory;
   - is not an Architect with `isStunnable()` false (the peaceful and staged ones), as with the fence.

   It cannot tell anything else apart: villagers, pets and livestock are targets.
4. **The sweep.** The beam swings 15 degrees to each side of the target, clamped to the 45-degree arc, one pass every 5 ticks.
   - Each pass cuts each body it crosses once, for **3 damage: 12 a second, the same as the Lash**.
   - Each cut counts as five of the Lash's towards Seared, because the Lash cuts every tick and the turret every fifth. At one cut's worth, the burn would fade between passes and never pass Seared I. This way it reaches Seared III after about a second of contact, as the Lash's does.
   - **The badge stops the aiming, not the beam.** A carrier who walks through the sweep is cut. So is anyone else in the way, except spectators and creative players.
5. **The damage type** is a new `frozendawn:sweep_turret` with no attacker, in the Lash's three damage tags, with the Lash's halved shield blocking and its own death message.
6. **Power.** 2 kW while armed, 40 kW while firing, nothing when switched off or locked out.
   - The turret asks for 40 kW at the next allocation after it has a target, so there is up to 1 s of wind-up while the head turns.
   - Refused, it holds its last aim with the lamp at `no_power`, silent, and keeps asking until the target is gone. It does not flicker.
   - The rate is fixed for each one-second window, as the fence does, so what it pays always matches its grant.
   - **Turrets are served last,** after every other load, so firing never starves the tracker, the heaters or the airlocks. Its shed-load kind on the Power Monitor is 13.
7. **Heat.** 10 s of continuous fire overheats it. It then locks out for 6 s in air or 12 s in vacuum. Between bursts it cools as fast as it heats in air, and at half that in vacuum.
8. **Coolant.** A Coolant Port touching the turret, with linked CFU-7 radiators that have an open outdoor face:
   - two or more stop the heating, so it fires for as long as the grid pays; one halves it, giving 20 s;
   - those radiators glow while it fires, as they do for the reactor;
   - High-Temperature radiators do not count. A port touching two turrets cools only the first in position order.

   This needs no new kind of link.
9. **Block damage.** The beam does to blocks what the Lash does. The turret stores who placed it and acts through a NeoForge fake player with that profile, so protected ground stays protected. A turret placed by a command uses NeoForge's default fake player.
10. **Look and sound.** A renderer turns the head and draws the beam with the Lash's drawing code. It reuses the Lash's hum and adds a servo and a lock-on chirp. Task 0 settles the model.
11. **Advancements,** granted to the player who placed the turret, if online: "Friendly Fire Isn't" (cut by a turret you placed) and "Perimeter" (four armed turrets you placed on one network).
12. **Not in this slice:** "Borrowed Face", stolen badges and turrets as Maeve's targets (slice 6), and the recipe.

## Review Focus

1. **A tracker or radiator across an unloaded chunk border.** The turret goes without it and loads nothing. Pinned in Task 2, `anUnloadedTrackerIsIgnored`.
2. **A target that dies, logs out or changes dimension mid-sweep.** The turret drops it that tick and does not crash or hold 40 kW past the window. Pinned in Task 3, `aLostTargetEndsTheSweep`.
3. **A world saved while firing.** It loads with its heat, armed state and placer kept, and no target until the next ping. Pinned in Task 2, `aSavedTurretKeepsHeatAndPlacer`.
4. **A bank too small for 40 kW.** The turret stays dark and the lights, tracker and heaters stay on. Pinned in Task 2, `aRefusedTurretStarvesNothing`.
5. **The placer is offline or their claim is elsewhere.** The beam still cuts bodies and still respects protection. Pinned in Task 4, `protectedGroundIsNotMelted`.

---

### Task 0: Mockups and sound

- [ ] **Step 1: Draw** in `docs/art/sweep-turret/` at 16 pixels per block, Minecraft style, nothing smoothed:
  - the turret on a floor and on a wall, from the front and the side;
  - its lamp in each of the five states;
  - the head at full left, centre and full right, and tilted up and down;
  - one sweep across two zombies, drawn as three moments;
  - a cooled turret with its port and two radiators glowing;
  - a base corner at dusk with a tracker, a floodlight, a fence and a turret, at 10 blocks.
- [ ] **Step 2: Make the sounds.** `tools/generate_sweep_turret_sounds.py` synthesizes `servo.ogg` (a loop) and `lock.ogg` (the chirp), with deterministic output. Play both for the owner.
- [ ] **Step 3: Record** the owner's rulings in this plan's Status. No model, texture, renderer or sound is built before they approve. Tasks 1 to 5 use a plain placeholder cube.

### Task 1: Aim and heat

**Files:**
- Create: `src/main/java/com/frozendawn/defense/SweepAim.java`, `src/main/java/com/frozendawn/defense/TurretHeat.java`
- Test: `src/test/java/com/frozendawn/defense/SweepAimTest.java`, `src/test/java/com/frozendawn/defense/TurretHeatTest.java`

**Interfaces:**
- Produces:
  - `SweepAim.inArc(Vec3 muzzle, float facingYaw, Vec3 point): boolean`, with `RANGE = 16`, `HALF_ARC = 45`;
  - `SweepAim.beamYaw(float facingYaw, float targetYaw, long tick): float`, with `HALF_SWEEP = 15`, `PASS_TICKS = 5`;
  - `SweepAim.pass(long tick): long`, the number of the pass a tick belongs to;
  - `record TurretHeat(int heat, int lockout)` with `fire(int radiators)`, `rest(boolean vacuum)`, `overheated()`, `COOL`, `MAX = 400`. `fire` that reaches `MAX` starts the lockout; `rest` counts it down.

- [ ] **Step 1: Write the failing tests.**
  - `theArcEndsAtFortyFiveDegrees`: 44 degrees is in and 46 is out, sideways and vertically, also for a facing of 180 (the yaw wrap).
  - `rangeEndsAtSixteen`: 15.9 is in, 16.1 is out.
  - `aPassCrossesThirtyDegrees`: over 5 ticks the beam goes from -15 to +15 of the target, and the next pass comes back.
  - `theSweepStaysInTheArc`: with the target at 40 degrees, no tick exceeds 45.
  - `tenSecondsOverheats`: 199 `fire(0)` do not lock out, the 200th does.
  - `lockoutIsSixSecondsOrTwelve`: 120 `rest(false)` or 240 `rest(true)` clear it, and heat is then 0.
  - `oneRadiatorHalvesTwoHold`: `fire(1)` locks out at 400 ticks; 2,000 `fire(2)` never do.
- [ ] **Step 2: Run** `./gradlew test --tests '*SweepAimTest*' --tests '*TurretHeatTest*'` and expect it to fail.
- [ ] **Step 3: Implement** both. `fire` adds 2, 1 or 0 for 0, 1 or 2 and more radiators; `rest` removes 2, or 1 in vacuum; during a lockout it only counts down, and clears the heat when it ends. The lockout counts 240, down 2 a tick in air and 1 in vacuum.
- [ ] **Step 4: Run** it and expect it to pass.
- [ ] **Step 5: Commit** `feat: add the sweep turret's aim and heat`.

### Task 2: The block, its trackers and its power

**Files:**
- Create: `block/SweepTurretBlock.java`, `block/SweepTurretBlockEntity.java`, placeholder blockstate, model and lang entries
- Modify: `block/WallTrackerBlockEntity.java`, `power/PowerNetworks.java` (load order, shed kind 13), `power/PowerLinkRules.java`, `client/PowerMonitorScreen.java`, the block, item, block entity and creative tab registries
- Test: `src/gameTest/java/com/frozendawn/defense/SweepTurretGameTest.java`

**Interfaces:**
- Consumes: Task 1.
- Produces:
  - `WallTrackerBlockEntity.seen(): List<Entity>`, the living, loaded entities of the last paid ping, empty when unpowered;
  - `SweepTurretBlockEntity.target(): Optional<LivingEntity>`, `isFiring(): boolean`, `heat(): TurretHeat`, `placer(): Optional<GameProfile>`, `muzzle(): Vec3`;
  - `SweepTurretBlock.STATUS`, an enum property with Ruling 1's five values; `ARMED`, a boolean property.

- [ ] **Step 1: Write the failing GameTests.**
  - `aPlacedTurretIsOff`: it draws 0 W; an empty hand arms it and it draws 2,000 W; a held Binder does not toggle it.
  - `itTargetsWhatItsTrackerSees`: a walking zombie at 10 blocks in the arc becomes the target; with the tracker's link removed it does not.
  - `aStillMobIsDropped`: a target set to stand still is no longer the target after the next ping.
  - `itIgnoresTheBadge`: a walking survival player with a badge in the inventory is not the target; without it, they are.
  - `peacefulArchitectsAreSpared`: an Architect with `isStunnable()` false is not a target; a zombie farther off is.
  - `stoneBlocksIceDoesNot`: behind stone there is no target; behind ice there is.
  - `itAsksForFortyKilowatts`: with a target, demand is 40,000 W from the next allocation, and the energy taken from the bank over that second is 40 kJ.
  - `aRefusedTurretStarvesNothing`: on a 10 kW supply with no bank, the turret does not fire and keeps its target, its `STATUS` changes once, and the tracker, a heater and a light stay powered throughout.
  - `anUnloadedTrackerIsIgnored`: finding trackers loads no chunk.
  - `aSavedTurretKeepsHeatAndPlacer`: a save and load keeps heat, lockout, `ARMED` and placer, with no target.
- [ ] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=sweepturret` and expect it to fail.
- [ ] **Step 3: Implement.** Follow `ArcFencePostBlockEntity` for the payment window and `FloodlightBlock` for placement and tracker lookup. Turrets take a new last rank in the allocation comparator.
- [ ] **Step 4: Run** it with `-PfdTests=sweepturret,walltracker,floodlight,arcfence,power` and expect it to pass.
- [ ] **Step 5: Commit** `feat: add the sweep turret block and its power`.

### Task 3: The sweep

**Files:**
- Create: `src/main/java/com/frozendawn/defense/TurretSweep.java`, the damage type JSON, the "Friendly Fire Isn't" and "Perimeter" advancement JSON
- Modify: `block/SweepTurretBlockEntity.java`, `defense/SeverLash.java` (`sear` becomes package-private and takes a cut count), `defense/Sear.java`, `event/SeverLashDamageHandler.java`, the three damage tags, lang
- Test: `SweepTurretGameTest.java`

**Interfaces:**
- Consumes: Tasks 1 and 2; `BeamSweep.rays`, `Sear`.
- Produces: `Sear.duration(int held, int cuts): int` (the Lash passes 1) and `SeverLash.sear(LivingEntity target, int cuts)`; `TurretSweep.fire(ServerLevel level, SweepTurretBlockEntity turret, float fromYaw, float toYaw, float pitch, Set<UUID> cutThisPass): Map<BlockPos, Direction>`, the blocks the beam landed on.

- [ ] **Step 1: Write the failing GameTests.**
  - `itCutsTwelveASecond`: a high-health target held in the arc at 5 blocks, and another at 15, each lose 12 health to `frozendawn:sweep_turret`, give or take one pass of 3, over 20 firing ticks. Seared's own damage is not counted.
  - `itCutsEveryoneInTheSweep`: a second mob beside the target is also hurt and Seared; one 30 degrees away is not.
  - `itSearsAsDeepAsTheLash`: after 30 firing ticks on one target it holds Seared III.
  - `theBadgeDoesNotStopTheBeam`: a badge carrier standing in the sweep is hurt.
  - `aShieldBlocksHalf`: the same as the Lash's shield test, with this damage type.
  - `aLostTargetEndsTheSweep`: discarding the target stops the fire that tick, and demand is 2,000 W at the next allocation.
  - `itOverheats`: after 200 firing ticks `STATUS` is `overheated`, demand is 0, and nothing is hurt for 120 ticks.
  - `cutPowerStopsIt`: unlinking the supply ends the fire by the next allocation.
  - `friendlyFireIsAwarded`: the placer cut by their own turret gets the advancement; another player does not.
  - `fourTurretsMakeAPerimeter`: four armed turrets by one placer on one network award it; three do not.
- [ ] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=sweepturret` and expect it to fail.
- [ ] **Step 3: Implement.** Each tick covers the rays between the last beam angle and this one. `cutThisPass` empties when `SweepAim.pass` changes.
- [ ] **Step 4: Run** it with `-PfdTests=sweepturret,severlash` and expect it to pass.
- [ ] **Step 5: Commit** `feat: sweep the turret's beam`.

### Task 4: Block damage

**Files:**
- Modify: `defense/LashWorldEffects.java`, `defense/SeverLash.java`, `block/SweepTurretBlockEntity.java`
- Test: `SweepTurretGameTest.java`

**Interfaces:**
- Produces: `LashWorldEffects.land(ServerLevel level, ServerPlayer actor, Vec3 centre, Direction facing, Map<BlockPos, Direction> hits, long now)`. The Lash passes its player's own position and direction, so it behaves as before.

- [ ] **Step 1: Write the failing GameTests.**
  - `itCutsYourIceWall`: a target behind one layer of ice is hurt, and the ice in the sweep is gone.
  - `protectedGroundIsNotMelted`: with block breaking refused for the placer's profile, the ice stays and the target in the open is still hurt.
  - `aCommandPlacedTurretStillFires`: with no placer, it hurts its target and throws nothing.
- [ ] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=sweepturret` and expect it to fail.
- [ ] **Step 3: Implement** the new signature, with the actor from `FakePlayerFactory`. The fake player never receives advancements.
- [ ] **Step 4: Run** it with `-PfdTests=sweepturret,severlash,lash` and expect it to pass, with no Lash test edited.
- [ ] **Step 5: Commit** `feat: let the sweep turret burn what the lash burns`.

### Task 5: Coolant

**Files:**
- Create: `src/main/java/com/frozendawn/defense/TurretCoolant.java`
- Modify: `block/SweepTurretBlockEntity.java`
- Test: `SweepTurretGameTest.java`

**Interfaces:**
- Consumes: `PowerNetworks.coolantRadiators(level, port)`, `ReactorRadiatorBlock.sink` and `publish`.
- Produces: `TurretCoolant.radiators(ServerLevel level, BlockPos turret): List<BlockPos>`, the working ones only.

- [ ] **Step 1: Write the failing GameTests.**
  - `twoRadiatorsHold`: 400 firing ticks with no lockout.
  - `oneRadiatorHalves`: heat after 100 firing ticks is 100, not 200.
  - `aBuriedOrHotRadiatorDoesNotCount`: a radiator with no open outdoor face, or a High-Temperature one, leaves the heat at 200.
  - `radiatorsGlowOnlyWhileItFires`: hot while firing, cold after.
  - `onePortCoolsOneTurret`: of two turrets touching a port, only the first in position order is cooled.
- [ ] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=sweepturret` and expect it to fail.
- [ ] **Step 3: Implement.** Look the radiators up once per payment window, not every tick.
- [ ] **Step 4: Run** it with `-PfdTests=sweepturret,reactor` and expect it to pass.
- [ ] **Step 5: Commit** `feat: cool the sweep turret through a coolant port`.

### Task 6: Head, beam and sound

**Files:**
- Create: `client/SweepTurretRenderer.java`, `client/SweepBeamClient.java`, `client/LashBeamDraw.java`, `network/SweepBeamPayload.java`, the approved model, textures and sounds
- Modify: `client/LashBeamClient.java` (its private drawing helpers move to `LashBeamDraw`, unchanged), `client/ClientEvents.java`, the payload and sound registries
- Test: `src/test/java/com/frozendawn/network/SweepBeamPayloadTest.java`

**Interfaces:**
- Produces: `record SweepBeamPayload(BlockPos turret, float yaw, float pitch, float length, float heat, int flags)`, flags `FIRING = 1`, `LANDED = 2`, `VACUUM = 4`. It is sent each tick while the turret has a target, to players tracking its chunk.

- [ ] **Step 1: Write the failing test** `payloadRoundTrips`: every field survives encode and decode, with all three flags set and with none.
- [ ] **Step 2: Run** `./gradlew test --tests '*SweepBeamPayloadTest*'` and expect it to fail.
- [ ] **Step 3: Implement** the payload, renderer and sounds to the approved mockups. With no payload for 5 ticks, the beam and hum stop and the head returns to centre.
- [ ] **Step 4: Run** it and expect it to pass. How it looks and sounds needs the owner's check in Task 7.
- [ ] **Step 5: Commit** `feat: draw and sound the sweep turret`.

### Task 7: Playtest, gates and handback

- [ ] **Step 1: Write** `tools/prepare_sweep_turret_playtest.py`. It writes the save "Sweep Turret Check", creative, with advancement popups off and difficulty preselected, as AGENTS.md requires. It never overwrites a save. It holds:
  - a small base with a tracker and an armed turret on a network that can pay for it;
  - a button for a zombie wave and a button for an Architect, both outside the arc's edge;
  - a second turret with a port and two radiators, and a third behind an ice wall;
  - a turret on a bank too small to fire it;
  - a chest with a badge, a Binder and a spare turret.
- [ ] **Step 2: Run both gates,** `./gradlew architectVerify` and then `./gradlew architectMonkey`, in the background.
- [ ] **Step 3: Launch** `./gradlew runClientLab -PfdLabWorld='Sweep Turret Check' --console=plain` in the background. Record the owner's unprompted account first. The owner checks:
  - the head, lamp, beam, servo, chirp and hum, and the hum again after a rejoin;
  - whether 12 a second feels right against zombies and an Architect;
  - in survival: cut without the badge, ignored with it, cut when crossing the beam with it, and spared after standing still;
  - the overheat, the cooled turret, the ice wall and the underpowered turret;
  - that the handheld Lash looks and sounds as before.
- [ ] **Step 4: Fix** what the pass finds, each with a failing test first where a test can show it.
- [ ] **Step 5: Branch review.** Dispatch the Opus review, see **Branch**. Fix real findings, each with a failing test first.
- [ ] **Step 6: Hand back.**
  - In [sever-lash.md](sever-lash.md), mark slice 5 built.
  - Add a `docs/sweep-turret-checkpoint.md` listing the deferrals: Maeve and "Borrowed Face" (slice 6), and the recipe.
  - Commit, run both gates on the final head, and offer the PR.
