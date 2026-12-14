# HBM 1.20.1 port — asset gap audit

Scope: `port-1.20.1/src/main/java/com/hbm/port/**` registrations vs `port-1.20.1/src/main/resources/**`. Read-only audit; no source edited, no Gradle run.

## Summary

| Category | Count |
|---|---:|
| Registered blocks (extracted) | 486 |
| Registered items (extracted, incl. BlockItems) | 1510 |
| BlockItems (item id also a block id) | 399 |
| Blockstate files present | 544 |
| Item model files present | 1969 |
| Block model files present | 619 |
| Block PNGs present | 516 |
| Item PNGs present | 1311 |
| Block loot tables present | 443 |
| `en_us.json` keys: `block.hbm.*` / `item.hbm.*` | 500 / 1560 |
| Blocks missing blockstate | 11 |
| Blocks whose blockstate references a missing block model | 6 |
| Items missing item model | 106 |
| Items whose model (chain) references a missing `hbm:` parent model | 6 |
| Items referencing a missing texture PNG | 17 |
| Blocks referencing a missing texture PNG (via block models) | 14 |
| Blocks missing loot table — genuine gap | 25 |
| Blocks missing loot table — check / likely by design | 87 |
| Blocks missing `block.hbm.<id>` lang | 105 |
| Pure items missing `item.hbm.<id>` lang | 27 |
| Unresolved non-helper register sites (excluded; see Methodology) | 19 |
| Unresolved top-level helper call sites (excluded) | 85 |

IDs are grouped by registration source file. Line numbers are the first registration site found for that id.

## 1a. Blocks missing blockstate `assets/hbm/blockstates/<id>.json` (11)

- `block/bomb/nuke/NukeBomb2Registration.java`: `BALEFIRE`
- `block/conveyor/ConveyorRegistration.java`: `conveyor_test_enterable`
- `fluid/FluidRegistration.java`: `fluid_test_provider`, `fluid_test_receiver`
- `machine/electrolyser/ElectrolyserRegistration.java`: `machine_electrolyser_part`
- `machine/industrial/IndustrialRegistration.java`: `machine_hydrotreater_port`, `machine_industrial_boiler_port`
- `machine/oven/OvenRegistration.java`: `machine_oven_part`
- `machine/solar/SolarRegistration.java`: `machine_solar_boiler_part`
- `material/tool/special/SpecialToolRegistration.java`: `special_tool_test_drillable`, `special_tool_test_repairable`

## 1b. Blocks whose blockstate references a missing block model (6)

- `block/conveyor/ConveyorRegistration.java`: `conveyor` (conveyor, conveyor_curve_left, conveyor_curve_right), `conveyor_chute` (conveyor_chute),
  `conveyor_double` (conveyor_double, conveyor_double_curve_left, conveyor_double_curve_right),
  `conveyor_express` (conveyor_express, conveyor_express_curve_left, conveyor_express_curve_right), `conveyor_lift` (conveyor_lift),
  `conveyor_triple` (conveyor_triple, conveyor_triple_curve_left, conveyor_triple_curve_right)

## 1c. Items missing item model `assets/hbm/models/item/<id>.json` (106)

- `block/bomb/nuke/NukeBomb2Registration.java`: `BALEFIRE`
- `entity/glyphid/Glyphid2Registration.java`: `glyphid_blaster_spawn_egg`, `glyphid_brenda_spawn_egg`, `glyphid_nuclear_spawn_egg`
- `entity/glyphid/GlyphidRegistration.java`: `egg_glyphid`, `glyphid_behemoth_spawn_egg`, `glyphid_bombardier_spawn_egg`, `glyphid_brawler_spawn_egg`,
  `glyphid_digger_spawn_egg`, `glyphid_scout_spawn_egg`, `glyphid_spawn_egg`
- `item/bobmazon/BobmazonRegistration.java`: `bobmazon_hidden`
- `machine/excavator/ExcavatorRegistration.java`: `barricade`, `machine_excavator`
- `machine/foundry/FoundryRegistration.java`: `foundry_basin`, `foundry_channel`, `foundry_mold`, `foundry_outlet`, `foundry_slagtap`, `foundry_tank`, `machine_crucible`,
  `slag`
