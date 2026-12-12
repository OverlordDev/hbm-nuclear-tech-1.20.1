# Workshop slice: soldering station and rotary furnace

Port of `com.hbm.blocks.machine.MachineSolderingStation` /
`com.hbm.tileentity.machine.TileEntityMachineSolderingStation` and
`MachineRotaryFurnace` / `TileEntityMachineRotaryFurnace`, with
`SolderingRecipes` and `RotaryFurnaceRecipes`, to Minecraft 1.20.1 / Forge 47.4.29.

All Java code is in `com.hbm.port.machine.workshop`; nothing outside the slice was edited except
one additive helper method in `com.hbm.port.module.ModuleBurnTime` (`getHeatMod(ItemStack)`,
`getTimeMod(ItemStack)`, which expose the existing original heat/time tables).

## Files

Java:

- `RotaryMaterial.java` – original material ids 30/34/42/49/50, names, display names,
  `moltenColor`, the `MaterialShapes` quantities (8/72/648) and `maxOutput = 648 * 16 = 10,368`.
- `SolderingStationLayout.java` – dimensions `{0, 0, 1, 0, 1, 0}`, offset 0, 2 x 1 x 2 body,
  literal eight-entry `getAllPorts` table and the rotation matrix of
  `BlockDummyable.rotatePorts` / `MultiblockHandlerXR.rotate`.
