# Exotic wires and specialty plates (`exotic1`) — 1.7.10 autogen -> 1.20.1 port

Sources: audit `merge/audit_gaps/REPORT.md` §E item 4 and §B rows 5–7/10;
`merge/coils1/NOTES.md`, `merge/cm1/NOTES.md`, `merge/dfc1/NOTES.md`,
`merge/chemplant3/NOTES.md`, `merge/batt1/NOTES.md`, `merge/watz1/NOTES.md`;
originals `inventory/material/Mats.java` (autogen shape sets per material),
`inventory/material/MaterialShapes.java`, `items/special/ItemAutogen.java`,
`items/ModItems.java` lines 2729–2737, `inventory/OreDictManager.java`,
`render/icon/RGBMutatorInterpolatedComponentRemap.java`, the ten original
`assets/hbm/lang/*.lang` files, and the recipe tables cited per recipe below.

Package: `com.hbm.port.item.exotic` (new). `HbmPort.java`, existing lang JSONs,
`MaterialGameTests.java`, originals and unrelated tests were not edited.

## Files

New Java (`src/main/java/com/hbm/port/item/exotic/`):

| File | Lines | Content |
|---|---:|---|
| `ExoticMaterial.java` | 104 | 21 materials with original `Mats` palettes, shape flags, tag/lang names, fine-override textures |
| `ExoticRegistration.java` | 115 | 32 items, `register(IEventBus)` with one-time guard + `@Mod.EventBusSubscriber` `FMLConstructModEvent` self-registration, creative entries, tint lookup |
| `ExoticClient.java` | 18 | client `ItemColor` for the tinted sprites |
| `ExoticGameTests.java` | 408 | 11 game tests, batch `exotic1` |

Assets generator: `merge/exotic1/build_exotic1_assets.py` (368 lines, rerunnable). It writes
the textures (below), the 32 item models, all per-material Forge tags, the 30 recipe JSONs and
the ten lang fragments, and validates the bake (below) before writing anything else.

New resources:

- Textures `assets/hbm/textures/item/`: 3 byte-identical override copies
  (`wire_carbon.png` SHA-256 `2b0bca99…`, `wire_schrabidium.png` `c8d8087d…`,
  `wire_magnetized_tungsten.png` `473abf76…`, full hashes pinned in `ExoticGameTests`),
  9 baked sprites (8 dense wires + `wire_fine_zirconium.png`).
  Cast/welded plates reuse the shared `plate_cast.png` / `plate_welded.png` already in the
  port (byte-identical to the originals, hash-checked by the generator).
- Item models `assets/hbm/models/item/<id>.json` x32 (`minecraft:item/generated`).
- Tags: per-material files under `data/forge/tags/items/wires/{fine,dense}/`,
  `plates/cast_<mat>.json`, `plates/welded/<mat>.json`, plus the four aggregate tags
  (`wires/fine.json`, `wires/dense.json`, `plates/cast.json`, `plates/welded.json`) extended.
- Recipes x30 JSON (counted per type below) + 17 Java-coded entries (plasma forge, press,
  anvil — those recipe systems have no JSON serializer in the port).
- Lang fragments `merge/exotic1/lang_<code>.json` for `de_de, en_us, fr_fr, it_it, ja_jp,
  pl_pl, pt_br, ru_ru, uk_ua, zh_cn` (32 keys each, values = original
  `item.wire_fine|wire_dense|plate_cast|plate_welded.name` pattern with the original
  `hbmmat.<material>` value substituted; en_US fallback where a locale lacks the pattern or
  the material name: de_de 0, en_us 0, fr_fr 32, it_it 2, ja_jp 32, pl_pl 20, pt_br 0, ru_ru 0,
  uk_ua 0, zh_cn 0 — the fallback counts are the original files' own gaps, e.g. ja_JP and
  fr_FR have no wire/plate patterns at all).

Edited existing Java (recipe definitions only): `ChemicalPlantRecipes.java` (skip list),
`FusionForgeRecipes.java` (weld fallback + 9 entries), `PressRecipes.java` (4 wire entries),
`AnvilRecipes.java` (4 construction entries). Full test-assertion edits are itemised below.
Edited tag aggregates: the four files listed above (append-only).

