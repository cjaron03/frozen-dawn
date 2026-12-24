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

The owner's pass came before these fixes. GameTests cover them; nobody had looked at them in game when the branch merged. The "Turret Modules Check" save has a lane for each.

Deferred, all minor:
- A wrecked turret that shares a coolant port with a live one keeps the cooling until it is broken.
- The lamp can read no power for up to a second after arming or a lockout.
- The air is read again every tick while it reads as zero fire time.
- A fixed line is not drawn until the renderer has run once.

### Status
Merged as PR 199. The gates on the branch's final commit are recorded there.
