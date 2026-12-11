# Shredder (machine_shredder)

## Result

`.\gradlew.bat build runGameTestServer --console=plain` from `port-1.20.1`:

```
========= 191 GAME TESTS COMPLETE ======================
All 191 required tests passed :)
====================================================
...
BUILD SUCCESSFUL in 57s
```

191 = the 181 pre-existing tests plus the 10 new shredder tests. The exact tail is in
`merge/shredder/TEST_OUTPUT.txt`.

## Files

Java (`src/main/java/com/hbm/port/machine/shredder/`):

| File | Purpose |
| --- | --- |
| `ShredderRegistration.java` | blocks, block item, block entity, menu, recipe type/serializer, blades, creative tab, client screen; self-registers from `FMLConstructModEvent` because `HbmPort` must not be edited |
| `ShredderBlock.java` | single block, `FACING`, original textures, menu open, contents drop |
| `ShredderEntity.java` | 30 slots, 10,000 HE, 60 ticks, 5 HE/tick, blades, output distribution, NBT, sided rules, menu data |
| `ShredderMenu.java` | original 30 machine slot coordinates + 176 x 233 player inventory, split power words, original quick-move rules (battery branch omitted) |
| `ShredderScreen.java` | `gui_shredder.png`, power/progress bars, blade state icons, power tooltip |
| `ShredderClient.java` | client-only screen registration |
| `ShredderRecipe.java` | `hbm:shredder` recipe, one ingredient, 1..18 outputs, JSON/network serializer |
| `ShredderRecipes.java` | recipe-manager lookup replacing the original `ComparableStack` map |
| `ItemBlades.java` | original `ItemBlades` durability item |
| `ShredderGameTests.java` | 10 game tests |

Resources:

- `assets/hbm/blockstates/machine_shredder.json`
- `assets/hbm/models/block/machine_shredder.json` (`minecraft:block/orientable_with_bottom`)
- `assets/hbm/models/item/machine_shredder.json`, `blades_steel.json`, `blades_titanium.json`
- `assets/hbm/textures/block/machine_shredder_{front,side,top,bottom}_alt.png`
- `assets/hbm/textures/gui/processing/gui_shredder.png`
- `assets/hbm/textures/item/blades_{steel,titanium}.png`
- `data/hbm/loot_tables/blocks/machine_shredder.json`
- `data/hbm/recipes/shredder_*.json` (84 recipes) and `blades_{steel,titanium}.json`
- `data/minecraft/tags/blocks/mineable/pickaxe.json` (one entry added so the pickaxe-gated block drops)

Lang fragments: `merge/shredder/lang_de_de.json` … `lang_zh_cn.json`, with
`block.hbm.machine_shredder`, `container.hbm.machine_shredder`, `item.hbm.blades_steel`,
`item.hbm.blades_titanium`, taken from the original `tile.machine_shredder.name`,
`container.machineShredder` and `item.blades_*.name` values. All ten locales had original
values, so no en_US fallback was needed. No existing lang JSON was edited.

## Fidelity

- `maxPower = 10,000`, `processingSpeed = 60`, `power -= 5` per progressed tick, exactly as
  `TileEntityMachineShredder`.
- `hasPower()` is `power > 0`; the five HE are subtracted even when the last point leaves a
  negative value, and the next tick stops because power is no longer positive. This edge is
  covered by `powerEdgeAndIdleReset`.
- `canProcess()` requires both blade slots non-empty, gear state 1 or 2 on both sides, and at
  least one of the nine inputs with a fitting output. A blade-less or broken-blade machine never
  progresses.
- Blade rules: `blades_steel` 400 durability, `blades_titanium` 500, max stack 1. At every
  completed item both blade stacks take exactly one point of damage. Gear state is the original
  `0` missing / `1` below half / `2` at or above half and below max / `3` at max.
- `processItem()` processes one item from each of the nine input slots per completion, merges
  into an output slot with the same item and damage when `count + result <= result.maxStack`, else
  uses the first empty output, and consumes the input only after its outputs were placed.
- Output blocking uses the original 18 slots: a full set of non-matching or full-matching stacks
  stops progress; `hasSpace` simulates per-slot reservations so a multi-output recipe cannot
  double-book the same empty slot.
- Slots: 0..8 input, 9..26 output, 27/28 blades, 29 battery. `getSlotsForFace` returns all 30.
  `canPlaceItemThroughFace` keeps the original even-fill rule over slots 0..8.
  `canTakeItemThroughFace` allows 9..26 and only fully damaged blades in 27/28.