## Wire/plate id table (original values, no invented values)

Shape membership is the original `Mats` autogen set. Colours are the original
light/dark/molten palette; fine-wire overrides are the shipped 1.7.10 sprites from
`ModItems.wire_fine` (`aot(...)` list), generated sprites are baked with the exact
`RGBMutatorInterpolatedComponentRemap(0xFFFFFF, 0x505050, light, dark)` algorithm and then
tinted with molten at runtime, mirroring `ItemAutogen.getColorFromItemStack`. The generator
asserts its bake reproduces the existing port `wire_dense_copper.png` pixel-for-pixel.
Cast/welded plates follow the existing port precedent (Parts2/WeldedPlate slices): the shared
greyscale sprite tinted with molten only.

| Material stem | Fine wire | Dense wire | Cast plate | Welded plate | Tag name | Molten |
|---|---|---|---|---|---|---|
| `carbon` | `wire_fine_carbon` (override, white) | – | – | – | `carbon` | `0x404040` |
| `schrabidium` | `wire_fine_schrabidium` (override, white) | `wire_dense_schrabidium` | `plate_cast_schrabidium` | – | `schrabidium` | `0x32FFFF` |
| `schrabidate` | – | `wire_dense_schrabidate` | `plate_cast_schrabidate` | – | `schrabidate` | `0x6589B4` |
| `neodymium` | – | `wire_dense_neodymium` | – | – | `neodymium` | `0x8F8F5F` |
| `niobium` | – | `wire_dense_niobium` | – | – | `niobium` | `0xD576B1` |
| `zirconium` | `wire_fine_zirconium` (generated) | – | `plate_cast_zirconium` | `plate_welded_zirconium` | `zirconium` | `0xADA688` |
| `osmiridium` | – | – | `plate_cast_osmiridium` | `plate_welded_osmiridium` | `osmiridium` | `0xACBDD9` |
| `dura_steel` | – | – | `plate_cast_dura_steel` | – | `durasteel` | `0x42665C` |
| `desh` | – | – | `plate_cast_desh` | – | `desh` | `0xF22929` |
| `starmetal` | – | `wire_dense_starmetal` | `plate_cast_starmetal` | – | `starmetal` | `0xA5A5D3` |
| `ferrouranium` | – | – | `plate_cast_ferrouranium` | – | `ferrouranium` | `0x6B6B8B` |
| `tcalloy` | – | – | `plate_cast_tcalloy` | `plate_welded_tcalloy` | `tcalloy` | `0x9CA6A6` |
| `cdalloy` | – | – | `plate_cast_cdalloy` | `plate_welded_cdalloy` | `cdalloy` | `0xFBD368` |
| `bismuth_bronze` | – | – | `plate_cast_bismuth_bronze` | – | `bismuthbronze` | `0x987D65` |
| `arsenic_bronze` | – | – | `plate_cast_arsenic_bronze` | – | `arsenicbronze` | `0x77644D` |
| `bscco` | – | `wire_dense_bscco` | – | – | `bscco` | `0x5E62C0` |
| `magnetized_tungsten` | `wire_fine_magnetized_tungsten` (override, white) | `wire_dense_magnetized_tungsten` | – | – | `magnetizedtungsten` | `0x22A2A2` |
| `combine_steel` | – | – | `plate_cast_combine_steel` | `plate_welded_combine_steel` | `cmbsteel` | `0x6F6FB4` |
| `dineutronium` | – | `wire_dense_dineutronium` | – | – | `dineutronium` | `0x455289` |
| `weaponsteel` | – | – | `plate_cast_weaponsteel` | – | `weaponsteel` | `0x808080` |
| `saturnite` | – | – | `plate_cast_saturnite` | – | `saturnite` | `0x30A4B7` |

Totals: **4 fine + 8 dense + 15 cast + 5 welded = 32 items**, all stack 64, ingredients tab.
Tag name is the original ore-dictionary suffix lower-cased (Desh follows the port's
`forge:ingots/desh` tag rather than the ore name `WorkersAlloy`; its lang material key is
`hbmmat.workersalloy`, the original name). Material stems follow the already-ported
ingot/plate/powder items of each material (`ingot_magnetized_tungsten`,
`plate_dura_steel`, `plate_combine_steel`, `ingot_bismuth_bronze`, …).

