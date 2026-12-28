# Base Defense Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task, inline. The owner avoids subagents, except the one branch review at the end of each part. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Give the player a base they can defend against Architects without making Architects harmless: a better Proximity Tracker and Arc Fence, a Sweep Turret with its own screen, and upgrade modules for it.

**Architecture:** Three parts, each its own branch, playtest and PR, built in order.
- **Part A, tracker and fence upgrades.** The tracker gains trails, sizes, friend marks, a focus mode and a feed from the base. The fence gains a gate, fault lights, an alarm and a limit on its stun.
- **Part B, the Sweep Turret.** One block that aims at what a linked Wall Tracker sees, with a screen for its targeting, arc, heat and power.
- **Part C, turret modules.** Three upgrade items that change what the turret does and how it looks.

Rules with no `Level` access go in pure classes under `defense/`, with unit tests. Everything that touches the world gets GameTests.

**Tech Stack:** Java 21, NeoForge 1.21.1, JUnit in `src/test`, GameTests in `src/gameTest`, Python 3 for generated sounds and textures.

**Spec:** the owner's direction of 2026-12-22, recorded in the rulings below; the Notion page "ORSA ST-9 Sweep Turret" where the rulings do not replace it; [sever-lash.md](sever-lash.md), whose slice table lists the parts as 5a, 5b and 5c.

