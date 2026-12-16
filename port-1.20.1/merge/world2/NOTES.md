# World2 — cellular jungle dungeon, hive nest verification, plants2/WIAJ, leaves layer, machine configs, overpressure

Slice package: `com.hbm.port.world.world2` (plus `com.hbm.port.api.tile.IOverpressurable` and
`com.hbm.port.machine.rbmk.RbmkOverpressure`). Base commit of this worktree: `0e2b1dc3d`.

## Merge calls

* `World2Registration.register(IEventBus)` is guarded and the class self-registers from
  `FMLConstructModEvent` (`@Mod.EventBusSubscriber`, bus MOD), so this worktree needs **no**
  `HbmPort.java` edit. At merge, either keep the self-registration or add
  `World2Registration.register(modEventBus)` to `HbmPort`; the guard makes a second call a no-op.
* `World2Events` (Forge bus) is auto-subscribed like the other slices: it drives
  `TimedGenerator.automaton(level)` on every server level tick START (the original
  `ModEventHandler` call), clears the static queue on server stop, and registers
  `/hbmreload [machines|config]`.
* Data files added (no shared-file edits): configured/placed features `jungle_dungeon` and
  `legacy_{foxglove,nightshade,tobacco,weed,reeds}`, placed `legacy_reeds_river` /
  `legacy_reeds_beach`, biome modifiers `jungle_dungeon`, `plants_{foxglove,nightshade,tobacco,weed,reeds_river,reeds_beach}`,
  biome tags `#hbm:has_{jungle_dungeon,foxglove,nightshade,tobacco,reeds_river,reeds_beach}`,
  `leaves_layer` blockstate/item model and eight block models. The `waste_leaves` texture is
  reused byte-identically (verified by hash against the original).
* Overlay the ten `merge/world2/lang_*.json` fragments on the matching locales. Only new keys:
  `block.hbm.leaves_layer` (Fallen Leaves family), all 94 original `cannery.*` keys, and
  `config.hbm.jungle_dungeon_spawn`. 96 keys per locale; locales missing an original string fall
  back to the en_US original value exactly as the 1.7.10 pack did.
* One pre-existing test was updated because this slice removes its pinned absence:
  `Jungle2GameTests.stillBlockedAbsences` now asserts `hbm:jungle_dungeon` is present with type
  `World2Registration.JUNGLE_DUNGEON_FEATURE` (its other pins — 3 corrupted configs, aberrator gun
  present, spikes block absent — are unchanged). No other existing test was edited.

## Feature table

| Feature | Status | Where / exact values |
|---|---|---|
| Cellular jungle dungeon (`CellularDungeonFactory.jungle`, 5×5, 25×25, 700 tries, 6 branches; 10 plain + 15 themed rooms) | done | `world/world2/dungeon/*`, palettes 2/116/2, seeded composition test |
| `TimedGenerator` FIFO + 10 ms automaton + nested jobs | done | `dungeon/TimedGenerator.java`, driven from `World2Events.onLevelTick` START |
| Jungle feature (3 floors y 20/24/28 + deco_titanium×3/redstone marker, `4.23_jungleDungeonSpawn` default 2000) | done | `JungleDungeonFeature`, `HbmConfig.jungleDungeonSpawn()` (negative → `setDefZero` 1000, 0 = disabled) |
| Hive nest loot/generator | verified complete, no code change | Port already had `GlyphidHive.generateSmall` case 3 (skull/bones/hive-loot) + `POOL_PILE_HIVE` (23 entries, weight 197); pinned by test 6 |
| Plants2 blocks/items/recipes | verified complete, no code change | 20 blocks + 3 items; `plants2_*`, `cigarette` ×16, `rail_wood` ×16, liquefactor/crystallizer willow recipes all present (test 8) |
| Bobmazon plant offers | verified complete, no code change | Standard plants at source 10–15 with original caps/ratings; catalogs 34/55, 0 skipped (test 8/12 pin the exact rows) |
| Plant worldgen (`HbmWorldGen.generateFlowers` branch) | done | `legacy_flowers` feature (64 attempts, ±8/±4 jitter, grass-below + `canSurvive`), chances 16/8/8/64/4/8, biome tags |
| WIAJ canning scenes (all 8 canneries) + `Jars` (10 keys) | done (headless data) | `world/world2/wiaj/*`; willow 100+15 actions, all panels/keys/geometry exact; client GUI/renderer not ported |
| `leaves_layer` | done | `LeavesLayerBlock` (LAYERS 1..8 = meta+1, shape layers/8, collision (layers−1)/8, hardness 0.1, no drops/loot) |
| `leaves_layer` falling from `waste_leaves` | done (pre-existing port code now resolves) | `WasteLeaves.randomTick` 1/30 drops falling layers-1 entity (time 2, no item) — pinned by test 9 |
| `IConfigurableMachine` for ICF (`icfLaser`) | done | Mutable statics `capacitorPower=2_500_000`, `turboPower=5_000_000`; `MachineDynConfig` entry `icfLaser` with original keys; `/hbmreload machines` re-reads |
| `IConfigurableMachine` for hydrotreater | absent in original (verified) | `TileEntityMachineHydrotreater` does not implement the interface and has no config entry; test 10 pins the absence |
| `IOverpressurable` + RBMK meltdown pipe event | done | `api/tile/IOverpressurable`, `RbmkOverpressure` (remove `min(links/5,100)` nodes with BEs; overpressurable receivers get `explode`, others deleted + radius-5 no-fire explosion), boiler `onMelt` collects steam nets |
| Refinery overpressure callback | done | `RefineryEntity` implements `IOverpressurable`; `explode` sets exploded+onFire (pollution2 state machine now reachable in gameplay) |
| Fluid tank overpressure callback | done | `MachineFluidTankEntity.explode()` sets `hasExploded` + `onFire` from `FT_Flammable`; persisted |

