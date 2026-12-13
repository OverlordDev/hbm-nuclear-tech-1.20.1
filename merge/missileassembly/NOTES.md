# Missile assembly slice — port notes

## Scope and sources

Ported from the original 1.7.10 sources (read-only reference):

- `src/main/java/com/hbm/blocks/machine/MachineMissileAssembly.java`
- `src/main/java/com/hbm/tileentity/machine/TileEntityMachineMissileAssembly.java`
- `src/main/java/com/hbm/items/weapon/ItemCustomMissile.java`
- `src/main/java/com/hbm/items/weapon/ItemCustomMissilePart.java`
- `src/main/java/com/hbm/handler/MissileStruct.java`
- `src/main/java/com/hbm/inventory/container/ContainerMachineMissileAssembly.java`
- `src/main/java/com/hbm/inventory/gui/GUIMachineMissileAssembly.java`
- `src/main/java/com/hbm/items/ModItems.java` lines 3390–3525 (the complete part table)
- `src/main/java/com/hbm/blocks/ModBlocks.java` line 2094
- `src/main/java/com/hbm/main/CraftingManager.java` line 660 (station recipe)

All files are in `port-1.20.1/src/main/java/com/hbm/port/missile/assembly/` unless stated otherwise.

## Files added

| File | Purpose |
| --- | --- |
| `MissileAssemblyRegistration.java` | Deferred registers: block, block item, block entity, menu, `missile_custom`, all 122 part items; creative tab entries; client screen hook; self-registers from `FMLConstructModEvent` because `HbmPort.java` was not edited. |
| `MissileAssemblyBlock.java` | `machine_missile_assembly`, hardness 5 / resistance 10, metal sound, original yaw-to-facing mapping, custom name transfer, contents drop. |
| `MissileAssemblyEntity.java` | Six slots, original `items`/`slot`/`name` NBT envelope, world/gui container behaviour, build/consume logic. |
| `MissileAssemblyRules.java` | Exact original `chipState`, `warheadState`, `fuselageState`, `stabilityState`, `thrusterState`, `canBuild`. |
| `MissileAssemblyMenu.java` | Original slot coordinates and take-only output, shift-click ranges, button 0 build. |
| `MissileAssemblyScreen.java` | 176 x 222 GUI, original state markers/button UVs, icon preview. |
| `MissileAssemblyClient.java` | Screen registration. |
| `ItemCustomMissilePart.java` | Part enums/stat array, original tooltips, sizes, warhead/fuel names, rarities. |
| `MissileParts.java` | The full 122-row original part table. |
| `ItemCustomMissile.java` | `missile_custom`, original NBT keys, struct and assembled description stats. |
| `MissileStruct.java` | Item-side port of the original struct; no packet/render serialization. |
| `MissileAssemblyGameTests.java` | Six contract tests. |
| `assets/hbm/textures/item/mp_*.png`, `missile_custom.png`, `assets/hbm/textures/block/machine_missile_assembly.png` | Original textures copied unchanged. |
| `assets/hbm/textures/gui/gui_missile_assembly.png` | Original GUI texture copied unchanged (176 x 222 layout). |
| `assets/hbm/models/item/mp_*.json`, `missile_custom.json` | Item models (generated, one per id, original texture mapping). |
| `assets/hbm/blockstates/machine_missile_assembly.json`, `models/block/...`, `models/item/...` | Cube model using the original texture. |
| `data/hbm/loot_tables/blocks/machine_missile_assembly.json` | Block self-drop. |
| `data/hbm/tags/blocks/missileassembly_pickaxe.json` | Slice-local pickaxe tag (see deviations). |
| `merge/missileassembly/lang_<code>.json` | Ten lang fragments (173 keys each). |
| `merge/missileassembly/TEST_OUTPUT.txt` | Verified build/test tail. |

## Original assembly rules (transferred exactly)

Slot order: 0 chip, 1 warhead, 2 fuselage, 3 fins, 4 thruster, 5 output.

