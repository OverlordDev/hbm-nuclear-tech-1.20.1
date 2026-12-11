# Assembly machine recipes (slice `assembly2`)

Ported from `src/main/java/com/hbm/inventory/recipes/AssemblyMachineRecipes.java` (1.7.10)
to the 1.20.1 / Forge 47.4.29 port's `hbm:assembly` recipe type.

The original file registers 358 recipes explicitly plus one `ass.package<fluid>` / `ass.unpackage<fluid>`
pair per container-bearing fluid in `Fluids.getInNiceOrder()`. With the default configuration
(`GeneralConfig.enable528 = false`, `GeneralConfig.enableExpensiveMode = false`) an entry is portable
when every item ingredient and the single item output exist in the port and no fluid is moved. The port's
`AssemblyRecipe` supports item inputs with counts, one item output, duration, power, one optional
blueprint pool and one optional auto-switch group; it has no fluid fields.

Result: **8 of the explicitly registered recipes are now present** - the five plate recipes that already
existed, plus **3 new recipes** added here (`ass.plateiron`, `ass.shredder`, `ass.assembler`). No fluids,
no substitutes, no invented items. The remaining **350 explicit entries are skipped**, each with the
blocking item/output/fluid listed below.

## Ported in this slice

| Original recipe | Port JSON | Original inputs -> port ingredients | Output | Duration / power | Pool / group |
|---|---|---|---|---|---|
| `ass.plateiron` | `data/hbm/recipes/assembly/plate_iron.json` | 1x `ingotIron` -> `forge:ingots/iron` | 1x `hbm:plate_iron` | 60 / 100 | `alt.plates` / `autoswitch.plates` |
| `ass.shredder` | `data/hbm/recipes/assembly/machine_shredder.json` | 8x `plateSteel` -> `forge:plates/steel`; 4x `plateCopper` -> `forge:plates/copper`; 2x `motor` -> `hbm:motor` | 1x `hbm:machine_shredder` | 100 / 100 | none / none |
| `ass.assembler` | `data/hbm/recipes/assembly/machine_assembly_machine.json` | 4x `ingotSteel` -> `forge:ingots/steel`; 4x `plateCopper` -> `forge:plates/copper`; 2x `motor` -> `hbm:motor`; 1x `circuit` `BASIC` -> `hbm:circuit_basic` | 1x `hbm:machine_assembly_machine` | 200 / 100 | none / none |

Input order, counts, output counts, duration, power, pool and group are copied verbatim. `ass.shredder`
has an `inputItemsEx(...)` expensive-mode alternate in the original; `enableExpensiveMode` defaults to
`false`, so that array never replaced the base array, and the port has no expensive mode. The base inputs
are what is ported. `ass.assembler` has no `inputItemsEx` alternate.

## Recipes that were already in the port (unchanged)

| Original recipe | Port JSON | Ingredient | Output | Duration / power | Pool / group |
|---|---|---|---|---|---|
| `ass.platealu` | `plate_aluminium.json` | `forge:ingots/aluminium` | `hbm:plate_aluminium` | 60 / 100 | `alt.plates` / `autoswitch.plates` |
| `ass.platecopper` | `plate_copper.json` | `forge:ingots/copper` | `hbm:plate_copper` | 60 / 100 | `alt.plates` / `autoswitch.plates` |
| `ass.platelead` | `plate_lead.json` | `forge:ingots/lead` | `hbm:plate_lead` | 60 / 100 | `alt.plates` / `autoswitch.plates` |
| `ass.platesteel` | `plate_steel.json` | `forge:ingots/steel` | `hbm:plate_steel` | 60 / 100 | `alt.plates` / `autoswitch.plates` |
| `ass.platetitanium` | `plate_titanium.json` | `forge:ingots/titanium` | `hbm:plate_titanium` | 60 / 100 | `alt.plates` / `autoswitch.plates` |

`ass.plategold`, `ass.plateschrab`, `ass.platecmb`, `ass.plategunmetal`, `ass.plateweaponsteel`,
`ass.platesaturnite` and `ass.platedura` are *not* ported because the corresponding plate item does not
exist in the port (`plate_iron` was the only missing ported plate). There is no tungsten, beryllium or
cobalt plate item in this port either, so no assembly recipe is emitted for those materials.

## Translation rules used

* `OreDictStack` names map to the port's Forge tags: `ingotX` -> `forge:ingots/<x>`,
  `plateX` -> `forge:plates/<x>`, `nuggetX` -> `forge:nuggets/<x>`, `dustX` -> `forge:dusts/<x>`,
  `wireFineX` -> `forge:wires/fine/<x>`, `wireDenseX` -> `forge:wires/dense/<x>`.
  Aluminium uses the original `aluminum` spelling in the tag path; red copper uses `mingrade`.
* 1.7.10 metadata items become separate port items: `ModItems.circuit` + `EnumCircuitType.BASIC` ->
  `hbm:circuit_basic` (all 21 circuit ids exist in the port), `ModItems.motor` -> `hbm:motor`.
* An `OreDictStack` count becomes the JSON `count`. The original and the port both require *at least*
  that many items in the positional slot, and extra items in slots past the recipe length are ignored.
* `setPools528(...)` only sets a pool when `enable528` is true (default false), so 528-gated entries are
  not marked pooled; none of them had a complete item set anyway.
* `setPools(POOL_PREFIX_ALT + "plates")` becomes `"pool": "alt.plates"` and
  `setGroup("autoswitch.plates", ...)` becomes `"group": "autoswitch.plates"`.
* `ChanceOutputMulti` cannot be represented: the port recipe has one item output. Such entries are
  skipped below.

## Skipped recipes (350 explicit entries)

Every remaining explicit `this.register(new GenericRecipe(...))` entry from
`AssemblyMachineRecipes.java` is listed with the blocking reason(s). `missing` names the original
ingredient token when the port has no equivalent item *or* tag, so several entries repeat the same
unported material. `fluid` marks the one fluid input/output the port recipe type cannot carry.

### plates and ingots
| `ass.plategold` | `ModItems.plate_gold` | output `ModItems.plate_gold` is not ported |
| `ass.plateschrab` | `ModItems.plate_schrabidium` | output `ModItems.plate_schrabidium` is not ported; missing `SA326.ingot` (no ported item or tag) |
| `ass.platecmb` | `ModItems.plate_combine_steel` | output `ModItems.plate_combine_steel` is not ported; missing `CMB.ingot` (no ported item or tag) |
| `ass.plategunmetal` | `ModItems.plate_gunmetal` | output `ModItems.plate_gunmetal` is not ported; missing `GUNMETAL.ingot` (no ported item or tag) |
| `ass.plateweaponsteel` | `ModItems.plate_weaponsteel` | output `ModItems.plate_weaponsteel` is not ported; missing `WEAPONSTEEL.ingot` (no ported item or tag) |
| `ass.platesaturnite` | `ModItems.plate_saturnite` | output `ModItems.plate_saturnite` is not ported; missing `BIGMT.ingot` (no ported item or tag) |
| `ass.platedura` | `ModItems.plate_dura_steel` | output `ModItems.plate_dura_steel` is not ported; missing `DURA.ingot` (no ported item or tag) |
| `ass.platemixed` | `ModItems.plate_mixed` | output `ModItems.plate_mixed` is not ported; missing `BIGMT.plate`, `ModItems.neutron_reflector` (no ported item or tag) |
| `ass.dalekanium` | `ModItems.plate_dalekanium` | output `ModItems.plate_dalekanium` is not ported; missing `ModBlocks.block_meteor` (no ported item or tag) |
| `ass.platedesh` | `ModItems.plate_desh` | output `ModItems.plate_desh` is not ported; missing `ANY_PLASTIC.dust`, `DESH.ingot`, `DURA.ingot` (no ported item or tag) |
| `ass.platebismuth` | `ModItems.plate_bismuth` | output `ModItems.plate_bismuth` is not ported; missing `ModItems.nugget_bismuth`, `NB.dust` (no ported item or tag) |

### expensive parts
| `ass.exsteelplating` | `ModItems.item_expensive[STEEL_PLATING]` | output `ModItems.item_expensive[STEEL_PLATING]` is not ported; missing `STEEL.bolt`, `STEEL.plateCast` (no ported item or tag) |
| `ass.exheavyframe` | `ModItems.item_expensive[HEAVY_FRAME]` | output `ModItems.item_expensive[HEAVY_FRAME]` is not ported; missing `ANY_PLASTIC.ingot`, `CU.plateWelded`, `DESH.ingot`, `DURA.bolt`, `ModItems.item_expensive` (no ported item or tag) |
| `ass.excircuit` | `ModItems.item_expensive[CIRCUIT]` | output `ModItems.item_expensive[CIRCUIT]` is not ported; missing `RUBBER.ingot` (no ported item or tag); fluid `inputFluids` not supported by the port recipe type |
| `ass.exleadplating` | `ModItems.item_expensive[LEAD_PLATING]` | output `ModItems.item_expensive[LEAD_PLATING]` is not ported; missing `B.ingot`, `ModItems.item_expensive`, `PB.plateCast`, `W.bolt` (no ported item or tag); fluid `inputFluids` not supported by the port recipe type |
| `ass.exferroplating` | `ModItems.item_expensive[FERRO_PLATING]` | output `ModItems.item_expensive[FERRO_PLATING]` is not ported; missing `ANY_RESISTANTALLOY.ingot`, `FERRO.plateCast`, `ModItems.item_expensive` (no ported item or tag); fluid `inputFluids` not supported by the port recipe type |
| `ass.excomputer` | `ModItems.item_expensive[COMPUTER]` | output `ModItems.item_expensive[COMPUTER]` is not ported; missing `ModBlocks.glass_quartz`, `ModItems.item_expensive` (no ported item or tag); fluid `inputFluids` not supported by the port recipe type |
| `ass.bronzetubes` | `ModItems.item_expensive[BRONZE_TUBES]` | output `ModItems.item_expensive[BRONZE_TUBES]` is not ported; missing `ANY_BISMOIDBRONZE.plateCast`, `ModItems.item_expensive`, `ZR.plateWelded` (no ported item or tag); fluid `inputFluids`/`outputFluids` not supported by the port recipe type |
| `ass.explastic` | `ModItems.item_expensive[PLASTIC]` | output `ModItems.item_expensive[PLASTIC]` is not ported; missing `ANY_HARDPLASTIC.ingot`, `ANY_PLASTIC.ingot`, `RUBBER.ingot` (no ported item or tag); fluid `inputFluids` not supported by the port recipe type |
| `ass.exgold` | `ModItems.item_expensive[GOLD_DUST]` | output `ModItems.item_expensive[GOLD_DUST]` is not ported; missing `GOLD.dust` (no ported item or tag) |

### cloth
| `ass.hazcloth` | `ModItems.hazmat_cloth` | output `ModItems.hazmat_cloth` is not ported |
| `ass.firecloth` | `ModItems.asbestos_cloth` | output `ModItems.asbestos_cloth` is not ported |
| `ass.filtercoal` | `ModItems.filter_coal` | output `ModItems.filter_coal` is not ported |

### crafting parts (registered while enable528 is off)
| `ass.chip` | `ModItems.circuit[CHIP]` | missing `GOLD.wireFine` (no ported item or tag) |
| `ass.chipBismoid` | `ModItems.circuit[CHIP_BISMOID]` | missing `ANY_BISMOID.nugget`, `GOLD.wireFine` (no ported item or tag) |
| `ass.chipQuantum` | `ModItems.circuit[CHIP_QUANTUM]` | missing `ANY_HARDPLASTIC.ingot`, `BSCCO.wireDense`, `GOLD.wireFine`, `ModItems.pellet_charged` (no ported item or tag) |
| `ass.atomicClock` | `ModItems.circuit[ATOMIC_CLOCK]` | missing `ANY_PLASTIC.ingot`, `SR.dust` (no ported item or tag) |

