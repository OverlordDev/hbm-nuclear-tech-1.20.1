# Assembly factory (`machine_assembly_factory`) port

Slice of HBM's Nuclear Tech Mod ported to Minecraft 1.20.1 / Forge 47.4.29.
Package: `com.hbm.port.machine.assemblyfactory`. Everything lives in this worktree and is not
committed.

## Original sources

- `com/hbm/blocks/machine/MachineAssemblyFactory.java` (105 lines): dims `{2, 0, 2, 2, 2, 2}`,
  placement offset 2, 20 `TilePortShapes.purex` port entries on 16 distinct ring cells, cool/fluid/IO
  port helpers.
- `com/hbm/tileentity/machine/TileEntityMachineAssemblyFactory.java` (766 lines): 60 slots,
  four assembler modules, 4 + 4 module tanks, water/spent-steam, upgrades, power, NBT, ROR.
- `com/hbm/inventory/recipes/AssemblyMachineRecipes.java`: the shared recipe table.
- `com/hbm/inventory/container/ContainerMachineAssemblyFactory.java` and
  `com/hbm/inventory/gui/GUIMachineAssemblyFactory.java`: 256 x 240 GUI.
- `com/hbm/module/machine/ModuleMachineAssembler.java`, `ModuleMachineBase.java`: module process
  logic.

## Machine values (all original)

| value | original | port |
| --- | --- | --- |
| multiblock | `getDimensions() = {2,0,2,2,2,2}`, offset 2 | 5 x 3 x 5 = 75 cells, core in the middle of the footprint |
| dummy cells | 74 `BlockDummyable` shells | 74 invisible `machine_assembly_factory_part` cells |
| ports | `TilePortShapes.purex` = 16 ring cells | 16 ring cells, each with `AssemblyFactoryPartEntity` |
| coolant cells | `getCoolantPort()` = +-2 along facing, +-1 across | `AssemblyFactoryLayout.coolantPositions` (subset of the ring) |
| item IO cells | `getIOPos()` = +-3 along facing, +-1 across | `AssemblyFactoryLayout.ioPositions` (outside the footprint, no blocks) |
| inventory | `super(60)` | 60 slots |
| battery | slot 0 | slot 0 (inert, see deviations) |
| upgrades | `checkSlots(slots, 1, 3)` | slots 1..3 |
| module `i` | `4 + i*14` template, `5 + i*14` .. `16 + i*14` inputs, `17 + i*14` output | identical |
| energy buffer | `maxPower = max(power, sum(recipe.power*100), 1_000_000)` | identical |
| power draw | `recipe.power * (pow * 2)` per module and tick | identical |
| process step | `min(speed * 2 / duration, 1)` per module and tick | identical |
| speed upgrade | `1 + min(level,3)/3 + min(overdrive,3)` | identical, then x2 |
| power upgrade | `1 - min(power,3)*0.25 + min(speed,3) + min(overdrive,3)*10/3` | identical, then x2 |
| cooling | `canCool() = water >= 100 && lps <= 3900`; 100 mB water -> 100 mB spent steam per processed module and tick | identical |
| module tanks | four `FluidTank(NONE, 4_000)` in, four out | identical |
| water / steam | `FluidTank(WATER, 4_000)` / `FluidTank(SPENTSTEAM, 4_000)` | identical |
| NBT | `i0..i3`, `o0..o3`, `w`, `s`, `power`, `maxPower`, `progress<i>`, `recipe<i>`, `restrictedMode` | identical |
| name | `container.machineAssemblyFactory` | `container.hbm.machineAssemblyFactory` |
| block | iron, hardness 5, resistance 30, `block_steel` texture | identical |

The factory keeps the original `restrictedMode` per module (always false here: the port has no ROR
channel, so `setRecipe(..., true)` is never called). One original quirk is reproduced verbatim: the
module NBT key `restrictedMode` is not indexed, so the last module wins on load; it is always false.

## Recipes

The original factory and assembly machine share `AssemblyMachineRecipes`. The port's
`hbm:assembly` set is pinned by existing tests (16 recipes, and `drillbit_steel`, `part_carbon`,
`machine_pumpjack`, `machine_centrifuge` are asserted absent), so the factory uses its own
`hbm:assembly_factory` recipe type with the same JSON shape (`inputs` with `ingredient`/`count`,
`output`, `duration`, `power`, optional `pool`, optional `group`). Serializer and type live in
`AssemblyFactoryRegistration`; the data is under `data/hbm/recipes/assembly_factory/`.

- 16 recipes are the same entries the assembly machine already ships, copied with the new type
  (plate_aluminium, plate_bismuth, plate_copper, plate_gold, plate_iron, plate_lead, plate_steel,
  plate_titanium, hazcloth, part_circuit_chip, machine_assembly_machine, machine_compressor,
  machine_diesel, machine_fluidtank, machine_shredder, pwr_heatex).
- 19 recipes are factory additions whose ingredients, fluids and outputs exist in this port:
  plate_dura_steel, plate_dalekanium, asbestos_cloth, filter_coal, rtg_unit, magnetron,
  part_beryllium, part_carbon, part_copper, part_plutonium, machine_flare, pwr_reflector,
  pellet_buckshot, warhead_generic_small, warhead_cluster_small, warhead_cluster_medium,
  warhead_cluster_large, fusion_blanket, warhead_mirv.
- 35 recipes total; the table below is generated from the JSON files.