## Generation and formula details

### Cellular dungeon

* Factory: `new JungleDungeon(5, 5, 25, 25, 700, 6)`; ten plain `JungleDungeonRoom` instances,
  then Arrow, ArrowFire, Fire, Magic, Mine, Pillar, Poison, Rad, Rubble, Slowness, Spiders,
  Spikes, Weakness, Web, Zombie in source order. Palette: floor brick+cracked (2), wall
  50×(brick+cracked) + glyph metas 0..15 (116), ceiling brick+cracked (2).
* Composition is the original recursive `addRoom`: centre cell (12,12) with `UNKNOWN` door,
  `rec > tries` guard, occupied-cell random-direction retry, daisy-chain gate, then `branches`
  (6) recursive attempts per placed room. Rooms are placed at `(dx*(width-1), y, dz*(width-1))`
  relative to the centre-shifted origin (`x -= dimX*width/2`).
* Base room: floor at y, air y+1..y+height−2, ceiling at y+height−1, walls at y+1 with a 1×2
  door. Jungle room overrides (all deferred through `TimedGenerator`): main job rolls
  `world.rand.nextInt(50)` — <5 lava-floor patch (3×3 of cracked/lava/lava), <10 jungle crate at
  `1+rand(width-1)`, <20 floor-hole attempt (3×3 fragile punch when the cell below y−4 is
  brick/trap and the cell at y−1 is air, setting the shared `hasHole`); walls use 3×3 doors.
* Themed rooms keep their original delayed patterns: Arrow/ArrowFire/Poison queue a second job
  (double delay), wall traps at y+1..3 (Arrow, 12) or y+2 (ArrowFire/Poison, 4/12); Fire/Pillar
  8-ring floor/ceiling at y+4; Magic/Rad one random inner-floor trap; Mine 1/3, Slowness/
  Weakness 1/2, Web 1/3 over the inner 3×3 floor; Rubble/Spiders ceiling centre (y+4);
  Spikes/Zombie floor centre. Trap ordinals map through the port `meta` property
  (FALLING_ROCKS 0 … SPIDERS 14).
* The trailing circle job (queued after every floor) punches `brick_jungle_circle` into a random
  occupied room centre only when `hasHole` is false, then resets `hasHole`. Because the three
  floors share the singleton cell arrays and all writes are timed jobs, the circle jobs read the
  last composed map — the original shared-state quirk, preserved and documented in test 4.
