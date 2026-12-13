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
