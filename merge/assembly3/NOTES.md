# Assembly recipes batch 3 (assembly3) -- NOTES

Worktree `wt-assembly3`, branch `port/assembly3`. Project `port-1.20.1`.
Originals: `src/main/java/com/hbm/inventory/recipes/AssemblyMachineRecipes.java` (360 static `register` sites, lines 67-1155, incl. two loop templates at 1137/1139).

- Already ported before this batch: 27 (unchanged files)
- Added by this batch: 140 -> `port-1.20.1/src/main/resources/data/hbm/recipes/assembly/` (type `hbm:assembly`, exact duration/power/counts from the original)
- Skipped: 193 (every remaining entry; reason per row below)
- Total `hbm:assembly` recipes after batch: 167

Existence rule: normal (non-`Ex`) inputs and the output must resolve in the port -- a registered `hbm:` item/block id (port lang registry), a vanilla item, or a `forge:` tag defined in `port-1.20.1/src/main/resources/data/forge/tags/items` (plus Forge-default `forge:ingots/iron|gold` already used by existing recipes). Ingredient representation follows prior slices: port tag when one exists, otherwise the single port item (e.g. `DESH.ingot()` -> `hbm:ingot_desh`, `DURA.plate()` -> `hbm:plate_dura_steel`), otherwise a member-item ingredient array for `ANY_*` groups.

## Added (140)