* Feature gate (original `HbmWorldGen`): jungle biomes only, `spawn > 0 && rand.nextInt(spawn) == 0`
  with `spawn` from `4.23_jungleDungeonSpawn` (config default 2000; negative values fall back to
  the original `CommonConfig.setDefZero(value, 1000)`). Floors at y 20, 24, 28 use the level
  global random; the surface marker is 3× `deco_titanium` + 1× `redstone_block` at
  `WORLD_SURFACE_WG`.

### Hive nest (verification)

`GlyphidHive.generateSmall` case 3 already implements the original three-way roll: skeleton
skull (random rotation), `deco_loot` + `lootBones` (roll 1, ignores the loot flag), or — only
with `loot=true` — `deco_loot` + `lootGlyphidHive` (roll 2), else hive wall. `POOL_PILE_HIVE`
keeps all 23 original entries at weight 197 (iron 1–3 w10 … experience bottle 1–3 w5); entries
whose items do not exist in the port (`ammo_g40_he`, `bottle_nuka`, `bottle_quantum`) stay in the
definition and renormalise out at roll time, like every port loot pool. No hive code changed in
this slice; test 6 pins the pool table and all four generateSmall branches (220 wall/9 piles at
rolls 1–2, 199/21/9 at roll 0, 229 wall with `loot=false`).

### Plants2 / WIAJ

* Blocks/items/recipes: the plants2 slice already ported all 20 blocks and 3 items with the
  original support/growth/drop rules, the eleven `plants2_*` recipes, and the liquefactor +
  crystallizer willow rows. This slice verifies the three recipes the plants2 notes listed as
  blocked: `cigarette` ×16 and `rail_wood` ×16 now exist in the port data (their items/blocks
  were registered by later slices), and the crystallizer `mustardwillow_to_cadmium` row is present.
  No recipe JSON was added or changed.
* Bobmazon: the standard catalog already carries the six plant offers at source indices 10–15
  (`jungle_sapling` 12¢/9, foxglove 16¢/5, tobacco 16¢/9, nightshade 16¢/3, weed 4¢/10,
  CD0 64¢/8 NUCLEAR) with the original prices and ratings. Catalog totals are unchanged (see
  Counts): standard 34 offers / 0 skipped / 11 pages / 1496 caps, special 55 / 0 / 18 pages / 623 caps.
* Worldgen: the original `generateSurface` flower branch is expressed as a `legacy_flowers`
  feature plus biome tags — Forest-family 1/16 foxglove, dark forest 1/8 nightshade, jungle 1/8
  tobacco, any overworld 1/64 weed, river 1/4 and beach 1/8 reeds — all at `vegetal_decoration`
  with `in_square` + `random_offset` ±8 + `WORLD_SURFACE_WG` + `biome`. The feature body is the
  1.7.10 `WorldGenFlowers` loop (64 attempts, `±8`/`±4` jitter, air + grass below + `canSurvive`).
  This preserves the original interaction quirk that reeds never place: the generator requires
  grass below while `BlockReeds` requires water below.
* WIAJ: every cannery script (Firebox, Stirling, Centrifuge, SILEX, FoundryChannel, Crucible,
  Willow + the shared `CanneryBase` colours) is ported as headless data — same world sizes,
  scenes, actions, waits, panel positions/widths/orientations/colours, actor NBT and
  `ActionUpdateActor` progressions. `Jars` keeps the original ten registrations in order
  (firebox, stirling, stirling_steel, gascent, FEL, SILEX, foundry_channel, crucible,
  plant_item MUSTARDWILLOW, plant_flower CD0) mapped onto the flattened port ids.
  The Willow script is 100 actions (scene 0) + 15 actions (scene 1) with panels
  `cannery.willow.0`…`9` in order, including the `= CD0 x1 + mustardwillow x3-6` formula panel;
  driving it to completion leaves CD0 at (2,2,2), air at (2,3,2), dirt at (2,1,2) and water at
  (2,1,1). The client `GuiWorldInAJar`/actor GL renderers and `FauxWorld` are not ported
  (client-only; see Deviations).

### Misc world/visual + configs + overpressure

