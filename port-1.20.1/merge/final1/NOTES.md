# Final1: multi slabs, spawners, testers, wood barrier

`Final1Registration.register(IEventBus)` is guarded and runs from `FMLConstructModEvent`
(`@Mod.EventBusSubscriber`, the EPressChamber pattern); `HbmPort.java` is not edited.
Merge `#hbm:final1_mineable` into the shared `minecraft:mineable/pickaxe` tag and the ten
`lang_*.json` fragments into their matching locales. Tests run in the dedicated
`final1` batch (`@GameTest(batch = "final1")`, 13 tests) so the timing-sensitive default
batch is not perturbed by placement.

## Per-block table (original ModBlocks values)

| Block | Original class | Hardness | Resistance | Sound / light | Mechanics (original) |
|---|---|---:|---:|---|---|
| `brick_slab` | BlockMultiSlab (single) | per base (below) | per base | stone, 0 | variants 0-6 = reinforced_stone, reinforced_brick, brick_obsidian, brick_light, brick_compound, brick_asbestos, brick_fire; hardness/resistance delegate to the base block; recipe `###` of base -> 6 |
| `brick_double_slab` | BlockMultiSlab (double of brick_slab) | per base | per base | stone, 0 | full cube of the same 7 bases; drops 2 single slabs |
| `concrete_brick_slab` | BlockMultiSlab (single) | per base | per base | stone, 0 | variants = brick_concrete, brick_concrete_mossy, brick_concrete_cracked, brick_concrete_broken, brick_ducrete; recipe `###` -> 6 |
| `concrete_brick_double_slab` | BlockMultiSlab (double) | per base | per base | stone, 0 | full cube, drops 2 |
| `concrete_slab` | BlockMultiSlab (single) | per base | per base | stone, 0 | variants = concrete_smooth, concrete, concrete_asbestos, ducrete_smooth, ducrete, asphalt; asphalt variant keeps the BlockSpeedy step boost; recipe `###` -> 6 |
| `concrete_double_slab` | BlockMultiSlab (double) | per base | per base | stone, 0 | full cube, drops 2 |
| `dungeon_spawner` | DungeonSpawner | -1 (unbreakable) | 500000 | stone, 0 | TileEntity phases SPIRE (default) / ALTAR, NBT `phase`+`type` only; see below; drops nothing reachable (unbreakable), no creative tab |
| `meteor_spawner` | BlockCybercrab | 15 | 360 | stone, 0 | TileEntityCyberCrab: `age>200`, air above, player within 25, <5 cyber crabs in box (-5,-2,-5)-(6,4,6), 1-in-5 tesla crab; `getItemDropped` null; building tab |
| `event_tester` | TestEventTester | 2.5 | 0 | stone, 0 | 400-slot (8*50) storage named "Balls", 6-row scroll window, refresh slot -666, scroll 0..43, no shift-click; no creative tab |
| `obj_tester` | TestObjTester | 2.5 | 10 | stone, 0 | non-opaque full cube, facing from yaw meta 5/3/4/2; TileEntityObjTester render box infinite; no creative tab |
| `wood_barrier` | BlockBarrier | 5 | 15 | wood, 0 | 2px panels on sturdy neighbours plus stored facing panel; top frame under an opaque block; recipe `SFS`/`SFS` x8 (slabWood + oak fence); building tab |

Slab base values (hardness/resistance from each base block's ModBlocks entry, delegated to):

| Family variant | Base | H | R | Texture |
|---|---|---:|---:|---|
| brick 0 | reinforced_stone | 15 | 100 | reinforced_stone |
| brick 1 | reinforced_brick | 15 | 300 | reinforced_brick |
| brick 2 | brick_obsidian | 15 | 120 | brick_obsidian |
| brick 3 | brick_light | 5 | 20 | brick_light |
| brick 4 | brick_compound | 15 | 400 | brick_compound |
| brick 5 | brick_asbestos | 5 | 1000 | brick_asbestos |
| brick 6 | brick_fire | 5 | 35 | brick_fire |
| concrete_brick 0 | brick_concrete | 15 | 160 | brick_concrete |
| concrete_brick 1 | brick_concrete_mossy | 15 | 160 | brick_concrete_mossy |
| concrete_brick 2 | brick_concrete_cracked | 15 | 60 | brick_concrete_cracked |
| concrete_brick 3 | brick_concrete_broken | 15 | 45 | brick_concrete_broken |
| concrete_brick 4 | brick_ducrete | 15 | 750 | brick_ducrete |
| concrete 0 | concrete_smooth | 15 | 140 | concrete |
| concrete 1 | concrete | 15 | 140 | concrete_tile |
| concrete 2 | concrete_asbestos | 15 | 150 | concrete_asbestos |
| concrete 3 | ducrete_smooth | 20 | 500 | ducrete |
| concrete 4 | ducrete | 20 | 500 | ducrete_tile |
| concrete 5 | asphalt | 15 | 120 | asphalt |

Dungeon spawner phases, exactly as ported: SPIRE phase 0 needs a player in
`[x,y-2,z]-[x+1,y+1,z+1]` inflated (20,10,20) on a 20-tick boundary; phases 1-2 spawn ten
undead soldiers on the `(10,0,0)` ring rotated 36° per step at `y-3` trying 7 heights, and
advance only when `timer>=60`, on a 20-tick boundary, with no soldier in the (50,20,50)
inflated box; phase 3 gifts the skeleton holder at `y+18` (1-in-5 secret aberrator, else
clay tablet 1) and becomes obsidian. ALTAR phase 0 needs a player in the (100,20,100) box,
phase 1 gifts the pedestal at `y+1` (folly/aberrator coin flip) and advances itself, phase
2 needs a player in the (25,15,15) box, phase 3 clears the pedestal, explodes power 3 at
`y+2.5`, spawns ten soldiers on the radius-5 ring and becomes obsidian (conversion is
unconditional in phase 3; the explosion/spawn require the pedestal). Peaceful difficulty
blocks every condition. `timer` is never persisted, as in the original.

## Deviations

- Slabs: the multi-material block is one block with a shared static `variant` property
  (0..6, the VariantBrick pattern; placement clamps to the family's base count and unused
  states reuse the last model). Explosion resistance delegates per variant exactly. In
  1.20.1 the state's `destroySpeed` is a fixed per-block field (variant-0 values in the
  properties), so the original per-variant hardness delegation is reproduced in
  `getDestroyProgress` instead; state `getDestroySpeed` therefore reports variant 0.
  Variant items use the `BlockStateTag` encoding (`copy_state` loot, NBT recipe results),
  hover lines carry the original variant names. The per-material ids already in the tree
  (`concrete_smooth_slab`, `brick_concrete_slab`, `reinforced_stone_slab`, ...) from
  SlabRegistration are untouched and coexist with these family ids.
