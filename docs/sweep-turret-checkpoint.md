# Sweep turret checkpoint

## Slice 5b, built: 2026-12-23

- **Worktree and branch:** `/Volumes/SSD/Work/frozen-dawn-sweep-turret`, branch `feat/sweep-turret`, cut from `feat/maeve-director` at 37ba6fd7 (the mockups and rulings, PR 198). Merged into `feat/maeve-director` as PR 199 (8a65b8b1) on 2026-12-23. The owner chose to keep the worktree and its playtest worlds.
- **Plan:** [base-defense-plan.md](base-defense-plan.md), Part B. Rulings 21a to 21p win over 10 to 20. The slice table is in [sever-lash.md](sever-lash.md). Part C, the modules, is slice 5c on its own branch, `feat/turret-modules`.

Built, creative tab and `/give` only, with no recipe, loot or world generation:
- **`block/SweepTurretBlock`, `SweepTurretBlockEntity`:** a floor or wall turret on the grid, served last of all loads. It aims with every paid Wall Tracker on its network within 16 blocks. Without one it holds a fixed line that anyone living trips.
- **`block/SweepTurretMenu`, `client/SweepTurretScreen`, `SweepTurretBoot`:** the screen and its boot, which runs on the first opening after placing or after power returns.
- **`defense/`:** `SweepAim`, `TurretTargeting`, `TurretSight`, `TurretHeat`, `BarrelWear`, `TurretCoolant`, `TurretBolts` and `TurretHits`. Melting ice and searing are shared with the handheld Lash (`LashWorldEffects`, `Sear`).
- **Client:** `SweepTurretRenderer`, `SweepBoltClient` (laser, bolts, lamp, loops) and `TurretRangeOverlay`.

### Numbers the owner played
- One bolt every 3 ticks at 1.2 damage, so 8 damage a second. A bolt flies 2 blocks a tick. At most two turrets hurt one body at a time.
- Range 16 blocks, 45 degrees to either side. The laser rests 10 ticks before the first bolt.
- 2 kW armed, 40 kW firing. (Raised to 25 and 80 kW on `feat/turret-modules`.)
- Fire before overheating: 8 s at 10 C, 20 s at -200 C and 8 s in vacuum. One radiator doubles it, two triple it. The lockout is 6 s in air and 12 s in vacuum.
- With the cutoff off, 400 ticks of fire past the limit wreck the barrel for good. One coil scrap restores 25%.

### The fixed line is slow to answer
The laser's half second and the grid's once-a-second allocation come before the first bolt. A body that crosses the line at walking pace is gone by then, so only one that lingers is shot. The lab's no-tracker lane has a pacing husk and one that stands on the line to show both.

### Verification
- **Unit tests:** `SweepAimTest`, `TurretTargetingTest`, `TurretHeatTest`, `BarrelWearTest` and `SweepTurretLangTest`.
- **GameTests:** `SweepTurretGameTest`, `SweepTurretBoltsGameTest`, `SweepTurretIceAndCoolantGameTest`, `SweepTurretMenuGameTest` and `SweepTurretSignalsGameTest`.
- **Gates on 12c2f02a, before the pass and the review:** `architectVerify` ran 1589 GameTests, with all 1182 required Architect cases verified. `architectMonkey` ran 2089 GameTests, with 500 stress cases passed.
- **Playtest save:** "Sweep Turret Check", in this worktree's `run-lab/saves`, git-ignored.
  - It is prepared by `python3 tools/prepare_sweep_turret_playtest.py --source <level.dat> --destination "run-lab/saves/Sweep Turret Check"` and opened with `./gradlew runClientLab -PfdLabWorld='Sweep Turret Check' --console=plain`.
  - It holds a fenced base with a tracker and an armed turret, a zombie wave and one or three Architects on buttons, and lanes for a cooled turret, an ice wall, no tracker, a worn barrel and a weak supply.
  - "Sweep Turret Smoke" beside it is the agent's throwaway copy.

### Owner's visual pass, 2026-12-23 (verbatim)
- **On the screen, in the trial world:** "check ss. overlapping weird text". The fourth aim button showed its raw lang key, and the header text sat on the frost line. Fixed in b7478281, with a failing unit test first for the key.
- **On ed58906e:** "looks good. i tested it and everything seems ok". They gave no detail for single items.

### Branch review, 2026-12-23
An Opus review of 37ba6fd7 to ed58906e found nothing critical. Three findings were fixed in 3c329992, each with a failing GameTest first:
- **Radiators stayed hot** when a world closed while the turret fired. The turret now saves which ones it lit.
- **A block refused to a turret's placer held off another player's Lash** for a second. The refusal is now remembered for each actor.
- **A bolt could come without its laser** when power returned to a turret already on a target. The half second now counts only paid ticks.

The owner's pass came before these fixes. GameTests cover them; nobody had looked at them in game when the branch merged. The owner has since checked all three in "Turret Modules Check 2" (see their pass of 2026-12-27 below).

Deferred, all minor:
- A wrecked turret that shares a coolant port with a live one keeps the cooling until it is broken.
- The lamp can read no power for up to a second after arming or a lockout.
- The air is read again every tick while it reads as zero fire time.
- A fixed line is not drawn until the renderer has run once.

