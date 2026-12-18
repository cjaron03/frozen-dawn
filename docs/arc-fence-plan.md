# Arc Fence Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task, inline. The owner avoids subagents, except the one branch review at the end. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build defense-set slice 4, creative tab and `/give` only: the Arc Fence, a powered wire fence that shocks whatever touches it and stuns Architects for 2 seconds. It is the first defense that hurts Architects with no player present.

**Architecture:**
- **Two blocks.** An Arc Fence Post is a grid load, bound with the Binder like the wall tracker. Arc Fence Wire connects like iron bars, between posts.
- **Spans.** The wire between posts is a span. A pure function, `defense/ArcFenceSpans`, finds the spans and decides which are live. The server writes the result into each wire's `LIVE` blockstate, so a contact check only reads a blockstate.
- **One narrow Architect hook.** `ArchitectEntity.stunFor(int ticks)` is the only change to the Architect code, by the owner's ruling (2026-12-17).

**Tech Stack:** Java 21, NeoForge 1.21.1, JUnit in `src/test`, GameTests in `src/gameTest`, Python 3 for the generated sounds and textures.

**Spec:** the Notion page "Arc Fence" (drafted 2026-10-23); [sever-lash.md](sever-lash.md), whose slice table lists this as slice 4. The spec's design truth stays on Notion; this plan only says what is built.

**Status:** approved by the owner as written, 2026-12-17, Rulings 1 to 9 included. On 2026-12-17 the owner allowed one narrow stun hook on `ArchitectEntity` (Ruling 6).

Task 0 approved as drawn, 2026-12-17: the mockups in `docs/art/arc-fence/` (`make_mockups.py`) and the hum and zap from `tools/generate_arc_fence_sounds.py`. That approval settles:
- **The post** is a 4 x 4 steel post with a hazard band, a glass insulator on each face at each of the three strand heights, and a copper lead where wire meets it.
- **The wire** is three copper strands, at heights 2, 7 and 12, with a thin steel stay up the middle of each block.
- **Live shows only on the posts.** The insulators glow pale cyan as emissive texels and cast no block light. Live and dead wire look the same.
- **Ice** shows as rime at `ICE` 1, sheathed strands with short icicles at 2, and a sheet across the strands at 3.
- **The hum** is a 2 s seamless 60 Hz loop with faint crackle. **The zap** is 0.42 s, played at a pitch between 0.9 and 1.1.

**Branch:** `feat/arc-fence` in `/Volumes/SSD/Work/frozen-dawn-arc-fence`, cut from `feat/maeve-director` once this plan has merged. The build session starts in that worktree and works there. PR into `feat/maeve-director`. The branch review runs on Opus, because the branch adds a grid load, touches the Architect, and merges into a long-lived branch.

## Found while planning

- **Architects ignore Slowness.** `ArchitectEntity.canBeAffected` refuses `MOVEMENT_SLOWDOWN`, so the spec's Slowness II never reaches them. The stun (Ruling 6) is what stops them.
- **A hit already interrupts an Architect.** `ArchitectEntity.onEffectiveCombatDamage` clears its current plan, and for 40 ticks it only answers the hit. That is not a stun: it keeps moving and attacking.
- **Heaters warm rooms, not ground.** The Resistive Heater feeds `RoomThermalManager`, which heats sealed rooms. The spec's "run a heater nearby" needs a new outdoor rule (Ruling 7).
- **The spec leaves three things open:** the icing rate, how much one short disables, and post spacing with maximum wire length. Rulings 3 and 7 settle them for the owner to review.
- **The slice table was out of date.** Rows 1, 2, T and 3 of [sever-lash.md](sever-lash.md) still said "PR open", "planning" or "awaiting merge approval". This plan's PR corrects them: slice 1 is PR 143, slice 2 PR 145, the Terminus is in `feat/maeve-director`, and slice 3 is PR 193.

## Global Constraints

- **Creative-only** (AGENTS.md). Creative tab and `/give` only: no recipe, no loot and no world generation. The spec's copper, iron bars and glass recipe comes in a later slice.
- **No friend or foe.** The fence is passive. Players are shocked too, and the ORSA ID Badge makes no difference.
- **Power is real.** With no power, nothing is live and nothing shocks.
- **Text.** All player-facing strings come from lang keys.
- **Rules for every branch.** Never open the Notion page "SEALED: Sequel Seed". Never edit, stage or switch branches in the main checkout. The only Architect change is Ruling 6's hook: nothing else in `entity/` Architect classes or `maeve/` changes.

## Rulings

1. **The blocks.**
   - **Arc Fence Post** (`block/ArcFencePostBlock`, `ArcFencePostBlockEntity`): a full-height post with glass insulators, 1 block tall. It is a `PoweredMachine` and a Binder endpoint, with the wall tracker's link range. It drops itself.
   - **Arc Fence Wire** (`block/ArcFenceWireBlock`): a subclass of the vanilla iron bars, with three strands. It connects to wire, posts and solid faces, as bars do, and stacks into a taller fence. It has blockstates `LIVE` (boolean) and `ICE` (0 to 3). It drops itself.
