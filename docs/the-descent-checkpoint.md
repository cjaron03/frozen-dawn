# The descent checkpoint

## Slice 1, the pieces: 2026-11-23

Owning worktree `/Volumes/SSD/Work/frozen-dawn-the-descent`, branch `feat/the-descent`, cut from `feat/maeve-director` at c4b155c0. Merged into `feat/maeve-director` as PR 185 (46d56c02).

Built, creative tab and `/give` only, with no recipe, loot table or world generation:
- `descent/DescentEra`: the house and the eight eras, top to bottom, each with its standing count, clip and clip length.
- Ten sounds under `sounds/block/descent/` and `sounds/ambient/descent/`, volume 0.6, heard to 8 blocks. Provenance in `tools/audio_sources/descent/SOURCES.md`.
- Nine instruments (`DescentInstrumentBlock`), each playing its clip once and then silent for the clip's length.
- Nine marks (`DescentMarkBlock`), each with a bar 10 px wide.
- Eleven painting variants (`painting_variant/descent/`), none placeable in survival. Art provenance in `tools/art_sources/descent/SOURCES.md`.
- `/fd descent play <clip|icicle>`, development builds only.

Verification:
- Unit tests: `DescentEraTest` and `DescentPaintingTest`.
- GameTests in `DescentGameTest`: `anInstrumentPlaysOnce`, `aReplacedInstrumentWaitsForItsClip`, `instrumentsAreNotNoteBlocks` and `everyDescentPaintingLoads`.
- Gates on the pre-review head (8286094b): `architectVerify` ran 1427 tests and `architectMonkey` 1927, both passing. Both were run again on the final head before the PR.

Owner's visual pass in "Descent Pieces Check", prepared with `python3 tools/prepare_the_descent_playtest.py --source <closed level.dat>`. The save is in this worktree's `run-lab/saves` and is git-ignored. The owner's account: "i like it!"

The Opus branch review found one Important issue: breaking and replacing a playing instrument stacked the melody. It is fixed, with a failing GameTest first.

Deferred minors, worth doing before slice 2 places templates:
- An instrument saved as `playing=true` with no scheduled tick stays silent.
- No rotate or mirror overrides.
- The cooldown has zero tick margin.
- The painting test reads only the mod's own tag files.
- A playtest comment contradicts its chat labels.

For the owner's CH-10 check on their art:
- The Glacial Maximum wall's tenth standing figure is bent or rising.
- The Four Kiloyear lyres read close to a "Y" when zoomed.
- The chamber zero scratches read close to "k" and "V".

Not in slice 1: the chambers, the archivist, the 2077 slot, chamber zero's ambience and `To You, 200,000 Years Ago` (slice 2); world generation (slice 3); the founder's Echo (slice 4). The generator `thoughts/melody/synth.py` is only in the owner's project files.

## Slice 2, the chambers: 2026-11-25

Owning worktree `/Volumes/SSD/Work/frozen-dawn-the-descent-chambers`, branch `feat/the-descent-chambers`, cut from `feat/maeve-director` at 844a2290. Not merged.

Task 0:
- Of slice 1's three CH-10 flags, the owner ruled on one: the Glacial Maximum wall's tenth figure is repainted standing, from an approved mockup. The 4.2-kiloyear lyres and the chamber zero scratches stay as drawn.
- The owner approved the chamber mockups (stack, cutaways, sections, plans), the crawl's three blocks of air per step (Minecraft cannot walk down a step with less), and the figure, Panel and drip as drawn. The mockups are drawn from the template generator itself.

