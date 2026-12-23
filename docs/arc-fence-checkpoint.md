# Arc fence checkpoint

## Slice 4, built: 2026-12-17

- **Worktree and branch:** `/Volumes/SSD/Work/frozen-dawn-arc-fence`, branch `feat/arc-fence`, cut from `feat/maeve-director` at b327d6d1 (the plan's merge, PR 194). Not merged.
- **Plan:** [arc-fence-plan.md](arc-fence-plan.md). The slice table is in [sever-lash.md](sever-lash.md).

Built, creative tab and `/give` only, with no recipe, loot or world generation:
- **`block/ArcFencePostBlock` and `ArcFencePostBlockEntity`:** a 500 W grid load bound with the Binder (range 16). It pays while a span it bounds is intact, plus 1 kW for each shock in the second before. Its insulators glow pale cyan while a span it bounds is live.
- **`block/ArcFenceWireBlock`:** three copper strands that connect like iron bars and stack.
  - Its blockstates are `LIVE` and `ICE` 0 to 3.
  - It shocks what touches it while live.
  - It ices in snowfall, and a pickaxe or shovel clears it.
- **`defense/ArcFenceSpans` and `ArcFenceGrid`:** spans of up to 16 wires between posts. A span is live when it is intact and any of its posts is paid. Water, an ice-family block (the `frozendawn:arc_fence_shorts` tag) or `ICE` 3 shorts it.
- **The shock:** `ArcFenceWireBlock.shock` and `defense/ArcFenceContact`.
  - It deals 4 armor-piercing damage (`frozendawn:arc_fence`), knockback 0.6 and Slowness II for 60 ticks, at most once every 10 ticks per body.
  - It stuns an Architect for 40 ticks through `ArchitectEntity.stunFor`, the one Architect change (Ruling 6).
- **`defense/ArcFenceIcing`:** Ruling 7, plus the heater ruling below.
- **Client:** `client/ArcFenceHum`, the hum within 8 blocks of live wire, and `client/ArcFenceZapClient`, the zap's bolt (`defense/ArcFenceBolt`, `network/ArcFenceZapPayload`).

Commits after the plan:
- 7d01ff33: mockups, hum and zap.
- 5f42e875, 4038b8bc, d51ff097, 5d28fed2: Tasks 1 to 4.
- 4258f3f7: the playtest save.
- c351c8af, 54ea90b5, b63ff6ff: the fixes from the visual pass.
- 0507a648: the review fixes.

### Verification
- **Unit tests:** `ArcFenceSpansTest` and `ArcFenceBoltTest`.
- **GameTests:** `ArcFenceGameTest`, `ArcFenceShockGameTest` and `ArcFenceIceGameTest`. Each weather test runs in a batch of its own and puts the weather back.
- **Gates on 5d28fed2:** `architectVerify` ran 1500 GameTests, with all 1182 required Architect cases verified. `architectMonkey` ran 2000 GameTests, with 500 stress cases passed. Both are run again on the final head before the PR.
- **Playtest save:** "Arc Fence Check".
  - It is prepared by `python3 tools/prepare_arc_fence_playtest.py --source <level.dat> --destination "run-lab/saves/Arc Fence Check"` and opened with `./gradlew runClientLab -PfdLabWorld='Arc Fence Check' --console=plain`.
  - It is in this worktree's `run-lab/saves` and is git-ignored.
  - It holds a two-high ring with posts every 5 blocks, with zombies and Architects on buttons.
  - It holds a wet span with flood and drain buttons, beside a dry twin.
  - It holds a snowy-plains span with snow, fast random ticks and a heater on buttons.

### Owner's visual pass, 2026-12-17 (verbatim)
- **On the audio:** "keep the buzzing sound, but not the other like cracking ish nose?"
  - The random arc crackle had been added at the owner's request during Task 3. It was removed in c351c8af, and the hum stays.
- **On the rest:** "Rest looks good", then "LOL just one issue. architects are too smart and just build over it".
  - Architects scaffolded over the fence. The owner chose to arc to them. Fixed in 54ea90b5, with a failing GameTest first (`liveWireArcsToANearbyArchitect`).
  - On the fix: "fence holds".
- **"improve the texture for the zap. like i want a actual zap or something".**
  - A zap mockup (`docs/art/arc-fence/mockup-zap.png`) offered style A, one bolt, and style B, three bolts and a flash. The owner chose A ("do A").
  - Built in b63ff6ff, with `ArcFenceBoltTest` first. On the build: "Looks good".

### Rulings made during the build, for the owner to review
- **Creative and spectator players are never shocked.** The lab save has a Survival button.
- **The shock pierces armor:** `frozendawn:arc_fence` is in `bypasses_armor`.
- **How bodies touch the wire:**
  - Mobs touch through `entityInside`.
  - Players touch through a per-level tick scan. Test players never fire `PlayerTickEvent`, and a player leaning still sends no move packets.
- **A span's payer is its lowest-position paid post.** That post's next allocation carries the 1 kW per shock.
- **The post's collision shape is 6 texels wide (5 to 11).**
- **Heater de-icing (owner, 2026-12-17):** "Draws 1 kW to de-ice".
  - A Resistive Heater with iced or icing wire within 4 blocks asks its grid for a flat 1 kW on top of any room heating. The grid pays it before room heating.
  - On a second it is paid, it lowers nearby ice a step per random tick and lights.
  - A heater with no fence near it is unchanged.
- **Live wire arcs to an Architect within 1 block (owner, visual pass).** This applies whether or not it touches, so one scaffolding up beside the fence is shocked and held. Players and other mobs must still touch the wire. (Changed 2026-12-22 on `feat/defense-touches`: the arc now rests between shocks, and hostile mobs are arced to within half a block; see rulings 9a and 9b of `docs/base-defense-plan.md`, Part A.) NoAI Architects are left alone.
- **No ambient crackle (owner, visual pass).** The hum alone plays near live wire.
- **The zap's bolt (owner's style A):**
  - It runs from the strand nearest the body to its chest, follows the body for 3 ticks, and ends in sparks.
  - It is drawn unlit and casts no light.
  - It replaces the server's spark burst.