| id | duration | power | inputs | output | pool / group |
| --- | --- | --- | --- | --- | --- |
| `asbestos_cloth` | 50 | 100 | tag `forge:ingots/asbestos` x1<br>`minecraft:string` x8 | `hbm:asbestos_cloth` x4 | - |
| `filter_coal` | 50 | 100 | tag `forge:dusts/coal` x4<br>`minecraft:string` x2<br>`minecraft:paper` x1 | `hbm:filter_coal` x1 | - |
| `fusion_blanket` | 100 | 100 | tag `forge:plates/welded/tungsten` x1<br>tag `forge:plates/welded/steel` x2<br>tag `forge:ingots/beryllium` x4 | `hbm:fusion_component` x4 nbt `{"FusionVariant":2,"CustomModelData":2}` | - |
| `hazcloth` | 50 | 100 | tag `forge:dusts/lead` x4<br>`minecraft:string` x8 | `hbm:hazmat_cloth` x4 | - |
| `machine_assembly_machine` | 200 | 100 | tag `forge:ingots/steel` x4<br>tag `forge:plates/copper` x4<br>`hbm:motor` x2<br>`hbm:circuit_basic` x1 | `hbm:machine_assembly_machine` x1 | - |
| `machine_compressor` | 200 | 100 | tag `forge:plates/cast_steel` x8<br>tag `forge:plates/copper` x4<br>tag `forge:shells/steel` x2<br>`hbm:motor` x3<br>`hbm:circuit_analog` x1 | `hbm:machine_compressor` x1 | - |
| `machine_diesel` | 200 | 100 | tag `forge:shells/steel` x1<br>tag `forge:plates/cast_copper` x2<br>`hbm:coil_copper` x4 | `hbm:machine_diesel` x1 | - |
| `machine_flare` | 100 | 100 | tag `forge:plates/steel` x12<br>tag `forge:plates/copper` x4<br>tag `forge:shells/steel` x4<br>`hbm:thermo_element` x3 | `hbm:machine_flare` x1 | - |
| `machine_fluidtank` | 200 | 100 | tag `forge:plates/steel` x8<br>tag `forge:shells/steel` x4 | `hbm:machine_fluidtank` x1 | - |
| `machine_shredder` | 100 | 100 | tag `forge:plates/steel` x8<br>tag `forge:plates/copper` x4<br>`hbm:motor` x2 | `hbm:machine_shredder` x1 | - |
| `magnetron` | 40 | 100 | tag `forge:plates/copper` x3<br>tag `forge:wires/fine/tungsten` x4 | `hbm:magnetron` x1 | - |
| `part_beryllium` | 40 | 100 | tag `forge:dusts/beryllium` x1 | `hbm:part_beryllium` x8 | group `autoswitch.cyclotron` |
| `part_carbon` | 40 | 100 | tag `forge:dusts/coal` x1 | `hbm:part_carbon` x8 | group `autoswitch.cyclotron` |
| `part_circuit_chip` | 50 | 250 | `hbm:plate_polymer` x1<br>`hbm:circuit_silicon` x1<br>tag `forge:wires/fine/gold` x1 | `hbm:circuit_chip` x1 | - |
| `part_copper` | 40 | 100 | tag `forge:dusts/copper` x1 | `hbm:part_copper` x8 | group `autoswitch.cyclotron` |
| `part_plutonium` | 40 | 100 | tag `forge:dusts/plutonium` x1 | `hbm:part_plutonium` x8 | group `autoswitch.cyclotron` |
| `pellet_buckshot` | 50 | 100 | tag `forge:nuggets/lead` x6 | `hbm:pellet_buckshot` x1 | - |
| `plate_aluminium` | 60 | 100 | tag `forge:ingots/aluminum` x1 | `hbm:plate_aluminium` x1 | pool `alt.plates`<br>group `autoswitch.plates` |
| `plate_bismuth` | 200 | 100 | `hbm:nugget_bismuth` x2<br>`hbm:billet_u238` x2<br>tag `forge:dusts/niobium` x1 | `hbm:plate_bismuth` x1 | - |
| `plate_copper` | 60 | 100 | tag `forge:ingots/copper` x1 | `hbm:plate_copper` x1 | pool `alt.plates`<br>group `autoswitch.plates` |
| `plate_dalekanium` | 200 | 100 | `hbm:block_meteor` x1 | `hbm:plate_dalekanium` x1 | - |
| `plate_dura_steel` | 60 | 100 | tag `forge:ingots/durasteel` x1 | `hbm:plate_dura_steel` x1 | pool `alt.plates`<br>group `autoswitch.plates` |
| `plate_gold` | 60 | 100 | tag `forge:ingots/gold` x1 | `hbm:plate_gold` x1 | pool `alt.plates`<br>group `autoswitch.plates` |
| `plate_iron` | 60 | 100 | tag `forge:ingots/iron` x1 | `hbm:plate_iron` x1 | pool `alt.plates`<br>group `autoswitch.plates` |
| `plate_lead` | 60 | 100 | tag `forge:ingots/lead` x1 | `hbm:plate_lead` x1 | pool `alt.plates`<br>group `autoswitch.plates` |
| `plate_steel` | 60 | 100 | tag `forge:ingots/steel` x1 | `hbm:plate_steel` x1 | pool `alt.plates`<br>group `autoswitch.plates` |
| `plate_titanium` | 60 | 100 | tag `forge:ingots/titanium` x1 | `hbm:plate_titanium` x1 | pool `alt.plates`<br>group `autoswitch.plates` |
| `pwr_heatex` | 200 | 500 | tag `forge:plates/cast_copper` x4<br>`hbm:motor` x1 | `hbm:pwr_heatex` x1 | - |
| `pwr_reflector` | 200 | 500 | tag `forge:plates/cast_steel` x2<br>`hbm:neutron_reflector` x4 | `hbm:pwr_reflector` x4 | - |
| `rtg_unit` | 100 | 100 | tag `forge:plates/cast_lead` x2<br>tag `forge:plates/copper` x4<br>`hbm:thermo_element` x2 | `hbm:rtg_unit` x1 | - |
| `warhead_cluster_large` | 400 | 100 | `hbm:warhead_generic_large` x1<br>`hbm:pellet_cluster` x8 | `hbm:warhead_cluster_large` x1 | - |
| `warhead_cluster_medium` | 200 | 100 | `hbm:warhead_generic_medium` x1<br>`hbm:pellet_cluster` x4 | `hbm:warhead_cluster_medium` x1 | - |
| `warhead_cluster_small` | 100 | 100 | `hbm:warhead_generic_small` x1<br>`hbm:pellet_cluster` x2 | `hbm:warhead_cluster_small` x1 | - |
| `warhead_generic_small` | 100 | 100 | tag `forge:plates/titanium` x4<br>`hbm:ball_dynamite` x2<br>`hbm:circuit_chip` x1 | `hbm:warhead_generic_small` x1 | - |
| `warhead_mirv` | 600 | 100 | tag `forge:plates/cast_titanium` x12<br>tag `forge:plates/cast_lead` x6<br>`hbm:billet_pu239` x8<br>`hbm:ball_tatb` x12<br>`hbm:circuit_controller_advanced` x2 | `hbm:warhead_mirv` x1 | - |

### Original name mapping (factory additions)

