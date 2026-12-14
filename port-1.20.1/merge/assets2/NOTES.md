# Asset gaps

## Verification

After removing `run/world`, `.\gradlew.bat build runGameTestServer --console=plain` passed all 1,497 required tests, including three in `assetGapContent`. See `TEST_OUTPUT.txt`. The final run used a separate `GRADLE_USER_HOME` with shared dependency caches because the shared daemon received stop commands.

`AssetGapContentGameTests` reads the audit and fragments from the project checkout. It rolls the 12 applicable tables, checks the remaining 13 registration decisions, compares exact locale key sets against the audit, rejects existing English keys and checks eight English names. The collision check applies before merging the fragments.

Three existing test files needed fixture corrections during verification. `IndustrialGameTests` schedules hydrotreater checks on even world ticks and ticks once per assertion. `ExplosivesGameTests` and `NukeGameTests` use tracked chunks for entity queries. The original outcome assertions remain in place.

## Loot decisions

11 new tables, one existing table, 11 blocks with disabled loot and two block entity IDs. Each row is checked by AssetGapContentGameTests.

| Audit ID | Decision and original source |
|---|---|
| `charge_c4` | Skip. BlockChargeBase.getItemDropped returns null. ExplosivesRegistration disables loot. Recovery is explicit. |
| `charge_dynamite` | Skip. BlockChargeBase.getItemDropped returns null. ExplosivesRegistration disables loot. Recovery is explicit. |
| `charge_miner` | Skip. BlockChargeBase.getItemDropped returns null. ExplosivesRegistration disables loot. Recovery is explicit. |
| `charge_semtex` | Skip. BlockChargeBase.getItemDropped returns null. ExplosivesRegistration disables loot. Recovery is explicit. |
| `mine_ap` | Skip. Landmine.getItemDropped returns null. ExplosivesRegistration disables loot. Recovery is explicit. |
| `mine_fat` | Skip. Landmine.getItemDropped returns null. ExplosivesRegistration disables loot. Recovery is explicit. |
| `mine_he` | Skip. Landmine.getItemDropped returns null. ExplosivesRegistration disables loot. Recovery is explicit. |
| `mine_naval` | Skip. Landmine.getItemDropped returns null. ExplosivesRegistration disables loot. Recovery is explicit. |
| `mine_shrap` | Skip. Landmine.getItemDropped returns null. ExplosivesRegistration disables loot. Recovery is explicit. |
| `BALEFIRE` | NukeBomb2Kind enum constant. Existing nuke_fstbmb table drops itself. |
| `glyphid_base` | Empty. BlockGlyphid.getItemDropped returns null. |
| `glyphid_base_infested` | Empty. BlockGlyphid.getItemDropped returns null. |
| `glyphid_base_rad` | Empty. BlockGlyphid.getItemDropped returns null. |
| `glyphid_spawner` | BlockGlyphidSpawner drops 1-3 eggs plus Fortune. Probability 1 adds one per level. GlyphidSpawnerBlock also implements this directly. |
| `glyphid_spawner_infested` | BlockGlyphidSpawner drops 1-3 eggs plus Fortune. Probability 1 adds one per level. GlyphidSpawnerBlock also implements this directly. |
| `glyphid_spawner_rad` | BlockGlyphidSpawner drops 1-3 eggs plus Fortune. Probability 1 adds one per level. GlyphidSpawnerBlock also implements this directly. |
| `machine_hydrotreater_port` | Skip. IndustrialRegistration registers a block entity on the no-loot part of the original BlockDummyable machine. |
| `machine_industrial_boiler_port` | Skip. IndustrialRegistration registers a block entity on the no-loot part of the original BlockDummyable machine. |
| `turret_sentry_damaged` | Empty. TurretSentryDamaged.getItemDropped returns null. |
| `turret_howard_damaged` | Empty. TurretHowardDamaged.getItemDropped returns null. |
| `launch_pad` | LaunchPad inherits the BlockDummyable core drop. Self, with survives_explosion. |
| `sellafield_slaked` | BlockSellafield.damageDropped preserves metadata. Self for the slaked variant, with survives_explosion. |
| `fallout` | BlockFallout drops one ModItems.fallout. FalloutBlock also returns this item directly. |
| `volcano_core` | Skip. ModBlocks makes BlockVolcano unbreakable. VolcanoCoreBlock disables loot. |
| `volcano_rad_core` | Skip. ModBlocks makes BlockVolcano unbreakable. VolcanoCoreBlock disables loot. |