- `machine/reactorlegacy/ReactorLegacyRegistration.java`: `machine_reactor_part`, `machine_reactor_small_part`, `reactor_breeding`, `reactor_research`
- `machine/turret/TurretRegistration.java`: `ammo_bmg50_ap`, `ammo_bmg50_du`, `ammo_bmg50_fmj`, `ammo_bmg50_jhp`, `ammo_bmg50_sp`
- `material/CobaltMaterials.java`: `billet_cobalt`, `ingot_cobalt`, `nugget_cobalt`, `powder_cobalt`, `powder_cobalt_tiny`
- `material/NuclearMaterials.java`: `billet_am241`, `billet_mox_fuel`, `billet_neptunium`, `billet_plutonium`, `billet_plutonium_fuel`, `billet_polonium`, `billet_pu238`,
  `billet_pu239`, `billet_pu240`, `billet_pu241`, `billet_ra226`, `billet_technetium`, `billet_th232`, `billet_thorium_fuel`, `billet_u233`, `billet_u235`, `billet_u238`,
  `billet_uranium`, `billet_uranium_fuel`, `ingot_am241`, `ingot_mox_fuel`, `ingot_neptunium`, `ingot_plutonium`, `ingot_plutonium_fuel`, `ingot_polonium`, `ingot_pu238`,
  `ingot_pu239`, `ingot_pu240`, `ingot_pu241`, `ingot_ra226`, `ingot_technetium`, `ingot_th232`, `ingot_thorium_fuel`, `ingot_u233`, `ingot_u235`, `ingot_u238`,
  `ingot_uranium`, `ingot_uranium_fuel`, `nugget_am241`, `nugget_mox_fuel`, `nugget_neptunium`, `nugget_plutonium`, `nugget_plutonium_fuel`, `nugget_polonium`,
  `nugget_pu238`, `nugget_pu239`, `nugget_pu240`, `nugget_pu241`, `nugget_ra226`, `nugget_technetium`, `nugget_th232`, `nugget_thorium_fuel`, `nugget_u233`, `nugget_u235`,
  `nugget_u238`, `nugget_uranium`, `nugget_uranium_fuel`, `powder_neptunium`, `powder_plutonium`, `powder_polonium`, `powder_ra226`, `powder_thorium`, `powder_uranium`
- `material/parts/PartsRegistration.java`: `wire_dense_aluminium`, `wire_dense_lead`, `wire_dense_steel`, `wire_fine_titanium`
- `missile/Missile3Registration.java`: `launch_pad_large`, `launch_pad_rusted`
- `pollution/PollutionRegistration.java`: `pollution_detector`

## 1d. Items whose item-model chain references a missing parent model (6)

- `block/conveyor/ConveyorRegistration.java`: `conveyor` (conveyor), `conveyor_chute` (conveyor_chute), `conveyor_double` (conveyor_double),
  `conveyor_express` (conveyor_express), `conveyor_lift` (conveyor_lift), `conveyor_triple` (conveyor_triple)

## 1e. Items referencing a missing texture PNG (via item model, incl. `layer0`) (17)

- `block/deco/SlabRegistration.java`: `brick_concrete_broken_slab` (brick_concrete_broken.png), `brick_concrete_cracked_slab` (brick_concrete_cracked.png),
  `brick_concrete_mossy_slab` (brick_concrete_mossy.png), `brick_concrete_slab` (brick_concrete.png), `concrete_smooth_slab` (concrete.png),
  `concrete_tile_slab` (concrete_tile.png), `reinforced_stone_slab` (reinforced_stone.png)
- `block/deco/StairsRegistration.java`: `brick_concrete_broken_stairs` (brick_concrete_broken.png), `brick_concrete_cracked_stairs` (brick_concrete_cracked.png),
  `brick_concrete_mossy_stairs` (brick_concrete_mossy.png), `brick_concrete_stairs` (brick_concrete.png), `concrete_smooth_stairs` (concrete.png),
  `concrete_stairs` (concrete_tile.png), `reinforced_stone_stairs` (reinforced_stone.png)
- `machine/reactorlegacy/ReactorLegacyRegistration.java`: `waste_plate_pu239` (item/waste_plate_pu239.png), `waste_plate_u233` (item/waste_plate_u233.png),
  `waste_plate_u235` (item/waste_plate_u235.png)

## 1f. Blocks referencing a missing texture PNG (via blockstate models) (14)

- `block/deco/SlabRegistration.java`: `brick_concrete_broken_slab` (brick_concrete_broken.png), `brick_concrete_cracked_slab` (brick_concrete_cracked.png),
  `brick_concrete_mossy_slab` (brick_concrete_mossy.png), `brick_concrete_slab` (brick_concrete.png), `concrete_smooth_slab` (concrete.png),
  `concrete_tile_slab` (concrete_tile.png), `reinforced_stone_slab` (reinforced_stone.png)