Built, by dev command only, with no world generation:
- `tools/generate_descent_templates.py` writes the twelve templates under `structure/descent/`; `--check` fails on a stale one, and `--layout` prints `DescentLayout`'s table. Each joint is one stair line: the exit is the hole in a piece's floor, the next entry directly under it. Pieces alternate a half turn, so the stack switches back; it is 96 blocks deep.
- `descent/DescentLayout` and `descent/DescentPlacer`; `/fd descent place` and `/fd descent goto <piece>`, development builds only.
- `descent_seated_figure` (Frozen Figure), `descent_slot` (Panel) with its block entity and renderer, and `descent_drip` with its block entity; their models and textures come from `tools/generate_descent_assets.py`. None drops anything; the drip has no item.
- `to_you_200000_years_ago`: hidden, goal frame, toast, no chat.
- Slice 1's minors: instruments rotate and mirror, recover from a stuck `playing=true`, and wait one tick past their clip. The playtest comment is corrected. The painting test's own-tags reach is left as it was.
- Choices made in the build: each era's mark is set in the north wall beside the landing, with the 1816 portrait on the same wall; the Panel's line is lit as a screen is, so it reads in the unlit site.

Verification:
- Unit tests: `DescentLayoutTest`, `DescentSlotTest`, and `DescentEraTest` now also pins the drip's clip length.
- GameTests: `DescentTemplateGameTest` (`everyTemplateLoads`, `noTemplateCarriesText`, `chamberZeroIsNobodys`), `DescentPlacementGameTest` (`eachChamberHoldsItsOwnEra`, `theRouteIsOpen`, `noInstrumentStartsPlaying`, `aPlacedSlotShowsTheLine`), `DescentDripGameTest` (`theDripPlaysOnlyForAListener`, `enteringChamberZeroGrantsTheAdvancement`, `theDeathNeverGrantsIt`), and in `DescentGameTest` `aStuckInstrumentRecovers` and `aRotatedInstrumentKeepsItsFacing`.
- Gates on 0aa26b96: `architectVerify` ran 1440 tests and `architectMonkey` 1940, both passing. They run again on the final head.

The Opus branch review found two Important issues, each fixed with a failing GameTest first:
- The 1816 portrait shared a block with the sampler's corner, so one painting fell off at its first wall check. The portrait moved one block west, and the generator now refuses paintings that share a block (`everyPaintingStaysHung`).
- The crawl's last step left one block of headroom outside every piece, open to whatever terrain lies there. The crawl's box is one column longer (`theStackIsSealed`).

Its two tests that could not fail are strengthened: `theDeathNeverGrantsIt` now fires the payoff for real, and `aStaleSlotShowsTheLineAgain` pins the slot's resync. The lab save's re-added advancement gets a tab background.

Deferred minors:
- `goto` keeps the last stack placed across a world switch, in a static field.
- `place` checks neither the build height nor whether entity sections have loaded.
- A drip set anywhere grants the advancement: only the dev command places one until slice 3.

Held for the world-gen slice (owner, 2026-11-27): the placed stack is one sealed space past `RoomAtmosphere`'s 12,000-cell scan, so its "SEAL UNVERIFIED: room exceeds scan limit" and "Room seal verified" notices show inside the descent, in turn as it rescans. World-gen gives each descent a known box for the room system to skip.

Owner's visual pass: "Descent Chambers Check", prepared with `python3 tools/prepare_the_descent_playtest.py --source <closed level.dat> --save chambers`, ordinary terrain from a fixed seed. Its own pack keeps only the descent's advancement and turns chat announcements on. The save is in this worktree's `run-lab/saves` and is git-ignored.

The pass, 2026-11-27 to 2026-12-11. The owner's first account: "i like it, but i think the final descent should require crawling, and the sound in the chamber should be louder." Changed from it:
- The chat buttons ran `/fd debug descent ...`, which does not exist: `/fd` is already `/frozendawn debug`. They run `/fd descent ...` now, and come back on every launch.
- The crawl is a belly crawl, from an approved mockup: the glacial stair comes down to a mouth, then a passage one block high, with a one-block drop every third block, runs to chamber zero's stair. Its floor, `descent_crawl_floor` (stone to look at, no item, drops nothing), holds a player on their belly through `DescentCrawl`, on both sides; off it the game stands them up where they fit. Tests: `theCrawlFloorHoldsAPlayerOnTheirBelly`, `theCrawlMakesAPlayerCrawl`.
- Chamber zero's drip plays at volume 1.0, up from 0.6, the most a sound event allows; the clip is unchanged. The owner heard it: "Loud enough".