| Original recipe (line) | File in `data/hbm/recipes/assembly/` | Output | Duration | Power | Pool/group | Notes |
|---|---|---|---|---|---|---|
| `ass.plateschrab` (74) | `plate_schrabidium.json` | `hbm:plate_schrabidium` x1 | 60 | 100 | pool `alt.plates`, group `autoswitch.plates` | -- |
| `ass.platecmb` (75) | `plate_combine_steel.json` | `hbm:plate_combine_steel` x1 | 60 | 100 | pool `alt.plates`, group `autoswitch.plates` | -- |
| `ass.plategunmetal` (76) | `plate_gunmetal.json` | `hbm:plate_gunmetal` x1 | 60 | 100 | pool `alt.plates`, group `autoswitch.plates` | -- |
| `ass.plateweaponsteel` (77) | `plate_weaponsteel.json` | `hbm:plate_weaponsteel` x1 | 60 | 100 | pool `alt.plates`, group `autoswitch.plates` | -- |
| `ass.platesaturnite` (78) | `plate_saturnite.json` | `hbm:plate_saturnite` x1 | 60 | 100 | pool `alt.plates`, group `autoswitch.plates` | -- |
| `ass.platedura` (79) | `plate_dura_steel.json` | `hbm:plate_dura_steel` x1 | 60 | 100 | pool `alt.plates`, group `autoswitch.plates` | -- |
| `ass.platemixed` (81) | `plate_mixed.json` | `hbm:plate_mixed` x4 | 50 | 100 | -- | -- |
| `ass.dalekanium` (83) | `plate_dalekanium.json` | `hbm:plate_dalekanium` x1 | 200 | 100 | -- | -- |
| `ass.platedesh` (85) | `plate_desh.json` | `hbm:plate_desh` x4 | 200 | 100 | -- | -- |
| `ass.firecloth` (120) | `asbestos_cloth.json` | `hbm:asbestos_cloth` x4 | 50 | 100 | -- | -- |
| `ass.filtercoal` (122) | `filter_coal.json` | `hbm:filter_coal` x1 | 50 | 100 | -- | -- |
| `ass.chipBismoid` (129) | `circuit_chip_bismoid.json` | `hbm:circuit_chip_bismoid` x1 | 100 | 1500 | -- | -- |
| `ass.atomicClock` (133) | `circuit_atomic_clock.json` | `hbm:circuit_atomic_clock` x1 | 300 | 1000 | -- | -- |
| `ass.analogAlt` (137) | `circuit_analog.json` | `hbm:circuit_analog` x1 | 200 | 250 | pool `alt..circuit` | setupNamed not represented |
| `ass.factorioChip` (139) | `circuit_basic.json` | `hbm:circuit_basic` x1 | 300 | 20000 | pool `alt..circuit` | setupNamed not represented |
| `ass.atomicClockAlt` (141) | `circuit_atomic_clock_alt.json` | `hbm:circuit_atomic_clock` x4 | 300 | 20000 | pool `alt..circuit` | setupNamed not represented |
| `ass.reactorcore` (153) | `reactor_core.json` | `hbm:reactor_core` x1 | 100 | 100 | -- | -- |
| `ass.thermoelement` (155) | `thermo_element.json` | `hbm:thermo_element` x1 | 60 | 100 | -- | -- |
| `ass.thermoelementsilicon` (157) | `thermo_element_silicon.json` | `hbm:thermo_element` x1 | 60 | 100 | -- | -- |
| `ass.rtgunit` (159) | `rtg_unit.json` | `hbm:rtg_unit` x1 | 100 | 100 | -- | -- |
| `ass.magnetron` (161) | `magnetron.json` | `hbm:magnetron` x1 | 40 | 100 | -- | -- |
| `ass.protoreactor` (168) | `dysfunctional_reactor.json` | `hbm:dysfunctional_reactor` x1 | 200 | 100 | -- | -- |
| `ass.partberyl` (188) | `part_beryllium.json` | `hbm:part_beryllium` x8 | 40 | 100 | group `autoswitch.cyclotron` | -- |
| `ass.partcoal` (190) | `part_carbon.json` | `hbm:part_carbon` x8 | 40 | 100 | group `autoswitch.cyclotron` | -- |
| `ass.partcop` (192) | `part_copper.json` | `hbm:part_copper` x8 | 40 | 100 | group `autoswitch.cyclotron` | -- |
| `ass.partplut` (194) | `part_plutonium.json` | `hbm:part_plutonium` x8 | 40 | 100 | group `autoswitch.cyclotron` | -- |
| `ass.cmbtile` (198) | `cmb_brick.json` | `hbm:cmb_brick` x8 | 100 | 100 | -- | -- |
| `ass.cmbbrick` (200) | `cmb_brick_reinforced.json` | `hbm:cmb_brick_reinforced` x8 | 100 | 100 | -- | -- |
| `ass.precass` (273) | `machine_precass.json` | `hbm:machine_precass` x1 | 1200 | 100 | -- | ex-alt dropped |
| `ass.centrifuge` (279) | `machine_centrifuge.json` | `hbm:machine_centrifuge` x1 | 200 | 100 | -- | ex-alt dropped |
| `ass.gascent` (282) | `machine_gascent.json` | `hbm:machine_gascent` x1 | 400 | 100 | -- | ex-alt dropped; 528 pool dropped |
| `ass.acidizer` (289) | `machine_crystallizer.json` | `hbm:machine_crystallizer` x1 | 200 | 100 | -- | ex-alt dropped |
| `ass.electrolyzer` (292) | `machine_electrolyser.json` | `hbm:machine_electrolyser` x1 | 200 | 100 | -- | ex-alt dropped |
| `ass.pumpjack` (301) | `machine_pumpjack.json` | `hbm:machine_pumpjack` x1 | 400 | 100 | -- | ex-alt dropped; 528 pool dropped |
| `ass.fracker` (305) | `machine_fracking_tower.json` | `hbm:machine_fracking_tower` x1 | 600 | 100 | -- | ex-alt dropped; 528 pool dropped |
| `ass.flarestack` (309) | `machine_flare.json` | `hbm:machine_flare` x1 | 100 | 100 | -- | ex-alt dropped; 528 pool dropped |
| `ass.refinery` (313) | `machine_refinery.json` | `hbm:machine_refinery` x1 | 200 | 100 | -- | ex-alt dropped |
| `ass.coker` (323) | `machine_coker.json` | `hbm:machine_coker` x1 | 200 | 100 | -- | ex-alt dropped; 528 pool dropped |
| `ass.reformer` (330) | `machine_catalytic_reformer.json` | `hbm:machine_catalytic_reformer` x1 | 200 | 100 | -- | ex-alt dropped; 528 pool dropped |
| `ass.liquefactor` (342) | `machine_liquefactor.json` | `hbm:machine_liquefactor` x1 | 200 | 100 | -- | ex-alt dropped |
| `ass.solidifier` (345) | `machine_solidifier.json` | `hbm:machine_solidifier` x1 | 200 | 100 | -- | ex-alt dropped |
| `ass.radar` (392) | `machine_radar.json` | `hbm:machine_radar` x1 | 300 | 100 | -- | ex-alt dropped |
| `ass.radarlarge` (395) | `machine_radar_large.json` | `hbm:machine_radar_large` x1 | 400 | 100 | -- | ex-alt dropped |
| `ass.assemfac` (403) | `machine_assembly_factory.json` | `hbm:machine_assembly_factory` x1 | 400 | 100 | -- | ex-alt dropped |
| `ass.combustiongen` (414) | `machine_combustion_engine.json` | `hbm:machine_combustion_engine` x1 | 300 | 100 | -- | ex-alt dropped |
| `ass.pistonsetsteel` (417) | `piston_set_steel.json` | `hbm:piston_set_steel` x1 | 200 | 100 | -- | -- |
| `ass.cirnox` (525) | `machine_zirnox.json` | `hbm:machine_zirnox` x1 | 600 | 100 | -- | ex-alt dropped |
| `ass.rbmk` (528) | `rbmk_blank.json` | `hbm:rbmk_blank` x1 | 100 | 100 | -- | ex-alt dropped; 528 pool dropped |
| `ass.rbmkautoloader` (532) | `rbmk_autoloader.json` | `hbm:rbmk_autoloader` x1 | 100 | 100 | -- | ex-alt dropped; 528 pool dropped |
| `ass.pwrcontrol` (541) | `pwr_control.json` | `hbm:pwr_control` x4 | 200 | 500 | -- | ex-alt dropped |
| `ass.pwrchannel` (544) | `pwr_channel.json` | `hbm:pwr_channel` x4 | 200 | 500 | -- | ex-alt dropped |
| `ass.pwrreflector` (554) | `pwr_reflector.json` | `hbm:pwr_reflector` x4 | 200 | 500 | -- | ex-alt dropped |
| `ass.pwrreflectoralt` (557) | `pwr_reflector_alt.json` | `hbm:pwr_reflector` x4 | 200 | 500 | -- | ex-alt dropped |
| `ass.pwrcasing` (560) | `pwr_casing.json` | `hbm:pwr_casing` x4 | 200 | 500 | -- | ex-alt dropped |
| `ass.pwrcontroller` (563) | `pwr_controller.json` | `hbm:pwr_controller` x1 | 200 | 500 | -- | ex-alt dropped |
| `ass.pwrport` (566) | `pwr_port.json` | `hbm:pwr_port` x4 | 200 | 500 | -- | ex-alt dropped |
| `ass.fusionblanket` (582) | `fusion_component.json` | `hbm:fusion_component` x4 | 100 | 100 | -- | ex-alt dropped; 528 pool dropped |
| `ass.overdrive1` (631) | `upgrade_overdrive_1.json` | `hbm:upgrade_overdrive_1` x1 | 200 | 100 | -- | -- |
| `ass.overdrive2` (633) | `upgrade_overdrive_2.json` | `hbm:upgrade_overdrive_2` x1 | 600 | 100 | -- | -- |
| `ass.overdrive3` (635) | `upgrade_overdrive_3.json` | `hbm:upgrade_overdrive_3` x1 | 1200 | 100 | -- | -- |
| `ass.clusterpellets` (646) | `pellet_cluster.json` | `hbm:pellet_cluster` x1 | 50 | 100 | -- | -- |
| `ass.buckshot` (648) | `pellet_buckshot.json` | `hbm:pellet_buckshot` x1 | 50 | 100 | -- | -- |
| `ass.gadget` (654) | `nuke_gadget.json` | `hbm:nuke_gadget` x1 | 300 | 100 | -- | 528 pool dropped |
| `ass.littleboy` (657) | `nuke_boy.json` | `hbm:nuke_boy` x1 | 300 | 100 | -- | 528 pool dropped |
| `ass.fatman` (660) | `nuke_man.json` | `hbm:nuke_man` x1 | 300 | 100 | -- | 528 pool dropped |
| `ass.ivymike` (663) | `nuke_mike.json` | `hbm:nuke_mike` x1 | 600 | 100 | -- | 528 pool dropped |
| `ass.tsarbomba` (666) | `nuke_tsar.json` | `hbm:nuke_tsar` x1 | 1200 | 100 | -- | 528 pool dropped |
| `ass.fleija` (672) | `nuke_fleija.json` | `hbm:nuke_fleija` x1 | 300 | 100 | -- | 528 pool dropped |
| `ass.solinium` (675) | `nuke_solinium.json` | `hbm:nuke_solinium` x1 | 300 | 100 | -- | 528 pool dropped |
| `ass.balefirebomb` (681) | `nuke_fstbmb.json` | `hbm:nuke_fstbmb` x1 | 400 | 100 | -- | 528 pool dropped |
| `ass.customnuke` (684) | `nuke_custom.json` | `hbm:nuke_custom` x1 | 300 | 100 | -- | 528 pool dropped |
| `ass.wiring` (699) | `gadget_wireing.json` | `hbm:gadget_wireing` x1 | 200 | 100 | -- | -- |
| `ass.core1` (701) | `gadget_core.json` | `hbm:gadget_core` x1 | 1200 | 100 | -- | -- |
| `ass.boyshield` (703) | `boy_shielding.json` | `hbm:boy_shielding` x1 | 200 | 100 | -- | -- |
| `ass.boytarget` (705) | `boy_target.json` | `hbm:boy_target` x1 | 200 | 100 | -- | -- |
| `ass.boybullet` (707) | `boy_bullet.json` | `hbm:boy_bullet` x1 | 200 | 100 | -- | -- |
| `ass.boypropellant` (709) | `boy_propellant.json` | `hbm:boy_propellant` x1 | 200 | 100 | -- | -- |
| `ass.manigniter` (713) | `man_igniter.json` | `hbm:man_igniter` x1 | 200 | 100 | -- | -- |
| `ass.mancore` (715) | `man_core.json` | `hbm:man_core` x1 | 1200 | 100 | -- | -- |
| `ass.mikecore` (717) | `mike_core.json` | `hbm:mike_core` x1 | 1200 | 100 | -- | -- |
| `ass.mikecooler` (722) | `mike_cooling_unit.json` | `hbm:mike_cooling_unit` x1 | 300 | 100 | -- | -- |
| `ass.fleijacore` (726) | `fleija_core.json` | `hbm:fleija_core` x1 | 600 | 100 | -- | -- |
| `ass.fleijacharge` (728) | `fleija_propellant.json` | `hbm:fleija_propellant` x1 | 300 | 100 | -- | -- |
| `ass.soliniumigniter` (730) | `solinium_igniter.json` | `hbm:solinium_igniter` x1 | 200 | 100 | -- | -- |
| `ass.soliniumcharge` (734) | `solinium_propellant.json` | `hbm:solinium_propellant` x1 | 300 | 100 | -- | -- |
| `ass.himarssmall` (768) | `ammo_himars_standard.json` | `hbm:ammo_himars_standard` x1 | 100 | 100 | -- | -- |
| `ass.himarssmallwp` (772) | `ammo_himars_standard_wp.json` | `hbm:ammo_himars_standard_wp` x1 | 100 | 100 | -- | -- |
| `ass.himarssmallnuke` (776) | `ammo_himars_standard_mini_nuke.json` | `hbm:ammo_himars_standard_mini_nuke` x1 | 100 | 100 | -- | -- |
| `ass.himarssmalllava` (778) | `ammo_himars_standard_lava.json` | `hbm:ammo_himars_standard_lava` x1 | 100 | 100 | -- | -- |
| `ass.himarslarge` (780) | `ammo_himars_single.json` | `hbm:ammo_himars_single` x1 | 200 | 100 | -- | -- |
| `ass.missileassembly` (786) | `missile_assembly.json` | `hbm:missile_assembly` x1 | 200 | 100 | -- | -- |
| `ass.warheadhe1` (788) | `warhead_generic_small.json` | `hbm:warhead_generic_small` x1 | 100 | 100 | -- | -- |
| `ass.warheadhe2` (790) | `warhead_generic_medium.json` | `hbm:warhead_generic_medium` x1 | 200 | 100 | -- | -- |
| `ass.warheadhe3` (792) | `warhead_generic_large.json` | `hbm:warhead_generic_large` x1 | 400 | 100 | -- | -- |
| `ass.warheadinc1` (794) | `warhead_incendiary_small.json` | `hbm:warhead_incendiary_small` x1 | 100 | 100 | -- | -- |
| `ass.warheadinc2` (796) | `warhead_incendiary_medium.json` | `hbm:warhead_incendiary_medium` x1 | 200 | 100 | -- | -- |
| `ass.warheadinc3` (798) | `warhead_incendiary_large.json` | `hbm:warhead_incendiary_large` x1 | 400 | 100 | -- | -- |
| `ass.warheadcl1` (800) | `warhead_cluster_small.json` | `hbm:warhead_cluster_small` x1 | 100 | 100 | -- | -- |
| `ass.warheadcl2` (802) | `warhead_cluster_medium.json` | `hbm:warhead_cluster_medium` x1 | 200 | 100 | -- | -- |
| `ass.warheadcl3` (804) | `warhead_cluster_large.json` | `hbm:warhead_cluster_large` x1 | 400 | 100 | -- | -- |
| `ass.warheadbb1` (806) | `warhead_buster_small.json` | `hbm:warhead_buster_small` x1 | 100 | 100 | -- | -- |
| `ass.warheadbb2` (808) | `warhead_buster_medium.json` | `hbm:warhead_buster_medium` x1 | 200 | 100 | -- | -- |
| `ass.warheadbb3` (810) | `warhead_buster_large.json` | `hbm:warhead_buster_large` x1 | 400 | 100 | -- | -- |
| `ass.warheadnuke` (812) | `warhead_nuclear.json` | `hbm:warhead_nuclear` x1 | 400 | 100 | -- | 528 pool dropped |
| `ass.thrusternerva` (821) | `thruster_nuclear.json` | `hbm:thruster_nuclear` x1 | 600 | 100 | -- | -- |
| `ass.launchpadsilo` (829) | `launch_pad.json` | `hbm:launch_pad` x1 | 200 | 100 | -- | -- |
| `ass.mpt10kero` (833) | `mp_thruster_10_kerosene.json` | `hbm:mp_thruster_10_kerosene` x1 | 100 | 100 | -- | -- |
| `ass.mpt10xenon` (837) | `mp_thruster_10_xenon.json` | `hbm:mp_thruster_10_xenon` x1 | 100 | 100 | -- | -- |
| `ass.mpt15kero` (839) | `mp_thruster_15_kerosene.json` | `hbm:mp_thruster_15_kerosene` x1 | 200 | 100 | -- | -- |
| `ass.mpt15kerodual` (841) | `mp_thruster_15_kerosene_dual.json` | `hbm:mp_thruster_15_kerosene_dual` x1 | 200 | 100 | -- | -- |
| `ass.mpt15kerotriple` (843) | `mp_thruster_15_kerosene_triple.json` | `hbm:mp_thruster_15_kerosene_triple` x1 | 200 | 100 | -- | -- |
| `ass.mpt20kero` (859) | `mp_thruster_20_kerosene.json` | `hbm:mp_thruster_20_kerosene` x1 | 400 | 100 | -- | -- |
| `ass.mpt20kerodual` (861) | `mp_thruster_20_kerosene_dual.json` | `hbm:mp_thruster_20_kerosene_dual` x1 | 400 | 100 | -- | -- |
| `ass.mpt20kerotriple` (863) | `mp_thruster_20_kerosene_triple.json` | `hbm:mp_thruster_20_kerosene_triple` x1 | 400 | 100 | -- | -- |
| `ass.mpf10kero` (873) | `mp_fuselage_10_kerosene.json` | `hbm:mp_fuselage_10_kerosene` x1 | 100 | 100 | -- | -- |
| `ass.mpf10kerolong` (875) | `mp_fuselage_10_long_kerosene.json` | `hbm:mp_fuselage_10_long_kerosene` x1 | 100 | 100 | -- | -- |
| `ass.mpf10solid` (877) | `mp_fuselage_10_solid.json` | `hbm:mp_fuselage_10_solid` x1 | 100 | 100 | -- | -- |
| `ass.mpf10solidlong` (879) | `mp_fuselage_10_long_solid.json` | `hbm:mp_fuselage_10_long_solid` x1 | 100 | 100 | -- | -- |
| `ass.mpf10xenon` (881) | `mp_fuselage_10_xenon.json` | `hbm:mp_fuselage_10_xenon` x1 | 100 | 100 | -- | -- |
| `ass.mpf1015kero` (883) | `mp_fuselage_10_15_kerosene.json` | `hbm:mp_fuselage_10_15_kerosene` x1 | 200 | 100 | -- | -- |
| `ass.mpf1015solid` (885) | `mp_fuselage_10_15_solid.json` | `hbm:mp_fuselage_10_15_solid` x1 | 200 | 100 | -- | -- |
| `ass.mpf1015hydro` (887) | `mp_fuselage_10_15_hydrogen.json` | `hbm:mp_fuselage_10_15_hydrogen` x1 | 200 | 100 | -- | -- |
| `ass.mpf1015bf` (889) | `mp_fuselage_10_15_balefire.json` | `hbm:mp_fuselage_10_15_balefire` x1 | 200 | 100 | -- | -- |
| `ass.mpf15kero` (891) | `mp_fuselage_15_kerosene.json` | `hbm:mp_fuselage_15_kerosene` x1 | 200 | 100 | -- | -- |
| `ass.mpf15solid` (893) | `mp_fuselage_15_solid.json` | `hbm:mp_fuselage_15_solid` x1 | 200 | 100 | -- | -- |
| `ass.mpf15hydro` (895) | `mp_fuselage_15_hydrogen.json` | `hbm:mp_fuselage_15_hydrogen` x1 | 200 | 100 | -- | -- |
| `ass.mpf1520kero` (897) | `mp_fuselage_15_20_kerosene.json` | `hbm:mp_fuselage_15_20_kerosene` x1 | 400 | 100 | -- | -- |
| `ass.mpf1520solid` (899) | `mp_fuselage_15_20_solid.json` | `hbm:mp_fuselage_15_20_solid` x1 | 400 | 100 | -- | -- |
| `ass.mpw10he` (903) | `mp_warhead_10_he.json` | `hbm:mp_warhead_10_he` x1 | 100 | 100 | -- | -- |
| `ass.mpw10inc` (905) | `mp_warhead_10_incendiary.json` | `hbm:mp_warhead_10_incendiary` x1 | 100 | 100 | -- | -- |
| `ass.mpw10bus` (907) | `mp_warhead_10_buster.json` | `hbm:mp_warhead_10_buster` x1 | 100 | 100 | -- | -- |
| `ass.mpw10nukesmall` (909) | `mp_warhead_10_nuclear.json` | `hbm:mp_warhead_10_nuclear` x1 | 200 | 100 | -- | 528 pool dropped |
| `ass.mpw10nukelarge` (912) | `mp_warhead_10_nuclear_large.json` | `hbm:mp_warhead_10_nuclear_large` x1 | 200 | 100 | -- | 528 pool dropped |
| `ass.mpw15he` (919) | `mp_warhead_15_he.json` | `hbm:mp_warhead_15_he` x1 | 200 | 100 | -- | -- |
| `ass.mpw15inc` (921) | `mp_warhead_15_incendiary.json` | `hbm:mp_warhead_15_incendiary` x1 | 200 | 100 | -- | -- |
| `ass.mpw15nuke` (923) | `mp_warhead_15_nuclear.json` | `hbm:mp_warhead_15_nuclear` x1 | 400 | 100 | -- | 528 pool dropped |
| `ass.mpw15n2` (926) | `mp_warhead_15_n2.json` | `hbm:mp_warhead_15_n2` x1 | 400 | 100 | -- | 528 pool dropped |
| `ass.mpw15bf` (929) | `mp_warhead_15_balefire.json` | `hbm:mp_warhead_15_balefire` x1 | 400 | 100 | -- | 528 pool dropped |
| `ass.satdock` (957) | `sat_dock.json` | `hbm:sat_dock` x1 | 100 | 5000 | -- | -- |
| `ass.emptypackage` (1130) | `fluid_pack_empty.json` | `hbm:fluid_pack_empty` x1 | 40 | 100 | -- | -- |