- `block/deco/StairsRegistration.java`: `brick_concrete_broken_stairs` (brick_concrete_broken.png), `brick_concrete_cracked_stairs` (brick_concrete_cracked.png),
  `brick_concrete_mossy_stairs` (brick_concrete_mossy.png), `brick_concrete_stairs` (brick_concrete.png), `concrete_smooth_stairs` (concrete.png),
  `concrete_stairs` (concrete_tile.png), `reinforced_stone_stairs` (reinforced_stone.png)

## 2a. Blocks missing loot table — genuine gap (25)

- `block/bomb/ExplosivesRegistration.java`: `charge_c4`, `charge_dynamite`, `charge_miner`, `charge_semtex`, `mine_ap`, `mine_fat`, `mine_he`, `mine_naval`, `mine_shrap`
- `block/bomb/nuke/NukeBomb2Registration.java`: `BALEFIRE`
- `entity/glyphid/Glyphid2Registration.java`: `glyphid_base`, `glyphid_base_infested`, `glyphid_base_rad`, `glyphid_spawner`, `glyphid_spawner_infested`,
  `glyphid_spawner_rad`
- `machine/industrial/IndustrialRegistration.java`: `machine_hydrotreater_port`, `machine_industrial_boiler_port`
- `machine/turret/Turret2Registration.java`: `turret_sentry_damaged`
- `machine/turret/TurretRegistration.java`: `turret_howard_damaged`
- `missile/MissileRegistration.java`: `launch_pad`, `sellafield_slaked`
- `nuke/NukeRegistration.java`: `fallout`, `volcano_core`, `volcano_rad_core`

## 2b. Blocks missing loot table — check / likely by design (87)

Breakdown: explicit `.noLootTable()` near the id literal in code: 81; `_part` shell-like ids: 71; fluid-like ids: 4; test-like ids: 7 (categories overlap).

- `HbmPort.java`: `blast_furnace_part` (noLootTable in code; _part)
- `block/conveyor/ConveyorRegistration.java`: `conveyor_test_enterable` (noLootTable in code; test)
- `block/door/DoorRegistration.java`: `blast_door_part` (noLootTable in code; _part)
- `energy/EnergyRegistration.java`: `power_test_provider` (noLootTable in code; test), `power_test_receiver` (noLootTable in code; test)
- `fluid/FluidRegistration.java`: `fluid_test_provider` (noLootTable in code; fluid-like; test), `fluid_test_receiver` (noLootTable in code; fluid-like; test)
- `machine/annihilator/AnnihilatorRegistration.java`: `machine_annihilator_part` (noLootTable in code; _part)
- `machine/assemblyfactory/AssemblyFactoryRegistration.java`: `machine_assembly_factory_part` (noLootTable in code; _part)
- `machine/battery/BatteryRegistration.java`: `battery_part` (noLootTable in code; _part)
- `machine/boiler/BoilerRegistration.java`: `machine_boiler_part` (noLootTable in code; _part)
- `machine/centrifuge/CentrifugeRegistration.java`: `machine_centrifuge_part` (noLootTable in code; _part)
- `machine/chemfactory/ChemFactoryRegistration.java`: `machine_chemical_factory_part` (_part)
- `machine/chemical/ChemicalPlantRegistration.java`: `machine_chemical_plant_part` (noLootTable in code; _part)
- `machine/condenser/CondenserPoweredRegistration.java`: `machine_condenser_powered_part` (noLootTable in code; _part)
- `machine/converters/ConverterRegistration.java`: `oil_spill` (noLootTable in code)
- `machine/cyclotron/CyclotronRegistration.java`: `machine_cyclotron_part` (noLootTable in code; _part), `machine_purex_part` (noLootTable in code; _part)
- `machine/deuterium/DeuteriumRegistration.java`: `machine_bigasstank_part` (noLootTable in code; _part), `machine_deuterium_tower_part` (noLootTable in code; _part),
  `machine_puf6_tank` (noLootTable in code)