- `chipState` = 1 iff slot 0 is an `ItemCustomMissilePart` of type `CHIP`.
- `fuselageState` = 1 iff slot 2 is type `FUSELAGE`.
- `warheadState` = 1 iff slots 1/2/4 are `WARHEAD`/`FUSELAGE`/`THRUSTER`, the warhead `bottom` equals the fuselage `top`, and warhead weight `<=` thruster lift.
- `stabilityState` = -1 when slot 3 is empty; otherwise 1 iff the fin `top` equals the fuselage `bottom` and the type is `FINS`; otherwise 0.
- `thrusterState` = 1 iff the thruster `top` equals the fuselage `bottom`, types are `THRUSTER`/`FUSELAGE`, and both fuel types are equal.
- `canBuild` = output empty AND chip/warhead/fuselage/thruster states are 1 AND `stabilityState() != 0`. A finless missile is therefore legal.
- `construct()` builds one `missile_custom`, clears slots 0/1/2/4 and clears the fin slot when `stabilityState() == 1`. It is instant and free: the original machine has no power, fluid, or time requirement. It refuses without consuming anything when `canBuild()` is false.

## Custom missile NBT and stats

Keys (integers): `chip`, `warhead`, `fuselage`, `thruster`, and optional `stability`. `stability` is absent when no fins were fitted. The assembled description values are derived, not stored: warhead type, strength, fuel type, fuel amount, chip inaccuracy, fin inaccuracy (1.0 / `100%` without fins), fuselage top/bottom size, and health = warhead + fuselage + thruster (+ fins).

The original `Item.getIdFromItem` numeric id has no 1.7.10 equivalent in 1.20.1; the port writes the Forge/vanilla item registry id and resolves it with `BuiltInRegistries.ITEM.byId`. The key names, integer type, and optional stability key are unchanged.

## Part table summary

| Group | Count |
| --- | ---: |
| Chips | 5 |
| Warheads | 16 |
| Fuselages | 74 |
| Fins | 7 |
| Thrusters | 20 |
| **Total part items** | **122** |
| Custom missile items | 1 |
| Station blocks / block items | 1 / 1 |
| Block entity types / menus | 1 / 1 |

Checksums used by the tests (from the original table): health sum 4,380; thruster lift sum 664.5; fuselage fuel sum 680,000; chip inaccuracy sum 0.165; fin inaccuracy sum 2.7.

## Full part/stat table

`top/bottom` are the original part sizes in metres (`ANY`/`NONE` keep their original enum names). `HP` is `ItemCustomMissilePart.health`.