| original | port file | original values |
| --- | --- | --- |
| `ass.platedura` | `plate_dura_steel` | 60 t, 100 HE/t, pool `alt.plates`, group `autoswitch.plates` |
| `ass.dalekanium` | `plate_dalekanium` | 200 t, 100 HE/t |
| `ass.firecloth` | `asbestos_cloth` | 50 t, 100 HE/t |
| `ass.filtercoal` | `filter_coal` | 50 t, 100 HE/t |
| `ass.rtgunit` | `rtg_unit` | 100 t, 100 HE/t |
| `ass.magnetron` | `magnetron` | 40 t, 100 HE/t |
| `ass.partberyl` | `part_beryllium` | 40 t, 100 HE/t, group `autoswitch.cyclotron` |
| `ass.partcoal` | `part_carbon` | 40 t, 100 HE/t, group `autoswitch.cyclotron` |
| `ass.partcop` | `part_copper` | 40 t, 100 HE/t, group `autoswitch.cyclotron` |
| `ass.partplut` | `part_plutonium` | 40 t, 100 HE/t, group `autoswitch.cyclotron` |
| `ass.flarestack` | `machine_flare` | 100 t, 100 HE/t |
| `ass.pwrreflector` | `pwr_reflector` | 200 t, 500 HE/t |
| `ass.buckshot` | `pellet_buckshot` | 50 t, 100 HE/t |
| `ass.warheadhe1` | `warhead_generic_small` | 100 t, 100 HE/t |
| `ass.warheadcl1` | `warhead_cluster_small` | 100 t, 100 HE/t |
| `ass.warheadcl2` | `warhead_cluster_medium` | 200 t, 100 HE/t |
| `ass.warheadcl3` | `warhead_cluster_large` | 400 t, 100 HE/t |
| `ass.fusionblanket` | `fusion_blanket` | 100 t, 100 HE/t, output `fusion_component` metadata 2 (`FusionVariant=2`) |
| `ass.warheadthermonuke` | `warhead_mirv` | 600 t, 100 HE/t, 4,000 mB deuterium input |

Ingredient mapping used for the port: `OreDictStack` becomes a `forge:` tag (`STEEL.plate()` ->
`forge:plates/steel`, `CU.ingot()` -> `forge:ingots/copper`, `DURA.ingot()` ->
`forge:ingots/durasteel`, `PB.plateCast()` -> `forge:plates/cast_lead`, `W.plateWelded()` ->
`forge:plates/welded/tungsten`, ...), `ComparableStack(ModItems.x)` becomes `hbm:x`,
`ComparableStack(Items.x)` becomes `minecraft:x`, and the 1.7.10 metadata subtypes use the port's
per-subtype items (`circuit_chip`, `billet_u238`, ...). `inputItemsEx`/`inputFluidsEx` (the 528
mode alternates) are not part of the port and are not used.

## Skipped recipes

All remaining entries of `AssemblyMachineRecipes` are skipped because at least one ingredient,
fluid or output does not exist in this port. The table lists the first missing token of each entry;
the port therefore stays creative-only for those items. The skipped list includes the factory's own
crafting entry `ass.assemfac` (16 durasteel ingots, 8 resistant alloy ingots, 16 rubber ingots,
8 boron ingots, 4 steel shells, 12 motors, 16 basic circuits): `RUBBER.ingot()` has no item/tag in
the port and `ASSEMBLY` has no `ANY_RESISTANTALLOY` tag, so the factory itself is creative-only
until those materials are ported.

