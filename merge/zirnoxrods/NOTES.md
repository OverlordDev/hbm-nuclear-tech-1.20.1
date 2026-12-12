# ZIRNOX rod family (zirnoxrods)

Source: `src/main/java/com/hbm/items/machine/ItemZirnoxRod.java`,
`src/main/java/com/hbm/items/ModItems.java` (lines 926-943, 2931-2943),
`src/main/java/com/hbm/crafting/RodRecipes.java` (lines 25-47),
`src/main/java/com/hbm/tileentity/machine/TileEntityReactorZirnox.java` (fuelMap, lines 77-90),
`src/main/resources/assets/hbm/lang/*.lang`.
Target: `port-1.20.1`, package `com.hbm.port.material.zirnox`.

## Items (22)

| item | stack | container item | texture |
| --- | --- | --- | --- |
| `rod_zirnox_empty` | 64 | none | `rod_zirnox_empty` |
| `rod_zirnox_tritium` | 1 | `rod_zirnox_empty` | `rod_zirnox_tritium` |
| `rod_zirnox_natural_uranium_fuel` | 1 | none | `rod_zirnox_natural_uranium_fuel` |
| `rod_zirnox_uranium_fuel` | 1 | none | `rod_zirnox_uranium_fuel` |
| `rod_zirnox_th232` | 1 | none | `rod_zirnox_th232` |
| `rod_zirnox_thorium_fuel` | 1 | none | `rod_zirnox_thorium_fuel` |
| `rod_zirnox_mox_fuel` | 1 | none | `rod_zirnox_mox_fuel` |
| `rod_zirnox_plutonium_fuel` | 1 | none | `rod_zirnox_plutonium_fuel` |
| `rod_zirnox_u233_fuel` | 1 | none | `rod_zirnox_u233_fuel` |
| `rod_zirnox_u235_fuel` | 1 | none | `rod_zirnox_u235_fuel` |
| `rod_zirnox_les_fuel` | 1 | none | `rod_zirnox_les_fuel` |
| `rod_zirnox_lithium` | 1 | none | `rod_zirnox_lithium` |
| `rod_zirnox_zfb_mox` | 1 | none | `rod_zirnox_zfb_mox` |
| `rod_zirnox_natural_uranium_fuel_depleted` | 64 | `rod_zirnox_empty` | `rod_zirnox_uranium_fuel_depleted` (shared in `ModItems`) |
| `rod_zirnox_uranium_fuel_depleted` | 64 | `rod_zirnox_empty` | `rod_zirnox_uranium_fuel_depleted` |
| `rod_zirnox_thorium_fuel_depleted` | 64 | `rod_zirnox_empty` | `rod_zirnox_thorium_fuel_depleted` |
| `rod_zirnox_mox_fuel_depleted` | 64 | `rod_zirnox_empty` | `rod_zirnox_mox_fuel_depleted` |
| `rod_zirnox_plutonium_fuel_depleted` | 64 | `rod_zirnox_empty` | `rod_zirnox_plutonium_fuel_depleted` |
| `rod_zirnox_u233_fuel_depleted` | 64 | `rod_zirnox_empty` | `rod_zirnox_u233_fuel_depleted` |
| `rod_zirnox_u235_fuel_depleted` | 64 | `rod_zirnox_empty` | `rod_zirnox_u235_fuel_depleted` |
| `rod_zirnox_les_fuel_depleted` | 64 | `rod_zirnox_empty` | `rod_zirnox_les_fuel_depleted` |
| `rod_zirnox_zfb_mox_depleted` | 64 | `rod_zirnox_empty` | `rod_zirnox_zfb_mox_depleted` |

`rod_zirnox_*` above are one item each, not metadata values: the original
`rod_zirnox` metadata item and `EnumZirnoxType` are split into per-subtype items, matching the
port's material registration pattern.

Full fuel rods have **no** crafting container in 1.7.10 (`ItemZirnoxRod` and the
`ModItems.rod_zirnox` registration never call `setContainerItem`). Only `rod_zirnox_tritium`
and the nine depleted rods return `rod_zirnox_empty`; the port uses `Item.Properties
.craftRemainder(...)` for them. Depleted rods keep the original `Item` default stack size of 64.

The fuel-rod item is `ZirnoxRodItem`: the original `life` counter is stored in NBT, the depletion
bar is visible once `life > 0`, and the bar width is `13 - round(13 * life / maxLife)`, equivalent
to the original `getDurabilityForDisplay`. `getLifeTime`/`setLifeTime`/`incrementLifeTime` are
public statics for the reactor stage.

## Fuel table

`ZirnoxFuel` (record) + `ZirnoxFuels` (table) expose the original values. `burnTime()` is the
original `maxLife`, `heat` is heat per tick, `depletionTarget()` the `fuelMap` output, and
`breedingOutput()` the same output only for the two breeding rods.

