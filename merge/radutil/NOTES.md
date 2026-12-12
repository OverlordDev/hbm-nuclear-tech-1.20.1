# Radiation/logistics utilities: decon, power detector, radiation-powered engine

Package: `com.hbm.port.machine.radutil` (all new code; no edits to `HbmPort.java`,
`MaterialGameTests.java`, the 1.7.10 sources or any existing lang JSON).

## Files

Java (11):

- `RadUtilRegistration`, `RadUtilBootstrap`, `RadUtilClient`
- Decon: `DeconBlock`, `DeconEntity`
- Detector: `PowerDetectorBlock`, `DetectorEntity`
- RadGen: `MachineRadGenBlock`, `RadGenEntity`, `RadGenMenu`, `RadGenScreen`
- Tests: `RadUtilGameTests`

Assets:

- Blockstates: `decon`, `machine_detector` (`powered=false/true`), `machine_radgen`
- Block models: `decon` (`cube_bottom_top`: `decon_top` top, `decon_side` elsewhere),
  `machine_detector_off`, `machine_detector_on`, `machine_radgen`
- Item models: the three machine items (`machine_detector` uses the off model)
- Textures: `textures/block/decon_side.png`, `decon_top.png`, `machine_detector.png`,
  `machine_detector_off.png`, `machine_radgen.png`, and
  `textures/gui/reactors/gui_radgen.png` (all copied from the original)
- Loot tables: `data/hbm/loot_tables/blocks/{decon,machine_detector,machine_radgen}.json`
- Pickaxe tag: `data/hbm/tags/blocks/radutil_mineable.json` (slice-local; see merge notes)
- Recipe: `data/hbm/recipes/machine_detector.json` (the original shaped recipe)

Merge artefacts: `merge/radutil/lang_*.json` (10 locales), `TEST_OUTPUT.txt`, this file.

## Machine values

### Decontamination shower (`decon`, `BlockDecon` / `TileEntityDecon`)

| Value | Original | Port |
|---|---|---|
| block properties | Material.iron, hardness 5, resistance 10 | same |
| textures | `decon_top` top, `decon_side` all other faces | same |
| box | `(x-0.5, y, z-0.5) .. (x+1.5, y+2, z+1.5)` | same |
| dose per tick | `incrementRadiation(e, -0.5F)` | same |
| side effects | remove radiation potion effect; clear the contamination map | effect removed; no contamination map exists in this slice |
| water/steam | none | none |
| NBT | none | none |
| particles | townaura packet each client tick | omitted (cosmetic only) |

### Power detector (`machine_detector`, `PowerDetector` / `TileEntityMachineDetector`)

| Value | Original | Port |
|---|---|---|
| block properties | Material.iron, hardness 5, resistance 10 | same |
| textures | metadata 0 `machine_detector_off`, metadata 1 `machine_detector` | `powered=false/true` variants |
| buffer | 5 HE (`getMaxPower`) | `MAX_POWER = 5` |
| priority | `ConnectionPriority.HIGH` | same |
| ports | all six sides (`TilePortShapes.around`) | all six sides |
| tick rule | if `power > 0`: state 1, `power--`; else state 0 | same |
| redstone | weak 15 while metadata 1, 0 otherwise | same via `POWERED` |
| threshold/mode | none; any positive pulse is full signal | same |
| NBT | `power` is not saved (only inherited muffled/tilted) | same; transient |

### Radiation-powered engine (`machine_radgen`, `MachineRadGen` / `TileEntityMachineRadGen`)

| Value | Original | Port |
|---|---|---|
| block properties | Material.iron, hardness 5, resistance 10 | same |
| shape | 6 x 3 x 3 dummyable, dimensions `{2,0,3,2,1,1}`, offset 2 | single cube (deviation) |
| energy ports | one rear port 3 blocks behind the core | all six sides (deviation) |
| energy buffer | `maxPower = 1,000,000` HE | `MAX_POWER = 1_000_000` |
| slots | 24: inputs 0-11, outputs 12-23 | same |
| output value | sum of `production[i]` for every active slot this tick | same (`output`) |
| short waste | 1,500 HE/t, 36,000 ticks -> short depleted | same |
| short tiny waste | 150 HE/t, 3,600 ticks -> short depleted tiny | same |
| long waste | 500 HE/t, 144,000 ticks -> long depleted | same |
| long tiny waste | 50 HE/t, 14,400 ticks -> long depleted tiny | same |
| scrap_nuclear | 50 HE/t, 6,000 ticks, no output | omitted: item not ported |
| gem_rad | 25,000 HE/t, 36,000 ticks, 1 diamond | omitted: item not ported |
| slot rule | input only, duration > 0, original equal-stack check | same |
| output fit rule | output empty, or same item/damage with room for the result | same |
| GUI | 176 x 184 `textures/gui/reactors/gui_radgen.png`; 12 bars at (66, 19 + i*5), power bar (64, 83) | same |
| title | `container.radGen` | same key |
| NBT | `progress`, `maxProgress`, `production`, `power`, `isOn`, `progressing`, inventory under `items` | same keys |
| recipes | assembly-machine recipe only (magnetized tungsten, circuits, reactor cores, star ingot, ...) | creative-only |

