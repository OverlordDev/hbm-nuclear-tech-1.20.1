# Arc Welder port (`machine_arc_welder`)

Ported from the 1.7.10 HBM sources in `src/main/java/com/hbm`:

- `blocks/machine/MachineArcWelder.java`
- `tileentity/machine/TileEntityMachineArcWelder.java`
- `inventory/container/ContainerMachineArcWelder.java`
- `inventory/gui/GUIMachineArcWelder.java`
- `inventory/recipes/ArcWelderRecipes.java`
- `items/ModItems.java` (`plate_welded = ItemAutogen(MaterialShapes.WELDEDPLATE)`)
- `inventory/material/Mats.java` (the `WELDEDPLATE` autogen set)
- `assets/hbm/lang/*.lang` and the two original textures

Everything lives in the worktree, nothing is committed.

## Files

Java (`port-1.20.1/src/main/java/com/hbm/port/`):

| File | Purpose |
| --- | --- |
| `machine/welder/WelderRegistration.java` | blocks, part block, block entities, menu, `hbm:arc_welder` type/serializer, creative tab, mod-bus bootstrap |
| `machine/welder/WelderClient.java` | menu/screen binding |
| `machine/welder/ArcWelderBlock.java` | dummyable core, placement/dismantle |
| `machine/welder/ArcWelderPartBlock.java` | invisible shells; biased signed offset state |
| `machine/welder/ArcWelderPartEntity.java` | fluid/energy proxy for the five ground parts |
| `machine/welder/ArcWelderLayout.java` | dimensions, rotated footprint, ten original ports, per-port table helpers |
| `machine/welder/ArcWelderEntity.java` | ticks, tank, power, upgrades, inventory, NBT, ports, menu provider |
| `machine/welder/ArcWelderMenu.java` | eight machine slots and player inventory |
| `machine/welder/ArcWelderScreen.java` | 176 x 204 GUI, tank/power/progress gauges |
| `machine/welder/ArcWelderRecipe.java` | `hbm:arc_welder` recipe and JSON/network serializer |
| `machine/welder/ArcWelderRecipes.java` | deterministic lookup, `find(ItemStack...)` |
| `machine/welder/ArcWelderGameTests.java` | 18 game tests |
| `material/welded/WeldedPlateMaterial.java` | the six ported welded plate materials and original colours |
| `material/welded/WeldedPlateRegistration.java` | six `plate_welded_<material>` items |
| `material/welded/WeldedPlateClient.java` | `ItemColor` tint |

Resources:

- `assets/hbm/textures/item/plate_welded.png` (copied from 1.7.10)
- `assets/hbm/textures/gui/processing/gui_arc_welder.png` (copied from 1.7.10)
- six `assets/hbm/models/item/plate_welded_<material>.json`
- `assets/hbm/blockstates/machine_arc_welder.json`, `machine_arc_welder_part.json`
- `assets/hbm/models/block/machine_arc_welder.json`, `models/item/machine_arc_welder.json`
- `data/hbm/loot_tables/blocks/machine_arc_welder.json`
- ten `data/hbm/recipes/arc_welder/*.json`
- `data/forge/tags/items/plates/welded.json` and six `welded/<material>.json`
- `data/minecraft/tags/blocks/mineable/pickaxe.json` (two ids appended)

`merge/welder/` also contains the UTF-8 lang fragments, the generator scripts and `TEST_OUTPUT.txt`.

## Original values kept

- Block: `Material.iron`, hardness 5.0, blast resistance 30.0, `block_steel` texture, pickaxe tag, drops itself.
- Dimensions `{1, 0, 1, 0, 1, 1}`, placement offset 0, core on the clicked block, 12 cells (3 x 2 x 2).
  The extents are not symmetric, so the body really rotates with the facing:
  east `{1,0,1,1,1,0}`, north `{1,0,0,1,1,1}`, west `{1,0,1,1,0,1}`.
- Ten `getAllPorts` entries on the six ground cells; five ground cells are
  `TileEntityProxyCombo().inventory().power().fluid()` proxies, the six upper cells are plain
  invisible dummies.
- Inventory: 8 slots. Inputs 0/1/2 at (17/35/53, 36), output 3 at (107, 36), battery 4 at
  (152, 72), fluid identifier 5 at (17, 63), upgrades 6/7 at (89/107, 63). Player inventory at
  (8, 122) / (8, 180), GUI 176 x 204.