## Skipped (193)

| Original recipe (line) | Reason |
|---|---|
| `ass.exsteelplating` (91) | output: item_expensive STEEL_PLATING -> item_expensive_steel_plating missing |
| `ass.exheavyframe` (93) | output: item_expensive HEAVY_FRAME -> item_expensive_heavy_frame missing |
| `ass.excircuit` (95) | fluid input/output not representable in hbm:assembly serializer: in=new FluidStack(Fluids.SULFURIC_ACID, 1_000) out=None |
| `ass.exleadplating` (98) | fluid input/output not representable in hbm:assembly serializer: in=new FluidStack(Fluids.LUBRICANT, 1_000) out=None |
| `ass.exferroplating` (101) | fluid input/output not representable in hbm:assembly serializer: in=new FluidStack(Fluids.UNSATURATEDS, 1_000) out=None |
| `ass.excomputer` (104) | fluid input/output not representable in hbm:assembly serializer: in=new FluidStack(Fluids.PERFLUOROMETHYL, 2_000) out=None |
| `ass.bronzetubes` (107) | fluid input/output not representable in hbm:assembly serializer: in=new FluidStack(Fluids.PERFLUOROMETHYL_COLD, 4_000) out=new FluidStack(Fluids.PERFLUOROMETHYL, 4_000) |
| `ass.explastic` (111) | fluid input/output not representable in hbm:assembly serializer: in=new FluidStack(Fluids.SOLVENT, 1_000) out=None |
| `ass.exgold` (114) | output: item_expensive GOLD_DUST -> item_expensive_gold_dust missing |
| `ass.chipQuantum` (131) | input: BSCCO.wireDense(): no dense wire |
| `ass.flashdrive` (145) | output: drive FLASH_EMPTY -> drive_flash_empty missing |
| `ass.diskdrive` (147) | output: drive DISK_EMPTY -> drive_disk_empty missing |
| `ass.centrifugetower` (151) | output centrifuge_element is documented creative-only (no recipe) by Parts2GameTests.documentedAbsentContentStaysAbsent, which is outside the allowed edit scope; run 1 failed that single test with this recipe present, so it is kept absent |
| `ass.titaniumdrill` (163) | input: DURA.plateCast(): no cast plate |
| `ass.entanglementkit` (165) | fluid input/output not representable in hbm:assembly serializer: in=new FluidStack(Fluids.XENON, 8_000) out=None |
| `ass.pilepabe` (173) | output: pile_rod RA226BE -> pile_rod_ra226be missing |
| `ass.pilepobe` (175) | output: pile_rod PO210BE -> pile_rod_po210be missing |
| `ass.pilezr` (177) | output: pile_rod ZR -> pile_rod_zr missing |
| `ass.pilenu` (179) | output: pile_rod NU -> pile_rod_nu missing |
| `ass.pilethorium` (181) | output: pile_rod THORIUM -> pile_rod_thorium missing |
| `ass.partlith` (186) | output: ModItems.part_lithium not in port registry (lang) |
| `ass.sealframe` (202) | output: ModBlocks.seal_frame -> seal_frame not in port registry |
| `ass.sealcontroller` (204) | output: ModBlocks.seal_controller -> seal_controller not in port registry |
| `ass.yellowbarrel` (208) | output: ModBlocks.yellow_barrel -> yellow_barrel not in port registry |
| `ass.vitrifiedbarrel` (210) | output: ModBlocks.vitrified_barrel -> vitrified_barrel not in port registry |
| `ass.vaultdoor` (214) | output: ModBlocks.vault_door -> vault_door not in port registry |
| `ass.blastdoor` (216) | input: DURA.bolt(): no bolt tag/item |
| `ass.firedoor` (218) | output: ModBlocks.fire_door -> fire_door not in port registry |
| `ass.seal` (220) | output: ModBlocks.transition_seal -> transition_seal not in port registry |
| `ass.slidingdoor` (222) | output: ModBlocks.sliding_blast_door -> sliding_blast_door not in port registry |
| `ass.vehicledoor` (224) | output: ModBlocks.large_vehicle_door -> large_vehicle_door not in port registry |
| `ass.waterdoor` (226) | output: ModBlocks.water_door -> water_door not in port registry |
| `ass.qedoor` (228) | output: ModBlocks.qe_containment -> qe_containment not in port registry |
| `ass.queslidingdoor` (230) | output: ModBlocks.qe_sliding_door -> qe_sliding_door not in port registry |
| `ass.roundairlock` (232) | output: ModBlocks.round_airlock_door -> round_airlock_door not in port registry |
| `ass.secureaccess` (234) | output: ModBlocks.secure_access_door -> secure_access_door not in port registry |
| `ass.slidingseal` (236) | output: ModBlocks.sliding_seal_door -> sliding_seal_door not in port registry |
| `ass.silohatch` (238) | output: ModBlocks.silo_hatch -> silo_hatch not in port registry |
| `ass.silohatchlarge` (240) | output: ModBlocks.silo_hatch_large -> silo_hatch_large not in port registry |
| `ass.cargodoor` (242) | output: ModBlocks.cargo_door -> cargo_door not in port registry |
| `ass.capnuka` (245) | output: block_cap NUKA -> block_cap_nuka missing |
| `ass.capquantum` (247) | output: block_cap QUANTUM -> block_cap_quantum missing |
| `ass.capsparkle` (249) | output: block_cap SPARKLE -> block_cap_sparkle missing |
| `ass.caprad` (251) | output: block_cap RAD -> block_cap_rad missing |
| `ass.capfritz` (253) | output: block_cap FRITZ -> block_cap_fritz missing |
| `ass.capkorl` (255) | output: block_cap KORL -> block_cap_korl missing |
| `ass.chemplant` (264) | input: CU.pipe(): no copper pipe item |
| `ass.chemplantAlt` (267) | input: CU.pipe(): no copper pipe item |
| `ass.purex` (270) | input: RUBBER.pipe(): no rubber pipe item |
| `ass.sal9000` (276) | output: ModBlocks.machine_supercomputer -> machine_supercomputer not in port registry |
| `ass.arcfurnace` (286) | input: ModBlocks.machine_transformer -> machine_transformer not in port registry |
| `ass.rtg` (295) | output: ModBlocks.machine_rtg -> machine_rtg not in port registry |
| `ass.derrick` (297) | output: ModBlocks.machine_well -> machine_well not in port registry |
| `ass.crackingtower` (316) | input: ModBlocks.steel_scaffold -> steel_scaffold not in port registry |
| `ass.radiolysis` (320) | output: ModBlocks.machine_radiolysis -> machine_radiolysis not in port registry |
| `ass.vaccumrefinery` (327) | output: ModBlocks.machine_vacuum_distill -> machine_vacuum_distill not in port registry |
| `ass.hydrotreater` (334) | output: ModBlocks.machine_hydrotreater -> machine_hydrotreater not in port registry |
| `ass.pyrooven` (338) | input: CU.pipe(): no copper pipe item |
| `ass.compactcompressor` (351) | input: CU.pipe(): no copper pipe item |
| `ass.epress` (354) | input: part_generic PISTON_HYDRAULIC -> part_generic_piston_hydraulic missing |
| `ass.fel` (357) | input: battery_pack BATTERY_LITHIUM -> battery_pack_battery_lithium missing; part_generic GLASS_POLARIZED -> part_generic_glass_polarized missing |
| `ass.silex` (360) | input: ModBlocks.glass_quartz -> glass_quartz not in port registry |
| `ass.slopper` (385) | output: ModBlocks.machine_ore_slopper -> machine_ore_slopper not in port registry |
| `ass.mininglaser` (387) | output: ModBlocks.machine_mining_laser -> machine_mining_laser not in port registry |
| `ass.teleporter` (390) | output: ModBlocks.machine_teleporter -> machine_teleporter not in port registry |
| `ass.forcefield` (398) | input: ModItems.upgrade_radius not in port registry (lang); ModItems.upgrade_health not in port registry (lang); ModBlocks.machine_transformer -> machine_transformer not in port registry |
| `ass.strandcaster` (400) | output: ModBlocks.machine_strand_caster -> machine_strand_caster not in port registry |
| `ass.chemfac` (406) | output: ModBlocks.machine_chemical_factory -> machine_chemical_factory not in port registry |
| `ass.pistonsetdura` (419) | input: DURA.bolt(): no bolt tag/item |
| `ass.pistonsetdesh` (421) | input: DURA.pipe(): no dura_steel pipe item |
| `ass.pistonsetstar` (423) | input: STAR.ingot(): no tag forge:ingots/starmetal / item ingot_starmetal; DURA.pipe(): no dura_steel pipe item |
| `ass.turbofan` (425) | input: DURA.pipe(): no dura_steel pipe item |
| `ass.gasturbine` (428) | output: ModBlocks.machine_turbinegas -> machine_turbinegas not in port registry |
| `ass.hephaestus` (431) | output: ModBlocks.machine_hephaestus -> machine_hephaestus not in port registry |
| `ass.iturbine` (434) | input: DURA.pipe(): no dura_steel pipe item |
| `ass.leviturbine` (437) | output: ModBlocks.machine_chungus -> machine_chungus not in port registry |
| `ass.radgen` (440) | output: ModBlocks.machine_radgen -> machine_radgen not in port registry |
| `ass.hpcondenser` (445) | input: ANY_RESISTANTALLOY.plateWelded(): no cast/welded resistant plate in port; fluid-dict item Fluids.LUBRICANT.getDict(1_000) |
| `ass.capacitorgold` (450) | output: battery_pack CAPACITOR_GOLD -> battery_pack_capacitor_gold missing |
| `ass.capacitorniobium` (453) | output: battery_pack CAPACITOR_NIOBIUM -> battery_pack_capacitor_niobium missing |
| `ass.capacitortantalum` (456) | output: battery_pack CAPACITOR_TANTALUM -> battery_pack_capacitor_tantalum missing |
| `ass.capacitorbismuth` (459) | output: battery_pack CAPACITOR_BISMUTH -> battery_pack_capacitor_bismuth missing |
| `ass.capacitorspark` (463) | fluid input/output not representable in hbm:assembly serializer: in=new FluidStack(Fluids.PERFLUOROMETHYL_COLD, 8_000) out=new FluidStack(Fluids.PERFLUOROMETHYL, 8_000) |
| `ass.bigasstank` (475) | input: ANY_RESISTANTALLOY.plateWelded(): no cast/welded resistant plate in port; ModBlocks.steel_scaffold -> steel_scaffold not in port registry |
| `ass.orbus` (478) | input: ANY_RESISTANTALLOY.plateWelded(): no cast/welded resistant plate in port; BIGMT.plateCast(): no cast plate; BSCCO.wireDense(): no dense wire |
| `ass.cyclotron` (483) | input: battery_pack BATTERY_LITHIUM -> battery_pack_battery_lithium missing; ND.wireDense(): no dense wire |
| `ass.beamline` (486) | output: ModBlocks.pa_beamline -> pa_beamline not in port registry |
| `ass.rfc` (490) | output: ModBlocks.pa_rfc -> pa_rfc not in port registry |
| `ass.quadrupole` (494) | output: ModBlocks.pa_quadrupole -> pa_quadrupole not in port registry |
| `ass.dipole` (498) | output: ModBlocks.pa_dipole -> pa_dipole not in port registry |
| `ass.source` (502) | output: ModBlocks.pa_source -> pa_source not in port registry |
| `ass.detector` (506) | output: ModBlocks.pa_detector -> pa_detector not in port registry |
| `ass.pagold` (510) | output: pa_coil GOLD -> pa_coil_gold missing |
| `ass.panbti` (511) | output: pa_coil NIOBIUM -> pa_coil_niobium missing |
| `ass.pabscco` (512) | output: pa_coil BSCCO -> pa_coil_bscco missing |
| `ass.pachlorophyte` (513) | output: pa_coil CHLOROPHYTE -> pa_coil_chlorophyte missing |
| `ass.exposurechamber` (514) | input: battery_pack CAPACITOR_TANTALUM -> battery_pack_capacitor_tantalum missing; ModBlocks.glass_quartz -> glass_quartz not in port registry |
| `ass.pileblock` (520) | output: ModBlocks.pile_brick -> pile_brick not in port registry |
| `ass.pwrfuel` (538) | input: ZR.plateWelded(): no welded plate |
| `ass.pwrheatsink` (551) | input: BIGMT.plateCast(): no cast plate |
| `ass.pwrneutronsource` (569) | input: ZR.plateWelded(): no welded plate |
| `ass.fusioncore` (574) | input: ANY_RESISTANTALLOY.plateWelded(): no cast/welded resistant plate in port; drive FLASH_PARTICLESIM -> drive_flash_particlesim missing |
| `ass.fusionbscco` (578) | input: BSCCO.wireDense(): no dense wire; CU.pipe(): no copper pipe item |
| `ass.fusionpipes` (586) | input: CU.pipe(): no copper pipe item |
| `ass.fusionklystron` (591) | input: ANY_RESISTANTALLOY.plateCast(): no cast/welded resistant plate in port; BSCCO.wireDense(): no dense wire |
| `ass.fusioncollector` (594) | input: ANY_RESISTANTALLOY.plateCast(): no cast/welded resistant plate in port |
| `ass.fusionbreeder` (597) | input: ANY_RESISTANTALLOY.plateCast(): no cast/welded resistant plate in port |
| `ass.fusionboiler` (600) | input: ANY_RESISTANTALLOY.plateCast(): no cast/welded resistant plate in port |
| `ass.fusionmhdt` (603) | input: ANY_RESISTANTALLOY.plateWelded(): no cast/welded resistant plate in port; ANY_BISMOIDBRONZE.plateCast(): no cast bismoid-bronze plate; SBD.wireDense(): no dense wire |
| `ass.fusioncoupler` (607) | input: ANY_RESISTANTALLOY.plateWelded(): no cast/welded resistant plate in port; BSCCO.wireDense(): no dense wire |
| `ass.fusionplasmaforge` (610) | input: ANY_RESISTANTALLOY.plateWelded(): no cast/welded resistant plate in port; BSCCO.wireDense(): no dense wire; ANY_BISMOIDBRONZE.plateCast(): no cast bismoid-bronze plate |
| `ass.watzrod` (616) | output: ModBlocks.watz_element -> watz_element not in port registry |
| `ass.watzcooler` (620) | output: ModBlocks.watz_cooler -> watz_cooler not in port registry |
| `ass.watzcasing` (624) | output: ModBlocks.watz_end -> watz_end not in port registry |
| `ass.chopper` (640) | output: ModItems.spawn_chopper not in port registry (lang) |
| `ass.ballsotron` (642) | output: ModItems.spawn_worm not in port registry (lang) |
| `ass.minenaval` (652) | input: ANY_PLASTICEXPLOSIVE.ingot(): ingot_semtex/ingot_c4 not ported |
| `ass.ninadidnothingwrong` (669) | input: ModItems.ingot_euphemium not in port registry (lang) |
| `ass.n2mine` (678) | input: MAGTUNG.wireFine(): no fine wire |
| `ass.levibomb` (687) | output: ModBlocks.float_bomb -> float_bomb not in port registry |
| `ass.endobomb` (689) | output: ModBlocks.therm_endo -> therm_endo not in port registry |
| `ass.exobomb` (691) | output: ModBlocks.therm_exo -> therm_exo not in port registry |
| `ass.explosivelenses1` (695) | input: ModBlocks.det_cord -> det_cord not in port registry |
| `ass.explosivelenses2` (697) | input: ANY_PLASTICEXPLOSIVE.ingot(): ingot_semtex/ingot_c4 not ported |
| `ass.boyigniter` (711) | input: DURA.plateCast(): no cast plate |
| `ass.mikedeut` (719) | fluid input/output not representable in hbm:assembly serializer: in=new FluidStack(Fluids.DEUTERIUM, 10_000) out=None |
| `ass.fleijaigniter` (724) | input: SA326.wireFine(): no fine wire |
| `ass.soliniumcore` (732) | input: EUPH.nugget(): no nugget |
| `ass.turretchekhov` (738) | input: battery_pack BATTERY_LEAD -> battery_pack_battery_lead missing; GUNMETAL.mechanism(): no mechanism items in port; ModBlocks.crate_iron -> crate_iron not in port registry |
| `ass.turretfriendly` (741) | input: battery_pack BATTERY_LEAD -> battery_pack_battery_lead missing; GUNMETAL.mechanism(): no mechanism items in port; ModBlocks.crate_iron -> crate_iron not in port registry |
| `ass.turretjeremy` (744) | input: battery_pack BATTERY_LEAD -> battery_pack_battery_lead missing; WEAPONSTEEL.mechanism(): no mechanism items in port; ModBlocks.crate_steel -> crate_steel not in port registry |
| `ass.turrettauon` (747) | input: battery_pack CAPACITOR_NIOBIUM -> battery_pack_capacitor_niobium missing; BIGMT.mechanism(): no mechanism items in port |
| `ass.turretrichard` (750) | input: battery_pack BATTERY_LEAD -> battery_pack_battery_lead missing; WEAPONSTEEL.mechanism(): no mechanism items in port; ModBlocks.crate_steel -> crate_steel not in port registry |
| `ass.turrethoward` (753) | input: battery_pack BATTERY_LEAD -> battery_pack_battery_lead missing; WEAPONSTEEL.mechanism(): no mechanism items in port; ModBlocks.crate_steel -> crate_steel not in port registry |
| `ass.maxwell` (756) | input: battery_pack CAPACITOR_NIOBIUM -> battery_pack_capacitor_niobium missing; BIGMT.mechanism(): no mechanism items in port |
| `ass.fritz` (759) | input: battery_pack BATTERY_LEAD -> battery_pack_battery_lead missing; GUNMETAL.mechanism(): no mechanism items in port |
| `ass.arty` (762) | input: battery_pack BATTERY_LITHIUM -> battery_pack_battery_lithium missing; WEAPONSTEEL.mechanism(): no mechanism items in port |
| `ass.himars` (765) | input: battery_pack BATTERY_LITHIUM -> battery_pack_battery_lithium missing; BIGMT.mechanism(): no mechanism items in port |
| `ass.himarssmallhe` (770) | input: ANY_PLASTICEXPLOSIVE.ingot(): ingot_semtex/ingot_c4 not ported |
| `ass.himarssmalltb` (774) | input: fluid-dict item Fluids.KEROSENE_REFORM.getDict(1_000); fluid-dict item Fluids.PEROXIDE.getDict(1_000) |
| `ass.himarslargetb` (782) | input: fluid-dict item Fluids.KEROSENE_REFORM.getDict(1_000); fluid-dict item Fluids.PEROXIDE.getDict(1_000) |
| `ass.warheadthermonuke` (815) | fluid input/output not representable in hbm:assembly serializer: in=new FluidStack(Fluids.DEUTERIUM, 4_000) out=None |
| `ass.warheadvolcano` (819) | input: ModBlocks.det_nuke -> det_nuke not in port registry |
| `ass.stealthmissile` (823) | output: ModItems.missile_stealth not in port registry (lang) |
| `ass.shuttlemissile` (825) | output: ModItems.missile_shuttle not in port registry (lang) |
| `ass.launchpad` (827) | input: ModBlocks.steel_scaffold -> steel_scaffold not in port registry |
| `ass.mpt10solid` (835) | input: DURA.pipe(): no dura_steel pipe item |
| `ass.mpt15solid` (845) | input: DURA.pipe(): no dura_steel pipe item |
| `ass.mpt15solid16` (847) | input: DURA.pipe(): no dura_steel pipe item |
| `ass.mpt15hydro` (849) | input: DURA.pipe(): no dura_steel pipe item |
| `ass.mpt15hydrodual` (851) | input: DURA.pipe(): no dura_steel pipe item |
| `ass.mpt15bfshort` (853) | input: DURA.pipe(): no dura_steel pipe item |
| `ass.mpt15bf` (855) | input: DURA.pipe(): no dura_steel pipe item |
| `ass.mpt15bflarge` (857) | input: DURA.pipe(): no dura_steel pipe item |
| `ass.mpt20solid` (865) | input: DURA.pipe(): no dura_steel pipe item |
| `ass.mpt20solidmulti` (867) | input: DURA.pipe(): no dura_steel pipe item |
| `ass.mpt20solidmultier` (869) | input: DURA.pipe(): no dura_steel pipe item |
| `ass.mpw10taint` (915) | input: ModBlocks.det_cord -> det_cord not in port registry; fluid-dict item Fluids.WATZ.getDict(1_000) |
| `ass.mpw10cloud` (917) | input: ModBlocks.det_cord -> det_cord not in port registry |
| `ass.50bmgsm` (934) | output: ModItems.ammo_standard meta=EnumAmmo.BMG50_SM.ordinal() variant missing/unmapped |
| `ass.50bmgbypass` (937) | output: ModItems.ammo_secret meta=EnumAmmoSecret.BMG50_BLACK.ordinal() variant missing/unmapped |
| `chem.shellchlorine` (940) | fluid input/output not representable in hbm:assembly serializer: in=new FluidStack(Fluids.CHLORINE, 4_000) out=None |
| `ass.shellphosgene` (943) | fluid input/output not representable in hbm:assembly serializer: in=new FluidStack(Fluids.PHOSGENE, 4_000) out=None |
| `ass.shellmustard` (946) | fluid input/output not representable in hbm:assembly serializer: in=new FluidStack(Fluids.MUSTARDGAS, 4_000) out=None |
| `ass.launchpadsoyuz` (951) | output: ModBlocks.launchpad_soyuz -> launchpad_soyuz not in port registry |
| `ass.launchpadlambda` (954) | output: ModBlocks.launchpad_lambda -> launchpad_lambda not in port registry |
| `ass.alclad` (960) | output: part_generic ALCLAD -> part_generic_alclad missing |
| `ass.titaniumconstruction` (962) | output: part_generic ALCLAD -> part_generic_alclad missing |
| `ass.soyuz` (965) | output: ModItems.missile_soyuz not in port registry (lang) |
| `ass.lander` (974) | input: part_generic LDE -> part_generic_lde missing; drive FLASH_FLIGHTSIM -> drive_flash_flightsim missing |
| `ass.lambdarocket` (982) | input: part_generic ALCLAD -> part_generic_alclad missing; drive DISK_FLIGHTDATA_PROCESSED -> drive_disk_flightdata_processed missing |
| `ass.spacelab` (989) | input: part_generic LDE -> part_generic_lde missing |
| `ass.sensorrelay` (996) | input: part_generic LDE -> part_generic_lde missing |
| `ass.0gassembler` (1004) | input: ANY_BISMOIDBRONZE.plateCast(): no cast bismoid-bronze plate; PURG.billet(): no billet item; part_generic LDE -> part_generic_lde missing |
| `ass.spysat` (1011) | input: part_generic GLASS_POLARIZED -> part_generic_glass_polarized missing; part_generic LDE -> part_generic_lde missing |
| `ass.scansat` (1018) | input: part_generic LDE -> part_generic_lde missing |
| `ass.radarsat` (1025) | input: part_generic LDE -> part_generic_lde missing |
| `ass.astrominer` (1032) | input: BIGMT.plateCast(): no cast plate; part_generic LDE -> part_generic_lde missing |
| `ass.lunarminer` (1039) | input: BIGMT.plateCast(): no cast plate; part_generic LDE -> part_generic_lde missing |
| `ass.orbitallaser` (1046) | input: WEAPONSTEEL.shell(): no shell; battery_pack CAPACITOR_TANTALUM -> battery_pack_capacitor_tantalum missing; part_generic LDE -> part_generic_lde missing |
| `ass.deathray` (1053) | input: WEAPONSTEEL.shell(): no shell; PURG.billet(): no billet item; battery_pack CAPACITOR_BISMUTH -> battery_pack_capacitor_bismuth missing; part_generic LDE -> part_generic_lde missing |
| `ass.xenrelay` (1060) | input: ModItems.crystal_xen not in port registry (lang); part_generic LDE -> part_generic_lde missing |
| `ass.relaysat` (1067) | input: part_generic LDE -> part_generic_lde missing |
| `ass.detectorsat` (1073) | input: BSCCO.wireDense(): no dense wire; part_generic LDE -> part_generic_lde missing |
| `ass.rayscansat` (1080) | input: BIGMT.shell(): no shell; SBD.wireDense(): no dense wire; part_generic LDE -> part_generic_lde missing |
| `ass.asat` (1088) | input: BIGMT.shell(): no shell; PURG.billet(): no billet item; part_generic LDE -> part_generic_lde missing |
| `ass.asatmissile` (1094) | input: WEAPONSTEEL.shell(): no shell; part_generic ALCLAD -> part_generic_alclad missing |
| `ass.satlink` (1101) | output: ModBlocks.machine_satlink -> machine_satlink not in port registry |
| `ass.trackingradar` (1106) | output: ModBlocks.machine_tracking_radar -> machine_tracking_radar not in port registry |
| `ass.nitra` (1114) | chance output (ChanceOutputMulti) not representable as single output |
| `ass.package*` loop template (1137) | fluid input/output not representable in hbm:assembly serializer: in=new FluidStack(type, 32_000) out=None |
| `ass.unpackage*` loop template (1139) | fluid input/output not representable in hbm:assembly serializer: in=None out=new FluidStack(type, 32_000) |
| `ass.digimemer` (1147) | conditional Mekanism block output (Loader.isModLoaded Mekanism); output not in port |

