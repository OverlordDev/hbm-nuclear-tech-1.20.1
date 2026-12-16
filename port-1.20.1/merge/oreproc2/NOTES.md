# oreproc2 — remaining ore-processing items and recipes

Worktree `wt-oreproc2`, base commit `41e413d19`. Project `port-1.20.1`. Originals read
completely: `items/ItemEnums.java` (`EnumChunkType`, `EnumAshType`),
`items/special/ItemSchraranium.java`, `ItemUnstable.java`, `ItemNuclearWaste.java`,
`items/tool/WeaponSpecial.java`, `inventory/OreDictManager.java` (material frames),
`inventory/recipes/CentrifugeRecipes.java`, `CrystallizerRecipes.java`, `PurexRecipes.java`,
`CyclotronRecipes.java`, `PlasmaForgeRecipes.java` (plateeuphemium/schrabhammer/fensusan
rows), `ExposureChamberRecipes.java`, `anvil/AnvilRecipes.java` (chunk_rare recycling),
`crafting/SmeltingRecipes.java` (chunk/euphemium/schraranium rows),
`inventory/recipes/ShredderRecipes.java` (schraranium rows), `handler/BobmazonOfferFactory.java`
(special index 11), `blocks/generic/BlockOre.java`/`BlockResourceStone.java` (chunk drops),
and the ten original `assets/hbm/lang/*.lang` files. Context: `merge/audit_gaps/REPORT.md`
§B/§C, `merge/recipes2b/NOTES.md` §12, `merge/chemblk1/NOTES.md`.

New package `com.hbm.port.item.oreproc2` (7 items, see §1). Guarded
`register(IEventBus)` plus `@Mod.EventBusSubscriber` `FMLConstructModEvent`
self-registration; **`HbmPort.java` was not edited** — merge step: optionally call
`OreProc2Registration.register(modBus)` from `HbmPort` (the guard makes it a no-op next to
the subscriber). Existing lang JSONs, `MaterialGameTests.java`, originals and unrelated
tests were not edited. No commit.

## 1. New items (7, package `com.hbm.port.item.oreproc2`)

| Port id | Original | Stack / rarity | Creative tab (original) | Texture (byte-identical) |
|---|---|---|---|---|
| `ingot_euphemium` | `ItemCustomLore`, epic, partsTab | 64 / EPIC | ingredients | `ingot_euphemium.png` |
| `nugget_euphemium` | `ItemCustomLore`, epic, partsTab | 64 / EPIC | ingredients | `nugget_euphemium.png` |
| `ingot_schraranium` | `ItemSchraranium`, partsTab | 64 / COMMON | ingredients | `ingot_schraranium.png` |
| `ingot_u238m2` | `ItemUnstable(350, 200)`, creativeTab null | 64 / COMMON | none (as original) | `ingot_u238m2.png` |
| `schrabidium_hammer` | `WeaponSpecial(tMatHammmer)`, stack 1, no tab | 1 / COMMON | none (as original) | `schrabidium_hammer.png` |
| `nuclear_waste_vitrified` | `ItemNuclearWaste`, partsTab | 64 / COMMON | ingredients | `nuclear_waste_vitrified.png` |
| `ash_fullerene` | `powder_ash` meta 5 FULLERENE (flattened like `ash_wood`/`ash_coal`/…) | 64 / COMMON | ingredients | `powder_ash.fullerene.png` -> `ash_fullerene.png` |

Deviations (documented in the class javadoc): `ingot_u238m2` held-timer nuke explosion and
meta display names not ported; `schrabidium_hammer` weapon stats not ported (plain stack-1
item); `ingot_schraranium` LBSM nikonium display swap dropped (LBSM defaults off);
`nuclear_waste_vitrified` custom dropped-entity lifespan not ported (as with the port's
other waste items). All 26 `crystal_*` items already existed; none was re-registered.
`nuclear_waste_vitrified_tiny` stays unported (no recipe in this slice outputs or consumes
it).

## 2. `chunk_ore` variants

