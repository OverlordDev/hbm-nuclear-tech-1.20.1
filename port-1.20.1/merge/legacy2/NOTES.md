# Legacy2 blocks for Forge 1.20.1

`com.hbm.port.block.legacy2.Legacy2Registration.register(IEventBus)` registers 7 blocks, 7 block items, 3 block entity types and 2 menu types. The guarded `@Mod.EventBusSubscriber` `FMLConstructModEvent` listener activates the slice in this isolated worktree, so `HbmPort.java` is untouched; a merge call `Legacy2Registration.register(modBus)` is absorbed by the guard.

## Merge steps

* Merge the 22 keys in each `lang_<code>.json` into `assets/hbm/lang/<code>.json` (`block.hbm.<id>`, `tile.<id>.name`, `block/tile.rbmk_display_blank.desc`, `container.diFurnace`, `container.diFurnaceRTG`, `desc.gui.rtgBFurnace.desc`, `desc.gui.rtg.heat`, `desc.gui.rtg.pellets`, `desc.gui.rtg.pelletHeat`). Values are taken from the original `.lang` for that locale with `en_US` fallback where the locale has no key (original ru_RU lacks the furnace names, original it_IT/pl_PL lack the blank-panel desc, etc.).
* Add `#hbm:legacy2_mineable` to `data/minecraft/tags/blocks/mineable/pickaxe.json` at integration. The slice tag lists all 7 registered block ids; in this worktree it is tested through `BlockState#is(TagKey)` rather than the merged vanilla tag.
* `Legacy2Client` binds `LegacyDiFurnaceScreen` and `LegacyDiFurnaceRtgScreen` and registers the extension block entity renderer. No `HbmPort` client call is needed (the class subscribes on the mod bus with `Dist.CLIENT`).
* The legacy blast furnace recipes are code-side (`LegacyBlastRecipes`) because they need 1.7.10 ore-dictionary / fluid-container matching; no recipe JSONs are involved. The only crafting-table recipe added is `data/hbm/recipes/legacy2/rbmk_display_blank.json`.

## Blocks: original class and exact values

All source values come from `ModBlocks` / the original block classes. Every block in this slice calls no `setStepSound` in 1.7.10, so the original sound is the default `soundTypeStone` (`SoundType.STONE`). `Material.iron` and `Material.rock` require a pickaxe; the port uses `requiresCorrectToolForDrops()` and the slice pickaxe tag.

| Original ID(s) | Original class → port class | Hardness / resistance | Light | Collision / shape | Drops |
| --- | --- | --- | --- | --- | --- |
| `machine_boiler_off` | `MachineBoiler(false)` → `LegacyBoilerBlock` | 5 / 10 | 0 | full cube, horizontal facing | 3..6 steel scraps, never itself |
| `machine_difurnace_off` + `machine_difurnace_on` | `MachineDiFurnace(false/true)` → `LegacyDiFurnaceBlock` | 5 / 10 | 0 off, 15 lit | full cube, horizontal facing, derived covered state | itself (the off item) |
| `machine_difurnace_extension` | `MachineDiFurnaceExtension` → `LegacyDiFurnaceExtensionBlock` | 5 / 10 | 0 | full cube collision, non-opaque, custom hood mesh | itself |
| `machine_difurnace_rtg_off` + `machine_difurnace_rtg_on` | `MachineDiFurnaceRTG(false/true)` → `LegacyDiFurnaceRtgBlock` | 5 / 10 | 0 off, 15 lit | full cube, horizontal facing | itself (the off item) |
| `therm_endo` | `BombThermo(Material.iron)` (endo instance) → `LegacyThermoBlock(ENDO)` | 5 / 200 | 0 | full cube | itself |
| `therm_exo` | `BombThermo(Material.iron)` (exo instance) → `LegacyThermoBlock(EXO)` | 5 / 200 | 0 | full cube | itself |
| `rbmk_display_blank` | `RBMKMiniPanelBase` → `LegacyRbmkBlankPanelBlock` | 3 / 30 | 0 | 0.75-thick panel, non-opaque | itself |

### On/off ids

The original registers two block ids for each legacy blast furnace (`machine_difurnace_off`/`_on`, `machine_difurnace_rtg_off`/`_on`) that share one tile entity class and switch via `updateBlockState`. Following the port's brick furnace precedent, only `machine_difurnace_off` and `machine_difurnace_rtg_off` are registered, each with a `lit` block state property and `lightLevel = lit ? 15 : 0`. `machine_difurnace_on` and `machine_difurnace_rtg_on` are deliberately absent (checked in `registryExactValuesAndIds`). The lit variants use the original `*_on` textures/front/top models and entity drop is the off item, matching `getItemDropped`.