| id | item | burn / maxLife | heat | breeding | output | output subtype |
| --- | --- | --- | --- | --- | --- | --- |
| `NATURAL_URANIUM_FUEL` | `rod_zirnox_natural_uranium_fuel` | 250,000 | 30 | no | `rod_zirnox_natural_uranium_fuel_depleted` | - |
| `URANIUM_FUEL` | `rod_zirnox_uranium_fuel` | 200,000 | 50 | no | `rod_zirnox_uranium_fuel_depleted` | - |
| `TH232` | `rod_zirnox_th232` | 20,000 | 0 | yes | `rod_zirnox_thorium_fuel` | `THORIUM_FUEL` |
| `THORIUM_FUEL` | `rod_zirnox_thorium_fuel` | 200,000 | 40 | no | `rod_zirnox_thorium_fuel_depleted` | - |
| `MOX_FUEL` | `rod_zirnox_mox_fuel` | 165,000 | 75 | no | `rod_zirnox_mox_fuel_depleted` | - |
| `PLUTONIUM_FUEL` | `rod_zirnox_plutonium_fuel` | 175,000 | 65 | no | `rod_zirnox_plutonium_fuel_depleted` | - |
| `U233_FUEL` | `rod_zirnox_u233_fuel` | 150,000 | 100 | no | `rod_zirnox_u233_fuel_depleted` | - |
| `U235_FUEL` | `rod_zirnox_u235_fuel` | 165,000 | 85 | no | `rod_zirnox_u235_fuel_depleted` | - |
| `LES_FUEL` | `rod_zirnox_les_fuel` | 150,000 | 150 | no | `rod_zirnox_les_fuel_depleted` | - |
| `LITHIUM` | `rod_zirnox_lithium` | 20,000 | 0 | yes | `rod_zirnox_tritium` | - |
| `ZFB_MOX` | `rod_zirnox_zfb_mox` | 50,000 | 35 | no | `rod_zirnox_zfb_mox_depleted` | - |

`ZirnoxFuels.DEPLETED_TEXTURES` keeps the depleted item to texture map, including the shared
natural/uranium depleted texture.

## Recipes

All ZIRNOX rod recipes live in `RodRecipes.register()`; the original has no anvil or assembly
machine recipe for a ZIRNOX rod. The ported ones are `minecraft:crafting_shapeless` recipes in
`data/hbm/recipes/`, result count 1, using exactly `rod_zirnox_empty` x1 and the fuel billet x2.
The original uses ore-dictionary billets for uranium/Th232/U233/U235; the port has no billet tag
tree, and each of those ore-dictionary names resolves to exactly one ported billet item, so the
recipes name `hbm:billet_*` directly.

| port recipe id | original call | ingredients | result |
| --- | --- | --- | --- |
| `rod_zirnox_natural_uranium_fuel_from_billets` | `addZIRNOXRod(U, NATURAL_URANIUM_FUEL)` | empty rod x1, `billet_uranium` x2 | `rod_zirnox_natural_uranium_fuel` x1 |
| `rod_zirnox_uranium_fuel_from_billets` | `addZIRNOXRod(billet_uranium_fuel, URANIUM_FUEL)` | empty rod x1, `billet_uranium_fuel` x2 | `rod_zirnox_uranium_fuel` x1 |
| `rod_zirnox_th232_from_billets` | `addZIRNOXRod(TH232, TH232)` | empty rod x1, `billet_th232` x2 | `rod_zirnox_th232` x1 |
| `rod_zirnox_thorium_fuel_from_billets` | `addZIRNOXRod(billet_thorium_fuel, THORIUM_FUEL)` | empty rod x1, `billet_thorium_fuel` x2 | `rod_zirnox_thorium_fuel` x1 |
| `rod_zirnox_mox_fuel_from_billets` | `addZIRNOXRod(billet_mox_fuel, MOX_FUEL)` | empty rod x1, `billet_mox_fuel` x2 | `rod_zirnox_mox_fuel` x1 |
| `rod_zirnox_plutonium_fuel_from_billets` | `addZIRNOXRod(billet_plutonium_fuel, PLUTONIUM_FUEL)` | empty rod x1, `billet_plutonium_fuel` x2 | `rod_zirnox_plutonium_fuel` x1 |
| `rod_zirnox_u233_fuel_from_billets` | `addZIRNOXRod(U233, U233_FUEL)` | empty rod x1, `billet_u233` x2 | `rod_zirnox_u233_fuel` x1 |
| `rod_zirnox_u235_fuel_from_billets` | `addZIRNOXRod(U235, U235_FUEL)` | empty rod x1, `billet_u235` x2 | `rod_zirnox_u235_fuel` x1 |

### Skipped (13), no substitution made

