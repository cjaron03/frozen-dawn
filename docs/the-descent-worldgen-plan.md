# The Descent World Generation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task, inline. The owner avoids subagents, except the one branch review at the end. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build slice 3 of the descent (CH-44, CH-45): one descent in every world, rare and deep. The slice adds:
- a bare hatch and ladder shaft from the surface down to the site;
- a single planned site 1,000 to 2,000 blocks from spawn, built only into fresh ground, so an existing save gets one without it cutting into anything already there;
- the descent as known space: the room system, natural spawns and the freezing world leave it alone.

**Architecture:**
- **No vanilla structure.** The stack is 40 by 96 by 13 blocks across several chunks. A vanilla structure added to an old save can be cut off at the edge of chunks already generated, so it would be half-built.
- **The mod's landmark pattern instead.** The descent follows `HelionSitePlacement`: a deterministic candidate, chunk-load tracking, and a build on the server tick once every chunk it covers is loaded. The build reuses slice 2's `DescentPlacer` unchanged.
- **Pure and stateful parts are separate.** A pure plan picks candidates and decides from chunk loads, so it is unit-tested. A small `SavedData` remembers the plan and the built box.

**Tech Stack:** Java 21, NeoForge 1.21.1, Python 3 for the template generator, JUnit in `src/test`, GameTests in `src/gameTest`.

**Spec:** [the-descent-plan.md](the-descent-plan.md) (slice outline), [the-descent-chambers-plan.md](the-descent-chambers-plan.md), [the-descent-checkpoint.md](the-descent-checkpoint.md), [payoff-roadmap.md](payoff-roadmap.md) branch 9. Notion: the payoff branch spec, section 6f ("Deep underground structure, rare, one per world"). Canon: Canon Hierarchy CH-44 and CH-45, with CH-14, CH-28, CH-32 and CH-41. The canon's design truth stays on Notion; this plan only says what is built.

**Status:** approved by the owner as written, 2026-12-12, Rulings 1 to 8 included. The owner chose the surface hatch and fresh ground only.

Task 0, 2026-12-12: the owner approved the mockups (hatch from above and at eye height, the shaft's section through a cave, the site room with its ceiling hole and ladder in the south-west corner, cell (1, 9, 7)). The shaft's concrete is a full 3 by 3 ring, corners included. The hatch stays a closed iron trapdoor, which no hand opens: a Survival player breaks it with a pickaxe, as at a Helion hall.

Owner's pass, 2026-12-12: the descent reads well. The owner approved mockups of an older way in (variant A): the shaft's top two rings, the collar, are old broken stone (cracked stone bricks, cobblestone, mossy cobblestone, andesite) round the same iron trapdoor, with the ground's snow left over the collar's south corners. The site room ages too, replacing slice 2's bare light-gray concrete: the concrete crumbles in two-block patches to concrete powder (on supported faces only) and tuff, rubble lies along the walls, cobwebs hang in three ceiling corners and one dripstone tip hangs from the ceiling; still no logos, posters, IDs or lights.

**Branch:** `feat/the-descent-worldgen` in `/Volumes/SSD/Work/frozen-dawn-the-descent-worldgen`, cut from `feat/maeve-director` once this plan has merged. The build session starts in that worktree and works there. PR into `feat/maeve-director`. The branch review runs on Opus: the branch adds world generation and a save format (`DescentSiteState`), and merges into a long-lived branch.

## Found while planning

- **Slice 2 is merged** as PR 187 (dd2c48d7). `DescentLayout`, `DescentPlacer` and the twelve templates are on `feat/maeve-director`.
- **The descent's blocks drop nothing.** No descent block has a loot table, so mining an instrument, mark, figure, panel or drip in Survival yields nothing. A motif painting drops a plain painting, which can never roll a descent variant (slice 1's test). So world generation adds no loot.
- **The drip deferral closes itself.** "A drip set anywhere grants the advancement" was safe because only the dev command placed one. The drip still has no item, so only a descent places it.
- **Buried landmarks can collide.** Helion halls sit 24 blocks under the ground, which is the site's depth. Each placement must keep clear of the other.
- **The cold reaches every new chunk.** `ChunkCatchUpManager` transforms each new chunk for the current phase, and `BlockFreezer` keeps freezing loaded ones. The 1816 house is "untouched by the cold" (6f), so the descent's box is excluded from both.
- **The dark chambers would spawn mobs.** Every chamber is unlit or near it. A zombie in chamber zero would break CH-32, so natural spawns are refused inside the descent.