* `leaves_layer`: grass sound, hardness 0.1, no loot/drops, replaceable. Metadata 0..7 maps to
  `LAYERS` 1..8; selection height `layers/8` (= original `2*(1+meta)/16`), collision height
  `(layers-1)/8` (empty at meta 0, as the original `meta * 0.125`). Support: RBMK debris and
  destroyed-Zirnox cores always; ice/packed ice never; leaves or a full (8) layer of itself;
  otherwise any solid-render block below. Unsupported layers vanish on neighbour update without
  drops. Creative entry in NATURAL_BLOCKS like the original `blockTab`.
* Dynamic machine config: `icfLaser` joins `hbmMachines.json` next to `crucible` with the
  original keys `I:capacitorPower` (2,500,000) and `I:turboPower` (5,000,000). The port's
  previously `final` ICF constants became mutable statics with the same defaults (the constant
  names/values are kept); `getMaxPower()` now reads the statics, `getConfigName()` returns
  `icfLaser`, and `readIfPresent`/`writeConfig` follow the original exactly (missing keys keep
  current values). `/hbmreload machines` re-runs the whole `MachineDynConfig.initialize()`
  protocol (read → apply → rewrite with the info comment). The original hydrotreater has no
  dynamic config (verified: `TileEntityMachineHydrotreater` does not implement
  `IConfigurableMachine`), so no `hydrotreater` entry exists; inventing keys would deviate.
* Overpressure: new `com.hbm.port.api.tile.IOverpressurable` with the original
  `explode(world, x, y, z)` contract (as `Level` + `BlockPos`). `RefineryEntity` and
  `MachineFluidTankEntity` implement it. `RbmkColumnEntity.meltdown()` now clears the collected
  pipe set at entry, runs `RbmkOverpressure.apply(level)` after the digamma pass, and clears
  again. `RbmkBoilerEntity.onMelt` (dial on) collects the boiler's subscribed STEAM provider
  nets — the port equivalent of the original outgoing-port connections. `apply` unifies links
  and receivers across nets, removes `min(links/5, 100)` pipe nodes (only positions holding a
  block entity), then per receiver: overpressurable → its own `explode`; otherwise the block is
  deleted and a radius-5, no-fire, no-block-damage explosion fires, exactly like the original.

## Count updates

This slice adds **no recipes and no Bobmazon offers**, so no asserted recipe/catalog count
changes. Verified totals pinned by the new tests (and unchanged from the base commit):
Bobmazon standard 34 / 0 skipped (11 pages, 1496 caps), special 55 / 0 skipped (18 pages, 623 caps);
assembly/anvil/press/crystallizer/shredder/arc-welder counts are untouched by any file in this
slice. New registrations: 1 block + 1 item (`leaves_layer`), 2 feature types
(`jungle_dungeon`, `legacy_flowers`), 7 biome modifiers, 6 biome tags. Main-branch count drift
(assembly 561/558/copper 480 after parallel slices) does not apply inside this worktree, whose
data still measures 559 loaded assembly recipes; see Deviations for the four pre-existing test
failures that predate this slice.

## Tests

New batch `world2` (`World2GameTests`, 12 tests, template `empty`):

1. `registrationAssetsAndTenLocaleFragments` — leaves_layer block/item/feature registration,
   8-variant blockstate + models, no loot, hardness 0.1, waste_leaves texture byte-identical,
   10 locale fragments × 96 keys (leaves name per locale, willow texts).
2. `junglePalettesRoomsAndDeterministicComposition` — palette sizes 2/116/2 with exact glyph
   metas, 25-room list (10 plain + 15 themed), seeded composition identity (seed 42, ≥20 rooms).
3. `timedGeneratorFifoNestedAndClear` — FIFO order, nested job appended last, zero-budget no-op,
   drain, clear.
4. `jungleDungeonFeatureBuildsThreeFloorsCircleAndMarker` — config gate (1/0/−5/default 2000),
   marker column, three timed floors, per-room floor blocks, exactly one circle on the last
   composed layout at floor 20, centre-room shell/interior shape.
5. `jungleDungeonRoomsPlaceExactTrapPatterns` — all 15 themed rooms with exact trap metas/counts
   (Arrow 12, ArrowFire 4, Fire/Pillar rings 8, singles 1, random metas bounded to the inner 3×3).
6. `hiveNestPoolAndDeterministicLootBranches` — pool 23 entries / weight 197 / endpoints,
   bones and hive piles (3–5 stacks, only resolvable pool items), skull branch, `loot=false` wall.