| original recipe | first missing ingredient / fluid / output |
| --- | --- |
| `ass.plateschrab` | `SA326.ingot()` |
| `ass.platecmb` | `CMB.ingot()` |
| `ass.plategunmetal` | `GUNMETAL.ingot()` |
| `ass.plateweaponsteel` | `WEAPONSTEEL.ingot()` |
| `ass.platesaturnite` | `BIGMT.ingot()` |
| `ass.platemixed` | `BIGMT.plate(), 1` |
| `ass.platedesh` | `DESH.ingot(), 4` |
| `ass.exsteelplating` | `output ModItems.item_expensive` |
| `ass.exheavyframe` | `ANY_PLASTIC.ingot(), 8` |
| `ass.excircuit` | `RUBBER.ingot(), 4` |
| `ass.exleadplating` | `B.ingot(), 2` |
| `ass.exferroplating` | `FERRO.plateCast(), 4` |
| `ass.excomputer` | `ModItems.item_expensive, 3, EnumExpensiveType.CIRCUIT` |
| `ass.bronzetubes` | `ANY_BISMOIDBRONZE.plateCast(), 4` |
| `ass.explastic` | `ANY_HARDPLASTIC.ingot(), 4` |
| `ass.exgold` | `output ModItems.item_expensive` |
| `ass.chipBismoid` | `ANY_BISMOID.nugget()` |
| `ass.chipQuantum` | `ANY_HARDPLASTIC.ingot(), 2` |
| `ass.atomicClock` | `ANY_PLASTIC.ingot(), 2` |
| `ass.analogAlt` | `ANY_PLASTIC.ingot(), 4` |
| `ass.factorioChip` | `RUBBER.ingot(), 2` |
| `ass.atomicClockAlt` | `ANY_PLASTIC.ingot(), 4` |
| `ass.flashdrive` | `ANY_PLASTIC.ingot(), 2` |
| `ass.diskdrive` | `ANY_PLASTIC.ingot(), 8` |
| `ass.centrifugetower` | `DURA.plate(), 4` |
| `ass.reactorcore` | `DURA.plate(), 8` |
| `ass.thermoelement` | `NETHERQUARTZ.dust(), 2` |
| `ass.thermoelementsilicon` | `SI.billet(), 1` |
| `ass.titaniumdrill` | `DURA.plateCast(), 1` |
| `ass.entanglementkit` | `DURA.plateCast(), 4` |
| `ass.protoreactor` | `KEY_BROWN, 3` |
| `ass.pilepabe` | `output ModItems.pile_rod` |
| `ass.pilepobe` | `output ModItems.pile_rod` |
| `ass.pilezr` | `ZR.billet(), 1` |
| `ass.pilenu` | `U.billet(), 3` |
| `ass.pilethorium` | `TH232.billet(), 3` |
| `ass.partlith` | `LI.dust(), 1` |
| `ass.cmbtile` | `ANY_CONCRETE.any(), 4` |
| `ass.cmbbrick` | `MAGTUNG.ingot(), 8` |
| `ass.sealframe` | `output ModBlocks.seal_frame` |
| `ass.sealcontroller` | `ANY_PLASTIC.ingot(), 4` |
| `ass.yellowbarrel` | `output ModBlocks.yellow_barrel` |
| `ass.vitrifiedbarrel` | `ModItems.nuclear_waste_vitrified, 10` |
| `ass.vaultdoor` | `ANY_RUBBER.ingot(), 12` |
| `ass.blastdoor` | `ANY_RUBBER.ingot(), 2` |
| `ass.firedoor` | `DURA.bolt(), 8` |
| `ass.seal` | `ANY_RUBBER.ingot(), 36` |
| `ass.slidingdoor` | `ANY_RUBBER.ingot(), 4` |
| `ass.vehicledoor` | `DURA.bolt(), 16` |
| `ass.waterdoor` | `DURA.bolt(), 4` |
| `ass.qedoor` | `DURA.bolt(), 32` |
| `ass.queslidingdoor` | `DURA.bolt(), 4` |
| `ass.roundairlock` | `DURA.bolt(), 16` |
| `ass.secureaccess` | `DURA.bolt(), 32` |
| `ass.slidingseal` | `DURA.bolt(), 4` |
| `ass.silohatch` | `STEEL.plateWelded(), 4` |
| `ass.silohatchlarge` | `STEEL.plateWelded(), 6` |
| `ass.cargodoor` | `DURA.bolt(), 4` |
| `ass.capnuka` | `output ModBlocks.block_cap` |
| `ass.capquantum` | `output ModBlocks.block_cap` |
| `ass.capsparkle` | `output ModBlocks.block_cap` |
| `ass.caprad` | `output ModBlocks.block_cap` |
| `ass.capfritz` | `output ModBlocks.block_cap` |
| `ass.capkorl` | `output ModBlocks.block_cap` |
| `ass.chemplant` | `CU.pipe(), 2` |
| `ass.chemplantAlt` | `DURA.plate(), 8` |
| `ass.purex` | `RUBBER.pipe(), 8` |
| `ass.precass` | `output ModBlocks.machine_precass` |
| `ass.sal9000` | `ANY_RESISTANTALLOY.ingot(), 16` |
| `ass.centrifuge` | `ANY_PLASTIC.ingot(), 4` |
| `ass.gascent` | `ANY_PLASTIC.ingot(), 8` |
| `ass.arcfurnace` | `ANY_CONCRETE.any(), 12` |
| `ass.acidizer` | `STEEL.plateWelded(), 2` |
| `ass.electrolyzer` | `RUBBER.ingot(), 8` |
| `ass.rtg` | `ANY_PLASTIC.ingot(), 4` |
| `ass.derrick` | `STEEL.pipe(), 4` |
| `ass.pumpjack` | `DURA.plate(), 8` |
| `ass.fracker` | `STEEL.pipe(), 12` |
| `ass.refinery` | `STEEL.plateWelded(), 3` |
| `ass.crackingtower` | `DESH.ingot(), 12` |
| `ass.radiolysis` | `ANY_RESISTANTALLOY.ingot(), 4` |
| `ass.coker` | `STEEL.plateWelded(), 8` |
| `ass.vaccumrefinery` | `ANY_RESISTANTALLOY.ingot(), 4` |
| `ass.reformer` | `ANY_RESISTANTALLOY.ingot(), 4` |
| `ass.hydrotreater` | `STEEL.plateWelded(), 8` |
| `ass.pyrooven` | `STEEL.plateWelded(), 16` |
| `ass.liquefactor` | `ANY_TAR.any(), 4` |
| `ass.solidifier` | `ANY_PLASTIC.ingot(), 4` |
| `ass.compactcompressor` | `CU.pipe(), 4` |
| `ass.epress` | `ANY_RUBBER.ingot(), 4` |
| `ass.fel` | `ANY_PLASTIC.ingot(), 16` |
| `ass.silex` | `DESH.ingot(), 4` |
| `ass.excavator` | `output ModBlocks.machine_excavator` |
| `ass.drillsteel` | `output ModItems.drillbit` |
| `ass.drillsteeldiamond` | `DIAMOND.dust(), 16` |
| `ass.drilldura` | `ANY_PLASTIC.ingot(), 12` |
| `ass.drillduradiamond` | `DIAMOND.dust(), 24` |
| `ass.drilldesh` | `DESH.ingot(), 16` |
| `ass.drilldeshdiamond` | `DIAMOND.dust(), 32` |
| `ass.drilltc` | `ANY_RESISTANTALLOY.ingot(), 20` |
| `ass.drilltcdiamond` | `DIAMOND.dust(), 48` |
| `ass.drillferro` | `ANY_RESISTANTALLOY.ingot(), 12` |
| `ass.drillferrodiamond` | `DIAMOND.dust(), 56` |
| `ass.slopper` | `CU.pipe(), 3` |
| `ass.mininglaser` | `DURA.plate(), 4` |
| `ass.teleporter` | `DURA.plate(), 12` |
| `ass.radar` | `ANY_RUBBER.ingot(), 12` |
| `ass.radarlarge` | `STEEL.plateWelded(), 6` |
| `ass.forcefield` | `DURA.plate(), 8` |
| `ass.strandcaster` | `CU.plateWelded(), 2` |
| `ass.assemfac` | `ANY_RESISTANTALLOY.ingot(), 8` |
| `ass.chemfac` | `ANY_RESISTANTALLOY.ingot(), 8` |
| `ass.combustiongen` | `output ModBlocks.machine_combustion_engine` |
| `ass.pistonsetsteel` | `output ModItems.piston_set` |
| `ass.pistonsetdura` | `DURA.bolt(), 16` |
| `ass.pistonsetdesh` | `DESH.ingot(), 24` |
| `ass.pistonsetstar` | `STAR.ingot(), 24` |
| `ass.turbofan` | `DURA.pipe(), 4` |
| `ass.gasturbine` | `DURA.pipe(), 4` |
| `ass.hephaestus` | `STEEL.pipe(), 12` |
| `ass.iturbine` | `RUBBER.ingot(), 4` |
| `ass.leviturbine` | `STEEL.plateWelded(), 16` |
| `ass.radgen` | `MAGTUNG.wireFine(), 24` |
| `ass.hpcondenser` | `STEEL.plateWelded(), 8` |
| `ass.capacitorgold` | `output ModItems.battery_pack` |
| `ass.capacitorniobium` | `ANY_PLASTIC.ingot(), 12` |
| `ass.capacitortantalum` | `ANY_HARDPLASTIC.ingot(), 16` |
| `ass.capacitorbismuth` | `ANY_HARDPLASTIC.ingot(), 24` |
| `ass.capacitorspark` | `CMB.plateCast(), 12` |
| `ass.bigasstank` | `ANY_RESISTANTALLOY.plateWelded(), 4` |
| `ass.orbus` | `ANY_RESISTANTALLOY.plateWelded(), 8` |
| `ass.cyclotron` | `ND.wireDense(), 32` |
| `ass.beamline` | `output ModBlocks.pa_beamline` |
| `ass.rfc` | `ANY_HARDPLASTIC.ingot(), 16` |
| `ass.quadrupole` | `ANY_HARDPLASTIC.ingot(), 16` |
| `ass.dipole` | `ANY_HARDPLASTIC.ingot(), 32` |
| `ass.source` | `ANY_HARDPLASTIC.ingot(), 16` |
| `ass.detector` | `ANY_HARDPLASTIC.ingot(), 16` |
| `ass.pagold` | `output ModItems.pa_coil` |
| `ass.panbti` | `NB.wireDense(), 64` |
| `ass.pabscco` | `BSCCO.wireDense(), 64` |
| `ass.pachlorophyte` | `output ModItems.pa_coil` |
| `ass.exposurechamber` | `ANY_RESISTANTALLOY.ingot(), 4` |
| `ass.pileblock` | `KEY_PLANKS, 1` |
| `ass.cirnox` | `STEEL.pipe(), 8` |
| `ass.rbmk` | `RUBBER.ingot(), 2` |
| `ass.rbmkautoloader` | `STEEL.plateWelded(), 4` |
| `ass.pwrfuel` | `ZR.plateWelded(), 2` |
| `ass.pwrcontrol` | `B.ingot(), 4` |
| `ass.pwrchannel` | `STEEL.pipe(), 4` |
| `ass.pwrheatsink` | `BIGMT.plateCast(), 4` |
| `ass.pwrreflectoralt` | `WEAPONSTEEL.plate(), 16` |
| `ass.pwrcasing` | `ANY_CONCRETE.any(), 4` |
| `ass.pwrcontroller` | `RUBBER.ingot(), 4` |
| `ass.pwrport` | `ANY_CONCRETE.any(), 4` |
| `ass.pwrneutronsource` | `ZR.plateWelded(), 1` |
| `ass.fusioncore` | `ANY_RESISTANTALLOY.plateWelded(), 8` |
| `ass.fusionbscco` | `BSCCO.wireDense(), 1` |
| `ass.fusionpipes` | `ANY_HARDPLASTIC.ingot(), 4` |
| `ass.fusionklystron` | `W.plateWelded(), 4` |
| `ass.fusioncollector` | `ANY_RESISTANTALLOY.plateCast(), 4` |
| `ass.fusionbreeder` | `ANY_RESISTANTALLOY.plateCast(), 4` |
| `ass.fusionboiler` | `ANY_RESISTANTALLOY.plateCast(), 16` |
| `ass.fusionmhdt` | `ANY_RESISTANTALLOY.plateWelded(), 16` |
| `ass.fusioncoupler` | `ANY_RESISTANTALLOY.plateWelded(), 4` |
| `ass.fusionplasmaforge` | `ANY_RESISTANTALLOY.plateWelded(), 8` |
| `ass.watzrod` | `BIGMT.ingot(), 2` |
| `ass.watzcooler` | `RUBBER.ingot(), 2` |
| `ass.watzcasing` | `ANY_RESISTANTALLOY.plateWelded()` |
| `ass.overdrive1` | `BIGMT.ingot(), 16` |
| `ass.overdrive2` | `BIGMT.ingot(), 16` |
| `ass.overdrive3` | `ANY_BISMOIDBRONZE.ingot(), 16` |
| `ass.chopper` | `CMB.plateCast(), 24` |
| `ass.ballsotron` | `TI.plateWelded(), 32` |
| `ass.clusterpellets` | `ANY_HIGHEXPLOSIVE.ingot(), 1` |
| `ass.minenaval` | `STEEL.pipe(), 3` |
| `ass.gadget` | `KEY_GRAY, 8` |
| `ass.littleboy` | `KEY_BLUE, 4` |
| `ass.fatman` | `KEY_YELLOW, 6` |
| `ass.ivymike` | `KEY_LIGHTGRAY, 16` |
| `ass.tsarbomba` | `KEY_BLACK, 8` |
| `ass.ninadidnothingwrong` | `ModItems.ingot_euphemium, 3` |
| `ass.fleija` | `KEY_WHITE, 4` |
| `ass.solinium` | `KEY_GRAY, 8` |
| `ass.n2mine` | `MAGTUNG.wireFine(), 12` |
| `ass.balefirebomb` | `KEY_GRAY, 8` |
| `ass.customnuke` | `KEY_GRAY, 4` |
| `ass.levibomb` | `SA326.nugget(), 3` |
| `ass.endobomb` | `output ModBlocks.therm_endo` |
| `ass.exobomb` | `P_RED.dust(), 32` |
| `ass.explosivelenses1` | `BIGMT.plate(), 2` |
| `ass.explosivelenses2` | `ANY_PLASTICEXPLOSIVE.ingot(), 4` |
| `ass.wiring` | `output ModItems.gadget_wireing` |
| `ass.core1` | `output ModItems.gadget_core` |
| `ass.boyshield` | `output ModItems.boy_shielding` |
| `ass.boytarget` | `output ModItems.boy_target` |
| `ass.boybullet` | `output ModItems.boy_bullet` |
| `ass.boypropellant` | `output ModItems.boy_propellant` |
| `ass.boyigniter` | `DURA.plateCast(), 1` |
| `ass.manigniter` | `output ModItems.man_igniter` |
| `ass.mancore` | `output ModItems.man_core` |
| `ass.mikecore` | `output ModItems.mike_core` |
| `ass.mikedeut` | `WEAPONSTEEL.plate(), 16` |
| `ass.mikecooler` | `DURA.plate(), 8` |
| `ass.fleijaigniter` | `SA326.wireFine(), 2` |
| `ass.fleijacore` | `NP237.nugget(), 2` |
| `ass.fleijacharge` | `ANY_HIGHEXPLOSIVE.ingot(), 3` |
| `ass.soliniumigniter` | `output ModItems.solinium_igniter` |
| `ass.soliniumcore` | `SA327.nugget(), 9` |
| `ass.soliniumcharge` | `ANY_HIGHEXPLOSIVE.ingot(), 3` |
| `ass.turretchekhov` | `STEEL.pipe(), 3` |
| `ass.turretfriendly` | `STEEL.pipe(), 3` |
| `ass.turretjeremy` | `WEAPONSTEEL.mechanism(), 3` |
| `ass.turrettauon` | `ANY_PLASTIC.ingot(), 4` |
| `ass.turretrichard` | `ANY_PLASTIC.ingot(), 2` |
| `ass.turrethoward` | `STEEL.pipe(), 10` |
| `ass.maxwell` | `STEEL.pipe(), 4` |
| `ass.fritz` | `STEEL.pipe(), 8` |
| `ass.arty` | `STEEL.pipe(), 12` |
| `ass.himars` | `ANY_PLASTIC.ingot(), 64` |
| `ass.himarssmall` | `ANY_PLASTIC.ingot(), 12` |
| `ass.himarssmallhe` | `ANY_PLASTIC.ingot(), 24` |
| `ass.himarssmallwp` | `ANY_PLASTIC.ingot(), 24` |
| `ass.himarssmalltb` | `ANY_PLASTIC.ingot(), 24` |
| `ass.himarssmallnuke` | `ANY_PLASTIC.ingot(), 24` |
| `ass.himarssmalllava` | `ANY_HARDPLASTIC.ingot(), 12` |
| `ass.himarslarge` | `ANY_HARDPLASTIC.ingot(), 12` |
| `ass.himarslargetb` | `ANY_HARDPLASTIC.ingot(), 12` |
| `ass.missileassembly` | `ANY_PLASTIC.ingot(), 8` |
| `ass.warheadhe2` | `ANY_HIGHEXPLOSIVE.ingot(), 4` |
| `ass.warheadhe3` | `ANY_HIGHEXPLOSIVE.ingot(), 8` |
| `ass.warheadinc1` | `P_RED.dust(), 2` |
| `ass.warheadinc2` | `P_RED.dust(), 4` |
| `ass.warheadinc3` | `P_RED.dust(), 8` |
| `ass.warheadbb1` | `ANY_HIGHEXPLOSIVE.ingot(), 2` |
| `ass.warheadbb2` | `ANY_HIGHEXPLOSIVE.ingot(), 4` |
| `ass.warheadbb3` | `ANY_HIGHEXPLOSIVE.ingot(), 8` |
| `ass.warheadnuke` | `U235.billet(), 6` |
| `ass.warheadvolcano` | `ModBlocks.det_nuke, 3` |
| `ass.thrusternerva` | `B.ingot(), 8` |
| `ass.stealthmissile` | `KEY_BLACK, 16` |
| `ass.shuttlemissile` | `KEY_ORANGE, 5` |
| `ass.launchpad` | `ANY_CONCRETE.any(), 64` |
| `ass.launchpadsilo` | `STEEL.plateWelded(), 8` |
| `ass.mpt10kero` | `STEEL.pipe(), 1` |
| `ass.mpt10solid` | `DURA.pipe(), 1` |
| `ass.mpt10xenon` | `DURA.plate(), 4` |
| `ass.mpt15kero` | `STEEL.pipe(), 3` |
| `ass.mpt15kerodual` | `STEEL.pipe(), 3` |
| `ass.mpt15kerotriple` | `STEEL.pipe(), 3` |
| `ass.mpt15solid` | `DURA.pipe(), 3` |
| `ass.mpt15solid16` | `DURA.pipe(), 3` |
| `ass.mpt15hydro` | `DURA.pipe(), 3` |
| `ass.mpt15hydrodual` | `DURA.pipe(), 3` |
| `ass.mpt15bfshort` | `DURA.pipe(), 5` |
| `ass.mpt15bf` | `DURA.pipe(), 5` |
| `ass.mpt15bflarge` | `DURA.pipe(), 10` |
| `ass.mpt20kero` | `STEEL.pipe(), 6` |
| `ass.mpt20kerodual` | `STEEL.pipe(), 6` |
| `ass.mpt20kerotriple` | `STEEL.pipe(), 6` |
| `ass.mpt20solid` | `DURA.pipe(), 6` |
| `ass.mpt20solidmulti` | `DURA.pipe(), 6` |
| `ass.mpt20solidmultier` | `DURA.pipe(), 6` |
| `ass.mpf10kero` | `output ModItems.mp_fuselage_10_kerosene` |
| `ass.mpf10kerolong` | `output ModItems.mp_fuselage_10_long_kerosene` |
| `ass.mpf10solid` | `output ModItems.mp_fuselage_10_solid` |
| `ass.mpf10solidlong` | `output ModItems.mp_fuselage_10_long_solid` |
| `ass.mpf10xenon` | `output ModItems.mp_fuselage_10_xenon` |
| `ass.mpf1015kero` | `output ModItems.mp_fuselage_10_15_kerosene` |
| `ass.mpf1015solid` | `output ModItems.mp_fuselage_10_15_solid` |
| `ass.mpf1015hydro` | `output ModItems.mp_fuselage_10_15_hydrogen` |
| `ass.mpf1015bf` | `BIGMT.plate(), 24` |
| `ass.mpf15kero` | `output ModItems.mp_fuselage_15_kerosene` |
| `ass.mpf15solid` | `output ModItems.mp_fuselage_15_solid` |
| `ass.mpf15hydro` | `output ModItems.mp_fuselage_15_hydrogen` |
| `ass.mpf1520kero` | `output ModItems.mp_fuselage_15_20_kerosene` |
| `ass.mpf1520solid` | `output ModItems.mp_fuselage_15_20_solid` |
| `ass.mpw10he` | `ANY_HIGHEXPLOSIVE.ingot(), 3` |
| `ass.mpw10inc` | `ANY_HIGHEXPLOSIVE.ingot(), 2` |
| `ass.mpw10bus` | `WEAPONSTEEL.plate(), 6` |
| `ass.mpw10nukesmall` | `WEAPONSTEEL.plate(), 16` |
| `ass.mpw10nukelarge` | `WEAPONSTEEL.plate(), 16` |
| `ass.mpw10taint` | `Fluids.WATZ.getDict(1_000), 1` |
| `ass.mpw10cloud` | `ModBlocks.det_cord, 2` |
| `ass.mpw15he` | `ANY_HIGHEXPLOSIVE.ingot(), 12` |
| `ass.mpw15inc` | `ANY_HIGHEXPLOSIVE.ingot(), 8` |
| `ass.mpw15nuke` | `WEAPONSTEEL.plate(), 32` |
| `ass.mpw15n2` | `WEAPONSTEEL.plate(), 32` |
| `ass.mpw15bf` | `WEAPONSTEEL.plate(), 32` |
| `ass.50bmgsm` | `ANY_SMOKELESS.dust(), 6` |
| `ass.50bmgbypass` | `ANY_SMOKELESS.dust(), 24` |
| `chem.shellchlorine` | `ANY_PLASTIC.ingot(), 1` |
| `ass.shellphosgene` | `ANY_PLASTIC.ingot(), 1` |
| `ass.shellmustard` | `ANY_PLASTIC.ingot(), 1` |
| `ass.launchpadsoyuz` | `STEEL.plateWelded(), 48` |
| `ass.launchpadlambda` | `STEEL.plateWelded(), 24` |
| `ass.satdock` | `ANY_RESISTANTALLOY.ingot(), 2` |
| `ass.alclad` | `output ModItems.part_generic` |
| `ass.titaniumconstruction` | `ANY_PLASTIC.ingot(), 8` |
| `ass.soyuz` | `RUBBER.ingot(), 64` |
| `ass.lander` | `RUBBER.ingot(), 16` |
| `ass.lambdarocket` | `ModItems.part_generic, 32, EnumPartType.ALCLAD` |
| `ass.spacelab` | `ModItems.part_generic, 16, EnumPartType.LDE` |
| `ass.sensorrelay` | `ModItems.part_generic, 1, EnumPartType.LDE` |
| `ass.0gassembler` | `ANY_BISMOIDBRONZE.plateCast(), 4` |
| `ass.spysat` | `ModItems.part_generic, 8, EnumPartType.GLASS_POLARIZED` |
| `ass.scansat` | `ModItems.part_generic, 16, EnumPartType.LDE` |
| `ass.radarsat` | `ModItems.part_generic, 4, EnumPartType.LDE` |
| `ass.astrominer` | `BIGMT.plateCast(), 16` |
| `ass.lunarminer` | `BIGMT.plateCast(), 16` |
| `ass.orbitallaser` | `WEAPONSTEEL.shell(), 16` |
| `ass.deathray` | `WEAPONSTEEL.shell(), 32` |
| `ass.xenrelay` | `ModItems.crystal_xen, 1` |
| `ass.relaysat` | `ModItems.part_generic, 16, EnumPartType.LDE` |
| `ass.detectorsat` | `BSCCO.wireDense(), 16` |
| `ass.rayscansat` | `BIGMT.shell(), 16` |
| `ass.asat` | `BIGMT.shell(), 24` |
| `ass.asatmissile` | `WEAPONSTEEL.shell(), 12` |
| `ass.satlink` | `ModBlocks.steel_scaffold, 16` |
| `ass.trackingradar` | `ANY_CONCRETE.any(), 32` |
| `ass.nitra` | `output ModItems.casing` |
| `ass.emptypackage` | `ANY_PLASTIC.ingot(), 2` |
| `ass.fluidpack` | `ModItems.fluid_pack_empty` |
| `ass.fluidpack` | `ModItems.fluid_pack_full, 1, type.getID()` |
| `ass.digimemer` | `BIGMT.plateCast(), 16` |