## Language sources

Each fragment contains 105 block and 27 item keys from the audit, including literal BALEFIRE, block entity IDs and test fixtures. Exact locale keys take priority, followed by the indicated legacy source, then US English. Shared shells use a representative controller. The default depleted pellet model is bismuth. Wire names use the original material and format keys. Test fixture names and the shared fluid shell lack English entries. The test rod uses its original constructor label and mp_s_20 follows the flat fins naming pattern where untranslated.

| Fragment key | Legacy source or fallback |
|---|---|
| `block.hbm.blast_furnace_part` | `tile.machine_blast_furnace.name` |
| `block.hbm.BALEFIRE` | `tile.nuke_fstbmb.name` |
| `block.hbm.conveyor_test_enterable` | English fallback - Conveyor Test Enterable |
| `block.hbm.blast_door_part` | `tile.blast_door.name` |
| `block.hbm.power_test_provider` | English fallback - Power Test Provider |
| `block.hbm.power_test_receiver` | English fallback - Power Test Receiver |
| `block.hbm.fluid_test_provider` | English fallback - Fluid Test Provider |
| `block.hbm.fluid_test_receiver` | English fallback - Fluid Test Receiver |
| `block.hbm.machine_ammo_press_part` | `tile.machine_ammo_press.name` |
| `block.hbm.machine_annihilator_part` | `tile.machine_annihilator.name` |
| `block.hbm.machine_assembly_factory_part` | `tile.machine_assembly_factory.name` |
| `block.hbm.battery_part` | `tile.machine_battery.name` |
| `block.hbm.machine_boiler_part` | `tile.machine_boiler.name` |
| `block.hbm.machine_centrifuge_part` | `tile.machine_centrifuge.name` |
| `block.hbm.machine_chemical_factory` | `tile.machine_chemical_factory.name` |
| `block.hbm.machine_chemical_factory_part` | `tile.machine_chemical_factory.name` |
| `block.hbm.machine_chemical_plant_part` | `tile.machine_chemical_plant.name` |
| `block.hbm.machine_condenser_powered_part` | `tile.machine_condenser_powered.name` |
| `block.hbm.machine_converter_he_rf` | `tile.machine_converter_he_rf.name` |
| `block.hbm.machine_converter_rf_he` | `tile.machine_converter_rf_he.name` |
| `block.hbm.machine_drain` | `tile.machine_drain.name` |
| `block.hbm.machine_funnel` | `tile.machine_funnel.name` |
| `block.hbm.oil_spill` | `tile.oil_spill.name` |
| `block.hbm.machine_cyclotron_part` | `tile.machine_cyclotron.name` |
| `block.hbm.machine_purex_part` | `tile.machine_purex.name` |
| `block.hbm.machine_bigasstank_part` | `tile.machine_bigasstank.name` |
| `block.hbm.machine_deuterium_tower_part` | `tile.machine_deuterium_tower.name` |
| `block.hbm.machine_electrolyser_part` | `tile.machine_electrolyser.name` |
| `block.hbm.machine_epress_part` | `tile.machine_epress.name` |
| `block.hbm.machine_exposure_chamber_part` | `tile.machine_exposure_chamber.name` |
| `block.hbm.machine_excavator_part` | `tile.machine_excavator.name` |
| `block.hbm.heater_firebox_part` | `tile.heater_firebox.name` |
| `block.hbm.machine_flare_part` | `tile.machine_flare.name` |
| `block.hbm.fluidutil_part` | English fallback - Fluid Utility Part |
| `block.hbm.slag` | `hbmmat.slag` |
| `block.hbm.fusion_torus_part` | `tile.fusion_torus.name` |
| `block.hbm.machine_gascent_part` | `tile.machine_gascent.name` |
| `block.hbm.icf_part` | `tile.icf.name` |
| `block.hbm.machine_hydrotreater` | `tile.machine_hydrotreater.name` |
| `block.hbm.machine_hydrotreater_part` | `tile.machine_hydrotreater.name` |
| `block.hbm.machine_hydrotreater_port` | `tile.machine_hydrotreater.name` |
| `block.hbm.machine_industrial_boiler` | `tile.machine_industrial_boiler.name` |
| `block.hbm.machine_industrial_boiler_part` | `tile.machine_industrial_boiler.name` |
| `block.hbm.machine_industrial_boiler_port` | `tile.machine_industrial_boiler.name` |
| `block.hbm.machine_industrial_generator` | `tile.machine_industrial_generator.name` |
| `block.hbm.furnace_iron_part` | `tile.furnace_iron.name` |
| `block.hbm.machine_keyforge` | `tile.machine_keyforge.name` |
| `block.hbm.machine_microwave` | `tile.machine_microwave.name` |
| `block.hbm.machine_rtg` | `tile.machine_rtg_grey.name` |
| `block.hbm.machine_mining_laser` | `tile.machine_mining_laser.name` |
| `block.hbm.machine_mining_laser_part` | `tile.machine_mining_laser.name` |
| `block.hbm.machine_mixer_part` | `tile.machine_mixer.name` |
| `block.hbm.machine_catalytic_cracker_part` | `tile.machine_catalytic_cracker.name` |
| `block.hbm.machine_fraction_tower_part` | `tile.machine_fraction_tower.name` |
| `block.hbm.machine_liquefactor_part` | `tile.machine_liquefactor.name` |
| `block.hbm.machine_solidifier_part` | `tile.machine_solidifier.name` |
| `block.hbm.machine_pumpjack_part` | `tile.machine_pumpjack.name` |
| `block.hbm.machine_refinery_part` | `tile.machine_refinery.name` |
| `block.hbm.machine_orbus_part` | `tile.machine_orbus.name` |
| `block.hbm.machine_precass_part` | `tile.machine_precass.name` |
| `block.hbm.machine_arc_furnace_part` | `tile.machine_arc_furnace.name` |
| `block.hbm.machine_crystallizer_part` | `tile.machine_crystallizer.name` |
| `block.hbm.machine_oven_part` | `tile.heater_oven.name` |
| `block.hbm.machine_combustion_engine_part` | `tile.machine_combustion_engine.name` |
| `block.hbm.machine_turbofan_part` | `tile.machine_turbofan.name` |
| `block.hbm.machine_press_part` | `tile.machine_press.name` |
| `block.hbm.machine_coker_part` | `tile.machine_coker.name` |
| `block.hbm.machine_pyrooven_part` | `tile.machine_pyrooven.name` |
| `block.hbm.decon` | `tile.decon.name` |
| `block.hbm.machine_detector` | `tile.machine_detector.name` |
| `block.hbm.machine_radgen` | `tile.machine_radgen.name` |
| `block.hbm.machine_reactor_part` | `tile.machine_reactor.name` |
| `block.hbm.machine_reactor_small_part` | `tile.machine_reactor_small.name` |
| `block.hbm.satellite_part` | `tile.machine_satlink.name` |
| `block.hbm.machine_sawmill_part` | `tile.machine_sawmill.name` |
| `block.hbm.machine_fel_part` | `tile.machine_fel.name` |
| `block.hbm.machine_silex_part` | `tile.machine_silex.name` |
| `block.hbm.machine_ore_slopper` | `tile.machine_ore_slopper.name` |
| `block.hbm.machine_ore_slopper_part` | `tile.machine_ore_slopper.name` |
| `block.hbm.machine_radiolysis` | `tile.machine_radiolysis.name` |
| `block.hbm.machine_radiolysis_part` | `tile.machine_radiolysis.name` |
| `block.hbm.machine_solar_boiler` | `tile.machine_solar_boiler.name` |
| `block.hbm.machine_solar_boiler_part` | `tile.machine_solar_boiler.name` |
| `block.hbm.solar_mirror` | `tile.solar_mirror.name` |
| `block.hbm.furnace_steel_part` | `tile.furnace_steel.name` |
| `block.hbm.machine_fluidtank_part` | `tile.machine_fluidtank.name` |
| `block.hbm.machine_industrial_turbine_part` | `tile.machine_industrial_turbine.name` |
| `block.hbm.machine_catalytic_reformer_part` | `tile.machine_catalytic_reformer.name` |
| `block.hbm.machine_large_turbine_part` | `tile.machine_large_turbine.name` |
| `block.hbm.chimney_brick_part` | `tile.chimney_brick.name` |
| `block.hbm.chimney_industrial_part` | `tile.chimney_industrial.name` |
| `block.hbm.furnace_combination_part` | `tile.furnace_combination.name` |
| `block.hbm.machine_fracking_tower_part` | `tile.machine_fracking_tower.name` |
| `block.hbm.machine_arc_welder_part` | `tile.machine_arc_welder.name` |
| `block.hbm.machine_wood_burner_part` | `tile.machine_wood_burner.name` |
| `block.hbm.machine_rotary_furnace_part` | `tile.machine_rotary_furnace.name` |
| `block.hbm.machine_soldering_station_part` | `tile.machine_soldering_station.name` |
| `block.hbm.machine_zirnox_part` | `tile.machine_zirnox.name` |
| `block.hbm.special_tool_test_drillable` | English fallback - Special Tool Test Drillable |
| `block.hbm.special_tool_test_repairable` | English fallback - Special Tool Test Repairable |
| `block.hbm.launch_pad_large_part` | `tile.launch_pad_large.name` |
| `block.hbm.launch_pad_rusted_part` | `tile.launch_pad_rusted.name` |
| `block.hbm.launch_pad_part` | `tile.launch_pad.name` |
| `block.hbm.compact_launcher_part` | `tile.compact_launcher.name` |
| `block.hbm.launch_table_part` | `tile.launch_table.name` |
| `item.hbm.key` | `item.key.name` |
| `item.hbm.key_fake` | `item.key_fake.name` |
| `item.hbm.rbmk_fuel_test` | English fallback - THE VOICES |
| `item.hbm.reactor_breeding` | `tile.machine_reactor.name` |
| `item.hbm.reactor_research` | `tile.machine_reactor_small.name` |
| `item.hbm.bedrock_ore` | `tile.ore_bedrock.name` |
| `item.hbm.bedrock_ore_base` | `item.bedrock_ore_base.name` |
| `item.hbm.pellet_rtg` | `item.pellet_rtg.name` |
| `item.hbm.pellet_rtg_actinium` | `item.pellet_rtg_actinium.name` |
| `item.hbm.pellet_rtg_americium` | `item.pellet_rtg_americium.name` |
| `item.hbm.pellet_rtg_cobalt` | `item.pellet_rtg_cobalt.name` |
| `item.hbm.pellet_rtg_depleted` | `item.pellet_rtg_depleted.bismuth.name` |
| `item.hbm.pellet_rtg_gold` | `item.pellet_rtg_gold.name` |
| `item.hbm.pellet_rtg_lead` | `item.pellet_rtg_lead.name` |
| `item.hbm.pellet_rtg_polonium` | `item.pellet_rtg_polonium.name` |
| `item.hbm.pellet_rtg_radium` | `item.pellet_rtg_radium.name` |
| `item.hbm.pellet_rtg_strontium` | `item.pellet_rtg_strontium.name` |
| `item.hbm.pellet_rtg_weak` | `item.pellet_rtg_weak.name` |
| `item.hbm.ingot_mercury` | `item.nugget_mercury.name` |
| `item.hbm.wire_dense_aluminium` | `item.wire_dense.name` + `hbmmat.aluminum` |
| `item.hbm.wire_dense_lead` | `item.wire_dense.name` + `hbmmat.lead` |
| `item.hbm.wire_dense_steel` | `item.wire_dense.name` + `hbmmat.steel` |
| `item.hbm.wire_fine_titanium` | `item.wire_fine.name` + `hbmmat.titanium` |
| `item.hbm.mp_s_20` | English fallback - Size 20 Flat Fins |
| `item.hbm.pollution_detector` | `item.pollution_detector.name` |
| `item.hbm.gun_b92` | `item.gun_b92.name` |
| `item.hbm.gun_b92_ammo` | `item.gun_b92_ammo.name` |