- `machine/electrolyser/ElectrolyserRegistration.java`: `machine_electrolyser_part` (noLootTable in code; _part)
- `machine/excavator/ExcavatorRegistration.java`: `barricade` (noLootTable in code), `machine_excavator_part` (noLootTable in code; _part)
- `machine/firebox/FireboxRegistration.java`: `heater_firebox_part` (noLootTable in code; _part)
- `machine/flare/FlareRegistration.java`: `machine_flare_part` (noLootTable in code; _part)
- `machine/fluidutil/FluidUtilRegistration.java`: `fluidutil_part` (noLootTable in code; _part; fluid-like)
- `machine/foundry/FoundryRegistration.java`: `machine_crucible_part` (noLootTable in code; _part), `slag` (noLootTable in code)
- `machine/fusion/FusionRegistration.java`: `fusion_component` (noLootTable in code), `fusion_torus_part` (noLootTable in code; _part)
- `machine/gascent/GasCentRegistration.java`: `machine_gascent_part` (noLootTable in code; _part)
- `machine/icf/IcfRegistration.java`: `icf_block` (noLootTable in code), `icf_part` (noLootTable in code; _part)
- `machine/industrial/IndustrialRegistration.java`: `machine_hydrotreater_part` (noLootTable in code; _part), `machine_industrial_boiler_part` (noLootTable in code; _part)
- `machine/ironfurnace/IronFurnaceRegistration.java`: `furnace_iron_part` (noLootTable in code; _part)
- `machine/mininglaser/MiningLaserRegistration.java`: `machine_mining_laser_part` (noLootTable in code; _part)
- `machine/mixer/MixerRegistration.java`: `machine_mixer_part` (noLootTable in code; _part)
- `machine/oil/CrackerRegistration.java`: `machine_catalytic_cracker_part` (noLootTable in code; _part)
- `machine/oil/FractionRegistration.java`: `machine_fraction_tower_part` (noLootTable in code; _part)
- `machine/oil/LiquefactorRegistration.java`: `machine_liquefactor_part` (noLootTable in code; _part), `machine_solidifier_part` (noLootTable in code; _part)
- `machine/oil/OilRegistration.java`: `machine_pumpjack_part` (noLootTable in code; _part), `oil_pipe` (noLootTable in code)
- `machine/oil/RefineryRegistration.java`: `machine_refinery_part` (noLootTable in code; _part)
- `machine/orbusprecass/OrbusPrecassRegistration.java`: `machine_orbus_part` (noLootTable in code; _part), `machine_precass_part` (noLootTable in code; _part)
- `machine/oreproc/OreProcRegistration.java`: `machine_arc_furnace_part` (noLootTable in code; _part), `machine_crystallizer_part` (noLootTable in code; _part)
- `machine/oven/OvenRegistration.java`: `machine_oven_part` (noLootTable in code; _part)
- `machine/powergen/PowerGenRegistration.java`: `machine_combustion_engine_part` (_part), `machine_turbofan_part` (_part)
- `machine/pwr/PwrRegistration.java`: `pwr_block` (noLootTable in code)
- `machine/pyrocoker/PyroCokerRegistration.java`: `machine_coker_part` (noLootTable in code; _part), `machine_pyrooven_part` (noLootTable in code; _part)
- `machine/reactorlegacy/ReactorLegacyRegistration.java`: `machine_reactor_part` (noLootTable in code; _part), `machine_reactor_small_part` (noLootTable in code; _part)
- `machine/satellite/SatelliteRegistration.java`: `satellite_part` (noLootTable in code; _part)
- `machine/sawmill/SawmillRegistration.java`: `machine_sawmill_part` (noLootTable in code; _part)
- `machine/silex/SilexRegistration.java`: `machine_fel_part` (noLootTable in code; _part), `machine_silex_part` (noLootTable in code; _part)
- `machine/slopperradiolysis/SlopperRadiolysisRegistration.java`: `machine_ore_slopper_part` (noLootTable in code; _part),
  `machine_radiolysis_part` (noLootTable in code; _part)
- `machine/solar/SolarRegistration.java`: `machine_solar_boiler_part` (noLootTable in code; _part)
- `machine/steelfurnace/SteelFurnaceRegistration.java`: `furnace_steel_part` (noLootTable in code; _part)
- `machine/storage/TankRegistration.java`: `machine_fluidtank_part` (noLootTable in code; _part; fluid-like)
- `machine/turbine/TurbineRegistration.java`: `machine_industrial_turbine_part` (noLootTable in code; _part)
- `machine/turbinereformer/TurbineReformerRegistration.java`: `machine_catalytic_reformer_part` (_part), `machine_large_turbine_part` (_part)
- `machine/utilmachines/UtilMachinesRegistration.java`: `chimney_brick_part` (noLootTable in code; _part), `chimney_industrial_part` (noLootTable in code; _part),
  `furnace_combination_part` (noLootTable in code; _part), `machine_fracking_tower_part` (noLootTable in code; _part)