### alternates (registered while enable528 is off)
| `ass.analogAlt` | `ModItems.circuit[ANALOG]` | missing `ANY_PLASTIC.ingot`, `NB.ingot` (no ported item or tag) |
| `ass.factorioChip` | `ModItems.circuit[BASIC]` | missing `RUBBER.ingot` (no ported item or tag) |
| `ass.atomicClockAlt` | `ModItems.circuit[ATOMIC_CLOCK]` | missing `ANY_PLASTIC.ingot`, `CS137.dust` (no ported item or tag) |
| `ass.flashdrive` | `ModItems.drive[FLASH_EMPTY]` | output `ModItems.drive[FLASH_EMPTY]` is not ported; missing `ANY_PLASTIC.ingot`, `GOLD.plate` (no ported item or tag) |
| `ass.diskdrive` | `ModItems.drive[DISK_EMPTY]` | output `ModItems.drive[DISK_EMPTY]` is not ported; missing `ANY_PLASTIC.ingot`, `ND.wireDense` (no ported item or tag) |

### machine parts
| `ass.centrifugetower` | `ModItems.centrifuge_element` | output `ModItems.centrifuge_element` is not ported; missing `DURA.plate` (no ported item or tag) |
| `ass.reactorcore` | `ModItems.reactor_core` | output `ModItems.reactor_core` is not ported; missing `DURA.plate`, `PB.plateCast` (no ported item or tag) |
| `ass.thermoelement` | `ModItems.thermo_element` | output `ModItems.thermo_element` is not ported; missing `NETHERQUARTZ.dust` (no ported item or tag) |
| `ass.thermoelementsilicon` | `ModItems.thermo_element` | output `ModItems.thermo_element` is not ported; missing `GOLD.wireFine`, `SI.billet` (no ported item or tag) |
| `ass.rtgunit` | `ModItems.rtg_unit` | output `ModItems.rtg_unit` is not ported; missing `ModItems.thermo_element`, `PB.plateCast` (no ported item or tag) |
| `ass.magnetron` | `ModItems.magnetron` | output `ModItems.magnetron` is not ported |
| `ass.titaniumdrill` | `ModItems.drill_titanium` | output `ModItems.drill_titanium` is not ported; missing `DURA.plateCast` (no ported item or tag) |
| `ass.entanglementkit` | `ModItems.entanglement_kit` | output `ModItems.entanglement_kit` is not ported; missing `DURA.plateCast`, `GOLD.wireDense` (no ported item or tag); fluid `inputFluids` not supported by the port recipe type |
| `ass.protoreactor` | `ModItems.dysfunctional_reactor` | output `ModItems.dysfunctional_reactor` is not ported; missing `KEY_BROWN`, `ModItems.rod_quad_empty`, `PB.plateCast`, `STEEL.shell` (no ported item or tag) |

### pile rods
| `ass.pilepabe` | `ModItems.pile_rod[RA]` | output `ModItems.pile_rod[RA]` is not ported; missing `ModItems.billet_ra226be` (no ported item or tag) |
| `ass.pilepobe` | `ModItems.pile_rod[PO]` | output `ModItems.pile_rod[PO]` is not ported; missing `ModItems.billet_po210be` (no ported item or tag) |
| `ass.pilezr` | `ModItems.pile_rod[ZR]` | output `ModItems.pile_rod[ZR]` is not ported; missing `ZR.billet` (no ported item or tag) |
| `ass.pilenu` | `ModItems.pile_rod[NU]` | output `ModItems.pile_rod[NU]` is not ported |
| `ass.pilethorium` | `ModItems.pile_rod[THORIUM]` | output `ModItems.pile_rod[THORIUM]` is not ported |

### powders
| `ass.partlith` | `ModItems.part_lithium` | output `ModItems.part_lithium` is not ported; missing `LI.dust` (no ported item or tag) |
| `ass.partberyl` | `ModItems.part_beryllium` | output `ModItems.part_beryllium` is not ported |
| `ass.partcoal` | `ModItems.part_carbon` | output `ModItems.part_carbon` is not ported |
| `ass.partcop` | `ModItems.part_copper` | output `ModItems.part_copper` is not ported |
| `ass.partplut` | `ModItems.part_plutonium` | output `ModItems.part_plutonium` is not ported |

### bunker blocks
| `ass.cmbtile` | `ModBlocks.cmb_brick` | output `ModBlocks.cmb_brick` is not ported; missing `ANY_CONCRETE.any`, `CMB.plate` (no ported item or tag) |
| `ass.cmbbrick` | `ModBlocks.cmb_brick_reinforced` | output `ModBlocks.cmb_brick_reinforced` is not ported; missing `MAGTUNG.ingot`, `ModBlocks.cmb_brick`, `ModBlocks.ducrete` (no ported item or tag) |
| `ass.sealframe` | `ModBlocks.seal_frame` | output `ModBlocks.seal_frame` is not ported; missing `DURA.ingot`, `STEEL.plateCast` (no ported item or tag) |
| `ass.sealcontroller` | `ModBlocks.seal_controller` | output `ModBlocks.seal_controller` is not ported; missing `ANY_PLASTIC.ingot`, `DURA.ingot`, `STEEL.plateCast` (no ported item or tag) |

### blocks
| `ass.yellowbarrel` | `ModBlocks.yellow_barrel` | output `ModBlocks.yellow_barrel` is not ported; missing `ModItems.nuclear_waste` (no ported item or tag) |
| `ass.vitrifiedbarrel` | `ModBlocks.vitrified_barrel` | output `ModBlocks.vitrified_barrel` is not ported; missing `ModItems.nuclear_waste_vitrified` (no ported item or tag) |

### nuclear door mod
| `ass.vaultdoor` | `ModBlocks.vault_door` | output `ModBlocks.vault_door` is not ported; missing `ANY_RUBBER.ingot`, `DURA.bolt`, `DURA.ingot`, `PB.plateCast` (no ported item or tag) |
| `ass.blastdoor` | `ModBlocks.blast_door` | output `ModBlocks.blast_door` is not ported; missing `ANY_RUBBER.ingot`, `DURA.bolt` (no ported item or tag) |
| `ass.firedoor` | `ModBlocks.fire_door` | output `ModBlocks.fire_door` is not ported; missing `DURA.bolt` (no ported item or tag) |
| `ass.seal` | `ModBlocks.transition_seal` | output `ModBlocks.transition_seal` is not ported; missing `ANY_RUBBER.ingot`, `KEY_YELLOW`, `ModBlocks.cmb_brick_reinforced`, `ModItems.motor_desh` (no ported item or tag) |
| `ass.slidingdoor` | `ModBlocks.sliding_blast_door` | output `ModBlocks.sliding_blast_door` is not ported; missing `ANY_RUBBER.ingot`, `DURA.bolt`, `ModBlocks.reinforced_glass` (no ported item or tag) |
| `ass.vehicledoor` | `ModBlocks.large_vehicle_door` | output `ModBlocks.large_vehicle_door` is not ported; missing `DURA.bolt`, `KEY_GREEN`, `STEEL.plateCast` (no ported item or tag) |
| `ass.waterdoor` | `ModBlocks.water_door` | output `ModBlocks.water_door` is not ported; missing `DURA.bolt`, `KEY_RED` (no ported item or tag) |
| `ass.qedoor` | `ModBlocks.qe_containment` | output `ModBlocks.qe_containment` is not ported; missing `DURA.bolt`, `KEY_BLACK`, `STEEL.plateCast` (no ported item or tag) |
| `ass.queslidingdoor` | `ModBlocks.qe_sliding_door` | output `ModBlocks.qe_sliding_door` is not ported; missing `DURA.bolt`, `KEY_WHITE` (no ported item or tag) |
| `ass.roundairlock` | `ModBlocks.round_airlock_door` | output `ModBlocks.round_airlock_door` is not ported; missing `DURA.bolt`, `KEY_GREEN`, `STEEL.plateCast` (no ported item or tag) |
| `ass.secureaccess` | `ModBlocks.secure_access_door` | output `ModBlocks.secure_access_door` is not ported; missing `DURA.bolt`, `KEY_RED`, `STEEL.plateCast` (no ported item or tag) |
| `ass.slidingseal` | `ModBlocks.sliding_seal_door` | output `ModBlocks.sliding_seal_door` is not ported; missing `DURA.bolt`, `KEY_WHITE` (no ported item or tag) |
| `ass.silohatch` | `ModBlocks.silo_hatch` | output `ModBlocks.silo_hatch` is not ported; missing `KEY_GREEN`, `STEEL.bolt`, `STEEL.plateWelded` (no ported item or tag) |
| `ass.silohatchlarge` | `ModBlocks.silo_hatch_large` | output `ModBlocks.silo_hatch_large` is not ported; missing `KEY_GREEN`, `STEEL.bolt`, `STEEL.plateWelded` (no ported item or tag) |
| `ass.cargodoor` | `ModBlocks.cargo_door` | output `ModBlocks.cargo_door` is not ported; missing `DURA.bolt`, `KEY_GRAY` (no ported item or tag) |

### decoration
| `ass.capnuka` | `ModBlocks.block_cap[NUKA]` | output `ModBlocks.block_cap[NUKA]` is not ported; missing `ModItems.cap_nuka` (no ported item or tag) |
| `ass.capquantum` | `ModBlocks.block_cap[QUANTUM]` | output `ModBlocks.block_cap[QUANTUM]` is not ported; missing `ModItems.cap_quantum` (no ported item or tag) |
| `ass.capsparkle` | `ModBlocks.block_cap[SPARKLE]` | output `ModBlocks.block_cap[SPARKLE]` is not ported; missing `ModItems.cap_sparkle` (no ported item or tag) |
| `ass.caprad` | `ModBlocks.block_cap[RAD]` | output `ModBlocks.block_cap[RAD]` is not ported; missing `ModItems.cap_rad` (no ported item or tag) |
| `ass.capfritz` | `ModBlocks.block_cap[FRITZ]` | output `ModBlocks.block_cap[FRITZ]` is not ported; missing `ModItems.cap_fritz` (no ported item or tag) |
| `ass.capkorl` | `ModBlocks.block_cap[KORL]` | output `ModBlocks.block_cap[KORL]` is not ported; missing `ModItems.cap_korl` (no ported item or tag) |

