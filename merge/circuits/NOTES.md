# Circuit components port — notes

Slice: 1.7.10 `com.hbm.items.machine.ItemCircuit` (`EnumCircuitType`) and the circuit-producing
`CraftingManager` recipes that only need items already present in the 1.20.1 port.

## Sources read

- `src/main/java/com/hbm/items/machine/ItemCircuit.java` — subtype enum, `getSubItems` order.
- `src/main/java/com/hbm/items/ItemEnumMulti.java` — metadata naming, icons, no right-click hooks.
- `src/main/java/com/hbm/main/CraftingManager.java` lines 114–125 (circuit recipes), 127 (CRT display)
  and lines 975–994 (recipes that consume circuits).
- `src/main/java/com/hbm/items/ModItems.java` line 2598 — `circuit` is a plain `ItemCircuit` in the parts tab.
- `src/main/java/com/hbm/inventory/OreDictManager.java` — `W=wireFineTungsten`, `CU=plateCopper`,
  `AL=dustAluminum/wireFineAluminum`, `GOLD=plateGold`, `NB=nuggetNiobium`, `TA=nuggetTantalum`,
  `KEY_ANYPANE=paneGlass`.
- `assets/hbm/lang/*.lang` — all `item.circuit.<subtype>.name` values.
- `assets/hbm/textures/items/circuit*.png` and the three `.mcmeta` files.

`ItemCircuit` only overrides `getSubItems` (a custom creative order) and an `addInformation` whose whole body
is commented out. `ItemEnumMulti` adds no right-click or use behaviour. Every subtype is therefore a plain
item with the default stack size of 64 and no rarity or tooltip.

## Registered items

One item per subtype, in the original enum declaration order. Port id is `circuit_<lowercase subtype>`;
the model texture is the original per-subtype sprite `hbm:item/circuit.<subtype>`. All 21 subtypes ship a
sprite in the original jar, so no subtype falls back to the base `circuit` texture. The base
`circuit.png` is copied for asset completeness but no model references it (the original `multiTexture`
path also never used it).

| # | Enum constant | Port item | Sprite |
|---|---|---|---|
| 0 | `VACUUM_TUBE` | `circuit_vacuum_tube` | `circuit.vacuum_tube` |
| 1 | `CAPACITOR` | `circuit_capacitor` | `circuit.capacitor` |
| 2 | `CAPACITOR_TANTALIUM` | `circuit_capacitor_tantalium` | `circuit.capacitor_tantalium` |
| 3 | `PCB` | `circuit_pcb` | `circuit.pcb` |
| 4 | `SILICON` | `circuit_silicon` | `circuit.silicon` |
| 5 | `CHIP` | `circuit_chip` | `circuit.chip` |
| 6 | `CHIP_BISMOID` | `circuit_chip_bismoid` | `circuit.chip_bismoid` |
| 7 | `ANALOG` | `circuit_analog` | `circuit.analog` |
| 8 | `BASIC` | `circuit_basic` | `circuit.basic` |
| 9 | `ADVANCED` | `circuit_advanced` | `circuit.advanced` |
| 10 | `CAPACITOR_BOARD` | `circuit_capacitor_board` | `circuit.capacitor_board` |
| 11 | `BISMOID` | `circuit_bismoid` | `circuit.bismoid` |
| 12 | `CONTROLLER_CHASSIS` | `circuit_controller_chassis` | `circuit.controller_chassis` |
| 13 | `CONTROLLER` | `circuit_controller` | `circuit.controller` (animated) |
| 14 | `CONTROLLER_ADVANCED` | `circuit_controller_advanced` | `circuit.controller_advanced` (animated) |
| 15 | `QUANTUM` | `circuit_quantum` | `circuit.quantum` |
| 16 | `CHIP_QUANTUM` | `circuit_chip_quantum` | `circuit.chip_quantum` |
| 17 | `CONTROLLER_QUANTUM` | `circuit_controller_quantum` | `circuit.controller_quantum` (animated) |
| 18 | `ATOMIC_CLOCK` | `circuit_atomic_clock` | `circuit.atomic_clock` |
| 19 | `NUMITRON` | `circuit_numitron` | `circuit.numitron` |
| 20 | `CRYSTAL` | `circuit_crystal` | `circuit.crystal` |