## Deviations, all deliberate

1. **Recipe type.** The original shares one recipe table between assembly machine and factory. The
   port's assembly machine tests pin the `hbm:assembly` count to 16, so the factory uses a new
   `hbm:assembly_factory` type with the same JSON fields plus optional `fluid_input`/`fluid_output`,
   and identical matching/duration/power semantics. Recipes that both machines should run are
   duplicated under both types.
2. **Battery slot.** `Library.chargeTEFromItems` needs `IBatteryItem`, which this port does not
   have; slot 0 accepts items and does nothing, like the ported assembly machine. Power must come
   from the energy network (or a test).
3. **Ports.** `TilePort`, `TileEntityProxyDyn`, `setupPowerPorts`, `setupFluidPorts`,
   `updatePortPIFIFO` and the `IProxyDelegateProvider` delegate are replaced by the 16 ring
   proxies. `getAllTanks` exposes the ten original tanks; `getReceivingTanks`/`getSendingTanks`
   additionally include water/spent steam so the coolant is reachable through the same ring
   (the original routed it through its private coolant `TilePort` pair). The four external
   `getIOPos()` coordinates are exposed by `AssemblyFactoryLayout.ioPositions` but carry no blocks;
   `IConditionalInvAccess` (per-module access from those four spots) is not ported, so
   `WorldlyContainer` exposes the original union of 52 module I/O slots.
