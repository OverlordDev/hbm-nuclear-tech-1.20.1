# Electrolysis Machine (`machine_electrolyser`) — 1.20.1 / Forge 47.4.29 port

Slice of `com.hbm` ported to `com.hbm.port.machine.electrolyser`. All values below are taken
from the original 1.7.10 sources (`MachineElectrolyser`, `TileEntityElectrolyser`,
`ElectrolyserFluidRecipes`, `ElectrolyserMetalRecipes`, `Fluids`, the two containers and the fluid
GUI); nothing was retuned.

## Content

### Fluids (`HbmFluids`, ids appended)

| Fluid | Id | Colour | Temp | Traits |
|---|---|---|---|---|
| `HYDROGEN` | 14 | `0x4286F4` | -260 | `FT_Flammable(5_000)`, `FT_Combustible(HIGH, 10_000)`, `FT_Liquid`, `FT_Gaseous_ART` (EVAP) |
| `OXYGEN` | 15 | `0x98BDF9` | -100 | `FT_Liquid`, `FT_Gaseous_ART` (EVAP) |
| `NITRIC_ACID` | 16 | `0xBB7A1E` | room (20) | `FT_Liquid`, `FT_Corrosive(60)`, `FT_Polluting().release(POISON, 0.0005)` |

`POISON_EXTREME` is `POISON_PER_SECOND * 0.025F` = `0.0005F`, the original
`Fluids.POISON_EXTREME`. The three ids are appended after `PETROLEUM` (13) so the existing fluid
ids stay stable; the original table order is different, which only affects display sorting.

### Block

- `hbm:machine_electrolyser`, hardness 10, resistance 20, metal sound, pickaxe tag, loot table.
- `hbm:machine_electrolyser_part`, the 156 invisible shells, no loot table, pickaxe tag.
- Dimensions `{0, 0, 5, 5, 1, 3}`, placement offset 5, texture `block_steel_machine`.
- Occupancy is 157 cells: the main 5 x 11 deck, the 3 x 11 upper deck, the `{3, -3, 5, 5, 0, 0}`
  spine, the five side pillars and the five `{0, 0, 0, 0, -1, 2}` top pipes at `y + 3`
  (`cx + dir * 4, 2, 0, -2, -4`). Negative extents mirror the original
  `MultiblockHandlerXR.fillSpace` loops.
- Sixteen original port definitions (`TileEntityElectrolyser.getPorts()`), rotated with the
  `BlockDummyable.rotatePorts` maths.

### Block entity (`ElectrolyserEntity`)

- Four 16,000 mB tanks: WATER, HYDROGEN, OXYGEN, NITRIC_ACID.
- 20,000,000 HE buffer; 10,000 HE per tick at level 0.
- 21 slots at the original indices; fluid GUI exposes 0..13, the metal slots 14..20 are kept for
  NBT/automation shape.
- Process: WATER 2,000 mB -> HYDROGEN 200 mB + OXYGEN 200 mB over 10 ticks, 100,000 HE total.
- `canProcessFluid` retypes the two output tanks before the fill checks, exactly like the
  original (a side effect even when the operation is refused).
- Upgrade formulas (two upgrade slots, level capped at 3):
  `usage = 10_000 - 10_000 * power / 4 + 10_000 * speed`;
  `duration = ceil(base * max(1 - 0.25 * (speed - min(power, 1)), 0.2))`;
  `cycles = min(1 + overdrive * 2, 7)`.
- Slots 3/4: a fluid identifier in 3 retypes the water tank and is moved to 4, but only when the
  type actually changes and slot 4 is empty (original `FluidTank.setType(3, 4, slots)`).
- Slots 5/6 drain water containers, 7/8 fill hydrogen containers, 9/10 fill oxygen containers.
- NBT keys: `power`, `progressFluid`, `progressOre`, `processFluidTime`, `processOreTime`,
  `t0..t3` (+ `_max`, `_type`, `_p`), `lastSelectedGUI`, and the item list.
- `isLoaded()` is cleared in `onChunkUnloaded`/`setRemoved`; the fluid/energy nodespaces use it.

### Recipes

Type ids: `hbm:electrolyser_fluid`, `hbm:electrolyser_metal`.

`hbm:electrolyser_fluid` JSON shape (the original `hbmElectrolyzerFluid.json` shape):
`input {fluid, amount}`, `output1 {fluid, amount}`, `output2 {fluid, amount}`,
optional `byproducts` (item stacks), optional `duration` (default 20).