## Already ported before this batch (27, untouched)

| Original recipe | Existing file |
|---|---|
| `ass.plateiron` | `plate_iron.json` |
| `ass.plategold` | `plate_gold.json` |
| `ass.platetitanium` | `plate_titanium.json` |
| `ass.platealu` | `plate_aluminium.json` |
| `ass.platesteel` | `plate_steel.json` |
| `ass.platelead` | `plate_lead.json` |
| `ass.platecopper` | `plate_copper.json` |
| `ass.platebismuth` | `plate_bismuth.json` |
| `ass.hazcloth` | `hazcloth.json` |
| `ass.chip` | `part_circuit_chip.json` |
| `ass.shredder` | `machine_shredder.json` |
| `ass.assembler` | `machine_assembly_machine.json` |
| `ass.compressor` | `machine_compressor.json` |
| `ass.excavator` | `machine_excavator.json` |
| `ass.drillsteel` | `drillbit_steel.json` |
| `ass.drillsteeldiamond` | `drillbit_steel_diamond.json` |
| `ass.drilldura` | `drillbit_hss.json` |
| `ass.drillduradiamond` | `drillbit_hss_diamond.json` |
| `ass.drilldesh` | `drillbit_desh.json` |
| `ass.drilldeshdiamond` | `drillbit_desh_diamond.json` |
| `ass.drilltc` | `drillbit_tcalloy.json` |
| `ass.drilltcdiamond` | `drillbit_tcalloy_diamond.json` |
| `ass.drillferro` | `drillbit_ferro.json` |
| `ass.drillferrodiamond` | `drillbit_ferro_diamond.json` |
| `ass.dieselgen` | `machine_diesel.json` |
| `ass.tank` | `machine_fluidtank.json` |
| `ass.pwrheatex` | `pwr_heatex.json` |

