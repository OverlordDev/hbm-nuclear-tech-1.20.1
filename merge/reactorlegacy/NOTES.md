# Legacy reactors (`machine_reactor`, `machine_reactor_small`)

Slice package: `com.hbm.port.machine.reactorlegacy`
Port root: `port-1.20.1` (Forge 47.4.29, MC 1.20.1, Java 17)
Original root: `src/main/java/com/hbm` (1.7.10 snapshot in this worktree)

## Reference revision

The worktree's 1.7.10 snapshot has `TileEntityReactorResearch` as a stripped, `@Deprecated`
shell: it stores `heat`, `water`, `level`, `targetLevel`, `slotFlux[12]`, `totalFlux`, has the
original NBT keys and `maxHeat = 50,000`, but `updateEntity` only pushes a network packet, there is
no `reaction()`/cooling/explosion code and the tile is not an `IGUIProvider`. The block,
container language keys and GUI texture are still present.

The port therefore takes the following from the snapshot:

* block ids, hardness 5.0F, resistance 10.0F, textures and lang values
  (`machine_reactor` = 229, `machine_reactor_small` = 248);
* the whole breeding reactor (`TileEntityMachineReactorBreeding`, `BreederRecipes`,
  `ContainerMachineReactorBreeding`, `GUIMachineReactorBreeding`);
* the research reactor's fields, slot count, `maxHeat`, NBT key names, GUI title and the
  `container.reactorResearch` key.

The functional research-reactor body (`reaction`, water cooling, radiation, explosion, control
rods, `ContainerReactorResearch`, `GUIReactorResearch`) is taken from the last functional upstream
revision of the same file, commit `760d7e945658cdc301baea6051996782738eba58`
("Update TileEntityReactorResearch.java", 2024-02-08), because the newer snapshot removed it. No
numeric value was invented; every constant below comes from one of those two files.

## Values transferred

### Breeding reactor

* 2 slots: input 0, output 1 (`SlotCraftingOutput` => take-only). Slot coordinates (35, 35) and
  (125, 35); player rows (8, 84), hotbar (8, 142); GUI 176 x 166,
  `textures/gui/processing/gui_breeder.png`; progress bar 70 x 20 at (53, 32), flux centred at
  (88, 21) in `0x08FF00`.
* `flux` = sum of `totalFlux` of research reactors in the four horizontal directions at the
  breeder's own y. A part cell resolves to its core, like `findCore`.
* `progress += 0.0025F * (flux / recipe.flux)`, with the original **int division**: below the
  recipe threshold `canProcess` is false; at 199..399 flux for a 200-flux recipe the ratio is 1.
  Owing to the original float accumulation the single-threshold conversion takes 401 ticks, a 2x
  threshold 201 ticks (verified by game tests).
* NBT: `flux` (int), `progress` (float), plus the two items.
* `BreederRecipes` (single / dual / quad flux):

| input | output | single | dual | quad |
|---|---|---:|---:|---:|
| Lithium | Tritium | 200 | 400 | 600 |
| Cobalt | Cobalt-60 | 100 | 200 | 300 |
| Radium-226 | Actinium-227 | 300 | 600 | 900 |
| Thorium-232 | Thorium Fuel | 500 | 1000 | 1500 |
| Uranium-235 | Neptunium-237 | 300 | 600 | 900 |
| Neptunium-237 | Plutonium-238 | 200 | 400 | 600 |
| Plutonium-238 | Plutonium-239 | 1000 | 2000 | 3000 |
| Uranium-238 | Reactor-Grade Plutonium | 300 | 600 | 900 |
| Uranium | Reactor-Grade Plutonium | 200 | 400 | 600 |
| Reactor-Grade Plutonium | Nuclear Waste | 200 | 400 | 600 |

The eleventh original row (`meteorite_sword_etched` -> `meteorite_sword_bred`, flux 1000) is not
ported; see deviations.

### Research reactor

* 12 plate slots at the original coordinates; 176 x 222
  `textures/gui/reactors/gui_research_reactor.png`; control field (8, 99) 33 x 16, apply button
  (44, 97) 11 x 20; displays at (14, 25) 4 digits, (12, 63) 3 digits, (5, 101) 3 digits; player
  rows (8, 140) and (8, 198); title centred on x = 121.
* `maxHeat = 50,000`; `speed = 0.04` per tick; 12-entry neighbour table
  `{1,5},{0,6},{3,7},{2,4,8},{3,9},{0,6,10},{1,5,11},{2,8},{3,7,9},{4,8},{5,11},{6,10}`.
* A plate produces `outFlux`, adds `outFlux * 2` heat and feeds each neighbour
  `(int) (outFlux * level)`; its own `slotFlux` is cleared before that. Depletion replaces the
  plate with its waste after the reaction tick in which `life > lifeTime`.