4. **Client sync.** `networkPackNT` is replaced by `ContainerData` (39 shorts, powers split with
   `ShortSync`), as in the other ported machines.
5. **ARM animation / sounds / TESR.** `TragicYuri`, the assembler arms, the audio loop, the frame
   check and the TESR are not ported. The block is a static `block_steel` cube; the GUI draws the
   original texture, power bar, progress bars, LEDs and gauges but no arms.
6. **Recipe selector.** `GUIScreenRecipeSelector` and the `receiveControl` packet are replaced by
   four menu buttons (one per module, left = next, right = previous) at the original selector
   positions, plus automatic selection of the first available recipe when a module has none (the
   same adaptation the ported assembly machine uses).
7. **Upgrade info / ROR.** `IUpgradeInfoProvider`, `IRORValueProvider` and `UpgradeManagerNT` are
   not ported; the three upgrade slots are read directly (speed, power, overdrive, levels capped at
   3 like the original).
8. **Module tanks and fluids.** `AssemblyFactoryRecipe` has optional `fluid_input`/`fluid_output`
   fields because `ass.warheadthermonuke` is a fluid recipe whose fluid (`DEUTERIUM`) exists in the
   port. `setupTanks` conforms the two module tanks to the recipe fluid (a type change voids them,
   like `FluidTank.conform`), resizes them to `max(fill, amount * 2, 4000)` like
   `ModuleMachineAssembler.setupTanks`, and resets them for fluid-less recipes exactly like
   `FluidTank.resetTank`. Fluid is matched every tick and consumed/produced on completion, like
   `ModuleMachineBase`. All other ported factory recipes are fluid-less.