### machines
| `ass.chemplant` | `ModBlocks.machine_chemical_plant` | output `ModBlocks.machine_chemical_plant` is not ported; missing `CU.pipe` (no ported item or tag) |
| `ass.chemplantAlt` | `ModBlocks.machine_chemical_plant` | output `ModBlocks.machine_chemical_plant` is not ported; missing `CU.pipe`, `DURA.plate` (no ported item or tag) |
| `ass.purex` | `ModBlocks.machine_purex` | output `ModBlocks.machine_purex` is not ported; missing `ModItems.motor_desh`, `PB.plateCast`, `RUBBER.pipe`, `STEEL.shell` (no ported item or tag) |
| `ass.precass` | `ModBlocks.machine_precass` | output `ModBlocks.machine_precass` is not ported; missing `STEEL.plateCast`, `ZR.ingot` (no ported item or tag) |
| `ass.sal9000` | `ModBlocks.machine_supercomputer` | output `ModBlocks.machine_supercomputer` is not ported; missing `ANY_PLASTIC.ingot`, `ANY_RESISTANTALLOY.ingot`, `CU.pipe`, `GOLD.wireDense` (no ported item or tag) |
| `ass.centrifuge` | `ModBlocks.machine_centrifuge` | missing `ANY_PLASTIC.ingot`, `ModItems.centrifuge_element` (no ported item or tag) |
| `ass.gascent` | `ModBlocks.machine_gascent` | output `ModBlocks.machine_gascent` is not ported; missing `ANY_PLASTIC.ingot`, `DESH.ingot`, `ModItems.centrifuge_element` (no ported item or tag) |
| `ass.arcfurnace` | `ModBlocks.machine_arc_furnace` | output `ModBlocks.machine_arc_furnace` is not ported; missing `ANY_CONCRETE.any`, `ANY_PLASTIC.ingot`, `ModBlocks.machine_transformer`, `STEEL.plateCast` (no ported item or tag) |
| `ass.acidizer` | `ModBlocks.machine_crystallizer` | output `ModBlocks.machine_crystallizer` is not ported; missing `DESH.ingot`, `STEEL.plateWelded`, `TI.shell` (no ported item or tag) |
| `ass.electrolyzer` | `ModBlocks.machine_electrolyser` | output `ModBlocks.machine_electrolyser` is not ported; missing `ModItems.arc_electrode`, `RUBBER.ingot`, `STEEL.plateCast` (no ported item or tag) |
| `ass.rtg` | `ModBlocks.machine_rtg` | output `ModBlocks.machine_rtg` is not ported; missing `ANY_PLASTIC.ingot`, `ModItems.rtg_unit` (no ported item or tag) |
| `ass.derrick` | `ModBlocks.machine_well` | output `ModBlocks.machine_well` is not ported; missing `CU.plateCast`, `ModItems.drill_titanium`, `STEEL.pipe` (no ported item or tag) |
| `ass.pumpjack` | `ModBlocks.machine_pumpjack` | output `ModBlocks.machine_pumpjack` is not ported; missing `DURA.plate`, `ModItems.drill_titanium`, `ModItems.motor_desh`, `STEEL.pipe`, `STEEL.plateWelded` (no ported item or tag) |
| `ass.fracker` | `ModBlocks.machine_fracking_tower` | output `ModBlocks.machine_fracking_tower` is not ported; missing `ModItems.drill_titanium`, `ModItems.motor_desh`, `ModItems.plate_desh`, `STEEL.pipe`, `STEEL.shell` (no ported item or tag) |
| `ass.flarestack` | `ModBlocks.machine_flare` | output `ModBlocks.machine_flare` is not ported; missing `ModItems.thermo_element`, `STEEL.shell` (no ported item or tag) |
| `ass.refinery` | `ModBlocks.machine_refinery` | output `ModBlocks.machine_refinery` is not ported; missing `STEEL.pipe`, `STEEL.plateWelded`, `STEEL.shell` (no ported item or tag) |
| `ass.crackingtower` | `ModBlocks.machine_catalytic_cracker` | output `ModBlocks.machine_catalytic_cracker` is not ported; missing `DESH.ingot`, `ModBlocks.steel_scaffold`, `NB.ingot`, `STEEL.shell` (no ported item or tag) |
| `ass.radiolysis` | `ModBlocks.machine_radiolysis` | output `ModBlocks.machine_radiolysis` is not ported; missing `ANY_RESISTANTALLOY.ingot`, `CU.plateCast`, `ModItems.thermo_element`, `RUBBER.ingot`, `STEEL.shell` (no ported item or tag) |
| `ass.coker` | `ModBlocks.machine_coker` | output `ModBlocks.machine_coker` is not ported; missing `NB.ingot`, `RUBBER.ingot`, `STEEL.plateWelded`, `STEEL.shell` (no ported item or tag) |
| `ass.vaccumrefinery` | `ModBlocks.machine_vacuum_distill` | output `ModBlocks.machine_vacuum_distill` is not ported; missing `ANY_RESISTANTALLOY.ingot`, `ModItems.motor_desh`, `ModItems.sphere_steel`, `STEEL.pipe`, `STEEL.plateCast` (no ported item or tag) |
| `ass.reformer` | `ModBlocks.machine_catalytic_reformer` | output `ModBlocks.machine_catalytic_reformer` is not ported; missing `ANY_RESISTANTALLOY.ingot`, `NB.ingot`, `STEEL.pipe`, `STEEL.plateCast`, `STEEL.shell` (no ported item or tag) |
| `ass.hydrotreater` | `ModBlocks.machine_hydrotreater` | output `ModBlocks.machine_hydrotreater` is not ported; missing `ANY_RESISTANTALLOY.ingot`, `CU.plateCast`, `ModItems.motor_desh`, `NB.ingot`, `STEEL.pipe`, `STEEL.plateWelded`, `STEEL.shell` (no ported item or tag) |
| `ass.pyrooven` | `ModBlocks.machine_pyrooven` | output `ModBlocks.machine_pyrooven` is not ported; missing `ANY_HARDPLASTIC.ingot`, `CU.pipe`, `ModItems.motor_desh`, `STEEL.plateWelded` (no ported item or tag) |
| `ass.liquefactor` | `ModBlocks.machine_liquefactor` | output `ModBlocks.machine_liquefactor` is not ported; missing `ANY_TAR.any`, `STEEL.shell` (no ported item or tag) |
| `ass.solidifier` | `ModBlocks.machine_solidifier` | output `ModBlocks.machine_solidifier` is not ported; missing `ANY_PLASTIC.ingot`, `STEEL.shell` (no ported item or tag) |
| `ass.compressor` | `ModBlocks.machine_compressor` | output `ModBlocks.machine_compressor` is not ported; missing `STEEL.plateCast`, `STEEL.shell` (no ported item or tag) |
| `ass.compactcompressor` | `ModBlocks.machine_compressor_compact` | output `ModBlocks.machine_compressor_compact` is not ported; missing `CU.pipe`, `STEEL.plateCast`, `TI.shell` (no ported item or tag) |
| `ass.epress` | `ModBlocks.machine_epress` | output `ModBlocks.machine_epress` is not ported; missing `ANY_RUBBER.ingot`, `ModItems.part_generic` (no ported item or tag) |
| `ass.fel` | `ModBlocks.machine_fel` | output `ModBlocks.machine_fel` is not ported; missing `ANY_PLASTIC.ingot`, `GOLD.wireDense`, `ModItems.battery_pack`, `ModItems.part_generic`, `STEEL.plateCast` (no ported item or tag) |
| `ass.silex` | `ModBlocks.machine_silex` | output `ModBlocks.machine_silex` is not ported; missing `DESH.ingot`, `ModBlocks.glass_quartz`, `RUBBER.ingot`, `STEEL.pipe`, `STEEL.plateCast` (no ported item or tag) |
| `ass.excavator` | `ModBlocks.machine_excavator` | output `ModBlocks.machine_excavator` is not ported |
| `ass.drillsteel` | `ModItems.drillbit[STEEL]` | output `ModItems.drillbit[STEEL]` is not ported |
| `ass.drillsteeldiamond` | `ModItems.drillbit[STEEL_DIAMOND]` | output `ModItems.drillbit[STEEL_DIAMOND]` is not ported; missing `DIAMOND.dust`, `ModItems.drillbit` (no ported item or tag) |
| `ass.drilldura` | `ModItems.drillbit[HSS]` | output `ModItems.drillbit[HSS]` is not ported; missing `ANY_PLASTIC.ingot`, `DURA.ingot` (no ported item or tag) |
| `ass.drillduradiamond` | `ModItems.drillbit[HSS_DIAMOND]` | output `ModItems.drillbit[HSS_DIAMOND]` is not ported; missing `DIAMOND.dust`, `ModItems.drillbit` (no ported item or tag) |
| `ass.drilldesh` | `ModItems.drillbit[DESH]` | output `ModItems.drillbit[DESH]` is not ported; missing `DESH.ingot`, `NB.ingot`, `RUBBER.ingot` (no ported item or tag) |
| `ass.drilldeshdiamond` | `ModItems.drillbit[DESH_DIAMOND]` | output `ModItems.drillbit[DESH_DIAMOND]` is not ported; missing `DIAMOND.dust`, `ModItems.drillbit` (no ported item or tag) |
| `ass.drilltc` | `ModItems.drillbit[TCALLOY]` | output `ModItems.drillbit[TCALLOY]` is not ported; missing `ANY_RESISTANTALLOY.ingot`, `DESH.ingot`, `RUBBER.ingot` (no ported item or tag) |
| `ass.drilltcdiamond` | `ModItems.drillbit[TCALLOY_DIAMOND]` | output `ModItems.drillbit[TCALLOY_DIAMOND]` is not ported; missing `DIAMOND.dust`, `ModItems.drillbit` (no ported item or tag) |
| `ass.drillferro` | `ModItems.drillbit[FERRO]` | output `ModItems.drillbit[FERRO]` is not ported; missing `ANY_RESISTANTALLOY.ingot`, `BI.ingot`, `FERRO.ingot` (no ported item or tag) |
| `ass.drillferrodiamond` | `ModItems.drillbit[FERRO_DIAMOND]` | output `ModItems.drillbit[FERRO_DIAMOND]` is not ported; missing `DIAMOND.dust`, `ModItems.drillbit` (no ported item or tag) |
| `ass.slopper` | `ModBlocks.machine_ore_slopper` | output `ModBlocks.machine_ore_slopper` is not ported; missing `CU.pipe`, `STEEL.plateCast` (no ported item or tag) |
| `ass.mininglaser` | `ModBlocks.machine_mining_laser` | output `ModBlocks.machine_mining_laser` is not ported; missing `ANY_PLASTIC.ingot`, `DURA.plate`, `ModItems.crystal_redstone`, `TI.shell` (no ported item or tag) |
| `ass.teleporter` | `ModBlocks.machine_teleporter` | output `ModBlocks.machine_teleporter` is not ported; missing `DURA.plate`, `GOLD.wireFine`, `ModItems.battery_pack`, `ModItems.entanglement_kit` (no ported item or tag) |
| `ass.radar` | `ModBlocks.machine_radar` | output `ModBlocks.machine_radar` is not ported; missing `ANY_RUBBER.ingot`, `ModItems.crt_display`, `ModItems.magnetron` (no ported item or tag) |
| `ass.radarlarge` | `ModBlocks.machine_radar_large` | output `ModBlocks.machine_radar_large` is not ported; missing `ANY_RESISTANTALLOY.ingot`, `ANY_RUBBER.ingot`, `ModItems.crt_display`, `ModItems.magnetron`, `ModItems.motor_desh`, `STEEL.plateWelded` (no ported item or tag) |
| `ass.forcefield` | `ModBlocks.machine_forcefield` | output `ModBlocks.machine_forcefield` is not ported; missing `DURA.plate`, `ModBlocks.machine_transformer`, `ModItems.coil_gold_torus`, `ModItems.coil_magnetized_tungsten`, `ModItems.plate_desh`, `ModItems.upgrade_health`, `ModItems.upgrade_radius` (no ported item or tag) |
| `ass.strandcaster` | `ModBlocks.machine_strand_caster` | output `ModBlocks.machine_strand_caster` is not ported; missing `ANY_CONCRETE.any`, `CU.plateWelded`, `STEEL.plateCast`, `STEEL.shell` (no ported item or tag) |
| `ass.assemfac` | `ModBlocks.machine_assembly_factory` | output `ModBlocks.machine_assembly_factory` is not ported; missing `ANY_RESISTANTALLOY.ingot`, `B.ingot`, `DURA.ingot`, `RUBBER.ingot`, `STEEL.shell` (no ported item or tag) |
| `ass.chemfac` | `ModBlocks.machine_chemical_factory` | output `ModBlocks.machine_chemical_factory` is not ported; missing `ANY_RESISTANTALLOY.ingot`, `CU.pipe`, `DURA.ingot`, `ModItems.motor_desh`, `RUBBER.ingot`, `STEEL.shell` (no ported item or tag) |