Ported (1 of 8):

| Input | Amount | Output 1 | Output 2 | Duration | By-products |
|---|---|---|---|---|---|
| WATER | 2,000 | HYDROGEN 200 | OXYGEN 200 | 10 | none |

Skipped (7 of 8), every missing id listed:

| Original input | Missing ids |
|---|---|
| HEAVYWATER | `HEAVYWATER`, `DEUTERIUM` |
| VITRIOL | `VITRIOL`, `SULFURIC_ACID`, `CHLORINE`, `powder_iron` (output/by-product item) |
| SLOP | `SLOP`, `MERCURY`, `powder_limestone` |
| REDMUD | `REDMUD`, `MERCURY`, `LYE`, `powder_iron` |
| ALUMINA | `ALUMINA`, `CARBONDIOXIDE` |
| POTASSIUM_CHLORIDE | `POTASSIUM_CHLORIDE`, `CHLORINE`, `dust` |
| CALCIUM_CHLORIDE | `CALCIUM_CHLORIDE`, `CHLORINE`, `CALCIUM_SOLUTION` |

`hbm:electrolyser_metal` is registered with a serializer for the original shape
(`input` item/tag, `output1`/`output2` `[materialName, amount]`, `byproducts`, `duration` default
600) but has **0 entries**: all 36 original inputs are missing and the molten outputs need the
`Mats`/`MaterialShapes`/`CrucibleUtil` systems.

Skipped metal inputs (36, 0 ported):

- 18 crystals: `crystal_iron`, `crystal_gold`, `crystal_uranium`, `crystal_thorium`,
  `crystal_plutonium`, `crystal_titanium`, `crystal_copper`, `crystal_tungsten`,
  `crystal_aluminium`, `crystal_beryllium`, `crystal_lead`, `crystal_schraranium`,
  `crystal_schrabidium`, `crystal_rare`, `crystal_trixite`, `crystal_lithium`,
  `crystal_starmetal`, `crystal_cobalt`.
- 18 bedrock-ore entries: the six `BedrockOreType` values (light, heavy, rare, actinide, nonmetal,
  crystal) times `PRIMARY_FIRST`, `PRIMARY_SECOND`, `CRUMBS` from `ItemBedrockOreNew`.

### GUI and menu

`ElectrolyserMenu` / `ElectrolyserScreen` port `ContainerElectrolyserFluid` /
`GUIElectrolyserFluid`: 210 x 204 texture `textures/gui/processing/gui_electrolyser_fluid.png`,
slots battery (186, 109), upgrades (186, 140)/(186, 158), fluid id in/out (6, 18)/(6, 54),
water in/out (24, 18)/(24, 54), hydrogen (78, 18)/(78, 54), oxygen (134, 18)/(134, 54),
by-products (154, 18/36/54), player inventory (8, 122) and (8, 180). Title key
`container.hbm.machineElectrolyser`. Gauges: water (42, 18, 16 x 52), hydrogen (96, 18),
oxygen (116, 18), power (186, 18, 16 x 89), progress (62, 26, 12 x 41), power-ok icon
(190, 4, 9 x 12). Tanks are colour fills; the power/progress sprites come from the original
texture.

## Deviations / unported parts

1. **Registration.** `HbmPort.java` is not edited. 1.20.1 Forge has no construct-mod event, so
   `ElectrolyserRegistration` is a `@Mod.EventBusSubscriber` whose static initializer calls
   `register(FMLJavaModLoadingContext.get().getModEventBus())`. The automatic subscriber pass
   loads the class during `FMLModContainer.constructMod`, after HbmPort's constructor and before
   the registry events. `register(IEventBus)` remains the explicit, idempotent entry point and a
   `FMLCommonSetupEvent` handler is a no-op fallback.
2. **Metal branch is dark.** `Mats`, `MaterialShapes`, `CrucibleUtil`, the casting/pouring visuals
   and all 36 input items are absent. `canProcessMetal()` returns false, `progressOre` never
   advances, and the `leftType`/`rightType` NBT keys are not written. Slots 14..20 and the
   `processOreTime` key are retained so a later material slice can wire them.
3. **One GUI.** Only the fluid container/GUI is ported. The original switches between
   `ContainerElectrolyserFluid` and `ContainerElectrolyserMetal` through `lastSelectedGUI`; the
   value is still saved but the menu always opens the fluid GUI.
