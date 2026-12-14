# Decoration props for Forge 1.20.1

The seven original registrations become 18 block/item pairs. Each legacy item damage value has a separate ID so drops and pick-block preserve the variant. The base ID is ordinal zero. Block placement uses the opposite horizontal direction of the player except where noted. All seven use the inherited stone step sound. None calls `setStepSound` in `ModBlocks` or its class hierarchy. All are non-occluding. Strength columns are the literal arguments from `ModBlocks.java` lines 1452–1455 and 1594–1597.

| Original ID and class | Port class | Hardness | Resistance | Outline and collision in sixteenths, mechanics |
|---|---|---:|---:|---|
| `deco_toaster` · `BlockDecoToaster` | `PropBlock` | 5 | 10 | N/S (4,0,6)–(12,5.2,10), E/W swap X and Z. Height uses `.325F`. Iron, steel, wood. No activation. |
| `deco_crt` · `BlockDecoCRT` | `PropBlock` | 5 | 10 | Full cube. Clean, broken, blinking and BSOD. No activation. The original blinking texture runs at 10 ticks per frame. Standard MK4 impacts change the variant to broken while preserving facing. |
| `deco_computer` · `BlockDecoModel` | `PropBlock` | 5 | 10 | South (2,0,0)–(14,14,10), rotated for other faces. IBM 300PL has no inventory or activation. |
| `snowglobe` · `BlockSnowglobe` | `SnowglobeBlock` | 0 | 0 | (4,0,4)–(12,5,12). 16 angles spaced 22.5°. Blank plus five locations. Opens the original non-pausing 300×150 inscription panel and plays `block.bobble`. Survival harvest spawns one matching globe at bottom center with zero velocity and costs .025 exhaustion. No normal loot. |
| `filing_cabinet` · `BlockDecoContainer` | `CabinetBlock`, `CabinetEntity`, `CabinetMenu` | 10 | 15 | South (3,0,0)–(13,16,12), rotated. Dusty and steel. Eight slots in two rows of four at (53,18) and (53,54). GUI 176×170. Retrieval and shift extraction, no ordinary insertion or sided transfer. Sneaking bypasses use. Keys check saved pins or the red key. Spills contents on removal. |
| `skeleton_holder` · `BlockSkeletonHolder` | `DisplayBlock.Skeleton`, `DisplayEntity` | 2 | 10 | Full cube. Yaw quadrants map to E/S/W/N (legacy 5/3/4/2). Single full stack in `item` NBT. Item faces 90° from model. |
| `pedestal` · `BlockPedestal` | `DisplayBlock`, `DisplayEntity` | 2 | 10 | Full cube. Visual slabs 0–4 and 12–16 around a 12×8×12 shaft. Full stack in `item` NBT. Scale 1.5, bob amplitude 1/16 at 0.1 radians/tick. Flat items follow viewer yaw. Powered neighbor updates check a nine-position ring at cardinal distance 3 and diagonal offsets ±2. |

Both displays transfer the whole main-hand stack only when exactly one side is empty. Sneaking passes through. Removal drops the entire displayed stack at bottom center. The other non-globe blocks also drop their own variant through loot tables. Cabinet contents use vanilla container spilling with 10–30 item splits. The blank globe and both displays are hidden from creative as in the original.

## Merge steps

- `Deco2PropsRegistration.register(IEventBus)` is guarded and invoked through `FMLConstructModEvent`. An explicit call during the merge is safe.
- Merge `lang_<code>.json` into each corresponding `assets/hbm/lang` file. The fragments contain the original locale strings with English fallback for missing keys. This worktree leaves existing language files intact.
- Include `#hbm:deco2_mineable` in the shared pickaxe tag at merge time. The slice tag covers all twelve non-globe IDs. The six glass globes require no tool.
- Include the integration changes in `AnvilRecipes`, `AnvilScreen`, `AnvilCrafting` and `BulletMK4Entity`. The anvil screen and packet handler use `availableRecipes()` to append the six recycling entries to the original 89 entries while preserving their indices. The existing `getConstruction()` API continues to expose the base catalog.

## Recipes and limits

- `CraftingManager.java` line 926 gives one steel cabinet for a cross of four steel plates around a polymer plate. `AnvilRecipes.java` lines 741–764 and 837–844 provide tier 2 computer and CRT recycling and tier 1 dusty cabinet recycling. The CRT wildcard maps to four entries. The toaster recipes require the absent `fusion_core` output. The wooden variant also requires `flame_pony`.
- `PedestalRecipes` implements the two default rings with available ingredients and outputs, Dani and broken Maresleg. Other defaults lack dependencies including selenium steel secrets, special mods, cinnabar gems, the AMAT family, canned slime and secret ammunition. No substitutes were added. The custom 1.7 recipe configuration, legendary stat and completion effect are omitted. The port lacks the meta-1 `EntityMass` trap, charm items and golden defuser integrations.
- Original `TileEntityFileCabinet` rejects insertion and extraction through automation and rejects manual placement. Legacy lock values persist. The unported lock installation and pin-picking tools are omitted. Server sound timing follows opening speed 1/16, closing speed 1/25, maximum .8 and upper drawer delay 10. Drawer meshes remain closed.
- Static Forge OBJs retain the original geometry and UVs, translated from legacy origins. Each globe features the selected mesh, with four pre-rotations combined with blockstate quarter turns. The label is in the GUI only. The pedestal uses the three original JSON cuboids. Modern ground-item rendering replaces the legacy dummy item entity. GUI and item rendering have not been visually tested on a client.
- Compared 17 PNG files and one `.mcmeta` byte for byte against the originals. Checked all 35 OBJ files for valid face indices, materials and texture paths. Parsed all generated JSON files.

## File inventory

All new Java lives under `src/main/java/com/hbm/port/block/deco2/`.

| File | Lines | File | Lines |
|---|---:|---|---:|
| CabinetBlock.java | 42 | CabinetEntity.java | 92 |
| CabinetMenu.java | 42 | Deco2PropsGameTests.java | 225 |
| Deco2PropsRegistration.java | 95 | DisplayBlock.java | 70 |
| DisplayEntity.java | 39 | PedestalRecipes.java | 41 |
| PropBlock.java | 52 | PropRecycling.java | 37 |
| PropsClient.java | 113 | SnowglobeBlock.java | 87 |

Existing integration files are `machine/anvil/AnvilCrafting.java` (118 lines, +1/−1), `machine/anvil/AnvilRecipes.java` (641, +17/−1), `machine/anvil/AnvilScreen.java` (258, +1/−1) and `weapon/BulletMK4Entity.java` (512, +1).

The resource groups contain 18 blockstates (635 lines), 18 item models (54), 36 block model JSONs (561), 35 OBJs (62,748), 35 MTLs (348), 17 binary textures, one animation metadata file (5), 18 loot tables and one pickaxe tag (209 combined), one recipe (19) and ten language fragments (21 each).

## Verification

Removed `run/world` before each `./gradlew.bat build runGameTestServer --console=plain` run. The first run completed 1,694 tests with one failure in `landminetriggersonlywhenprimed`. Two recipe tests were added for the next run. The complete latest log is in `TEST_OUTPUT.txt`.
