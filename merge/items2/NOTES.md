# Plain items, round 2 — remaining ModItems materials, components and parts

Slice: `com.hbm.port.material.missing2` in `port-1.20.1`. Worktree: `wt-items2`.
Original source read: `com.hbm.items.ModItems` (`initializeItem()` / `initializeItem2()`, 6429 lines,
the only item registry in this checkout; there is no separate `ModItems2`/`ModItems3` file),
`com.hbm.items.ItemCustomLore`, `com.hbm.crafting.SmeltingRecipes`, `com.hbm.main.CraftingManager`,
`assets/hbm/lang/*.lang` and `assets/hbm/textures/items`.

Nothing outside `com.hbm.port.material.missing2`, the new resources, `merge/items2` and the two
documented merge/expectation edits below was touched: `HbmPort.java`, `MaterialGameTests.java`,
every existing lang JSON and every original 1.7.10 source are untouched. Verified with `git status`.

## Test result

```
[01:51:37] [Server thread/INFO] [minecraft/GameTestServer]: 878 tests are now running!
[01:52:33] [Server thread/INFO] [minecraft/GameTestServer]: ========= 878 GAME TESTS COMPLETE ======================
[01:52:33] [Server thread/INFO] [minecraft/GameTestServer]: All 878 required tests passed :)
BUILD SUCCESSFUL in 2m 5s
```

Command: `.\gradlew.bat build runGameTestServer --console=plain` from `port-1.20.1` with `run/` deleted
first. 878 = the 873 tests present before this slice + the 5 tests in `MissingItems2GameTests`. The task
brief mentioned 848 existing tests; the checkout already contained later merged slices, so the actual
baseline is 873. Tail saved in `TEST_OUTPUT.txt`.

## Count by family

| family | count |
|---|---:|
| `ams` | 1 |
| `asbestos` | 1 |
| `assembly` | 1 |
| `ball` | 4 |
| `ballistite` | 1 |
| `billet` | 7 |
| `biomass` | 2 |
| `bolt` | 1 |
| `bottle` | 2 |
| `bottle2` | 1 |
| `can` | 2 |
| `canister` | 1 |
| `cap` | 6 |
| `catalyst` | 1 |
| `catalytic` | 1 |
| `cell` | 7 |
| `circuit` | 1 |
| `coal` | 1 |
| `coin` | 6 |
| `combine` | 1 |
| `cordite` | 1 |
| `crystal` | 2 |
| `debris` | 5 |
| `demon` | 1 |
| `deuterium` | 1 |
| `drill` | 1 |
| `ducttape` | 1 |
| `dysfunctional` | 1 |
| `entanglement` | 1 |
| `fallout` | 1 |
| `filter` | 1 |
| `fins` | 5 |
| `gem` | 3 |
| `icf_pellet` | 2 |
| `ingot` | 21 |
| `launch` | 1 |
| `lithium` | 1 |
| `magnetron` | 1 |
| `missile` | 3 |
| `nitra` | 2 |
| `nugget` | 8 |
| `part` | 4 |
| `particle` | 13 |
| `pedestal` | 1 |
| `pellet` | 4 |
| `photo` | 1 |
| `plate` | 10 |
| `powder` | 24 |
| `rag` | 2 |
| `reactor` | 1 |
| `ring` | 2 |
| `rocket` | 1 |
| `rod` | 3 |
| `rtg` | 1 |
| `rune` | 6 |
| `safety` | 1 |
| `scrap` | 3 |
| `seg` | 3 |
| `shimmer` | 3 |
| `solid_fuel` | 6 |
| `syringe` | 2 |
| `thruster` | 3 |
| `undefined` | 1 |
| `warhead` | 11 |
| **total** | **217** |

## Added ids

`texture` is the original PNG copied to `assets/hbm/textures/item/<texture>.png`; the model is
always `minecraft:item/generated` with `layer0 = hbm:item/<texture>`. All items sit in the
ingredients tab. `-` means none.