7. `plantWorldgenBiomesAndLegacyFlowerPlacement` — configured/placed pairing + chances for all
   six flower features, biome-modifier presence per biome/step, grass-platform placement,
   reeds grass/water quirk (places nothing either way).
8. `plantsRecipesBobmazonOffersAndWiajScenes` — 20 blocks + 3 items, 16 recipes incl.
   cigarette/rail_wood ×16 outputs, Bobmazon plant rows, `Jars` order/keys, Willow script
   counts/panels/formula/block-state progression, and driving all eight canning scripts to
   completion with the exact final willow world state.
9. `leavesLayerShapesSupportDropsAndWasteLeavesFall` — shape/collision heights per layer,
   ten support rules, neighbour removal, no drops, waste-leaves 1/30 falling entity (time 2, no item).
10. `icfConfigDefaultsRoundTripReloadAndHydrotreaterAbsence` — ICF defaults 2.5M/5M and capacity
    15,000,000 → 20,000,000 after override, `hbmMachines.json` round-trip (info + crucible +
    icfLaser, missing-key retention), `/hbmreload machines` live reload, hydrotreater absence.
11. `rbmkMeltdownOverpressureExplodesRefineryAndRemovesPipes` — dial-off no-op, dial-on tank
    explosion (exploded + onFire) with exactly 1 of 5 ducts removed, refinery interface callback
    (flags + zero fluid speeds), non-overpressurable receiver deletion.
12. `world2CountsAndTagsStayAtTheOriginalValues` — Bobmazon 34/55 totals and pages, plant
    registration counts 20/3, `Jars` 10, hive pool 23, locale key-set equality, spawn default 2000.

Pre-existing test edits: `Jungle2GameTests.stillBlockedAbsences` (jungle dungeon now present).
No other existing test, lang JSON, `HbmPort.java`, `MaterialGameTests.java` or original was edited.

Final verification (clean world, `run/world` deleted before each run):
`.\gradlew.bat build runGameTestServer --console=plain` — **2681 tests, 2677 passed**;
all 12 `world2` tests pass. The 4 remaining failures are the pre-existing base failures listed
under Deviations. Two flakes seen once (`enable528gatesprecassandpile`, `landminetriggersonlywhenprimed`)
passed on the clean re-run. Full log tail and run history: `TEST_OUTPUT.txt`.

## Deviations / still blocked

* **WIAJ client presentation not ported.** `GuiWorldInAJar`, `ActorFancyPanel`/`ActorBasicPanel`/
  `ActorVillager` GL drawing, `FauxWorld` and the tile-actor renderers (`RenderStirling`,
  `RenderCrucible`, `RenderFoundry`, FEL/SILEX beams, `ResourceManager` OBJ models) are
  client-only code with no dedicated-server behaviour; the scenes are ported as exact headless
  data (actions, waits, panels as keys + item stacks, tile actors as renderer ids + NBT).
  Foundry/crucible tile payloads are represented as markers carrying the original
  meta/slot/amount progressions instead of live tile entities.
* **Hydrotreater has no dynamic config in the original.** `TileEntityMachineHydrotreater`
  implements neither `IConfigurableMachine` nor any JSON config; only `icfLaser` is wired.
  `/hbmreload config` therefore only reports that machine configs are the reloadable set
  (the original `/ntmreload` reloads fluids/recipes/pools, which the port data-loads at startup).
* **Fluid-tank leak/fire tick and extinguishing remain unported** (pre-existing port state);
  this slice adds only the overpressure `explode` callback, the `onFire` flag and its NBT.
  The refinery's on-fire tick/extinguish rules were already ported by the pollution2 slice and
  become reachable through `RbmkOverpressure`.
* **Biome-tag approximations:** jungle dungeon/tobacco use `jungle` + `sparse_jungle` (the 1.7.10
  jungleEdge/jungleHills have no separate 1.20.1 biomes); foxglove uses the forest family
  (forest, birch forest, old growth birch, dark forest) for the original `BiomeGenForest`
  instanceof check (dark forest also carries nightshade, matching the explicit roofed-forest
  check); reeds use `river` and `beach`/`snowy_beach`. The dungeon itself is timed jobs, so the
  feature is a `surface_structures` placement with `in_square` only — chunk overflow of the
  original `+rand(16)` roll is not reproduced (same deviation class as the hive feature).
