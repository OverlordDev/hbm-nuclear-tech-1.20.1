# Audit 1a–1f

Sources under `items/` and `blocks/` are relative to the original `assets/hbm/textures/`. New PNGs are byte copies. Conveyor rows list existing port textures under `block/` and one vanilla texture. Existing animation metadata remains in use.

The tests cover 31 blockstates, 67 distinct block models, 129 item models and 108 layer0 references. For 1e and 1f the seven decorative PNGs already matched the originals byte for byte. All 42 slab and stair model variants now point to `hbm:block/`.

`BALEFIRE` is an enum constant. Both registrations use `kind.id()` = `nuke_fstbmb`. Its cutout cube and block item already exist. The four variant keys now use the horizontal facing property.

Test fixtures use representative textures. The oven shell uses heater firebrick. Generated block item sprites use original block faces, including the foundry side faces. The spawn eggs share the glyphid egg. Wire materials share the original untinted dense or fine sprite. The original tree has no isotope-specific waste plates, so the three missing files use the original uranium or plutonium waste sprite.

| Section | ID | Action | Source |
|---|---|---|---|
| 1a | `nuke_fstbmb` | Repair facing keys | `port block/nuke_fstbmb.png` |
| 1a | `conveyor_test_enterable` | Add state and cube | `blocks/conveyor_side.png` |
| 1a | `fluid_test_provider` | Add state and cube | `blocks/block_steel.png` |
| 1a | `fluid_test_receiver` | Add state and cube | `blocks/block_steel.png` |
| 1a | `machine_electrolyser_part` | Add state and cube | `blocks/block_steel_machine.png` |
| 1a | `machine_hydrotreater_port` | Add state and cube | `blocks/block_steel.png` |
| 1a | `machine_industrial_boiler_port` | Add state and cube | `blocks/block_steel.png` |
| 1a | `machine_oven_part` | Add state and cube | `blocks/brick_fire.png` |
| 1a | `machine_solar_boiler_part` | Add state and cube | `blocks/machine_solar_boiler.png` |
| 1a | `special_tool_test_drillable` | Add state and cube | `blocks/reinforced_stone.png` |
| 1a | `special_tool_test_repairable` | Add state and cube | `blocks/block_steel_machine.png` |
| 1b, 1d | `conveyor` | Correct state and item paths | `block/conveyor.png, block/conveyor_curve_left.png, block/conveyor_curve_right.png, block/conveyor_side.png` |
| 1b, 1d | `conveyor_chute` | Correct state and item paths | `block/concrete.png, block/conveyor.png, block/grate_top.png` |
| 1b, 1d | `conveyor_double` | Correct state and item paths | `block/conveyor_double.png, block/conveyor_double_curve_left.png, block/conveyor_double_curve_right.png, block/conveyor_side.png` |
| 1b, 1d | `conveyor_express` | Correct state and item paths | `block/conveyor_express.png, block/conveyor_express_curve_left.png, block/conveyor_express_curve_right.png, block/conveyor_side.png` |
| 1b, 1d | `conveyor_lift` | Correct state and item paths | `block/concrete.png, block/conveyor.png, minecraft:block/iron_block.png` |
| 1b, 1d | `conveyor_triple` | Correct state and item paths | `block/conveyor_side.png, block/conveyor_triple.png, block/conveyor_triple_curve_left.png, block/conveyor_triple_curve_right.png` |
| 1c | `nuke_fstbmb` | Verify block item parent | `port block/nuke_fstbmb.png` |
| 1c | `glyphid_blaster_spawn_egg` | Add generated model | `items/egg_glyphid.png` |
| 1c | `glyphid_brenda_spawn_egg` | Add generated model | `items/egg_glyphid.png` |
| 1c | `glyphid_nuclear_spawn_egg` | Add generated model | `items/egg_glyphid.png` |
| 1c | `egg_glyphid` | Add generated model | `items/egg_glyphid.png` |
| 1c | `glyphid_behemoth_spawn_egg` | Add generated model | `items/egg_glyphid.png` |
| 1c | `glyphid_bombardier_spawn_egg` | Add generated model | `items/egg_glyphid.png` |
| 1c | `glyphid_brawler_spawn_egg` | Add generated model | `items/egg_glyphid.png` |
| 1c | `glyphid_digger_spawn_egg` | Add generated model | `items/egg_glyphid.png` |
| 1c | `glyphid_scout_spawn_egg` | Add generated model | `items/egg_glyphid.png` |
| 1c | `glyphid_spawn_egg` | Add generated model | `items/egg_glyphid.png` |
| 1c | `bobmazon_hidden` | Add generated model | `items/bobmazon_special.png` |
| 1c | `barricade` | Add generated model | `blocks/barricade.png` |
| 1c | `machine_excavator` | Add generated model | `blocks/block_steel.png` |
| 1c | `foundry_basin` | Add generated model | `blocks/foundry_basin_side.png` |
| 1c | `foundry_channel` | Add generated model | `blocks/foundry_channel_side.png` |
| 1c | `foundry_mold` | Add generated model | `blocks/foundry_mold_side.png` |
| 1c | `foundry_outlet` | Add generated model | `blocks/foundry_outlet_side.png` |
| 1c | `foundry_slagtap` | Add generated model | `blocks/foundry_slagtap_side.png` |
| 1c | `foundry_tank` | Add generated model | `blocks/foundry_tank_side.png` |
| 1c | `machine_crucible` | Add generated model | `blocks/brick_fire.png` |
| 1c | `slag` | Add generated model | `blocks/slag.png` |
| 1c | `machine_reactor_part` | Add generated model | `blocks/machine_reactor.png` |
| 1c | `machine_reactor_small_part` | Add generated model | `blocks/machine_reactor_small.png` |
| 1c | `reactor_breeding` | Add generated model | `blocks/machine_reactor.png` |
| 1c | `reactor_research` | Add generated model | `blocks/machine_reactor_small.png` |
| 1c | `ammo_bmg50_ap` | Add generated model | `items/ammo_standard.bmg50_ap.png` |
| 1c | `ammo_bmg50_du` | Add generated model | `items/ammo_standard.bmg50_du.png` |
| 1c | `ammo_bmg50_fmj` | Add generated model | `items/ammo_standard.bmg50_fmj.png` |
| 1c | `ammo_bmg50_jhp` | Add generated model | `items/ammo_standard.bmg50_jhp.png` |
| 1c | `ammo_bmg50_sp` | Add generated model | `items/ammo_standard.bmg50_sp.png` |
| 1c | `billet_cobalt` | Add generated model | `items/billet_cobalt.png` |
| 1c | `ingot_cobalt` | Add generated model | `items/ingot_cobalt.png` |
| 1c | `nugget_cobalt` | Add generated model | `items/nugget_cobalt.png` |
| 1c | `powder_cobalt` | Add generated model | `items/powder_cobalt.png` |
| 1c | `powder_cobalt_tiny` | Add generated model | `items/powder_cobalt_tiny.png` |
| 1c | `billet_am241` | Add generated model | `items/billet_am241.png` |
| 1c | `billet_mox_fuel` | Add generated model | `items/billet_mox_fuel.png` |
| 1c | `billet_neptunium` | Add generated model | `items/billet_neptunium.png` |
| 1c | `billet_plutonium` | Add generated model | `items/billet_plutonium.png` |
| 1c | `billet_plutonium_fuel` | Add generated model | `items/billet_plutonium_fuel.png` |
| 1c | `billet_polonium` | Add generated model | `items/billet_polonium.png` |
| 1c | `billet_pu238` | Add generated model | `items/billet_pu238.png` |
| 1c | `billet_pu239` | Add generated model | `items/billet_pu239.png` |
| 1c | `billet_pu240` | Add generated model | `items/billet_pu240.png` |
| 1c | `billet_pu241` | Add generated model | `items/billet_pu241.png` |
| 1c | `billet_ra226` | Add generated model | `items/billet_ra226.png` |
| 1c | `billet_technetium` | Add generated model | `items/billet_technetium.png` |
| 1c | `billet_th232` | Add generated model | `items/billet_th232.png` |
| 1c | `billet_thorium_fuel` | Add generated model | `items/billet_thorium_fuel.png` |
| 1c | `billet_u233` | Add generated model | `items/billet_u233.png` |
| 1c | `billet_u235` | Add generated model | `items/billet_u235.png` |
| 1c | `billet_u238` | Add generated model | `items/billet_u238.png` |
| 1c | `billet_uranium` | Add generated model | `items/billet_uranium.png` |
| 1c | `billet_uranium_fuel` | Add generated model | `items/billet_uranium_fuel.png` |
| 1c | `ingot_am241` | Add generated model | `items/ingot_am241.png` |
| 1c | `ingot_mox_fuel` | Add generated model | `items/ingot_mox_fuel.png` |
| 1c | `ingot_neptunium` | Add generated model | `items/ingot_neptunium.png` |
| 1c | `ingot_plutonium` | Add generated model | `items/ingot_plutonium.png` |
| 1c | `ingot_plutonium_fuel` | Add generated model | `items/ingot_plutonium_fuel.png` |
| 1c | `ingot_polonium` | Add generated model | `items/ingot_polonium.png` |
| 1c | `ingot_pu238` | Add generated model | `items/ingot_pu238.png` |
| 1c | `ingot_pu239` | Add generated model | `items/ingot_pu239.png` |
| 1c | `ingot_pu240` | Add generated model | `items/ingot_pu240.png` |
| 1c | `ingot_pu241` | Add generated model | `items/ingot_pu241.png` |
| 1c | `ingot_ra226` | Add generated model | `items/ingot_ra226.png` |
| 1c | `ingot_technetium` | Add generated model | `items/ingot_technetium.png` |
| 1c | `ingot_th232` | Add generated model | `items/ingot_th232.png` |
| 1c | `ingot_thorium_fuel` | Add generated model | `items/ingot_thorium_fuel.png` |
| 1c | `ingot_u233` | Add generated model | `items/ingot_u233.png` |
| 1c | `ingot_u235` | Add generated model | `items/ingot_u235.png` |
| 1c | `ingot_u238` | Add generated model | `items/ingot_u238.png` |
| 1c | `ingot_uranium` | Add generated model | `items/ingot_uranium.png` |
| 1c | `ingot_uranium_fuel` | Add generated model | `items/ingot_uranium_fuel.png` |
| 1c | `nugget_am241` | Add generated model | `items/nugget_am241.png` |
| 1c | `nugget_mox_fuel` | Add generated model | `items/nugget_mox_fuel.png` |
| 1c | `nugget_neptunium` | Add generated model | `items/nugget_neptunium.png` |
| 1c | `nugget_plutonium` | Add generated model | `items/nugget_plutonium.png` |
| 1c | `nugget_plutonium_fuel` | Add generated model | `items/nugget_plutonium_fuel.png` |
| 1c | `nugget_polonium` | Add generated model | `items/nugget_polonium.png` |
| 1c | `nugget_pu238` | Add generated model | `items/nugget_pu238.png` |
| 1c | `nugget_pu239` | Add generated model | `items/nugget_pu239.png` |
| 1c | `nugget_pu240` | Add generated model | `items/nugget_pu240.png` |
| 1c | `nugget_pu241` | Add generated model | `items/nugget_pu241.png` |
| 1c | `nugget_ra226` | Add generated model | `items/nugget_ra226.png` |
| 1c | `nugget_technetium` | Add generated model | `items/nugget_technetium.png` |
| 1c | `nugget_th232` | Add generated model | `items/nugget_th232.png` |
| 1c | `nugget_thorium_fuel` | Add generated model | `items/nugget_thorium_fuel.png` |
| 1c | `nugget_u233` | Add generated model | `items/nugget_u233.png` |
| 1c | `nugget_u235` | Add generated model | `items/nugget_u235.png` |
| 1c | `nugget_u238` | Add generated model | `items/nugget_u238.png` |
| 1c | `nugget_uranium` | Add generated model | `items/nugget_uranium.png` |
| 1c | `nugget_uranium_fuel` | Add generated model | `items/nugget_uranium_fuel.png` |
| 1c | `powder_neptunium` | Add generated model | `items/powder_neptunium.png` |
| 1c | `powder_plutonium` | Add generated model | `items/powder_plutonium.png` |
| 1c | `powder_polonium` | Add generated model | `items/powder_polonium.png` |
| 1c | `powder_ra226` | Add generated model | `items/powder_ra226.png` |
| 1c | `powder_thorium` | Add generated model | `items/powder_thorium.png` |
| 1c | `powder_uranium` | Add generated model | `items/powder_uranium.png` |
| 1c | `wire_dense_aluminium` | Add generated model | `items/wire_dense.png` |
| 1c | `wire_dense_lead` | Add generated model | `items/wire_dense.png` |
| 1c | `wire_dense_steel` | Add generated model | `items/wire_dense.png` |
| 1c | `wire_fine_titanium` | Add generated model | `items/wire_fine.png` |
| 1c | `launch_pad_large` | Add generated model | `blocks/block_steel.png` |
| 1c | `launch_pad_rusted` | Add generated model | `blocks/block_rust.png` |
| 1c | `pollution_detector` | Add generated model | `items/pollution_detector.png` |
| 1e, 1f | `brick_concrete_broken_slab` | Correct all texture paths | `blocks/brick_concrete_broken.png` |
| 1e, 1f | `brick_concrete_cracked_slab` | Correct all texture paths | `blocks/brick_concrete_cracked.png` |
| 1e, 1f | `brick_concrete_mossy_slab` | Correct all texture paths | `blocks/brick_concrete_mossy.png` |
| 1e, 1f | `brick_concrete_slab` | Correct all texture paths | `blocks/brick_concrete.png` |
| 1e, 1f | `concrete_smooth_slab` | Correct all texture paths | `blocks/concrete.png` |
| 1e, 1f | `concrete_tile_slab` | Correct all texture paths | `blocks/concrete_tile.png` |
| 1e, 1f | `reinforced_stone_slab` | Correct all texture paths | `blocks/reinforced_stone.png` |
| 1e, 1f | `brick_concrete_broken_stairs` | Correct all texture paths | `blocks/brick_concrete_broken.png` |
| 1e, 1f | `brick_concrete_cracked_stairs` | Correct all texture paths | `blocks/brick_concrete_cracked.png` |
| 1e, 1f | `brick_concrete_mossy_stairs` | Correct all texture paths | `blocks/brick_concrete_mossy.png` |
| 1e, 1f | `brick_concrete_stairs` | Correct all texture paths | `blocks/brick_concrete.png` |
| 1e, 1f | `concrete_smooth_stairs` | Correct all texture paths | `blocks/concrete.png` |
| 1e, 1f | `concrete_stairs` | Correct all texture paths | `blocks/concrete_tile.png` |
| 1e, 1f | `reinforced_stone_stairs` | Correct all texture paths | `blocks/reinforced_stone.png` |
| 1e | `waste_plate_pu239` | Copy to referenced name | `items/waste_plutonium.png` |
| 1e | `waste_plate_u233` | Copy to referenced name | `items/waste_uranium.png` |
| 1e | `waste_plate_u235` | Copy to referenced name | `items/waste_uranium.png` |