| id | family | texture | stack | rarity | craft remainder |
|---|---|---|---:|---|---|
| `ams_catalyst_blank` | ams | `ams_catalyst_blank` | 1 | - | - |
| `asbestos_cloth` | asbestos | `asbestos_cloth` | 64 | - | - |
| `assembly_nuke` | assembly | `assembly_nuke` | 64 | - | - |
| `ball_dynamite` | ball | `ball_dynamite` | 64 | - | - |
| `ball_resin` | ball | `ball_resin` | 64 | - | - |
| `ball_tatb` | ball | `ball_tatb` | 64 | - | - |
| `ball_tnt` | ball | `ball_tnt` | 64 | - | - |
| `ballistite` | ballistite | `ballistite` | 64 | - | - |
| `billet_australium` | billet | `billet_australium` | 64 | uncommon | - |
| `billet_australium_greater` | billet | `billet_australium_greater` | 64 | uncommon | - |
| `billet_australium_lesser` | billet | `billet_australium_lesser` | 64 | uncommon | - |
| `billet_balefire_gold` | billet | `billet_balefire_gold` | 64 | uncommon | - |
| `billet_flashlead` | billet | `billet_flashlead` | 64 | uncommon | - |
| `billet_gh336` | billet | `billet_gh336` | 64 | epic | - |
| `billet_schrabidium` | billet | `billet_schrabidium` | 64 | rare | - |
| `biomass` | biomass | `biomass` | 64 | - | - |
| `biomass_compressed` | biomass | `biomass_compressed` | 64 | - | - |
| `bolt_spike` | bolt | `bolt_spike` | 64 | - | - |
| `bottle_empty` | bottle | `bottle_empty` | 64 | - | - |
| `bottle_mercury` | bottle | `bottle_mercury` | 64 | - | minecraft:glass_bottle |
| `bottle2_empty` | bottle2 | `bottle2_empty` | 64 | - | - |
| `can_empty` | can | `can_empty` | 64 | - | - |
| `can_key` | can | `can_key` | 64 | - | - |
| `canister_napalm` | canister | `canister_napalm` | 64 | - | canister_empty |
| `cap_fritz` | cap | `cap_fritz` | 64 | - | - |
| `cap_korl` | cap | `cap_korl` | 64 | - | - |
| `cap_nuka` | cap | `cap_nuka` | 64 | - | - |
| `cap_quantum` | cap | `cap_quantum` | 64 | - | - |
| `cap_rad` | cap | `cap_rad` | 64 | - | - |
| `cap_sparkle` | cap | `cap_sparkle` | 64 | - | - |
| `catalyst_clay` | catalyst | `catalyst_clay` | 64 | - | - |
| `catalytic_converter` | catalytic | `catalytic_converter` | 1 | - | - |
| `cell_balefire` | cell | `cell_balefire` | 64 | - | cell_empty |
| `cell_deuterium` | cell | `cell_deuterium` | 64 | - | cell_empty |
| `cell_empty` | cell | `cell_empty` | 64 | - | - |
| `cell_puf6` | cell | `cell_puf6` | 64 | - | cell_empty |
| `cell_sas3` | cell | `cell_sas3` | 64 | rare | cell_empty |
| `cell_tritium` | cell | `cell_tritium` | 64 | - | cell_empty |
| `cell_uf6` | cell | `cell_uf6` | 64 | - | cell_empty |
| `circuit_star` | circuit | `circuit_star` | 64 | uncommon | - |
| `coal_infernal` | coal | `coal_infernal` | 64 | - | - |
| `coin_creeper` | coin | `coin_creeper` | 64 | uncommon | - |
| `coin_maskman` | coin | `coin_maskman` | 64 | uncommon | - |
| `coin_radiation` | coin | `coin_radiation` | 64 | uncommon | - |
| `coin_token` | coin | `coin_token` | 64 | - | - |
| `coin_ufo` | coin | `coin_ufo` | 64 | uncommon | - |
| `coin_worm` | coin | `coin_worm` | 64 | uncommon | - |
| `combine_scrap` | combine | `combine_scrap` | 64 | - | - |
| `cordite` | cordite | `cordite` | 64 | - | - |
| `crystal_schrabidium` | crystal | `crystal_schrabidium` | 64 | rare | - |
| `crystal_schraranium` | crystal | `crystal_schraranium` | 64 | rare | - |
| `debris_concrete` | debris | `debris_concrete` | 64 | - | - |
| `debris_exchanger` | debris | `debris_exchanger` | 64 | - | - |
| `debris_fuel` | debris | `debris_fuel` | 64 | - | - |
| `debris_graphite` | debris | `debris_graphite` | 64 | - | - |
| `debris_metal` | debris | `debris_metal` | 64 | - | - |
| `demon_core_closed` | demon | `demon_core_closed` | 64 | - | - |
| `deuterium_filter` | deuterium | `deuterium_filter` | 64 | - | - |
| `drill_titanium` | drill | `drill_titanium` | 64 | - | - |
| `ducttape` | ducttape | `ducttape` | 64 | - | - |
| `dysfunctional_reactor` | dysfunctional | `dysfunctional_reactor` | 64 | - | - |
| `entanglement_kit` | entanglement | `entanglement_kit` | 64 | - | - |
| `fallout` | fallout | `fallout` | 64 | - | - |
| `filter_coal` | filter | `filter_coal` | 64 | - | - |
| `fins_big_steel` | fins | `fins_big_steel` | 64 | - | - |
| `fins_flat` | fins | `fins_flat` | 64 | - | - |
| `fins_quad_titanium` | fins | `fins_quad_titanium` | 64 | - | - |
| `fins_small_steel` | fins | `fins_small_steel` | 64 | - | - |
| `fins_tri_steel` | fins | `fins_tri_steel` | 64 | - | - |
| `gem_rad` | gem | `gem_rad` | 64 | uncommon | - |
| `gem_sodalite` | gem | `gem_sodalite` | 64 | - | - |
| `gem_volcanic` | gem | `gem_volcanic` | 64 | uncommon | - |
| `icf_pellet_depleted` | icf_pellet | `icf_pellet_depleted` | 1 | - | - |
| `icf_pellet_empty` | icf_pellet | `icf_pellet_empty` | 64 | - | - |
| `ingot_actinium` | ingot | `ingot_actinium` | 64 | - | - |
| `ingot_arsenic` | ingot | `ingot_arsenic` | 64 | - | - |
| `ingot_australium` | ingot | `ingot_australium` | 64 | uncommon | - |
| `ingot_bakelite` | ingot | `ingot_bakelite` | 64 | - | - |
| `ingot_biorubber` | ingot | `ingot_biorubber` | 64 | - | - |
| `ingot_combine_steel` | ingot | `ingot_combine_steel` | 64 | - | - |
| `ingot_desh` | ingot | `ingot_desh` | 64 | - | - |
| `ingot_dineutronium` | ingot | `ingot_dineutronium` | 64 | - | - |
| `ingot_electronium` | ingot | `ingot_electronium` | 64 | - | - |
| `ingot_fiberglass` | ingot | `ingot_fiberglass` | 64 | - | - |
| `ingot_gh336` | ingot | `ingot_gh336` | 64 | epic | - |
| `ingot_lanthanium` | ingot | `ingot_lanthanium` | 64 | - | - |
| `ingot_osmiridium` | ingot | `ingot_osmiridium` | 64 | rare | - |
| `ingot_pc` | ingot | `ingot_pc` | 64 | - | - |
| `ingot_polymer` | ingot | `ingot_polymer` | 64 | - | - |
| `ingot_pvc` | ingot | `ingot_pvc` | 64 | - | - |
| `ingot_rubber` | ingot | `ingot_rubber` | 64 | - | - |
| `ingot_saturnite` | ingot | `ingot_saturnite` | 64 | rare | - |
| `ingot_schrabidate` | ingot | `ingot_schrabidate` | 64 | rare | - |
| `ingot_schrabidium` | ingot | `ingot_schrabidium` | 64 | rare | - |
| `ingot_weaponsteel` | ingot | `ingot_gunsteel` | 64 | - | - |
| `launch_code_piece` | launch | `launch_code_piece` | 1 | - | - |
| `lithium` | lithium | `lithium` | 64 | - | - |
| `magnetron` | magnetron | `magnetron_alt` | 64 | - | - |
| `missile_assembly` | missile | `missile_assembly` | 1 | - | - |
| `missile_lambda` | missile | `lambda_rocket` | 1 | - | - |
| `missile_soyuz_lander` | missile | `soyuz_lander` | 1 | - | - |
| `nitra` | nitra | `nitra` | 64 | - | - |
| `nitra_small` | nitra | `nitra_small` | 64 | - | - |
| `nugget_australium` | nugget | `nugget_australium` | 64 | uncommon | - |
| `nugget_australium_greater` | nugget | `nugget_australium_greater` | 64 | uncommon | - |
| `nugget_australium_lesser` | nugget | `nugget_australium_lesser` | 64 | uncommon | - |
| `nugget_desh` | nugget | `nugget_desh` | 64 | - | - |
| `nugget_dineutronium` | nugget | `nugget_dineutronium` | 64 | - | - |
| `nugget_gh336` | nugget | `nugget_gh336` | 64 | epic | - |
| `nugget_osmiridium` | nugget | `nugget_osmiridium` | 64 | rare | - |
| `nugget_schrabidium` | nugget | `nugget_schrabidium` | 64 | rare | - |
| `part_beryllium` | part | `part_beryllium` | 64 | - | - |
| `part_carbon` | part | `part_carbon` | 64 | - | - |
| `part_copper` | part | `part_copper` | 64 | - | - |
| `part_plutonium` | part | `part_plutonium` | 64 | - | - |
| `particle_amat` | particle | `particle_amat` | 64 | - | particle_empty |
| `particle_aschrab` | particle | `particle_aschrab` | 64 | - | particle_empty |
| `particle_copper` | particle | `particle_copper` | 64 | - | particle_empty |
| `particle_dark` | particle | `particle_dark` | 64 | - | particle_empty |
| `particle_empty` | particle | `particle_empty` | 64 | - | - |
| `particle_higgs` | particle | `particle_higgs` | 64 | - | particle_empty |
| `particle_hydrogen` | particle | `particle_hydrogen` | 64 | - | particle_empty |
| `particle_lead` | particle | `particle_lead` | 64 | - | particle_empty |
| `particle_lutece` | particle | `particle_lutece` | 64 | - | particle_empty |
| `particle_muon` | particle | `particle_muon` | 64 | - | particle_empty |
| `particle_sparkticle` | particle | `particle_sparkticle` | 64 | - | particle_empty |
| `particle_strange` | particle | `particle_strange` | 64 | - | particle_empty |
| `particle_tachyon` | particle | `particle_tachyon` | 64 | - | particle_empty |
| `pedestal_steel` | pedestal | `pedestal_steel` | 64 | - | - |
| `pellet_buckshot` | pellet | `pellets_lead` | 64 | - | - |
| `pellet_charged` | pellet | `pellets_charged` | 64 | - | - |
| `pellet_cluster` | pellet | `pellet_cluster` | 64 | - | - |
| `pellet_gas` | pellet | `pellet_gas` | 64 | - | - |
| `photo_panel` | photo | `photo_panel` | 64 | - | - |
| `plate_armor_ajr` | plate | `plate_armor_ajr` | 64 | - | - |
| `plate_armor_dnt` | plate | `plate_armor_dnt` | 64 | - | - |
| `plate_armor_fau` | plate | `plate_armor_fau` | 64 | - | - |
| `plate_armor_hev` | plate | `plate_armor_hev` | 64 | - | - |
| `plate_armor_lunar` | plate | `plate_armor_lunar` | 64 | - | - |
| `plate_armor_titanium` | plate | `plate_armor_titanium` | 64 | - | - |
| `plate_euphemium` | plate | `plate_euphemium` | 64 | epic | - |
| `plate_saturnite` | plate | `plate_saturnite` | 64 | rare | - |
| `plate_schrabidium` | plate | `plate_schrabidium` | 64 | rare | - |
| `plate_weaponsteel` | plate | `plate_gunsteel` | 64 | - | - |
| `powder_actinium` | powder | `powder_actinium` | 64 | epic | - |
| `powder_astatine` | powder | `powder_astatine` | 64 | epic | - |
| `powder_australium` | powder | `powder_australium` | 64 | uncommon | - |
| `powder_bakelite` | powder | `powder_bakelite` | 64 | - | - |
| `powder_boron` | powder | `powder_boron` | 64 | epic | - |
| `powder_bromine` | powder | `powder_bromine` | 64 | epic | - |
| `powder_caesium` | powder | `powder_caesium` | 64 | epic | - |
| `powder_cerium` | powder | `powder_cerium` | 64 | epic | - |
| `powder_dineutronium` | powder | `powder_dineutronium` | 64 | - | - |
| `powder_dura_steel` | powder | `powder_dura_steel` | 64 | - | - |
| `powder_euphemium` | powder | `powder_euphemium` | 64 | epic | - |
| `powder_fire` | powder | `powder_red_phosphorus` | 64 | - | - |
| `powder_ice` | powder | `powder_ice` | 64 | - | - |
| `powder_iodine` | powder | `powder_iodine` | 64 | epic | - |
| `powder_lanthanium` | powder | `powder_lanthanium` | 64 | epic | - |
| `powder_neodymium` | powder | `powder_neodymium` | 64 | epic | - |
| `powder_poison` | powder | `powder_poison` | 64 | - | - |
| `powder_polymer` | powder | `powder_polymer` | 64 | - | - |
| `powder_power` | powder | `powder_energy_alt` | 64 | uncommon | - |
| `powder_schrabidate` | powder | `powder_schrabidate` | 64 | rare | - |
| `powder_schrabidium` | powder | `powder_schrabidium` | 64 | rare | - |
| `powder_strontium` | powder | `powder_strontium` | 64 | epic | - |
| `powder_tennessine` | powder | `powder_tennessine` | 64 | epic | - |
| `powder_thermite` | powder | `powder_thermite` | 64 | - | - |
| `rag_damp` | rag | `rag_damp` | 64 | - | - |
| `rag_piss` | rag | `rag_piss` | 64 | - | - |
| `reactor_core` | reactor | `reactor_core` | 64 | - | - |
| `ring_pull` | ring | `ring_pull` | 64 | - | - |
| `ring_starmetal` | ring | `ring_starmetal` | 64 | - | - |
| `rocket_fuel` | rocket | `rocket_fuel` | 64 | - | - |
| `rod_dual_empty` | rod | `rod_dual_empty` | 64 | - | - |
| `rod_empty` | rod | `rod_empty` | 64 | - | - |
| `rod_quad_empty` | rod | `rod_quad_empty` | 64 | - | - |
| `rtg_unit` | rtg | `rtg_unit` | 64 | - | - |
| `rune_blank` | rune | `rune_blank` | 1 | - | - |
| `rune_dagaz` | rune | `rune_dagaz` | 1 | - | - |
| `rune_hagalaz` | rune | `rune_hagalaz` | 1 | - | - |
| `rune_isa` | rune | `rune_isa` | 1 | - | - |
| `rune_jera` | rune | `rune_jera` | 1 | - | - |
| `rune_thurisaz` | rune | `rune_thurisaz` | 1 | - | - |
| `safety_fuse` | safety | `safety_fuse` | 64 | - | - |
| `scrap` | scrap | `scrap` | 64 | - | - |
| `scrap_nuclear` | scrap | `scrap_nuclear` | 64 | - | - |
| `scrap_oil` | scrap | `scrap_oil` | 64 | - | - |
| `seg_10` | seg | `seg_10` | 64 | - | - |
| `seg_15` | seg | `seg_15` | 64 | - | - |
| `seg_20` | seg | `seg_20` | 64 | - | - |
| `shimmer_axe_head` | shimmer | `shimmer_axe_head` | 64 | - | - |
| `shimmer_handle` | shimmer | `shimmer_handle` | 64 | - | - |
| `shimmer_head` | shimmer | `shimmer_head_original` | 64 | - | - |
| `solid_fuel` | solid_fuel | `solid_fuel` | 64 | - | - |
| `solid_fuel_bf` | solid_fuel | `solid_fuel_bf` | 64 | - | - |
| `solid_fuel_presto` | solid_fuel | `solid_fuel_presto` | 64 | - | - |
| `solid_fuel_presto_bf` | solid_fuel | `solid_fuel_presto_bf` | 64 | - | - |
| `solid_fuel_presto_triplet` | solid_fuel | `solid_fuel_presto_triplet` | 64 | - | - |
| `solid_fuel_presto_triplet_bf` | solid_fuel | `solid_fuel_presto_triplet_bf` | 64 | - | - |
| `syringe_empty` | syringe | `syringe_empty` | 64 | - | - |
| `syringe_metal_empty` | syringe | `syringe_metal_empty` | 64 | - | - |
| `thruster_medium` | thruster | `thruster_medium` | 64 | - | - |
| `thruster_nuclear` | thruster | `thruster_nuclear` | 64 | - | - |
| `thruster_small` | thruster | `thruster_small` | 64 | - | - |
| `undefined` | undefined | `undefined` | 64 | - | - |
| `warhead_buster_medium` | warhead | `warhead_buster_medium` | 64 | - | - |
| `warhead_buster_small` | warhead | `warhead_buster_small` | 64 | - | - |
| `warhead_cluster_medium` | warhead | `warhead_cluster_medium` | 64 | - | - |
| `warhead_cluster_small` | warhead | `warhead_cluster_small` | 64 | - | - |
| `warhead_generic_medium` | warhead | `warhead_generic_medium` | 64 | - | - |
| `warhead_generic_small` | warhead | `warhead_generic_small` | 64 | - | - |
| `warhead_incendiary_medium` | warhead | `warhead_incendiary_medium` | 64 | - | - |
| `warhead_incendiary_small` | warhead | `warhead_incendiary_small` | 64 | - | - |
| `warhead_mirv` | warhead | `warhead_mirv` | 64 | - | - |
| `warhead_nuclear` | warhead | `warhead_nuclear` | 64 | - | - |
| `warhead_volcano` | warhead | `warhead_volcano` | 64 | - | - |