2. **Power.** Each post draws 500 W while any span it bounds is intact. Each shock adds 1 kW to the paying post's demand for the next grid allocation (one second), as the spec's "short pulse per contact". The posts take a priority slot beside the wall tracker in `PowerNetworks`.
3. **Spans.** A span is a set of wire blocks joined through their faces, horizontally and vertically, without passing through a post. Its posts are the posts touching it.
   - **Live** when at least one of its posts was paid on the last grid allocation, it is not shorted, and it holds at most 16 wire blocks (8 long, 2 high). A longer span never goes live, so posts set the spacing.
   - **A short kills only its own span.** The wire beyond the next post stays live.
   - The search stops at 64 blocks, so a huge tangle of wire costs no more than that. A span that hits the cap is dead.
4. **Shorts.** A span is shorted while any of its wire blocks:
   - touches water or a block in the tag `frozendawn:arc_fence_shorts` (ice, packed ice, blue ice, frosted ice) through any face; or
   - has `ICE` 3.

   Snow layers do not short it.
5. **The shock.** A living entity whose bounding box, grown by 0.05, meets the collision shape of a `LIVE` wire is shocked:
   - 4 damage of a new type `frozendawn:arc_fence`, with no attacker;
   - a knockback of 0.6 away from the wire;
   - Slowness II for 60 ticks;
   - the zap sound and sparks.

   An entity is shocked at most once every 10 ticks. Posts do not shock; only the wire does.