9. **No TESR/particles/costly effects.** Per the task, none were ported.
10. **Pickaxe tag.** `data/hbm/tags/blocks/assemblyfactory_mineable.json` contains
    `machine_assembly_factory` and `machine_assembly_factory_part`. The merge step must append
    `#hbm:assemblyfactory_mineable` to `minecraft:mineable/pickaxe`; `HbmPort.java` is not edited.
11. **Lang.** `merge/assemblyfactory/lang_<code>.json` holds the ten locale fragments with the
    original `tile.machine_assembly_factory.name`/`desc`/`container.machineAssemblyFactory` values
    (en_US fallback for fr_fr, it_it, pl_pl and for the missing desc entries) plus the port keys
    `block.hbm.machine_assembly_factory` and `container.hbm.machineAssemblyFactory`. Existing lang
    JSONs are not edited; without the merge the GUI title shows its translation key.
12. **Registration.** `AssemblyFactoryRegistration.register(IEventBus)` is the entry point;
    `AssemblyFactoryAutoRegistration` (a slice-local `@Mod.EventBusSubscriber`) calls it from
    `FMLConstructModEvent`, so `HbmPort.java` stays untouched. The merge can call `register(modBus)`
    directly; the guard makes it a no-op.
13. **Blueprint tooltip.** `BlueprintItem.appendHoverText` lists the `hbm:assembly` recipes only;
    the factory's additional recipes are shown by the GUI selector tooltip instead. The item itself
    is shared, since the original blueprint is shared too.