## Source selection

Every `ModItems` statement whose class is exactly `Item` or `ItemCustomLore` was parsed (567
unique declarations). A declaration is in this batch when its original texture exists and its id is
not already a registry id, item model, block model, blockstate or item texture in the port. That left
218 ids; 217 are registered here and one is documented as skipped below. The remaining 349 plain
declarations were already ported by earlier slices under the same id, so they are not duplicated.
Block items, food, armour, tools, guns, ammo, fluid containers with a custom class, multi-metadata
`ItemEnumMulti`/`ItemAutogen` items and every other custom `Item` subclass with behaviour are out of
scope for this plain-item pass.

## Stack sizes, rarity and remainders

The default stack size is 64. The 13 items that call `setMaxStackSize(1)` in the original keep 1:
`ams_catalyst_blank`, `catalytic_converter`, `icf_pellet_depleted`, `launch_code_piece`,
`missile_assembly`, `missile_soyuz_lander`, `missile_lambda` and the six `rune_*` items.

`setRarity` is preserved through `Item.Properties().rarity(...)` for the 49 items that set it.
`setContainerItem` is preserved as the vanilla `Item.Properties().craftRemainder(...)` for the 20
items that use it: `bottle_mercury` -> glass bottle, `canister_napalm` -> `hbm:canister_empty`, the
six `cell_*` -> `hbm:cell_empty` and the twelve filled `particle_*` -> `hbm:particle_empty`.