Owner's verdict on the replay: "nice". Pass complete.

A second Opus review, of the changes since the first (c46f259a..096de30e), found nothing Important. It walked the crawl's cells: the hold starts two cells before the passage, holds through each drop, and lets go over chamber zero's stair, where the player stands. Fixed from its minors:
- Pickaxes dug the crawl floor at bare-hand speed, which gave it away: it is in `mineable/pickaxe` now (`theCrawlFloorDigsLikeStone`, red first).
- `theCrawlMakesAPlayerCrawl` now also checks the floor of every cell leading into the passage, so a crawl without its mouth floor fails.

Deferred minors:
- `DescentCrawl` clears any forced crawl pose off the floor, including one another mod set, and sets the pose every tick.
- It also holds a sleeping or riding player on the floor prone; a bed fits on the mouth.
- Its GameTest checks the forced pose, not the pose after a real tick.

Not checked by a human: walking the crawl in Survival. The pass ran in the Creative lab save.

Gates on a5edc232, the final code: `architectVerify` ran 1446 tests and `architectMonkey` 1946, both passing. Only this checkpoint changes after it.

Status 2026-12-11: done and committed locally, not pushed, no PR. Next, at the owner's word: push the branch and open a PR into `feat/maeve-director`; after the owner approves the merge, post both gate statuses on the head commit.

## Slice 3, world generation: 2026-12-12

Owning worktree `/Volumes/SSD/Work/frozen-dawn-the-descent-worldgen`, branch `feat/the-descent-worldgen`, cut from `feat/maeve-director` at 1137d76a. Not merged.

Task 0: the owner approved the mockups (the hatch from above and at eye height, the shaft through a cave, the site room with its ceiling hole and ladder). The hatch is a closed iron trapdoor that a Survival player breaks with a pickaxe. The descent goes on fresh ground only, on a ring 1,000 to 2,000 blocks from spawn.

Built:
- The way in, `descent/DescentShaft`: a ladder from the site's ceiling hole to the surface in a full 3 by 3 ring of light-gray concrete, walled through caves, under the iron trapdoor. After the pass its top two rings, the collar, are old broken stone (cracked stone bricks, cobblestone, mossy cobblestone, andesite), with the ground's snow left over the collar's south corners.
- The plan, `DescentSitePlan` and `DescentSitePlacement`, with `data/DescentSiteState` saved per world: seeded candidates on the ring; a candidate moves on when any footprint chunk was explored before it (an old save is never cut open), when the ground is unsuitable (Helion hall within 64 blocks, a biome the landmarks refuse, too shallow, fluid at the hatch, crowded, near a structure), or after the review when a player has spent five minutes in any footprint chunk. It waits while a player stands in the stack's box. Built once, with a player online; Helion sites refuse a spot near a planned or built descent.
- Known space, `DescentSites`: the descent's boxes refuse world spawns (natural, chunk generation, patrol, event, triggered; spawners, eggs, commands and breeding still work), a room scan inside them is open ground with no seal notice, and the cold (catch-up, freezer, structural stress), the vacuum's flame rule and a Resonant's concealed spawn leave them alone.
- The site room aged after the pass: concrete crumbled in patches to powder (only on full blocks) and tuff, gravel and cobblestone-slab rubble along the south and east walls, cobwebs in three ceiling corners, one dripstone tip; still no logos, posters, IDs or lights. This replaces slice 2's "bare light-gray concrete" for the site, by the owner's ruling recorded in the plan.
- Dev commands `/fd descent where` (the candidate or the hatch, with a go button) and `/fd descent here` (build at your column, refused once one exists).

