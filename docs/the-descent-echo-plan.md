# The Descent, Slice 4: The Founder's Echo Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task, inline. The owner avoids subagents, except the one branch review at the end. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Among the Heart's Echoes, give the oldest and deepest one the founder's silhouette (CH-42). The founder is the woman in the descent's 1816 portrait. This is the last slice of the descent and the last branch of the payoff roadmap.

**Architecture:**
- **Client only.** The Echo is already a client-only `ShadowFigureEntity`, spawned from `HeartEchoStatePayload`, which carries the node index. The client picks the founder's shape from that index.
- **Nothing else changes.** No new payload, no saved state, no sound, no text. The server's Echo logic (`HeartEchoManager`) is untouched.
- **The shape** is a new model layer drawn by the existing `ShadowFigureRenderer`, with the Echo's colours and its aperture.

**Tech Stack:** Java 21, NeoForge 1.21.1, JUnit in `src/test`, GameTests in `src/gameTest`.

**Spec:** [payoff-roadmap.md](payoff-roadmap.md), branch 9; [the-descent-plan.md](the-descent-plan.md), slice 4. Notion: the payoff branch spec, section 6f, "At the Heart". Canon: CH-42, with CH-14, CH-28, CH-32 and CH-45. The canon's design truth stays on Notion; this plan only says what is built.

**Status:** approved by the owner as written, 2026-12-12, Rulings 1 to 6 included. On 2026-12-13 the owner added Task 3, the Helion hall fix from slice 3's deferred minors, and left the descent pointer out of this slice. On 2026-12-15 the owner approved Task 0's mockup, outline B, and kept Ruling 4 ("B, keep 40 ticks"). Ruling 3 now lists B's boxes. Built 2026-12-15; see the checkpoint's slice 4 section.

**Branch:** `feat/the-descent-echo` in `/Volumes/SSD/Work/frozen-dawn-the-descent-echo`, cut from `feat/maeve-director` once this plan has merged. The build session starts in that worktree and works there. PR into `feat/maeve-director`. The branch review runs on Opus, because the branch merges into a long-lived branch.

## Found while planning

- **There are three Echo nodes.** The Heart has five nodes. The first two open by cognitive load, and the last three (indexes 2, 3 and 4) open only after an Echo is acknowledged (`HeartLattice.requiresEcho`). Node index 4 is the last and deepest; its memory is node 5, "MEMORY OF YOU".
- **An Echo is a darkened player model** (`ShadowFigureRenderer`): teal-black, 8% taller than a player, with a cyan slit for eyes. Every Echo has the same shape today.
- **The spec's optional ochre Echo is ruled out.** Section 6f offers a shapeless ochre Echo below hers, but CH-45 (signed off later) says "No Echo at the Heart pairs with chamber zero". This plan builds only hers.
- **The portrait sets her outline.** `tools/generate_descent_assets.py` draws her with a bonnet whose brim frames the face, a shawl over the shoulders with its ends crossed at the front, and a dark dress to the floor.
- **Nothing in game points to the descent.** Slice 3's pass noted that "a pointer is for slice 4 or the parked tracker plan". The owner left it out of slice 4 (2026-12-13); it is its own piece, decided later.
- **A Helion hall can cut through the descent.** Slice 3's deferred minor: a hall the Uplink promised is built without the near-descent check, and the first hall's Terminus Vault runs 107 blocks east, past the 64-block clearance. The owner added the fix to this slice as Task 3.
- **The roadmap is out of date.** Row 9 still says slice 3 is "Not yet pushed"; it merged as PR 189 (e9259e4e). This plan's PR fixes the row.

## Global Constraints

- **No text** (CH-42). No name, date, tooltip, subtitle, chat line, toast or advancement. She is not named, dated or explained anywhere in game, code comments, commits or the PR.
- **She is an Echo first.** She has the same colours, the same aperture and the same gaze, acknowledge, scream and dismissal as every Echo, and she gives the same Cognitive Load relief and costs. Only her outline differs.
- **No presence** (CH-14, CH-32). Sanity hallucination shadows and watchers never take her shape. Nothing about her suggests a watcher, a light or "the other side".
- **Not the player** (CH-32). She never takes the player's skin, name or pose.
- **Rules for every branch.** Never edit MACS. Never open the Notion page "SEALED: Sequel Seed". Cite canon by ID. New Java names, keys and files use "descent", "founder" or "echo", never "continuity".

## Rulings

1. **Which Echo is hers.** Every Echo for the last node, index 4 (`HeartLattice.NODE_COUNT - 1`), wears her silhouette. Echoes for nodes 2 and 3 keep today's shape.
   - **"Oldest and deepest":** she stands at the archive's last and deepest node, before the memory of the player.
   - **Repeat spawns:** if her Echo screams or is dismissed, the next Echo for that node is hers again.
   - **Every world:** she appears whether or not the player has found the descent. The portrait is the cross-reference for those who have.