## Mechanics

### `machine_boiler_off` — Old Boiler

Passive directional cube, no tile entity, no GUI or processing. Facing comes from player yaw via `getHorizontalDirection().getOpposite()` (original metadata 2..5: north, south, west, east). Faces: front `machine_boiler_front`, sides `machine_boiler_side`, top/bottom `machine_boiler_base`. The original `getDrops` returned `new ItemStack(ModItems.scraps, 3 + rand.nextInt(4), Mats.MAT_STEEL.id)`; the loot table drops `hbm:scraps` with NBT `{Damage:30}` (steel material id in the port) and uniform count 3..6. Port `ItemScraps.getMats` gives 72 quanta (one ingot) per scrap without an `amount` tag, so each dropped scrap is one steel ingot worth, exactly like the original item damage 30 with no NBT.

### `machine_difurnace_off` — Blast Furnace (LEGACY)

* `LegacyDiFurnaceEntity`, 4 slots: 0 upper input, 1 lower input, 2 fuel, 3 output. `maxFuel = 12800`, `processingSpeed = 400`.
* Fuel table (`getItemPower`): coal and charcoal 200 (1.7.10 `Items.coal` covered both metadata values; 1.20 splits them and both are accepted), coal block 2000, `block_coke`/`block_coke_lignite`/`block_coke_petroleum` 4000 (the three port blocks of original `ModBlocks.block_coke` metadata 0..2), lava bucket 12800 (leaves the empty bucket), blaze rod 1000, blaze powder 300, lignite 150, powder lignite 150, powder coal 200, `coke_coal`/`coke_lignite`/`coke_petroleum` 400 (original `ModItems.coke` any metadata), solid fuel 400. `briquette` (200 in the original) is not registered in the port and is not accepted. Fuel is only consumed when `fuel <= MAX_FUEL - itemPower`.
* Processing per server tick (literal original order): add fuel if accepted; if `canProcess()` (both inputs non-empty, fuel > 0, legacy recipe output exists, output slot empty or same item with room) then `fuel -= 1`, `progress += extension ? 3 : 1`, at `progress >= 400` subtract 400, craft and consume one of each input; otherwise `progress = 0`.
* Lit state follows the original trigger: the block state is refreshed to `progress > 0` unless `canProcess() && progress == 0`, so a running furnace stays lit across a batch boundary when it can keep processing.
* Side input modes: `sideUpper`, `sideLower`, `sideFuel` are direction ordinals defaulting to 1 (up). Slot 0 accepts only from `sideUpper`, slot 1 from `sideLower`, slot 2 from `sideFuel`, slot 3 is output-only; all slots are otherwise exposed on all faces. WorldlyContainer / six SidedInvWrapper capabilities implement this; the GUI right-click on an empty slot 0..2 cycles that mode `(side + 1) % 6`.
* NBT keys are the original ones: `powerTime` int, `cookTime` short, `modes` byte[3] `{sideFuel, sideUpper, sideLower}`, `items` list with `slot` byte and `name` custom name.
* Covered rendering: original `getIcon(IBlockAccess)` switches to `difurnace_*_tall` front, `difurnace_side_tall` sides and `brick_fire` top when the block above is the extension, and `randomDisplayTick` raises the smoke by one block. The port models that with a derived `covered` boolean property refreshed in `updateShape` when the block above changes (not persisted semantics of its own; it is recomputed), and `animateTick` emits the original flame/smoke offsets including the extension smoke offset.
* GUI: 176 x 166 `textures/gui/GUIDiFurnace.png`; slots (80,18), (80,54), (8,36), output (134,36), inventory (8,84), hotbar (8,142). Fuel bar: 16 x 52 at (44, 70 - i1), source (201, 53 - i1), `i1 = fuel * 52 / 12800`. Progress: (101, 35), source (176, 14), size `(progress * 24 / 400 + 1, 17)`. Flame icon (176, 0) 14 x 14 at (63, 37) when fuel > 0 and (can process or progress > 0). Hovering slots 0..2 with an empty cursor shows the original "Accepts items from: <DIR>" line.
* Breaking the block scatters the four slots (original `breakBlock`), the block itself drops from its loot table.

### `machine_difurnace_extension` — Blast Furnace Extension (LEGACY)