### Deferred
- **Maeve, slice 6:**
  - Architects shorting a span with thrown ice or debris.
  - The Blind Architect hearing the hum and routing round the fence.
  - Architects learning the fence rather than meeting the arc.
- **The recipe**, in a later slice.
- **Fence breaking:** wire and posts take no damage from shocks, ice or Architects.

### Opus branch review, b327d6d1..b63ff6ff
Opus was chosen because the branch touches the Architect, adds a grid load and a client payload, and merges into the long-lived `feat/maeve-director`.

**Fixed in 0507a648, each with a failing GameTest first except the hum:**
- **The arc hurt peaceful Architects.** A Hearth resident, assessor, Master Architect visual or aggregate child within 1 block of live wire took 4 damage every 10 ticks without touching it. The arc now reaches only Architects the stun would hold (`ArchitectEntity.isStunnable`, the same exclusions as `stunFor`). Touching the wire still shocks anything. Test: `theArcSparesAHearthResident`.
- **The fence's scans could load chunks.** A heater's de-icing scan (each second), the wire's heater check and the Architect arc scan (each tick) read blocks up to 4 blocks round. At the loaded area's edge, those reads loaded a neighbouring chunk on the main thread. They now skip unloaded positions, and the arc ignores Architects whose chunk does not tick entities. Test: `theFenceScansLoadNoChunk`.
- **The hum could stop for the rest of a session.** The sound engine drops a sound on disconnect, or never starts it without a free channel, and does not stop the instance. The hum waited for that instance to stop, so after a rejoin live wire never hummed again. It now asks the engine whether the hum is playing. There is no headless test for this; to check by hand, leave the world, rejoin and stand by live wire.

**Deferred minors:**
- **A de-icing heater looks like a working heater.** It lights, its screen shows heating, and the Blind Architect hears it as a running machine. This follows from its real 1 kW draw; it is for the owner to confirm.
- **A room loses up to 1 kW when its heater is also de-icing.** If that heater is near its power limit, the room planner does not hand the 1 kW to another heater in the room. Fix: subtract `deIceWatts()` from the planner's per-heater cap.
- **Free power at the edge of loaded chunks.**
  - A post whose chunk is loaded but not ticking keeps its last `paid`. Its wire in a ticking chunk stays live without a bill.
  - After a reload, wire saved live stays live for up to 20 ticks before the first refresh.
  - Fix: clear `paid` when the post has missed a tick.
- **`ArcFenceGrid`'s payer map keeps broken wire positions.** This costs only memory. Fix: remove the position in the wire's `onRemove`.
- **`snowIcesOpenWire` and its siblings leave their test area's biome snowy plains,** as `TrackerTouchesGameTest` already does. A later test placed there inherits it.

## Slice 5a, fence upgrades, built: 2026-12-22

Built with the tracker half on `feat/defense-touches`, from Part A of [base-defense-plan.md](base-defense-plan.md). The save, the review and the tracker half are in [proximity-tracker-checkpoint.md](proximity-tracker-checkpoint.md).

- **Gate:** two blocks high. While it is paid, only someone carrying an ORSA ID Badge can open it.
- **Fault lights:** a post shows and says what is wrong with its span: iced, wet, dead or too long.
- **Alarm:** a shock or a span going dead sounds it and lights linked Sentinel floodlights.
- **Arcs:** live wire arcs to hostile mobs within half a block, and rests 1 to 2.5 seconds between arcs at an Architect that is not touching. No Architect class was edited.

### Owner's visual pass, 2026-12-22 (verbatim)
- "normal zombies dont get hurt by the fence?" A zombie that stopped against a post never touched the wire. Fixed in e25a9711.
- "architects now 100% of the time die to the fence, is it at all possible for a chance for a architect to actually go over it?" The arc now rests. In a test of lone Architects against a two-high fence, 26 of 72 got over.
- "also i cant open the fence when the gate is on? is that intended?" It is: it needs the badge.
- **Fault lights:** "iced, dead, over 16 all reported correctly". **Alarm:** "good".

### Deferred minors from the branch review
- The gate ignores a Conduit Binder in the offhand and swings instead of linking.
- Breaking a post while its alarm sounds leaves its Sentinel lights on for about a second.
- The end of an alarm is not marked for saving, so up to 5 seconds of it may replay after a reload.
- `ArcFenceContact` scans every tick even with no fence in the world. The cost is not measured.
- An upper gate half with no lower half, which only a command or an editor can make, throws when used.