- Menu coordinates are the original ones: inputs `(44,18)..(80,54)`, outputs
  `(116,18)..(152,108)` row-major, blades `(44,108)/(80,108)`, battery `(8,108)`, player rows at
  y `151/169/187`, hotbar at `209`. GUI is 176 x 233, progress bar at `(63,89)` x 34, power bar
  at `(8,18)` height 88, blade icons at `(43,71)`/`(79,71)`.
- `ShortSync` splits the 10,000 HE value into two 15-bit menu words (it also fits in one short;
  the split follows the existing machine pattern).
- NBT keeps the original `powerTime`, `items` and `name` keys. Progress is additionally stored
  under `progress` (see deviations).
- `isLoaded()` is false after removal or chunk unload, like the other ported machines.
- Energy is delivered by the existing `PowerNet` adjacency scan; the block entity is a plain
  `IEnergyReceiver` with `getReceiverSpeed() == maxPower`, covered by a fake-provider test.
- `machine_shredder` hardness 5 / resistance 10, metal sound, pickaxe-gated, original front /
  side / top / bottom textures, `FACING`, loot and `FUNCTIONAL_BLOCKS` creative entry.

## Ported shredder recipes (84)

Auto-generated ore-dictionary recipes from `ShredderRecipes.registerPost()` are expressed with
the port's Forge tags, which mirror the original dictionary groups. All inputs and outputs exist.

Ingot -> 1 dust:

| Recipe | Input | Output |
| --- | --- | --- |
| `shredder_ingot_copper` | `#forge:ingots/copper` | `hbm:powder_copper` |
| `shredder_ingot_red_copper` | `#forge:ingots/mingrade` | `hbm:powder_red_copper` |
| `shredder_ingot_steel` | `#forge:ingots/steel` | `hbm:powder_steel` |
| `shredder_ingot_lead` | `#forge:ingots/lead` | `hbm:powder_lead` |
| `shredder_ingot_aluminium` | `#forge:ingots/aluminum` | `hbm:powder_aluminium` |
| `shredder_ingot_titanium` | `#forge:ingots/titanium` | `hbm:powder_titanium` |
| `shredder_ingot_tungsten` | `#forge:ingots/tungsten` | `hbm:powder_tungsten` |
| `shredder_ingot_beryllium` | `#forge:ingots/beryllium` | `hbm:powder_beryllium` |
| `shredder_ingot_cobalt` | `#forge:ingots/cobalt` | `hbm:powder_cobalt` |
| `shredder_ingot_uranium` | `#forge:ingots/uranium` | `hbm:powder_uranium` |
| `shredder_ingot_th232` | `#forge:ingots/th232` | `hbm:powder_thorium` |
| `shredder_ingot_plutonium` | `#forge:ingots/plutonium` | `hbm:powder_plutonium` |
| `shredder_ingot_neptunium` | `#forge:ingots/neptunium` | `hbm:powder_neptunium` |
| `shredder_ingot_polonium` | `#forge:ingots/polonium` | `hbm:powder_polonium` |
| `shredder_ingot_ra226` | `#forge:ingots/ra226` | `hbm:powder_ra226` |
| `shredder_ingot_asbestos` | `#forge:ingots/asbestos` | `hbm:powder_asbestos` |

Plate -> 1 dust: `shredder_plate_{copper,lead,steel,titanium,aluminium}` from
`#forge:plates/{copper,lead,steel,titanium,aluminum}` to the matching powder.

Gem -> 1 dust: `shredder_gem_coal` (`#forge:gems/coal` -> `hbm:powder_coal`),
`shredder_gem_lignite` (`#forge:gems/lignite` -> `hbm:powder_lignite`).

Ore -> 2 dust: `shredder_ore_{copper,titanium,tungsten,lead,beryllium,cobalt,uranium,thorium,
plutonium,asbestos}` -> the matching powder; `shredder_ore_sulfur` -> `hbm:sulfur x2`;
`shredder_ore_saltpeter` -> `hbm:niter x2`; `shredder_ore_fluorite` -> `hbm:fluorite x2`;
`shredder_ore_lignite` -> `hbm:powder_lignite x2`.

