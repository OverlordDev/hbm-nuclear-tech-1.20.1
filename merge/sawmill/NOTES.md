# Sawmill port (`machine_sawmill`)

Original: `com.hbm.blocks.machine.MachineSawmill`, `com.hbm.tileentity.machine.TileEntitySawmill`,
`com.hbm.render.tileentity.RenderSawmill`, `AnvilRecipes` lines 357-364, `sawmill.obj`.

Port package: `com.hbm.port.machine.sawmill`.

## Files

Java (`port-1.20.1/src/main/java/com/hbm/port/machine/sawmill/`):

| File | Port of |
| --- | --- |
| `SawmillBlock.java` | `MachineSawmill` (placement, dismantle, onBlockActivated) |
| `SawmillPartBlock.java` | the 17 invisible dummies (1.7.10 metadata 0-5) |
| `SawmillPortEntity.java` | `TileEntityProxyCombo().inventory()` for the four extra ports |
| `SawmillLayout.java` | `getDimensions()` `{1, 0, 1, 1, 1, 1}`, offset 1, `getAllPorts` |
| `SawmillEntity.java` | `TileEntitySawmill` |
| `SawmillItem.java` | `BlockDummyable` placement offset |
| `SawmillRegistration.java` | block/item/BE registration + creative tabs |
| `SawmillGameTests.java` | 15 game tests |

Resources:

* `assets/hbm/blockstates/machine_sawmill.json`, `machine_sawmill_part.json`
* `assets/hbm/models/block/machine_sawmill.json` (`forge:obj`), `models/machines/sawmill.obj` + `sawmill.mtl`
* `assets/hbm/models/item/machine_sawmill.json`, `powder_sawdust.json`, `sawblade.json`
* `assets/hbm/textures/models/machines/sawmill.png`, `textures/item/powder_sawdust.png`, `textures/item/sawblade.png`
* `data/hbm/loot_tables/blocks/machine_sawmill.json`
* `AnvilRecipes.java` (only existing file edited): the construction recipe at lines 357-364

Merge helpers: `merge/sawmill/gen_obj.py`, `gen_lang.py`, `lang_<code>.json` x10,
`TEST_OUTPUT.txt`, this file.

## Behaviour

* Multiblock: 3 x 2 x 3, core in the middle of the bottom layer, the clicked block becomes the
  front-middle part. 17 invisible parts, of which the four horizontal core neighbours are the
  `getAllPorts` extra ports and forward every capability query to the core (the blast furnace
  port pattern). Breaking any part dismantles everything and drops exactly one sawmill plus the
  inventory once (`destroyBlock(core, true)` via the recursion guard).
* Facing: `HORIZONTAL_FACING` is the direction from the core to the player; blockstate
  `y` values are copied from the identical `RenderSawmill` rotation table used by the steel
  furnace (`south` 0, `west` 90, `north` 180, `east` 270).
* Heat: `heatSrc = (int)(source.getHeatStored() * 0.1)`, `useUpHeat(heatSrc)`, `heat += heatSrc`;
  without usable heat `heat = max(heat - max(heat / 1000, 1), 0)`. Like the original,
  `heat` is the TU/t of the current tick and is cleared at the end of every tick.
* Sawing: with `heat >= 100` and a non-empty `getOutput(slot 0)`, `progress += heat / 10`;
  at `progress >= 600` the input is consumed, the result goes to slot 1, progress resets and,
  unless the result is sawdust, a 10% (sticks) / 50% (everything else) roll adds one sawdust
  to slot 2. No output or too little heat resets progress.
* `getOutput`: `forge:rods/wooden` -> 1 sawdust, `minecraft:logs` -> first matching
  `RecipeType.CRAFTING` recipe in a 1 x 1 `CraftingContainer` with `count * 6 / 4`,
  `minecraft:planks` -> 6 sticks, `minecraft:saplings` -> 1 stick, otherwise empty.
* Slots: 0 input, 1 output, 2 sawdust. `canPlaceItem` = slot 0 only, all three slots empty,
  count exactly 1 and a valid output. Slots 1 and 2 are extract-only; every face exposes
  `{0, 1, 2}`.
* Manual interaction (`MachineSawmill.onBlockActivated`): refit a sawblade if the blade is
  missing, otherwise empty slots 1/2 into the player inventory (or drop them), otherwise
  insert one valid item from the held stack.
* NBT: `heat`, `progress`, `hasBlade`, inventory (original keys, plus `heat` which the original
  did not save). `hasBlade` is `true` when missing from NBT.
* Anvil recipe, tier 2, exactly the original values: 16 planks, 6 steel plates, 8 copper
  ingots, 4 iron ingots, 1 sawblade -> `machine_sawmill`.
* Items: `powder_sawdust` and `sawblade` (INGREDIENTS tab); the sawmill block is in
  FUNCTIONAL_BLOCKS. The anvil recipe is the only use of the sawblade for now.

## Object model