### generators
| `ass.dieselgen` | `ModBlocks.machine_diesel` | output `ModBlocks.machine_diesel` is not ported; missing `CU.plateCast`, `STEEL.shell` (no ported item or tag) |
| `ass.combustiongen` | `ModBlocks.machine_combustion_engine` | output `ModBlocks.machine_combustion_engine` is not ported; missing `GOLD.wireDense` (no ported item or tag) |
| `ass.pistonsetsteel` | `ModItems.piston_set[STEEL]` | output `ModItems.piston_set[STEEL]` is not ported; missing `W.bolt` (no ported item or tag) |
| `ass.pistonsetdura` | `ModItems.piston_set[DURA]` | output `ModItems.piston_set[DURA]` is not ported; missing `DURA.bolt`, `DURA.ingot` (no ported item or tag) |
| `ass.pistonsetdesh` | `ModItems.piston_set[DESH]` | output `ModItems.piston_set[DESH]` is not ported; missing `ANY_PLASTIC.ingot`, `DESH.ingot`, `DURA.pipe` (no ported item or tag) |
| `ass.pistonsetstar` | `ModItems.piston_set[STARMETAL]` | output `ModItems.piston_set[STARMETAL]` is not ported; missing `BIGMT.plate`, `DURA.pipe`, `NB.ingot`, `RUBBER.ingot`, `STAR.ingot` (no ported item or tag) |
| `ass.turbofan` | `ModBlocks.machine_turbofan` | output `ModBlocks.machine_turbofan` is not ported; missing `ANY_PLASTIC.ingot`, `DURA.pipe`, `GOLD.wireDense`, `ModItems.turbine_tungsten`, `TI.shell` (no ported item or tag) |
| `ass.gasturbine` | `ModBlocks.machine_turbinegas` | output `ModBlocks.machine_turbinegas` is not ported; missing `DURA.pipe`, `GOLD.wireDense`, `ModItems.turbine_tungsten`, `RUBBER.ingot`, `STEEL.pipe`, `STEEL.shell` (no ported item or tag) |
| `ass.hephaestus` | `ModBlocks.machine_hephaestus` | output `ModBlocks.machine_hephaestus` is not ported; missing `ModBlocks.glass_quartz`, `NB.ingot`, `RUBBER.ingot`, `STEEL.pipe` (no ported item or tag) |
| `ass.iturbine` | `ModBlocks.machine_industrial_turbine` | missing `DURA.pipe`, `GOLD.wireDense`, `ModItems.turbine_titanium`, `RUBBER.ingot` (no ported item or tag) |
| `ass.leviturbine` | `ModBlocks.machine_chungus` | output `ModBlocks.machine_chungus` is not ported; missing `ANY_RESISTANTALLOY.ingot`, `DURA.pipe`, `GOLD.wireDense`, `ModItems.flywheel_beryllium`, `ModItems.turbine_titanium`, `ModItems.turbine_tungsten`, `STEEL.pipe`, `STEEL.plateWelded`, `STEEL.shell` (no ported item or tag) |
| `ass.radgen` | `ModBlocks.machine_radgen` | output `ModBlocks.machine_radgen` is not ported; missing `KEY_RED`, `MAGTUNG.wireFine`, `ModItems.coil_magnetized_tungsten`, `ModItems.reactor_core`, `STAR.ingot` (no ported item or tag) |

### condensers
| `ass.hpcondenser` | `ModBlocks.machine_condenser_powered` | output `ModBlocks.machine_condenser_powered` is not ported; missing `ANY_RESISTANTALLOY.plateWelded`, `Fluids.LUBRICANT.getDict`, `ModItems.motor_desh`, `STEEL.pipe`, `STEEL.plateWelded` (no ported item or tag) |

### batteries
| `ass.capacitorgold` | `ModItems.battery_pack[CAPACITOR_GOLD]` | output `ModItems.battery_pack[CAPACITOR_GOLD]` is not ported; missing `GOLD.wireDense` (no ported item or tag) |
| `ass.capacitorniobium` | `ModItems.battery_pack[CAPACITOR_NIOBIUM]` | output `ModItems.battery_pack[CAPACITOR_NIOBIUM]` is not ported; missing `ANY_PLASTIC.ingot`, `NB.wireDense` (no ported item or tag) |
| `ass.capacitortantalum` | `ModItems.battery_pack[CAPACITOR_TANTALUM]` | output `ModItems.battery_pack[CAPACITOR_TANTALUM]` is not ported; missing `ANY_HARDPLASTIC.ingot`, `TA.ingot` (no ported item or tag) |
| `ass.capacitorbismuth` | `ModItems.battery_pack[CAPACITOR_BISMUTH]` | output `ModItems.battery_pack[CAPACITOR_BISMUTH]` is not ported; missing `ANY_HARDPLASTIC.ingot`, `BI.ingot` (no ported item or tag) |
| `ass.capacitorspark` | `ModItems.battery_pack[CAPACITOR_SPARK]` | output `ModItems.battery_pack[CAPACITOR_SPARK]` is not ported; missing `CMB.plateCast`, `ModItems.pellet_charged`, `ModItems.powder_spark_mix` (no ported item or tag); fluid `inputFluids`/`outputFluids` not supported by the port recipe type |

### fluid tanks
| `ass.tank` | `ModBlocks.machine_fluidtank` | missing `STEEL.shell` (no ported item or tag) |
| `ass.bigasstank` | `ModBlocks.machine_bigasstank` | output `ModBlocks.machine_bigasstank` is not ported; missing `ANY_RESISTANTALLOY.plateWelded`, `ModBlocks.steel_scaffold` (no ported item or tag) |
| `ass.orbus` | `ModBlocks.machine_orbus` | output `ModBlocks.machine_orbus` is not ported; missing `ANY_RESISTANTALLOY.plateWelded`, `BIGMT.plateCast`, `BSCCO.wireDense`, `ModItems.battery_sc` (no ported item or tag) |

### accelerators
| `ass.cyclotron` | `ModBlocks.machine_cyclotron` | output `ModBlocks.machine_cyclotron` is not ported; missing `ANY_PLASTIC.ingot`, `ModItems.battery_pack`, `ND.wireDense`, `RUBBER.ingot`, `STEEL.plateCast` (no ported item or tag) |
| `ass.beamline` | `ModBlocks.pa_beamline` | output `ModBlocks.pa_beamline` is not ported; missing `GOLD.wireDense`, `STEEL.plateCast` (no ported item or tag) |
| `ass.rfc` | `ModBlocks.pa_rfc` | output `ModBlocks.pa_rfc` is not ported; missing `ANY_HARDPLASTIC.ingot`, `ModBlocks.pa_beamline`, `ModItems.magnetron`, `STEEL.plateCast` (no ported item or tag) |
| `ass.quadrupole` | `ModBlocks.pa_quadrupole` | output `ModBlocks.pa_quadrupole` is not ported; missing `ANY_HARDPLASTIC.ingot`, `ModBlocks.pa_beamline`, `STEEL.plateCast` (no ported item or tag) |
| `ass.dipole` | `ModBlocks.pa_dipole` | output `ModBlocks.pa_dipole` is not ported; missing `ANY_HARDPLASTIC.ingot`, `ModBlocks.pa_beamline`, `STEEL.plateCast` (no ported item or tag) |
| `ass.source` | `ModBlocks.pa_source` | output `ModBlocks.pa_source` is not ported; missing `ANY_HARDPLASTIC.ingot`, `ModBlocks.pa_beamline`, `ModItems.magnetron`, `STEEL.plateCast` (no ported item or tag) |
| `ass.detector` | `ModBlocks.pa_detector` | output `ModBlocks.pa_detector` is not ported; missing `ANY_HARDPLASTIC.ingot`, `GOLD.wireDense`, `ModBlocks.pa_beamline`, `STEEL.plateCast` (no ported item or tag) |
| `ass.pagold` | `ModItems.pa_coil[GOLD]` | output `ModItems.pa_coil[GOLD]` is not ported; missing `GOLD.wireDense` (no ported item or tag) |
| `ass.panbti` | `ModItems.pa_coil[NIOBIUM]` | output `ModItems.pa_coil[NIOBIUM]` is not ported; missing `NB.wireDense` (no ported item or tag) |
| `ass.pabscco` | `ModItems.pa_coil[BSCCO]` | output `ModItems.pa_coil[BSCCO]` is not ported; missing `ANY_PLASTIC.ingot`, `BSCCO.wireDense` (no ported item or tag) |
| `ass.pachlorophyte` | `ModItems.pa_coil[CHLOROPHYTE]` | output `ModItems.pa_coil[CHLOROPHYTE]` is not ported; missing `ModItems.powder_chlorophyte` (no ported item or tag) |
| `ass.exposurechamber` | `ModBlocks.machine_exposure_chamber` | output `ModBlocks.machine_exposure_chamber` is not ported; missing `AL.plateCast`, `ANY_HARDPLASTIC.ingot`, `ANY_RESISTANTALLOY.ingot`, `GOLD.wireDense`, `ModBlocks.glass_quartz`, `ModItems.battery_pack`, `ModItems.motor_desh` (no ported item or tag) |

### pile
| `ass.pileblock` | `ModBlocks.pile_brick` | output `ModBlocks.pile_brick` is not ported; missing `GRAPHITE.ingot`, `KEY_PLANKS`, `STEEL.bolt` (no ported item or tag) |

### reactors
| `ass.cirnox` | `ModBlocks.reactor_zirnox` | output `ModBlocks.reactor_zirnox` is not ported; missing `ANY_CONCRETE.any`, `B.ingot`, `GRAPHITE.ingot`, `RUBBER.ingot`, `STEEL.pipe`, `STEEL.shell` (no ported item or tag) |
| `ass.rbmk` | `ModBlocks.rbmk_blank` | output `ModBlocks.rbmk_blank` is not ported; missing `ModBlocks.concrete_asbestos`, `RUBBER.ingot`, `STEEL.plateCast` (no ported item or tag) |
| `ass.rbmkautoloader` | `ModBlocks.rbmk_autoloader` | output `ModBlocks.rbmk_autoloader` is not ported; missing `B.ingot`, `PB.plateCast`, `STEEL.plateWelded` (no ported item or tag) |

### PWR
| `ass.pwrfuel` | `ModBlocks.pwr_fuel` | output `ModBlocks.pwr_fuel` is not ported; missing `PB.plateCast`, `ZR.plateWelded` (no ported item or tag) |
| `ass.pwrcontrol` | `ModBlocks.pwr_control` | output `ModBlocks.pwr_control` is not ported; missing `B.ingot`, `STEEL.plateCast` (no ported item or tag) |
| `ass.pwrchannel` | `ModBlocks.pwr_channel` | output `ModBlocks.pwr_channel` is not ported; missing `STEEL.pipe` (no ported item or tag) |
| `ass.pwrheatex` | `ModBlocks.pwr_heatex` | output `ModBlocks.pwr_heatex` is not ported; missing `CU.plateCast` (no ported item or tag); fluid `inputFluidsEx` not supported by the port recipe type |
| `ass.pwrheatsink` | `ModBlocks.pwr_heatsink` | output `ModBlocks.pwr_heatsink` is not ported; missing `BIGMT.plateCast`, `CU.plateCast` (no ported item or tag) |
| `ass.pwrreflector` | `ModBlocks.pwr_reflector` | output `ModBlocks.pwr_reflector` is not ported; missing `ModItems.neutron_reflector`, `STEEL.plateCast` (no ported item or tag) |
| `ass.pwrreflectoralt` | `ModBlocks.pwr_reflector` | output `ModBlocks.pwr_reflector` is not ported; missing `STEEL.plateCast`, `WEAPONSTEEL.plate` (no ported item or tag) |
| `ass.pwrcasing` | `ModBlocks.pwr_casing` | output `ModBlocks.pwr_casing` is not ported; missing `ANY_CONCRETE.any` (no ported item or tag) |
| `ass.pwrcontroller` | `ModBlocks.pwr_controller` | output `ModBlocks.pwr_controller` is not ported; missing `PB.plateCast`, `RUBBER.ingot` (no ported item or tag) |
| `ass.pwrport` | `ModBlocks.pwr_port` | output `ModBlocks.pwr_port` is not ported; missing `ANY_CONCRETE.any`, `STEEL.pipe` (no ported item or tag) |
| `ass.pwrneutronsource` | `ModBlocks.pwr_neutron_source` | output `ModBlocks.pwr_neutron_source` is not ported; missing `ModItems.billet_ra226be`, `ZR.plateWelded` (no ported item or tag) |