Storage block -> 9 dust: `shredder_block_{copper,red_copper,steel,lead,aluminium,titanium,
tungsten,beryllium,cobalt,uranium,thorium,plutonium,neptunium,polonium,ra226,asbestos}`.
Storage block -> 4 dust: `shredder_block_sulfur` -> `hbm:sulfur x4`,
`shredder_block_niter` -> `hbm:niter x4`, `shredder_block_fluorite` -> `hbm:fluorite x4`.

Explicit `registerDefaults()` entries:

| Recipe | Input | Output |
| --- | --- | --- |
| `shredder_glowstone` | `minecraft:glowstone` | `minecraft:glowstone_dust x4` |
| `shredder_concrete` | `hbm:concrete` | `minecraft:gravel` |
| `shredder_concrete_smooth` | `hbm:concrete_smooth` | `minecraft:gravel` |
| `shredder_brick_concrete` | `hbm:brick_concrete` | `minecraft:gravel` |
| `shredder_brick_concrete_mossy` | `hbm:brick_concrete_mossy` | `minecraft:gravel` |
| `shredder_brick_concrete_cracked` | `hbm:brick_concrete_cracked` | `minecraft:gravel` |
| `shredder_brick_concrete_broken` | `hbm:brick_concrete_broken` | `minecraft:gravel` |
| `shredder_stone` | `minecraft:stone` | `minecraft:gravel` |
| `shredder_cobblestone` | `minecraft:cobblestone` | `minecraft:gravel` |
| `shredder_stone_bricks` | `minecraft:stone_bricks` | `minecraft:gravel` |
| `shredder_gravel` | `minecraft:gravel` | `minecraft:sand` |
| `shredder_bricks` | `minecraft:bricks` | `minecraft:clay_ball x4` |
| `shredder_brick_stairs` | `minecraft:brick_stairs` | `minecraft:clay_ball x3` |
| `shredder_flower_pot` | `minecraft:flower_pot` | `minecraft:clay_ball x3` |
| `shredder_brick` | `minecraft:brick` | `minecraft:clay_ball` |
| `shredder_sandstone` | `minecraft:sandstone` | `minecraft:sand x4` |
| `shredder_sandstone_stairs` | `minecraft:sandstone_stairs` | `minecraft:sand x6` |
| `shredder_clay` | `minecraft:clay` | `minecraft:clay_ball x4` |
| `shredder_terracotta` | `#minecraft:terracotta` | `minecraft:clay_ball x4` |
| `shredder_tnt` | `minecraft:tnt` | `minecraft:gunpowder x5` |
| `shredder_sugar_cane` | `minecraft:sugar_cane` | `minecraft:sugar x3` |
| `shredder_apple` | `minecraft:apple` | `minecraft:sugar` |
| `shredder_carrot` | `minecraft:carrot` | `minecraft:sugar` |
| `shredder_ore_aluminium` | `hbm:ore_aluminium` | `hbm:chunk_cryolite x2` |
| `shredder_logs` | `#minecraft:logs` | `hbm:powder_sawdust x4` |
| `shredder_planks` | `#minecraft:planks` | `hbm:powder_sawdust` |
| `shredder_saplings` | `#minecraft:saplings` | `minecraft:stick` |
| `shredder_wool` | `#minecraft:wool` | `minecraft:string x4` |

Not ported: every original recipe whose input or any output is absent from this port. The main
groups are scrap/dust/dust_tiny, quartz and gem crystals, meteorite and desh-mix powders, all
`fragment_*` items, drives, scrap/debris/sellafield items, deco pipes, crates/coils/pipes/chain,
bobbleheads, limestone/gneiss/rare/niter crystal variants that have no ported item, and the
GC/AR compatibility entries. Their absence is not a substitution: no existing item was remapped
to stand in for a missing one. Vanilla blocks that were renamed in 1.20 use their new ids
(`bricks`, `brick_stairs`, `stone_bricks`, `sugar_cane`, `terracotta`).

## Blades

`blades_steel` (400) and `blades_titanium` (500) are registered with the original item textures
and max stack 1. The original shaped recipes are ported because all ingredients exist:

- `blades_steel`: `" P " / "PIP" / " P "`, P = `#forge:plates/steel`, I = `#forge:ingots/steel`.
- `blades_titanium`: same pattern with `#forge:plates/titanium` and `#forge:ingots/titanium`.

The two original damaged-input repair recipes (`"PIP"` with a wildcard-damage blade in the
middle) and the `AnvilRecipes` blade mold are not ported; 1.20 shaped ingredients cannot express
a damaged item, and the port's anvil deliberately omits molds. The blades therefore have their
crafting recipes and are also in the creative ingredients tab.