2. **The signal.** The pure check is `HeartEchoPolicy.isFounderNode(int nodeIndex): boolean`, true only for `NODE_COUNT - 1`.
   - `HeartEchoClient.spawnEcho` sets `ShadowFigureEntity.setFounder(boolean)` from the node index of each `ACTIVE` payload. It never caches the value between spawns.
   - `ShadowFigureEntity` gains `DATA_IS_FOUNDER`, defined like `DATA_IS_ECHO`. `setFounder(true)` also sets `echo` and clears `watcher`. `setWatcher(true)` clears `founder`.
3. **Her shape.** It is a new layer, `client/model/FounderEchoModel`, registered as `frozendawn:founder_echo`. It has no legs or separate arms:
   - **Head:** a player-sized head with a bonnet. The brim is a box one pixel proud of the head on the front, sides and top.
   - **Shawl:** one box over the torso and both arms, two pixels wider than the torso on each side.
   - **Skirt:** three stacked boxes from the waist to the ground, each wider than the one above, the widest 12 pixels across.
   - **Size:** the same overall height as today's Echo, after its 1.08 stretch, so the gaze target (1.45 blocks) and the hit ray (1.0 block) still fall on her.
   - **Drawn like an Echo:** the same body colour, the same emissive cyan aperture at the same face height, and the same blink.
   - **Outline B, approved in Task 0.** In player-model pixels (head top at y -8, feet at y 24, front at -z):
     - head (-4, -8, -4) to (4, 0, 4);
     - bonnet crown (-5, -9, -3) to (5, -8, 5); its front ring, top (-6, -9, -6) to (6, -8, -5) and sides (-6, -8, -6) to (-4, -1, -5) and (4, -8, -6) to (6, -1, -5); bonnet sides (-5, -8, -5) to (-4, -1, 5) and (4, -8, -5) to (5, -1, 5); bonnet back (-4, -8, 4) to (4, -1, 5);
     - shawl over the shoulders (-5, 0, -3) to (5, 3, 3), over the arms (-6, 3, -3) to (6, 10, 3), and its crossed ends (-2, 10, -4) to (2, 12, -3);
     - skirt (-4, 9, -3) to (4, 14, 3), (-5, 14, -3.5) to (5, 19, 3.5), and the hem (-6, 19, -4) to (6, 24, 4).
   - **As dense as an Echo.** Each box has a twin grown by 0.25, as the player layer has its outer layer, so she is as opaque as today's Echo. Her height is 33.5 pixels against today's 32.75.
   - Only her front is ever seen: the renderer turns every Echo to face the camera.
4. **Oldest: she surfaces slowly.** Her fade-in takes 40 ticks against 20 for other Echoes (`HeartEchoPolicy.FOUNDER_FADE_IN_TICKS = 40`). Her patience (160 ticks) is unchanged, so the player has less time to look at her before she screams. If the owner prefers equal timing in Task 0, this ruling is dropped.
5. **No sound of her own.** She uses the Echo's existing appear, acknowledge, scream and break sounds. The descent's melody is not played at the Heart: CH-46 keeps it to the instruments and chamber zero.
6. **Multiplayer.** Echoes are private to each player, as today. Each player who reaches node 5 sees her for themselves.

## Review Focus

1. **Her shape on the wrong figure.** A sanity hallucination, a watcher or a node 2 or 3 Echo must never wear her outline. Task 1's tests pin `isFounderNode` and the flag rules in Ruling 2.
2. **A stale flag.** After node 4's Echo, a later node 2 Echo (a reset Heart, or another world in the same client session) must be plain again. Task 1's test drives `ACTIVE` payloads for node 4 and then node 2 through the client's spawn choice and checks the second is plain.
3. **A shape that cannot be gazed at.** The gaze and hit checks use fixed heights. If her bonnet or skirt changes the figure's height, the gaze misses. Task 2's test builds the layer and checks its height matches today's Echo within one pixel.
4. **The fade cutting into patience.** With a 40-tick fade, the player sees a faint figure for longer. Task 1's test checks her alpha reaches full at tick 40 and that her patience stays 160 ticks.
5. **Text slipping in.** Task 4's pass checks for no name, subtitle or tooltip, and a grep of the diff finds no "founder" in any lang file.

---

### Task 0: Mockup

- [x] **Step 1: Draw** at 16 pixels per block, Minecraft style, nothing smoothed:
  - her Echo from the front, side and back, beside today's Echo at the same scale;
  - both standing in the Heart's chamber at node 5, at the distance an Echo appears (7 to 13 blocks);
  - the 1816 portrait beside her, for the outline.
- [x] **Step 2: Show the fade.** Two strips of five frames each: hers over 40 ticks and a plain Echo's over 20.
- [x] **Step 3: Record** the owner's rulings in this plan's Status: the outline and Ruling 4. Nothing below starts before they approve.