- `machine/welder/WelderRegistration.java`: `machine_arc_welder_part` (noLootTable in code; _part)
- `machine/woodburner/WoodBurnerRegistration.java`: `machine_wood_burner_part` (noLootTable in code; _part)
- `machine/workshop/WorkshopRegistration.java`: `machine_rotary_furnace_part` (noLootTable in code; _part), `machine_soldering_station_part` (noLootTable in code; _part)
- `machine/zirnox/ZirnoxRegistration.java`: `machine_zirnox_part` (noLootTable in code; _part)
- `material/tool/special/SpecialToolRegistration.java`: `special_tool_test_drillable` (noLootTable in code; test), `special_tool_test_repairable` (noLootTable in code; test)
- `missile/Missile3Registration.java`: `launch_pad_large_part` (noLootTable in code; _part), `launch_pad_rusted` (noLootTable in code),
  `launch_pad_rusted_part` (noLootTable in code; _part)
- `missile/MissileRegistration.java`: `launch_pad_part` (_part)
- `missile/assembly/CompactLauncherRegistration.java`: `compact_launcher_part` (noLootTable in code; _part)
- `missile/assembly/LaunchTableRegistration.java`: `launch_table_part` (noLootTable in code; _part)

## 3a. Blocks missing lang key `block.hbm.<id>` (105)

- `HbmPort.java`: `blast_furnace_part`
- `block/bomb/nuke/NukeBomb2Registration.java`: `BALEFIRE`
- `block/conveyor/ConveyorRegistration.java`: `conveyor_test_enterable`
- `block/door/DoorRegistration.java`: `blast_door_part`
- `energy/EnergyRegistration.java`: `power_test_provider`, `power_test_receiver`
- `fluid/FluidRegistration.java`: `fluid_test_provider`, `fluid_test_receiver`
- `machine/ammopress/AmmoPressRegistration.java`: `machine_ammo_press_part`
- `machine/annihilator/AnnihilatorRegistration.java`: `machine_annihilator_part`
- `machine/assemblyfactory/AssemblyFactoryRegistration.java`: `machine_assembly_factory_part`
- `machine/battery/BatteryRegistration.java`: `battery_part`
- `machine/boiler/BoilerRegistration.java`: `machine_boiler_part`
- `machine/centrifuge/CentrifugeRegistration.java`: `machine_centrifuge_part`
- `machine/chemfactory/ChemFactoryRegistration.java`: `machine_chemical_factory`, `machine_chemical_factory_part`
- `machine/chemical/ChemicalPlantRegistration.java`: `machine_chemical_plant_part`
- `machine/condenser/CondenserPoweredRegistration.java`: `machine_condenser_powered_part`
- `machine/converters/ConverterRegistration.java`: `machine_converter_he_rf`, `machine_converter_rf_he`, `machine_drain`, `machine_funnel`, `oil_spill`
- `machine/cyclotron/CyclotronRegistration.java`: `machine_cyclotron_part`, `machine_purex_part`
- `machine/deuterium/DeuteriumRegistration.java`: `machine_bigasstank_part`, `machine_deuterium_tower_part`
- `machine/electrolyser/ElectrolyserRegistration.java`: `machine_electrolyser_part`
- `machine/epresschamber/EPressChamberRegistration.java`: `machine_epress_part`, `machine_exposure_chamber_part`
- `machine/excavator/ExcavatorRegistration.java`: `machine_excavator_part`
- `machine/firebox/FireboxRegistration.java`: `heater_firebox_part`
- `machine/flare/FlareRegistration.java`: `machine_flare_part`
- `machine/fluidutil/FluidUtilRegistration.java`: `fluidutil_part`
- `machine/foundry/FoundryRegistration.java`: `slag`
- `machine/fusion/FusionRegistration.java`: `fusion_torus_part`
- `machine/gascent/GasCentRegistration.java`: `machine_gascent_part`
- `machine/icf/IcfRegistration.java`: `icf_part`
- `machine/industrial/IndustrialRegistration.java`: `machine_hydrotreater`, `machine_hydrotreater_part`, `machine_hydrotreater_port`, `machine_industrial_boiler`,
  `machine_industrial_boiler_part`, `machine_industrial_boiler_port`, `machine_industrial_generator`