* Water: below the core, two above, and three cells on each of the four sides (maximum 14).
  Cooling is the original compound assignment
  `heat = (int) (heat - heat * 0.07F * water / 12F)`; with no water `heat -= 1`, clamped at 0.
* Radiation: if `level > 0`, `heat > 0` and not all four lateral `y + 1` cells are shielding, the
  reactor's own chunk receives `heat / 50,000 * 50` RAD/s. Shielding is water source, lead, either
  reactor block, or a block with blast resistance >= 100.
* Overheat (`heat > 50,000`): clear plates, remove the column's water, power-18 explosion, then
  `deco_steel` at the core and two above (the original middle cell was `corium_block`), 50 RAD.
* NBT: `heat` (int), `water` (byte), `level` (double), `targetLevel` (double), plus the items.
  `slotFlux` and `totalFlux` are transient, exactly as in the original.

### Plate fuel (ItemPlateFuel)

| item | life | function | reactivity |
|---|---:|---|---:|
| `plate_fuel_u233` | 2,200,000 | `sqrt(x) * 50 / 10` | 50 |
| `plate_fuel_u235` | 2,200,000 | `sqrt(x) * 40 / 10` | 40 |
| `plate_fuel_mox` | 2,400,000 | `log10(x + 1) * 0.5 * 50` | 50 |
| `plate_fuel_pu239` | 2,000,000 | `[x - (x^2 / 10000)] / 100 * 50` | 50 |
| `plate_fuel_sa326` | 2,000,000 | `x / 100 * 80` | 80 |
| `plate_fuel_ra226be` | 1,300,000 | passive | 30 |
| `plate_fuel_pu238be` | 1,000,000 | passive | 50 |

Non-passive plates add the incoming flux to their `life` tag before producing; passive plates add
their reactivity. Tooltip texts, the `[Research Reactor Plate Fuel]` header and the three formula
descriptions are the original strings.

## Registration

`ReactorLegacyRegistration` exposes `register(IEventBus)` and self-registers from
`FMLConstructModEvent`; `HbmPort.java` is untouched. Registry ids:

* blocks `hbm:machine_reactor`, `hbm:machine_reactor_small`, plus the port-style invisible shells
  `hbm:machine_reactor_part`, `hbm:machine_reactor_small_part`;
* block entities `hbm:reactor_breeding`, `hbm:reactor_research`;
* menus `hbm:reactor_breeding`, `hbm:reactor_research`;
* 51 rod items (`rod_<type>`, `rod_dual_<type>`, `rod_quad_<type>`), 7 plate fuels and 7 depleted
  plates.

Both cores are 1 x 1 x 3 (`getDimensions() = {2,0,0,0,0,0}`, `getOffset() = 0`): the placed cell is
the core and two invisible parts sit above it. Breaking either part or the core removes the whole
column; the core drops its contents.

The original `creativeTab` is `null`; the port puts the two cores in Functional Blocks and the
items in Tools & Utilities / Ingredients.

## Recipes

Added (data JSON, 102 recipes generated from `RodRecipes`):

* the shaped steel/lead empty rod recipe (16) and the five empty rod size conversions;
* loading/unloading for all rod types whose ingredient exists in the port: Lithium, Cobalt,
  Cobalt-60, Radium-226, Actinium-227, Thorium-232, Thorium Fuel, Uranium-235, Neptunium-237,
  Uranium-238, Plutonium-238, Plutonium-239, Reactor-Grade Plutonium, Uranium, Lead (the original
  ingot/nugget recipe) and Reactor-Grade Waste loading;
* the three tritium-cell unloading recipes.

Deliberately **not** added: the three `rod_waste -> billet_nuclear_waste` unloading recipes. The
existing `WasteGameTests.skippedWasteRecipesStayAbsent` asserts exactly 67 recipes producing waste
items; adding those three made it 70. `rod_waste` can still be loaded from
`billet_nuclear_waste`; only its reverse recipe is missing. This is the only recipe omission.

The two reactor blocks have no crafting recipe in the original (the breeding reactor has none, the
research reactor only has an anvil dismantling entry whose outputs include unported items such as
`motor_desh` and `crt_display`). No reactor-block recipe was invented.

## Deviations (all deliberate, none affects the ported values)

1. **TESRs**: `RenderBreeder` and `RenderSmallReactor` are omitted. Both cores render as a cube
   with their original block texture; the two cells above are invisible. The research reactor's
   vertically moving rod model and the breeder's rotating model are not drawn.
2. **Particles/sounds**: the breeder's green sparks, the research reactor's water bubble particles,
   the explosion particles and the reactor loops are omitted. The research control apply uses the
   vanilla `UI_BUTTON_CLICK` instead of `hbm:block.rbmk_az5_cover` (that ogg is not in the port).