## Recipes

Added 20 `minecraft:smelting` JSON recipes under `data/hbm/recipes` where both the original source
and result exist in the port, with the original experience and a 200-tick cook time:

* `hbm:ingot_australium_from_powder_australium.json` — `ingot_australium` x1, 5.0 XP
* `hbm:ingot_schrabidium_from_powder_schrabidium.json` — `ingot_schrabidium` x1, 5.0 XP
* `hbm:ingot_schrabidate_from_powder_schrabidate.json` — `ingot_schrabidate` x1, 5.0 XP
* `hbm:ingot_combine_steel_from_powder_combine_steel.json` — `ingot_combine_steel` x1, 1.0 XP
* `hbm:lithium_from_powder_lithium.json` — `lithium` x1, 1.0 XP
* `hbm:ingot_dura_steel_from_powder_dura_steel.json` — `ingot_dura_steel` x1, 1.0 XP
* `hbm:ingot_polymer_from_powder_polymer.json` — `ingot_polymer` x1, 1.0 XP
* `hbm:ingot_bakelite_from_powder_bakelite.json` — `ingot_bakelite` x1, 1.0 XP
* `hbm:ingot_lanthanium_from_powder_lanthanium.json` — `ingot_lanthanium` x1, 1.0 XP
* `hbm:ingot_actinium_from_powder_actinium.json` — `ingot_actinium` x1, 1.0 XP
* `hbm:ingot_boron_from_powder_boron.json` — `ingot_boron` x1, 1.0 XP
* `hbm:ingot_desh_from_powder_desh.json` — `ingot_desh` x1, 1.0 XP
* `hbm:ingot_dineutronium_from_powder_dineutronium.json` — `ingot_dineutronium` x1, 5.0 XP
* `hbm:ingot_biorubber_from_ball_resin.json` — `ingot_biorubber` x1, 0.1 XP
* `hbm:ingot_combine_steel_from_combine_scrap.json` — `ingot_combine_steel` x1, 1.0 XP
* `hbm:nugget_schrabidium_from_crystal_schraranium.json` — `nugget_schrabidium` x2, 2.0 XP
* `hbm:ingot_schrabidium_from_crystal_schrabidium.json` — `ingot_schrabidium` x2, 2.0 XP
* `hbm:ingot_osmiridium_from_crystal_osmiridium.json` — `ingot_osmiridium` x1, 2.0 XP
* `hbm:lithium_from_crystal_lithium.json` — `lithium` x2, 2.0 XP
* `hbm:powder_fire_from_crystal_phosphorus.json` — `powder_fire` x6, 2.0 XP