| id | type | top/bottom | stats | HP | extras |
| --- | --- | --- | --- | ---: | --- |
| `mp_thruster_10_kerosene` | Thruster | 10/NONE | KEROSENE consumption 1F, lift 1.5F | 10.0 |  |
| `mp_thruster_10_solid` | Thruster | 10/NONE | SOLID consumption 1F, lift 1.5F | 15.0 |  |
| `mp_thruster_10_xenon` | Thruster | 10/NONE | XENON consumption 1F, lift 1.5F | 5.0 |  |
| `mp_thruster_15_kerosene` | Thruster | 15/NONE | KEROSENE consumption 1F, lift 7.5F | 15.0 |  |
| `mp_thruster_15_kerosene_dual` | Thruster | 15/NONE | KEROSENE consumption 1F, lift 2.5F | 15.0 |  |
| `mp_thruster_15_kerosene_triple` | Thruster | 15/NONE | KEROSENE consumption 1F, lift 5F | 15.0 |  |
| `mp_thruster_15_solid` | Thruster | 15/NONE | SOLID consumption 1F, lift 5F | 20.0 |  |
| `mp_thruster_15_solid_hexdecuple` | Thruster | 15/NONE | SOLID consumption 1F, lift 5F | 25.0 | UNCOMMON |
| `mp_thruster_15_hydrogen` | Thruster | 15/NONE | HYDROGEN consumption 1F, lift 7.5F | 20.0 |  |
| `mp_thruster_15_hydrogen_dual` | Thruster | 15/NONE | HYDROGEN consumption 1F, lift 2.5F | 15.0 |  |
| `mp_thruster_15_balefire_short` | Thruster | 15/NONE | BALEFIRE consumption 1F, lift 5F | 25.0 |  |
| `mp_thruster_15_balefire` | Thruster | 15/NONE | BALEFIRE consumption 1F, lift 5F | 25.0 |  |
| `mp_thruster_15_balefire_large` | Thruster | 15/NONE | BALEFIRE consumption 1F, lift 7.5F | 35.0 |  |
| `mp_thruster_15_balefire_large_rad` | Thruster | 15/NONE | BALEFIRE consumption 1F, lift 7.5F | 35.0 | UNCOMMON; by The Master |
| `mp_thruster_20_kerosene` | Thruster | 20/NONE | KEROSENE consumption 1F, lift 100F | 30.0 |  |
| `mp_thruster_20_kerosene_dual` | Thruster | 20/NONE | KEROSENE consumption 1F, lift 100F | 30.0 |  |
| `mp_thruster_20_kerosene_triple` | Thruster | 20/NONE | KEROSENE consumption 1F, lift 100F | 30.0 |  |
| `mp_thruster_20_solid` | Thruster | 20/NONE | SOLID consumption 1F, lift 100F | 35.0 | witty "It's basically just a big hole at the end of the fuel tank." |
| `mp_thruster_20_solid_multi` | Thruster | 20/NONE | SOLID consumption 1F, lift 100F | 35.0 |  |
| `mp_thruster_20_solid_multier` | Thruster | 20/NONE | SOLID consumption 1F, lift 100F | 35.0 | witty "Did I miscount? Hope not." |
| `mp_stability_10_flat` | Stability | 10/10 | inaccuracy mod 0.5F | 10.0 |  |
| `mp_stability_10_cruise` | Stability | 10/10 | inaccuracy mod 0.25F | 5.0 |  |
| `mp_stability_10_space` | Stability | 10/10 | inaccuracy mod 0.35F | 5.0 | COMMON; witty "Standing there alone, the ship is waiting / All systems are go, are you sure?" |
| `mp_stability_15_flat` | Stability | 15/15 | inaccuracy mod 0.5F | 10.0 |  |
| `mp_stability_15_thin` | Stability | 15/15 | inaccuracy mod 0.35F | 5.0 |  |
| `mp_stability_15_soyuz` | Stability | 15/15 | inaccuracy mod 0.25F | 15.0 | COMMON; witty "Союз!" |
| `mp_s_20` | Stability | 20/20 | inaccuracy mod 0.5F | 0.0 |  |
| `mp_fuselage_10_kerosene` | Fuselage | 10/10 | KEROSENE fuel 2500F | 20.0 | by Hoboy |
| `mp_fuselage_10_kerosene_camo` | Fuselage | 10/10 | KEROSENE fuel 2500F | 20.0 | COMMON; title "Camo" |
| `mp_fuselage_10_kerosene_desert` | Fuselage | 10/10 | KEROSENE fuel 2500F | 20.0 | COMMON; title "Desert Camo" |
| `mp_fuselage_10_kerosene_sky` | Fuselage | 10/10 | KEROSENE fuel 2500F | 20.0 | COMMON; title "Sky Camo" |
| `mp_fuselage_10_kerosene_flames` | Fuselage | 10/10 | KEROSENE fuel 2500F | 20.0 | UNCOMMON; title "Sick Flames" |
| `mp_fuselage_10_kerosene_insulation` | Fuselage | 10/10 | KEROSENE fuel 2500F | 25.0 | COMMON; title "Orange Insulation" |
| `mp_fuselage_10_kerosene_sleek` | Fuselage | 10/10 | KEROSENE fuel 2500F | 35.0 | RARE; title "IF-R&D" |
| `mp_fuselage_10_kerosene_metal` | Fuselage | 10/10 | KEROSENE fuel 2500F | 30.0 | UNCOMMON; title "Bolted Metal"; by Hoboy |
| `mp_fuselage_10_kerosene_taint` | Fuselage | 10/10 | KEROSENE fuel 2500F | 20.0 | UNCOMMON; title "Tainted"; by Sam |
| `mp_fuselage_10_solid` | Fuselage | 10/10 | SOLID fuel 2500F | 25.0 |  |
| `mp_fuselage_10_solid_flames` | Fuselage | 10/10 | SOLID fuel 2500F | 25.0 | UNCOMMON; title "Sick Flames" |
| `mp_fuselage_10_solid_insulation` | Fuselage | 10/10 | SOLID fuel 2500F | 30.0 | COMMON; title "Orange Insulation" |
| `mp_fuselage_10_solid_sleek` | Fuselage | 10/10 | SOLID fuel 2500F | 35.0 | RARE; title "IF-R&D" |
| `mp_fuselage_10_solid_soviet_glory` | Fuselage | 10/10 | SOLID fuel 2500F | 35.0 | EPIC; title "Soviet Glory"; by Hoboy |
| `mp_fuselage_10_solid_cathedral` | Fuselage | 10/10 | SOLID fuel 2500F | 25.0 | RARE; title "Unholy Cathedral"; by Satan; witty "Quakeesque!" |
| `mp_fuselage_10_solid_moonlit` | Fuselage | 10/10 | SOLID fuel 2500F | 25.0 | UNCOMMON; title "Moonlit"; by The Master & Hoboy |
| `mp_fuselage_10_solid_battery` | Fuselage | 10/10 | SOLID fuel 2500F | 30.0 | UNCOMMON; title "Ecstatic"; by wolfmonster222; witty "I got caught eating batteries again :(" |
| `mp_fuselage_10_solid_duracell` | Fuselage | 10/10 | SOLID fuel 2500F | 30.0 | RARE; title "Duracell"; by Hoboy; witty "The crunchiest battery on the market!" |
| `mp_fuselage_10_xenon` | Fuselage | 10/10 | XENON fuel 5000F | 20.0 |  |
| `mp_fuselage_10_xenon_bhole` | Fuselage | 10/10 | XENON fuel 5000F | 20.0 | RARE; title "Morceus-1457"; by Sten89 |
| `mp_fuselage_10_long_kerosene` | Fuselage | 10/10 | KEROSENE fuel 5000F | 30.0 | by Hoboy |
| `mp_fuselage_10_long_kerosene_camo` | Fuselage | 10/10 | KEROSENE fuel 5000F | 30.0 | COMMON; title "Camo" |
| `mp_fuselage_10_long_kerosene_desert` | Fuselage | 10/10 | KEROSENE fuel 5000F | 30.0 | COMMON; title "Desert Camo" |
| `mp_fuselage_10_long_kerosene_sky` | Fuselage | 10/10 | KEROSENE fuel 5000F | 30.0 | COMMON; title "Sky Camo" |
| `mp_fuselage_10_long_kerosene_flames` | Fuselage | 10/10 | KEROSENE fuel 5000F | 30.0 | UNCOMMON; title "Sick Flames" |
| `mp_fuselage_10_long_kerosene_insulation` | Fuselage | 10/10 | KEROSENE fuel 5000F | 35.0 | COMMON; title "Orange Insulation" |
| `mp_fuselage_10_long_kerosene_sleek` | Fuselage | 10/10 | KEROSENE fuel 5000F | 40.0 | RARE; title "IF-R&D" |
| `mp_fuselage_10_long_kerosene_metal` | Fuselage | 10/10 | KEROSENE fuel 5000F | 35.0 | UNCOMMON; by Hoboy |
| `mp_fuselage_10_long_kerosene_dash` | Fuselage | 10/10 | KEROSENE fuel 5000F | 30.0 | EPIC; title "Dash"; by Sam; witty "I wash my hands of it." |
| `mp_fuselage_10_long_kerosene_taint` | Fuselage | 10/10 | KEROSENE fuel 5000F | 30.0 | UNCOMMON; title "Tainted"; by Sam |
| `mp_fuselage_10_long_kerosene_vap` | Fuselage | 10/10 | KEROSENE fuel 5000F | 30.0 | EPIC; title "Minty Contrail"; by VT-6/24; witty "Upper rivet!" |
| `mp_fuselage_10_long_solid` | Fuselage | 10/10 | SOLID fuel 5000F | 35.0 |  |
| `mp_fuselage_10_long_solid_flames` | Fuselage | 10/10 | SOLID fuel 5000F | 35.0 | UNCOMMON; title "Sick Flames" |
| `mp_fuselage_10_long_solid_insulation` | Fuselage | 10/10 | SOLID fuel 5000F | 40.0 | COMMON; title "Orange Insulation" |
| `mp_fuselage_10_long_solid_sleek` | Fuselage | 10/10 | SOLID fuel 5000F | 45.0 | RARE; title "IF-R&D" |
| `mp_fuselage_10_long_solid_soviet_glory` | Fuselage | 10/10 | SOLID fuel 5000F | 45.0 | EPIC; title "Soviet Glory"; by Hoboy; witty "Fully Automated Luxury Gay Space Communism!" |
| `mp_fuselage_10_long_solid_bullet` | Fuselage | 10/10 | SOLID fuel 5000F | 35.0 | COMMON; title "Bullet Bill"; by Sam |
| `mp_fuselage_10_long_solid_silvermoonlight` | Fuselage | 10/10 | SOLID fuel 5000F | 35.0 | UNCOMMON; title "Silver Moonlight"; by The Master |
| `mp_fuselage_10_15_kerosene` | Fuselage | 10/15 | KEROSENE fuel 10000F | 40.0 |  |
| `mp_fuselage_10_15_solid` | Fuselage | 10/15 | SOLID fuel 10000F | 40.0 |  |
| `mp_fuselage_10_15_hydrogen` | Fuselage | 10/15 | HYDROGEN fuel 10000F | 40.0 |  |
| `mp_fuselage_10_15_balefire` | Fuselage | 10/15 | BALEFIRE fuel 10000F | 40.0 |  |
| `mp_fuselage_15_kerosene` | Fuselage | 15/15 | KEROSENE fuel 15000F | 50.0 | by Hoboy |
| `mp_fuselage_15_kerosene_camo` | Fuselage | 15/15 | KEROSENE fuel 15000F | 50.0 | COMMON; title "Camo" |
| `mp_fuselage_15_kerosene_desert` | Fuselage | 15/15 | KEROSENE fuel 15000F | 50.0 | COMMON; title "Desert Camo" |
| `mp_fuselage_15_kerosene_sky` | Fuselage | 15/15 | KEROSENE fuel 15000F | 50.0 | COMMON; title "Sky Camo" |
| `mp_fuselage_15_kerosene_insulation` | Fuselage | 15/15 | KEROSENE fuel 15000F | 55.0 | COMMON; title "Orange Insulation"; witty "Rest in spaghetti Columbia :(" |
| `mp_fuselage_15_kerosene_metal` | Fuselage | 15/15 | KEROSENE fuel 15000F | 60.0 | UNCOMMON; title "Bolted Metal"; by Hoboy; witty "Metal frame with metal plating reinforced with bolted metal sheets and metal." |
| `mp_fuselage_15_kerosene_decorated` | Fuselage | 15/15 | KEROSENE fuel 15000F | 60.0 | UNCOMMON; title "Decorated"; by Hoboy |
| `mp_fuselage_15_kerosene_steampunk` | Fuselage | 15/15 | KEROSENE fuel 15000F | 60.0 | RARE; title "Steampunk"; by Hoboy |
| `mp_fuselage_15_kerosene_polite` | Fuselage | 15/15 | KEROSENE fuel 15000F | 60.0 | LEGENDARY; title "Polite"; by Hoboy |
| `mp_fuselage_15_kerosene_blackjack` | Fuselage | 15/15 | KEROSENE fuel 15000F | 100.0 | LEGENDARY; title "Queen Whiskey" |
| `mp_fuselage_15_kerosene_lambda` | Fuselage | 15/15 | KEROSENE fuel 15000F | 75.0 | RARE; title "Lambda Complex"; by VT-6/24; witty "MAGNIFICENT MICROWAVE CASSEROLE" |
| `mp_fuselage_15_kerosene_minuteman` | Fuselage | 15/15 | KEROSENE fuel 15000F | 50.0 | UNCOMMON; title "MX 1702"; by Spexta |
| `mp_fuselage_15_kerosene_pip` | Fuselage | 15/15 | KEROSENE fuel 15000F | 50.0 | EPIC; title "LittlePip"; by The Doctor; witty "31!" |
| `mp_fuselage_15_kerosene_taint` | Fuselage | 15/15 | KEROSENE fuel 15000F | 50.0 | UNCOMMON; title "Tainted"; by Sam; witty "DUN-DUN!" |
| `mp_fuselage_15_kerosene_yuck` | Fuselage | 15/15 | KEROSENE fuel 15000F | 60.0 | EPIC; title "Flesh"; by Hoboy; witty "Note: Never clean DNA vials with your own spit." |
| `mp_fuselage_15_solid` | Fuselage | 15/15 | SOLID fuel 15000F | 60.0 |  |
| `mp_fuselage_15_solid_insulation` | Fuselage | 15/15 | SOLID fuel 15000F | 65.0 | COMMON; title "Orange Insulation" |
| `mp_fuselage_15_solid_desh` | Fuselage | 15/15 | SOLID fuel 15000F | 80.0 | RARE; title "Desh Plating"; by Hoboy |
| `mp_fuselage_15_solid_soviet_glory` | Fuselage | 15/15 | SOLID fuel 15000F | 70.0 | RARE; title "Soviet Glory"; by Hoboy |
| `mp_fuselage_15_solid_soviet_stank` | Fuselage | 15/15 | SOLID fuel 15000F | 15.0 | EPIC; title "Soviet Stank"; by Hoboy; witty "Aged like a fine wine! Well, almost." |
| `mp_fuselage_15_solid_faust` | Fuselage | 15/15 | SOLID fuel 15000F | 250.0 | LEGENDARY; title "Mighty Lauren"; by Dr.Nostalgia; witty "Welcome to Subway, may I take your order?" |
| `mp_fuselage_15_solid_silvermoonlight` | Fuselage | 15/15 | SOLID fuel 15000F | 60.0 | UNCOMMON; title "Silver Moonlight"; by The Master |
| `mp_fuselage_15_solid_snowy` | Fuselage | 15/15 | SOLID fuel 15000F | 60.0 | UNCOMMON; title "Chilly Day"; by Dr.Nostalgia |
| `mp_fuselage_15_solid_panorama` | Fuselage | 15/15 | SOLID fuel 15000F | 60.0 | RARE; title "Panorama"; by Hoboy |
| `mp_fuselage_15_solid_roses` | Fuselage | 15/15 | SOLID fuel 15000F | 60.0 | UNCOMMON; title "Bed of roses"; by Hoboy |
| `mp_fuselage_15_solid_mimi` | Fuselage | 15/15 | SOLID fuel 15000F | 60.0 | RARE; title "Mimi-chan" |
| `mp_fuselage_15_hydrogen` | Fuselage | 15/15 | HYDROGEN fuel 15000F | 50.0 |  |
| `mp_fuselage_15_hydrogen_cathedral` | Fuselage | 15/15 | HYDROGEN fuel 15000F | 50.0 | UNCOMMON; title "Unholy Cathedral"; by Satan |
| `mp_fuselage_15_balefire` | Fuselage | 15/15 | BALEFIRE fuel 15000F | 75.0 |  |
| `mp_fuselage_15_20_kerosene` | Fuselage | 15/20 | KEROSENE fuel 20000 | 70.0 | by Hoboy |
| `mp_fuselage_15_20_kerosene_magnusson` | Fuselage | 15/20 | KEROSENE fuel 20000 | 70.0 | RARE; title "White Forest Rocket"; by VT-6/24; witty "And get your cranio-conjugal parasite away from my nose cone!" |
| `mp_fuselage_15_20_solid` | Fuselage | 15/20 | SOLID fuel 20000 | 70.0 |  |
| `mp_warhead_10_he` | Warhead | NONE/10 | HE punch 15F, weight 1.5F | 5.0 |  |
| `mp_warhead_10_incendiary` | Warhead | NONE/10 | INC punch 15F, weight 1.5F | 5.0 |  |
| `mp_warhead_10_buster` | Warhead | NONE/10 | BUSTER punch 5F, weight 1.5F | 5.0 |  |
| `mp_warhead_10_nuclear` | Warhead | NONE/10 | NUCLEAR punch 35F, weight 1.5F | 10.0 | title "Tater Tot" |
| `mp_warhead_10_nuclear_large` | Warhead | NONE/10 | NUCLEAR punch 75F, weight 2.5F | 15.0 | title "Chernobyl Boris" |
| `mp_warhead_10_taint` | Warhead | NONE/10 | TAINT punch 15F, weight 1.5F | 20.0 | UNCOMMON; witty "Eat my taint! Bureaucracy is dead and we killed it!" |
| `mp_warhead_10_cloud` | Warhead | NONE/10 | CLOUD punch 15F, weight 1.5F | 20.0 | RARE |
| `mp_warhead_15_he` | Warhead | NONE/15 | HE punch 50F, weight 2.5F | 10.0 |  |
| `mp_warhead_15_incendiary` | Warhead | NONE/15 | INC punch 35F, weight 2.5F | 10.0 |  |
| `mp_warhead_15_nuclear` | Warhead | NONE/15 | NUCLEAR punch 125F, weight 5F | 15.0 | title "Auntie Bertha" |
| `mp_warhead_15_nuclear_shark` | Warhead | NONE/15 | NUCLEAR punch 125F, weight 5F | 15.0 | UNCOMMON; title "Discount Bullet Bill"; witty "Nose art on a cannon bullet? Who does that?" |
| `mp_warhead_15_nuclear_mimi` | Warhead | NONE/15 | NUCLEAR punch 125F, weight 5F | 15.0 | RARE; title "FASHIONABLE MISSILE" |
| `mp_warhead_15_boxcar` | Warhead | NONE/15 | TX punch 250F, weight 7.5F | 35.0 | LEGENDARY; witty "?!?!" |
| `mp_warhead_15_n2` | Warhead | NONE/15 | N2 punch 100F, weight 5F | 20.0 | RARE; witty "[screams geometrically]" |
| `mp_warhead_15_balefire` | Warhead | NONE/15 | BALEFIRE punch 100F, weight 7.5F | 15.0 | LEGENDARY; by VT-6/24; witty "Hightower, never forgetti." |
| `mp_warhead_15_turbine` | Warhead | NONE/15 | TURBINE punch 200F, weight 5F | 250.0 | SEWS_CLOTHES_AND_SUCKS_HORSE_COCK |
| `mp_c_1` | Chip | ANY/ANY | inaccuracy 0.1F | 0.0 |  |
| `mp_c_2` | Chip | ANY/ANY | inaccuracy 0.05F | 0.0 |  |
| `mp_c_3` | Chip | ANY/ANY | inaccuracy 0.01F | 0.0 |  |
| `mp_c_4` | Chip | ANY/ANY | inaccuracy 0.005F | 0.0 |  |
| `mp_c_5` | Chip | ANY/ANY | inaccuracy 0.0F | 0.0 |  |