### Status
Merged as PR 199. The gates on the branch's final commit are recorded there.

## Slice 5c, the modules: 2026-12-23

- **Worktree and branch:** `/Volumes/SSD/Work/frozen-dawn-turret-modules`, branch `feat/turret-modules`, cut from `feat/maeve-director` at 8a65b8b1.
- **Plan:** [base-defense-plan.md](base-defense-plan.md), Part C. Rulings 22 to 24, with 21b, 21k and 21o.

Built, creative tab and `/give` only:
- **`defense/TurretModules`:** what each tier does. Two of a kind make tier II, and all three kinds fit at tier II.
- **`item/TurretModuleItem`:** `turret_beam_module`, `turret_sensor_module` and `turret_mount_module`.
- **The turret:** `SweepTurretBlockEntity` saves the modules in a `modules` tag. A turret saved without one loads with none. Breaking a turret or a wreck drops them.
- **The screen:** a Modules page, opened from the front page, with the three slots and the player's inventory.
- **The model:** each tier changes the barrel, the eye and aerial, or the ring under the gun.

### Numbers

| Module | I | II |
|---|---|---|
| Beam | 10 damage a second | 12 a second, sears to Seared II, sees and shoots through packed ice |
| Sensors | 20-block range | Holds a target that stops moving for 10 seconds |
| Mount | 180-degree arc | 360-degree arc |

Power is 25 kW armed and 80 kW firing, plus 10 kW firing for each module tier, so 140 kW with everything. A geothermal core gives at most 20 kW and a four-rod fission reactor about 120.

### Owner's rulings and visual pass, 2026-12-23 (verbatim)
- **Power:** "2kw is WAY too low you know?", then "i think it needs atleast a fission reactor or higher". The agent chose the figures above (f227f21a).
- **Text:** "i think the descriptions for the turrnets were too long". Shortened in e9ed1953.
- **Screen:** "overlapping inventory. seems to appear when you click on the upgrade thing. furthermore, are you not able to upgrade all 3 slots?" The drawer was replaced by the Modules page, from a mockup the owner approved, and the limit of two kinds was lifted (cdbc7101).
- **Wanted next, maybe:** a "sentient" targeting system made with an Architect Soul. Not part of this slice; the owner picks a way before any design is written.

### Owner's visual pass, 2026-12-27 (verbatim)
- **The Modules page:** "looks good".
- **A fully fitted turret against Architects:** "so a fully equipped turrent can wiped ouit a damn army of architects (3 of them)". The log has one Architect dead 19 seconds after it spawned, and three dead within 23 seconds of spawning. The owner approved weakening it: a bolt now stops at the first body it hurts, on every Sweep Turret, and Beam II burns to Seared II instead of Seared III (89fe616f).
- **The rematch on 89fe616f:** "good". The log has three Architects spawning, the owner killed 19 seconds later, and all three dead to the turret within 4 seconds of that.
- **Telling the module tiers apart from 10 blocks:** "Yes, clear".
- **The laser before the first bolt, after power returns:** "Yes, it does".
- **Radiators after closing the world while the turret fires:** "Done, they're cold". The log shows the world closed 11 seconds after the husk was sent, then reopened.
- **Ice the player may not cut:** the turret still gets through it. "Yes, it melts it".
- **The base's power through a wave of eight husks, from a full bank:** "Yes, it keeps up".

### Playtest save
"Turret Modules Check 2", in this worktree's `run-lab/saves`, git-ignored. Open it with `./gradlew runClientLab -PfdLabWorld='Turret Modules Check 2' --console=plain`. `tools/prepare_turret_modules_playtest.py` makes it. "Turret Modules Check" beside it is the one the owner played, before the Modules page.

Not asked or not tried in game:
- A long fight in the base at 140 kW. The reactor gives about 120, so the battery bank drains.
- Whether each single upgrade is felt.

### Verification
- **Unit tests:** `TurretModulesTest`, `SweepTurretLangTest`.
- **GameTests:** `TurretModulesGameTest`, and the five Part B classes. No handheld Lash test was edited.
- **Gates on 13a52cb8, before the owner's changes and the review:** `architectVerify` ran 1603 GameTests. `architectMonkey` ran 2103, with 500 Architect cases.

### Branch review, 2026-12-23
An Opus review of 8a65b8b1 to cdbc7101 found nothing critical or important, and three minor findings. One was raised to a fix: right-clicking a turret with a module in hand did nothing. It now opens the screen, with a failing GameTest first (`aModuleInHandOpensTheScreen`).

Deferred, all minor:
- An open screen accepts any sound turret at its position. If one were swapped for another before the next tick, a module put in would be lost.
- If "All three fitted" is wider than its line in some language, the front page shows two names instead.
- No test covers number keys, dragging or double-click collecting on the module slots. The review checked them against the vanilla source.

### Status
The owner's visual pass is finished. The PR into `feat/maeve-director` waits for their yes, and so does the merge. The gates on the branch's final commit go in that PR.