* **Dungeon RNG streams differ** (1.20.1 `RandomSource` vs 1.7.10 `java.util.Random`); composition
  is deterministic per seed within the port, not coordinate-identical to 1.7.10.
* **Pre-existing failures at base `0e2b1dc3d`, untouched by this slice** (present in the first
  full run before any world2 fix, none of their files/resources modified here):
  `texturespinnedtooriginalbytes` (`gui_assembly_machine.png` differs from the original),
  `clientrenderersandsoundpins` (`Mob2Registration` lacks self-registration),
  `assemblyturretrecipesandnewcounts` (expects available 555, data measures 556 at base) and
  `cookingrecipescratelootandassembly` (`ass_chopper` wrong; assembly size 559 at base).
  At merge onto current main these need the combined assembly values (561/558/copper 480);
  they are not weakened or edited here.
* Parallel-package overlaps left untouched: effect entities (`entity.fx*`), armor/consumables
  (`armorfood`), weapon mods (`weaponmods`) and client TESRs (`client.tesr`) were not modified.
  The fluid-tank `onFire` NBT is written under `onFire` like the original persistent tag; the
  port's main NBT (`exploded` only) is unchanged.

## Files

New Java (4-space indent, no wildcard imports): `world/world2/` — `LeavesLayerBlock` (84),
`World2Events` (61), `World2Registration` (86), `World2GameTests` (1600),
`dungeon/DungeonDirection` (35), `dungeon/DungeonToolbox` (47), `dungeon/JungleBlocks` (77),
`dungeon/TimedGenerator` (83), `dungeon/CellularDungeon` (132), `dungeon/CellularDungeonRoom` (73),
`dungeon/JungleDungeon` (66), `dungeon/CellularDungeonFactory` (56),
`dungeon/JungleDungeonFeature` (78), 15 room classes (25–133 lines each),
`plants/LegacyFlowerConfiguration` (14), `plants/LegacyFlowerFeature` (54),
`wiaj/WorldInAJar` (66), `wiaj/JarScene` (56), `wiaj/JarScript` (126), `wiaj/WiajActor` (10),
`wiaj/WiajActions` (141), `wiaj/PanelActor` (84), `wiaj/TileActor` (39), `wiaj/CanneryBase` (16),
`wiaj/Dummies` (8), `wiaj/WiajRefs` (124), `wiaj/CanneryWillow` (146), `wiaj/CanneryFirebox` (125),
`wiaj/CanneryStirling` (150), `wiaj/CanneryCentrifuge` (118), `wiaj/CannerySILEX` (173),
`wiaj/CanneryCrucible` (195), `wiaj/CanneryFoundryChannel` (163), `wiaj/Jars` (58);
`api/tile/IOverpressurable` (14); `machine/rbmk/RbmkOverpressure` (91).
Total new Java in `world/world2`: 4962 lines.

Modified existing Java (163 insertions, 18 deletions across 9 files): `config/HbmConfig.java`
(+19: `4.23_jungleDungeonSpawn` option + accessor), `config/MachineDynConfig.java` (+15:
`icfLaser` entry + `reload()`), `fluid/FluidNodespace.java` (+30: `netLinks`/`netReceivers`/
`providerNets`), `machine/icf/IcfControllerEntity.java` (+41/−6: mutable config statics +
`IConfigurableMachine`), `machine/oil/RefineryEntity.java` (+8: interface + `explode(pos)`),
`machine/rbmk/RbmkBoilerEntity.java` (+15: `onMelt` pipe collection),
`machine/rbmk/RbmkColumnEntity.java` (+18/−12: meltdown overpressure hook),
`machine/storage/MachineFluidTankEntity.java` (+31/−7: `onFire` flag + `explode` + NBT),
`block/jungle/Jungle2GameTests.java` (absence pin → presence pin).

Assets/data: `leaves_layer` blockstate + item model + 8 block models; 1 configured + 1 placed
`jungle_dungeon`, 5 configured + 6 placed legacy flower features, 7 biome modifiers, 6 biome
tags; 10 lang fragments in `merge/world2/` (96 keys each) plus this NOTES and `TEST_OUTPUT.txt`.
