# Centrifuge port (`machine_centrifuge`)

Original: `com.hbm.blocks.machine.MachineCentrifuge`, `com.hbm.tileentity.machine.TileEntityMachineCentrifuge`,
`com.hbm.inventory.container.ContainerCentrifuge`, `com.hbm.inventory.gui.GUIMachineCentrifuge`,
`com.hbm.inventory.recipes.CentrifugeRecipes`, `com.hbm.render.tileentity.RenderCentrifuge`,
`models/machines/centrifuge.obj`, `textures/models/machines/centrifuge.png`,
`textures/gui/processing/gui_centrifuge.png`.

Port package: `com.hbm.port.machine.centrifuge`.

## Files

Java (`port-1.20.1/src/main/java/com/hbm/port/machine/centrifuge/`):

| File | Port of |
| --- | --- |
| `CentrifugeBlock.java` | `MachineCentrifuge` (placement, 3 parts, dismantle, opening the GUI) |
| `CentrifugePartBlock.java` | the three invisible dummies above the core (metadata 0-5 dummies) |
| `CentrifugeLayout.java` | `getDimensions()` `{3, 0, 0, 0, 0, 0}`, offset 0, `checkSpace` |
| `CentrifugeEntity.java` | `TileEntityMachineCentrifuge` (power, progress, slots, sided rules, NBT, sync, audio spin-up) |
| `CentrifugeMenu.java` | `ContainerCentrifuge` (original slot coordinates and transfer ranges) |
| `CentrifugeScreen.java` | `GUIMachineCentrifuge` (power bar, four progress tubes, electricity tooltip) |
| `CentrifugeClient.java` | `GUIMachineCentrifuge` registration + client audioDuration loop |
| `CentrifugeAudio.java` | `createAudioLoop()` / the original looping centrifuge sound |
| `CentrifugeRecipe.java` | custom `hbm:centrifuge` recipe (1 ingredient, 1-4 outputs, serializer round-trip) |
| `CentrifugeRecipes.java` | `CentrifugeRecipes.getOutput` |
| `CentrifugeRegistration.java` | blocks/items/BE/menu/recipe/sound registration, creative tab, client setup |
| `CentrifugeGameTests.java` | 11 game tests |

Resources:

* `assets/hbm/blockstates/machine_centrifuge.json`, `machine_centrifuge_part.json`
* `assets/hbm/models/block/machine_centrifuge.json` (`forge:obj`), `machine_centrifuge_part.json`
* `assets/hbm/models/item/machine_centrifuge.json`
* `assets/hbm/models/machines/centrifuge.obj`, `centrifuge.mtl`
* `assets/hbm/textures/models/machines/centrifuge.png` (original model texture)
* `assets/hbm/textures/gui/processing/gui_centrifuge.png` (original GUI texture)
* `assets/hbm/sounds.json`, `assets/hbm/sounds/block/centrifuge_operate.ogg`
* `data/hbm/loot_tables/blocks/machine_centrifuge.json`
* `data/hbm/recipes/centrifuge_*.json` (6 recipes, listed below)

Merge helpers: `merge/centrifuge/gen_assets.py`, `lang_<code>.json` x10, `TEST_OUTPUT.txt`, this file.

## Multiblock

The clicked block becomes the core; three invisible parts fill `core.above(1..3)`. Placement
requires all three part positions to be replaceable. Breaking the core drops the core item and
its inventory once; breaking any part destroys the core (dropping it and its inventory) and
removes the rest of the column. A `ThreadLocal` recursion guard mirrors the steel furnace
pattern and prevents the nested `onRemove` calls from running the dismantle twice.

The original renderer translates to the block centre before drawing a model whose X/Z vertices
are `-0.5..0.5`; a 1.20 block model is block-corner relative, so `+0.5` is baked into the X/Z
vertices in the port copy of the OBJ. The original `RenderCentrifuge` facing rotations are
reproduced by the blockstate: north 90, east 0, south 270, west 180. No BE renderer is needed;
the full 4-block model is the core block model.

## Values and tick order

* `maxPower = 100_000`, `baseConsumption = 200`, `processingSpeed = maxProgress = 200`,
  `speed = 1`. The upgrade slots are inert, so the original speed/overdrive/power upgrade
  branches are not applied.
* Server tick order is the original order:
  1. If `power > 0 && progress > 0`: `power -= 200`, clamp to 0.
  2. `isProgressing = power > 0 && canProcess()`.
  3. If progressing: `progress++`; at `progress >= 200` reset to 0 and run `processItem()`.
  4. Else `progress = 0`.