## Deviations / representation notes

- **Fluids:** `hbm:assembly` (`AssemblyRecipe.Serializer`) has no fluid fields, so recipes with a normal fluid input/output are skipped even where the fluid exists in the port (see skip rows naming the fluid and exact amount). Only `inputFluidsEx` on otherwise fluid-less recipes does not block porting (precedent: existing `pwr_heatex`).
- **Expensive alternates (`inputItemsEx`):** not representable in `hbm:assembly`; ported recipes with an ex alternate carry only the normal inputs (precedent: existing `machine_shredder`/`machine_compressor`). 28 added recipes are flagged `ex-alt dropped` above.
- **528 pools:** `setPools528(...)` recipes are only registered in the original when `enable528` is on (default off); following the assembly-factory precedent (`warhead_mirv`, `fusion_blanket`), they are ported with no `pool` field. Flagged `528 pool dropped` above.
- **`setupNamed`:** no serializer field exists; `ass.analogAlt`, `ass.factorioChip`, `ass.atomicClockAlt` are ported with their exact pool `alt..circuit` (original `POOL_PREFIX_ALT + ".circuit"`) and no named flag.
- **`ANY_*` groups narrowed to port members:** `ANY_PLASTIC.ingot/dust` -> `[ingot_polymer, ingot_bakelite]` / `[powder_polymer, powder_bakelite]` (precedent `drillbit_hss`); `ANY_HARDPLASTIC.ingot` -> `[ingot_pc, ingot_pvc]`; `ANY_BISMOID.nugget` -> `[nugget_bismuth, nugget_arsenic]`; `ANY_BISMOIDBRONZE.ingot` -> `[ingot_bismuth_bronze, ingot_arsenic_bronze]`; `ANY_HIGHEXPLOSIVE.ingot` -> `[ball_tnt, ball_tatb]`; `ANY_RESISTANTALLOY.ingot` -> tag `forge:ingots/tcalloy` (precedent `drillbit_ferro`); `ANY_RUBBER.ingot` -> `hbm:ingot_rubber` (no latex ingot in port); `ANY_TAR.any` -> `hbm:oil_tar` (port has the single tar item).
- **`ANY_CONCRETE.any`:** 21-item ingredient array -- `concrete`, `concrete_smooth`, `concrete_asbestos`, `ducrete`, `ducrete_smooth` plus the 16 `concrete_colored_*` blocks (the original also registered `concrete_colored_ext` metas, which have no port ids).
- **Special frame/item spellings:** `P_RED.dust()` -> `hbm:powder_fire`, `NETHERQUARTZ.dust()` -> `hbm:powder_quartz`, `P_WHITE.ingot()` -> `hbm:ingot_phosphorus`, `STEEL.pipe()` -> `hbm:pipes_steel` (the only pipe item in the port), `KEY_*` dyes -> the corresponding `minecraft:<color>_dye` items.
- **Renamed output:** `ModBlocks.reactor_zirnox` -> port block `hbm:machine_zirnox` (file `machine_zirnox.json`).
- **HIMARS pods:** meta mapping from `Turret2Ammo` (`SMALL->ammo_himars_standard`, `LARGE->ammo_himars_single`, `SMALL_HE->..._standard_he`, `SMALL_WP->..._standard_wp`, `SMALL_MINI_NUKE->..._standard_mini_nuke`, `SMALL_LAVA->..._standard_lava`); `SMALL_TB`/`LARGE_TB` skipped (fluid-dict item inputs have no port equivalent).
- **`ass.centrifugetower` kept absent:** its output `centrifuge_element` is in `Parts2GameTests.documentedAbsentContentStaysAbsent`'s creative-only list (no recipe may output it). The first verification run with it present failed exactly that one test (1459/1460 passed); that test file is outside the allowed edits, so the recipe is skipped above instead. `centrifuge_element` remains usable as an ingredient (`machine_centrifuge`, `machine_gascent`).
- **Loop templates:** `ass.package*` / `ass.unpackage*` (original lines 1137-1140) register one recipe per fluid type with a 32,000 mB fluid input/output; both templates need fluids, so they are skipped as two entries above (no per-fluid files).
- **`ass.digimemer`** is conditional on the Mekanism mod being loaded and outputs a Mekanism block; skipped.