All five original variants (`EnumChunkType` RARE 0 / MALACHITE 1 / CRYOLITE 2 / MOONSTONE 3 /
ILMENITE 4) were already registered by earlier slices following the `chemblk1` flattening —
`chunk_rare`, `chunk_moonstone`, `chunk_ilmenite` (chemblk), `chunk_malachite` (stones),
`chunk_cryolite` (HbmPort) — with byte-identical textures/models/lang. Nothing was
re-registered; `OreProc2GameTests.chunkVariantsKeepOriginalIdsTagsAndAssets` pins all five
ids, metas, lang keys and assets, and the absence of an invented `chunk_ore` item.

Obtaining routes audited against the originals (already ported unless noted):
smelting `ore_aluminium -> chunk_cryolite x1` (2.5 XP) and `ore_meteor_aluminium ->
chunk_cryolite x16` (10 XP, + blasting) exist; **new:** `ore_meteor_rareearth ->
chunk_rare x16` (10 XP, smelting + blasting, `SmeltingRecipes` line 50 — the aluminium
twin was already ported, the rareearth twin was not); stone-resource malachite drop
(`stone_resource_malachite` loot) exists; shredder `chunk_rare -> powder_desh_mix` and
`ore_aluminium -> chunk_cryolite x2` exist; centrifuge TI ore -> `chunk_ilmenite x2` and
AL ore -> `chunk_cryolite x2` ported in §3; crystallizer `moon_turf -> chunk_moonstone`
ported in §4. The `ore_rare`/`ore_gneiss_rare` block drops (chunk_rare x1, fortune-scaled)
stay absent because those blocks are kept out by the ore slices (§6).

## 3. Centrifuge tables (105 -> 149; +44)

JSONs in `data/hbm/recipes/centrifuge_*.json`. `lbs` picks the non-LBSM branch everywhere
(`GeneralConfig.enableLBSM` defaults false; `enableLBSMSimpleCentrifuge` defaults true but
is gated by `enableLBSM`).

Ore rows (18 new): `chunk_rare` -> cobalt_tiny 2 / boron_tiny 2 / niobium_tiny 2 /
nugget_zirconium 3; iron ore -> powder_iron 1x3 + gravel; gold ore -> powder_gold 1x3 +
gravel; diamond ore -> powder_diamond 1x3 + gravel; emerald ore -> powder_emerald 1x3 +
gravel; titanium ore -> powder_titanium 1 / **chunk_ilmenite 2** / powder_iron 1 + gravel;
nether quartz ore -> powder_quartz 1x2 / powder_lithium_tiny 1 + netherrack; tungsten ore
-> powder_tungsten 1x2 / powder_iron 1 + gravel; aluminium ore -> **chunk_cryolite 2** /
powder_titanium 1 / powder_iron 1 + gravel; schrabidium ore -> powder_schrabidium 1x2 /
nugget_solinium 1 + gravel; beryllium ore -> powder_beryllium 1x2 / powder_emerald 1 +
gravel; fluorite ore -> fluorite 3x2 / gem_sodalite 1 + gravel; lapis ore -> powder_lapis 6 /
powder_cobalt_tiny 1 / gem_sodalite 1 + gravel; `block_euphemium_cluster` ->
nugget_euphemium 7 / powder_schrabidium 4 / ingot_starmetal 2 / nugget_solinium 2;
cobalt ore -> powder_cobalt 2 / powder_iron 1 / powder_copper 1 + gravel;
`powder_tektite` -> powder_meteorite_tiny 1 / powder_paleogenite_tiny 1 /
powder_meteorite_tiny 1 / dust 6; `ash_coal` (powder_ash COAL) -> powder_coal_tiny 2 /
powder_boron_tiny 1 / dust_tiny 6 (three outputs); blaze rod -> blaze_powder 1x2 /
powder_fire 1x2. Ore-dict inputs use `forge:ores/*` tags (see §5); the 9 pre-existing rows
(coal, lignite, copper, lead, plutonium, redstone, thorium, uranium, slag) are untouched.