* Consequence, exactly as in 1.7.10: the first tick of an item is free, so one item consumes
  `199 * 200 = 39_800 HE` over 200 ticks. With less than 200 HE in the buffer the first
  processing tick drains to 0 and resets progress.
* `canProcess()` requires input slot 0 to have a recipe and every one of the up to four outputs
  to fit: empty output or the same item with `existing.count + result.count <= result.maxStackSize`.
* `processItem()` copies each output with its count, stacks onto existing outputs, and consumes
  one input.
* Progress is reset when the process stops (the original behavior). Per the port spec, a direct
  item/recipe swap in slot 0 also resets progress; the original would have carried the old
  progress into the new recipe.
* `power` is saved as a long and `progress` as a short, like `readFromNBT`/`writeToNBT`.
* `isLoaded()` returns false after `onChunkUnloaded`/`setRemoved`, so a `PowerNet` prunes the
  receiver. The original power-port subscription is not part of this port (same as the electric
  furnace): the BE implements `IEnergyReceiver` and is driven by `PowerNet`/tests.
* Sync: power, progress and `isProgressing` are sent in `getUpdateTag` and refreshed every 50
  ticks, matching `networkPackNT(50)`. The client uses `isProgressing` for the audio spin-up.

## Slots and sided automation

Eight slots exactly as `ContainerCentrifuge`:

| Slot | Use |
| --- | --- |
| 0 | input (recipe required) |
| 1 | battery - inert, `IBatteryItem` is not ported |
| 2-5 | outputs (not placeable) |
| 6-7 | upgrades - inert, `ItemMachineUpgrade`/`UpgradeManagerNT` are not ported |

`getSlotsForFace` is the original `slot_io = {0, 2, 3, 4, 5}` on every side.
`canPlaceItemThroughFace` follows `isItemValidForSlot` (only slot 0, only recipe inputs);
`canTakeItemThroughFace` is the original `i > 1`. Slot 1 is therefore extractable by the rule
but is never exposed to automation.

## GUI

* Texture `gui_centrifuge.png`, image 182 x 189.
* Slots: input (44, 57), battery (8, 57), outputs (70/90/110/130, 57), upgrades (156, 31) and
  (156, 49), player inventory rows y 107/125/143, hotbar y 165.
* Title `container.hbm.centrifuge` at the original x `109 - width / 2`, y 6.
* Power bar: x 8, bottom y 55, 16 x 37, drawn only when `power > 0`; tooltip uses the original
  compact `BobMathUtil.getShortNumber` format (`54.32k/100kHE`).
* Progress: 145 px total split into four 12 x 36 tubes at x 72 + i * 20, bottom y 57.
* The upgrade info panel icon (8 x 8 at 160, 16) is omitted: the upgrade system and the port's
  `gui_info` texture/descriptions are not present, and the slots are inert.

## Ported recipes

All six exist in `data/hbm/recipes/` with type `hbm:centrifuge`. Ingredient arrays cover the
vanilla ore variants that the original `OreDictStack` matched; no missing item was substituted.

| File | Input | Outputs (counts) |
| --- | --- | --- |
| `centrifuge_coal_ore.json` | `minecraft:coal_ore`, `minecraft:deepslate_coal_ore` | powder_coal 2, 2, 2 + gravel 1 |
| `centrifuge_lignite_ore.json` | `hbm:ore_lignite` | powder_lignite 2, 2, 2 + gravel 1 |
| `centrifuge_uranium_ore.json` | `hbm:ore_uranium`, `hbm:ore_nether_uranium` | powder_uranium 1, 1 + nugget_ra226 1 + gravel 1 |
| `centrifuge_thorium_ore.json` | `hbm:ore_thorium` | powder_thorium 1, 1 + powder_uranium 1 + gravel 1 |
| `centrifuge_plutonium_ore.json` | `hbm:ore_nether_plutonium` | powder_plutonium 1, 1 + nugget_polonium 3 + gravel 1 |
| `centrifuge_redstone_ore.json` | `minecraft:redstone_ore`, `minecraft:deepslate_redstone_ore` | redstone 3, 3 + ingot_mercury 1 + gravel 1 |

The `GeneralConfig.enableLBSM && enableLBSMSimpleCentrifuge` "lbs" variants are not ported
(the config system is not in the port), so the default branches above are used.

### Excluded original recipes

Not ported because the ingredient and/or an output does not exist in the port; nothing was
replaced with a different item:

* `chunk_ore` RARE -> needs rare chunk, powder_boron_tiny, powder_niobium_tiny, nugget_zirconium.
* Iron ore -> powder_iron. Gold ore -> powder_gold/nugget_bismuth. Diamond ore -> powder_diamond.
  Emerald ore -> powder_emerald. Copper ore -> powder_gold. Tungsten ore -> powder_iron.
  Lead ore -> powder_gold/nugget_bismuth. Aluminium ore -> powder_iron. Cobalt ore -> powder_iron.