Deliberately **not** registered, with reasons read from the originals:

- **Advanced alloy** (`wire_fine_advanced_alloy`, dense/cast variants): `Mats.MAT_ALLOY` is
  commented out (`Mats.java:155`), its `ALLOY` dict frame does not exist, and no autogen item
  registers it — `wire_advanced_alloy.png` and the `*_advanced_alloy` lang keys are legacy
  leftovers (also in `MainRegistry` ignore-mappings). The anvil2 note's "alloy" in its
  fine-wire remainder count comes from that commented line.
- **Strontium** wires/plates: `MAT_STRONTIUM` autogen is FRAGMENT/NUGGET/INGOT/DUST only.
- **`wire_dense_aluminium`, `wire_dense_lead`, `wire_dense_steel`, `wire_fine_titanium`**:
  orphan lang keys and generated models exist in the port (assets audit), but aluminium,
  lead and steel have no `DENSEWIRE` shape and titanium has no `WIRE` shape in `Mats`, so
  registering them would invent items the original never had. Their orphan assets are untouched.
- Bismuth cast plate stays absent for the reason already documented in Parts2
  (`MAT_BISMUTH` has no `CASTPLATE`; the shipped texture override is unused).

## Recipes added (30 JSON + 17 Java-coded entries)

All other ingredients of every row below were verified to exist in the port before porting.
ANY-group ore-dictionary inputs use item arrays (`[plate_cast_tcalloy, plate_cast_cdalloy]`
etc., batt1 assembly precedent); single-material inputs use the per-material Forge tags above.

| Type | Count | Rows (original source) |
|---|---:|---|
| Coil uncraft, shapeless (`coils1/`) | 6 | `hadron_coil_magtung`→4 dense magnetized tungsten, `…_mese`→1 dense dineutronium (MAT_DNT), `…_neodymium`→4, `…_schrabidate`→2, `…_schrabidium`→2, `…_starmetal`→2 dense starmetal (CraftingManager 732–736, 738; gold/chlorophyte were already ported) |
| CM shaped (`cm1/`) | 4 | `cm_block_alloy` (ANY_BISMOIDBRONZE ingot+cast, x4), `cm_block_desh`, `cm_block_tcalloy` (ANY_RESISTANTALLOY, x4), `cm_flux` (`NNN/ZCZ/NNN`, cast zirconium + neutron reflector + reactor core) (CraftingManager 1041–1043, 1059) |
| Chemical plant (`chemical_plant/`) | 2 | `chem.batteryschrabidium` (24 powder schrabidium + 8 bismoid-bronze cast + 8000 HELIUM4, 100t/25000) → schrabidium pack; `chem.batteryquantum` (24 dense BSCCO + 32 charged pellet + 16 CFT ingot, 8000 PERFLUOROMETHYL_COLD in / PERFLUOROMETHYL out, 100t/100000) → quantum pack |
| Assembly (`assembly/`) | 11 | `battery_pack_capacitor_niobium` (12 any-plastic ingot + 24 dense niobium, 100t/1000); fusion block: `fusion_bscco` (variant-0 component, no NBT per `FusionComponentItem.createStack`), `fusion_core` (struct_torus_core), `fusion_klystron`, `fusion_collector`, `fusion_breeder`, `fusion_boiler`, `fusion_mhdt`, `fusion_coupler`, `fusion_plasma_forge` (AssemblyMachineRecipes 574–613 standard branch; blanket/pipes variants were already ported); `watz_end` stability element (resistant welded + 3 boron + 2 welded steel, x3, 100t/100) |
| Crafting shaped | 2 | `watz_pump` (`MPM/PCP/PSP`: Desh motor, resistant cast, bismoid circuit, Dura pipe), `struct_watz_core` (`CBC/BHB/CBC`: advanced circuit, resistant cast, cooler) (CraftingManager 355, 710) |
| Arc welder (`arc_welder/`) | 5 | Welded plates from 2 cast plates: zirconium (600t/10000), tcalloy + cdalloy (1200t/1000000, 1000 OXYGEN), combine steel (1200t/10000000, 1000 REFORMGAS), osmiridium (6000t/50000000, 16000 REFORMGAS) (ArcWelderRecipes 66–81) |
| Plasma forge (Java, `FusionForgeRecipes`) | 9 | The same 5 welds as `plsm.weld*` in original declaration order (zirconium inserted after titanium, TC/CD after aluminium, CMB/osmiridium after tungsten; ignition 500000) + `plsm.dfcemitter`, `plsm.dfcreceiver`, `plsm.dfcinjector`, `plsm.dfcstabilizer` (ignition 50000000, 1200t/10000000, 4000 STELLAR_FLUX each; PlasmaForgeRecipes 290–297) |
| Press (Java, `PressRecipes`) | 4 | WIRE stamp: graphite ingot→8 `wire_fine_carbon`, schrabidium/​magnetized-tungsten ingots→8 fine wires, zirconium ingot tag→8 (PressRecipes WIRE loop; carbon input is direct `ingot_graphite`, its original ingotCarbon registration) |
| Anvil (Java, `AnvilRecipes`) | 4 | Same four fine wires as tier-4 construction recipes, 1 ingot→8 (AnvilRecipes lines 152–156 loop) |