## Deviations and documented omissions

1. **Single block, not a multiblock.** `MachineMissileAssembly` is a plain `BlockContainer` in the original; there is no multiblock footprint or dummy parts. The port is one 1x1x1 block. (The task wording "multiblock footprint" was checked against the original; nothing was invented.)
2. **Renderer.** The original custom block renderer (`getRenderType() == -1`) and the rotating 3D missile preview are not ported. The block uses a cube model with the original texture; the GUI shows the assembled missile item icon in the preview centre.
3. **Multipart packet.** `TEMissileMultipartPacket` and the per-tick TE update existed only for the 3D preview; the block entity has no ticker and exposes no packet.
4. **Sound.** `hbm:block.missileAssembly2` has no entry in the port's `sounds.json`; assembly is silent. No substitute sound was invented.
5. **BossSpawnHandler.** The original `markFBI(player)` call on GUI open has no port equivalent and is omitted.
6. **NBT payload.** The container envelope is original (`items` list, byte `slot`, optional `name` string). The item stack inside each compound uses the 1.20 format (`id` string, `Count`, `tag`) because 1.7.10 numeric item ids do not exist. The custom missile's integer part ids are 1.20 registry ids, as described above.
7. **Custom name.** The original stored the formatted display string. The port stores the plain hover-name string in `name`, so colour/formatting is lost; the NBT key and placement rule are unchanged.
8. **Recipes.** None added. The original station recipe needs `pedestal_steel`, `wrench` and `steel_scaffold`, none of which exist in the port. The original parts had no crafting recipes (they came from loot crates, which are not ported). The station is therefore creative-only (`Functional Blocks`); the 122 parts are creative-only (`Combat`); `missile_custom` stays out of creative tabs exactly like the original and is obtained only from the assembler.
9. **Launching/firing.** The launch table and custom missile entity are not ported, so no launcher or flight behaviour was invented. `missile_custom` only carries the original assembly NBT and derived stats. A later launch-table slice can read it with `ItemCustomMissile.getStruct`/`stats`.
10. **Custom warheads.** `WarheadType.CUSTOM0..CUSTOM9` and `labelCustom` are kept, but the original `impactCustom`/`updateCustom` consumers require `EntityMissileCustom`, which is not ported; those fields are omitted rather than stubbed.
11. **Loot crates.** `ItemLootCrate` rarity lists (`list10`, `list15`, `listMisc`) are not ported; `Rarity` only affects the tooltip.
12. **`mp_s_20` language.** The original registers `mp_stability_20_flat` under the unlocalized name `mp_s_20`. No original `.lang` file (including `en_US.lang`) has an `item.mp_s_20.name` key, so the fragment omits it; the item falls back to the default `item.hbm.mp_s_20` name, matching the original's missing translation.
13. **Lang fallback.** `merge/missileassembly/lang_<code>.json` has 173 keys per locale. Values come from that locale's original `.lang`; missing values fall back to `en_US`. `fr_FR.lang` in the original corpus contains none of these keys, so `lang_fr_fr.json` is entirely the en_US fallback. `de/it/pl` fall back for 49 keys each, `ja` for 1, and `uk/zh` for 1 each (the original files contain an empty value for `item.missile.part.fuelType` / `error.generic`; an empty translation is treated as missing). No new strings were written.
14. **Pickaxe tag.** `data/hbm/tags/blocks/missileassembly_pickaxe.json` is slice-local and lists `hbm:machine_missile_assembly`. It is deliberately not `minecraft:mineable/pickaxe` to avoid a merge collision with other slices' tag files. The block does not set `requiresCorrectToolForDrops`, matching the original's default harvest behaviour.
15. **Registration.** `HbmPort.java` was not edited. `MissileAssemblyRegistration.register(IEventBus)` is the required entry point; for this isolated worktree the class also self-registers via `@Mod.EventBusSubscriber` + `FMLConstructModEvent`. The merge step may add the explicit call; the guard makes it idempotent.

## Tests

Six game tests were added (`MissileAssemblyGameTests`): registration/ids and the count table; all 122 part stats plus checksums and explicit pins; a valid assembly writing the original NBT and stats (with and without fins); invalid combinations rejected; menu layout and NBT round-trip; block facing and contents drop.

Verified command from `port-1.20.1` (after deleting `run/world`):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 1129 required tests passed :)` and `BUILD SUCCESSFUL in 6m 5s` (1123 pre-existing + 6 new). The tail is in `TEST_OUTPUT.txt`.

Test note: the pre-existing `ExplosivesGameTests.fuseValuesAndTriggersMatchOriginal` is timing-sensitive in this world (it checks a just-spawned primed TNT entity through `level.getAllEntities()`); two intermediate runs failed only that test, and the final verified run passed all 1129. No existing test file was modified in the final tree.