- Tank `new FluidTank(Fluids.NONE, 24_000)`; `tank.setType(5, slots)` retypes it in place and
  voids the contents on a type change.
- Energy `maxPower = 2_000` initially, `consumption = 100` / intended 2,000 with no recipe.
- Per tick, with a recipe:
  - `processTime = duration - duration * speed / 6 + duration * power / 3`
  - `consumption = (consumption + consumption * speed - consumption * power / 6) * 2^overdrive`
  - `maxPower = max(consumption * 20, power)`
  - `progress += 1 + overdrive`; completion at `progress >= processTime`, then progress resets to
    0, inputs and fluid are consumed, and the output count is added.
- `canProcess` checks raw power against `consumption`, the optional fluid type and amount, and
  item identity/max stack size in slot 3.
- NBT keys: `power`, `maxPower`, `progress`, `processTime`, tank prefix `t`, inventory via
  `ContainerHelper`. `consumption` is deliberately not persisted (same as the original).
- `getAccessibleSlotsAt` reproduces the original red/yellow/green per-port routing table
  (`{0,3}` right/back-left, `{1,3}` back, `{2,3}` left/back-right).

## Recipes

Recipe type `hbm:arc_welder` (the 1.7.10 code had no Forge recipe type; its loader wrote
`hbmArcWelder.json`). JSON shape:

```json
{
  "type": "hbm:arc_welder",
  "inputs": [{"ingredient": {"item": "hbm:plate_cast_iron"}, "count": 2}],
  "fluid": {"fluid": "OXYGEN", "amount": 1000},
  "output": {"item": "hbm:plate_welded_tungsten", "count": 1},
  "duration": 1200,
  "consumption": 250000
}
```

`fluid` is optional; inputs accept `item` or `tag`. The matcher is the original one: every
non-empty input stack must match one still-unused ingredient with at least its count, all
ingredients must be used, and extra inputs are rejected.

Ported (10 of 42), values exactly as in `ArcWelderRecipes.registerDefaults`:

| id | output | duration | HE/tick | inputs |
| --- | --- | --- | --- | --- |
| `motor` | motor x2 | 100 | 400 | steel plate x2, dense red copper wire x2 |
| `wire_dense_copper` | dense copper wire | 100 | 10,000 | fine copper wire x8 |
| `wire_dense_red_copper` | dense red copper wire | 100 | 10,000 | fine red copper wire x8 |
| `wire_dense_gold` | dense gold wire | 100 | 10,000 | fine gold wire x8 |
| `plate_welded_iron` | welded iron plate | 100 | 100 | cast iron plate x2 |
| `plate_welded_steel` | welded steel plate | 100 | 500 | cast steel plate x2 |
| `plate_welded_copper` | welded copper plate | 200 | 1,000 | cast copper plate x2 |
| `plate_welded_titanium` | welded titanium plate | 600 | 50,000 | cast titanium plate x2 |
| `plate_welded_aluminium` | welded aluminium plate | 300 | 10,000 | cast aluminium plate x2 |
| `plate_welded_tungsten` | welded tungsten plate | 1,200 | 250,000 | cast tungsten plate x2, oxygen 1,000 mB |

Skipped (32), with the missing id that prevents porting:

- LDE x2 (`part_generic`/LDE, `fiber`, `ANY_HARDPLASTIC`)
- neutron reflector (`neutron_reflector`, tungsten carbide)
- welded zirconium, TC alloy, CD alloy, CMB, osmiridium (no `plate_cast_*` item and no material
  in the port; CMB also needs unported `REFORMGAS`)
- thruster small/medium/large, fuel tank small/medium/large (`thruster_*`, `fuel_tank_*`,
  `steel_scaffold`)
- all 18 missile recipes (`missile_*`, warheads, missile assembly)

No two ported entries overlap, so sorting the data-pack list by id cannot change the result
compared with the original registration order.

## Welded plates