**Status:** approved by the owner on 2026-12-22. The Task A0 mockups (tracker modes, gate, fault lights) were approved by the owner on 2026-12-22 as drawn, with the final word left to seeing them in game. The Task B0 mockups and sounds were approved by the owner on 2026-12-22, and changed several turret rules: see [Added by the owner with the Task B0 mockups](#added-by-the-owner-with-the-task-b0-mockups). The rules those left open were settled on 2026-12-23, and Tasks B1 to C3 were rewritten to match.

**Branches:** each is cut from `feat/maeve-director` after the part before it has merged, in `/Volumes/SSD/Work/frozen-dawn-<name>`, and merges back into it.

| Part | Branch | Branch review |
|---|---|---|
| A | `feat/defense-touches` | Opus: it changes how a stun lands and adds a client payload |
| B | `feat/sweep-turret` | Opus: it changes the grid's load order and shares code with the Lash |
| C | `feat/turret-modules` | Sonnet, unless it ends up changing the saved turret format of a merged Part B |

## The balance rule

Defenses buy time and warning. They do not end a siege alone. These limits hold that, and a change that breaks one needs the owner:

- **An Architect cannot be held on a fence.** After a stun it has 3 seconds free (Ruling 6).
- **One plain turret needs 4 to 5 seconds of unbroken contact to kill an Architect,** which has 40 health and retreats to heal when low (Ruling 21c).
- **Turrets do not stack without end.** At most two can hurt the same body at once (Ruling 21m).
- **Every turret overheats.** Cold and coolant delay it and never remove it, and running past the limit destroys the gun (Rulings 21d, 21e and 21k).
- **Trackers, and turrets that aim by one, lose what stands still,** so an Architect mining a wall goes unseen between steps. A soul turret is the exception: it needs no tracker and keeps seeing what stands still, but only where its gun has a clear line.
- **Architects can still mine** fences, gates, trackers and turrets.
- **Everything runs on power,** and a turret is the first thing the grid drops.

| Piece | Power |
|---|---|
| Handheld tracker, scanning or on the base feed | 0.5 kW from Power Cells (as now) |
| Handheld tracker, focused | 1.5 kW from Power Cells |
| Wall Tracker | 1 kW (as now) |
| Fence post | 0.5 kW, and 1 kW more for a second per shock (as now) |
| Fence gate | 0.5 kW |
| Turret, armed | 25 kW, steady |
| Turret, firing | 80 kW, and 10 kW more per module tier, up to 140 kW. An awake soul adds 30 kW, up to 170 kW |

## Found while planning

- **The fence can hold an Architect forever.** Shocks land every 10 ticks and each restarts a 40-tick stun.
- **Cutting a fence is silent.** One paid post keeps a span live, so when a wire is cut both halves can stay live and nothing changes on any post.
- **A client does not know who carries a badge.** Other players' inventories are not sent to it, so friend marks need the server.
- **A client does not know what is near a distant Wall Tracker,** so the base feed needs the server too.
- **Snow noise has no history.** Trails will therefore tell a real contact from noise after two pings. Ruling 1 keeps this on purpose.
- **The Wall Tracker forgets who it saw.** It keeps the nearest distance and a count. The feed and the turret need more.
- **The grid pays a load in full or not at all,** and serves equal loads in position order, so an 80 kW turret could take the power its own tracker runs on (Ruling 17).
- **The Lash's block damage needs a player,** and a turret has none standing there (Ruling 19).

## Global Constraints

- **Creative-only** (AGENTS.md). Creative tab and `/give` only: no recipe, loot or world generation. `FabricatorGameTest` uses `sweep_turret` as an unknown blueprint id; it must stay unknown.
- **The Lash is unchanged** in play, and its tests pass unedited.
- **No chunk loading.** Every search reads loaded chunks only.
- **Architect code is not edited.** Nothing in the `entity/` Architect classes or `maeve/` changes. `isStunnable()`, `isStunned()` and `stunFor` are only called.
- **Mockups first.** No model, texture, screen or sound is built before the owner approves its mockup. Until then, use placeholders.
- **Text.** All player-facing strings come from lang keys.
- **Never** open the Notion page "SEALED: Sequel Seed", or edit, stage or switch branches in the main checkout.

## Rulings

### Tracker (Part A)

1. **Trails.** Each dot leaves a dim dot where that mover stood at the last ping, placed for where the holder now stands and faces. Noise never has one, so in snow a trail is how you tell a real contact.
2. **Size.** A mover whose width times height is 2 or more draws as a 3 x 3 dot: a horse, a golem, a ravager. Everything else keeps the 2 x 2 dot. An Architect is man-sized and looks like any other man-sized thing.
3. **Friend marks.** A player carrying an ORSA ID Badge anywhere in the inventory draws as a hollow dot. The marks come from the server with each ping, on the holder's own screen only.
4. **Modes.** Use still switches the tracker on and off. Sneak-use steps through its modes, named in the action bar:
   - **Scan:** 120 degrees, 32 blocks, as now.
   - **Focus:** 40 degrees, 64 blocks, 1.5 kW.
   - **Base feed:** offered only once linked. Using the tracker on a Wall Tracker links it; linking another replaces it.
5. **The base feed** shows the linked Wall Tracker's last ping, all round, 24 blocks, north up.
   - It costs the handheld's 0.5 kW, and the Wall Tracker must be paid by its own grid.
   - It works in the same dimension at any distance **while the base is loaded**. It never loads chunks, so on a long trip it reads "NO SIGNAL", as it does when the tracker is broken or unpowered.

### Fence (Part A)

6. **The stun rests.** A shock stuns an Architect only if 100 ticks have passed since its last fence stun began: 2 seconds held, 3 seconds free. Every shock still does its damage, knockback and slowness.
7. **The gate** (`arc_fence_gate`) is one block wide and two high, and conducts like two wires of its span.
   - It is its own 0.5 kW grid load and Binder endpoint. Paid, it opens for anyone carrying a badge within 3 blocks and closes 1 second after the last one leaves. It never closes on a body.
   - Open, its own two blocks do not shock, and the rest of the span stays live. Anyone can follow a badge through, though live wire beside the gate still arcs to an Architect or a hostile mob.
   - Unpaid, it stays as it is and an empty hand opens or closes it, so a power cut cannot lock you out. It never ices.
8. **Fault lights.** A post whose span is not live shows why on its insulators: amber for no power, blue for water, white for ice, red for a span over 16 wires. An empty hand on a post says it in words, with the position of the first bad wire.
9. **The alarm.** A post sounds it for 5 seconds when a shock lands on its span, when live wire it pays for is broken, or when its span goes dead. It gives redstone 15 and calls Sentinel floodlights within 16 blocks on its network, as a tracker does. World load never sets it off.

Added by the owner in the visual pass, 2026-12-22:

- **9a. Live wire arcs to hostile mobs** within half a block. A zombie that stopped against a post never touched the wire. Only `Enemy` mobs: animals, villagers and the mod's mobs that are not `Enemy` must still touch it.
- **9b. The arc rests.** After a shock, the next arc to an Architect that is not touching waits 1 to 2.5 seconds, rolled each time, so some get over. Touch still shocks every half second. Measured on a lone Architect against a two-high fence, with no golem: 26 of 72 got over.

- **9c. The handheld's body is a slide** (mockup D). Switched off it stays shut in the hand. Switched on, or pulled out already on, the screen and aerial slide up out of a sleeve in 0.9 seconds (a third of a second was too fast to see: owner), ORSA boots for 1.2 seconds, and the scan starts. Switched off, it snaps shut. The ping and return stay silent until the boot is over.
- **9d. The holder's own hand grips it**, in their skin, wide or slim, plain to see in first person.
- **9e. On but unpaid, the glass reads NO POWER.** The live screen has bolder marks: a friend is a hollow ring, a big mover a larger dot, and a battery shows the holder's own charge. Another player's charge is not known here, so theirs shows no battery.
- **9f. Moving means 0.045 blocks a tick,** not 0.05. A strolling iron golem covers 0.0486, so the owner's never showed.

### Turret (Part B)

10. **The block** (`sweep_turret`; changed by 21k) mounts on a floor or a wall, as the Floodlight does, faces away from whoever places it on a floor, and drops itself. It is a `PoweredMachine` and a Binder endpoint with a 16-block link range. It is placed switched off. Its lamp shows `STATUS`: `off`, `no_power`, `watching`, `firing`, `overheated`.
11. **Its screen** (changed by 21a and 21p) opens with an empty hand; sneaking with an empty hand arms or disarms it. The screen holds:
    - a round dial from above, with the arc, the dots its trackers see, and the target ringed;
    - Arm, the four targeting modes, turn left, turn right, and Show Range;
    - heat, power drawn against power needed, the kill count, and one plain line for why it is not firing.
12. **The arc is visible,** as in a tower defense game. It is drawn on the ground while you hold a turret and aim at a spot, and for 10 seconds after you press Show Range or turn the turret. Turning goes in 15-degree steps: any direction on a floor, up to 45 degrees each way on a wall.
13. **Seeing.** (changed by 21f) It uses every paid Wall Tracker on its own network within 16 blocks, and follows what they saw between their 2-second pings. Whatever holds still at a ping is dropped.
14. **Choosing.** (changed by 21c, 21f, 21i and 21n) A target must be a living thing within 16 blocks, within 45 degrees of the facing both sideways and up or down, and in line of sight. Snow, ice and frosted ice do not block sight; everything else does, packed ice included.
    - It never aims at spectators, creative players, badge carriers, or Architects with `isStunnable()` false.
    - It cannot tell anything else apart: villagers, pets and livestock are targets.
    - Modes: **Closest** (default), **First seen**, **Biggest** (most maximum health) and **Stunned first** (stunned Architects, then closest). Ties go to the closest.
15. **Damage.** (changed by 21c, 21l and 21m) The beam swings 15 degrees to each side of the target, one pass every 5 ticks, clamped to the arc. Each pass cuts each body it crosses once for **2 damage: 8 a second**.
    - It sears one step, so a plain turret never passes Seared I.
    - A body takes cuts from at most two turrets in any 5 ticks. A third passes through it.
    - **The badge stops the aiming, not the beam.** A carrier who walks through the sweep is cut.
    - The damage type is `frozendawn:sweep_turret`, with no attacker, in the Lash's three damage tags, with the Lash's halved shield blocking and its own death message.
16. **The aiming laser.** (changed by 21c, 21f and 21i) A thin red line rests on the target for at least half a second before the beam starts, with a lock-on chirp. Changing target while firing needs no new wait.
17. **Power.** A steady 25 kW while armed, 80 kW while firing, nothing when off or locked out.
    - Raised from 2 and 40 kW on 2026-12-23, when the owner ruled that a turret needs at least a fission reactor. A Geothermal Core gives 20 kW at most, so one alone cannot keep a turret armed. A CFU-7 with four rods and enough radiators gives about 120 kW.
    - It asks for 80 kW at the next allocation after it finds a target, and the rate is fixed for each one-second window, as the fence does.
    - Refused, it holds its aim, dark and silent, and keeps asking. It does not flicker.
    - **Turrets are served last,** after every other load. Its shed-load kind on the Power Monitor is 13.
18. **Heat.** (changed by 21d, 21e and 21h) 10 seconds of continuous fire overheats it, and it locks out for 6 seconds in air or 12 in vacuum. Between bursts it cools as fast as it heats in air, half that in vacuum.
    - A Coolant Port touching it, with linked CFU-7 radiators that have an open outdoor face, gives 20 seconds with one and 30 with two or more. This replaces the spec's endless fire. High-Temperature radiators do not count, and a port cools only the first turret in position order.
19. **Block damage.** (changed by 21l) The beam does to blocks what the Lash does, through a NeoForge fake player with the placer's profile, so protected ground stays protected. A turret placed by a command uses the default fake player.
20. **Kills.** A death counts for a turret when its cut landed on that body within the last 5 seconds, so burn deaths count. The most recent turret gets it. The count is saved.
21. **Advancements,** to the placer if online: "Friendly Fire Isn't" (hit by a turret you placed) and "Perimeter" (four armed turrets you placed on one network).

#### Added by the owner with the Task B0 mockups

2026-12-22. The owner's words are in quotation marks, with typing slips corrected. The heat, burnout, repair and fixed-aim rules were put to the owner as choices, and the rest was approved as drawn or played. Where these differ from Rulings 10 to 20, these win. The pictures are in [art/sweep-turret](art/sweep-turret).

- **21a. The screen.** "a rather nice UI that uses the typical ORSA boot and the song, maybe a more military theme", with a boot "similar to the ones from the monitoring stations, but different". It is headed "ORSA Civilian Control".
  - The boot plays `terminal.boot_orsa` and lists plain checks: "just nothing too cheesy and more subtle. like the main boot just has normal booting stuff".
  - The dark part is on the firing screen only: "the actual firing stuff instead of monsters, does actual civilians". Its line for any target is "Civilian, not cleared.", and the kill count is labelled "HOLDOVERS".
  - It adds the barrel's condition, a heat cutoff switch, and the air temperature.
- **21b. The body** is C, the armoured locker ("I like C"). Its movement, lamp states, burnt barrel, module parts and their animations are approved as drawn. The side-to-side swing while firing in the motion pictures predates the bolts: 21c wins.
- **21c. Blaster bolts replace the sweeping beam:** "maybe like a star wars blaster?"
  - A red bolt leaves every 3 ticks and flies 2 blocks a tick. The gun hops between the targets in its arc.
  - Damage stays about 8 a second for the whole gun, so a crowd shares it.
  - The laser still rests on the first target for half a second.
  - A plasma gun has its own shot, so the Lash's hum is not reused.
- **21d. Cold air cools it:** "the colder it is, the longer it will run". Continuous fire lasts 8 seconds at 10 C and 20 at -200 C, on a straight line between (about 12 at -62 C). One radiator doubles that and two triple it. It still overheats.
- **21e. The heat cutoff can be switched off:** "you can turn off the overheat protection but it can damage the gun, and eventually destroy it". Past the limit the barrel loses 5% of its condition a second, so 20 seconds destroys the gun. `superconducting_coil_scrap` repairs it.
- **21f. Without a Wall Tracker** "it just aims at a fixed point". The laser stays on one line straight ahead, and it fires while something living breaks that line. With one, "it will actually accurately aim and fire at whatever".
- **21g. The sounds.** The blaster shot was approved first. For the servo, lock, hit, stop, overheat and warning, the owner picked "All A", the takes built on recordings. Task B0 asked for synthesis only.

Settled by the owner on 2026-12-22 and 2026-12-23, each picked from choices the agent put to them:

- **21h. Vacuum** has no air to cool the gun: 8 seconds of fire, as at 10 C, and the 12-second lockout. Radiators still double and triple it.
- **21i. The fixed line is a tripwire for everyone,** badge carriers included. The agent had suggested sparing them.
- **21j. Repair.** One coil scrap restores 25% of the barrel, so four make it whole. A worn turret stays worn when it is broken and placed again.
- **21k. At 0% it is a wreck for good.** It stays where it stood, cannot be repaired, and drops only its modules when broken.
- **21l. A bolt stops at the first body it hurts,** or at the first solid block. (Changed by the owner, 2026-12-27, after a fully fitted turret killed three Architects in about 20 seconds. It used to go through everyone.) It melts the snow, ice or frosted ice it strikes. It lights no fires and marks nothing else.
- **21m. Two turrets at most can hurt one body at a time.** A third's bolts pass through that body and leave it unharmed. This keeps Ruling 15's limit.
- **21n. The four modes choose who gets every other bolt.** The rest go around the other targets in turn. With one target, it gets them all.
- **21o. The Beam module makes the bolts hit harder** at the same rate, with the totals of Ruling 22. Tier II burns one level deeper, to Seared II, and sees and shoots through packed ice. (It burned as deeply as the Lash until 2026-12-27.)
- **21p. The boot plays** the first time the screen opens after placing, or after power returns. Any key skips it.

Agent rulings that fill the gaps, for the owner to overrule:

- A bolt does 1.2 damage, which at one every 3 ticks is the 8 a second of Ruling 21c. The turret aims ahead of a moving target, or bolts would miss anything running.
- Between bursts it cools from the limit to cold in 8 seconds in air and 16 in vacuum, whatever the temperature.
- With the cutoff off, heat keeps climbing past the limit at the same rate, which is what the screen's "60% past limit" shows. Only firing past the limit wears the barrel. Switching the cutoff back on past the limit locks the gun out at once.
- The barrel looks scorched from the first wear and failing from 50%.
- Spectators and creative players do not trip the fixed line. Everyone else does, an Architect that acts peacefully included. An unpaid Wall Tracker counts as none.
- A wreck has no screen. An empty hand on it says what happened.

### Modules (Part C)

22. **Three items,** `turret_beam_module`, `turret_sensor_module` and `turret_mount_module`. Fitting a second of the same kind makes tier II. Slots appear on the turret's screen. Modules drop when the turret breaks.

| Module | Tier I | Tier II |
|---|---|---|
| Beam | 10 a second | 12 a second, sears to Seared II, sees and shoots through packed ice |
| Sensors | 20-block range | Holds its lock for 10 seconds on a target that stops moving |
| Mount | 180-degree arc | 360-degree arc |

23. **All three kinds fit, each up to tier II** (owner, 2026-12-23, lifting the first limit of two kinds with one at tier II). The slots refuse only a third module of a kind. Each tier adds 10 kW while firing. Modules are fitted on a page of their own in the turret's screen, drawn in `mockup-modules-page.png`.
24. **Each tier changes the model,** so you can read a turret from the ground: the barrel for Beam, the eye for Sensors, the ring for Mount.

### Not in this plan

25. Architects attacking, avoiding or fooling any of this, "Borrowed Face" and stolen badges (slice 6), and all recipes.

## Review Focus

1. **A feed or turret whose Wall Tracker sits in an unloaded chunk.** It reads "NO SIGNAL" or goes without, and loads nothing. Pinned in Task A2, `theFeedLoadsNoChunk`, and Task B2, `anUnloadedTrackerIsIgnored`.
2. **A gate losing power with someone standing in it.** It does not close on them, and opens by hand. Pinned in Task A4, `theGateNeverClosesOnABody` and `anUnpaidGateWorksByHand`.
3. **A bank too small for 80 kW.** The turret stays dark, and the lights, tracker and heaters stay on. Pinned in Task B2, `aRefusedTurretStarvesNothing`.
4. **A target that dies, logs out or changes dimension mid-fire.** The turret drops it that tick and does not crash or hold 80 kW past the window. Pinned in Task B3, `aLostTargetStopsTheFire`.
5. **Taking a module out while the turret fires.** Range, arc and rate all follow within the window, and no module is lost or doubled. Pinned in Task C2, `pullingAModuleMidFire`.

---

# Part A: tracker and fence upgrades

### Task A0: Mockups

- [ ] **Step 1: Draw** at 16 pixels per block, nothing smoothed. In `docs/art/proximity-tracker/`: the glass with trails, both dot sizes, a hollow friend dot and snow noise; the focus fan; the base feed; "NO SIGNAL". In `docs/art/arc-fence/`: the gate shut, open and unpaid, in a run of fence; the post's four fault lights beside a live one.
- [ ] **Step 2: Record** the owner's rulings in **Status**. Tasks A1 to A5 may run first with placeholders.

### Task A1: Trails, sizes and focus

**Files:**
- Create: `defense/TrackerDot.java`, `defense/TrackerTrails.java`
- Modify: `item/ProximityTrackerItem.java`, `client/TrackerScreenPainter.java`, `client/ProximityTrackerScreen.java`, `init/ModDataComponents.java`, lang
- Test: `src/test/java/com/frozendawn/defense/TrackerTrailsTest.java`, `src/gameTest/java/com/frozendawn/defense/ProximityTrackerGameTest.java`

**Interfaces:**
- Produces:
  - `record TrackerDot(double distance, double bearingDegrees, TrackerScan.Height height, int flags)` with `BIG = 1`, `FRIEND = 2`, `TRAIL = 4` and a `STREAM_CODEC`. The painter takes dots in place of blips, and the arc in degrees.
  - `TrackerTrails.dots(Map<Long, Vec3> last, Vec3 origin, Vec3 facing, double arcDegrees, double range): List<TrackerDot>`, keyed by `ProximityTrackerItem.key`.
  - `enum TrackerMode { SCAN, FOCUS, FEED }` with `arcDegrees()`, `range()` and `watts()`, stored in `ModDataComponents.TRACKER_MODE`, default `SCAN`.

- [ ] **Step 1: Write the failing tests.**
  - `aTrailFollowsTheTurn` (unit): a mover last seen dead ahead, with the holder now turned 30 degrees right, has a trail at bearing -30.
  - `aTrailOutsideTheArcIsDropped` (unit).
  - `sizeTwoIsBig` (unit): 1.4 x 1.6 is big; 0.6 x 1.95 is not.
  - `focusReachesSixtyFour`: a zombie walking at 50 blocks dead ahead shows in Focus and not in Scan; one 30 degrees off at 20 blocks shows in Scan and not in Focus.
  - `focusCostsThreeTimes`: 20 held ticks take 1,500 J in Focus and 500 J in Scan.
  - `sneakUseSkipsTheFeedUnlinked`: two sneak-uses return to Scan.
  - `twoTrackersPingOnce`: live trackers in both hands run one server ping.
  - `lookingStraightDownKeepsTheArc`: at 90 degrees of pitch the arc follows the holder's yaw.
- [ ] **Step 2: Run** `./gradlew test --tests '*TrackerTrailsTest*'` and `./gradlew gameTestQuick -PfdTests=proximitytracker`; expect both to fail.
- [ ] **Step 3: Implement.** The client keeps the last ping's positions and pings only when the ping index rises, which also ends the double beep on switch-on. Remove the unused lang keys `item.frozendawn.proximity_tracker.above` and `.below`. Make the two existing checks that count `scan()` use `ping().real()`.
- [ ] **Step 4: Run** both and expect them to pass.
- [ ] **Step 5: Commit** `feat: add trails, sizes and a focus mode to the tracker`.

### Task A2: Friend marks and the base feed

**Files:**
- Create: `network/TrackerPingPayload.java`
- Modify: `item/ProximityTrackerItem.java`, `item/OrsaIdBadgeItem.java`, `block/WallTrackerBlockEntity.java`, `client/ProximityTrackerScreen.java`, `init/ModDataComponents.java`, the payload registry, lang
- Test: `src/test/java/com/frozendawn/network/TrackerPingPayloadTest.java`, `ProximityTrackerGameTest.java`, `WallTrackerGameTest.java`

**Interfaces:**
- Consumes: Task A1.
- Produces:
  - `OrsaIdBadgeItem.carriedBy(Player player): boolean`;
  - `WallTrackerBlockEntity.seen(): List<Entity>`, the living, loaded entities of the last paid ping, unsaved, and `dots(): List<TrackerDot>`, bearings from north;
  - `ModDataComponents.TRACKER_LINK: GlobalPos`;
  - `record TrackerPingPayload(List<Integer> friends, boolean feed, boolean signal, List<TrackerDot> dots)`, sent to the holder at each paid ping, at most 64 dots.

- [ ] **Step 1: Write the failing tests.**
  - `payloadRoundTrips` (unit), with a feed, with no signal and with neither.
  - `aBadgeMarksAFriend`: a walking player with a badge is in `friends`; without it they are not.
  - `useOnAWallTrackerLinks`: it stores the position, does not switch the tracker off, and Feed joins the modes.
  - `theFeedShowsWhatTheWallSees`: a zombie walking 10 blocks east of a paid Wall Tracker gives one dot at bearing 90, give or take 5, with the holder 100 blocks away.
  - `anUnpaidWallTrackerHasNoSignal`, and the same for a broken one and one in another dimension.
  - `theFeedLoadsNoChunk`: a link into an unloaded chunk gives no signal, and the chunk stays unloaded.
  - `seenForgetsTheDead`: an entity killed after the ping is not in `seen()`.
- [ ] **Step 2: Run** `./gradlew test --tests '*TrackerPingPayloadTest*'` and `./gradlew gameTestQuick -PfdTests=proximitytracker,walltracker`; expect them to fail.
- [ ] **Step 3: Implement.** The screen keeps the last friend set until the next payload, so a dot does not flash solid. In Feed, players watching the holder see the fan with no dots.
- [ ] **Step 4: Run** both and expect them to pass.
- [ ] **Step 5: Commit** `feat: mark friends and carry the base's tracker feed`.

### Task A3: The stun rests

**Files:**
- Modify: `block/ArcFenceWireBlock.java`
- Test: `src/gameTest/java/com/frozendawn/defense/ArcFenceShockGameTest.java`

**Interfaces:**
- Produces: `ArcFenceWireBlock.STUN_REST = 100`, counted from the start of the last fence stun and kept per entity beside `LAST_SHOCK`.

- [ ] **Step 1: Write the failing test** `aPinnedArchitectGetsFree`: an Architect shocked every 10 ticks for 100 ticks is stunned at tick 38, free from tick 42 to tick 98 while still losing health, and stunned again by tick 112. Change `anArchitectIsStunnedForTwoSeconds`: the shock at tick 20 no longer restarts the stun, so the Architect is free by tick 42.
- [ ] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=arcfence` and expect it to fail.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run** it and expect it to pass.
- [ ] **Step 5: Commit** `fix: give a fenced architect time between stuns`.

### Task A4: The gate

**Files:**
- Create: `block/ArcFenceGateBlock.java`, `block/ArcFenceGateBlockEntity.java`, placeholder blockstate and models, lang
- Modify: `defense/ArcFenceGrid.java`, `defense/ArcFenceContact.java`, `block/ArcFenceWireBlock.java`, `block/ArcFencePostBlock.java`, `power/PowerLinkRules.java`, `power/PowerNetworks.java` (shed kind 14), `client/PowerMonitorScreen.java`, the block, item, block entity and creative tab registries
- Test: `src/gameTest/java/com/frozendawn/defense/ArcFenceGateGameTest.java`

**Interfaces:**
- Consumes: `OrsaIdBadgeItem.carriedBy`.
- Produces: `ArcFenceGateBlock` with `HALF`, `FACING`, `OPEN` and the wire's own `LIVE` property; the lower half holds the block entity, `WATTS = 500`. `ArcFenceGrid.isWire` accepts gates. `ArcFenceWireBlock.shocks(BlockState): boolean` is true for live wire and for a live, shut gate, and every contact check uses it.

- [ ] **Step 1: Write the failing GameTests.**
  - `aGateCarriesTheSpan`: post, wire, gate, wire, post is live from one paid post, and the gate counts as two of the 16.
  - `itOpensForABadge`: a survival player with a badge at 2 blocks opens it within 5 ticks; without one it stays shut and shocks them on contact.
  - `openItIsSafeAndTheRestIsLive`: a badge carrier standing in the open gate is not hurt; the wire two blocks along still shocks a zombie.
  - `itClosesAfterASecond`: shut 20 to 25 ticks after the carrier leaves.
  - `theGateNeverClosesOnABody`: a zombie standing in it holds it open.
  - `anUnpaidGateWorksByHand`: an empty hand toggles it unpaid and does nothing paid.
  - `breakingEitherHalfDropsOne`.
- [ ] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=arcfence` and expect it to fail.
- [ ] **Step 3: Implement.** Check for badges every 5 ticks.
- [ ] **Step 4: Run** it with `-PfdTests=arcfence,power` and expect it to pass.
- [ ] **Step 5: Commit** `feat: add the arc fence gate`.

### Task A5: Fault lights and the alarm

**Files:**
- Create: `defense/ArcFenceFault.java`
- Modify: `defense/ArcFenceGrid.java`, `block/ArcFencePostBlock.java`, `block/ArcFencePostBlockEntity.java`, `block/ArcFenceWireBlock.java`, `block/FloodlightBlock.java`, `block/WallTrackerBlock.java`, lang
- Test: `src/gameTest/java/com/frozendawn/defense/ArcFenceAlarmGameTest.java`, `FloodlightGameTest.java`

**Interfaces:**
- Produces: `enum ArcFenceFault { NONE, NO_POWER, WET, ICED, TOO_LONG }`, also the post's `FAULT` property; `ArcFenceGrid.Result` gains `fault` and `Optional<BlockPos> at`; `ArcFencePostBlockEntity.alarmed(): boolean`, `ALARM_TICKS = 100`; `FloodlightBlock.trackerChanged` becomes `callerChanged`, and `called` also accepts an alarmed post.

- [ ] **Step 1: Write the failing GameTests.**
  - `eachFaultHasItsLight`: an unpaid, a wet, an iced and a 17-wire span each show their own value, and a live one shows `NONE`. With several at once, the order is too long, wet, iced, no power.
  - `anEmptyHandNamesTheWire`: the reported position is the wet wire.
  - `aShockRaisesTheAlarm`: redstone 15 beside the paying post for 100 ticks, then 0.
  - `aCutWireRaisesTheAlarm`: breaking the middle of a span with a paid post at both ends raises it, though both halves stay live.
  - `losingPowerRaisesTheAlarm`.
  - `theAlarmCallsAFloodlight`: a Sentinel light 10 blocks away on the network lights within 40 ticks; one on another network does not.
  - `loadingIsQuiet`: saving and loading a live fence raises nothing.
  - `aBrokenTrackerReleasesItsLight`: breaking an active Wall Tracker drops its light's `ALERT` that tick.
- [ ] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=arcfence,floodlight` and expect it to fail.
- [ ] **Step 3: Implement.** The wire's `onRemove` alarms its payer and then removes its own entry from `PAYERS`, which also fixes that deferred minor.
- [ ] **Step 4: Run** it with `-PfdTests=arcfence,floodlight,walltracker` and expect it to pass.
- [ ] **Step 5: Commit** `feat: add fault lights and an alarm to the arc fence`.

**Rulings made while building A1 to A5:**
- `-PfdTests` matches test method names, not class names, so the fragments above select nothing by class; the tests were run by method name.
- An open gate's folded leaves are solid, 2 px on each side. Without that, a badge carrier brushing the side of an open gate was shocked by the wire beside it.
- A Conduit Binder used on the gate's upper half links the lower half, which holds the load.
- A span that goes dead sounds every post on it, not only the one that paid. Payment can pass between two posts in the tick the power fails, and the post that paid may be the thing that broke.
- A span over 16 wires names no position, because no one wire is at fault; its message gives the limit. Ice blocks beside a wire count as iced.
- An alarm running when the world is saved finishes after the load, so its redstone never sticks.
- A post between a live span and a faulty one shows the fault, not the live blue, so its light matches its words.

### Task A6: Looks, playtest and handback

- [ ] **Step 1: Build** the approved gate and post models and the tracker's glass. Commit `feat: draw the tracker and fence upgrades`.
- [ ] **Step 2: Write** `tools/prepare_defense_touches_playtest.py` for the save "Defense Touches Check": creative, advancement popups off, difficulty preselected, and never overwriting a save. It holds a fenced yard with a gate, four faulty spans, a Sentinel light, a Wall Tracker on a bank that pays for it all, buttons for a zombie wave and an Architect, and a chest with a tracker, cells, a badge and a Binder.
- [ ] **Step 3: Run both gates,** `./gradlew architectVerify` and then `./gradlew architectMonkey`, in the background.
- [ ] **Step 4: Launch** `./gradlew runClientLab -PfdLabWorld='Defense Touches Check' --console=plain` in the background. Record the owner's unprompted account first. The owner checks the trails, sizes, friend dot, focus and feed; the gate with and without a badge; each fault light; the alarm on a shock and on a cut; and whether an Architect on the fence now feels dangerous but slowed.
- [ ] **Step 5: Fix** what the pass finds, each with a failing test first where a test can show it. Then dispatch the branch review and fix its real findings the same way.
- [ ] **Step 6: Hand back.** Mark 5a built in [sever-lash.md](sever-lash.md), add a section to both existing checkpoints, run both gates on the final head, and offer the PR.

---

# Part B: the Sweep Turret

### Task B0: Mockups and sound

- [x] **Step 1: Draw** in `docs/art/sweep-turret/` at 16 pixels per block, nothing smoothed:
  - the turret on a floor and a wall, front and side, with its lamp in each state, and the head turned and tilted;
  - **every module tier on it**, so Part C needs no new body;
  - the aiming laser, then one sweep across two zombies in three moments;
  - the range arc on the ground, while placing and after Show Range;
  - **the screen**, in the house colours, watching, firing, overheated and unpowered, and once with Part C's module slots, so the layout leaves room for them;
  - a base corner at dusk with a tracker, floodlight, fence, gate and turret.
- [x] **Step 2: Make the sounds.** `tools/generate_sweep_turret_sounds.py` synthesizes `servo.ogg` (a loop) and `lock.ogg` (the chirp), with deterministic output. Play both for the owner.
- [x] **Step 3: Record** the owner's rulings in **Status**. Tasks B1 to B5 use a placeholder cube.

### Task B1: Aim, choice, heat and wear

**Files:**
- Create: `defense/SweepAim.java`, `defense/TurretTargeting.java`, `defense/TurretHeat.java`, `defense/BarrelWear.java`
- Test: `src/test/java/com/frozendawn/defense/SweepAimTest.java`, `TurretTargetingTest.java`, `TurretHeatTest.java`, `BarrelWearTest.java`

**Interfaces:**
- Produces:
  - `SweepAim.inArc(Vec3 muzzle, float facingYaw, Vec3 point, double range, double halfArc): boolean`, with `RANGE = 16`, `HALF_ARC = 45`, and the vertical limit always 45;
  - `SweepAim.lead(Vec3 muzzle, Vec3 at, Vec3 perTick): Vec3`, where to aim so that a bolt at `BOLT_SPEED = 2` blocks a tick meets a body moving at `perTick`;
  - `enum TurretTargeting { CLOSEST, FIRST_SEEN, BIGGEST, STUNNED_FIRST }` with `pick(List<Candidate>): Optional<Candidate>` and `shot(List<Candidate>, int shot): Optional<Candidate>`, and `record Candidate(int id, double distance, long firstSeen, float maxHealth, boolean stunned)`;
  - `record TurretHeat(double heat, int lockout)`, where heat 1 is the limit, with `fireTicks(double celsius, boolean vacuum, int radiators): int`, `fire(int fireTicks, boolean cutoff)`, `rest(boolean vacuum, boolean cutoff)`, `overheated()`, `pastLimit()` and `COOL`;
  - `BarrelWear`, over an int from 0 to `WRECKED = 400`: `burn(int wear)`, `repair(int wear)`, `percent(int wear)`, and `stage(int wear)` from 0 (sound) to 3 (wreck).

- [ ] **Step 1: Write the failing tests.**
  - `theArcEndsAtFortyFiveDegrees`: 44 degrees is in and 46 is out, sideways and vertically, also for a facing of 180 (the yaw wrap).
  - `aFullCircleHasNoEdge`: with a half arc of 180, every bearing is in and 46 degrees up is still out.
  - `rangeEndsAtSixteen`: 15.9 is in, 16.1 is out.
  - `theLeadMeetsARunner`: a bolt aimed at a body crossing at 0.25 blocks a tick, 15 blocks out, passes within 0.3 blocks of it; a still body gets no lead.
  - `eachModePicksItsOwn`: one list of four candidates gives a different pick per mode, and a tie goes to the closest.
  - `everyOtherShotGoesToThePick`: with four candidates, 12 shots give the pick 6 and the others 2 each; with one candidate it gets all 12.
  - `coldAirBuysTime`: 160 ticks at 10 C and at 30 C, 280 at -95 C, 400 at -200 C and at -270 C.
  - `vacuumIsTheWorstAir`: 160 ticks at any temperature.
  - `radiatorsMultiply`: 1 radiator doubles and 2 triple, in air and in vacuum; 3 do no better than 2.
  - `theCutoffLocksItOut`: with it on, the 160th tick at 10 C starts the lockout; 120 `rest(false, true)` or 240 `rest(true, true)` clear it, and heat is then 0.
  - `withoutTheCutoffItClimbs`: heat passes 1 and keeps climbing at the same rate, with no lockout; one tick with the cutoff back on locks it out.
  - `twentySecondsWreckIt`: 399 `burn` leave it working and the 400th wrecks it.
  - `fourScrapsRepairIt`: each takes off 100 and never goes below 0; a wreck stays a wreck.
- [ ] **Step 2: Run** `./gradlew test --tests '*SweepAimTest*' --tests '*TurretTargetingTest*' --tests '*TurretHeatTest*' --tests '*BarrelWearTest*'` and expect it to fail.
- [ ] **Step 3: Implement.** `fire` adds `1.0 / fireTicks`. `rest` removes 1/160, or 1/320 in vacuum. During a lockout `rest` only counts down from 240, by 2 in air and 1 in vacuum. Compare with the limit through a small epsilon, so 160 additions reach it. Stage 1 starts at any wear and stage 2 at half.
- [ ] **Step 4: Run** it and expect it to pass.
- [ ] **Step 5: Commit** `feat: add the sweep turret's aim, targeting, heat and wear`.

### Task B2: The block, its trackers and its power

**Files:**
- Create: `block/SweepTurretBlock.java`, `block/SweepTurretBlockEntity.java`, placeholder blockstate and model, the block's loot table (it drops itself), lang
- Modify: `power/PowerNetworks.java` (load order, shed kind 13), `power/PowerLinkRules.java`, `client/PowerMonitorScreen.java`, `init/ModDataComponents.java` (`BARREL_WEAR`), the block, item, block entity and creative tab registries
- Test: `src/gameTest/java/com/frozendawn/defense/SweepTurretGameTest.java`

**Interfaces:**
- Consumes: Task B1; `WallTrackerBlockEntity.seen()`, `OrsaIdBadgeItem.carriedBy` (Part A).
- Produces: `SweepTurretBlockEntity` with `targets(): List<LivingEntity>`, `fixedAim(): boolean`, `isFiring()`, `heat()`, `wear(): int`, `cutoff()`/`setCutoff(boolean)`, `kills(): int`, `mode()`/`setMode(TurretTargeting)`, `facingYaw(): float`, `turn(int steps): boolean`, `armed()`/`setArmed(boolean)`, `placer(): Optional<GameProfile>`, `muzzle(): Vec3`; `SweepTurretBlock.STATUS`, with `wrecked` added to Ruling 10's five.

- [ ] **Step 1: Write the failing GameTests.**
  - `aPlacedTurretIsOff`: it draws 0 W, with the cutoff on; a sneaking empty hand arms it and it draws 2,000 W.
  - `itTargetsWhatItsTrackerSees`: a walking zombie at 10 blocks in the arc, off the centre line, becomes a target; with the tracker's link removed it does not.
  - `aStillMobIsDropped` after the next ping.
  - `itIgnoresTheBadge`: with a tracker, a walking survival player with a badge is not a target; without the badge, they are.
  - `peacefulArchitectsAreSpared`: with a tracker, an Architect with `isStunnable()` false is not a target; a zombie farther off is.
  - `stoneBlocksIceDoesNot`: behind stone or packed ice there is no target; behind ice there is.
  - `withoutATrackerItHoldsOneLine`: a still zombie on the line ahead is a target; one 10 degrees off it is not. An unpaid tracker counts as none.
  - `theLineIsATripwireForAll`: a survival player with a badge on the line is a target; a spectator or a creative player is not.
  - `turningMovesTheArc`: a zombie at 60 degrees becomes a target after two turns toward it; a wall turret refuses a fourth turn one way.
  - `itAsksForFortyKilowatts`: with a target, demand is 40,000 W from the next allocation, and that second takes 40 kJ from the bank.
  - `aRefusedTurretStarvesNothing`: on a 40 kW supply with no bank, it does not fire and keeps its target, `STATUS` changes once, and the tracker, a heater and a light stay powered.
  - `anUnloadedTrackerIsIgnored`: finding trackers loads no chunk.
  - `scrapRepairsTheBarrel`: one `superconducting_coil_scrap` takes a barrel from 50% to 75% and is used up; at 100% it is not used, and a wreck refuses it.
  - `aWornTurretStaysWorn`: broken and placed again, it has the same wear; a wreck drops no turret.
  - `aSavedTurretKeepsItsSettings`: a save and load keeps heat, lockout, wear, cutoff, armed, mode, facing, kills and placer, with no target and no bolts.
- [ ] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=sweepturret` and expect it to fail.
- [ ] **Step 3: Implement.** Follow `ArcFencePostBlockEntity` for the payment window and `FloodlightBlock` for placement and tracker lookup. Turrets take a new last rank in the allocation comparator. The item shows its barrel condition in the tooltip once worn.
- [ ] **Step 4: Run** it with `-PfdTests=sweepturret,walltracker,floodlight,arcfence,power` and expect it to pass.
- [ ] **Step 5: Commit** `feat: add the sweep turret block and its power`.

### Task B3: The bolts

**Files:**
- Create: `defense/TurretBolts.java`, `defense/TurretHits.java`, the damage type JSON, both advancement JSONs
- Modify: `block/SweepTurretBlockEntity.java`, `defense/SeverLash.java` and `defense/Sear.java` (`sear` opens to the package and takes a cap), `event/SeverLashDamageHandler.java`, the three damage tags, lang
- Test: `SweepTurretGameTest.java`, `src/test/java/com/frozendawn/defense/SearTest.java`

**Interfaces:**
- Consumes: Tasks B1 and B2.
- Produces:
  - `TurretBolts`, one per turret, not saved: `shoot(Vec3 from, Vec3 direction, double range, float damage)` and `tick(ServerLevel level, SweepTurretBlockEntity turret)`, which moves each bolt 2 blocks, hits each body on that stretch once per bolt, and ends the bolt at the first solid block or its range. Bolts are not entities. `DAMAGE = 1.2F`, `EVERY = 3`.
  - `TurretHits.allow(LivingEntity body, BlockPos turret, long now): boolean`, Ruling 21m's limit of two, where a turret holds its place on a body for 20 ticks after its last hit; and `TurretHits.lastTurret(LivingEntity body, long now): Optional<BlockPos>`, Ruling 20's 100 ticks.
  - `SeverLash.sear(LivingEntity target, int cuts, int capTicks)`. The Lash passes 1 and `Sear.MAX_TICKS`, so it is unchanged; a plain turret passes 1 and `Sear.SEARED_II_AT - 1`. The cap never shortens a burn already held.

- [ ] **Step 1: Write the failing tests.**
  - `itDoesEightASecond`: a high-health target at 5 blocks, and another at 15, each lose 8 health to `frozendawn:sweep_turret` over 20 firing ticks, give or take one bolt. Seared's own damage is not counted.
  - `itHitsARunner`: a zombie crossing the arc at 12 blocks takes at least 6 of the 8.
  - `anArchitectLastsFourSeconds`: a still, unarmoured 40-health body dies between 80 and 100 ticks after the first bolt lands. This pins the balance rule.
  - `aCrowdSharesTheGun`: with three targets spread across the arc, the pick takes about half the damage and the other two about a quarter each.
  - `aBoltStopsAtTheFirstBody`: of two bodies in line, one bolt hurts only the nearer, once; one beside the line or behind a wall is not hurt.
  - `aThirdTurretAddsNothing`: three turrets on one body do the damage of two, and the third's bolts still hurt a body behind it.
  - `itNeverPassesSearedOne`: true after 60 firing ticks from two turrets.
  - `theBadgeDoesNotStopABolt`: a badge carrier between the turret and its target is hurt.
  - `aShieldBlocksHalf`: a player facing the turret with a raised shield takes 0.6 a bolt.
  - `theLaserComesFirst`: no body is hurt in the 10 ticks after a first target is found, on a tracker or on the fixed line.
  - `aLostTargetStopsTheFire`: discarding the only target stops new bolts that tick, and demand is 2,000 W at the next allocation.
  - `itOverheats`: with the cutoff on, `STATUS` is `overheated` after `fireTicks` firing ticks for the temperature at the turret, demand is 0, and no bolt leaves for 120 ticks.
  - `withoutTheCutoffItWrecksItself`: a turret at the limit with the cutoff off keeps firing for 400 ticks, then `STATUS` is `wrecked`, demand is 0 for good, and it never fires or arms again.
  - `aBurnDeathCounts`: a body that dies of Seared 40 ticks after a hit adds one kill; one that dies 120 ticks after does not.
  - `friendlyFireIsAwarded` to the placer hit by their own turret and to no one else.
  - `fourTurretsMakeAPerimeter`: four armed turrets by one placer on one network award it; three do not.
- [ ] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=sweepturret` and expect it to fail.
- [ ] **Step 3: Implement.** Read a target's speed from its position a tick ago, since a player's `getDeltaMovement` is not kept on the server. Read the air as `SfrControllerBlockEntity` does, at the open cell in front of the turret, once per payment window, and vacuum from `CombustionAtmosphere.canBurnAt`.
- [ ] **Step 4: Run** it with `-PfdTests=sweepturret,severlash` and expect it to pass.
- [ ] **Step 5: Commit** `feat: fire the sweep turret's bolts`.

### Task B4: Ice and coolant

**Files:**
- Create: `defense/TurretCoolant.java`
- Modify: `defense/LashWorldEffects.java`, `defense/TurretBolts.java`, `block/SweepTurretBlockEntity.java`
- Test: `SweepTurretGameTest.java`

**Interfaces:**
- Consumes: `PowerNetworks.coolantRadiators(level, port)`, `ReactorRadiatorBlock.sink` and `publish`.
- Produces: `LashWorldEffects.melt(ServerLevel level, ServerPlayer actor, BlockPos pos, long now): boolean`, which removes snow, ice or frosted ice and nothing else. It shares the Lash's permission check, refusal memory and last-wall exemption, moved into helpers that `land` also calls; `TurretCoolant.radiators(ServerLevel level, BlockPos turret): List<BlockPos>`, the working ones only.

- [ ] **Step 1: Write the failing GameTests.**
  - `itShootsThroughYourIceWall`: a target behind one layer of ice is hurt, and only the ice the bolts struck is gone.
  - `itBurnsNothingElse`: planks, wool, packed ice and stone in the line are unchanged after 60 firing ticks, and nothing is on fire.
  - `protectedGroundIsNotMelted`: with block breaking refused for the placer's profile, the ice stays and a target in the open is still hurt.
  - `aCommandPlacedTurretStillFires`: with no placer, it hurts its target and throws nothing.
  - `radiatorsBuyTime`: after 80 firing ticks, one radiator leaves half the heat of none, and two leave a third.
  - `aBuriedOrHotRadiatorDoesNotCount`: one with no open outdoor face, or a High-Temperature one, leaves the heat as with none.
  - `radiatorsGlowOnlyWhileItFires`.
  - `onePortCoolsOneTurret`: the first in position order.
- [ ] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=sweepturret` and expect it to fail.
- [ ] **Step 3: Implement,** with the actor from `FakePlayerFactory`, which never receives advancements. Look the radiators up once per payment window.
- [ ] **Step 4: Run** it with `-PfdTests=sweepturret,severlash,lash,reactor` and expect it to pass, with no Lash test edited.
- [ ] **Step 5: Commit** `feat: let the turret melt ice and take coolant`.

### Task B5: The screen

**Files:**
- Create: `block/SweepTurretMenu.java`, `client/SweepTurretScreen.java`, `network/SweepTurretViewPayload.java`
- Modify: `block/SweepTurretBlock.java`, `block/SweepTurretBlockEntity.java`, `init/ModMenuTypes.java`, the screen and payload registries, lang
- Test: `src/gameTest/java/com/frozendawn/defense/SweepTurretMenuGameTest.java`, `src/test/java/com/frozendawn/network/SweepTurretViewPayloadTest.java`

**Interfaces:**
- Consumes: Task B2's setters; `TrackerDot` (Part A).
- Produces:
  - `SweepTurretMenu` with synced status, armed, mode, facing, heat, lockout, seconds of fire, cutoff, barrel percent, air temperature, vacuum, watts drawn, watts needed, kills, whether the boot is due, and `Reason`;
  - button ids `ARM = 0`, `MODE = 1` to `4`, `TURN_LEFT = 5`, `TURN_RIGHT = 6`, `SHOW_RANGE = 7`, `CUTOFF = 8`, `BOOTED = 9`;
  - `enum Reason { NONE, OFF, NO_LINK, OVERHEATED, NO_POWER, FIXED_AIM, NO_TARGET }`;
  - `record SweepTurretViewPayload(BlockPos turret, List<TrackerDot> dots, int target)`, bearings from the turret's facing, `target` -1 for none, sent every 5 ticks to players with that screen open.

- [ ] **Step 1: Write the failing tests.**
  - `payloadRoundTrips` (unit), with no dots and with 64.
  - `eachButtonDoesOneThing`: every id changes its own setting and no other; an unknown id changes nothing.
  - `tooFarAwayDoesNothing`: a player 9 blocks off cannot press a button, and their screen closes.
  - `theReasonIsTheFirstThatApplies`: a table over the seven reasons, in the order off, no link, overheated, no power, fixed aim, no target, none.
  - `theBootIsDueOnce`: due after placing, not after `BOOTED`, and due again once a refused turret is paid. Arming, disarming and a reload do not bring it back.
  - `aWreckHasNoScreen`: an empty hand on one names it in the action bar and opens nothing.
  - `aBinderDoesNotOpenIt`.
- [ ] **Step 2: Run** `./gradlew test --tests '*SweepTurretViewPayloadTest*'` and `./gradlew gameTestQuick -PfdTests=sweepturretmenu`; expect them to fail.
- [ ] **Step 3: Implement** to `mockup-screen.png` and `mockup-boot.gif`, following `PowerMonitorMenu` for wide values and `MonitoringTerminalScreen` for the boot and its sound. Any key or click skips the boot, stops its sound and sends `BOOTED`, as does closing the screen. The four mode buttons are greyed out on a fixed aim.
- [ ] **Step 4: Run** both and expect them to pass.
- [ ] **Step 5: Commit** `feat: add the sweep turret's screen`.

### Task B6: Body, bolts, range arc and sound

**Files:**
- Create: `client/SweepTurretRenderer.java`, `client/SweepBoltClient.java`, `client/TurretRangeOverlay.java`, `network/SweepAimPayload.java`, `network/SweepBoltPayload.java`, the approved model and textures
- Modify: `client/ClientEvents.java`, `init/ModSounds.java`, `sounds.json`, the payload registry, lang (subtitles)
- Test: `src/test/java/com/frozendawn/network/SweepTurretPayloadsTest.java`

**Interfaces:**
- Produces, both sent to players tracking the turret's chunk:
  - `record SweepAimPayload(BlockPos turret, float yaw, float pitch, float length, float heat, int flags)`, flags `FIRING = 1`, `LASER = 2`, `VACUUM = 4`, `PAST_LIMIT = 8`, each tick while the turret has a target;
  - `record SweepBoltPayload(BlockPos turret, Vec3 from, Vec3 direction, float range)`, one per bolt. The client flies it at 2 blocks a tick and ends it at the first solid block.
- The fixed line is drawn by the client from the synced block entity, with no payload.
- Sound events under `block.sweep_turret`, from the oggs Task B0 made: `fire` (three takes), `servo` and `warning` (loops), `lock`, `hit`, `fire_stop` and `overheat`.

- [ ] **Step 1: Write the failing test** `payloadsRoundTrip`: every field of both survives, with all four flags set and with none.
- [ ] **Step 2: Run** `./gradlew test --tests '*SweepTurretPayloadsTest*'` and expect it to fail.
- [ ] **Step 3: Implement** to the approved mockups: body C, its lamp states, its three stages of barrel damage and the wreck, the laser, the red bolts with their sparks, and the range arc. The gun turns to each target and does not swing from side to side while it fires. With no aim payload for 5 ticks, the servo and warning stop and the head returns to centre. The Lash's beam and hum are not touched or reused.
- [ ] **Step 4: Run** it and expect it to pass. How it looks and sounds needs the owner's check in Task B7.
- [ ] **Step 5: Commit** `feat: draw and sound the sweep turret`.

### Task B7: Playtest and handback

- [ ] **Step 1: Write** `tools/prepare_sweep_turret_playtest.py` for the save "Sweep Turret Check", under the same rules as Task A6. It holds a fenced base with a gate, a tracker and an armed turret on a network that pays for it; buttons for a zombie wave, one Architect and three Architects; a cooled turret; one behind an ice wall; one with no tracker; one with the cutoff off and its barrel nearly gone; one on a bank too small to fire it; and a chest with a badge, a Binder, coil scrap and spare turrets.
- [ ] **Step 2: Run both gates** in the background, as in Task A6.
- [ ] **Step 3: Launch** the client on that save in the background. Record the owner's unprompted account first. The owner checks:
  - the body, lamp, laser, bolts, range arc and sounds, and the two loops again after a rejoin;
  - the screen and its boot: readable at a glance, every button, every reason line;
  - the barrel burning out, a repair, and the wreck;
  - **balance:** whether one Architect against one turret still feels like a threat, and three against a full base;
  - in survival, with and without the badge, standing still, in the line of fire, and across the fixed line;
  - that the handheld Lash looks and sounds as before.
- [ ] **Step 4: Fix** what the pass finds, then the branch review, as in Task A6.
- [ ] **Step 5: Hand back.** Mark 5b built in [sever-lash.md](sever-lash.md), add `docs/sweep-turret-checkpoint.md` with the damage numbers the owner settled on, run both gates on the final head, and offer the PR.

---

# Part C: turret modules

### Task C1: The rules

**Files:**
- Create: `defense/TurretModules.java`
- Test: `src/test/java/com/frozendawn/defense/TurretModulesTest.java`

**Interfaces:**
- Produces: `record TurretModules(int beam, int sensors, int mount)` with `NONE`, `valid()`, `damage(): float`, `searCuts(): int`, `searCap(): int`, `meltsPackedIce()`, `range(): double`, `holdTicks(): int`, `halfArc(): double`, `fireWatts(): int`.

- [ ] **Step 1: Write the failing tests.**
  - `whatFits`: all 27 combinations of tiers 0 to 2 are valid. A tier III or a negative one is not.
  - `eachTierDoesWhatItSays`: bolt damage 1.2, 1.5 and 1.8; sear cuts 1, 1 and 3, with Seared II only at tier II and never Seared III; range 16, 20 and 20; hold 0, 0 and 200; half arc 45, 90 and 180.
  - `powerRisesTenPerTier`: 80,000 W with none, 110,000 W with II and I, 140,000 W with everything.
- [ ] **Step 2: Run** `./gradlew test --tests '*TurretModulesTest*'` and expect it to fail.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run** it and expect it to pass.
- [ ] **Step 5: Commit** `feat: add the turret module rules`.

### Task C2: The items, the slots and their effects

**Files:**
- Create: `item/TurretModuleItem.java`, item models, lang
- Modify: `block/SweepTurretBlock.java`, `block/SweepTurretBlockEntity.java`, `block/SweepTurretMenu.java`, `client/SweepTurretScreen.java`, `defense/TurretBolts.java`, `defense/LashWorldEffects.java`, the item and creative tab registries
- Test: `src/gameTest/java/com/frozendawn/defense/TurretModulesGameTest.java`

**Interfaces:**
- Consumes: Task C1.
- Produces: three slots, one per kind, holding up to two; `SweepTurretBlockEntity.modules(): TurretModules`; a trailing `boolean packed` on `LashWorldEffects.melt`, true only for Beam II. Task B3's `SeverLash.sear` already takes the cuts and the cap.

- [ ] **Step 1: Write the failing GameTests.**
  - `theSlotsRefuseTooMuch`: by click and by shift-click, a third kind and a second tier II both stay in the player's inventory.
  - `modulesDropWhenItBreaks`, each exactly once, from a wreck too, and are kept by a save and load.
  - `beamTwoSearsOneDeeper`: Seared II after 60 firing ticks and no deeper, and an unarmoured 40-health body still lasts at least 50.
  - `beamTwoMeltsPackedIce`: it targets through packed ice and the first bolt melts what it strikes; without the module there is no target. Blue ice stops it.
  - `sensorsReachTwenty`: a zombie at 19 blocks is a target with Sensors I and not without, on a tracker and on the fixed line.
  - `sensorsTwoHoldsAStillTarget` for 200 ticks after the last ping that saw it, and not for 220.
  - `aFullMountTurnsAllTheWay`: a zombie directly behind is a target with Mount II and not with Mount I.
  - `pullingAModuleMidFire`: range and arc follow at once, watts at the next allocation, and the module is in the player's inventory once.
- [ ] **Step 2: Run** `./gradlew gameTestQuick -PfdTests=turretmodules` and expect it to fail.
- [ ] **Step 3: Implement.** A saved Part B turret has no modules tag and loads as `NONE`.
- [ ] **Step 4: Run** it with `-PfdTests=turretmodules,sweepturret,severlash,lash` and expect it to pass, with no Lash test edited.
- [ ] **Step 5: Commit** `feat: add the turret's upgrade modules`.

### Task C3: Looks, playtest and handback

- [ ] **Step 1: Build** the approved module parts into the renderer and the slots into the screen. Commit `feat: draw the turret's modules`.
- [ ] **Step 2: Write** `tools/prepare_turret_modules_playtest.py` for the save "Turret Modules Check", under the same rules as Task A6: a row of turrets, one per module tier and one fully fitted, each with its own lane and Architect button, and a chest of modules.
- [ ] **Step 3: Run both gates** in the background, then launch the client on that save. The owner checks that each tier reads at 10 blocks, that each upgrade is felt, and that a fully fitted turret still loses to a determined attack.
- [ ] **Step 4: Fix** what the pass finds, then the branch review, as in Task A6.
- [ ] **Step 5: Hand back.** Mark 5c built in [sever-lash.md](sever-lash.md), update the turret's checkpoint, run both gates on the final head, and offer the PR.