## Deviations and omissions

1. **Battery slot is inert.** `api.hbm.energymk2.IBatteryItem` is not ported. Slot 29 rejects
   every item through the menu, the container and automation, and the original
   `Library.chargeTEFromItems(slots, 29, power, maxPower)` call is omitted. No other slot is
   affected.
2. **Scrap fallback is absent.** The original `getShredderResult` returned `ModItems.scrap` for
   every unmatched or null input, so any non-blade item could enter an input slot. Scrap does not
   exist in the port, so the input slots accept only items with a ported `hbm:shredder` recipe and
   unmatched items are rejected instead of producing scrap. Likewise, unmatched items produce
   nothing rather than scrap.
3. **Progress is persisted.** The original `writeToNBT` stored only `powerTime`, items and name.
   The port additionally stores `progress` under `progress` because the task requires save/load
   of progress. Blade damage is part of the saved item stacks.
4. **`hasSpace` also compares damage.** The original fit check compared only the item; the port
   compares item and damage to stay consistent with the insertion rule. No ported shredder
   output is damageable, so the result is identical for all current recipes.
5. **Sound event id.** The original played `minecart.base` (`NTMSounds.VANILLA_MINECART`) every
   50 progressing ticks at volume 1.0 and pitch 0.75. That sound id no longer exists in 1.20.1;
   the port uses `SoundEvents.MINECART_RIDING` (`entity.minecart.riding`) at the same interval,
   volume and pitch. The 0..49 `soundCycle` counter is kept.
6. **GUI error panel omitted.** The power bar, progress bar, blade icons, title and tooltip are
   drawn. The original large red `!` panel/tooltip for missing or broken blades (which uses the
   shared `gui_utility.png`) and the battery/upgrade info panels are not drawn. The information is
   still visible through the two blade icons, and the task explicitly allows omitting the
   battery/upgrade panels.
7. **Block orientation.** The original `MachineShredder` was a `BlockContainer` with metadata
   orientation but did not set metadata on placement, so its north/south faces were fixed as the
   front. The port uses `HORIZONTAL_FACING` with the front facing the player, the same convention
   as the electric furnace and centrifuge.
8. **Registration bootstrap.** `HbmPort.java` was not edited. `ShredderRegistration` attaches its
   deferred registers from `FMLConstructModEvent` and keeps the public
   `register(IEventBus)` entry point for the integration step; the `registered` guard prevents a
   second registration.
9. **Recipe outputs.** The recipe class and serializer support 1..18 deterministic output stacks
   as requested. The original data model had exactly one output per input, so every ported data
   recipe declares one output; the 18-output path is exercised by the serializer test.
10. **NBT item list format.** `ContainerHelper` writes the standard 1.20 `items` list instead of
    the 1.7.10 list of compounds with a `slot` byte, but the top-level keys (`items`,
    `powerTime`, `name`) keep the original names.

## Tests (10 new)

`ShredderGameTests` covers:

1. `menuHasOriginalSlotsAndData` — 66 slots, all machine/player coordinates, slot validity,
   split power words, blade gear states.
2. `recipesMatchPortedOriginals` — item, tag, storage-block, ore and explicit recipes, plus the
   no-recipe case.
3. `processesInSixtyTicksAtFivePower` — 59/60 tick boundary, 300 HE total, sound cycle, output,
   both blades wear by one.
4. `bladesAreRequiredAndWearToBroken` — no blade, one blade, half durability, broken blades,
   titanium 500 durability.
5. `powerEdgeAndIdleReset` — one HE overshoot to -4, the `power > 0` gate, exact five HE tick.
6. `outputBlockingAndDistribution` — all 18 outputs blocked, first free slot, two inputs in one
   completion, merge to 64, full matching outputs block.
7. `saveAndLoadKeepsPowerProgressAndBlades` — `powerTime`, `progress`, `name`, inventory, blade
   damage, runtime sound cycle not saved, removal clears `isLoaded`.
8. `sidedInventoryRules` — original even-fill insertion rule, input/blade/battery rules, output
   and broken-blade extraction.
9. `powerNetChargesTheShredder` — fake provider through `PowerNet`, 10,000 HE delivery, full
   receiver rejects further power, overshoot reporting.
10. `serializerRoundTrip` — tag ingredient, single output network round trip, 18-output JSON and
    network round trip, 19-output rejection.
