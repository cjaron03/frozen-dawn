# Soul Turret design

Status: approved by the owner on 2026-12-27. Nothing is built. Picture: [mockup-soul-turret.png](../../art/soul-turret/mockup-soul-turret.png).

An Architect Soul fitted to a Sweep Turret wakes it up. It finds enemies by itself, and its gun lifts out of the box and hovers to see past cover.

## Why

The owner asked for "a highly upgraded targeting system that moves the actual turret", using an Architect Soul so that it is "sentient". It is the last upgrade, above the three modules, and gives a rare drop a third use.

## Approaches

1. **It wakes but stays on its post.** It sees for itself, still bodies included. Cheapest, but the gun does not move.
2. **The gun leaves its box** and hovers to get a clear shot. The block never moves, so power, coolant and saves work as they do now.
3. **The whole turret walks.** It would leave its conduits and radiators behind, and needs a new creature that finds its own way.

The owner picked **2 with 1 mixed in**.

## What it does

**Seeing.** It needs no Wall Tracker, and standing still does not hide a body from it. It cannot see through walls: it knows of a body only if the gun has a clear line to it from its box or from somewhere it could hover. Range and arc stay those of its modules.

**Moving.** The gun takes the spot nearest its box that has a clear shot, up to 4 blocks out: up from a floor, straight out from a wall. It moves 4 blocks a second and holds fire while moving. A block in the way stops it, except snow and ice that its bolts would melt. Three seconds after its last target it settles back. It also settles when it overheats, loses power or is switched off, so all three still work against it.

**The box stays.** It holds the power, heat, coolant, modules and screen. The hovering gun cannot be hit or walked into. Breaking the box brings it all down, and the soul drops with the modules.

**Idle.** The gun turns to look at whoever is nearest, players included, with its laser off. It does not look at anyone carrying an ORSA ID badge (the owner's ruling, 2026-12-27).

**Fitting.** A fourth slot on the Modules page takes one soul. It works only with Sensors II fitted; without it the soul sleeps and the turret acts as an ordinary one.

## Calls for the owner to check

These are the agent's, not the owner's:

- **It breaks a balance rule.** The plan says turrets lose what stands still, so an Architect mining a wall goes unseen between steps. A soul turret keeps seeing it. Picking option 1's sight accepts this.
- **Power: 30 kW more while firing,** so 130 kW at the least and 170 kW with everything fitted. One four-rod fission reactor makes about 120 kW, so it needs a second reactor or batteries. Watching stays at 25 kW.
- **It needs Sensors II,** whose 10 second lock would otherwise be pointless beside a soul.
- **It fires only at monsters.** Animals, villagers and pets are safe, as are peaceful Architects, and players even without a badge. An ordinary turret with a tracker fires at all of these except peaceful Architects and badge carriers.
- Damage, heat and the limit of two turrets on one body do not change.

## Not in this

- Architects do not single it out. That means changing the Architects themselves, so it is a separate piece.
- No recipe, loot or world generation: the first slice is creative tab and `/give` only. The Architect Soul already drops, so until this slice's cost is settled a survival player who has a turret could fit one.
- No walking turret, no speech, and no chunk loading.

## Building it

- One slice on its own branch, `feat/soul-turret`, after the modules and this plan merge into `feat/maeve-director`.
- The hover distance is not saved. A loaded turret starts settled. A turret saved without a soul loads as having none.
- The muzzle is a fixed point today, and aim, sight, bolts and the laser all start from it. It has to move with the gun on both server and client, and the gun must still be drawn when its box is off screen.
- Looking from up to five spots costs more line checks than now. Check the current spot every tick and the others a few times a second.
- Tests cover: a still body is seen without a tracker; one sealed behind walls is not; the gun rises over a wall and slides out from one; a ceiling stops it; it holds fire while moving; it settles on overheating, power loss and switching off; it needs Sensors II; it spares animals and players; breaking the box drops the soul.
- The owner judges the hover, the idle look, a new low hum and the balance in game.