4. **Battery slot is inert.** There is no `IBatteryItem` API in the port, so
   `Library.chargeTEFromItems` is omitted. Slot 0 exists and accepts manual placement.
5. **Ports.** `TilePort` / `ModulePortManFluidAdaptive` / `ModulePortManPower` are replaced by the
   passive `ElectrolyserPartEntity` proxies. The original table names side columns `x = +1` and
   `x = -3` while the `{0, 0, 5, 5, 1, 3}` body occupies `x = -1..+3`; `makeExtra` would no-op on
   the five `x = -3` cells (air) and upgrade the five `x = +1` cells inside the body. The port
   reproduces exactly that: 11 proxies (six front/back surface ports plus five interior east
   columns), five west cells left as air. All 16 definitions are still reported by `getPorts()`.
6. **GUI sync.** `networkPackNT` is replaced by `ContainerData`; the 20,000,000 HE power and the
   up-to-40,000 HE usage are split into 15-bit words with `ShortSync`.
7. **Fluid composite copy.** `IFluidCopiable` / `IMetalCopiable`, the upgrade info provider,
   `IControlReceiver`, custom inventory names, the foundry pour particles and the TESR render
   bounds are not ported.
8. **Recipe duration typo.** The original JSON loader tests `"duraion"` and then reads
   `"duration"`, so every JSON entry falls back to 20 ticks; the registered defaults use 10 for
   water. The port reads `duration` and the water entry keeps the registered 10 ticks. This is the
   only recipe-file behavioural difference.
9. **Tank rendering.** The port fills gauges with the fluid colour (consistent with its other
   machines) instead of blitting the fluid atlas.
10. **Lang fragments** live in `merge/electrolyser/lang_<code>.json` as requested; the existing
    `assets/hbm/lang/*.json` files are untouched, so merging them is required for the title names
    in-game. `fr_FR` has no original entries and uses the en_US values.
11. **No JEI integration** for the fluid or metal recipe types.

## Files

- `src/main/java/com/hbm/port/machine/electrolyser/`:
  `ElectrolyserBlock`, `ElectrolyserPartBlock`, `ElectrolyserPartEntity`, `ElectrolyserLayout`,
  `ElectrolyserEntity`, `ElectrolyserMenu`, `ElectrolyserScreen`, `ElectrolyserFluidRecipe`,
  `ElectrolyserMetalRecipe`, `ElectrolyserRegistration`, `ElectrolyserClient`,
  `ElectrolyserGameTests`.
- `src/main/java/com/hbm/port/api/fluid/HbmFluids.java` (three fluids appended).
- `assets/hbm/blockstates/machine_electrolyser.json`,
  `assets/hbm/models/block|item/machine_electrolyser.json`,
  `assets/hbm/textures/gui/processing/gui_electrolyser_fluid.png` (copied original).
- `data/hbm/loot_tables/blocks/machine_electrolyser.json`,
  `data/hbm/recipes/electrolyser_fluid/water.json`,
  `data/hbm/structures/electrolyser_layout.nbt` (21 x 16 x 21 all-air template),
  `data/minecraft/tags/blocks/mineable/pickaxe.json` (two entries appended).

## Tests

`ElectrolyserGameTests` adds 17 game tests (393 total, up from 376):

1. block hardness/resistance/pickaxe/loot/description key,
2. fluid ids/colours/temps/trait values,
3. 157-cell multiblock build, port table, proxies, dismantle and rebuild,
4. water recipe values and the seven absent fluid entries + absent metal entries,
5. exact 2,000 mB -> 200 + 200 conversion for 100,000 HE,
6. insufficient power (9,999 HE),
7. insufficient water (1,999 mB),
8. full output tank,
9. speed/power/overdrive formulas,
10. fluid identifier retype and slot 3 -> 4 move,
11. water bucket and hydrogen container slot handling,
12. NBT round-trip with the original keys,
13. hydrogen through the front fluid port into a barrel,
14. power through the front port from a cable,
15. 50-slot fluid menu coordinates/take-only/quick-move/data,
16. metal branch documented dark,
17. `isLoaded` cleanup.

Run command (from `port-1.20.1`, after deleting `run/world`):

```
gradlew.bat build runGameTestServer --console=plain
```

Result: `All 393 required tests passed :)` and `BUILD SUCCESSFUL`; see `TEST_OUTPUT.txt`.