## Global Constraints

- **Text.** Unchanged from slice 2. The only text in the descent is the 2077 slot's line. The hatch, the shaft and the collar carry no sign, logo, ORSA ID, light or name (CH-44).
- **One per world.** A world never holds two world-generated descents. Dev commands may place more, for tests.
- **Fresh ground only** (owner, 2026-12-12). A descent is built only into chunks first generated with this slice installed. An old save is never cut into.
- **No presence** (CH-14, CH-32). Nothing spawns, lights or moves in the descent on its own.
- **No progression.** No recipe, loot table, map, compass, `/locate` entry, Uplink reveal or advancement points to the descent. It is found by exploring.
- **Rules for every branch.** Never edit MACS. Never open the Notion page "SEALED: Sequel Seed". Cite canon by ID, and keep Notion-only notes out of code, comments, commits and the PR. New Java names, keys and files use "descent", never "continuity" or "archivist".

## Rulings

1. **The hatch and shaft** (owner, 2026-12-12).
   - **The site template** gains one hole in its ceiling over a back corner of the room, away from the stair and the desk, with a ladder on the wall below it down to the floor. The cell is set at the mockup and recorded as `DescentLayout.SHAFT`, local to the site.
   - **`descent/DescentShaft`** builds, in code, a ladder column from that hole to the surface:
     - one block of air with a ladder;
     - walls of light-gray concrete, one block thick, replacing whatever they pass through, caves included;
     - a closed iron trapdoor at ground level, set in a 3 by 3 light-gray concrete collar flush with the ground.
   - **Ground** is `MOTION_BLOCKING_NO_LEAVES` at the shaft's column.
   - **Nothing else** marks it: no light, sign, banner, post or path.
2. **The depth.** Chamber zero's box sits with its floor layer at `minBuildHeight + 6` (Y -58 in a standard overworld), clear of bedrock. The whole stack hangs from that, so the site's box spans Y 28 to 37 in a standard overworld. A spot is too shallow unless the lowest `OCEAN_FLOOR` over the footprint is at least 12 blocks above the site's top.
3. **The candidates.** A new pure class, `descent/DescentSitePlan`.
   - **The ring origin** is the world spawn, recorded once when the plan is first made, so a later `/setworldspawn` does not move it.
   - **Candidate `i`** (from 0) is at distance `1000 + h(seed, i) mod 1001` blocks and angle `a(seed) + i × 137.5°` from the origin, where `h` and `a` are fixed hashes like `HelionSitePlacement.siteChunk`'s.
   - **The footprint** is the set of chunks covering the stack's box, plus the shaft's column, plus one chunk of margin on every side.
   - **The candidate never turns.** The stack is placed unturned, as slice 2 places it; rotation stays unused.
4. **Fresh ground.** `DescentSitePlan.onChunk(ChunkPos pos, boolean isNew)` decides from each overworld chunk load inside the current candidate's footprint:
   - **`isNew`:** the chunk is added to the candidate's fresh set.
   - **Already in the fresh set:** no change; it was generated fresh in an earlier session.
   - **Not new, not in the fresh set:** the chunk existed before this candidate was planned. The candidate is dropped, its fresh set cleared, and candidate `i + 1` becomes current.
5. **The build.** `descent/DescentSitePlacement` subscribes to `ChunkEvent.Load` and is ticked from `WorldTickHandler` beside `HelionSitePlacement.tickPlacement`.
   - **When.** It builds once the current candidate's fresh set covers its whole footprint and every footprint chunk is loaded.
   - **The check.** Before building, it rejects the candidate (moving on to `i + 1` and logging the reason, as Helion does) if any of these holds:
     - a footprint corner's biome fails `LandmarkBiomeRules.isToleratedLandmarkFootprintBiome`;
     - the ground is too shallow (Ruling 2);
     - the shaft's column has a fluid at the surface;
     - `ReactorSitePlacement.crowded` names the hatch's spot;
     - a built Helion hall is within 64 blocks;
     - any structure piece's box comes within 8 blocks of the stack's box.
   - **The build itself.** `DescentPlacer.place`, then `DescentShaft.build`. Then it records the built boxes and marks the plan done, and logs the site.
   - **Helion's side.** `HelionSitePlacement.unsuitable` gains one check: `near descent`, within 64 blocks of the current candidate's or the built descent's box.