- `machine/ironfurnace/IronFurnaceRegistration.java`: `furnace_iron_part`
- `machine/keyforgemisc/KeyForgeMiscRegistration.java`: `machine_keyforge`, `machine_microwave`, `machine_rtg`
- `machine/mininglaser/MiningLaserRegistration.java`: `machine_mining_laser`, `machine_mining_laser_part`
- `machine/mixer/MixerRegistration.java`: `machine_mixer_part`
- `machine/oil/CrackerRegistration.java`: `machine_catalytic_cracker_part`
- `machine/oil/FractionRegistration.java`: `machine_fraction_tower_part`
- `machine/oil/LiquefactorRegistration.java`: `machine_liquefactor_part`, `machine_solidifier_part`
- `machine/oil/OilRegistration.java`: `machine_pumpjack_part`
- `machine/oil/RefineryRegistration.java`: `machine_refinery_part`
- `machine/orbusprecass/OrbusPrecassRegistration.java`: `machine_orbus_part`, `machine_precass_part`
- `machine/oreproc/OreProcRegistration.java`: `machine_arc_furnace_part`, `machine_crystallizer_part`
- `machine/oven/OvenRegistration.java`: `machine_oven_part`
- `machine/powergen/PowerGenRegistration.java`: `machine_combustion_engine_part`, `machine_turbofan_part`
- `machine/press/PressRegistration.java`: `machine_press_part`
- `machine/pyrocoker/PyroCokerRegistration.java`: `machine_coker_part`, `machine_pyrooven_part`
- `machine/radutil/RadUtilRegistration.java`: `decon`, `machine_detector`, `machine_radgen`
- `machine/reactorlegacy/ReactorLegacyRegistration.java`: `machine_reactor_part`, `machine_reactor_small_part`
- `machine/satellite/SatelliteRegistration.java`: `satellite_part`
- `machine/sawmill/SawmillRegistration.java`: `machine_sawmill_part`
- `machine/silex/SilexRegistration.java`: `machine_fel_part`, `machine_silex_part`
- `machine/slopperradiolysis/SlopperRadiolysisRegistration.java`: `machine_ore_slopper`, `machine_ore_slopper_part`, `machine_radiolysis`, `machine_radiolysis_part`
- `machine/solar/SolarRegistration.java`: `machine_solar_boiler`, `machine_solar_boiler_part`, `solar_mirror`
- `machine/steelfurnace/SteelFurnaceRegistration.java`: `furnace_steel_part`
- `machine/storage/TankRegistration.java`: `machine_fluidtank_part`
- `machine/turbine/TurbineRegistration.java`: `machine_industrial_turbine_part`
- `machine/turbinereformer/TurbineReformerRegistration.java`: `machine_catalytic_reformer_part`, `machine_large_turbine_part`
- `machine/utilmachines/UtilMachinesRegistration.java`: `chimney_brick_part`, `chimney_industrial_part`, `furnace_combination_part`, `machine_fracking_tower_part`
- `machine/welder/WelderRegistration.java`: `machine_arc_welder_part`
- `machine/woodburner/WoodBurnerRegistration.java`: `machine_wood_burner_part`
- `machine/workshop/WorkshopRegistration.java`: `machine_rotary_furnace_part`, `machine_soldering_station_part`
- `machine/zirnox/ZirnoxRegistration.java`: `machine_zirnox_part`
- `material/tool/special/SpecialToolRegistration.java`: `special_tool_test_drillable`, `special_tool_test_repairable`
- `missile/Missile3Registration.java`: `launch_pad_large_part`, `launch_pad_rusted_part`
- `missile/MissileRegistration.java`: `launch_pad_part`
- `missile/assembly/CompactLauncherRegistration.java`: `compact_launcher_part`
- `missile/assembly/LaunchTableRegistration.java`: `launch_table_part`

Of those, 0 have an `item.hbm.<id>` key instead (BlockItem description id is the `block.*` key, so the visible name is still missing):

## 3b. Pure items (not BlockItems) missing lang key `item.hbm.<id>` (27)

- `machine/keyforgemisc/KeyForgeMiscRegistration.java`: `key`, `key_fake`
- `machine/rbmk/RbmkItems.java`: `rbmk_fuel_test`
- `machine/reactorlegacy/ReactorLegacyRegistration.java`: `reactor_breeding`, `reactor_research`
- `machine/slopperradiolysis/SlopperRadiolysisRegistration.java`: `bedrock_ore`, `bedrock_ore_base`, `pellet_rtg`, `pellet_rtg_actinium`, `pellet_rtg_americium`,
  `pellet_rtg_cobalt`, `pellet_rtg_depleted`, `pellet_rtg_gold`, `pellet_rtg_lead`, `pellet_rtg_polonium`, `pellet_rtg_radium`, `pellet_rtg_strontium`, `pellet_rtg_weak`