### Task 1: The choice

**Files:**
- Modify: `src/main/java/com/frozendawn/homo/HeartEchoPolicy.java`, `src/main/java/com/frozendawn/entity/ShadowFigureEntity.java`, `src/main/java/com/frozendawn/client/HeartEchoClient.java`
- Test: `src/test/java/com/frozendawn/homo/HeartEchoPolicyTest.java`, `src/test/java/com/frozendawn/client/FounderEchoChoiceTest.java` (same package as `HeartEchoClient`), `src/gameTest/java/com/frozendawn/descent/FounderEchoGameTest.java` (the entity needs a level)

**Interfaces:**
- Produces: `HeartEchoPolicy.isFounderNode(int): boolean`; `HeartEchoPolicy.FOUNDER_FADE_IN_TICKS = 40`; `HeartEchoPolicy.fadeIn(float age, boolean founder): float` (0 to 1, used by `ShadowFigureEntity.computeAlpha`); `ShadowFigureEntity.isFounder()` and `setFounder(boolean)`; `HeartEchoClient.founderFor(HeartEchoStatePayload): boolean`, package-private for the test.

- [x] **Step 1: Write the failing tests.**
  - `onlyTheLastNodeIsTheFounders`: `isFounderNode(4)` is true; 0, 1, 2, 3, −1 and 5 are false.
  - `herFadeTakesForty`: `fadeIn(20, true)` is 0.5 and `fadeIn(40, true)` is 1.0; `fadeIn(20, false)` is 1.0.
  - `patienceIsUnchanged`: `PATIENCE_TICKS` is still 160.
  - `eachSpawnChoosesAfresh`: `founderFor` gives true for an `ACTIVE` payload with node 4, then false for node 2.
  - GameTest `aWatcherIsNeverTheFounder`, on a `ShadowFigureEntity` created but not added to the level: setting founder and then watcher leaves `isFounder()` false. Setting watcher and then founder leaves `isWatcher()` false.
- [x] **Step 2: Run** `./gradlew test --tests '*HeartEchoPolicyTest*' --tests '*FounderEchoChoiceTest*'` and `./gradlew gameTestQuick -PfdTests=aWatcherIsNeverTheFounder`, and expect them to fail.
- [x] **Step 3: Implement** Rulings 1, 2 and 4.
- [x] **Step 4: Run** them and expect them to pass, with the rest of `HeartEchoPolicyTest` unchanged.
- [x] **Step 5: Commit** `feat: choose the founder's echo at the last node`.

### Task 2: Her shape

**Files:**
- Create: `src/main/java/com/frozendawn/client/model/FounderEchoModel.java`
- Modify: `src/main/java/com/frozendawn/client/renderer/ShadowFigureRenderer.java`, `ClientEvents` (layer registration)
- Test: `src/test/java/com/frozendawn/descent/FounderEchoModelTest.java`

**Interfaces:**
- Consumes: `ShadowFigureEntity.isFounder()`.
- Produces: `FounderEchoModel.LAYER`, `FounderEchoModel.createLayer(): LayerDefinition`, `FounderEchoModel.heightPixels(): int`.

- [x] **Step 1: Write the failing test.**
  - `herHeightMatchesAnEcho`: `heightPixels()` is 32, a player model's height before the renderer's 1.08 stretch, within one pixel.
  - `sheHasNoLegs`: the layer has no `left_leg` or `right_leg` part.
- [x] **Step 2: Run** `./gradlew test --tests '*FounderEchoModelTest*'` and expect it to fail.
- [x] **Step 3: Implement** Ruling 3 to the approved mockup. The renderer draws her layer in place of the player model when `isFounder()`, with the same colour, aperture and blink code.
- [x] **Step 4: Run** it and expect it to pass.
- [x] **Step 5: Commit** `feat: draw the founder's echo`.

### Task 3: Keep Helion halls clear of the descent

Two holes, both from slice 3's deferred minors:
- In `HelionSitePlacement.tickPlacement`, the fallback for a hall the Uplink promised builds on any ground deep enough, with no near-descent check.
- The first hall built also claims the Terminus Vault, whose shell runs `TerminusVaultBuilder.REACH` (107) blocks east of the hall. The 64-block clearance (`LANDMARK_CLEARANCE`) checks only the hall, and `DescentSitePlacement.unsuitable` checks built halls but never the vault. So a hall 70 to 150 blocks west of the descent, in either order of building, can put the vault through it.