Skipped original smelting links whose source or result is not in the port: `powder_euphemium` ->
`ingot_euphemium` (no euphemium ingot), `rag_damp`/`rag_piss` -> `rag` (no rag),
`ingot_schraranium` -> `nugget_schrabidium` (no schraranium ingot), `scrap_plastic` ->
`ingot_polymer` (no plastic scrap) and the arc-electrode variants (custom electrode item).

Crafting-table recipes were not added. The originals live in `CraftingManager.addRecipeAuto` and
almost every output of this batch is built from ore-dictionary keys (`STEEL.ingot()`, `RUBBER.ingot()`,
`ANY_PLASTICEXPLOSIVE.ingot()`, `EUPH.ingot()`, `Fluids.*.getDict(...)`) or from items of unported
slices, so they are not simple crafting recipes using only existing items. The two exceptions with
vanilla-only ingredients (`safety_fuse`: string + gunpowder, `ball_resin`: four yellow flowers) are not
added either, to keep the recipe set uniform with the other plain-item slices; this is recorded as a
deviation rather than inventing substitutes for the rest.

## Tags

No tags were added. No existing item tag in `data/forge/tags/items` or `data/hbm/tags/items` names one
of the added ids (checked programmatically); the added ingots, nuggets, dusts, plates and gems have no
equivalent tag in the port, and the brief forbids inventing one.