### fusion reactor
| `ass.fusioncore` | `ModBlocks.struct_torus_core` | output `ModBlocks.struct_torus_core` is not ported; missing `ANY_HARDPLASTIC.ingot`, `ANY_RESISTANTALLOY.plateWelded`, `ModItems.drive` (no ported item or tag) |
| `ass.fusionbscco` | `ModBlocks.fusion_component` | output `ModBlocks.fusion_component` is not ported; missing `ANY_PLASTIC.ingot`, `ANY_RESISTANTALLOY.ingot`, `BSCCO.wireDense`, `CU.pipe` (no ported item or tag) |
| `ass.fusionblanket` | `ModBlocks.fusion_component` | output `ModBlocks.fusion_component` is not ported; missing `STEEL.plateWelded`, `W.plateWelded` (no ported item or tag) |
| `ass.fusionpipes` | `ModBlocks.fusion_component` | output `ModBlocks.fusion_component` is not ported; missing `ANY_HARDPLASTIC.ingot`, `CU.pipe` (no ported item or tag) |
| `ass.fusionklystron` | `ModBlocks.fusion_klystron` | output `ModBlocks.fusion_klystron` is not ported; missing `ANY_HARDPLASTIC.ingot`, `ANY_RESISTANTALLOY.plateCast`, `BSCCO.wireDense`, `W.plateWelded` (no ported item or tag) |
| `ass.fusioncollector` | `ModBlocks.fusion_collector` | output `ModBlocks.fusion_collector` is not ported; missing `ANY_HARDPLASTIC.ingot`, `ANY_RESISTANTALLOY.plateCast`, `GRAPHITE.ingot` (no ported item or tag) |
| `ass.fusionbreeder` | `ModBlocks.fusion_breeder` | output `ModBlocks.fusion_breeder` is not ported; missing `ANY_HARDPLASTIC.ingot`, `ANY_RESISTANTALLOY.plateCast`, `B.ingot`, `STEEL.pipe` (no ported item or tag) |
| `ass.fusionboiler` | `ModBlocks.fusion_boiler` | output `ModBlocks.fusion_boiler` is not ported; missing `ANY_HARDPLASTIC.ingot`, `ANY_RESISTANTALLOY.plateCast`, `CU.shell`, `STEEL.pipe` (no ported item or tag) |
| `ass.fusionmhdt` | `ModBlocks.fusion_mhdt` | output `ModBlocks.fusion_mhdt` is not ported; missing `ANY_BISMOIDBRONZE.plateCast`, `ANY_RESISTANTALLOY.plateWelded`, `CU.plateWelded`, `SBD.wireDense` (no ported item or tag) |
| `ass.fusioncoupler` | `ModBlocks.fusion_coupler` | output `ModBlocks.fusion_coupler` is not ported; missing `ANY_RESISTANTALLOY.plateWelded`, `BSCCO.wireDense` (no ported item or tag) |
| `ass.fusionplasmaforge` | `ModBlocks.fusion_plasma_forge` | output `ModBlocks.fusion_plasma_forge` is not ported; missing `ANY_BISMOIDBRONZE.plateCast`, `ANY_RESISTANTALLOY.plateWelded`, `BSCCO.wireDense` (no ported item or tag) |

### watz
| `ass.watzrod` | `ModBlocks.watz_element` | output `ModBlocks.watz_element` is not ported; missing `ANY_HARDPLASTIC.ingot`, `BIGMT.ingot`, `STEEL.plateCast`, `ZR.ingot` (no ported item or tag) |
| `ass.watzcooler` | `ModBlocks.watz_cooler` | output `ModBlocks.watz_cooler` is not ported; missing `CU.plateCast`, `RUBBER.ingot`, `STEEL.plateCast` (no ported item or tag) |
| `ass.watzcasing` | `ModBlocks.watz_end` | output `ModBlocks.watz_end` is not ported; missing `ANY_RESISTANTALLOY.plateWelded`, `B.ingot`, `STEEL.plateWelded` (no ported item or tag) |

### upgrades
| `ass.overdrive1` | `ModItems.upgrade_overdrive_1` | output `ModItems.upgrade_overdrive_1` is not ported; missing `ANY_HARDPLASTIC.ingot`, `BIGMT.ingot`, `ModItems.upgrade_effect_3`, `ModItems.upgrade_speed_3` (no ported item or tag) |
| `ass.overdrive2` | `ModItems.upgrade_overdrive_2` | output `ModItems.upgrade_overdrive_2` is not ported; missing `BIGMT.ingot`, `ModItems.ingot_cft`, `ModItems.upgrade_effect_3`, `ModItems.upgrade_overdrive_1`, `ModItems.upgrade_speed_3` (no ported item or tag) |
| `ass.overdrive3` | `ModItems.upgrade_overdrive_3` | output `ModItems.upgrade_overdrive_3` is not ported; missing `ANY_BISMOIDBRONZE.ingot`, `ModItems.ingot_cft`, `ModItems.upgrade_effect_3`, `ModItems.upgrade_overdrive_2`, `ModItems.upgrade_speed_3` (no ported item or tag) |

### mob spawners (original comment: rancid shit mob spawners)
| `ass.chopper` | `ModItems.spawn_chopper` | output `ModItems.spawn_chopper` is not ported; missing `CMB.plateCast`, `MAGTUNG.wireFine`, `ModItems.motor_desh` (no ported item or tag) |
| `ass.ballsotron` | `ModItems.spawn_worm` | output `ModItems.spawn_worm` is not ported; missing `GOLD.wireDense`, `ModItems.mech_key`, `RUBBER.ingot`, `TI.plateWelded` (no ported item or tag) |

### weapon parts
| `ass.clusterpellets` | `ModItems.pellet_cluster` | output `ModItems.pellet_cluster` is not ported; missing `ANY_HIGHEXPLOSIVE.ingot` (no ported item or tag) |
| `ass.buckshot` | `ModItems.pellet_buckshot` | output `ModItems.pellet_buckshot` is not ported |

### bombs
| `ass.minenaval` | `ModBlocks.mine_naval` | output `ModBlocks.mine_naval` is not ported; missing `ANY_PLASTICEXPLOSIVE.ingot`, `ModItems.sphere_steel`, `STEEL.pipe` (no ported item or tag) |
| `ass.gadget` | `ModBlocks.nuke_gadget` | output `ModBlocks.nuke_gadget` is not ported; missing `KEY_GRAY`, `ModItems.fins_flat`, `ModItems.pedestal_steel`, `ModItems.sphere_steel` (no ported item or tag) |
| `ass.littleboy` | `ModBlocks.nuke_boy` | output `ModBlocks.nuke_boy` is not ported; missing `KEY_BLUE`, `ModItems.fins_small_steel`, `STEEL.shell` (no ported item or tag) |
| `ass.fatman` | `ModBlocks.nuke_man` | output `ModBlocks.nuke_man` is not ported; missing `KEY_YELLOW`, `ModItems.fins_big_steel`, `ModItems.sphere_steel`, `STEEL.shell` (no ported item or tag) |
| `ass.ivymike` | `ModBlocks.nuke_mike` | output `ModBlocks.nuke_mike` is not ported; missing `AL.shell`, `KEY_LIGHTGRAY`, `ModItems.sphere_steel` (no ported item or tag) |
| `ass.tsarbomba` | `ModBlocks.nuke_tsar` | output `ModBlocks.nuke_tsar` is not ported; missing `KEY_BLACK`, `ModItems.fins_tri_steel`, `ModItems.sphere_steel`, `STEEL.shell`, `TI.shell` (no ported item or tag) |
| `ass.ninadidnothingwrong` | `ModBlocks.nuke_prototype` | output `ModBlocks.nuke_prototype` is not ported; missing `ModItems.dysfunctional_reactor`, `ModItems.ingot_euphemium`, `STEEL.shell` (no ported item or tag) |
| `ass.fleija` | `ModBlocks.nuke_fleija` | output `ModBlocks.nuke_fleija` is not ported; missing `AL.shell`, `KEY_WHITE`, `ModItems.fins_quad_titanium` (no ported item or tag) |
| `ass.solinium` | `ModBlocks.nuke_solinium` | output `ModBlocks.nuke_solinium` is not ported; missing `KEY_GRAY`, `ModItems.fins_quad_titanium`, `STEEL.shell` (no ported item or tag) |
| `ass.n2mine` | `ModBlocks.nuke_n2` | output `ModBlocks.nuke_n2` is not ported; missing `KEY_GREEN`, `MAGTUNG.wireFine`, `STEEL.shell` (no ported item or tag) |
| `ass.balefirebomb` | `ModBlocks.nuke_fstbmb` | output `ModBlocks.nuke_fstbmb` is not ported; missing `KEY_GRAY`, `ModItems.fins_big_steel`, `ModItems.powder_magic`, `ModItems.sphere_steel`, `TI.shell` (no ported item or tag) |
| `ass.customnuke` | `ModBlocks.nuke_custom` | output `ModBlocks.nuke_custom` is not ported; missing `KEY_GRAY`, `ModItems.fins_small_steel`, `STEEL.shell` (no ported item or tag) |
| `ass.levibomb` | `ModBlocks.float_bomb` | output `ModBlocks.float_bomb` is not ported; missing `GOLD.wireDense`, `SA326.nugget` (no ported item or tag) |
| `ass.endobomb` | `ModBlocks.therm_endo` | output `ModBlocks.therm_endo` is not ported; missing `ModItems.coil_gold`, `ModItems.powder_ice` (no ported item or tag) |
| `ass.exobomb` | `ModBlocks.therm_exo` | output `ModBlocks.therm_exo` is not ported; missing `ModItems.coil_gold`, `P_RED.dust` (no ported item or tag) |

### bomb parts
| `ass.explosivelenses1` | `ModItems.early_explosive_lenses` | output `ModItems.early_explosive_lenses` is not ported; missing `ANY_HIGHEXPLOSIVE.ingot`, `ANY_PLASTIC.ingot`, `BIGMT.plate`, `ModBlocks.det_cord` (no ported item or tag) |
| `ass.explosivelenses2` | `ModItems.explosive_lenses` | output `ModItems.explosive_lenses` is not ported; missing `ANY_PLASTICEXPLOSIVE.ingot`, `ModItems.ball_tatb`, `ModItems.neutron_reflector`, `RUBBER.ingot` (no ported item or tag) |
| `ass.wiring` | `ModItems.gadget_wireing` | output `ModItems.gadget_wireing` is not ported; missing `GOLD.wireFine` (no ported item or tag) |
| `ass.core1` | `ModItems.gadget_core` | output `ModItems.gadget_core` is not ported |
| `ass.boyshield` | `ModItems.boy_shielding` | output `ModItems.boy_shielding` is not ported; missing `ModItems.neutron_reflector` (no ported item or tag) |
| `ass.boytarget` | `ModItems.boy_target` | output `ModItems.boy_target` is not ported |
| `ass.boybullet` | `ModItems.boy_bullet` | output `ModItems.boy_bullet` is not ported |
| `ass.boypropellant` | `ModItems.boy_propellant` | output `ModItems.boy_propellant` is not ported; missing `ModItems.cordite` (no ported item or tag) |
| `ass.boyigniter` | `ModItems.boy_igniter` | output `ModItems.boy_igniter` is not ported; missing `AL.shell`, `DURA.plateCast` (no ported item or tag) |
| `ass.manigniter` | `ModItems.man_igniter` | output `ModItems.man_igniter` is not ported; missing `GOLD.wireFine` (no ported item or tag) |
| `ass.mancore` | `ModItems.man_core` | output `ModItems.man_core` is not ported |
| `ass.mikecore` | `ModItems.mike_core` | output `ModItems.mike_core` is not ported |
| `ass.mikedeut` | `ModItems.mike_deut` | output `ModItems.mike_deut` is not ported; missing `WEAPONSTEEL.plate` (no ported item or tag); fluid `inputFluids` not supported by the port recipe type |
| `ass.mikecooler` | `ModItems.mike_cooling_unit` | output `ModItems.mike_cooling_unit` is not ported; missing `DURA.plate` (no ported item or tag) |
| `ass.fleijaigniter` | `ModItems.fleija_igniter` | output `ModItems.fleija_igniter` is not ported; missing `SA326.wireFine` (no ported item or tag) |
| `ass.fleijacore` | `ModItems.fleija_core` | output `ModItems.fleija_core` is not ported |
| `ass.fleijacharge` | `ModItems.fleija_propellant` | output `ModItems.fleija_propellant` is not ported; missing `ANY_HIGHEXPLOSIVE.ingot`, `SA326.plate` (no ported item or tag) |
| `ass.soliniumigniter` | `ModItems.solinium_igniter` | output `ModItems.solinium_igniter` is not ported; missing `ModItems.coil_gold` (no ported item or tag) |
| `ass.soliniumcore` | `ModItems.solinium_core` | output `ModItems.solinium_core` is not ported; missing `EUPH.nugget`, `SA327.nugget` (no ported item or tag) |
| `ass.soliniumcharge` | `ModItems.solinium_propellant` | output `ModItems.solinium_propellant` is not ported; missing `ANY_HIGHEXPLOSIVE.ingot`, `ModItems.biomass_compressed`, `ModItems.neutron_reflector` (no ported item or tag) |