The 1.7.10 renderer draws the model at `(x + 0.5, y, z + 0.5)`; a 1.20 block model is drawn at
the block corner, so the port copy has every `v` line shifted by `+0.5` in X and Z (geometry,
UVs and normals untouched, `merge/sawmill/gen_obj.py`). The original OBJ has no `mtllib`/
`usemtl` at all, and Forge's OBJ loader silently skips meshes without a material, so the copy
gains `mtllib sawmill.mtl` + `usemtl sawmill` and a one-entry MTL with
`map_Kd hbm:models/machines/sawmill`, following `furnace_steel.obj`/`.mtl`.

## Deviations / omitted original code

1. `EntitySawblade` projectile, `hasBlade = false`, the `newExplosion(..., 5F, ...)` and the
   `overspeed` counter. `hasBlade` is kept (field + NBT) and the machine runs as if a blade is
   always fitted.
2. Overspeed warning sound, `mob.zombie.woodbreak` / `hbm:block.warnOverspeed` sounds and the
   `vanillaburst` particle packet. No damage is dealt to entities in the blade area either
   (`AxisAlignedBB` scan + `ModDamageSource.turbofan`).
3. `ILookOverlay`/`printHook` (heat, progress bar, slot list, overspeed/blade warnings). The
   port has no look-overlay system.
4. `spin`/`lastSpin` client animation and `networkPackNT(150)`. Without a rendering hook only
   the standard `getUpdateTag`/`getUpdatePacket` sync is kept.
5. Blade consumption (it was only consumed by the overspeed explosion) and the two item damage
   variants of the original: placing with `itemDamage == 1` produced a blade-less sawmill and
   `getDrops` returned damage 1 when the blade was missing. 1.20 items here have no damage
   variants, so the block always drops the plain item.
6. The custom collision boxes of `MachineSawmill` (`bounding` list, `maxY = 0.999`). Parts are
   plain full cubes, like the steel furnace dummy of the port.
7. `TileEntitySawmill.getRecipes()` (the NEI recipe display list) - no recipe browser.
8. The original network packet fields `heat`/`progress`/`hasBlade` for the overlay: they are in
   the update tag but nothing reads them client side yet.
9. Ore dictionary -> 1.20 tags: `stickWood` -> `forge:rods/wooden`, `logWood` ->
   `minecraft:logs`, `plankWood` -> `minecraft:planks`, `treeSapling` -> `minecraft:saplings`.

## Integration notes (HbmPort cannot be edited by this feature)

* `SawmillRegistration` is a `@Mod.EventBusSubscriber` (MOD bus) that registers itself from
  `FMLConstructModEvent`; `register(IEventBus)` is idempotent and can be called from
  `HbmPort` by the integrator instead.
* Merge `merge/sawmill/lang_<code>.json` into `assets/hbm/lang/<code>.json` (fr_FR had no
  sawmill keys, so it falls back to en_US).
* The sawmill block and its part are not in `data/minecraft/tags/blocks/mineable/pickaxe.json`
  (shared file, out of scope for this feature). Without the tag both still drop, only the
  mining speed is that of a wrong tool.
* `assets/minecraft/atlases/blocks.json` replaces the vanilla atlas sources with the two fluid
  sprites only; the OBJ material of the sawmill (like `furnace_steel`/`firebox`) expects
  `hbm:models/machines/sawmill` to be stitched. Not changed here because atlases are shared.

## Tests (`SawmillGameTests`)

1. `placesCoreAndSeventeenPartsForEveryFacing` - all four facings, 17 parts, exactly 4 ports,
   `SawmillPartBlock.core` round trip, obstructed volume rejected.
2. `breakingOnePartDropsOneCoreAndTheContentsOnce` - all four facings, full dismantle, one
   sawmill drop, the six planks dropped once.
3. `pullsTenPercentOfTheHeatBelow` - 5000 HE -> +500 heat, source -500, one tick -> +50 progress.
4. `decaysHeatWithoutASource` - 1000 -> 999, 500 -> 499, clamps at 0, empty source decays,
   decayed heat drives progress (99).
5. `outputRecipesFollowTheOriginalOreDictionaryRules` - stick/log/plank/sapling/dirt, 6/4 of
   the 1x1 recipe, chance table.
6. `reachesSixHundredProgressAtMinimumHeat` - 59 ticks at 100 TU/t = 590, one more completes.
7. `completesWithinSixHundredTicksAtMinimumHeat` - 600 ticks at 100 TU/t, exactly one output.
8. `sawdustBonusUsesTheOriginalChances` - 200 logs (~50%), 200 planks (~10%), sticks never.
9. `inputSlotValidityMatchesTheOriginal` - slot 0 only, single item, empty machine, output.
10. `sidedAutomationFollowsTheOriginalRules` - `{0,1,2}` on every face, insert/extract rules.
11. `saveAndLoadRestoresState` - heat, progress, blade and all three slots.
12. `portsExposeTheCoreInventory` - east port has the 3-slot handler, a non-port part has none.
13. `manualInteractionFollowsTheOriginal` - blade refit, single insert, output removal.
14. `withoutABladeNothingIsPulledOrSawn` - no heat pull, progress untouched.
15. `anvilConstructionRecipeMatchesTheOriginal` - tier 2 and the five original ingredients.

`.\gradlew.bat build runGameTestServer --console=plain` -> 92 game tests (77 pre-existing +
15 sawmill), all passed, BUILD SUCCESSFUL. See `TEST_OUTPUT.txt`.