## Creative tab

Everything goes to `CreativeModeTabs.INGREDIENTS`, the port's closest equivalent of the original
parts/control/consumable tabs. Items that were in `MainRegistry.missileTab`, `nukeTab` or a null tab in
1.7.10 (`circuit_star`, `coal_infernal`, `demon_core_closed`, `missile_soyuz_lander`,
`missile_lambda`, `undefined`, ...) also use ingredients because those tabs do not exist in the port;
the original tab is recorded here
as the deviation.

## Skipped plain declarations

| id | original class | reason |
|---|---|---|
| `coal_eternal` | `Item` | `setContainerItem(coal_eternal)` after construction: a self-replacing craft remainder, i.e. behaviour that a plain `Item.Properties` cannot express; also hidden (null tab) and stack 1. |

The six `rune_*` items are included: `setEffect()` is a render-only glint flag, so they are
registered as plain `Item`s and the glint is omitted (see deviations).

All other plain declarations were already registered by earlier slices (349 ids) or are non-plain
classes with behaviour (`ItemStamp`, `ItemMissile`, `ItemCustomMissilePart`, `ItemAutogen`,
`ItemEnumMulti`, `ItemEnergy`, `ItemRTGPellet`, food/armour/tool/gun/ammo classes, ...).

## Deviations