3. **Corium**: `corium_block`/`block_corium` are not ported. The meltdown leaves the middle cell
   air and places `deco_steel` at the core and two above, exactly as the other two original cells.
4. **Radiation mark / elementals**: the original `radMark` player NBT flag and the
   `MobConfig.enableElementals` spawn on meltdown are omitted with the other achievement hooks.
5. **OpenComputers / EnergyControl**: `SimpleComponent`, the OC callbacks (`breeding_reactor`,
   `research_reactor`) and `IInfoProviderEC` are omitted; the port has neither API.
6. **Meteorite sword**: `meteorite_sword_bred -> meteorite_sword_irradiated` in `reaction()` and
   the `meteorite_sword_etched -> meteorite_sword_bred` breeder recipe (flux 1000) are omitted
   because neither sword exists in the port.
7. **Hot depleted plate**: 1.7.10's depleted plate had damage 0/1; the bred plate was damage 1
   (tinted and with the waste-cooling tooltip). 1.20 has no item damage, so each fuel maps to one
   `waste_plate_*` item. The `fuelMap` output identity is exact; only the tint/tooltip is gone.
8. **Three quad rods**: `rod_quad_lead`, `rod_quad_uranium` and `rod_quad_np237` already exist in
   `NukeBomb2Registration` (registered as prototype-bomb parts with stack size 1). The slice
   reuses those registry entries instead of registering duplicate ids; they work in the breeder
   recipe table but stack to 1 rather than 64. The other 48 rod items are new, stack to 64 and
   keep the empty-rod craft remainder.
9. **Control field name**: the inherited 1.20 `BlockEntity.level` is the world, so the original
   `double level` field is named `controlLevel`. The NBT key is still `level`.
10. **Explosion test**: the meltdown branch is implemented but not exercised by a game test,
    because the shared explosion RNG perturbs the existing `ExplosionGameTests` blast-radius cases.
    `maxHeatIsFiftyThousandAndExactMaxSurvives` covers the threshold and the exact-50,000 survival
    instead.
11. **Slots/automation**: the research reactor's `isItemValidForSlot` only accepts plate fuel in
    slot 0 (the original `i < 12 && i <= 0` plus `ItemPlateFuel.class` check); the GUI slots 0-11
    accept any item exactly like the original plain `Slot`. The breeder's input slot accepts any
    item, as the original `return i == 0` did.

## Tests

`ReactorLegacyGameTests` adds 12 game tests (`@GameTestHolder(HbmPort.MOD_ID)`,
`@PrefixGameTestTemplate(false)`, template `empty`):

1. `registrationMatchesOriginalIds`
2. `buildsThreeHighColumnAndDismantles`
3. `breederRecipeTableIsExact`
4. `breederProgressUsesIntegerFluxRatio`
5. `plateFuelFunctionsMatchItemPlateFuel`
6. `reactionHeatFluxAndCoolingMatchOriginal`
7. `radiationIsBlockedByTheFourOriginalShields`
8. `controlRodMovesAtPointZeroFourAndButtonClamps`
9. `nbtRoundTripKeepsOriginalKeys`
10. `menusKeepOriginalSlotsAndControlButton`
11. `maxHeatIsFiftyThousandAndExactMaxSurvives`
12. `rodRecipeChainMatchesRodRecipes`

Full run (`.\gradlew.bat build runGameTestServer --console=plain`, `run/world` deleted first):

```
========= 1451 GAME TESTS COMPLETE ======================
All 1451 required tests passed :)
BUILD SUCCESSFUL in 6m 59s
```

1439 existing + 12 new = 1451. The complete log is `TEST_OUTPUT_full.txt`; `TEST_OUTPUT.txt`
contains the verdict tail. The build had already loaded the two reactors in earlier runs, so the
new blocks/items/menus and the 102 recipes are all part of the tested registry set.

## Merge notes

* `merge/reactorlegacy/lang_<code>.json` (10 locales) maps the original lang keys to the port's
  `block.hbm.*`, `container.hbm.*` and `item.hbm.*` keys. Values are the original locale strings;
  en_US is used only where that locale has no entry (de_DE 67, fr_FR 68, ru_RU 4 fallbacks; all
  other locales fully translated). `en_US` also keeps the original `(LEGACY)` suffixes.
* `merge/reactorlegacy/pickaxe_entries.json` lists the four block ids for
  `minecraft:mineable/pickaxe`. The slice does not set `requiresCorrectToolForDrops` because it
  may not edit the shared tag; add the ids and the flag at merge time if the tag is merged.
* `HbmPort.java` is not modified. Add
  `ReactorLegacyRegistration.register(modBus);` to the constructor at merge time if a single
  explicit chain is preferred; the `FMLConstructModEvent` self-registration already works.