14. **Item automation.** Hopper/pipe item access goes through the core's `WorldlyContainer`
    (the original union of 52 module slots). The 16 ring proxies forward energy and fluid networks
    only, exactly like the ported chemical plant parts; the original per-module conditional access
    from the four external IO coordinates is not ported.

## Files

Java (`port-1.20.1/src/main/java/com/hbm/port/machine/assemblyfactory/`):
`AssemblyFactoryRegistration`, `AssemblyFactoryAutoRegistration`, `AssemblyFactoryBlock`,
`AssemblyFactoryPartBlock`, `AssemblyFactoryPartEntity`, `AssemblyFactoryEntity`,
`AssemblyFactoryLayout`, `AssemblyFactoryRecipe`, `AssemblyFactoryRecipes`,
`AssemblyFactoryMenu`, `AssemblyFactoryScreen`, `AssemblyFactoryClient`, `AssemblyFactoryGameTests`.

Resources:
`assets/hbm/blockstates/machine_assembly_factory.json`,
`assets/hbm/blockstates/machine_assembly_factory_part.json`,
`assets/hbm/models/block/machine_assembly_factory.json`,
`assets/hbm/models/item/machine_assembly_factory.json`,
`assets/hbm/textures/gui/processing/gui_assembly_factory.png` (copied from the original),
`data/hbm/loot_tables/blocks/machine_assembly_factory.json`,
`data/hbm/tags/blocks/assemblyfactory_mineable.json`,
`data/hbm/structures/assemblyfactory_layout.nbt` (empty 9 x 7 x 9 game-test layout),
`data/hbm/recipes/assembly_factory/*.json` (34 recipes).

## Game tests (`AssemblyFactoryGameTests`)

1. `registrationsAndRecipeType`: block/item/part/block entities/menu/recipe type are registered,
   the 35 factory recipes load, the cyclotron group has four entries, the plate blueprint exposes
   all 35, the multiblock dims/volume/ports are the original ones.
2. `exactFactoryRecipeAndCompletion`: `plate_copper` carries the original 60 t / 100 HE values,
   pool `alt.plates`, group `autoswitch.plates` and one copper plate output; at Speed III the
   module completes on the sixteenth tick with 87200 HE, 2400 mB water and 1600 mB steam.
3. `noPowerMeansNoProgress`: 199 HE does not move progress and consumes no coolant; 200 HE (the
   doubled recipe draw) starts the module.
4. `fullOutputMeansNoProgress`: a wrong item blocks, 63/64 plates accepts one more, a full stack
   blocks without draining power.
5. `speedAndPowerUpgradeMath`: Power III completes on the 31st tick with 98450 HE / 900 water /
   3100 steam; Overdrive I completes on the 16th tick with 86144 HE.
6. `noCoolantMeansNoProgress`: no water -> no progress; one tick consumes exactly 100 mB water and
   makes 100 mB steam; a nearly full steam tank also stops the module.
7. `fourModulesRunIndependently`: modules 0 and 1 run different recipes in parallel, idle modules
   stay at zero, the energy floor stays 1,000,000 and the accessible slot array is the original
   one.
8. `blueprintPoolGatesEachModule`: pooled recipes are rejected without a matching blueprint and the
   first available recipe is selected otherwise.
9. `menuKeepsOriginalSlotsAndData`: 96 slots at the original coordinates, validation rules and the
   synced power/progress/coolant fields; the selector button cycles.
10. `saveAndLoadKeepsEverything`: NBT round-trip of items, power, maxPower, module recipes and
    progress, water/spent steam and module tank fills.
11. `multiblockPlacementAndRemoval`: the item assembles a 74-part, 16-port structure for all four
    facings; a ring cell resolves the core through `IEnergyProxy`/`IFluidProxy`; breaking a shell
    removes the whole machine.
12. `fluidRecipeUsesTheModuleTank`: `warhead_mirv` carries the original 600 t / 100 HE / 4,000 mB
    deuterium values, the module tank is conformed and resized to 8,000 mB, 3,999 mB does not start
    the module and a full 4,000 mB tank does.

## Verification

Run from `port-1.20.1` after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

The slice adds twelve tests, so the suite runs 968 tests (956 existing + 12). The tail of the
final run is saved in `merge/assemblyfactory/TEST_OUTPUT.txt`; the full log is
`merge/assemblyfactory/TEST_RAW.txt`.