## Test assertion updates (only exact count/order assertions)

- `AssemblyDataGameTests.portedRecipesLoadAndCarryOriginalValues`: total `27 -> 167`, plates-pool available `27 -> 164` (the 3 `alt..circuit`-pooled circuit recipes are not exposed by the plates blueprint).
- `AssemblyDataGameTests.documentedSkippedRecipesAreAbsent`: skipped example list `machine_pumpjack, machine_centrifuge, part_carbon` (all three are now ported) -> `machine_purex` (still absent: `RUBBER.pipe()` has no port item); total `27 -> 167`.
- `AssemblyGameTests.menuKeepsOriginalSlotsAndShortSyncData`: `recipeIndex 20 -> 116`, `availableCount 27 -> 164`.
- `AssemblyGameTests.recipesMatchPositionallyWithCounts`: total `27 -> 167`.
- `AssemblyGameTests.blueprintPoolGatesTheStoredRecipe`: first available recipe `drillbit_desh -> ammo_himars_single`.
- `AssemblyGameTests.recipeCyclingIsDeterministicAndResetsProgress`: first `drillbit_desh -> ammo_himars_single`, second `drillbit_desh_diamond -> ammo_himars_standard`, backward-from-copper predecessor `plate_bismuth -> plate_combine_steel`, menu `recipeIndex 20 -> 116`.

Indices computed from the sorted recipe-id list (`hbm:assembly/<file>`): `plate_copper` is #116 (0-based) of the 164 plates-available recipes; predecessor is `plate_combine_steel`.

## Verification

- Command (in `port-1.20.1`, after deleting `run/world`): `.\gradlew.bat build runGameTestServer --console=plain`
- Full output: `merge/assembly3/TEST_OUTPUT.txt` -- `1460 GAME TESTS COMPLETE`, `All 1460 required tests passed`, `BUILD SUCCESSFUL`.
- Intermediate runs: run 1 (168 recipes incl. `centrifuge_element.json`) failed only `documentedabsentcontentstaysabsent`; run 2 (167 recipes) hit the unrelated flaky `fusevaluesandtriggersmatchoriginal` entity-scan timing failure (passed in runs 1 and 3; no recipe/entity code involved). Run 3 is the saved green output.
- No commits made. No edits to `HbmPort.java`, lang JSONs, `MaterialGameTests.java`, or originals.
