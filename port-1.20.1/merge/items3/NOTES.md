# Plain3 merge notes

The original manifests are `src/main/java/com/hbm/items/ModItems.java` and `ModItemsArmor.java`. This checkout has no separate `ModItemsTools` or `ModItemsWeapons` manifest. The scan found 520 registered `new Item()` declarations. The port already covers 475 of those IDs, including material families registered in loops. `CyclotronRecipes` mentions `part_lithium` in its skip list without registering it.

The remaining 45 IDs include 32 internal particle frames (`chlorine1`–`chlorine8`, `pc1`–`pc8`, `cloud1`–`cloud8`, `orange1`–`orange8`). These have no original English name for the required translation fallback. `reacher` uses `setFull3D()` and affects heat and radiation handling. Skipping those 33 leaves 12 named plain items. Custom subclasses and items requiring special stack, container, tool or effect behavior were excluded.

| ID | Original texture stem | Stack | English name |
|---|---|---:|---|
| `coal_eternal` | `coal_eternal` | 1 | Eternal Coal |
| `debris_element` | `debris_element` | 64 | Broken ZIRNOX Fuel Element |
| `debris_shrapnel` | `debris_shrapnel` | 64 | Walkway Shrapnel |
| `disperser_canister_empty` | `disperser_canister` | 64 | Disperser Canister |
| `glyphid_gland_empty` | `glyphid_gland` | 64 | Glyphid's Fluid Gland |
| `holotape_damaged` | `holotape_damaged` | 64 | Damaged Holotape |
| `nothing` | `nothing` | 64 | Nothing |
| `part_lithium` | `part_lithium` | 64 | Box of Lithium Dust |
| `stick_c4` | `stick_c4` | 64 | Stick of C-4 |
| `stick_semtex` | `stick_semtex` | 64 | Stick of Semtex |
| `stick_tnt` | `stick_tnt` | 64 | Stick of TNT |
| `template_folder` | `template_folder` | 64 | Machine Template Folder |

All 12 PNGs were byte-compared with `textures/items`. The ten `lang_<locale>.json` files preserve original `item.<id>.name` values, including leading spaces. English supplied 2 missing German, 9 French, 1 Italian, 1 Japanese and 3 Polish values.

At merge, wire `Plain3Registration.register(modBus)` into the central entry point and remove the temporary construct subscriber and guard. Merge each fragment into its matching locale. Keep the fragments for `Plain3GameTests` while it tests them directly. The original external `FuelHandler` rule for Eternal Coal and skipped cyclotron recipes are outside this item registration batch.

`TEST_OUTPUT.txt` records `gradlew.bat build runGameTestServer --console=plain` with a fresh world. The saved Forge item registry in `run/world/level.dat` contained 2,041 HBM IDs, including 487 of the 520 original plain IDs. The 33 absent IDs matched the exclusions above exactly.

Both tests in batch `plain3` passed. Of 1,490 completed tests, two existing tests failed. The shared `minecraft:mineable/pickaxe` tag includes `#hbm:depth_pickaxe`, conflicting with `stoneblocksareregisteredwithoriginaldepthproperties`. In `hydrotreaterrunsonerecipe`, the test helper calls `tick()` twice on an odd tick without advancing world time, while `HydrotreaterEntity` only processes on even ticks. The shared tag, machine code and existing tests are outside this batch.