### turrets
| `ass.turretchekhov` | `ModBlocks.turret_chekhov` | output `ModBlocks.turret_chekhov` is not ported; missing `GUNMETAL.mechanism`, `ModBlocks.crate_iron`, `ModItems.battery_pack`, `ModItems.crt_display`, `STEEL.pipe` (no ported item or tag) |
| `ass.turretfriendly` | `ModBlocks.turret_friendly` | output `ModBlocks.turret_friendly` is not ported; missing `GUNMETAL.mechanism`, `ModBlocks.crate_iron`, `ModItems.battery_pack`, `ModItems.crt_display`, `STEEL.pipe` (no ported item or tag) |
| `ass.turretjeremy` | `ModBlocks.turret_jeremy` | output `ModBlocks.turret_jeremy` is not ported; missing `ModBlocks.crate_steel`, `ModItems.battery_pack`, `ModItems.crt_display`, `ModItems.motor_desh`, `STEEL.shell`, `WEAPONSTEEL.mechanism` (no ported item or tag) |
| `ass.turrettauon` | `ModBlocks.turret_tauon` | output `ModBlocks.turret_tauon` is not ported; missing `ANY_PLASTIC.ingot`, `BIGMT.mechanism`, `ModItems.battery_pack`, `ModItems.crt_display`, `ModItems.motor_desh` (no ported item or tag) |
| `ass.turretrichard` | `ModBlocks.turret_richard` | output `ModBlocks.turret_richard` is not ported; missing `ANY_PLASTIC.ingot`, `ModBlocks.crate_steel`, `ModItems.battery_pack`, `ModItems.crt_display`, `STEEL.shell`, `WEAPONSTEEL.mechanism` (no ported item or tag) |
| `ass.turrethoward` | `ModBlocks.turret_howard` | output `ModBlocks.turret_howard` is not ported; missing `ModBlocks.crate_steel`, `ModItems.battery_pack`, `ModItems.crt_display`, `ModItems.motor_desh`, `STEEL.pipe`, `WEAPONSTEEL.mechanism` (no ported item or tag) |
| `ass.maxwell` | `ModBlocks.turret_maxwell` | output `ModBlocks.turret_maxwell` is not ported; missing `ANY_RESISTANTALLOY.ingot`, `BIGMT.mechanism`, `ModItems.battery_pack`, `ModItems.crt_display`, `ModItems.magnetron`, `STEEL.pipe` (no ported item or tag) |
| `ass.fritz` | `ModBlocks.turret_fritz` | output `ModBlocks.turret_fritz` is not ported; missing `GUNMETAL.mechanism`, `ModItems.battery_pack`, `STEEL.pipe` (no ported item or tag) |
| `ass.arty` | `ModBlocks.turret_arty` | output `ModBlocks.turret_arty` is not ported; missing `ModBlocks.machine_radar`, `ModItems.battery_pack`, `ModItems.crt_display`, `ModItems.motor_desh`, `STEEL.pipe`, `WEAPONSTEEL.mechanism` (no ported item or tag) |
| `ass.himars` | `ModBlocks.turret_himars` | output `ModBlocks.turret_himars` is not ported; missing `ANY_PLASTIC.ingot`, `BIGMT.mechanism`, `ModBlocks.machine_radar`, `ModItems.battery_pack`, `ModItems.crt_display`, `ModItems.motor_desh` (no ported item or tag) |
| `ass.himarssmall` | `ModItems.ammo_himars` | output `ModItems.ammo_himars` is not ported; missing `ANY_HIGHEXPLOSIVE.ingot`, `ANY_PLASTIC.ingot`, `ModItems.rocket_fuel` (no ported item or tag) |
| `ass.himarssmallhe` | `ModItems.ammo_himars` | output `ModItems.ammo_himars` is not ported; missing `ANY_HIGHEXPLOSIVE.ingot`, `ANY_PLASTIC.ingot`, `ANY_PLASTICEXPLOSIVE.ingot`, `ModItems.rocket_fuel` (no ported item or tag) |
| `ass.himarssmallwp` | `ModItems.ammo_himars` | output `ModItems.ammo_himars` is not ported; missing `ANY_HIGHEXPLOSIVE.ingot`, `ANY_PLASTIC.ingot`, `ModItems.rocket_fuel`, `P_WHITE.ingot` (no ported item or tag) |
| `ass.himarssmalltb` | `ModItems.ammo_himars` | output `ModItems.ammo_himars` is not ported; missing `ANY_PLASTIC.ingot`, `Fluids.KEROSENE_REFORM.getDict`, `Fluids.PEROXIDE.getDict`, `ModItems.ball_tatb`, `ModItems.rocket_fuel` (no ported item or tag) |
| `ass.himarssmallnuke` | `ModItems.ammo_himars` | output `ModItems.ammo_himars` is not ported; missing `ANY_PLASTIC.ingot`, `ModItems.ball_tatb`, `ModItems.neutron_reflector`, `ModItems.rocket_fuel` (no ported item or tag) |
| `ass.himarssmalllava` | `ModItems.ammo_himars` | output `ModItems.ammo_himars` is not ported; missing `ANY_HARDPLASTIC.ingot`, `ModItems.ball_tatb`, `ModItems.rocket_fuel`, `VOLCANIC.gem` (no ported item or tag) |
| `ass.himarslarge` | `ModItems.ammo_himars` | output `ModItems.ammo_himars` is not ported; missing `ANY_HARDPLASTIC.ingot`, `ModItems.ball_tatb`, `ModItems.rocket_fuel` (no ported item or tag) |
| `ass.himarslargetb` | `ModItems.ammo_himars` | output `ModItems.ammo_himars` is not ported; missing `ANY_HARDPLASTIC.ingot`, `Fluids.KEROSENE_REFORM.getDict`, `Fluids.PEROXIDE.getDict`, `ModItems.ball_tatb`, `ModItems.rocket_fuel` (no ported item or tag) |

### missile parts
| `ass.missileassembly` | `ModItems.missile_assembly` | output `ModItems.missile_assembly` is not ported; missing `AL.shell`, `ANY_PLASTIC.ingot`, `ModItems.rocket_fuel`, `TI.shell` (no ported item or tag) |
| `ass.warheadhe1` | `ModItems.warhead_generic_small` | output `ModItems.warhead_generic_small` is not ported; missing `ModItems.ball_dynamite` (no ported item or tag) |
| `ass.warheadhe2` | `ModItems.warhead_generic_medium` | output `ModItems.warhead_generic_medium` is not ported; missing `ANY_HIGHEXPLOSIVE.ingot` (no ported item or tag) |
| `ass.warheadhe3` | `ModItems.warhead_generic_large` | output `ModItems.warhead_generic_large` is not ported; missing `ANY_HIGHEXPLOSIVE.ingot` (no ported item or tag) |
| `ass.warheadinc1` | `ModItems.warhead_incendiary_small` | output `ModItems.warhead_incendiary_small` is not ported; missing `ModItems.warhead_generic_small`, `P_RED.dust` (no ported item or tag) |
| `ass.warheadinc2` | `ModItems.warhead_incendiary_medium` | output `ModItems.warhead_incendiary_medium` is not ported; missing `ModItems.warhead_generic_medium`, `P_RED.dust` (no ported item or tag) |
| `ass.warheadinc3` | `ModItems.warhead_incendiary_large` | output `ModItems.warhead_incendiary_large` is not ported; missing `ModItems.warhead_generic_large`, `P_RED.dust` (no ported item or tag) |
| `ass.warheadcl1` | `ModItems.warhead_cluster_small` | output `ModItems.warhead_cluster_small` is not ported; missing `ModItems.pellet_cluster`, `ModItems.warhead_generic_small` (no ported item or tag) |
| `ass.warheadcl2` | `ModItems.warhead_cluster_medium` | output `ModItems.warhead_cluster_medium` is not ported; missing `ModItems.pellet_cluster`, `ModItems.warhead_generic_medium` (no ported item or tag) |
| `ass.warheadcl3` | `ModItems.warhead_cluster_large` | output `ModItems.warhead_cluster_large` is not ported; missing `ModItems.pellet_cluster`, `ModItems.warhead_generic_large` (no ported item or tag) |
| `ass.warheadbb1` | `ModItems.warhead_buster_small` | output `ModItems.warhead_buster_small` is not ported; missing `ANY_HIGHEXPLOSIVE.ingot`, `ModItems.warhead_generic_small` (no ported item or tag) |
| `ass.warheadbb2` | `ModItems.warhead_buster_medium` | output `ModItems.warhead_buster_medium` is not ported; missing `ANY_HIGHEXPLOSIVE.ingot`, `ModItems.warhead_generic_medium` (no ported item or tag) |
| `ass.warheadbb3` | `ModItems.warhead_buster_large` | output `ModItems.warhead_buster_large` is not ported; missing `ANY_HIGHEXPLOSIVE.ingot`, `ModItems.warhead_generic_large` (no ported item or tag) |
| `ass.warheadnuke` | `ModItems.warhead_nuclear` | output `ModItems.warhead_nuclear` is not ported; missing `ModItems.cordite`, `PB.plateCast`, `TI.plateCast` (no ported item or tag) |
| `ass.warheadthermonuke` | `ModItems.warhead_mirv` | output `ModItems.warhead_mirv` is not ported; missing `ModItems.ball_tatb`, `PB.plateCast`, `TI.plateCast` (no ported item or tag); fluid `inputFluids` not supported by the port recipe type |
| `ass.warheadvolcano` | `ModItems.warhead_volcano` | output `ModItems.warhead_volcano` is not ported; missing `ModBlocks.det_nuke`, `STEEL.plateCast`, `TI.plateCast` (no ported item or tag) |
| `ass.thrusternerva` | `ModItems.thruster_nuclear` | output `ModItems.thruster_nuclear` is not ported; missing `B.ingot`, `DURA.ingot`, `STEEL.pipe` (no ported item or tag) |
| `ass.stealthmissile` | `ModItems.missile_stealth` | output `ModItems.missile_stealth` is not ported; missing `ANY_HARDPLASTIC.ingot`, `ANY_HIGHEXPLOSIVE.ingot`, `KEY_BLACK`, `STEEL.bolt` (no ported item or tag) |
| `ass.shuttlemissile` | `ModItems.missile_shuttle` | output `ModItems.missile_shuttle` is not ported; missing `ANY_PLASTICEXPLOSIVE.ingot`, `FIBER.ingot`, `KEY_ANYPANE`, `KEY_ORANGE`, `ModItems.canister_full`, `ModItems.missile_generic`, `ModItems.missile_strong` (no ported item or tag) |
| `ass.launchpad` | `ModBlocks.launch_pad_large` | output `ModBlocks.launch_pad_large` is not ported; missing `ANY_CONCRETE.any`, `ANY_PLASTIC.ingot`, `ModBlocks.steel_scaffold`, `STEEL.plateCast` (no ported item or tag) |
| `ass.launchpadsilo` | `ModBlocks.launch_pad` | output `ModBlocks.launch_pad` is not ported; missing `ANY_CONCRETE.any`, `ANY_HARDPLASTIC.ingot`, `STEEL.plateWelded` (no ported item or tag) |