Crystal rows (26 new, `crystal_<mat>` inputs, exact original outputs): coal (coal powder
3x3 + lithium_tiny 1), iron (2/2/ti 1/li_tiny 1), gold (2/2/mercury 1/li_tiny 1), redstone
(3x3/mercury 3), lapis (4/4/cobalt 1/sodalite 2), diamond (1x4), uranium (2/2/ra226 2/
li_tiny 1), thorium (2/2/powder_uranium 1/ra226 1), plutonium (2/2/polonium 1/li_tiny 1),
titanium (2/2/iron 1/li_tiny 1), sulfur (4/4/iron 1/mercury 1), niter (3x3/li_tiny 1),
copper (2/2/sulfur 1/cobalt_tiny 1), tungsten (2/2/iron 1/li_tiny 1), aluminium
(**chunk_cryolite 3**/titanium 1/iron 1/li_tiny 1), fluorite (4/4/sodalite 2/li_tiny 1),
beryllium (2/2/quartz 1/li_tiny 1), lead (2/2/gold 1/li_tiny 1), schraranium
(schrabidium nugget 2x2/uranium nugget 2/neptunium nugget 2), schrabidium (2/2/plutonium
powder 1/li_tiny 1), rare (desh_mix 1x2/zirconium nugget 2x2), phosphorus (fire powder
3x2/phosphorus ingot 2/blaze powder 2), trixite (plutonium 2/cobalt 3/niobium 2/nitan_mix
1), lithium (2/2/quartz 1/fluorite 1), starmetal (dura powder 3/cobalt 3/astatine 2/
mercury 5), cobalt (2/iron 3/copper 3/li_tiny 1).

Still skipped (centrifuge): RAREEARTH ore, `ore_tikite`, `ore_nether_fire` (blocks kept
out by the ore slices, §6) and the certus-quartz compat row (external Applied
Energistics ore-dict entry; the original registers it only when that mod's crystal is
present).

## 4. Crystallizer tables (227 -> 283; +56)

JSONs in `data/hbm/recipes/crystallizer/`. Ore->crystal rows are 600 t, productivity 0.05,
acid PEROXIDE 500 unless noted SULFURIC_ACID 500 (`sulfur` variable in the original):
coal/iron/gold/redstone/lapis/diamond/sulfur/niter/copper/aluminium/fluorite/beryllium/
lead ores -> matching `crystal_*`; uranium/thorium/plutonium/titanium/tungsten/schrabidium/
lithium/cobalt ores -> matching crystal in SULFURIC_ACID; `oreCinnabar` -> crystal_cinnebar;
`gravel_diamond` -> crystal_diamond; `ingot_schraranium` (SRN.ingot) ->
crystal_schraranium. Thorium covers the original `TH232.all(ONLY_ORE)` loop with the one
port ore block (`forge:ores/thorium`).

Utility rows ported with exact values: powder_calcium -> powder_cement 8 (100 t, prod 0.1,
REDMUD 75); sand -> ingot_fiberglass (100 t, 0.15, PEROXIDE 500); silicon ingot -> quartz 2
(100 t, 0.1, OXYGEN 250); borax -> powder_boron_tiny 3 (600 t, 0.25, SULFURIC_ACID);
coal block -> block_graphite (600 t, PEROXIDE 500 — the values of the pre-existing
hard-coded `PileRegistration.graphiteRecipe()` fallback, now also a JSON row);
cobblestone -> reinforced_stone (100 t); gravel_obsidian -> brick_obsidian (100 t);
coal_infernal -> solid_fuel (100 t); stone_gneiss -> powder_lithium (100 t, 0.25);
white dye (1.7.10 dye meta 15) -> slime_ball 4 (20 t, SULFURIC_ACID 250); bone ->
slime_ball 16 (20 t, SULFURIC_ACID 1000); scrap_oil -> nugget_arsenic (100 t, 0.3, req 16,
RADIOSOLVENT 100); ash_fullerene -> ingot_cft (600 t, 0.1, req 4, XYLENE 1000);
powder_diamond -> diamond, powder_emerald -> emerald, powder_lapis -> blue_dye (dye meta
4), all 100 t; powder_semtex_mix -> ingot_semtex (600 t); powder_desh_ready -> ingot_desh
(600 t); powder_meteorite -> fragment_meteorite (100 t); powder_cadmium -> ingot_rubber 16
(100 t, FISHOIL 4000); ingot_biorubber (LATEX.ingot) -> ingot_rubber (20 t, 0.15,
SOURGAS 25); powder_sawdust -> cordite (20 t, 0.25, NITROGLYCERIN 250);
rebar -> concrete_rebar (1 t, CONCRETE 1000 — JSON row; the identical hard-coded fallback
in `CrystallizerRecipes.getOutput` is kept and now shadowed by the JSON);
powder_impure_osmiridium -> crystal_osmiridium (600 t, SCHRABIDIC 1000);
oil_tar (crude) -> oil_tar_wax (20 t, CHLORINE 250), crack/paraffin -> wax (20 t, CHLORINE
100), wax -> pellet_charged (200 t, IONGEL 500), paraffin -> pill_red (200 t, ESTRADIOL
250); sand -> clay (20 t, COLLOID 1000); powder_quartz (NETHERQUARTZ dust) ->
ball_dynamite 4 (20 t, NITROGLYCERIN 250); moon_turf -> chunk_moonstone (1200 t, req 16,
PEROXIDE 500).