- `material/MiscMaterials.java`: `ingot_mercury`
- `material/parts/PartsRegistration.java`: `wire_dense_aluminium`, `wire_dense_lead`, `wire_dense_steel`, `wire_fine_titanium`
- `missile/assembly/MissileAssemblyRegistration.java`: `mp_s_20`
- `pollution/PollutionRegistration.java`: `pollution_detector`
- `weapon/GunRegistration.java`: `gun_b92`, `gun_b92_ammo`

## Orphan textures (not referenced by any model JSON)

Definition: PNG under `assets/hbm/textures/block|item` whose `block/<name>` / `item/<name>` path never appears as a texture value in any `assets/hbm/models/**/*.json`. Many such files are still used from Java code (BER/GUI/entity rendering), so a second, stricter count excludes paths mentioned anywhere in Java or data/blockstate JSON text.

| Directory | PNGs | Orphan by model scan | Still orphan after code-text scan |
|---|---:|---:|---:|
| `textures/block` | 516 | 11 | 10 |
| `textures/item` | 1311 | 88 | 88 |

Block examples (strict orphans): `blast_furnace`, `foundry_basin_inner`, `foundry_channel_inner`, `foundry_mold_inner`, `foundry_outlet_front`, `foundry_outlet_inner`, `foundry_slagtap_front`, `foundry_slagtap_inner`, `foundry_tank_inner`, `pipe_neo_overlay`

Item examples (strict orphans): `ammo_arty_cargo_full`, `billet_am241`, `billet_cobalt`, `billet_mox_fuel`, `billet_neptunium`, `billet_plutonium`, `billet_plutonium_fuel`, `billet_polonium`, `billet_pu238`, `billet_pu239`, `billet_pu240`, `billet_pu241`, `billet_ra226`, `billet_technetium`, `billet_th232` … (+73 more)

Block examples (model-scan orphans, may be code-used): `blast_furnace`, `foundry_basin_inner`, `foundry_channel_inner`, `foundry_mold_inner`, `foundry_outlet_front`, `foundry_outlet_inner`, `foundry_slagtap_front`, `foundry_slagtap_inner`, `foundry_tank_inner`, `pipe_neo_overlay`, `slag`

Item examples (model-scan orphans, may be code-used): `ammo_arty_cargo_full`, `billet_am241`, `billet_cobalt`, `billet_mox_fuel`, `billet_neptunium`, `billet_plutonium`, `billet_plutonium_fuel`, `billet_polonium`, `billet_pu238`, `billet_pu239`, `billet_pu240`, `billet_pu241`, `billet_ra226`, `billet_technetium`, `billet_th232` … (+73 more)

## Top 40 highest-impact missing assets

Ranked by player visibility: missing blockstate/block model > missing item model/parent > missing texture > missing loot > missing lang. `_part` shells and `test` ids are deprioritised.