Creative order repeats `ItemCircuit.getSubItems`: vacuum tube, numitron, capacitor, capacitor tantalium,
atomic clock, PCB, silicon, chip, chip bismoid, chip quantum, analog, basic, advanced, capacitor board,
bismoid, quantum, crystal, controller chassis, controller, controller advanced, controller quantum.
The original parts tab maps to the port's `INGREDIENTS` tab, like the already-ported parts chain.

Translation keys are `item.hbm.circuit_<subtype>` and keep the original
`item.circuit.<subtype>.name` values; the 10 locale fragments are in this directory.

## Recipes ported

Shaped recipes, exact original patterns and counts. `KEY_ANYPANE` (`paneGlass`) maps to the Forge item tag
`forge:glass_panes`, the 1.20.1 equivalent that includes vanilla glass panes. HBM material ore-dict names
use the port's existing material tags; `AL` is `Aluminum` in the original ore dictionary, so the port tag
is `forge:dusts/aluminum` / `forge:wires/fine/aluminum` (the US spelling used by the port's own tag files).
Wire tags are the material-specific children (`forge:wires/fine/tungsten`, etc.) rather than the parent
`forge:wires/fine`: the original keys were material-specific (`wireFineTungsten`), and the parent tag
would accept any metal wire. `forge:nuggets/<material>` was not needed because both nugget recipes were
skipped.

| Port recipe id | Original line | Pattern | Keys | Result |
|---|---|---|---|---|
| `circuit_vacuum_tube` | 114 | `G` / `W` / `I` | G `forge:glass_panes`; W `forge:wires/fine/tungsten`; I `hbm:plate_polymer` | 1 vacuum tube |
| `circuit_numitron` | 116 | `G` / `W` / `I` | G `forge:glass_panes`; W `hbm:coil_tungsten`; I `forge:plates/copper` | 3 numitron |
| `circuit_capacitor_from_aluminium` | 119 | `IAI` / `W W` | I `hbm:plate_polymer`; A `forge:dusts/aluminum`; W `forge:wires/fine/aluminum` | 2 capacitor |
| `circuit_capacitor_from_copper` | 120 | `IAI` / `W W` | I `hbm:plate_polymer`; A `forge:dusts/aluminum`; W `forge:wires/fine/copper` | 2 capacitor |
| `circuit_pcb` | 123 | `I` / `P` | I `hbm:plate_polymer`; P `forge:plates/copper` | 1 PCB |

All other circuit subtypes are creative-only: the port has no crafting-table recipe for them because the
original recipes need missing items (see below). This includes the whole controller/crystal/quantum chain.

## Recipes skipped (missing ingredients or result)

| Original line | Recipe | Reason |
|---|---|---|
| 115 | vacuum tube from `CARBON.wireFine()` | no carbon fine wire in the port (`wire_fine_carbon` absent) |
| 117, 118 | capacitor from `NB.nugget()` (niobium) | niobium is not a ported material |
| 121, 122 | tantalum capacitor from `TA.nugget()` | tantalum is not a ported material |
| 124 | 4× PCB from `GOLD.plate()` | `plateGold` is not ported; vanilla gold ingots are not a substitute |
| 125 | controller chassis | needs `ANY_PLASTIC.ingot()` (plastic ingot) and `ModItems.crt_display`, neither ported |
| 127 | 4× CRT display | result `crt_display` is not ported (it also consumes a vacuum tube) |
| 975, 976 | launcher cores | results `struct_launcher_core*` are not ported |
| 979, 980, 981 | reactor sensor, RBMK console, RBMK crane console | results are not ported |
| 994 | launch code | result `launch_code` is not ported |

Recipes outside `CraftingManager` that use circuits (1.7.10 anvil, assembly/space-assembler, item pools,
armor/tool recipe files, starter kit) are out of this slice; several also need unported results. No
substitute ingredient was used anywhere.

## Registration

`CircuitRegistration` follows the requested `register(IEventBus)` API and is idempotent. Because
`HbmPort.java` must not be edited, the class is also a `@Mod.EventBusSubscriber` for the mod bus and calls
`register(...)` from `FMLConstructModEvent`, which fires before `RegisterEvent`. If a later merge adds the
call in `HbmPort`, the second call is a no-op.

## Lang fragments

`lang_<code>.json` for `en_us`, `de_de`, `fr_fr`, `it_it`, `ja_jp`, `pl_pl`, `pt_br`, `ru_ru`, `uk_ua`,
`zh_cn`; 21 keys each, UTF-8, no BOM, original values. `en_US` fallback was used for 49 values that are
absent in the original translation files:

- `fr_FR` and `pl_PL`: all 21 keys missing in the original files → en_US.
- `it_IT`: 6 missing (`quantum`, `chip_quantum`, `controller_quantum`, `atomic_clock`, `numitron`, `crystal`) → en_US.
- `pt_BR`: `crystal` missing → en_US.

Existing port lang JSONs were not modified.

## Assets

Copied from the original jar into `assets/hbm/textures/item/`:

`circuit.png` (base, unused), `circuit.advanced.png`, `circuit.analog.png`, `circuit.atomic_clock.png`,
`circuit.basic.png`, `circuit.bismoid.png`, `circuit.capacitor.png`, `circuit.capacitor_board.png`,
`circuit.capacitor_tantalium.png`, `circuit.chip.png`, `circuit.chip_bismoid.png`,
`circuit.chip_quantum.png`, `circuit.controller.png` (+ `.mcmeta`), `circuit.controller_advanced.png`
(+ `.mcmeta`), `circuit.controller_chassis.png`, `circuit.controller_quantum.png` (+ `.mcmeta`),
`circuit.crystal.png`, `circuit.numitron.png`, `circuit.pcb.png`, `circuit.quantum.png`,
`circuit.silicon.png`, `circuit.vacuum_tube.png`.

One `models/item/circuit_<subtype>.json` per item, each `minecraft:item/generated` with
`layer0 = hbm:item/circuit.<subtype>`.

## Tests

`CircuitGameTests` (5 tests, `@GameTestHolder(HbmPort.MOD_ID)`, `@PrefixGameTestTemplate(false)`,
template `empty`), driving the recipe manager directly:

- `circuitItemsAndSprites`: all 21 registry entries, 64 stack size, `item.hbm.circuit_<subtype>`
  translation keys, model `layer0` equals the subtype sprite, PNG present.
- `circuitRecipes`: the 5 recipes exist, exact result item/count, shaped dimensions, all ingredients
  resolve; ingredient counts 1/1/1, 1/1/1, 2/1/2, 2/1/2, 1/1.
- `recipeIngredientsResolve`: every non-empty ingredient of every ported recipe resolves; all five
  Forge tags used resolve to the expected port items (and `forge:glass_panes` to vanilla panes).
- `skippedRecipesAbsent`: the four would-be skipped ids are absent and the only crafting recipes with a
  circuit result are the five ported ones; tantalium capacitor, controller chassis, controller, quantum and
  crystal are not craftable.
- `creativeEntries`: 21 entries in the original `getSubItems` order.

Command, from `port-1.20.1`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 248 required tests passed :)` (243 pre-existing + 5 new), `BUILD SUCCESSFUL`.
Full tail in `TEST_OUTPUT.txt`.

## Deviations

1. Metadata item → one item per subtype (required by the port's design); ids and translation keys adapted
   as described above.
2. Registration is bootstrapped from `FMLConstructModEvent` instead of `HbmPort`, because editing
   `HbmPort.java` was forbidden. Behaviour is otherwise the same as a normal `DeferredRegister`.
3. `KEY_ANYPANE` is the `forge:glass_panes` tag (ore-dictionary equivalent, includes vanilla panes) rather
   than a single `minecraft:glass_pane` item.
4. Aluminium tags use `aluminum`, matching both the original `dustAluminum`/`wireFineAluminum` ore-dict
   names and the port's existing tag files.
5. Original parts creative tab → port `INGREDIENTS` tab.
6. No tooltips/descriptions: the original `addInformation` lines are commented out in 1.7.10.
7. No new ores, materials, machines or fluids; all circuit items are plain `Item`s.
