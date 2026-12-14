# Cyclotron + PUREX slice (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.machine.cyclotron`.

Original sources: `com.hbm.blocks.machine.MachineCyclotron`, `com.hbm.blocks.machine.MachinePUREX`,
`com.hbm.tileentity.machine.TileEntityMachineCyclotron` (329 lines),
`com.hbm.tileentity.machine.TileEntityMachinePUREX` (292 lines and its `ModuleMachinePUREX`),
`com.hbm.inventory.recipes.CyclotronRecipes`, `com.hbm.inventory.recipes.PUREXRecipes`,
`com.hbm.inventory.container.ContainerMachineCyclotron`, `com.hbm.inventory.container.ContainerMachinePUREX`,
`com.hbm.inventory.gui.GUIMachineCyclotron`, `com.hbm.inventory.gui.GUIMachinePUREX`,
`com.hbm.tileentity.TilePortShapes.purex`, plus the `ModBlocks.machine_cyclotron` /
`ModBlocks.machine_purex` registrations and the ten `lang` files.

## Files

New Java (all under `port-1.20.1/src/main/java/com/hbm/port/machine/cyclotron`):

- `CyclotronLayout.java` - dimensions `{2, 0, 2, 2, 2, 2}`, offset 2, the 75-cell footprint, the
  twelve `getPorts()` connections, port-cell test, placement check.
- `CyclotronBlock.java` / `CyclotronPartBlock.java` / `CyclotronPartEntity.java` - core block, the
  74 invisible shells (twelve of them port proxies), plug installation and dismantling.
- `CyclotronEntity.java` - 12 slots, three tanks, power, progress, recipe matching, plugs, NBT.
- `CyclotronMenu.java` / `CyclotronScreen.java` - original slots and the 190 x 215 GUI.
- `CyclotronRecipes.java` - the ported recipe table and the skip list.
- `PurexLayout.java` - dimensions `{4, 0, 2, 2, 2, 2}`, offset 2, the 125-cell footprint, the
  sixteen `TilePortShapes.purex` connections.
- `PurexBlock.java` / `PurexPartBlock.java` / `PurexPartEntity.java` - core block and the 124
  invisible shells (sixteen port proxies).
- `PurexEntity.java` - 13 slots, three input tanks, one output tank, `ModuleMachinePUREX`
  semantics including auto-switch, NBT.
- `PurexMenu.java` / `PurexScreen.java` - original slots and the 176 x 256 GUI.
- `PurexRecipe.java` / `PurexRecipes.java` - `hbm:purex` recipe type and lookup helpers.
- `PurexBlockItem.java` - the original `ITooltipProvider` LSHIFT description.
- `CyclotronRegistration.java` - blocks, items, block entities, menus, recipe type/serializer,
  sound event, creative entries, `register(IEventBus)`.
- `CyclotronAutoRegistration.java` - mod-bus subscriber that calls `register` from
  `FMLConstructModEvent`; `HbmPort` is not edited.
- `CyclotronClientSetup.java` - `MenuScreens` wiring.
- `CyclotronGameTests.java` - 14 game tests.

New assets:

- `assets/hbm/blockstates/machine_{cyclotron,purex}{,_part}.json`
- `assets/hbm/models/block/machine_{cyclotron,purex}.json`, `assets/hbm/models/item/...`
- `assets/hbm/textures/block/cyclotron.png` (from `textures/blocks/cyclotron.png`)
- `assets/hbm/textures/gui/machine/gui_cyclotron.png`, `.../gui/processing/gui_purex.png`
- `assets/hbm/sounds/tool/upgradePlug.ogg` plus one `sounds.json` entry
- `data/hbm/recipes/purex/*.json` - 30 recipes
- `data/hbm/loot_tables/blocks/machine_{cyclotron,purex}.json` - self drop, `survives_explosion`
- `data/hbm/tags/blocks/cyclotron_mineable.json` - the four pickaxe entries

Generators (run from `port-1.20.1`): `build_cyclotron_assets.py`, `build_cyclotron_recipes.py`,
`build_cyclotron_lang.py`, `build_cyclotron_test_output.py`.

## Machine values (all original)