6. **The state.** `data/DescentSiteState`, overworld `SavedData` named `frozendawn_descent_site`. It holds:
   - the ring origin;
   - the current candidate index;
   - its fresh chunk set;
   - whether the world's descent is built;
   - the list of descent boxes: the stack's pieces and the shaft, world-generated or dev-placed.

   It is loaded and saved as every other `SavedData` here. An absent file means a world that has not planned one yet.
7. **Known space.** `descent/DescentSites.contains(ServerLevel level, BlockPos pos)` is true inside any recorded box. Three systems read it:
   - **The room system.** A `RoomAtmosphere` scan whose origin is inside a descent box returns at once as open ground, so neither "SEAL UNVERIFIED: room exceeds scan limit" nor "Room seal verified" ever shows there. This closes slice 2's held note.
   - **Spawns.** A natural, chunk-generation, patrol or event spawn is refused inside a descent box. Spawn eggs, spawners, commands and breeding are not.
     - The vanilla hook is `MobSpawnEvent.PositionCheck`.
     - The build lists every mod spawner under `world/` in the checkpoint and routes any that bypass that event through `DescentSites.contains`.
   - **The cold.** `ChunkCatchUpManager`'s transforms and `BlockFreezer` skip every position inside a descent box, so the house and chambers stay as the templates left them.
8. **The dev commands.** Beside slice 2's `/fd descent place` and `goto`, in development builds only:
   - `place` now also records its boxes, so a dev-placed stack is known space too.
   - `/fd descent where` prints the current candidate's index, centre and fresh count out of its footprint, or the built site's hatch.
   - `/fd descent here` runs the full world-generation build at the caller's column, skipping the checks, and records it as the world's descent. It refuses if the world already has one.

## Review Focus

1. **An old save cut open.** A candidate that lands on explored chunks must move on, never build over them. Task 2's unit tests drive `onChunk` through each case. Task 3's GameTest loads an old chunk into a candidate and checks it moves on.
2. **Water or lava getting in.** An aquifer or lava lake beside the box must stay outside. Task 3's GameTest places the stack and shaft inside a block of water, ticks, and finds no fluid in any piece or the shaft.
3. **Something in the dark.** A mob spawning in chamber zero breaks CH-32. Task 4's GameTest asks for a natural spawn at every piece's floor and is refused each time; a spawn egg still works.
4. **The cold in the house.** A phase transform changing a template block breaks 6f. Task 4's GameTest runs the catch-up and the freezer over a placed stack and finds every block as placed.
5. **Two descents, or one inside a Helion hall.** Task 3's GameTest asks for a second build and gets none. Task 3 also checks that each placement refuses a spot beside the other.

---

### Task 0: Mockups

- [ ] **Step 1: Draw** at 16 pixels per block, Minecraft style, nothing smoothed, from the template generator as slice 2 did:
  - the hatch and collar on snow-covered ground, from above and from eye height;
  - a section of the shaft from the surface into the site, with a cave crossing it;
  - the site's room with the ceiling hole and ladder in place.
- [ ] **Step 2: Show the owner** and record their rulings in this plan's Status. Nothing below starts before they approve.

### Task 1: The hatch and shaft