* Titanium ore -> chunk_ore ILMENITE + powder_iron.
* Nether quartz -> powder_quartz + powder_lithium_tiny.
* Schrabidium ore -> powder_schrabidium + nugget_solinium.
* Rare earth ore -> powder_desh_mix + nugget_zirconium.
* Beryllium ore -> powder_emerald.
* Fluorite ore -> gem_sodalite.
* `ore_tikite` -> block + powder_niobium.
* Lapis ore -> powder_lapis + gem_sodalite.
* `block_euphemium_cluster` -> block + nugget_euphemium, ingot_starmetal, etc.
* `ore_nether_fire` -> block + powder_fire + ingot_phosphorus.
* `powder_tektite` -> powder_tektite, powder_meteorite_tiny, powder_paleogenite_tiny, dust.
* `block_slag` -> block + powder_fire + powder_calcium + dust.
* Coal ash -> powder_boron_tiny (and the ash enum variants are not ported).
* All bedrock-ore recipes -> `ItemBedrockOreNew` and its grades are not ported.
* Certus quartz -> not ported. Blaze rod -> powder_fire.
* All `crystal_*` recipes -> the crystal items are not ported.

## Registration / integration

`CentrifugeRegistration.register(IEventBus)` registers the blocks, item, BE, menu, recipe
serializer/type, sound event, creative-tab entry and client screen. **`HbmPort.java` is not
modified in this branch**, per the task. For the verification run the one line
`CentrifugeRegistration.register(modBus);` (plus its import) was applied locally, the tests
were run, and the file was reverted. The integration step must add that line, exactly like
the previous modules.

There is no crafting recipe: the original anvil/AE recipe needs unported items. The machine is
creative-only for now (`CreativeModeTabs.FUNCTIONAL_BLOCKS`).

## Game tests (11, all driven tick-by-tick)

1. `placesCoreAndThreePartsForEveryFacing` - four facings, part `dy` values and core links,
   obstructed column rejected.
2. `breakingOnePartDropsOneCore` - any part removes the whole column and drops exactly one item.
3. `menuKeepsOriginalSlots` - 44 slots, all original coordinates, input/output/inert slot rules,
   power/progress data above the 15-bit short split.
4. `recipesMatchThePortedOriginals` - the six recipes, vanilla ore variants, recipe-manager
   lookup, and serializer `toNetwork`/`fromNetwork` round-trip.
5. `consumesPowerAndProcessesAtTheOriginalRate` - 200 ticks, 39,800 HE, output counts.
6. `powerBelowConsumptionDoesNotProcess` - original power-clamp/reset behavior.
7. `blocksWhenAnyOutputIsFull` - 63/64 blocking, 62+2 fit, full byproduct slot, full outputs.
8. `saveAndLoadRestoresPowerProgressAndItems` - power, short progress, inventory.
9. `sidedAutomationFollowsTheOriginalRules` - `{0,2,3,4,5}`, insert/extract rules.
10. `powerNetTransfersIntoTheReceiver` - fake provider -> `PowerNet` -> centrifuge, capacity,
    partial transfer, removal/pruning.
11. `recipeChangeResetsProgress` - direct recipe swap resets and the new recipe completes.

Result: `139 GAME TESTS COMPLETE`, `All 139 required tests passed` (128 existing + 11 new),
`BUILD SUCCESSFUL`; tail in `TEST_OUTPUT.txt`.

## Deviations / omissions

* Battery slot inert (`IBatteryItem` not ported); upgrade slots inert (`ItemMachineUpgrade`,
  `UpgradeManagerNT` not ported). The original upgrade effects and upgrade info panel are not
  reproduced.
* No pollution/EnergyControl extra info, no machine config JSON (`IConfigurableMachine`), no
  `getAllPorts` nodespace subscription; `IEnergyReceiver` is driven by the port's `PowerNet`.
* No crafting recipe; creative only.
* Recipe-change reset is an addition required by the port spec (the original only reset when
  `canProcess` became false).
* The OBJ copy adds the material binding required by Forge's OBJ loader and bakes `+0.5` into
  X/Z for block-model space. The original OBJ/geometry itself is unmodified in the 1.7.10 tree.
* Sound file/event renamed to lowercase `block.centrifuge_operate` for 1.20 resource locations;
  the loop, `audioDuration` 0..60 ramp (+2/-3), 25-block range, 0.5..1.0 pitch and volume 1
  match the original.
* `progress` is stored as a short and `isProgressing`/power/progress are the only synced fields,
  as in the original network packet.