| | Cyclotron | PUREX |
|---|---|---|
| Block ids | `hbm:machine_cyclotron`, `hbm:machine_cyclotron_part` | `hbm:machine_purex`, `hbm:machine_purex_part` |
| Hardness / resistance | 5 / 10 | 5 / 30 |
| Texture | `hbm:block/cyclotron` | `hbm:block/block_steel` |
| Dimensions / offset | `{2, 0, 2, 2, 2, 2}` / 2 (5 x 3 x 5 = 75) | `{4, 0, 2, 2, 2, 2}` / 2 (5 x 5 x 5 = 125) |
| Ports | 12 cells (`getPorts()`) | 16 cells (`TilePortShapes.purex`, four dual-direction corners) |
| Slots | 0-2 particles, 3-5 targets, 6-8 outputs, 9 battery, 10-11 upgrades | 0 battery, 1 blueprint, 2-3 upgrades, 4-6 inputs, 7-12 outputs |
| Power | 1,000,000 HE/t, 100,000,000 HE buffer | `recipe.power` HE/t, `max(power, recipe.power * 100, 1,000,000)` |
| Time | 690 ticks (`progress += speed`) | `min(speed / duration, 1)` per tick |
| Tanks | WATER 32,000; SPENTSTEAM 32,000; AMAT 8,000 | 3 x 24,000 in, 1 x 24,000 out |
| Upgrades | speed `+1/tick`, power `-100,000 HE/t`, effectiveness `500/(level+1)` coolant, all capped at 3 | speed `1 + s/3 + o`, power `1 - p*0.25 + s + o*10/3`, capped at 3 |
| Menu / GUI | 12 + 36 slots, 190 x 215 | 13 + 36 slots, 176 x 256 |

Cyclotron NBT: `t0..t2` tanks (`<p>`, `<p>_max`, `<p>_type`, `<p>_p`), `progress` (int),
`power` (long), `plugs` (byte), inventory via `ContainerHelper`.
PUREX NBT: `i0..i2`, `o0`, `power`, `maxPower`, `progress0`, `recipe0`, `restrictedMode`,
inventory via `ContainerHelper`.

## Cyclotron recipes (28 ported of 42 lines)

Every entry consumes one particle and one target and adds its antimatter value to the AMAT tank.
`#` marks the 1.20 Forge tag standing in for the original ore name; a plain id is the single item
HBM registered under that ore name.

| Particle | Target | Output | AMAT |
|---|---|---|---|
| part_beryllium | powder_lithium (`dustLithium`) | powder_boron | 25 |
| part_beryllium | powder_quartz (`dustNetherQuartz`) | sulfur | 25 |
| part_beryllium | #forge:dusts/titanium | powder_iron | 25 |
| part_beryllium | #forge:dusts/cobalt | powder_copper | 25 |
| part_beryllium | powder_strontium | powder_niobium | 25 |
| part_beryllium | powder_cerium | powder_neodymium | 25 |
| part_beryllium | #forge:dusts/thorium | powder_uranium | 25 |
| part_carbon | powder_boron | powder_aluminium | 10 |
| part_carbon | #forge:dusts/sulfur | powder_titanium | 10 |
| part_carbon | #forge:dusts/titanium | powder_cobalt | 10 |
| part_carbon | powder_caesium | powder_lanthanium | 10 |
| part_carbon | powder_neodymium | powder_gold | 10 |
| part_carbon | ingot_mercury | powder_polonium | 10 |
| part_carbon | #forge:dusts/lead | powder_ra226 | 10 |
| part_carbon | powder_astatine | powder_actinium | 10 |
| part_copper | #forge:dusts/beryllium | powder_quartz | 15 |
| part_copper | #forge:dusts/coal | powder_bromine | 15 |
| part_copper | #forge:dusts/titanium | powder_strontium | 15 |
| part_copper | powder_iron (`dustIron`, no tag in the port) | powder_niobium | 15 |
| part_copper | powder_bromine | powder_iodine | 15 |
| part_copper | powder_strontium | powder_neodymium | 15 |
| part_copper | powder_niobium | powder_caesium | 15 |
| part_copper | powder_iodine | powder_polonium | 15 |
| part_copper | powder_caesium | powder_actinium | 15 |
| part_copper | #forge:dusts/gold | powder_uranium | 15 |
| part_plutonium | #forge:dusts/plutonium | powder_tennessine | 100 |
| part_plutonium | powder_tennessine | powder_australium | 100 |
| part_plutonium | pellet_charged | nugget_schrabidium | 1000 |