- `RotaryFurnaceLayout.java` – dimensions `{4, 0, 1, 1, 2, 2}`, offset 1, 5 x 5 x 3 body, literal
  nine-entry `getAllPorts` table (the union of the tile's steam, fluid and smoke ports), eight
  port cells.
- `SolderingStationBlock.java`, `SolderingStationPartBlock.java`,
  `SolderingStationPartEntity.java`, `SolderingStationEntity.java`, `SolderingStationMenu.java`,
  `SolderingStationScreen.java`.
- `RotaryFurnaceBlock.java`, `RotaryFurnacePartBlock.java`, `RotaryFurnacePartEntity.java`,
  `RotaryFurnaceEntity.java`, `RotaryFurnaceMenu.java`, `RotaryFurnaceScreen.java`.
- `SolderingRecipe.java`, `SolderingRecipes.java`, `RotaryFurnaceRecipe.java`,
  `RotaryFurnaceRecipes.java`, `WorkshopIngredient.java`.
- `WorkshopRegistration.java`, `WorkshopBootstrap.java`, `WorkshopClient.java`,
  `WorkshopGameTests.java`.

Resources:

- `assets/hbm/blockstates/machine_soldering_station.json`, `machine_soldering_station_part.json`,
  `machine_rotary_furnace.json`, `machine_rotary_furnace_part.json`
- `assets/hbm/models/block/machine_soldering_station.json` (cube_all `block_steel`),
  `machine_rotary_furnace.json` (cube_all `brick_fire`)
- `assets/hbm/models/item/machine_soldering_station.json`, `machine_rotary_furnace.json`
- `assets/hbm/textures/gui/processing/gui_soldering_station.png`, `gui_rotary_furnace.png`
  (copied verbatim from 1.7.10)
- `data/hbm/loot_tables/blocks/machine_soldering_station.json`, `machine_rotary_furnace.json`
- `data/hbm/recipes/soldering/` (5 files), `data/hbm/recipes/rotary_furnace/` (2 files)

Merge bundle (`merge/workshops/`):

- `lang_en_us.json` … `lang_zh_cn.json` – block/GUI names, generated from the 1.7.10 files by
  `generate_lang.py` (UTF-8). `fr_fr` and `pl_pl` have no original values and fall back to en_US;
  `it_it` falls back for the rotary furnace only. Existing port lang files were not touched.
- `pickaxe_entries.json` – the four block ids for `minecraft:mineable/pickaxe`; the shared tag was
  not edited (see deviations).
- `ANVIL_RECIPE_FRAGMENT.txt` – the two original tier-2 anvil construction recipes, ready to paste.
- `TEST_OUTPUT.txt` – tail of the verification run, `NOTES.md` – this file.

## Machine values

Soldering station (`MachineSolderingStation`, `TileEntityMachineSolderingStation`):

| value | original |
| --- | --- |
| dimensions / offset | `{0, 0, 1, 0, 1, 0}` / 0, body 2 x 1 x 2 = 4 cells |
| hardness / resistance / texture | 5.0 / 30.0 / `block_steel` |
| slots | 11: toppings 0-2, PCB 3-4, solder 5, output 6, battery 7, fluid id 8, upgrades 9-10 |
| tank | `NONE`, 8,000 mB |
| base max power | 2,000 HE |
| progress step | `1 + overdrive` per tick |
| process time | `duration - duration * speed / 6 + duration * power / 3` |
| consumption | `(consumption + consumption * speed - consumption * power / 6) * 2^overdrive` |
| max power | `max(consumption * 20, power)` |
| idle values | consumption 100, intended max 2,000 |
| upgrades | SPEED/POWER/OVERDRIVE, each capped at 3 |
| output rule | same item+damage, `stackSize + output <= maxStackSize` |

Rotary furnace (`MachineRotaryFurnace`, `TileEntityMachineRotaryFurnace`):

| value | original |
| --- | --- |
| dimensions / offset | `{4, 0, 1, 1, 2, 2}` / 1, body 5 x 5 x 3 = 75 cells |
| hardness / resistance / texture | 5.0 / 10.0 / `brick_fire` |
| slots | 5: inputs 0-2, fluid id 3, solid fuel 4 |
| tanks | `NONE` 16,000 mB, `STEAM` 12,000 mB, `SPENTSTEAM` 120 mB |
| burn time | `ModuleBurnTime.getBurnTime(fuel) / 2` |
| burn heat | `ModuleBurnTime` heat table (coke/rocket/solid/balefire mods in the original table) |
| process speed | `max((float) burnHeat, 1)` |
| steam multiplier | `10 * log10(processSpeed) + 1` |
| progress | `progress += processSpeed / duration` |
| steam | `recipe.steam * steamUseMult` mB per tick |
| spent steam | one mB per 100 mB of used steam, as long as tank 2 has room |
| can process | burn time > 0, optional fluid type/amount, steam tank, spent-steam room, `steamUsed <= 100`, same material and `output + recipe <= maxOutput` |
| molten output | material + amount, `maxOutput = 10,368` (one ingot = 72, one block = 648) |

## Recipes

### Soldering (`hbm:soldering`)

28 recipes in 1.7.10; 5 ported, 23 skipped.

| output | duration | consumption | ingredients | fluid |
| --- | --- | --- | --- | --- |
| `hbm:circuit_analog` | 100 | 100 | vacuum tube x3, capacitor x2 / PCB x4 / lead wire x4 | – |
| `hbm:circuit_basic` | 200 | 250 | chip x4 / PCB x4 / lead wire x4 | – |
| `hbm:circuit_capacitor_board` | 200 | 300 | capacitor tantalium x3 / PCB x1 / lead wire x3 | PEROXIDE 250 |
| `hbm:upgrade_speed_1` | 200 | 1,000 | vacuum tube x4, capacitor x1 / upgrade template x1, red copper powder x4 / – | – |
| `hbm:upgrade_power_1` | 200 | 1,000 | vacuum tube x4, capacitor x1 / upgrade template x1, gold powder x4 / – | – |

Skipped (23): `circuit_advanced` (SULFURIC_ACID and rubber not ported), `circuit_bismoid`
(SOLVENT and hard plastic not ported), `circuit_quantum` (HELIUM4 and hard plastic not ported),
`controller` (PERFLUOROMETHYL and rubber not ported), `controller_advanced` (PERFLUOROMETHYL and
hard plastic not ported), `controller_quantum` (PERFLUOROMETHYL_COLD not ported), `sat_chip`
(output item not ported), `upgrade_effect_1` (emerald powder not ported), `upgrade_fortune_1`,
`upgrade_afterburn_1`, `upgrade_radius`, `upgrade_health` (output items, and for health the
lithium powder, are not ported), `upgrade_speed_2`, `upgrade_effect_2`, `upgrade_power_2`,
`upgrade_fortune_2`, `upgrade_afterburn_2` (ANY_PLASTIC ingot not ported), `upgrade_speed_3`,
`upgrade_effect_3`, `upgrade_power_3`, `upgrade_fortune_3`, `upgrade_afterburn_3` (SOLVENT and
rubber not ported) and `rtty_card` (OpenComputers and the card item are not ported).

### Rotary (`hbm:rotary_furnace`)

13 recipes in 1.7.10; 2 ported, 11 skipped.

| output | duration | steam | ingredients | fluid |
| --- | --- | --- | --- | --- |
| Steel 72 (1 ingot) | 100 | 100 | iron ingot x1, coal x1 | – |
| GunMetal 288 (4 ingots) | 200 | 100 | copper ingot x3, aluminium ingot x1 | – |

Skipped (11): `steel_from_coke` (ANY_COKE not ported), `steel_from_fragments`,
`steel_from_fragments_coke`, `steel_from_fragments_flux` (iron fragment not ported),
`desh` (`powder_desh_ready` not ported; LIGHTOIL exists), `weaponsteel` (GAS_COKER not ported),
`saturnite`, `saturnite_flux` (REFORMGAS and DURA dust not ported), `aluminium`,
`aluminium_flux` (SODIUM_ALUMINATE not ported) and `titanium`
(TITANIUM_TETRACHLORIDE not ported; the flux item exists).

No workbench recipe exists in 1.7.10; both machines are tier-2 anvil constructions. All
ingredients of both anvil recipes exist in the port, but the recipes are not registered here
because `AnvilRecipePortGameTests.TOTAL_CONSTRUCTION` is pinned to 35; the exact code is in
`ANVIL_RECIPE_FRAGMENT.txt`. Both machines are creative-only in this slice.

## Deviations (documented, not invented replacements)

1. **Ports.** The `TilePort`/`setupAllPorts` system is replaced by proxy cells on the part blocks
   (as in the arc welder and chemical plant slices). Soldering: every one of the four body cells
   carries `inventory().power().fluid()` originally, so every body cell has an
   `IFluidProxy + IEnergyProxy` part entity. Rotary: the eight cells of the original port table
   carry an `IFluidProxy` part entity; the other 66 shells are plain invisible dummies. Item
   handlers are not forwarded through proxies in this port yet (no slice does that), so the
   original per-port item access of the rotary furnace is informational only
   (`RotaryFurnaceEntity.getAccessibleSlotsAt`).
2. **Soldering port table.** The original `getAllPorts` table describes a 2 x 2 square one cell
   east of the actual `{0, 0, 1, 0, 1, 0}` body, so two of its eight entries (`{1,0,0}` and
   `{1,0,-1}`) land on air, exactly like the original `makeExtra` no-ops. The table is kept
   verbatim for the tests and the body's four cells are the proxy cells.
3. **Energy items.** `Library.chargeTEFromItems`/`IBatteryItem` are not ported. The battery slot
   exists but does not charge; cables still feed the machine through the port proxies.
4. **Collision prevention.** The original toggle is driven by an NBT control packet. There is no
   control packet in this port, so the field defaults to false; it is still read/written in NBT,
   used by `canProcess` and shown in the GUI.
5. **Upgrade/fluid/recipe packets.** The upgrade info provider, the fluid copier and the recipe
   output display packet are not ported. Upgrade levels are read directly from the two slots
   (summed per type, capped at 3), like `UpgradeManagerNT`.
6. **Rotary pollution and smoke.** `TileEntityMachinePolluting` (smoke tank, soot, venting) is not
   ported; the machine has the three original fluid tanks.
7. **Rotary casting.** `CrucibleUtil.pourSingleStack` and the foundry particle packet need a
   crucible acceptor and the `Mats`/`ItemScraps` material item system, neither of which is ported.
   The molten output therefore accumulates in the original `MaterialStack` equivalent and blocks
   at `maxOutput`, exactly like a furnace whose casting target is full. NBT keys `outType` (the
   original numeric material id) and `outAmount` are unchanged.
8. **Client visuals.** The 1.7.10 TESR models, animations and particles are not ported; both
   cores render as their original `cube_all` textures and the invisible shells use
   `minecraft:block/air`. GUI tank gauges use the port's flat fluid-colour fill instead of the
   original animated fluid atlas.
9. **Tool tags.** `requiresCorrectToolForDrops` is omitted because the shared
   `minecraft:mineable/pickaxe` tag is not edited by this slice (same rule as the anvil slice).
   The four ids are in `merge/workshops/pickaxe_entries.json`; after merging them the property can
   be enabled.
10. **Wiring.** `HbmPort.java` is not edited. `WorkshopBootstrap` is an
    `@Mod.EventBusSubscriber` that calls `WorkshopRegistration.register(modBus)` on
    `FMLConstructModEvent`, i.e. at the same lifecycle point as the HbmPort constructor. The merge
    can replace it with a direct call in `HbmPort`.
11. **ModuleBurnTime.** Two additive accessors were added to the port's existing class:
    `getHeatMod(ItemStack)` and `getTimeMod(ItemStack)`. No table value changed.

## Merge steps

1. Move `src/main/java/com/hbm/port/machine/workshop` and the resources listed above into the
   target tree.
2. Append `pickaxe_entries.json` values to `data/minecraft/tags/blocks/mineable/pickaxe.json`
   (and optionally add `.requiresCorrectToolForDrops()` in `WorkshopRegistration`).
3. Apply the two anvil construction entries from `ANVIL_RECIPE_FRAGMENT.txt` and bump
   `AnvilRecipePortGameTests.TOTAL_CONSTRUCTION` from 35 to 37.
4. Merge the eight keys of each `lang_<code>.json` into `assets/hbm/lang/<code>.json`.
5. Optionally replace `WorkshopBootstrap` with `WorkshopRegistration.register(modBus)` in the
   HbmPort constructor (constructor registration order is irrelevant to the deferred registers).

## Verification

From `port-1.20.1`, with `run/world` deleted beforehand:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `713 tests are now running!`, `========= 713 GAME TESTS COMPLETE ======================`,
`All 713 required tests passed :)`, `BUILD SUCCESSFUL in 1m 34s` (689 pre-existing + 24 new).
See `TEST_OUTPUT.txt`.