- Spawner mobs and secret gifts are looked up by registry id (`entity_ntm_undead_soldier`,
  `entity_cyber_crab`, `entity_tesla_crab`, `item_secret_aberrator`, `item_secret_folly`)
  and no-op while those types/items are absent from this tree - no substitute mob or item
  is invented. `clay_tablet` (spire gift) is registered and works; pedestal/skeleton gifts
  go through the deco2 display entity's NBT (`item` compound). The altar explosion is a
  vanilla power-3 `BLOCK` explosion in place of the original ExplosionVNT weapon effect.
  The dungeon spawner loot table is empty following the port's unbreakable convention
  (sellafield_bedrock); the original code drop (itself) is unreachable at hardness -1.
- Event tester persistence uses int `Slot` indices under `Items`: the vanilla
  ContainerHelper byte slot overflows past 127 of the 400 slots. The scroll window keeps
  the original coordinates, the `-666` refresh click rebuilds the window, and the screen
  implements the original scrollbar geometry (x 154, travel 91px, scroll 0..43) plus wheel
  scrolling over `gui_test_storage.png` (byte-identical copy). Breaking drops only the
  block, as the original machine base had no inventory drop.
- Obj tester: the dropship POD OBJ renderer (`RendererObjTester`) is not ported; the block
  renders the original `test_render` cube texture. Facing mapping keeps the original yaw
  table (meta 5,3,4,2 = east, south, west, north for yaw sectors 0,1,2,3).
- Wood barrier: collision panels (2px, stored facing + sturdy-neighbour links, updated via
  `updateShape`) and placement (clicked side face, else the original yaw table) are exact;
  the multipart post-and-rails models draw full-length rails instead of trimming them at
  perpendicular panels. `isFaceSturdy` stands in for the original
  `isOpaqueCube() || isNormalCube()`. Recipe key `slabWood` maps to the
  `minecraft:wooden_slabs` tag and `Blocks.fence` to `minecraft:oak_fence`, as in the
  existing wood_structure recipes.
- Names: double slabs reuse the single name (pink precedent; the original had no separate
  double names). `dungeon_spawner`/`event_tester`/`obj_tester` had no en_US names; the
  fragments use the pt_BR originals where present and `(DEBUG)` English fallbacks
  elsewhere. All other names come from the original lang files per locale.

## Verification

After deleting `run/world`, ran `.\gradlew.bat build runGameTestServer --console=plain`.
Final run: **all 2113 required tests passed** (2100 pre-existing + 13 final1), see
`TEST_OUTPUT.txt`. Earlier runs surfaced only the known unrelated flakes
(`empdrainsstrictsphere` once with the first storage implementation, then
`blastradiiandblockdestruction`); a clean-tree baseline run also passed all 2100, and the
final run passes everything including those. The one real failure found en route was the
event-tester slot-399 persistence (ContainerHelper byte overflow), fixed by the int-slot
NBT above.

## File counts

| Files | Count | Notes |
|---|---:|---|
| Java (block/final1) | 15 files, 1654 lines | registration, slabs, 4 BE blocks/entities, menu, client, tests |
| Blockstates | 11 | 6 slab families (variant x type x waterlogged), 4 simple, wood multipart |
| Block models | 64 | 54 slab variant models, 4 cubes, 4 wood panels + top + inventory |
| Item models | 11 | slab items carry `hbm:variant` overrides |
| Loot tables | 11 | slab copy_state variant drops, meteor/dungeon empty |
| Recipes | 19 | 18 slab `###` -> 6 with variant NBT, wood barrier x8 |
| Textures | 8 PNG copies | 7 block textures + gui_test_storage.png, byte-identical |
| Pickaxe tag | 1 | `data/hbm/tags/blocks/final1_mineable.json` (10 ids, wood excluded) |
| Language fragments | 10 | 29 keys each in `merge/final1/lang_<code>.json` |