Recipe rows deliberately **not** ported:

- `ass.capacitorspark` — CMB cast plate now exists, but it also needs PERFLUOROMETHYL_COLD in /
  PERFLUOROMETHYL out, and the port `hbm:assembly` serializer has no fluid fields.
- `plsm.dfccore` and the four AMS-core plasma recipes — every one needs a singularity item
  (`singularity` SPARK/STANDARD/BHOLE), which has no port item anywhere.
- ICF plasma-forge recipes (`icfcell/emitter/capacitor/turbo/casing/port/controller/scaffold/
  vessel/structural/core/press`) and `plsm.hde` — outputs are ICF component variants or
  `part_generic`, and several inputs are ANY groups; the port's plasma-forge `Input` is a
  single concrete item, so these are not expressible without a recipe-system change.
  `plsm.plateeuphemium` needs `ingot_euphemium` (not an exotic1 item) and stays out on the
  same basis as before.
- Watz rod/cooler assembly recipes — already ported by the watz slice as a datapack
  (`merge/watz1/watz_assembly/`); their standard inputs never needed exotic items, so they
  stay a datapack and the assembly counts below do not include them.
- Remaining AssemblyMachineRecipes / PrecAssRecipes rows from assembly3/orbusprecass that
  also need `part_generic`, mechanism/shell items, drives, glass-quartz or fluid fields stay
  with their own slices; exotic items were only one of their blockers.
- No fluid-related cast-plate items exist in the original: `plate_cast` is one metadata item
  for every CASTPLATE material, so there is nothing fluid-shaped to port or skip here.

## Test-assertion updates (every numeric/probe change)

| File | Change |
|---|---|
| `HadronCoilsGameTests` | coils1 recipe total 2 → 8 |
| `CustomMachineGameTests` | cm1 recipe total 22 → 26; the four absent-id clauses removed |
| `ChemicalPlantRecipes` (code) | `SKIPPED_NAMES` 20 → 18 entries (batteryschrabidium, batteryquantum removed) |
| `ChemicalPlantGameTests` | loaded 62 → 64, skip list 20 → 18, available 62 → 64 (plus javadoc/comment counts) |
| `Uf6GameTests` | loaded 62 → 64, skip list 20 → 18 |
| `ChemFactoryGameTests` | shared chemical-plant count 62 → 64 |
| `BattPackGameTests` | chem skip-probe loop for schrabidium/quantum removed and both names added to the ported list; assembly absent check narrowed to spark only (niobium now ported) |
| `AssemblyGameTests` | total 215 → 226, plate-pool available 212 → 223, copper `recipeIndex` 155 → 165 (x2 assertions; 10 of the 11 new recipes sort before `plate_copper`, `watz_end` sorts after it) |
| `AssemblyDataGameTests` | total 215 → 226 (x2), available 212 → 223 |
| `PipesGameTests` | total 211 → 226, available 208 → 223 (its counts were already 4 behind the 215/212 asserted by the assembly tests at HEAD), anvil construction 106 → 110, BSCCO fusion-component absence loop removed (recipe now exists) |
| `AnvilRecipePortGameTests` | `TOTAL_CONSTRUCTION` 106 → 110 |
| `FusionStage2GameTests` | plasma-forge table 7 → 16, weld autoswitch group 6 → 11 |
| `ArcWelderGameTests` | recipe total 10 → 15 (x2 assertions); zirconium/tcalloy/cdalloy/osmiridium removed from the skipped-recipe list (`plate_welded_cmb` kept — no such recipe id, the ported one is `plate_welded_combine_steel`) |
| `PressStampGameTests` | total 17 → 21, WIRE stamp count 7 → 11 (plus javadoc count) |
| `ZirconiumGameTests` | recipe-path probe narrowed from `plate_`+`ore_` to `ore_` only (cast/welded zirconium plates and their recipes now exist; `plate_zirconium` and all ore forms stay absent) |