Spawner audit (`world/`): every mod spawner makes its mob through `EntityType.create`, which fires `FinalizeSpawnEvent`, so one listener refuses them inside the descent and no spawner was edited. The exception the review found is `HollowSpawner`'s Resonant, created bare and finalized directly; `ResonantPhaseController.findConcealedSpawn` now skips the descent. `RemnantLureManager`'s sight dummy is made with `new` at a lure the player set, and is left alone. MACS and the Architect spawners are untouched.

Verification: unit tests in `DescentLayoutTest` and `DescentSitePlanTest`; GameTests `DescentShaftGameTest`, `DescentSiteGameTest`, `DescentKnownSpaceGameTest` and slice 2's suites, all passing.

Owner's visual pass, "Descent Worldgen Check" and "Descent Worldgen Check 2" (`python3 tools/prepare_the_descent_playtest.py --source <closed level.dat> --save worldgen`, survival, seed 77371337), both git-ignored in this worktree's `run-lab/saves`. Candidate 0 there is on a river and is rejected on arrival, as designed; the go button's `spreadplayers` range is now 16 so it lands beside water. The owner's account: "looks good. maybe the hatch should be like older etc? and what about snow buildup? and how will a player find this naturally?" From it, the older collar and room, from approved mockups (variant A); on the replay: "Looks right". Snow piles over the hatch like the ground round it (read from `SnowAccumulator`, not tested). Nothing points a player to the descent, as planned; a pointer is for slice 4 or the parked tracker plan.

The Opus branch review found four Important issues, each fixed with a failing GameTest first:
- Fresh ground a player had since built or dug on could be built over: `aLivedInCandidateMovesOn`.
- `HollowSpawner`'s Resonant could hide in the descent's walls: `noResonantHidesInTheDescent`.
- The vacuum stage put out the descent's candles and campfires: `theVacuumLeavesTheDescentsFlamesLit`.
- Chunk-generation spawn checks read the descent's saved state off the server thread: `theDescentIsReadOnlyOnTheServerThread`.

Deferred minors:
~~A Uplink-promised Helion hall skips the near-descent check, and the Terminus Vault reaches 107 blocks east of the first hall, so a hall 70 to 150 blocks west of a built descent could cut through the site. Rare, but it would break the site.~~ Fixed in slice 4, Task 3.
- `AcheroniteGrowth` may set crystals on the descent's packed or blue ice below -60 C (the temperature at Y -50 is unconfirmed).
- With leaves over a pond at the shaft column, the fluid check passes and the hatch is built on the pond bed.
- A tree trunk on the shaft column stays standing on the trapdoor.
- A shelter built over a broken hatch floods down the shaft and can show the seal notice from outside the box.

For the owner: in the vacuum stage the descent has no breathable air, like any open ground (it is never a room).

Gates on d33d004c, the final code: `architectVerify` ran 1460 tests and `architectMonkey` 1960, both passing. Only this checkpoint and the roadmap change after it.

Status 2026-12-12: done and committed locally, not pushed, no PR. Next, at the owner's word: push the branch and open a PR into `feat/maeve-director`; after the owner approves the merge, post both gate statuses on the head commit.

## Slice 4, the founder's Echo: 2026-12-15

Owning worktree `/Volumes/SSD/Work/frozen-dawn-the-descent-echo`, branch `feat/the-descent-echo`, cut from `feat/maeve-director` at bef29759. Not merged.

Task 0: the owner approved outline B from the mockups (a bonnet whose front ring stands 2 px proud at the sides, a 10 px shawl over the shoulders and 12 px over the arms, a three-tier skirt to a 12 px hem) and kept Ruling 4's 40-tick fade ("B, keep 40 ticks"). The mockups and their renderer are in the session notes, not the repo.