Placeable above the furnace. Right-click (not sneaking) opens the core furnace GUI at `pos.below()`; sneaking passes. `LegacyDiFurnaceExtensionEntity` proxies the item handler capability of the core below with the same side direction (matching `TileEntityProxyCombo().inventory()` delegating the sided inventory). The original composited `.fluid()` proxy exposed zero tanks because `TileEntityDiFurnace` has no fluid interface, so no fluid capability is exposed. Rendering: `RenderShape.ENTITYBLOCK_ANIMATED`; `LegacyDiFurnaceExtensionRenderer` draws the original `models/blocks/difurnace_extension.obj` (Top/Bottom/Side) with `difurnace_top_off_alt`, `brick_fire` and `difurnace_extension`, translated `(0.5, 0, 0.5)` like the original, and renders the same mesh for the item via `BlockEntityWithoutLevelRenderer`.

### `machine_difurnace_rtg_off` — Nuclear Blast Furnace (LEGACY)

* `LegacyDiFurnaceRtgEntity`, 9 slots: 0 upper input, 1 lower input, 2 output, 3..8 RTG pellets. `timeRequired = 1200`, minimum heat 15.
* `hasPower()` runs the port's `RtgPellets.updateRtgs` over slots 3..8 (sums port `RtgPelletItem` heat: radium 3, weak 5, plutonium 10, strontium 15, cobalt 15, actinium 20, americium 20, polonium 50, gold 200, lead 600, and decays those pellets) and stores the sum in `processSpeed`; returns `processSpeed >= 15`.
* Per tick: if `canProcess() && hasPower()` then `progress += processSpeed`; at `progress >= 1200` crafts the legacy recipe output into slot 2, consumes one of each input and resets progress to 0; otherwise progress resets to 0. The original call order is kept (including the extra `hasPower()`/decay calls from `canProcess()` and the lit check). Lit is `isProcessing() || (canProcess() && hasPower())`.
* `canProcess()` is the original rule: inputs present + legacy recipe + output empty, same item, or stack room (limit 64).
* Slots: `isItemValidForSlot` rejects slot 2, requires pellets in slots > 2 and non-pellets elsewhere; side insertion slot 0 only from `sideUpper`, slot 1 only from `sideLower` (default up); extraction slot 2 always, slots > 2 only when the stack is not an `RtgPelletItem` (depleted pellets are a different item and can be extracted), never slots 0/1. GUI right-click on an empty slot 0/1 cycles the side.
* NBT keys: `progress` short, `speed` short, `modes` byte[2] `{sideUpper, sideLower}`, `items`, `name`.
* GUI: 176 x 166 `textures/gui/processing/gui_rtg_difurnace.png`; slots (80,18), (80,54), output (134,36), pellets (22,18), (40,18), (22,36), (40,36), (22,54), (40,54), inventory (8,84), hotbar (8,142). Power icon (176, 31) 18 x 16 at (58, 36) when heat >= 15. Progress (101, 35), source (176, 14), size `(progress * 24 / 1200 + 1, 17)`. Two 16 x 16 info icons at `(left - 15, top + 36)` and `(left - 15, top + 52)` from `gui_utility.png` regions (8, 0) and (24, 0). Hovering the heat icon shows `desc.gui.rtg.heat` with the current heat; the first info icon lists every pellet with `desc.gui.rtg.pelletHeat` using `pellet.heat` (not multiplied by 5; the RTG GUI multiplies, this GUI does not); the second shows `desc.gui.rtgBFurnace.desc` split on `$`; hovering input slots shows "Accepts items from: <DIR>".
* `animateTick` emits the original RTG furnace flame/smoke offsets when lit.

### `therm_endo` / `therm_exo` — Thermo bombs

Both implement the port's `BombBlock` (`IBomb`) so detonators can link/trigger them, and both detonate in `neighborChanged` when `level.hasNeighborSignal(pos)` (original `isBlockIndirectlyGettingPowered`). `explode` clears the block, runs `LegacyThermoExplosion`, then `level.explode(null, x, y, z, 5.0F, true, ExplosionInteraction.TNT)` at the block coordinates (original `createExplosion(null, x, y, z, 5.0F, true)`) and returns `DETONATED`. Endo: `freeze(15)` + `freezer(20)`. Exo: `scorch(15)` + `setEntitiesOnFire(20)`.

`LegacyThermoExplosion` ports `freeze`, `scorch`, `freezer`, `setEntitiesOnFire`, `freezeDest`, `scorchDest` with the original radii, random shell test `ZZ < r22 + rand(r22/2)`, block tables and effect values:

* freeze: 30 block loop radius (`strength * 2`); conversions: `volcanic_lava_block`→cobblestone (optional registry lookup, block absent in port), grass→`frozen_grass`, dirt→`frozen_dirt`, logs→`frozen_log`, planks→`frozen_planks`, waste_log→`frozen_log`, waste_planks→`frozen_planks`, stone/cobblestone/stonebrick variants→packed ice, leaves→snow block, lava→obsidian, water→ice.
* scorch: same loop; grass/frozen_grass→dirt, dirt→netherrack, frozen_dirt→dirt, netherrack→lava, logs/frozen_log→waste_log, planks/frozen_planks→waste_planks, stone/cobblestone/stonebricks/obsidian→lava, leaves/water→air, packed ice→water, ice→air.
* freezer: box `(x ± 21, y ± 21, z ± 21)`, passes entities with `distance / 40 <= 1`, `eye distance < 20`, not ocelot/cat, living: fills `x-2..x`, `y..y+2`, `z-1..z+1` with ice and applies weakness 4 for 2400 ticks, slowness 2 for 1800 ticks, dig slowdown 2 for 3600 ticks.
* setEntitiesOnFire: radius 20 sphere; skips players wearing the full original asbestos set (helmet + plate + legs + boots; only the helmet is registered in the port so the check never grants immunity, which matches the original requiring all four pieces); living entities get weakness 4 for 300 ticks; every other entity gets `setSecondsOnFire(10)` (the port's NukeEffects convention for original `setFire(10)`).

### `rbmk_display_blank` — Blank Redstone-over-Radio Panel

No tile entity, no GUI, no RoR logic (the original `RBMKMiniPanelBase.createNewTileEntity` returns null). Horizontal facing from placement. Shapes from `RBMKMiniPanelBase` metadata bounds: north `(0,0,0.25)-(1,1,1)`, east `(0,0,0)-(0.75,1,1)`, south `(0,0,0)-(1,1,0.75)`, west `(0.25,0,0)-(1,1,1)`; collision shape identical. Model is one 3/4-thick element with the original `rbmk_display` texture on all faces (inventory model is the original 90-degree rotated `x 0.25..1` form). Item tooltip shows `block.hbm.rbmk_display_blank.desc` in gray (original `ITooltipProvider.addStandardInfo`). Crafting recipe from `CraftingManager`: `ingot_boron` (`B.ingot()`, original ore dictionary `ingotBoron`) above `concrete_asbestos` → 8 blank panels.

### Legacy blast furnace recipes (`LegacyBlastRecipes`)

Matching follows `BlastFurnaceRecipes`: either input order, stack sizes ignored, a `DictFrame` matches ingot/plate/gem/dust forms of its material, a string input is a single ore-dictionary name. Dictionary names map to port `forge:*` item tags with explicit fall-backs for original items the port registers without a tag (`powder_iron` for `dustIron`, `plate_saturnite` for `plateSaturnite`); `nugget_schrabidium` and `nugget_technetium` resolve to the port items (via `forge:nuggets/technetium` tag for technetium); `ANY_COKE` matches the port coke items; `slimeball` uses `forge:slimeballs`; `canister_full` is matched by fluid `GASOLINE` in NBT.

Ported (10):

| Input 1 | Input 2 | Output |
| --- | --- | --- |
| `IRON` (ingot/plate/gem/dust Iron + `powder_iron`) | `COAL` (coal/powder coal) | `ingot_steel` x1 |
| `IRON` | `ANY_COKE` (coke_coal/coke_lignite/coke_petroleum) | `ingot_steel` x1 |
| `IRON.ore()` (`forge:ores/iron`) | `COAL` | `ingot_steel` x2 |
| `IRON.ore()` | `ANY_COKE` | `ingot_steel` x3 |
| `IRON.ore()` | `powder_flux` | `ingot_steel` x3 |
| `CU` (ingot/plate/gem/dust Copper) | `REDSTONE` (dust redstone) | `ingot_red_copper` x2 |
| `canister_full` with gasoline | slimeball | `canister_napalm` x1 |
| `W` (ingot/dust Tungsten) | `nugget_schrabidium` | `ingot_magnetized_tungsten` x1 |
| `STEEL` (ingot/plate/gem/dust Steel) | `nugget_technetium` | `ingot_tcalloy` x1 |
| `GOLD.plate()` (`forge:plates/gold`) | `plate_mixed` | `plate_paa` x2 |

Skipped (not expressible in the port, never invented):

* `BIGMT + ingot_meteorite -> ingot_starmetal x2`: `ingot_meteorite` is not registered in the port (the recipe is guarded and stays absent while `ingot_meteorite` is null; `ingot_starmetal` itself exists).
* `CO + powder_meteorite -> ingot_meteorite`: output item not registered.
* `meteorite_sword_hardened + CO -> meteorite_sword_alloyed`: both sword items are not registered.
* `canister_empty + COAL -> canister_full (OIL)`: original is behind `GeneralConfig.enableLBSM && enableLBSMSimpleChemsitry`; `enableLBSM` defaults to false, so it is not loaded.
* `forge:ores/iron` in the port tag contains `hbm:ore_gneiss_iron` and Forge's `#minecraft:iron_ores` (vanilla iron ores); original `oreIron` had vanilla iron ore + `ore_gneiss_iron`. Tungsten `plateTungsten` was not registered in base 1.7.10 HBM, so no `plate_tungsten` fall-back was added for `W`.

## Deviations and skipped pieces

* `machine_difurnace_on` / `machine_difurnace_rtg_on` are not separate registry ids; `lit` property replaces them (documented above).
* `machine_difurnace_off`/`_rtg_off` add a derived `covered` state on the normal furnace only to reproduce the original block-above texture swap; it is a port rendering state, not a new original behavior value.
* `briquette` fuel (200) is skipped because the item is not registered in the port.
* `machine_difurnace_extension` fluid proxy is dropped (original exposed zero tanks and no fluid transfer for this core); its item uses a custom BEWLR for the OBJ mesh. The OBJ renderer was not visually verified in a client.
* `LegacyThermoExplosion.scorchLight` and `snow` are not used by `BombThermo` and are not ported. `volcanic_lava_block` is looked up by id and absent in this port (that conversion is inert). 1.7.10 `log`/`log2` and `leaves`/`leaves2` metadata families map to `BlockTags.LOGS`/`LEAVES`; `stonebrick` covers its four 1.20.1 variants; `flowing_lava`/`flowing_water` are the same blocks as lava/water in 1.20.1; `Blocks.snow` is mapped to `SNOW_BLOCK`; original `EntityOcelot` skip covers both ocelots and cats.
* Asbestos protection checks all four original armor ids by registry lookup; only `asbestos_helmet` exists, so the full-set check fails closed like a world without the other three pieces.
* The legacy blast recipes whose inputs/outputs are absent are skipped as listed above.
* `LegacyDiFurnaceEntity.read` guards a short `modes` array; the original would throw. Custom names are written only when non-empty. `setChanged()` is called on slot changes.
* Block entity registry ids are new port ids (`legacy_difurnace`, `legacy_difurnace_extension`, `legacy_difurnace_rtg`); original had a single `TileEntityDiFurnace` / `TileEntityDiFurnaceRTG`.
* GUI screen code (layout, texture regions, tooltips) is ported from `GUIDiFurnace` / `GUIMachineDiFurnaceRTG`; it is compile-checked and the menus are unit-tested, but screens were not visually checked in a running client.

## Verification

`Legacy2GameTests` contains 13 tests in a dedicated `batch = "legacy2"` (so their radius-30 thermo tests run above the test cell at y = 200 in its own chunk and do not disturb the other batches' shared grid): `registryExactValuesAndIds`, `boilerFacingDropsAndNoTile`, `difurnacePlacementTickAndLitContinuity`, `difurnaceFuelTableAndCapacity`, `difurnaceExtensionCoversAndTriplesProgress`, `difurnaceExtensionProxyAndMenu`, `difurnaceNbtRoundTrip`, `difurnaceRecipeTable`, `difurnaceRtgProcessingThresholdAndSlots`, `difurnaceRtgMenuAndNbt`, `thermoConversionsDropsAndTrigger`, `thermoEntityEffects`, `rbmkBlankPanelShapeTooltipAndCrafting`.

Final verification: deleted `run/world`, ran `.\gradlew.bat build runGameTestServer --console=plain` in `wt-legacy2\port-1.20.1`. Result: `2088 GAME TESTS COMPLETE`, `All 2088 required tests passed :)`, `BUILD SUCCESSFUL` (2075 pre-existing tests + 13 legacy2 tests). The full log is in `TEST_OUTPUT.txt`. All 26 copied/existing textures, GUI textures and the OBJ mesh used by the slice match the original bytes (SHA-256 checked). No pre-existing test or shared file was edited.