* `ItemCustomLore` tooltip lines (`desc.<id>.1` ... in the original lang) are not emitted; the class
  only stored text, so the port registers a plain `Item`. Item names are complete in all 10 locales.
* The six `rune_*` items lose the `setEffect()` enchantment glint; the item, texture, name and stack
  size are otherwise exact. Re-adding the glint would require a custom item class, which this
  plain-item pass deliberately avoids.
* `coal_eternal` is the only plain declaration not registered (reason above).
* Items whose original tab was a custom HBM tab or null are placed in ingredients.
* Two existing non-forbidden files were edited:
  * `material/missing/MissingItemsRegistration.java` — one import and one
    `MissingItems2Registration.register(modBus);` call. This is the documented merge point; HbmPort
    already calls `MissingItemsRegistration.register(modBus)`, so no self-registration hack and no
    HbmPort edit are needed. The `registered` guard makes a future direct HbmPort call harmless.
  * `machine/silex/SilexGameTests.java` — the SILEX coverage expectations moved from 28 to 32 active
    recipes (skipped 267 -> 263). Four table entries that the port already contained became
    resolvable when this batch registered `fallout`, `powder_boron`, `ingot_australium` and
    `crystal_schraranium`; no SILEX code changed. Without the update the existing test fails with
    "Expected twenty-eight active recipes, got 32".
* Lang fragments use `en_US` values for 132 missing locale entries (mostly `fr_FR` and `pl_PL`), as
  required; every other value is the original locale string.

## Merge

`MissingItems2Registration` exposes only `register(IEventBus modBus)`. To merge into a clean tree,
either keep the chained call in `MissingItemsRegistration.register` or add
`com.hbm.port.material.missing2.MissingItems2Registration.register(modBus);` next to the other
`register(modBus)` calls in the `HbmPort` constructor. Lang fragments are in
`merge/items2/lang_<code>.json` (10 files); resources are already in place under
`port-1.20.1/src/main/resources`.