Skipped (14), never partially transferred:

| Count | Lines | Reason |
|---|---|---|
| 13 | the whole `part_lithium` series | `part_lithium` is not registered in the port (no item, no texture) |
| 1 | `part_plutonium` + `dustPhosphorus` -> `sulfur` | neither HBM nor the port registers a `dustPhosphorus` item or tag |

## PUREX recipes (30 ported of 52 entries)

| Name | Items in | Fluids in | Items out | Fluid out | t | HE/t | Group |
|---|---|---|---|---|---|---|---|
| purex.uzh | billet_uranium_fuel 1, billet_zirconium 3 | NITRIC_ACID 1000, HYDROGEN 4000 | billet_uzh 4 | - | 600 | 1000 | - |
| purex.flashgold | billet_au198 1, pellet_charged 1 | AMAT 1000 | billet_balefire_gold 2 | - | 600 | 1000 | - |
| purex.flashlead | billet_pb209 1, billet_balefire_gold 1 | AMAT 1000 | billet_flashlead 1 | - | 600 | 1000 | - |
| purex.zirnoxnu | waste_natural_uranium 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_u238 1, nugget_pu_mix 2, nugget_pu239 1, nuclear_waste_tiny 2 | - | 100 | 1000 | zirnox |
| purex.zirnoxmeu | waste_uranium 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_pu_mix 1, nugget_plutonium 2, nugget_technetium 1, nuclear_waste_tiny 2 | - | 100 | 1000 | zirnox |
| purex.zirnoxthmeu | waste_thorium 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_u238 1, nugget_th232 1, nugget_u233 2, nuclear_waste_tiny 2 | - | 100 | 1000 | zirnox |
| purex.zirnoxmox | waste_mox 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_pu_mix 1, nugget_technetium 1, nugget_u238 1, nuclear_waste_tiny 3 | - | 100 | 1000 | zirnox |
| purex.zirnoxmep | waste_plutonium 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_pu_mix 2, nugget_technetium 1, nuclear_waste_tiny 3 | - | 100 | 1000 | zirnox |
| purex.zirnoxheu233 | waste_u233 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_u235 1, nugget_neptunium 1, nugget_technetium 1, nuclear_waste_tiny 3 | - | 100 | 1000 | zirnox |
| purex.zirnoxheu235 | waste_u235 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_pu238 1, nugget_neptunium 1, nugget_technetium 1, nuclear_waste_tiny 3 | - | 100 | 1000 | zirnox |
| purex.zirnoxles | waste_schrabidium 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_beryllium 2, nugget_pu239 1, nuclear_waste_tiny 1, nuclear_waste_tiny 2 | - | 100 | 1000 | zirnox |
| purex.zirnoxzfbmox | waste_zfb_mox 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_zirconium 3, nugget_technetium 1, nugget_pu_mix 1, nuclear_waste_tiny 1 | - | 100 | 1000 | zirnox |
| purex.pwrmeu | pwr_fuel_depleted_meu 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_u238 3, nugget_plutonium 4, nugget_technetium 2, nuclear_waste_tiny 3 | - | 100 | 2500 | pwr |
| purex.pwrheu233 | pwr_fuel_depleted_heu233 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_u235 3, nugget_pu238 3, nugget_technetium 1, nuclear_waste_tiny 5 | - | 100 | 2500 | pwr |
| purex.pwrheu235 | pwr_fuel_depleted_heu235 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_neptunium 3, nugget_pu238 3, nugget_technetium 1, nuclear_waste_tiny 5 | - | 100 | 2500 | pwr |
| purex.pwrmen | pwr_fuel_depleted_men 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_u238 3, nugget_pu239 4, nugget_technetium 2, nuclear_waste_tiny 3 | - | 100 | 2500 | pwr |
| purex.pwrhen237 | pwr_fuel_depleted_hen237 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_pu238 2, nugget_pu239 4, nugget_technetium 1, nuclear_waste_tiny 5 | - | 100 | 2500 | pwr |
| purex.pwrmox | pwr_fuel_depleted_mox 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_u238 3, nugget_pu240 4, nugget_technetium 2, nuclear_waste_tiny 3 | - | 100 | 2500 | pwr |
| purex.pwrmep | pwr_fuel_depleted_mep 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_lead 2, nugget_pu_mix 4, nugget_technetium 2, nuclear_waste_tiny 3 | - | 100 | 2500 | pwr |
| purex.pwrhep239 | pwr_fuel_depleted_hep239 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_pu_mix 2, nugget_pu240 4, nugget_technetium 1, nuclear_waste_tiny 5 | - | 100 | 2500 | pwr |
| purex.pwrhep241 | pwr_fuel_depleted_hep241 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_lead 3, nugget_zirconium 2, nugget_technetium 1, nuclear_waste_tiny 6 | - | 100 | 2500 | pwr |
| purex.pwrmea | pwr_fuel_depleted_mea 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_lead 3, nugget_zirconium 2, nugget_technetium 1, nuclear_waste_tiny 6 | - | 100 | 2500 | pwr |
| purex.pwrhea242 | pwr_fuel_depleted_hea242 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_lead 3, nugget_zirconium 2, nugget_technetium 1, nuclear_waste_tiny 6 | - | 100 | 2500 | pwr |
| purex.pwrbfbam | pwr_fuel_depleted_bfb_am_mix 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_am_mix 9, nugget_pu_mix 2, nugget_bismuth 6, nuclear_waste_tiny 1 | - | 100 | 2500 | pwr |
| purex.pwrbfpu241 | pwr_fuel_depleted_bfb_pu241 1 | KEROSENE 500, NITRIC_ACID 250 | nugget_pu241 9, nugget_pu_mix 2, nugget_bismuth 6, nuclear_waste_tiny 1 | - | 100 | 2500 | pwr |
| purex.thoriumsalt | nugget_th232 2 | THORIUM_SALT_DEPLETED 16000 | nugget_u233 1 (50%), nuclear_waste_tiny 1 (25%) | THORIUM_SALT 16000 | 20 | 10000 | - |
| purex.icf | icf_pellet_depleted 1 | - | icf_pellet_empty 1, pellet_charged 1, powder_iron 1 | HELIUM4 1250 | 300 | 10000 | - |
| purex.schrabzirnox | waste_plutonium 1 | SOLVENT 4000, SCHRABIDIC 250 | powder_schrabidium 1, nugget_technetium 3, nuclear_waste_tiny 4 | - | 200 | 50000 | schrab |
| purex.schrabpwr | pwr_fuel_depleted_mep 1 | SOLVENT 4000, SCHRABIDIC 250 | powder_schrabidium 1, nugget_technetium 3, nuclear_waste_tiny 4 | - | 200 | 50000 | schrab |
| purex.schrabmen | pwr_fuel_depleted_men 1 | SOLVENT 4000, SCHRABIDIC 250 | powder_schrabidium 1, nugget_technetium 3, nuclear_waste_tiny 4 | - | 200 | 50000 | schrab |

