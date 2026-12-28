# Soul Turret Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task (the owner's rules avoid subagents, apart from one review of the finished branch). Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** An Architect Soul fitted to a Sweep Turret makes it find monsters by itself and lift its gun up to 4 blocks out of its box to shoot past cover.

**Architecture:** The soul is a fourth slot beside the three modules, and `TurretModules` says whether it is awake. The server owns one number, how far the gun is out, kept by a small pure class (`SoulHover`); `muzzle()` adds it to the box's fixed pivot, so aim, sight, bolts and laser follow. Clients learn the number from the block's update tag and a small payload, and draw, light and sound the gun there.

**Tech Stack:** Java 21, NeoForge 1.21.1, JUnit, GameTests, Python 3 generators.

**Spec:** [2026-12-27-soul-turret-design.md](../specs/2026-12-27-soul-turret-design.md), with its [picture](../../art/soul-turret/mockup-soul-turret.png).

## Global Constraints

- Start only after `feat/turret-modules` and this plan have merged into `feat/maeve-director`. Branch `feat/soul-turret`, worktree `/Volumes/SSD/Work/frozen-dawn-soul-turret`.
- Up to 4 blocks out: up from a floor, straight out from a wall. 4 blocks a second. Holds fire while moving. Settles 3 seconds after its last target, and at once on overheating, power loss or switch-off.
- Needs Sensors II (tier 2). Without it the turret acts, and draws power, as an ordinary one.
- +30 kW while firing: 130 kW at the least, 170 kW with everything. Watching stays at 25 kW.
- Damage, heat and the limit of two turrets on one body do not change.
- Creative tab and `/give` only. No recipe, loot, world generation or chunk loading. No edits under `entity/` or `maeve/`. The Lash and its tests stay as they are.
- Player-facing text comes from lang keys. No emojis. Conventional Commits with no trailer. Stage files by name.
- Paths below are under `src/main/java/com/frozendawn/` and, for GameTests, `src/gameTest/java/com/frozendawn/defense/`.

## Decisions this plan adds to the design

- **It stays put while it can shoot.** Once out, the gun keeps its spot as long as any monster is in clear view from there, and only then looks for the spot nearest its box. Otherwise two monsters at different heights would make it bob.
- **It pays before it leaves.** The gun stays in its box until the grid has paid for a second at the firing rate, so it rises up to a second after it first knows of a monster. Otherwise a weak grid would let it out and pull it back.
- **Sent home, it waits.** A gun that settles because of heat, power or the switch stays in for 3 seconds, so a grid that can only sometimes pay does not make it bounce.
- **"Monsters" are the game's own `Enemy` mobs,** less the Architects an ordinary turret already spares.
- **A bystander in the way still gets hit.** It never aims at one, but bolts hit whatever they meet, as they do today.
- **Trackers add only dots.** An awake turret aims by its own sight; trackers on its network still show what they follow on the dial.
- **A sleeping soul says so:** its row reads "Asleep: needs Sensors II".

## Review Focus

1. A grid that cannot pay 130 kW, such as one reactor: the gun stays in its box and the screen says there is no power. (Task 3, `aGridThatCannotPayKeepsItHome`)
2. Sensors or the soul pulled while the gun is out: it goes home without firing and the soul exists once. (Task 3, `pullingTheSoulBringsItHome`)
3. A block placed where the gun is hovering: it backs away and does not shoot from inside stone. (Task 3, `aBlockInItsPathSendsItBack`)
4. Two monsters behind cover of different heights: no bobbing. (Task 3, `twoTargetsDoNotMakeItBob`)
5. A player arriving while the gun is out: they see it out, not in its box. (Task 4, `aNewcomerSeesItOut`)

---

### Task 1: The soul's slot

**Files:**
- Modify: `defense/TurretModules.java`, `block/TurretModuleSlots.java`, `block/SweepTurretMenu.java`, `block/SweepTurretBlock.java` (the held-item check near line 144), `client/SweepTurretScreen.java`, `src/main/resources/assets/frozendawn/lang/en_us.json`
- Test: `src/test/java/com/frozendawn/defense/TurretModulesTest.java`, `SweepTurretLangTest.java`; create `SoulTurretGameTest.java`; modify `TurretModulesGameTest.java` (slot counts and indexes only)