### custom missile thrusters
| `ass.mpt10kero` | `ModItems.mp_thruster_10_kerosene` | output `ModItems.mp_thruster_10_kerosene` is not ported; missing `ModItems.seg_10`, `STEEL.pipe` (no ported item or tag) |
| `ass.mpt10solid` | `ModItems.mp_thruster_10_solid` | output `ModItems.mp_thruster_10_solid` is not ported; missing `DURA.pipe`, `ModItems.seg_10` (no ported item or tag) |
| `ass.mpt10xenon` | `ModItems.mp_thruster_10_xenon` | output `ModItems.mp_thruster_10_xenon` is not ported; missing `DURA.plate`, `ModItems.arc_electrode`, `ModItems.seg_10` (no ported item or tag) |
| `ass.mpt15kero` | `ModItems.mp_thruster_15_kerosene` | output `ModItems.mp_thruster_15_kerosene` is not ported; missing `ModItems.seg_15`, `STEEL.pipe` (no ported item or tag) |
| `ass.mpt15kerodual` | `ModItems.mp_thruster_15_kerosene_dual` | output `ModItems.mp_thruster_15_kerosene_dual` is not ported; missing `ModItems.seg_15`, `STEEL.pipe` (no ported item or tag) |
| `ass.mpt15kerotriple` | `ModItems.mp_thruster_15_kerosene_triple` | output `ModItems.mp_thruster_15_kerosene_triple` is not ported; missing `ModItems.seg_15`, `STEEL.pipe` (no ported item or tag) |
| `ass.mpt15solid` | `ModItems.mp_thruster_15_solid` | output `ModItems.mp_thruster_15_solid` is not ported; missing `DURA.pipe`, `ModItems.seg_15` (no ported item or tag) |
| `ass.mpt15solid16` | `ModItems.mp_thruster_15_solid_hexdecuple` | output `ModItems.mp_thruster_15_solid_hexdecuple` is not ported; missing `DURA.pipe`, `ModItems.seg_15` (no ported item or tag) |
| `ass.mpt15hydro` | `ModItems.mp_thruster_15_hydrogen` | output `ModItems.mp_thruster_15_hydrogen` is not ported; missing `DESH.ingot`, `DURA.pipe`, `ModItems.seg_15` (no ported item or tag) |
| `ass.mpt15hydrodual` | `ModItems.mp_thruster_15_hydrogen_dual` | output `ModItems.mp_thruster_15_hydrogen_dual` is not ported; missing `DESH.ingot`, `DURA.pipe`, `ModItems.seg_15` (no ported item or tag) |
| `ass.mpt15bfshort` | `ModItems.mp_thruster_15_balefire_short` | output `ModItems.mp_thruster_15_balefire_short` is not ported; missing `BIGMT.plate`, `DURA.pipe`, `ModItems.seg_15`, `W.plateCast` (no ported item or tag) |
| `ass.mpt15bf` | `ModItems.mp_thruster_15_balefire` | output `ModItems.mp_thruster_15_balefire` is not ported; missing `BIGMT.plate`, `DURA.pipe`, `ModItems.seg_15`, `W.plateCast` (no ported item or tag) |
| `ass.mpt15bflarge` | `ModItems.mp_thruster_15_balefire_large` | output `ModItems.mp_thruster_15_balefire_large` is not ported; missing `BIGMT.plate`, `DURA.pipe`, `ModItems.seg_15`, `W.plateCast` (no ported item or tag) |
| `ass.mpt20kero` | `ModItems.mp_thruster_20_kerosene` | output `ModItems.mp_thruster_20_kerosene` is not ported; missing `ModItems.seg_20`, `STEEL.pipe` (no ported item or tag) |
| `ass.mpt20kerodual` | `ModItems.mp_thruster_20_kerosene_dual` | output `ModItems.mp_thruster_20_kerosene_dual` is not ported; missing `ModItems.seg_20`, `STEEL.pipe` (no ported item or tag) |
| `ass.mpt20kerotriple` | `ModItems.mp_thruster_20_kerosene_triple` | output `ModItems.mp_thruster_20_kerosene_triple` is not ported; missing `ModItems.seg_20`, `STEEL.pipe` (no ported item or tag) |
| `ass.mpt20solid` | `ModItems.mp_thruster_20_solid` | output `ModItems.mp_thruster_20_solid` is not ported; missing `DURA.pipe`, `ModItems.seg_20` (no ported item or tag) |
| `ass.mpt20solidmulti` | `ModItems.mp_thruster_20_solid_multi` | output `ModItems.mp_thruster_20_solid_multi` is not ported; missing `DURA.pipe`, `ModItems.seg_20` (no ported item or tag) |
| `ass.mpt20solidmultier` | `ModItems.mp_thruster_20_solid_multier` | output `ModItems.mp_thruster_20_solid_multier` is not ported; missing `DURA.pipe`, `ModItems.seg_20` (no ported item or tag) |

### custom missile fuselages
| `ass.mpf10kero` | `ModItems.mp_fuselage_10_kerosene` | output `ModItems.mp_fuselage_10_kerosene` is not ported; missing `ModItems.seg_10` (no ported item or tag) |
| `ass.mpf10kerolong` | `ModItems.mp_fuselage_10_long_kerosene` | output `ModItems.mp_fuselage_10_long_kerosene` is not ported; missing `ModItems.seg_10` (no ported item or tag) |
| `ass.mpf10solid` | `ModItems.mp_fuselage_10_solid` | output `ModItems.mp_fuselage_10_solid` is not ported; missing `ModItems.seg_10` (no ported item or tag) |
| `ass.mpf10solidlong` | `ModItems.mp_fuselage_10_long_solid` | output `ModItems.mp_fuselage_10_long_solid` is not ported; missing `ModItems.seg_10` (no ported item or tag) |
| `ass.mpf10xenon` | `ModItems.mp_fuselage_10_xenon` | output `ModItems.mp_fuselage_10_xenon` is not ported; missing `ModItems.seg_10` (no ported item or tag) |
| `ass.mpf1015kero` | `ModItems.mp_fuselage_10_15_kerosene` | output `ModItems.mp_fuselage_10_15_kerosene` is not ported; missing `ModItems.seg_10`, `ModItems.seg_15` (no ported item or tag) |
| `ass.mpf1015solid` | `ModItems.mp_fuselage_10_15_solid` | output `ModItems.mp_fuselage_10_15_solid` is not ported; missing `ModItems.seg_10`, `ModItems.seg_15` (no ported item or tag) |
| `ass.mpf1015hydro` | `ModItems.mp_fuselage_10_15_hydrogen` | output `ModItems.mp_fuselage_10_15_hydrogen` is not ported; missing `ModItems.seg_10`, `ModItems.seg_15` (no ported item or tag) |
| `ass.mpf1015bf` | `ModItems.mp_fuselage_10_15_balefire` | output `ModItems.mp_fuselage_10_15_balefire` is not ported; missing `BIGMT.plate`, `ModItems.seg_10`, `ModItems.seg_15` (no ported item or tag) |
| `ass.mpf15kero` | `ModItems.mp_fuselage_15_kerosene` | output `ModItems.mp_fuselage_15_kerosene` is not ported; missing `ModItems.seg_15` (no ported item or tag) |
| `ass.mpf15solid` | `ModItems.mp_fuselage_15_solid` | output `ModItems.mp_fuselage_15_solid` is not ported; missing `ModItems.seg_15` (no ported item or tag) |
| `ass.mpf15hydro` | `ModItems.mp_fuselage_15_hydrogen` | output `ModItems.mp_fuselage_15_hydrogen` is not ported; missing `ModItems.seg_15` (no ported item or tag) |
| `ass.mpf1520kero` | `ModItems.mp_fuselage_15_20_kerosene` | output `ModItems.mp_fuselage_15_20_kerosene` is not ported; missing `ModItems.seg_15`, `ModItems.seg_20` (no ported item or tag) |
| `ass.mpf1520solid` | `ModItems.mp_fuselage_15_20_solid` | output `ModItems.mp_fuselage_15_20_solid` is not ported; missing `ModItems.seg_15`, `ModItems.seg_20` (no ported item or tag) |

### custom missile warheads
| `ass.mpw10he` | `ModItems.mp_warhead_10_he` | output `ModItems.mp_warhead_10_he` is not ported; missing `ANY_HIGHEXPLOSIVE.ingot`, `ModItems.seg_10` (no ported item or tag) |
| `ass.mpw10inc` | `ModItems.mp_warhead_10_incendiary` | output `ModItems.mp_warhead_10_incendiary` is not ported; missing `ANY_HIGHEXPLOSIVE.ingot`, `ModItems.seg_10`, `P_RED.dust` (no ported item or tag) |
| `ass.mpw10bus` | `ModItems.mp_warhead_10_buster` | output `ModItems.mp_warhead_10_buster` is not ported; missing `ANY_HIGHEXPLOSIVE.ingot`, `ModItems.seg_10`, `WEAPONSTEEL.plate` (no ported item or tag) |
| `ass.mpw10nukesmall` | `ModItems.mp_warhead_10_nuclear` | output `ModItems.mp_warhead_10_nuclear` is not ported; missing `ANY_HIGHEXPLOSIVE.ingot`, `ModItems.neutron_reflector`, `ModItems.seg_10`, `WEAPONSTEEL.plate` (no ported item or tag) |
| `ass.mpw10nukelarge` | `ModItems.mp_warhead_10_nuclear_large` | output `ModItems.mp_warhead_10_nuclear_large` is not ported; missing `ANY_HIGHEXPLOSIVE.ingot`, `ModItems.neutron_reflector`, `ModItems.seg_10`, `WEAPONSTEEL.plate` (no ported item or tag) |
| `ass.mpw10taint` | `ModItems.mp_warhead_10_taint` | output `ModItems.mp_warhead_10_taint` is not ported; missing `Fluids.WATZ.getDict`, `ModBlocks.det_cord`, `ModItems.powder_magic`, `ModItems.seg_10` (no ported item or tag) |
| `ass.mpw10cloud` | `ModItems.mp_warhead_10_cloud` | output `ModItems.mp_warhead_10_cloud` is not ported; missing `ModBlocks.det_cord`, `ModItems.powder_magic`, `ModItems.seg_10` (no ported item or tag) |
| `ass.mpw15he` | `ModItems.mp_warhead_15_he` | output `ModItems.mp_warhead_15_he` is not ported; missing `ANY_HIGHEXPLOSIVE.ingot`, `ModItems.seg_15` (no ported item or tag) |
| `ass.mpw15inc` | `ModItems.mp_warhead_15_incendiary` | output `ModItems.mp_warhead_15_incendiary` is not ported; missing `ANY_HIGHEXPLOSIVE.ingot`, `ModItems.seg_15`, `P_RED.dust` (no ported item or tag) |
| `ass.mpw15nuke` | `ModItems.mp_warhead_15_nuclear` | output `ModItems.mp_warhead_15_nuclear` is not ported; missing `ModItems.ball_tatb`, `ModItems.neutron_reflector`, `ModItems.seg_15`, `WEAPONSTEEL.plate` (no ported item or tag) |
| `ass.mpw15n2` | `ModItems.mp_warhead_15_n2` | output `ModItems.mp_warhead_15_n2` is not ported; missing `ModItems.ball_tatb`, `ModItems.seg_15`, `WEAPONSTEEL.plate` (no ported item or tag) |
| `ass.mpw15bf` | `ModItems.mp_warhead_15_balefire` | output `ModItems.mp_warhead_15_balefire` is not ported; missing `ANY_HIGHEXPLOSIVE.ingot`, `ModItems.egg_balefire_shard`, `ModItems.neutron_reflector`, `ModItems.powder_magic`, `ModItems.seg_15`, `WEAPONSTEEL.plate` (no ported item or tag) |