No other test was edited, and no assertion was weakened: every removed absence check is for a
recipe/item that this slice ports and that `ExoticGameTests` now verifies with exact values.

## Tests (11 new, batch `exotic1`, template `empty`)

`ExoticGameTests`: `wireRegistrationTagsAndTints`, `plateRegistrationTagsAndTints`,
`materialPalettesMatchOriginal` (all 21 Mats palettes + counts), `coilUncraftRecipesMatchOriginal`,
`cmRecipesMatchOriginal`, `chemBatteryRecipesMatchOriginal`,
`assemblyCapacitorFusionWatzRecipesMatchOriginal`, `watzCraftingAndArcWelderRecipesMatchOriginal`,
`plasmaForgeWeldAndDfcRecipesMatchOriginal` (incl. dfccore still absent),
`pressAndAnvilFineWireRecipesMatchOriginal`, `assetsModelsAndTexturesExist`
(models, textures and the three override SHA-256 hashes).

## Verification

From `port-1.20.1` after deleting `run/world`, `.\gradlew.bat build runGameTestServer --console=plain`:

- Run 1: 2150 tests, 4 failures — exactly the four stale assertions in
  `PipesGameTests` (assembly/anvil counts + BSCCO absence) and `ZirconiumGameTests`
  (plate recipe probe) itemised above; all 11 new exotic tests passed.
- Run 2 (after those required updates): 2150 tests, 1 failure —
  `blastradiiandblockdestruction`, a listed known flake (it passed in run 1).
- Run 3 (clean re-run, no test weakened): **All 2150 required tests passed :)**,
  `BUILD SUCCESSFUL in 9m 41s` (2139 pre-existing + 11 new). Full log:
  `exotic1_test_run.log` in `port-1.20.1`; excerpt in `merge/exotic1/TEST_OUTPUT.txt`.

## Deviations and limits

- Exotic items live in their own `ExoticRegistration` (per the slice brief), not in
  `PartsRegistration`/`Parts2Registration`/`WeldedPlateRegistration`; those registries and
  their creative counts (14 / 22 / 6) are unchanged. `FusionForgeRecipes.weld()` falls back
  to the exotic registry for the five exotic welded plates.
- Cast/welded plates use the shared greyscale sprites with molten tint only (existing port
  precedent for the basic plates), not per-material baked remaps; generated wires use the
  exact original remap bake. Client rendering was not exercised by the dedicated-server
  tests (same limit as the earlier parts slices).
- DFC/weld plasma-forge rows are Java list entries in `FusionForgeRecipes`, not JSON files:
  the port plasma forge has no JSON recipe serializer, so "exact recipe JSONs" does not apply
  to that family. Everything else above is JSON.
- Merge step: fold `merge/exotic1/lang_<code>.json` into the ten
  `assets/hbm/lang/<code>.json` files (32 keys each), and optionally call
  `ExoticRegistration.register(modBus)` from `HbmPort` — the guard makes it harmless next to
  the self-registration subscriber used in this worktree. Nothing was committed.