| # | Kind | ID | Why | Source |
|---:|---|---|---|---|
| 1 | block | `BALEFIRE` | no blockstate; has BlockItem; no loot table; no lang | `block/bomb/nuke/NukeBomb2Registration.java:68` |
| 2 | block | `machine_hydrotreater_port` | no blockstate; no loot table; no lang | `machine/industrial/IndustrialRegistration.java:94` |
| 3 | block | `machine_industrial_boiler_port` | no blockstate; no loot table; no lang | `machine/industrial/IndustrialRegistration.java:94` |
| 4 | item | `pollution_detector` | no item model; no lang | `pollution/PollutionRegistration.java:37` |
| 5 | item | `reactor_breeding` | no item model; no lang | `machine/reactorlegacy/ReactorLegacyRegistration.java:68` |
| 6 | item | `reactor_research` | no item model; no lang | `machine/reactorlegacy/ReactorLegacyRegistration.java:71` |
| 7 | item | `wire_dense_aluminium` | no item model; no lang | `material/parts/PartsRegistration.java:38` |
| 8 | item | `wire_dense_lead` | no item model; no lang | `material/parts/PartsRegistration.java:38` |
| 9 | item | `wire_dense_steel` | no item model; no lang | `material/parts/PartsRegistration.java:38` |
| 10 | item | `wire_fine_titanium` | no item model; no lang | `material/parts/PartsRegistration.java:37` |
| 11 | item | `ammo_bmg50_ap` | no item model | `machine/turret/TurretRegistration.java:87` |
| 12 | item | `ammo_bmg50_du` | no item model | `machine/turret/TurretRegistration.java:88` |
| 13 | item | `ammo_bmg50_fmj` | no item model | `machine/turret/TurretRegistration.java:85` |
| 14 | item | `ammo_bmg50_jhp` | no item model | `machine/turret/TurretRegistration.java:86` |
| 15 | item | `ammo_bmg50_sp` | no item model | `machine/turret/TurretRegistration.java:84` |
| 16 | item | `billet_am241` | no item model | `material/NuclearMaterials.java:56` |
| 17 | item | `billet_cobalt` | no item model | `material/CobaltMaterials.java:28` |
| 18 | item | `billet_mox_fuel` | no item model | `material/NuclearMaterials.java:56` |
| 19 | item | `billet_neptunium` | no item model | `material/NuclearMaterials.java:56` |
| 20 | item | `billet_plutonium` | no item model | `material/NuclearMaterials.java:56` |
| 21 | item | `billet_plutonium_fuel` | no item model | `material/NuclearMaterials.java:56` |
| 22 | item | `billet_polonium` | no item model | `material/NuclearMaterials.java:56` |
| 23 | item | `billet_pu238` | no item model | `material/NuclearMaterials.java:56` |
| 24 | item | `billet_pu239` | no item model | `material/NuclearMaterials.java:56` |
| 25 | item | `billet_pu240` | no item model | `material/NuclearMaterials.java:56` |
| 26 | item | `billet_pu241` | no item model | `material/NuclearMaterials.java:56` |
| 27 | item | `billet_ra226` | no item model | `material/NuclearMaterials.java:56` |
| 28 | item | `billet_technetium` | no item model | `material/NuclearMaterials.java:56` |
| 29 | item | `billet_th232` | no item model | `material/NuclearMaterials.java:56` |
| 30 | item | `billet_thorium_fuel` | no item model | `material/NuclearMaterials.java:56` |
| 31 | item | `billet_u233` | no item model | `material/NuclearMaterials.java:56` |
| 32 | item | `billet_u235` | no item model | `material/NuclearMaterials.java:56` |
| 33 | item | `billet_u238` | no item model | `material/NuclearMaterials.java:56` |
| 34 | item | `billet_uranium` | no item model | `material/NuclearMaterials.java:56` |
| 35 | item | `billet_uranium_fuel` | no item model | `material/NuclearMaterials.java:56` |
| 36 | item | `bobmazon_hidden` | no item model | `item/bobmazon/BobmazonRegistration.java:40` |
| 37 | block | `conveyor` | block model missing | `block/conveyor/ConveyorRegistration.java:37` |
| 38 | block | `conveyor_chute` | block model missing | `block/conveyor/ConveyorRegistration.java:43` |
| 39 | block | `conveyor_double` | block model missing | `block/conveyor/ConveyorRegistration.java:39` |
| 40 | block | `conveyor_express` | block model missing | `block/conveyor/ConveyorRegistration.java:38` |

## Methodology and caveats

- Registration extraction: all `DeferredRegister<Block|Item>` vars (`BLOCKS`, `BLOCKS_REG`, `ITEMS`, `items`) in `com/hbm/port/**`; literal ids, string concatenation, `String[]`/`List` loops, enum/record `id()`/`itemId()`/`item()` accessors (constructor-field mapping per enum), spec-list loops (`List.of(spec("…"))`), map-entry loops, helper methods (parameterised `register(name/id/…)` and delegating helpers, incl. cross-file qualified calls), and `RegisterEvent`/`RegisterHelper` registrations (ChemFactory, Pollution, Foundry/Industrial `reg(Registries.BLOCK|ITEM, …)`, Container `add(helper, …)`, AdvancedTool `FACTORIES.entrySet()`). Two passes so `RegistryObject.getId().getPath()` BlockItem helpers resolve from field registrations.
- Unresolved: 19 direct register sites and 85 top-level helper call sites could not be resolved to ids and are excluded from the counts above (they can only hide further gaps, not create false ones). Files/lines are recorded in the audit working notes (`unresolved.txt` next to this report) if present.
- Block models/textures are only judged "where needed": a block model is required when the blockstate (or an item-model parent chain) references it; textures are those referenced by the resolved model chain (transitive `hbm:` parents). `minecraft:` parents/textures are ignored.
- Lang check: blocks require `block.hbm.<id>`; pure items require `item.hbm.<id>`. BlockItems are covered by the block key (section 3a notes ids that only have an `item.*` key).
- Loot "by design" heuristic (section 2b): `.noLootTable()` within ~900 chars of the block id literal in registration code, `_part` ids, fluid-like ids, or `test` ids. Everything else missing a loot table is listed as a genuine gap (in 1.20.1 such a block drops nothing).
- Orphan textures: see definition above; counts only, with examples.