Still skipped (crystallizer): `oreRareEarth`/`ore_tikite`/`ore_nether_fire` inputs (§6);
MALACHITE ingot -> copper scrap (output is an NBT-carrying `ItemScraps` stack,
`MaterialStack(MAT_COPPER, INGOT.q(1))` — the JSON serializer cannot carry material NBT);
the 24-row scrap_plastic -> circuit_star_piece loop and the 18 chemical-dye rows (the
`scrap_plastic`/`circuit_star_piece`/`chemical_dye` item families are unregistered in the
port — circuit/dye slice territory); meteorite_sword_treated -> etched (the 12-tier
meteorite sword family is unported); the certus-quartz compat row (external mod, as in
§3); the white-phosphorus-dust and cinnabar-dust compat rows (dead in the original too:
`P_WHITE.dust()` and `CINNABAR.dust()` are never assigned an item, so both rows only ever
fired on another mod's dust).

## 5. Tags

New item tags (original frame contents, port blocks only): `forge:ores/schrabidium`
(4 blocks), `forge:ores/lithium` (gneiss lithium), `forge:ores/diamond` (vanilla +
deepslate + gravel_diamond + sellafield), `forge:ores/emerald` (vanilla + deepslate +
sellafield), `forge:ores/lapis` and `forge:ores/redstone` and `forge:ores/coal` (vanilla +
deepslate; the original frames rely on Forge's vanilla ore entries for these). Extended
`forge:ores/iron` and `forge:ores/gold` with the vanilla + deepslate ores (Forge registered
them under `oreIron`/`oreGold` in 1.7.10; the port tags held only the gneiss variants).
Single-item frames (chunk_rare, ingot_schraranium, the dusts) are named directly, as in
earlier slices. `KEY_SAND` ("sand" ore-dict) maps to the direct `minecraft:sand` item (the
port has no forge:sand tag).

## 6. Remaining skipped rows audited

- **PUREX 42 -> 50 loaded, 10 -> 2 skipped.** Ported: `purex.pwrhes326` (solinium 3 /
  lead 2 / nugget_euphemium 1 / waste_tiny 6; 100 t / 2500 HE, KEROSENE 500 + NITRIC_ACID
  250, group `autoswitch.pwr`), `purex.pwrhes327` (australium 4 / lead 1 / euphemium 1 /
  waste_tiny 6), `purex.watzschrab` (solinium 15 / euphemium 3 / nuclear_waste 2 + WATZ
  1000; 60 t / 10000 HE, group `autoswitch.watz`), `purex.watzhes` (17 / 1 / 2),
  `purex.vitliquid`/`vitgaseous` (sand_mix_lead + WASTEFLUID/WASTEGAS 1000 ->
  nuclear_waste_vitrified 1; 100 t / 1000 HE), `purex.vitsolid` (sand_mix_lead +
  nuclear_waste 4 -> vitrified 4; 300 t), `purex.schraranium` (ingot_schraranium ->
  schrabidium/uranium/neptunium nuggets 3/3/2; 200 t / 1000 HE, KEROSENE 2000 +
  NITRIC_ACID 1000, wrapper `purex.schrab`). Still skipped: `purex.watznaqadah` /
  `purex.watznaqadria` — conditional on the external `nuggetNaquadria` ore-dict entry in
  the original; HBM defines no naquadria item, so there is nothing faithful to register.
  Groups now: zirnox 9, PWR 15, schrab 3, pile 4, watz 10.
- **Cyclotron 40 ported / 2 skipped (unchanged).** Both `dustPhosphorus` targets stay
  skipped: the original ore-dict name has no HBM item (`P_WHITE` has no `.dust()` call;
  `P_RED.dust(powder_fire)` registers under `dustRedPhosphorus`). Registering an invented
  `powder_phosphorus` would not be faithful, so the rows keep their recorded reason.
- **Plasma forge 48 -> 51.** `plsm.plateeuphemium` (1,000,000 ignition, 600 t /
  10,000,000 HE, plate_euphemium x4 from ingot_euphemium 4 / astatine powder 3 / bismuth
  powder 1 / volcanic gem 1 / osmiridium ingot 1), `plsm.schrabhammer` (25,000,000, 6000 t
  / 10,000,000 HE, block_schrabidium 35 / yharonite billet 64x2 / coin_ufo 1 /
  meteorite fragment 64x8), `ass.fensusan` (50,000,000, 6000 t / 50,000,000 HE,
  machine_battery_redd from electronium ingot 64 / quantum battery_pack 1 / welded
  osmiridium 64x2 / bismoid-bronze cast 64 / cast combine steel 32 / dense magnetized
  tungsten 32 / dineutronium plate 64 / magic powder 64 / ingot_u238m2 1 / CFT ingot
  64x2; expensive alternates dropped as everywhere). Weld group stays 11.
- **Exposure chamber 2 -> 4** (appended, indices stable): particle_higgs + uranium ingot
  (`forge:ingots/uranium`) -> ingot_schraranium; particle_dark + plutonium ingot
  (`forge:ingots/plutonium`) -> ingot_euphemium.
- **Anvil 122 -> 123** (appended last): chunk_rare recycling, tier 2 (fragment_boron 1.0 +
  0.5, fragment_lanthanium 0.1, fragment_cobalt 1.0 + 0.5, fragment_cerium 0.1,
  fragment_neodymium 0.5, fragment_niobium 0.5).
- **Shredder 133 -> 135**: ingot_schraranium -> nugget_schrabidium 2;
  crystal_schraranium -> nugget_schrabidium 3 (JSON rows).
- **Smelting**: powder_euphemium -> ingot_euphemium (10 XP); ingot_schraranium ->
  nugget_schrabidium 1 (2 XP); ore_meteor_rareearth -> chunk_rare 16 (10 XP) + blasting.
- **Bobmazon special 25+30 -> 26+29** (caps 149 -> 165, pages stay 8, steel offers
  21 -> 22): `ingot_euphemium` x8 STEEL 16 at source index 11 is now retained.
- **SILEX 35 -> 39 ported / 260 -> 256 skipped** (auto-enabled by the new items through
  the lookup table): ingot_schraranium recipe, both schrabidium long-waste recipes
  (nugget_euphemium outputs) and the FULLERENE fluid recipe (ash_fullerene; the table's
  output id was corrected from `powder_ash_fullerene` to the flattened port id). The only
  remaining non-RBMK skip is the ore_tikite row. `NukeCustomNuke`'s euphemium stage
  entries now resolve as well.
- Blocks kept out by the ore slices stay out (`ore_tikite`, `ore_nether_fire`,
  `ore_rare`, `ore_gneiss_rare` — pinned absent by `OreGameTests`/`Ores2GameTests`);
  their centrifuge/crystallizer rows stay skipped with that reason.

## 7. Test-assertion updates (every numeric change)

| File | Change |
|---|---|
| `OreProcGameTests` | crystallizer 227 -> 283 |
| `Bedrock1GameTests` | centrifuge 105 -> 149, crystallizer 227 -> 283, shredder 133 -> 135 |
| `CyclotronGameTests` | PUREX 42 -> 50, skip list 10 -> 2, groups pwr 13 -> 15 / watz 8 -> 10 |
| `Recipes2bGameTests` | plasma 48 -> 51 (absence loop inverted to presence), crystallizer 227 -> 283, anvil 122 -> 123, PUREX 42/10/13/8 -> 50/2/15/10 (euphemium rows now present), Bobmazon special 25 -> 26, caps 149 -> 165, special skipped 30 -> 29 |
| `ExoticGameTests`, `ExpGameTests`, `FusionStage2GameTests` | plasma table 48 -> 51 |
| `AnvilRecipePortGameTests`, `PipesGameTests`, `PartsAutoGameTests` | anvil construction 122 -> 123 |
| `BobmazonGameTests` | special Expect table +1 row (ingot_euphemium, source 11), counts 25/30 -> 26/29, caps 149 -> 165, steel 21 -> 22, order probes pu239 15 -> 16 / electronium 24 -> 25, sat_laser purchase index 21 -> 22 |
| `SilexGameTests` | ported 35 -> 39, skipped 260 -> 256, entry list 35 -> 39 (+ comment) |
| `WasteGameTests` | vitrified absence probe inverted for the regular item (tiny stays absent) |
| `NukeBomb2GameTests` | euphemium table-absence probe inverted to presence |
| `Ores2GameTests` | ore_meteor_rareearth smelting-absence probe replaced by exact chunk_rare values (16, 10 XP, 200 t) |

No other test referenced the changed counts (2358 tests green, §9).

## 8. Deviations

- Centrifuge/crystallizer ore inputs use the port `forge:ores/*` tags (§5); for sulfur the
  original frame also includes a stone-resource variant with no port block, so the tag
  holds the three ported blocks.
- Crystallizer sand rows use direct `minecraft:sand` (§5); dye rows use the 1.20.1 dye
  items for the 1.7.10 dye metas (15 white, 4 blue).
- The coal-block -> graphite and rebar -> concrete_rebar crystallizer rows duplicate the
  pre-existing hard-coded fallbacks in `CrystallizerRecipes.getOutput` with identical
  values; the JSON rows take precedence and the fallbacks are kept.
- Item behavior deviations are listed in §1. Client rendering/sound of the new items was
  not exercised (dedicated-server GameTests only), as in previous slices.
- Lang fragments: `merge/oreproc2/lang_<code>.json` (10 locales, 7 keys each:
  `item.hbm.<id>`); values are the original `.lang` names verbatim with en_US fallback
  where a locale lacks the key (merge step: fold into `assets/hbm/lang/<code>.json`).

## 9. Verification

Deleted `run/world`, then `.\gradlew.bat build runGameTestServer --console=plain`:
run 1 (7 failures: 2 new tests, plasma count in ExpGameTests, shredder count, Bobmazon
order probes, the plate-output count in the new plasma row, the texture folder, and the
known `parasitemaggotisarthropodandhunts` flake), run 2: **All 2358 required tests
passed**, BUILD SUCCESSFUL (2348 pre-existing + 10 new). See `TEST_OUTPUT.txt`.
Temporary audit/generator scripts and run logs were deleted. No commits made.
`HbmPort.java`, existing lang JSONs, `MaterialGameTests.java` and the originals are
untouched.

## Files

New Java: `item/oreproc2/OreProc2Registration.java` (104 lines),
`item/oreproc2/OreProc2GameTests.java` (512 lines).
New resources: 7 item models + 7 textures (byte-identical), 7 new `forge:ores` tags
(schrabidium/lithium/diamond/emerald/lapis/redstone/coal) + iron/gold tag extensions,
44 centrifuge + 56 crystallizer + 8 PUREX JSONs, 2 smelting + 1 blasting + 2 shredder JSONs.
Edited existing Java: `FusionForgeRecipes`, `PurexRecipes`, `ExposureChamberRecipes`,
`AnvilRecipes`, `SilexRecipes`, `BobmazonOffers`, and the 13 test files in §7.
Lang: 10 fragments à 7 keys in `merge/oreproc2/`.