**Interfaces:**
- Produces: `record TurretModules(int beam, int sensors, int mount, boolean soul)` plus a three-argument constructor meaning no soul; `boolean TurretModules.awake()`; `TurretModuleSlots.SIZE` (still 3, the modules), `TurretModuleSlots.SOUL` (index 3), `TurretModuleSlots.SLOTS` (4, the container's size); test helper `static void soul(SweepTurretBlockEntity turret)` in `SoulTurretGameTest`, which fits a soul and Sensors II.

- [ ] **Step 1: Write the failing unit tests** in `TurretModulesTest`:

```java
@Test void aSoulNeedsSensorsTwo() {
    assertTrue(new TurretModules(0, 2, 0, true).awake());
    assertFalse(new TurretModules(0, 1, 0, true).awake());
    assertFalse(new TurretModules(2, 2, 2).awake());
}

@Test void onlyAnAwakeSoulDrawsMore() {
    assertEquals(130_000, new TurretModules(0, 2, 0, true).fireWatts());
    assertEquals(170_000, new TurretModules(2, 2, 2, true).fireWatts());
    assertEquals(90_000, new TurretModules(0, 1, 0, true).fireWatts());
}
```

- [ ] **Step 2: Write the failing GameTests** in `SoulTurretGameTest` (batch `soul_turret_slot`):
  - `theSlotTakesOneSoul`: with 3 souls in hand, shift-clicking them leaves 1 in slot `SOUL` and 2 on the player; a second shift-click changes nothing; the soul slot refuses a module, and each module slot refuses a soul.
  - `aSoulInHandOpensTheScreen`: as `aModuleInHandOpensTheScreen`, holding a soul.
  - `breakingTheBoxDropsTheSoul`: fitted with a soul and Sensors II, breaking it leaves exactly 1 soul and 2 sensor modules lying there.
  - `aTurretSavedWithoutASoulHasNone`: `edit` the tag to a `modules` list with only slots 0 to 2; `modules().soul()` is false and the three tiers are kept.
- [ ] **Step 3: Run them.** `./gradlew test --tests '*TurretModulesTest'` and `./gradlew gameTestQuick -PfdTests=theslottakesonesoul,asoulinhand,breakingthebox,aturretsavedwithout`. Expected: FAIL to compile on the four-argument constructor and `SOUL`.
- [ ] **Step 4: Implement** the record, the container and the menu. The one-soul limit goes in `TurretModuleSlots.getMaxStackSize(ItemStack)` and in the menu slot's own `getMaxStackSize()`. Player slots move up by one, so `HAND` becomes 31 and the slot total 40 in `TurretModulesGameTest`.
- [ ] **Step 5: Draw the page** as in the picture: `MODULES_STEP` 19, no "Inventory" label, same screen size, a single pip for the soul. Row text: "Architect Soul", then "Sees for itself, gun hovers", "Asleep: needs Sensors II" or "Empty". On the front panel the four wells start at x = 217 and the text beside them narrows from 88 to 69 pixels; "All three fitted" becomes "All fitted" so it fits. Add the new keys to `SweepTurretLangTest`.
- [ ] **Step 6: Run** `./gradlew test` and `./gradlew gameTestQuick -PfdTests=soulturret,turretmodules,sweepturretmenu`. Expected: PASS.
- [ ] **Step 7: Commit** `feat: give the sweep turret a slot for an Architect Soul`.

### Task 2: It sees for itself

**Files:**
- Modify: `block/SweepTurretBlockEntity.java`
- Test: `SoulTurretGameTest.java`

**Interfaces:**
- Consumes: `TurretModules.awake()`, `soul(turret)`.
- Produces: `boolean SweepTurretBlockEntity.awake()`; private `Optional<Vec3> aimFrom(Vec3 muzzle, LivingEntity body)`, of which `aimAt(body)` becomes the case `aimFrom(muzzle(), body)`; private `boolean hunts(LivingEntity body)`.

- [ ] **Step 1: Write the failing GameTests** (batch `soul_turret_sight`; turret at `AT` on `bank(h, 2_000_000)`, no tracker):

```java
// aStillBodyIsSeenWithoutATracker: tough(still(zombie, X, 4, Z + 8))
h.assertTrue(turret(h).isFiring() && turret(h).targets().contains(body[0]), "It fires at a body that never moved");
h.assertTrue(!turret(h).fixedAim() && turret(h).drawnWatts() == 130_000, "by its own sight, on 130 kW");

// itSparesWhateverIsNoMonster: a cow, a villager, a tame wolf, a still Architect (no AI, so not stunnable)
// and a survival player without a badge, all in view
h.assertTrue(turret(h).targets().isEmpty() && turret(h).drawnWatts() == 25_000, "Nobody to shoot");

// aSleepingSoulChangesNothing: soul with Sensors I, zombie standing off the fixed line
h.assertTrue(turret(h).fixedAim() && turret(h).targets().isEmpty(), "Ordinary without Sensors II");

// itLooksAtWhoeverIsNearest: a player at Z + 4, a cow at Z + 8, both off the centre line
var look = turret(h).aim().orElseThrow();
h.assertTrue(!look.has(SweepAimPayload.LASER) && !look.has(SweepAimPayload.FIRING), "Laser off");
h.assertTrue(Math.abs(Mth.degreesDifference(look.yaw(), yawTo(player))) < 2, "Turned to the player");
```

- [ ] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=soulturret`. Expected: the first and last FAIL (no target, no aim); `aSleepingSoulChangesNothing` passes already and guards the ordinary turret.
- [ ] **Step 3: Implement.**
  - `hunts(body)`: `trips(body) && body instanceof Enemy && !spared(body)`.
  - When awake, `fixedAim` is false whatever the network holds, and targets are the hunted bodies within range that `aimAt` reaches. The network must still be linked and paid.
  - Idle look: while awake, linked and paid, with no targets, every 5 ticks pick the nearest living body that `aimAt` reaches, leaving out armor stands and spectators; creative players count. Send its direction every tick as a `SweepAimPayload` with neither flag. It rides the existing payload, so the client needs no change.
  - Add `awake` to `Look`, so clients hear of a soul put in or taken out.
- [ ] **Step 4: Run** `./gradlew gameTestQuick -PfdTests=soulturret,sweepturret,turretmodules`. Expected: PASS.
- [ ] **Step 5: Commit** `feat: let a soul turret see for itself`.

### Task 3: The gun leaves its box

**Files:**
- Create: `defense/SoulHover.java`, `src/test/java/com/frozendawn/defense/SoulHoverTest.java`
- Modify: `block/SweepTurretBlockEntity.java`
- Test: `SoulTurretGameTest.java`

**Interfaces:**
- Consumes: `awake()`, `aimFrom(Vec3, LivingEntity)`, `hunts(body)`.
- Produces: `record SoulHover(int steps, int spot, int quiet, int wait)` with `HOME`, `REACH` 4, `STEPS` 5 (a step is a fifth of a block, one a tick), `SETTLE_TICKS` 60, `double out()`, `boolean moving()`, `SoulHover tick(boolean able, int reach, int clearSpots)` and `static OptionalInt wanted(int spot, int clearSpots)`; `SweepTurretBlockEntity.hover()` returning the blocks out as a double.

`clearSpots` has bit *n* set when some hunted body can be shot from *n* blocks out.

- [ ] **Step 1: Write the failing unit tests** in `SoulHoverTest`:
  - `itTakesTheNearestSpot`: `wanted(0, 0b11100)` is 2; `wanted(0, 0)` is empty.
  - `itKeepsASpotThatStillWorks`: `wanted(3, 0b01010)` is 3.
  - `itMovesFourBlocksASecond`: from `HOME`, 20 ticks of `tick(true, 4, 0b10000)` give `out() == 4.0` and `!moving()`; after 19 it is still moving.
  - `itSettlesAfterThreeSeconds`: settled at spot 2, 59 ticks with no clear spot leave `out() == 2.0`; 11 more bring it to 0.
  - `itComesHomeAtOnceAndWaits`: at spot 2, `tick(false, ...)` starts it home at once; `able` again, it does not leave for 60 ticks. From `HOME`, `tick(false, ...)` causes no wait.
  - `itNeverPassesWhatIsInTheWay`: at spot 4 with `reach` 1, it returns to 1.
- [ ] **Step 2: Run** `./gradlew test --tests '*SoulHoverTest'`. Expected: FAIL to compile. **Implement `SoulHover`** and run again. Expected: PASS.
- [ ] **Step 3: Write the failing GameTests** (batches `soul_turret_hover_*`). Fixture `barrier(h, int height)`: stone from (5, 4, 5) to (15, 3 + height, 5), three blocks in front of the turret. The zombie is `tough(still(zombie, X, 4, Z + 8))`.

| Test | Set up | Asserts |
|---|---|---|
| `itRisesOverAWall` | `barrier` 2 high | fires with `hover() == 2.0`; never `isFiring()` on a tick when `hover()` changed |
| `itSlidesOutFromAWall` | turret on a wall at (10, 6, 2) facing south; stone x = 12, y 4 to 8, z 2 to 5; zombie at (15.5, 4, 10.5) | fires with `hover() == 2.0`, `muzzle()` 2 blocks south of where it began |
| `aCeilingStopsIt` | `barrier` 2, stone at `AT.above(2)` | after 100 ticks `hover() == 0`, no targets |
| `sealedInItIsUnseen` | zombie boxed in stone on every side | after 100 ticks `hover() == 0`, no targets, 25 kW |
| `itSettlesWhenItCannotRun` | out at 2; then, one test each, switched off, bank removed, heat edited past the limit | not firing next tick; `hover() == 0` within 12 ticks |
| `itSettlesWhenAllIsQuiet` | out at 2, zombie discarded | still 2.0 after 55 ticks, 0 after 80 |
| `aGridThatCannotPayKeepsItHome` | `cores(h, AT)`, 40 kW; `barrier` 2 | over 200 ticks `hover()` is never above 0; `reason()` is `NO_POWER` once it asks for 130 kW |
| `pullingTheSoulBringsItHome` | out at 2; one test each: the soul, then the Sensors, shift-clicked out | does not fire while `hover()` is above 0; home within 12 ticks; each item exists once |
| `aBlockInItsPathSendsItBack` | out at 2; stone at `AT.above(2)` | not firing; `hover()` is 1.0 or less within 10 ticks |
| `twoTargetsDoNotMakeItBob` | `barrier` 2; once out at 2 and firing, a second zombie at (X + 1, 4, Z + 2), in plain view of the box | `hover()` stays 2.0 for 60 ticks |
| `itIsNotSaved` | out at 2; saved and loaded through `edit` | `hover() == 0` on load, then it rises again |

- [ ] **Step 4: Run** `./gradlew gameTestQuick -PfdTests=soulturret`. Expected: the new tests FAIL (no `hover()`).
- [ ] **Step 5: Implement** in `SweepTurretBlockEntity`:
  - `muzzle()` is the fixed pivot plus `hover()` blocks along up (floor) or `FACING` (wall).
  - Reach is the count of blocks in a row, from the box outward and at most 4, that are loaded and have an empty collision shape.
  - Sight: every tick test the present spot; every 5 ticks test all spots within reach, for hunted bodies within range plus 4 blocks of the box. A body with any clear spot is known.
  - Targets are the known bodies in clear view from where the gun rests; while it moves, or if there are none, all known bodies. So it asks for firing power and turns toward them on the way.
  - `lased` stays 0, no laser flag is sent and nothing fires while `moving()` or while no target is in clear view.
  - `able` is awake, `wantsPower()`, linked and `paid`. While the gun is home and `rate` is still `WATCH_WATTS`, pass `clearSpots` as 0, so it asks for firing power before it leaves. `SoulHover.tick` runs every tick, awake or not, so a gun whose soul is gone still comes home.
- [ ] **Step 6: Run** `./gradlew test` and `./gradlew gameTestQuick -PfdTests=soulturret,sweepturret,turretmodules`. Expected: PASS.
- [ ] **Step 7: Commit** `feat: let a soul turret's gun leave its box`.

### Task 4: Everyone sees it move

**Files:**
- Create: `network/SweepHoverPayload.java`
- Modify: `network/ModNetworking.java`, `block/SweepTurretBlockEntity.java`, `client/SweepBoltClient.java`, `client/SweepTurretRenderer.java`, `init/ModSounds.java`, `sounds.json`, `en_us.json`, `tools/generate_sweep_turret_sounds.py`, `tools/build_sweep_turret_models.py` if the soul needs its own texture
- Test: `src/test/java/com/frozendawn/network/SweepTurretPayloadsTest.java`, `SoulTurretGameTest.java`

**Interfaces:**
- Consumes: `SoulHover.steps()`, `hover()`.
- Produces: `record SweepHoverPayload(BlockPos turret, int steps)`; `SweepTurretBlockEntity.showHover(int steps)` for the client; `ModSounds.SWEEP_TURRET_SOUL` (`block.sweep_turret.soul`).

A separate payload, because `SweepAimPayload` already fills its codec's six fields and is sent only while there is something to look at.

- [ ] **Step 1: Write the failing tests.** `SweepTurretPayloadsTest`: a `SweepHoverPayload` survives its codec. `aNewcomerSeesItOut`: with the gun out at 2, `getUpdateTag(registries).getInt("hover")` is 10, and `saveWithoutMetadata(registries)` has no `hover`.
- [ ] **Step 2: Run** `./gradlew test --tests '*SweepTurretPayloadsTest'` and `./gradlew gameTestQuick -PfdTests=anewcomer`. Expected: FAIL to compile.
- [ ] **Step 3: Implement the sync:** send the payload to players tracking the chunk on every tick the steps change; write `hover` only in `getUpdateTag`; clamp what the client reads to 0 to 20. Run again. Expected: PASS.
- [ ] **Step 4: Draw it** as in the picture.
  - Shift the head, laser and smoke by the hover, smoothed between ticks. The ram and the mount stay in the box.
  - The soul floats behind the gun with its turning shards, and a dashed line of light joins it to the box. A sleeping soul shows neither.
  - The doors stay open until the gun is home, also when switched off.
  - The render box grows by 5 blocks along the way out, and `shouldRenderOffScreen` returns true, so the gun shows when its box is hidden.
- [ ] **Step 5: Add the hum:** a low loop from the existing generator, playing while awake and powered. Its position, and those of the servo and warning loops, follow the muzzle. Add its subtitle and its line in `tools/audio_sources/sweep_turret/SOURCES.md`.
- [ ] **Step 6: Run** `./gradlew test` and `./gradlew gameTestQuick -PfdTests=soulturret,sweepturret`. Expected: PASS. The drawing and the hum have no test; the owner checks them.
- [ ] **Step 7: Commit** `feat: draw and sound the hovering gun`.

### Task 5: Playtest and hand back

**Files:**
- Create: `tools/prepare_soul_turret_playtest.py`, `docs/soul-turret-checkpoint.md`
- Modify: `docs/base-defense-plan.md` (the balance rule about standing still, and the power table)

- [ ] **Step 1: Write the playtest script** on the pattern of `tools/prepare_turret_modules_playtest.py`, for the save "Soul Turret Check": a floor turret behind a 2-high wall, a wall turret beside a pillar, one under a ceiling, one with a sleeping soul, a pen of animals and villagers with one monster, and a small base with two fission reactors, a battery bank and an Architect button. It never overwrites a save.
- [ ] **Step 2: Update the docs.** The rule becomes: trackers and the turrets that aim by one lose what stands still; a soul turret does not. Commit `docs: record the soul turret`.
- [ ] **Step 3: Run both gates** in the background, one after the other: `./gradlew architectVerify`, then `./gradlew architectMonkey`. Expected: exit 0 each.
- [ ] **Step 4: Owner's visual pass,** after warning that a game window will open: `./gradlew runClientLab -PfdLabWorld='Soul Turret Check' --console=plain`. They judge the hover, the idle look, the hum, the Modules page, and whether a determined attack still beats it. Fix what it finds, test first.
- [ ] **Step 5: Review the branch** once with a fresh Opus reviewer (it changes save data, client/server sync and tick order), giving it the spec, this plan, the Review Focus and the rulings made. Fix real findings, test first.
- [ ] **Step 6: Hand back.** Update the checkpoint, run both gates on the final head, and offer the PR into `feat/maeve-director`. The owner approves the merge.