6. **The Architect stun** (the owner's ruling, 2026-12-17). A shocked `ArchitectEntity` also gets `stunFor(40)`.
   - **While stunned,** its navigation stops and it does not move, attack, mine or place. The stun runs out after 40 ticks; a new shock while stunned restarts it at 40, never more.
   - **Not saved.** A reload ends it.
   - **No effect** on a NoAI Architect, the Master Architect's visual, Hearth assessors or Hearth residents, the same exclusions `onEffectiveCombatDamage` uses.
   - The hook is a field, a check at the top of the Architect's own tick before its planning runs, and the method. It touches no Maeve state: what Architects learn from the fence is slice 6.
7. **Icing.**
   - **Building up.** While it snows at a wire block that sees the sky (`level.isRaining()`, the biome snows there, and `canSeeSky` above), each random tick adds one to its `ICE`. At the default random tick speed that ices a block fully in about 3 to 4 minutes of snowfall. The rate does not scale with phase in this slice.
   - **Never in vacuum.** No ice builds while `CombustionAtmosphere.isVacuum(level)` holds.
   - **Clearing by hand.** Using a pickaxe or shovel on a wire knocks its `ICE` to 0. If that wire is live, the player is shocked as by touching it.
   - **Clearing with heat.** A powered Resistive Heater within 4 blocks of a wire stops it icing, and lowers its `ICE` by one on each random tick. This is the new outdoor rule; it does not change the heater's room heating.
8. **Sound and look.** A low hum loops near live wire, heard within 8 blocks, and a zap plays on a shock. A script, `tools/generate_arc_fence_sounds.py`, makes both, as the tracker's beeps were made. Live wire shows lit insulators on its posts. Ice shows on the wire in three steps. The mockups set the exact look.
9. **What waits.**
   - **Maeve, slice 6:** Architects throwing ice or debris onto the wire to short a span, and the Blind Architect hearing the hum and routing round it.
   - **The recipe**, in a later slice.
   - **Architects breaking the fence.** They can mine it like any block today. Nothing protects it.

## Review Focus

1. **A dead fence that shocks.** An unpowered, shorted, too-long or capped span must never shock. Task 2's GameTests cover each.
2. **A stun that sticks.** A stun must end at 40 ticks, never stack past 40, end on reload, and never apply to the excluded Architects. Task 3's GameTests check each.
3. **Shock spam.** A mob pinned against the wire must take at most one shock per 10 ticks, and the extra power must follow the shocks. Task 3's GameTest counts both over 100 ticks.
4. **Ice where it cannot form.** No ice under a roof, in vacuum or beside a powered heater. Task 4's GameTests check all three.
5. **Cost on a long fence.** The contact check must read only a blockstate. A span is searched only when a block in it changes or on a grid allocation, never per contact. Task 2's GameTest runs a 64-block tangle and checks the search stops at the cap.

---

### Task 0: Mockups and sound

- [x] **Step 1: Draw** at 16 pixels per block, Minecraft style, nothing smoothed:
  - a post alone; a straight span of 4 wires between two posts; a corner; a fence two wires high;
  - each dead and live;
  - wire at `ICE` 1, 2 and 3;
  - a shock: the sparks on a mob against the wire;
  - the fence round a small base at dusk, at 10 blocks.
- [x] **Step 2: Make the sounds.** `tools/generate_arc_fence_sounds.py` synthesizes `hum.ogg` (a loop) and `zap.ogg`. The script is committed and its output is deterministic. Play both for the owner.
- [x] **Step 3: Record** the owner's rulings in this plan's Status. Nothing below starts before they approve.

### Task 1: The spans

**Files:**
- Create: `src/main/java/com/frozendawn/defense/ArcFenceSpans.java`
- Test: `src/test/java/com/frozendawn/defense/ArcFenceSpansTest.java`

**Interfaces:**
- Produces: `ArcFenceSpans.find(Set<BlockPos> wires, Set<BlockPos> posts, BlockPos start, int cap): Span`; `record Span(Set<BlockPos> wires, Set<BlockPos> posts, boolean capped)`; `ArcFenceSpans.live(Span span, Predicate<BlockPos> paidPost, Predicate<BlockPos> shortedWire): boolean`; `MAX_WIRES = 16`, `CAP = 64`.

- [ ] **Step 1: Write the failing tests.**
  - `aPostSplitsSpans`: a line wire-post-wire gives two spans, each with that post.
  - `wireJoinsUpAndDown`: a fence two high is one span.
  - `sixteenWiresGoLiveSeventeenDoNot`: with a paid post, a 16-wire span is live and a 17-wire span is not.
  - `anUnpaidSpanIsDead`: no paid post, not live.
  - `oneShortKillsTheSpan`: one shorted wire makes the span dead; the span past the next post stays live.
  - `theSearchStopsAtTheCap`: a 100-wire tangle returns `capped` with at most 64 blocks, and is not live.
- [ ] **Step 2: Run** `./gradlew test --tests '*ArcFenceSpansTest*'` and expect it to fail.
- [ ] **Step 3: Implement** `ArcFenceSpans`, with no `Level` access.
- [ ] **Step 4: Run** it and expect it to pass.
- [ ] **Step 5: Commit** `feat: add the arc fence's spans`.

### Task 2: The blocks and power

**Files:**
- Create: `src/main/java/com/frozendawn/block/ArcFencePostBlock.java`, `ArcFencePostBlockEntity.java`, `ArcFenceWireBlock.java`, their models, textures and loot tables; the tag `frozendawn:arc_fence_shorts`
- Modify: `ModBlocks`, `ModBlockEntities`, `ModItems`, `PowerNetworks` (the priority slot), `PowerLinkRules` (the Binder range), `en_us.json`, the creative tab, `mineable/pickaxe`
- Test: `src/gameTest/java/com/frozendawn/defense/ArcFenceGameTest.java`

**Interfaces:**
- Consumes: `ArcFenceSpans`; `PoweredMachine`.
- Produces: `ArcFenceWireBlock.LIVE`, `ArcFenceWireBlock.ICE`; `ArcFencePostBlockEntity.WATTS = 500`, `PULSE_WATTS = 1000`; `ArcFencePostBlockEntity.paid(): boolean`.

- [ ] **Step 1: Write the failing GameTests.**
  - `aPoweredSpanGoesLive`: two posts bound to a supplied network with 4 wires between: every wire is `LIVE` within 20 ticks of the first allocation. With the supply removed, all go dead within 20 ticks.
  - `aWetSpanIsDead`: water beside one wire, the span stays dead; the span past the next post stays live.
  - `aLongSpanIsDead`: 17 wires between two powered posts never go live.
  - `aTangleStopsAtTheCap`: 100 wires joined to one powered post stay dead.
  - `eachPostDrawsFiveHundred`: two powered posts on a 4-wire span draw 1000 W between them.
- [ ] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=aPoweredSpan,aWetSpan,aLongSpan,aTangleStops,eachPostDraws` and expect them to fail.
- [ ] **Step 3: Implement** Rulings 1 to 4. Spans are searched again when a block in or beside them changes, and on each grid allocation.
- [ ] **Step 4: Run** them and expect them to pass, with the existing power-network GameTests unchanged.
- [ ] **Step 5: Commit** `feat: add the arc fence's posts and wire`.

### Task 3: The shock and the Architect stun

**Files:**
- Create: the damage type `frozendawn:arc_fence` (with its death message), the sounds `block.arc_fence.hum` and `block.arc_fence.zap`
- Modify: `ArcFenceWireBlock` (contact), `ArcFencePostBlockEntity` (the pulse), `ArchitectEntity` (Ruling 6 only), `ModDamageTypes`, `ModSounds`, `sounds.json`, `en_us.json`
- Test: `src/gameTest/java/com/frozendawn/defense/ArcFenceShockGameTest.java`

**Interfaces:**
- Consumes: `ArcFenceWireBlock.LIVE`.
- Produces: `ArchitectEntity.stunFor(int ticks)`, `ArchitectEntity.isStunned(): boolean`; `ArcFenceWireBlock.shock(ServerLevel, BlockPos, LivingEntity)`.

- [ ] **Step 1: Write the failing GameTests.**
  - `aLiveWireShocks`: a zombie pushed against a live wire takes 4 damage, is knocked back and has Slowness II for 60 ticks.
  - `aDeadWireDoesNot`: the same against a dead wire, no damage.
  - `aPlayerWithABadgeIsShockedToo`: a mock player carrying an ORSA ID Badge is shocked.
  - `aPinnedMobIsShockedEveryTenTicks`: a mob held against the wire for 100 ticks takes 10 shocks, and the paying post's demand rises by 1 kW for the allocation after each.
  - `anArchitectIsStunnedForTwoSeconds`: a shocked Architect has `isStunned()` true, does not move or attack for 40 ticks, and is free at tick 41. A second shock at tick 20 runs it to tick 60, not 80.
  - `theStunIsNotSaved`: a stunned Architect saved and loaded is not stunned.
  - `aNoAiArchitectIsNeverStunned`: `stunFor` leaves a NoAI Architect and a Hearth resident unstunned.
- [ ] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=aLiveWire,aDeadWire,aPlayerWithABadge,aPinnedMob,anArchitectIsStunned,theStunIsNot,aNoAiArchitect` and expect them to fail.
- [ ] **Step 3: Implement** Rulings 5, 6 and 8.
- [ ] **Step 4: Run** them and expect them to pass, with the Architect GameTests unchanged (`-PfdTests=Architect`).
- [ ] **Step 5: Commit** `feat: shock what touches the arc fence and stun architects`.

### Task 4: Icing

**Files:**
- Modify: `ArcFenceWireBlock` (random ticks, the tool use)
- Test: `src/gameTest/java/com/frozendawn/defense/ArcFenceIceGameTest.java`

**Interfaces:**
- Consumes: `ArcFenceWireBlock.ICE`; `CombustionAtmosphere.isVacuum`; `ResistiveHeaterBlockEntity`'s powered state.
- Produces: `ArcFenceWireBlock.HEATER_REACH = 4`.

- [ ] **Step 1: Write the failing GameTests.** Each drives random ticks on the wire directly.
  - `snowIcesOpenWire`: in snowfall, three random ticks take an open wire to `ICE` 3 and its span dead.
  - `aRoofKeepsItClear`: wire under a roof stays at 0.
  - `noIceInVacuum`: with vacuum forced, wire stays at 0.
  - `aHeaterClearsIce`: a powered heater 3 blocks away holds the wire at 0 and lowers `ICE` 3 by one per random tick. Unpowered, it does nothing.
  - `aPickaxeKnocksIceOff`: using a pickaxe on `ICE` 3 sets 0. On a live wire the user is also shocked.
- [ ] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=snowIces,aRoofKeeps,noIceIn,aHeaterClears,aPickaxeKnocks` and expect them to fail.
- [ ] **Step 3: Implement** Ruling 7.
- [ ] **Step 4: Run** them and expect them to pass.
- [ ] **Step 5: Commit** `feat: ice the arc fence in snowfall`.

### Task 5: Playtest, gates and handback

- [ ] **Step 1: Write** `tools/prepare_arc_fence_playtest.py`. It writes the save "Arc Fence Check", creative, with advancement popups off and difficulty preselected, as AGENTS.md requires. It never overwrites a save. It holds:
  - a small base ringed by fence, with posts every 5 blocks, on one powered network;
  - a pen of zombies inside the ring;
  - a button that spawns an Architect outside the ring;
  - a span with water beside it, and an icing span in a snow biome with a heater to switch on.
- [ ] **Step 2: Run both gates,** `./gradlew architectVerify` and then `./gradlew architectMonkey`, in the background.
- [ ] **Step 3: Launch** `./gradlew runClientLab -PfdLabWorld='Arc Fence Check' --console=plain` in the background. Record the owner's unprompted account first. The owner checks:
  - the look, the hum and the zap;
  - zombies and the player shocked;
  - an Architect frozen for 2 seconds;
  - the wet span dead, the ice building and clearing.
- [ ] **Step 4: Fix** what the pass finds, each with a failing test first.
- [ ] **Step 5: Branch review.** Dispatch the Opus review, see **Branch**. Fix real findings, each with a failing test first.
- [ ] **Step 6: Hand back.**
  - In [sever-lash.md](sever-lash.md), mark slice 4 built.
  - Add a `docs/arc-fence-checkpoint.md` listing the deferrals: Maeve (slice 6), the recipe, and fence breaking.
  - Commit, run both gates on the final head, and offer the PR.