### ammo
| `ass.50bmgsm` | `ModItems.ammo_standard[BMG]` | output `ModItems.ammo_standard[BMG]` is not ported; missing `ANY_SMOKELESS.dust`, `ModItems.casing`, `STAR.ingot` (no ported item or tag) |
| `ass.50bmgbypass` | `ModItems.ammo_secret[BMG]` | output `ModItems.ammo_secret[BMG]` is not ported; missing `ANY_SMOKELESS.dust`, `ModItems.black_diamond`, `ModItems.casing`, `ModItems.item_secret` (no ported item or tag) |
| `chem.shellchlorine` | `ModItems.ammo_arty` | output `ModItems.ammo_arty` is not ported; missing `ANY_PLASTIC.ingot`, `ModItems.ammo_arty` (no ported item or tag); fluid `inputFluids` not supported by the port recipe type |
| `ass.shellphosgene` | `ModItems.ammo_arty` | output `ModItems.ammo_arty` is not ported; missing `ANY_PLASTIC.ingot`, `ModItems.ammo_arty` (no ported item or tag); fluid `inputFluids` not supported by the port recipe type |
| `ass.shellmustard` | `ModItems.ammo_arty` | output `ModItems.ammo_arty` is not ported; missing `ANY_PLASTIC.ingot`, `ModItems.ammo_arty` (no ported item or tag); fluid `inputFluids` not supported by the port recipe type |

### space
| `ass.launchpadsoyuz` | `ModBlocks.launchpad_soyuz` | output `ModBlocks.launchpad_soyuz` is not ported; missing `ANY_HARDPLASTIC.ingot`, `ANY_RESISTANTALLOY.plateWelded`, `ModBlocks.concrete_rebar`, `STEEL.plateWelded` (no ported item or tag) |
| `ass.launchpadlambda` | `ModBlocks.launchpad_lambda` | output `ModBlocks.launchpad_lambda` is not ported; missing `ModBlocks.concrete_rebar`, `ModItems.drive`, `ModItems.motor_bismuth`, `STEEL.plateWelded` (no ported item or tag) |
| `ass.satdock` | `ModBlocks.sat_dock` | output `ModBlocks.sat_dock` is not ported; missing `ANY_HARDPLASTIC.ingot`, `ANY_RESISTANTALLOY.ingot` (no ported item or tag) |
| `ass.alclad` | `ModItems.part_generic[ALCLAD]` | output `ModItems.part_generic[ALCLAD]` is not ported |
| `ass.titaniumconstruction` | `ModItems.part_generic[ALCLAD]` | output `ModItems.part_generic[ALCLAD]` is not ported; missing `ANY_PLASTIC.ingot` (no ported item or tag) |
| `ass.soyuz` | `ModItems.missile_soyuz` | output `ModItems.missile_soyuz` is not ported; missing `ModItems.drive`, `ModItems.part_generic`, `ModItems.rocket_fuel`, `ModItems.thruster_medium`, `ModItems.thruster_small`, `RUBBER.ingot`, `TI.shell` (no ported item or tag) |
| `ass.lander` | `ModItems.missile_soyuz_lander` | output `ModItems.missile_soyuz_lander` is not ported; missing `AL.shell`, `ModItems.drive`, `ModItems.part_generic`, `ModItems.rocket_fuel`, `ModItems.thruster_small`, `RUBBER.ingot` (no ported item or tag) |
| `ass.lambdarocket` | `ModItems.missile_lambda` | output `ModItems.missile_lambda` is not ported; missing `ModItems.drive`, `ModItems.ingot_tungsten_carbide`, `ModItems.part_generic`, `ModItems.rocket_fuel` (no ported item or tag) |
| `ass.spacelab` | `ModItems.satellite[SCIENCE]` | output `ModItems.satellite[SCIENCE]` is not ported; missing `AL.shell`, `ModItems.part_generic`, `ModItems.photo_panel` (no ported item or tag) |
| `ass.sensorrelay` | `ModItems.satellite[SCIENCE_SENSOR]` | output `ModItems.satellite[SCIENCE_SENSOR]` is not ported; missing `AL.shell`, `ModItems.coil_gold`, `ModItems.part_generic` (no ported item or tag) |
| `ass.0gassembler` | `ModItems.satellite[SCIENCE_ASSEMBLER]` | output `ModItems.satellite[SCIENCE_ASSEMBLER]` is not ported; missing `AL.shell`, `ANY_BISMOIDBRONZE.plateCast`, `ModItems.motor_bismuth`, `ModItems.part_generic`, `PURG.billet` (no ported item or tag) |
| `ass.spysat` | `ModItems.satellite[SPY]` | output `ModItems.satellite[SPY]` is not ported; missing `AL.shell`, `ModItems.part_generic`, `ModItems.photo_panel` (no ported item or tag) |
| `ass.scansat` | `ModItems.satellite[SCANNER]` | output `ModItems.satellite[SCANNER]` is not ported; missing `AL.shell`, `GOLD.wireDense`, `ModItems.part_generic`, `ModItems.photo_panel` (no ported item or tag) |
| `ass.radarsat` | `ModItems.satellite[RADAR]` | output `ModItems.satellite[RADAR]` is not ported; missing `GOLD.plateCast`, `ModItems.magnetron`, `ModItems.part_generic`, `ModItems.photo_panel` (no ported item or tag) |
| `ass.astrominer` | `ModItems.satellite[MINER_ASTRO]` | output `ModItems.satellite[MINER_ASTRO]` is not ported; missing `BIGMT.plateCast`, `ModItems.motor_bismuth`, `ModItems.part_generic`, `ModItems.photo_panel`, `ModItems.thruster_medium` (no ported item or tag) |
| `ass.lunarminer` | `ModItems.satellite[MINER_LUNAR]` | output `ModItems.satellite[MINER_LUNAR]` is not ported; missing `BIGMT.plateCast`, `ModItems.motor_bismuth`, `ModItems.part_generic`, `ModItems.photo_panel`, `ModItems.thruster_medium` (no ported item or tag) |
| `ass.orbitallaser` | `ModItems.satellite[PRECISION_LASER]` | output `ModItems.satellite[PRECISION_LASER]` is not ported; missing `ModItems.battery_pack`, `ModItems.crystal_redstone`, `ModItems.part_generic`, `ModItems.photo_panel`, `WEAPONSTEEL.shell` (no ported item or tag) |
| `ass.deathray` | `ModItems.satellite[DEATH_RAY]` | output `ModItems.satellite[DEATH_RAY]` is not ported; missing `EMERALD.gem`, `ModItems.battery_pack`, `ModItems.part_generic`, `PURG.billet`, `WEAPONSTEEL.shell` (no ported item or tag) |
| `ass.xenrelay` | `ModItems.satellite[XENIUM_RESONATOR]` | output `ModItems.satellite[XENIUM_RESONATOR]` is not ported; missing `GOLD.plateCast`, `ModItems.crystal_xen`, `ModItems.part_generic`, `ModItems.photo_panel` (no ported item or tag) |
| `ass.relaysat` | `ModItems.satellite[RELAY]` | output `ModItems.satellite[RELAY]` is not ported; missing `AL.shell`, `ModItems.part_generic`, `ModItems.photo_panel` (no ported item or tag) |
| `ass.detectorsat` | `ModItems.satellite[DETECTOR]` | output `ModItems.satellite[DETECTOR]` is not ported; missing `BSCCO.wireDense`, `GOLD.plateCast`, `ModItems.part_generic`, `ModItems.photo_panel` (no ported item or tag) |
| `ass.rayscansat` | `ModItems.satellite[RAY_SCAN]` | output `ModItems.satellite[RAY_SCAN]` is not ported; missing `BIGMT.shell`, `ModItems.part_generic`, `ModItems.photo_panel`, `SBD.wireDense` (no ported item or tag) |
| `ass.asat` | `ModItems.satellite[ASAT]` | output `ModItems.satellite[ASAT]` is not ported; missing `BIGMT.shell`, `ModItems.part_generic`, `ModItems.satellite`, `PURG.billet` (no ported item or tag) |
| `ass.asatmissile` | `ModItems.satellite[ASAT_AMMO]` | output `ModItems.satellite[ASAT_AMMO]` is not ported; missing `ANY_HIGHEXPLOSIVE.ingot`, `ModItems.part_generic`, `ModItems.rocket_fuel`, `WEAPONSTEEL.shell` (no ported item or tag) |
| `ass.satlink` | `ModBlocks.machine_satlink` | output `ModBlocks.machine_satlink` is not ported; missing `ModBlocks.steel_scaffold`, `ModItems.magnetron` (no ported item or tag) |
| `ass.trackingradar` | `ModBlocks.machine_tracking_radar` | output `ModBlocks.machine_tracking_radar` is not ported; missing `ANY_CONCRETE.any`, `ANY_RESISTANTALLOY.plateCast`, `ModItems.drive`, `ModItems.magnetron`, `WEAPONSTEEL.mechanism` (no ported item or tag) |
| `ass.nitra` | `ModItems.casing[SHOTSHELL]` | output `ModItems.casing[SHOTSHELL]` is not ported; missing `ModItems.nitra` (no ported item or tag) |
| `ass.emptypackage` | `ModItems.fluid_pack_empty` | output `ModItems.fluid_pack_empty` is not ported; missing `ANY_PLASTIC.ingot` (no ported item or tag) |
| `ass.digimemer` | `Mekanism machine block` | conditional on `GeneralConfig.enableMekanismChanges` and Mekanism being loaded; output (Mekanism machine block) and inputs `BIGMT.plateCast`, `CU.plateWelded`, `ModItems.motor_bismuth`, `ModItems.wire_dense` are not ported |

### Fluid package loop

`ass.package<fluid>` and `ass.unpackage<fluid>` are registered for every fluid in
`Fluids.getInNiceOrder()` that has a container (roughly 90 pairs in 1.7.10). Skipped: every pair needs
`inputFluids`/`outputFluids` (32,000 mB) and the `fluid_pack_empty`/`fluid_pack_full` items, none of which
are ported or representable in `hbm:assembly`.

## Test changes

`AssemblyGameTests` hard-coded the old set of five recipes in four places; the assertions were updated to
the new set of eight (the test methods themselves are unchanged):

* `menuKeepsOriginalSlotsAndShortSyncData`: copper's index is now 3 of 8 available recipes.
* `recipesMatchPositionallyWithCounts`: total recipe count 5 -> 8.
* `blueprintPoolGatesTheStoredRecipe`: the first available recipe is now `machine_assembly_machine`.
* `recipeCyclingIsDeterministicAndResetsProgress`: first/second cycled recipes are now
  `machine_assembly_machine` / `machine_shredder`; the progress part explicitly selects `plate_copper`
  before ticking, and the menu button check expects index 3.

New tests in `AssemblyDataGameTests` (package `com.hbm.port.machine.assembly`) verify that the three new
JSONs load, carry the original values, match the exact positional grid and counts, that the five
pre-existing plate recipes still work, and that documented skipped recipes stay absent.

Verification from `port-1.20.1`:

```
.\gradlew.bat build runGameTestServer --console=plain
...
========= 255 GAME TESTS COMPLETE ======================
All 255 required tests passed :)
...
BUILD SUCCESSFUL
```

255 = the 251 pre-existing tests plus the 4 new `AssemblyDataGameTests`. The tail is saved in
`merge/assembly2/TEST_OUTPUT.txt`. No lang entries were needed: this slice adds no items or blocks.