Skipped (22), also listed in `PurexRecipes.SKIPPED_NAMES`:

| Count | Names | Reason |
|---|---|---|
| 4 | `purex.pilepu239`, `purex.pilergp`, `purex.pilethorium`, `purex.pilewaste` | `pile_rod` is not ported |
| 2 | `purex.pwrhes326`, `purex.pwrhes327` | output `nugget_euphemium` is not ported |
| 10 | `purex.watz{schrab,hes,mes,les,hen,meu,mep,lead,boron,du}` | `watz_pellet_depleted` is not ported |
| 2 | `purex.watznaqadah`, `purex.watznaqadria` | conditional naquadria lines: no `watz_pellet_depleted`, no naquadria ore |
| 3 | `purex.vit{liquid,gaseous,solid}` | input block `ModBlocks.sand_mix` and output `nuclear_waste_vitrified` are not ported |
| 1 | `purex.schraranium` | input `ingot_schraranium` is not ported |

## Deviations

1. **Render.** `TileEntityMachineCyclotron`/`PUREX` are TESR machines in 1.7.10. The port renders
   the core as a flat cube (cyclotron texture / `block_steel`) and the shells as invisible parts.
   The PUREX audio loop and the client animation are not ported.
2. **Battery slots.** `Library.chargeTEFromItems` is omitted because the port has no
   `IBatteryItem` API and no battery items. The battery slots keep the original
   `isItemValidForSlot` answers (`PUREX` slot 0 accepts anything, the cyclotron's original answer
   was false) and are otherwise inert.