The rules:
- **One check.** `HelionSitePlacement.clearOfDescent(ServerLevel, int x, int z): boolean` is false when `DescentSitePlacement.nearDescent(level, x, z, LANDMARK_CLEARANCE)`. While `HelionSiteState.vault()` is null, it is also false when any point of the vault's run, x to x + `REACH` every 16 blocks at z, is within `LANDMARK_CLEARANCE` of the descent.
- **Every Helion path uses it.** `unsuitable` returns "near descent" when it fails. The promised fallback moves into `HelionSitePlacement.promisedHall(ServerLevel, int x, int z): @Nullable BlockPos`, which gives a hall only when the ground is deep enough and `clearOfDescent` holds. Otherwise the candidate is rejected and logged as today.
- **The Uplink promises no such site.** `UplinkRewards.helionReveal` skips a seed candidate that fails `clearOfDescent`. A promise made before the descent was planned may still go unkept; the descent wins.
- **The descent keeps clear of a built vault.** Once a vault exists, `DescentSitePlacement.unsuitable` returns "near terminus vault" when the stack's box is within `HELION_CLEARANCE` of the vault's run (the vault's hall x to x + `REACH`, at its z). The check sits right after the Helion hall check.

**Files:**
- Modify: `src/main/java/com/frozendawn/world/HelionSitePlacement.java`, `src/main/java/com/frozendawn/uplink/UplinkRewards.java`, `src/main/java/com/frozendawn/descent/DescentSitePlacement.java`
- Test: `src/gameTest/java/com/frozendawn/descent/HelionDescentClearanceGameTest.java`

**Interfaces:**
- Produces: `HelionSitePlacement.clearOfDescent(ServerLevel, int, int): boolean`; `HelionSitePlacement.promisedHall(ServerLevel, int, int): @Nullable BlockPos`.

- [x] **Step 1: Write the failing GameTests.** Each arms the world's `DescentSiteState` and `HelionSiteState` (`setVaultForTest`) and restores them after, as `DescentSiteGameTest`'s save test does.
  - `aPromisedHallKeepsClearOfTheDescent`: with a built descent recorded, `promisedHall` for a deep column 40 blocks from its box is null; for one 300 blocks away it is not.
  - `theFirstHallKeepsItsVaultClearOfTheDescent`: with a descent box 100 blocks east of a column at the same z, `clearOfDescent` is false while no vault exists and true once a vault is set elsewhere.
  - `theUplinkPromisesNoHallNearTheDescent`: take the seed candidate nearest a console (`siteChunk`), record a descent 40 blocks from it, call `helionReveal`; that candidate's chunk is not promised.
  - `aDescentKeepsClearOfTheTerminusVault`: with a vault at a hall, `DescentSitePlacement.unsuitable` for a stack whose box starts 90 blocks east of the hall returns "near terminus vault"; for one 250 blocks east it returns anything else.
- [x] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=aPromisedHallKeepsClear,theFirstHallKeepsItsVault,theUplinkPromisesNoHall,aDescentKeepsClearOfTheTerminusVault` and expect all four to fail.
- [x] **Step 3: Implement** the rules above.
- [x] **Step 4: Run** them and expect them to pass, with `DescentSiteGameTest` and the Helion and Uplink GameTests unchanged (`-PfdTests=Descent,Helion,Uplink`).
- [x] **Step 5: Commit** `fix: keep helion halls and the terminus vault clear of the descent`.

### Task 4: Playtest, gates and handback

- [x] **Step 1: Add** a `--save echo` mode to `tools/prepare_the_descent_playtest.py`, writing the save "Founder Echo Check". It builds the Heart lab as `prepare_heart_memory_node_playtest.py` does, with its helpers imported and not copied:
  - nodes 0 to 3 broken, so the next Echo is hers;
  - a button to set Cognitive Load to 60;
  - a button to break node 4 and reset it;
  - the portrait hung at the spawn.

  Advancement popups are off and difficulty is preselected, as AGENTS.md requires. It never overwrites a save.
- [x] **Step 2: Run both gates,** `./gradlew architectVerify` and then `./gradlew architectMonkey`, in the background.
- [x] **Step 3: Launch** `./gradlew runClientLab -PfdLabWorld='Founder Echo Check' --console=plain` in the background. Record the owner's unprompted account first. The owner checks:
  - her outline against the portrait;
  - her slow fade;
  - gazing at her and striking her;
  - that a node 2 Echo is plain;
  - that she has no text anywhere.
- [x] **Step 4: Fix** what the pass finds, each with a failing test first.
- [x] **Step 5: Branch review.** Dispatch the Opus review, see **Branch**. Fix real findings, each with a failing test first.
- [x] **Step 6: Hand back.**
  - Add a slice 4 section to [the-descent-checkpoint.md](the-descent-checkpoint.md), striking the Helion minor from slice 3's deferred list as fixed by Task 3.
  - In [payoff-roadmap.md](payoff-roadmap.md), mark row 9 built, with slice 3 as PR 189 (e9259e4e) and slice 4's own result.
  - Commit, run both gates on the final head, and offer the PR.