| # | original recipe | blocker |
| --- | --- | --- |
| 1 | `rod_zirnox_empty` x4, shaped `Z Z` / `ZBZ` / `Z Z`, `Z` = zirconium nugget x6, `B` = beryllium ingot | `nugget_zirconium` does not exist in the port (`ingot_beryllium` does) |
| 2 | `addZIRNOXRod(billet_les, LES_FUEL)` | `billet_les` does not exist |
| 3 | `rod_zirnox_empty` + `LI.ingot()` x2 -> `rod_zirnox_lithium` | `ingot_lithium` does not exist |
| 4 | `rod_zirnox_empty` + `billet_mox_fuel` + `ZR.billet()` -> `rod_zirnox_zfb_mox` | `billet_zirconium` does not exist |
| 5 | `rod_zirnox_natural_uranium_fuel_depleted` -> `waste_natural_uranium` x2 + empty container | `waste_natural_uranium` does not exist |
| 6 | `rod_zirnox_uranium_fuel_depleted` -> `waste_uranium` x2 + empty container | `waste_uranium` does not exist |
| 7 | `rod_zirnox_thorium_fuel_depleted` -> `waste_thorium` x2 + empty container | `waste_thorium` does not exist |
| 8 | `rod_zirnox_mox_fuel_depleted` -> `waste_mox` x2 + empty container | `waste_mox` does not exist |
| 9 | `rod_zirnox_plutonium_fuel_depleted` -> `waste_plutonium` x2 + empty container | `waste_plutonium` does not exist |
| 10 | `rod_zirnox_u233_fuel_depleted` -> `waste_u233` x2 + empty container | `waste_u233` does not exist |
| 11 | `rod_zirnox_u235_fuel_depleted` -> `waste_u235` x2 + empty container | `waste_u235` does not exist |
| 12 | `rod_zirnox_les_fuel_depleted` -> `waste_schrabidium` x2 + empty container | `waste_schrabidium` does not exist |
| 13 | `rod_zirnox_zfb_mox_depleted` -> `waste_zfb_mox` x2 + empty container | `waste_zfb_mox` does not exist |

Consequence: because the empty-rod recipe is blocked by zirconium, the eight ported filling
recipes have no survival source for `rod_zirnox_empty` yet. They are still exact ports and all
use only registered items. The rods are available from the creative tab until zirconium (or a
later empty-rod source) is ported.

Also skipped, outside the recipe tables:

* `FluidContainerRegistry.registerContainer(new FluidContainer(rod_zirnox_tritium,
  rod_zirnox_empty, Fluids.TRITIUM, 2000))` from the original: the port has no `TRITIUM` fluid.
* Hazard entries for the rods from `HazardRegistry`: radiation is not part of this stage.
* Item tooltips (`desc.item.zirnoxRod`, `desc.item.zirnoxBreedingRod`,
  `trait.rbmk.depletion`): the port has no tooltip layer yet.

## Registration

`ZirnoxRodRegistration.register(IEventBus)` registers all 22 items and the creative-tab listener.
Because `HbmPort.java` is out of scope, the class also self-registers from
`FMLConstructModEvent` (`@Mod.EventBusSubscriber(bus = MOD)`); `register` is idempotent, so the
merge can call it from `HbmPort` as well without double registration. `HbmPort.java` was not
edited. Creative mapping: original `MainRegistry.controlTab` -> `CreativeModeTabs
.TOOLS_AND_UTILITIES` (the tab used by the other control-parts ports).

Models: 22 `assets/hbm/models/item/rod_zirnox*.json` with `minecraft:item/generated`.
Textures: the 21 original `assets/hbm/textures/items/rod_zirnox*.png` copied to
`assets/hbm/textures/item/` (the natural depleted rod intentionally has no own texture).

## Lang

`merge/zirnoxrods/lang_<code>.json` for `en_us`, `de_de`, `fr_fr`, `it_it`, `ja_jp`, `pl_pl`,
`pt_br`, `ru_ru`, `uk_ua`, `zh_cn`; each has the 22 `item.hbm.rod_zirnox*` names in the 1.20.1
key format. Values come from the matching 1.7.10 `.lang` file; `fr_FR` has no rod keys at all and
`de_DE` misses two, so those entries fall back to `en_US`. Existing lang JSONs were not edited.

## Tests

`ZirnoxRodGameTests` (5 tests, `template = "empty"`):

* `rodItemsKeepOriginalStackSizesAndContainers` - all 22 items registered under the right ids,
  stack sizes 64/1/1/64, container item on tritium + nine depleted rods only, NBT life and
  depletion bar.
* `fuelTableMatchesTheOriginalEnum` - all eleven rows, burn time, heat, total heat, breeding
  flag, texture, depletion target and TH232 breeding subtype.
* `rodFillingRecipesMatchTheOriginalCounts` - eight recipes, exact result and ingredient counts.
* `skippedRodRecipesStayAbsent` - no empty-rod/LES/lithium/ZFB recipe, no depleted-rod recycling
  recipe.
* `creativeTabContainsEveryRod` - the creative listener accepts all 22 rods.

Command run from `port-1.20.1` after deleting `run/world`:

`.\gradlew.bat build runGameTestServer --console=plain`

Result: 508 existing + 5 new = 513 tests, `All 513 required tests passed :)`,
`BUILD SUCCESSFUL`. Tail saved in `merge/zirnoxrods/TEST_OUTPUT.txt`.