3. **Ports.** `TilePort`/`setupAllPorts`/`updatePortPIFIFO` are replaced by the passive ring part
   entities forwarding both capabilities to the core, exactly like the chemical-plant slice.
   `networkPackNT` is replaced by `ContainerData`.
4. **Cyclotron sided slots.** `getAccessibleSlotsFromSide` returned a different list per port cell;
   1.20 only provides the face, so `getSlotsForFace` returns the union
   `{0,1,2,3,4,5,6,7,8}`. Per-slot item validation still gates particles (0-2) and targets (3-5).
5. **Cyclotron `transferStackInSlot`.** The original compares `index <= 15` although only slots
   0..11 are machine slots; the port uses the correct machine boundary.
6. **Item comparison.** `ItemStack.isSameItemSameTags` stands in for the original
   `getItem()`/`getItemDamage()` pair (no ported cyclotron output carries NBT).
7. **Sound.** The original id `hbm:item.upgradePlug` cannot be a 1.20 resource location because of
   the upper-case `P`; the port registers `hbm:item.upgradeplug` with the original
   `sounds/tool/upgradePlug.ogg`.
8. **Plugs.** `getItemForPlug` 0 (`powder_balefire`) and 3 (`coin_maskman`) are ported; 1
   (`book_of_`) and 2 (`diamond_gavel`) are not registered, so those two plug bits cannot be set.
   The plug bits still round-trip through NBT.
9. **Upgrade info.** `IUpgradeInfoProvider`/`UpgradeManagerNT` are replaced by direct tier sums
   capped at the original maximum of 3; the GUI's upgrade info panel is not drawn.
10. **Redstone over radio / `IFluidCopiable` / Energy-Control info.** Not ported; those systems or
    interfaces do not exist in this slice.
11. **Blueprint slot.** PUREX recipes are not pooled in the original, so the blueprint slot only
    accepts `BlueprintItem` and has no effect, as before.
12. **`maxPower` floor.** The PORT's `setPower` clamps into `[0, maxPower]` (stage-1 contract); the
    original assigned the value directly. No caller feeds a larger value.

## Integration

- `CyclotronRegistration.register(IEventBus)` is called from
  `CyclotronAutoRegistration.onConstruct(FMLConstructModEvent)`; `HbmPort` is unchanged. Add
  `CyclotronRegistration.register(modBus);` next to the other calls during the merge and the guard
  makes the automatic path a no-op.
- The pickaxe entries live in the slice-local `data/hbm/tags/blocks/cyclotron_mineable.json`; that
  tag is referenced once from `data/minecraft/tags/blocks/mineable/pickaxe.json`
  (`#hbm:cyclotron_mineable`), following the existing slice pattern (pyrocoker, powergen, ...).
- `assets/hbm/sounds.json` gained the single `item.upgradeplug` entry.

## Tests

14 new game tests in `CyclotronGameTests`: block ids/properties/loot/pickaxe tag, both multiblock
footprints and port tables with build/dismantle/rebuild, the 42-line cyclotron table (28 ported,
14 skipped) and an exact recipe, the PUREX recipe table (30 loaded, 22 skipped, groups, chances),
an exact 690-tick cyclotron cycle and an exact 600-tick PUREX cycle with their power and coolant
values, the no-power/no-input/no-coolant stops, both NBT round-trips and both menus (slot
coordinates, take-only slots, sync values and shift-click routing).

Verification, from `port-1.20.1` after deleting `run/world`:

    .\gradlew.bat build runGameTestServer --console=plain

Result: `All 1215 required tests passed :)` (1201 existing + 14 new) and
`BUILD SUCCESSFUL`. The tail is in `TEST_OUTPUT.txt`. Four full runs of the final tree were green;
three other runs during the session failed only in pre-existing explosives tests
(`fuseValuesAndTriggersMatchOriginal` twice, `blastRadiiAndBlockDestruction` once). Both are
random/entity-section-tracking assertions in a slice this port does not touch, on a test server
that logged being hundreds of ticks behind; each passed on the following run without any code
change.