Built:
- The choice (Rulings 1, 2 and 4): `HeartEchoPolicy.isFounderNode` is true only for the last node (index 4). `HeartEchoClient.founderFor` reads it from each `ACTIVE` payload and never keeps it. `ShadowFigureEntity` has a synced founder flag: setting it makes the figure an Echo and clears the watcher; a watcher, or a figure that is no Echo (from the review), drops it. Her fade-in takes 40 ticks (`HeartEchoPolicy.fadeIn`); patience stays 160.
- Her shape (Ruling 3): `client/model/FounderEchoModel`, layer `frozendawn:founder_echo`, drawn by `ShadowFigureRenderer` in the player model's place with the Echo's colour, aperture, blink and head pitch. Each box has a twin grown by 0.25, as the player layer has its outer layer, so she is as opaque as other Echoes. She is 33 px tall before the 1.08 stretch, against the player model's 32; the gaze and hit points still fall on her shawl. The renderer turns every Echo to face the camera, so only her front is seen.
- Helion clearance (Task 3): `HelionSitePlacement.clearOfDescent` keeps a hall 64 blocks from the descent and, while no Terminus Vault exists, keeps the vault's 107-block run east of the hall 64 blocks clear too. `unsuitable` uses it, the Uplink-promised fallback goes through `promisedHall`, and `UplinkRewards.helionReveal` promises no candidate that fails it. `DescentSitePlacement.unsuitable` refuses a stack within 64 blocks of a built vault's run ("near terminus vault"). Distances are exact, from the run to the box, not sampled.
- No text, sound or saved state is added. No lang file names her.

Verification:
- Unit tests: `HeartEchoPolicyTest` (`onlyTheLastNodeIsTheFounders`, `herFadeTakesForty`, `patienceIsUnchanged`), `FounderEchoChoiceTest` (`eachSpawnChoosesAfresh`), `FounderEchoModelTest` (`herHeightMatchesAnEcho`, `sheHasNoLegs`).
- GameTests: `FounderEchoGameTest` (`aWatcherIsNeverTheFounder`) and `HelionDescentClearanceGameTest` (`aPromisedHallKeepsClearOfTheDescent`, `theFirstHallKeepsItsVaultClearOfTheDescent`, `theUplinkPromisesNoHallNearTheDescent`, `aDescentKeepsClearOfTheTerminusVault`), each red first.

Owner's visual pass, "Founder Echo Check" (`python3 tools/prepare_the_descent_playtest.py --source <closed level.dat> --save echo`), git-ignored in this worktree's `run-lab/saves`. The save starts with nodes 1 to 4 broken, the 1816 portrait behind the spawn, and chat buttons for the pit, load 60, node 5, resets and a node 3 Echo. It now starts in Creative: in Survival the Hearth's residents and the scavenger waves from the broken nodes kept killing the owner, and Cognitive Load and the Echo still work in Creative. The owner's unprompted account: "OH shit the echos look like her!" (one after another, not at once). Then, on the checklist (outline against the portrait, the slow fade, gaze, strike, a plain node 3 Echo, no text): "everything checks out".

The Opus branch review found nothing Important. Fixed from its minors:
- A figure set to her outline and then made no Echo kept the 40-tick fade: `setEcho(false)` clears the flag (`aWatcherIsNeverTheFounder` extended, red first).
- `theUplinkPromisesNoHallNearTheDescent` left a promise in the world's Uplink state; it now takes it back (`UplinkSavedData.forgetPromiseForTest`).

Deferred minors:
- The vault check runs along the hall's z only, as the plan says, but the vault's shell reaches about 12 blocks either side in z, so the clearance on its flanks is about 52 blocks, not 64.
- `aDescentKeepsClearOfTheTerminusVault` generates the far stack's chunks on the test's tick; it is slow on terrain, though deterministic.

Not checked by a human: her Echo in a world with real terrain and lighting; the pass ran in the flat Heart lab with night vision.

Gates on 5facaa69, the final code: `architectVerify` ran 1465 tests and `architectMonkey` 1965, both passing. Only this checkpoint, the roadmap row and the plan's checkboxes change after it.

Status 2026-12-15: done and committed locally, not pushed, no PR. Next, at the owner's word: push the branch and open a PR into `feat/maeve-director`; after the owner approves the merge, post both gate statuses on the head commit.