`MaterialShapes.WELDEDPLATE.name()` is `plateSextuple`, so the original ore dictionary names were
`plateSextupleIron`, `plateSextupleAluminum`, etc. (not `plateWelded...`). The six ported
materials are exactly those that are both ported and had `WELDEDPLATE` in `Mats`:
iron, titanium, copper, tungsten, aluminium, steel. Gold and lead had `CASTPLATE` but no
`WELDEDPLATE`; zirconium, TC alloy, CD alloy, CMB and osmiridium have no ported cast plate.
Each item uses the shared greyscale `plate_welded.png` and the original `moltenColor` tint
(`0xFFA259`, `0xA99E79`, `0xC18336`, `0x977474`, `0xD0B8EB`, `0x4A4A4A`).

Forge tags:

- `forge:plates/welded` (general)
- `forge:plates/welded/iron|steel|copper|titanium|aluminum|tungsten`

The aluminium path keeps the original `Aluminum` spelling, matching the existing port tags.

## Lang

`merge/welder/lang_<code>.json` for all ten locales. Values come from the original locale's
`tile.machine_arc_welder.name`, `container.machineArcWelder` and `item.plate_welded.name`
formatted with `hbmmat.<material>`; missing locales/keys fall back to the complete en_US value
(fr_fr, pl_pl and ja_jp have no welded template; fr_fr and pl_pl no block name either). Keys:

- `block.hbm.machine_arc_welder`, `tile.machine_arc_welder.name`
- `container.machineArcWelder`, `container.hbm.machineArcWelder`
- `item.hbm.plate_welded_iron|steel|copper|titanium|aluminium|tungsten`

The fragments are not merged into the existing lang JSONs, per the task instructions.

## Tests

18 new game tests, all `@GameTestHolder(HbmPort.MOD_ID)`, `@PrefixGameTestTemplate(false)`,
template `empty`:

1. `blocksKeepOriginalPropertiesAndLoot`
2. `buildsAndDismantlesMultiblock`
3. `placesWithOriginalFacingAndOffset`
4. `weldedPlatesKeepMaterialsAndTags`
5. `recipesKeepOriginalValues`
6. `motorRecipeCompletesWithExactOutput`
7. `weldedPlateRecipeCompletesAtExactDuration`
8. `oxygenRecipeConsumesTheOriginalFluid`
9. `insufficientPowerInputAndSpaceStopProcessing`
10. `upgradeSlotsKeepOriginalFormulas`
11. `savesAndLoadsOriginalKeys`
12. `fluidIdentifierRetypesTheTank`
13. `portsConnectThroughFluidNodespace`
14. `portsAcceptPowerFromCables`
15. `menuKeepsOriginalSlotsAndValues`
16. `skippedRecipesAndItemsAreAbsent`
17. `serializerRoundTripsOriginalFields`
18. `loadedFlagFollowsChunkAndRemoval`

The suite is 424 tests in total (406 pre-existing + 18).

## Deviations

- Battery charging (`Library.chargeTEFromItems`) is not ported: the port has no `IBatteryItem`
  API, so slot 4 is inert. Shift-click cannot route batteries into it either.
- `TilePort`/`setupAllPorts` are replaced by the five passive ground proxies. They forward fluid
  and energy nodespaces to the core. Item access on the shells is not forwarded (no port machine
  in this slice does that); item automation at the core uses the original `{1, 3}` face list.
  `getAccessibleSlotsAt` keeps the original per-port table as documentation.
- `UpgradeManagerNT.checkSlots` and the upgrade-plug sound are not ported; the two slots are read
  directly and levels are capped at 3, the original `getValidUpgrades` maximum. The upgrade info
  panel is not drawn.
- `networkPackNT` is replaced by `ContainerData`; longs are split into 15-bit words with
  `ShortSync`. The `display` output preview is not synced because the original GUI never drew it.
- The client particle packet (`AuxParticlePacketNT`), TESR/animation, `IFluidCopiable` and the
  upgrade info provider are not ported.
- Recipe defaults live in data-pack JSON under `hbm:arc_welder`; the original registered them in
  code and additionally loaded `hbmArcWelder.json`. The serializer reads `duration` (the original
  loader did too) and accepts tag ingredients for data authors.
- Network recipe sync represents tag ingredients as their current item list; recipes are server
  authoritative in this slice, so this only affects client-side display.
- The GUI tank is a flat fluid-coloured fill (34 x 16 horizontal gauge) instead of the 1.7.10
  fluid atlas, like the other ported screens.
- `@Mod.EventBusSubscriber` + `FMLConstructModEvent` register this slice without editing
  `HbmPort.java`, as required.