**Files:**
- Modify: `tools/generate_descent_templates.py` (the site's ceiling hole and ladder), `src/main/resources/data/frozendawn/structure/descent/site.nbt` (regenerated)
- Modify: `src/main/java/com/frozendawn/descent/DescentLayout.java` (`SHAFT`)
- Create: `src/main/java/com/frozendawn/descent/DescentShaft.java`
- Test: `src/test/java/com/frozendawn/descent/DescentLayoutTest.java`, `src/gameTest/java/com/frozendawn/descent/DescentShaftGameTest.java`

**Interfaces:**
- Produces:
  - `DescentLayout.SHAFT: BlockPos`, local to the site's minimum corner;
  - `DescentLayout.box(BlockPos top): BoundingBox`, the whole stack's box;
  - `DescentShaft.build(ServerLevel level, BlockPos top): BoundingBox`, returning the shaft's box from the site's ceiling to the collar.

- [ ] **Step 1: Write the failing tests.**
  - `theShaftHoleOpensIntoTheSiteRoom` (unit): `SHAFT` lies in the site's ceiling layer, over an air cell of the room, not over the stair line or the desk.
  - `theShaftReachesTheSurface` (GameTest): on ground 30 blocks above the site's ceiling, `build` leaves:
    - a closed iron trapdoor at the ground with a ladder under it;
    - a ladder in every cell down to the site's floor;
    - concrete walls on all four sides of the column;
    - a 3 by 3 concrete collar flush with the ground.
  - `theShaftWallsACave` (GameTest): with an air pocket across the column, the walls stand through it.
- [ ] **Step 2: Run** `./gradlew test --tests '*DescentLayoutTest*'` and `./gradlew gameTestQuick -PfdTests=theShaft`. Expect them to fail.
- [ ] **Step 3: Implement.** Put the hole and ladder in the site's layout table and regenerate. Then add `SHAFT`, `box` and `DescentShaft.build`. `python3 tools/generate_descent_templates.py --check` passes.
- [ ] **Step 4: Run** the same commands and expect them to pass.
- [ ] **Step 5: Commit** `feat: give the descent a hatch and shaft to the surface`.

### Task 2: The plan

**Files:**
- Create: `src/main/java/com/frozendawn/descent/DescentSitePlan.java`
- Test: `src/test/java/com/frozendawn/descent/DescentSitePlanTest.java`

**Interfaces:**
- Consumes: `DescentLayout.box`, `DescentLayout.SHAFT`.
- Produces:
  - `DescentSitePlan.candidate(long seed, BlockPos origin, int i, int minBuildHeight): BlockPos`, the site's minimum corner (`top`) for candidate `i`;
  - `DescentSitePlan.footprint(BlockPos top): Set<ChunkPos>`;
  - `DescentSitePlan.onChunk(Progress p, ChunkPos pos, boolean isNew): Progress`;
  - `record Progress(int index, Set<ChunkPos> fresh)`;
  - `DescentSitePlan.ready(Progress p, BlockPos top): boolean`, true when `fresh` covers the footprint.

- [ ] **Step 1: Write the failing tests.**
  - `candidatesLieOnTheRing`: for 200 seeds and `i` from 0 to 9, each candidate's centre is 1,000 to 2,000 blocks from the origin.
  - `candidatesAreDeterministic`: the same inputs give the same candidate, and consecutive candidates differ.
  - `theStackSitsAboveBedrock`: chamber zero's floor layer is at `minBuildHeight + 6`.
  - `aNewChunkCountsAsFresh`, `aFreshChunkReloadedStaysFresh` and `anOldChunkMovesTheCandidateOn`: the three cases of Ruling 4. The last checks the index rises by one and the fresh set empties.
  - `aChunkOutsideTheFootprintChangesNothing`.
  - `readyOnlyWhenEveryFootprintChunkIsFresh`.
- [ ] **Step 2: Run** `./gradlew test --tests '*DescentSitePlanTest*'` and expect it to fail.
- [ ] **Step 3: Implement** `DescentSitePlan` as pure static methods with no `Level` access.
- [ ] **Step 4: Run** it and expect it to pass.
- [ ] **Step 5: Commit** `feat: plan one descent per world on fresh ground`.

### Task 3: The state and the build

**Files:**
- Create: `src/main/java/com/frozendawn/data/DescentSiteState.java`, `src/main/java/com/frozendawn/descent/DescentSitePlacement.java`, `src/main/java/com/frozendawn/descent/DescentSites.java`
- Modify:
  - `src/main/java/com/frozendawn/event/WorldTickHandler.java` (one tick call);
  - `src/main/java/com/frozendawn/world/HelionSitePlacement.java` (the `near descent` check);
  - `src/main/java/com/frozendawn/command/FrozenDawnDebugCommand.java` (`place` records; `where`, `here`).
- Test: `src/gameTest/java/com/frozendawn/descent/DescentSiteGameTest.java`

**Interfaces:**
- Consumes: Task 1 and Task 2's methods; `DescentPlacer.place`.
- Produces:
  - `DescentSiteState.get(MinecraftServer)`, with `progress()`, `built()`, `boxes(): List<BoundingBox>` and `record(List<BoundingBox>)`;
  - `DescentSites.contains(ServerLevel, BlockPos): boolean`, overworld only, false elsewhere;
  - `DescentSitePlacement.tickPlacement(ServerLevel)`.

- [ ] **Step 1: Write the failing GameTests.** Each arms its own state and loads the chunks it needs, as AGENTS.md requires.
  - `aFreshCandidateIsBuiltOnce`: with every footprint chunk new, the tick builds the stack and shaft and records the boxes. A second tick and a `/fd descent here` build nothing more.
  - `anExploredCandidateMovesOn`: a footprint chunk loaded as not new advances the index, and nothing is built there.
  - `theDescentKeepsWaterOut`: placed inside water, after 40 ticks no piece or shaft cell holds a fluid.
  - `theDescentAndHelionKeepApart`: a built Helion hall within 64 blocks makes the descent refuse the candidate, and a planned descent makes `HelionSitePlacement.unsuitable` return `near descent`.
  - `theStateSurvivesASave`: the progress, built flag and boxes round-trip through the `SavedData` tag.
- [ ] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=aFreshCandidate,anExplored,theDescentKeeps,theDescentAndHelion,theStateSurvives` and expect them to fail.
- [ ] **Step 3: Implement** Rulings 5, 6 and 8.
- [ ] **Step 4: Run** them and expect them to pass, with slice 2's `-PfdTests=Descent` tests unchanged.
- [ ] **Step 5: Commit** `feat: build the world's descent on fresh ground`.

### Task 4: Known space

**Files:**
- Modify: `src/main/java/com/frozendawn/world/RoomAtmosphere.java`, `src/main/java/com/frozendawn/world/ChunkCatchUpManager.java`, `src/main/java/com/frozendawn/world/BlockFreezer.java`, one new spawn listener in `descent/DescentSites.java`, and any mod spawner the audit in Step 3 finds bypassing the vanilla event.
- Test: `src/gameTest/java/com/frozendawn/descent/DescentKnownSpaceGameTest.java`

**Interfaces:**
- Consumes: `DescentSites.contains`.

- [ ] **Step 1: Write the failing GameTests.**
  - `theDescentShowsNoSealNotice`: a room scan from the site, the house and chamber zero returns open ground and queues no seal notice for a player standing there.
  - `nothingSpawnsInTheDescent`: a natural spawn check for a zombie on each piece's floor is refused, and a spawn egg used there still spawns one.
  - `theColdLeavesTheDescentAlone`: after the chunk catch-up runs at the last phase and `BlockFreezer.tickRegion` runs over the box, every block equals the template's.
- [ ] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=theDescentShows,nothingSpawns,theColdLeaves` and expect them to fail.
- [ ] **Step 3: Implement** Ruling 7. Audit every spawner under `world/`; route any that skips `MobSpawnEvent.PositionCheck` through `DescentSites.contains`, and list them all in the checkpoint.
- [ ] **Step 4: Run** them and expect them to pass, with the existing room, airlock, catch-up and freezer GameTests unchanged.
- [ ] **Step 5: Commit** `feat: keep the room system, spawns and the cold out of the descent`.

### Task 5: Playtest, gates and handback

- [ ] **Step 1: Write the prep script.** Extend `tools/prepare_the_descent_playtest.py` with `--save worldgen`, writing "Descent Worldgen Check":
  - a fresh world from a fixed seed, in Survival;
  - advancement popups off except the descent's, and difficulty preselected, as AGENTS.md requires;
  - chat buttons for `/fd descent where` and a teleport to its hatch.

  The descent is not placed by the script; the world builds it when the owner arrives.
- [ ] **Step 2: Run both gates,** `./gradlew architectVerify` and then `./gradlew architectMonkey`, in the background.
- [ ] **Step 3: Launch** `./gradlew runClientLab -PfdLabWorld='Descent Worldgen Check' --console=plain` in the background. The owner:
  - goes to the hatch and climbs down;
  - walks the whole descent in Survival, including the crawl (slice 2's open human check);
  - and says whether it reads as found, not placed.
- [ ] **Step 4: Fix** what the pass finds, each with a failing test first.
- [ ] **Step 5: Branch review.** Dispatch the Opus review, see **Branch**. Fix real findings, each with a failing test first.
- [ ] **Step 6: Hand back.**
  - Update the roadmap's branch 9 line and the checkpoint, including the spawner audit.
  - Commit, run both gates on the final head, and offer the PR.
  - Slice 4's plan, the founder's Echo, is written next, in the planning worktree.