## Registration

`RadUtilRegistration.register(IEventBus)` creates the four deferred registers, the three blocks,
their block items and block entity types, the RadGen menu and the creative-tab entries. Because
`HbmPort.java` is not edited by this slice, `RadUtilBootstrap` (a `@Mod.EventBusSubscriber` for
`FMLConstructModEvent`) calls it before the registry events. The guard makes a later explicit call
from `HbmPort` harmless.

## Recipes

The detector recipe is the original `IRI / CTC / IRI` shaped recipe with four polymer plates, two
redstone dust, two fine mingrade (red copper) wires and one tungsten coil; all four ingredients
exist in the port, so it is included and tested. The decon recipe needs the unported
`rad_absorber` BASE block, and the RadGen is an assembly-machine recipe with several unported
ingredients, so both are creative-only.

## Deviations / merge notes

1. **RadGen is a single block.** The original 6 x 3 x 3 dummyable shell, its three power-port
   proxies and the rear-only port are collapsed into one static cube with the original id,
   texture, GUI, inventory and conversion. Power connects on all six sides.
2. **No particles or sounds.** The decon townaura packet and any machine audio are cosmetic and
   omitted, as allowed by the slice brief.
3. **Decon contamination clear.** `HbmLivingProps.getCont(e).clear()` has no equivalent because this
   slice has no separate contamination map; the exact -0.5 RAD/tick and radiation-effect removal
   are kept.
4. **Detector transient power.** Like the original, the detector does not save its five-HE buffer;
   the `POWERED` block state is saved but is cleared by the next tick.
5. **RadGen fuel table.** The original table also accepts `scrap_nuclear` and `gem_rad`; neither
   item is ported, so those two entries are omitted rather than substituted. The remaining 26
   entries (8 short + 8 short tiny + 5 long + 5 long tiny) are exact.
6. **RadGen NBT inventory format.** The inventory key stays the original `items`; item payloads use
   the 1.20.1 `ItemStack` compound format. All RadGen field keys are the original ones.
7. **Pickaxe tag is slice-local.** `hbm:radutil_mineable` holds the three blocks because the shared
   `minecraft:mineable/pickaxe` JSON is not edited by a slice. The merge step must append these
   three ids to that tag; the game test asserts the slice-local tag.
8. **No TESR / OBJ models.** Static cube models replace the original dummyable renderers, so block
   orientation and the RadGen body shape are not reproduced.
9. **No Energy Control / OpenComputers / redstone-over-radio hooks.** Those APIs are outside this
   slice.
10. **RadGen is not radiation-field powered.** The original class (and the port) burns radioactive
    waste items for a fixed HE/tick; ambient chunk radiation is not read. The task phrase
    "converts a known radiation level" is represented by the known radioactive fuel item, not by a
    new radiation-dependent formula.

## Tests

`RadUtilGameTests` (7 tests, template `empty`):

- registrations, original ids/hardness/resistance/loot/name keys, block entities and menu;
- decon removes exactly 0.5 RAD, clamps at zero, removes the radiation effect, ignores entities
  outside the original box;
- detector full 15-signal one-tick pulse, one-HE-per-tick decay, five-HE buffer and HIGH priority;
- RadGen fuel table (four families), first-tick 1,500 HE, 1,000,000 HE cap, 36,000-tick completion
  and output item;
- RadGen NBT round-trip with the original keys; detector transient power is not saved;
- original detector recipe shape/ingredients.

The baseline before this slice was **800** tests in this worktree; the final run completed
**807** tests with `All 807 required tests passed :)` and `BUILD SUCCESSFUL`.
