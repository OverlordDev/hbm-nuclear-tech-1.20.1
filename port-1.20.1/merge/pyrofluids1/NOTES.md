# pyrofluids1 — missing pyro/oil fluids audit + unblocked recipes (1.7.10 -> 1.20.1)

Worktree `wt-pyrofluids1`, project `port-1.20.1`. No commit. `HbmPort.java`, existing lang
JSONs, `MaterialGameTests.java` and originals untouched. No new registration class: the fluid
types already exist in the shared catalog (see §1), so this slice extends the existing
registration in place with recipe JSONs only; no `HbmPort` merge call is needed.

## 1. Missing-fluid audit (original `Fluids` vs port `HbmFluids`): none missing

Independent diff of `src/main/java/com/hbm/inventory/fluid/Fluids.java` (156 `new FluidType`
constructor assignments + `TITANIUM_TETRACHLORIDE` with forced id 156 = 157 entries, 157
`metaOrder` adds) against `com.hbm.port.api.fluid.HbmFluids.create(...)` calls:

- Port creates: **157**. Missing in port: **none**. Extra in port: **none**.
- Colours: all 157 constructor colours match the original exactly (0 diffs).
- Original ordinals are not kept (append-only ids 0..156 keep existing ids stable);
  `TITANIUM_TETRACHLORIDE` keeps id 156 in both. Traits/colours/temperatures/acid flags are
  pinned by the pre-existing `HbmFluidCatalogGameTests` (157 entries) and re-pinned for the
  pyro family by `PyroFluids1GameTests.pyroFamilyFluidsKeepOriginalIdentity`.
- Lang: every `hbmfluid.<name>` key for the pyro/oil family already exists in all 10 port
  locales, so this slice adds **no new lang keys**; `merge/pyrofluids1/lang_<code>.json` x10
  are empty objects documenting that.

So the audit-gap performed the registration in an earlier slice (`merge/fluids3` era); what
remained was the recipes those machine slices skipped while the fluids were absent. The
pyro-family rows (port id / colour / type / key traits; "flam" = constructor FT_Flammable,
the value the port carries because its `registerCalculatedFuel` pass is unported):

| port id | name | colour | type | traits (constructor table) |
|---:|---|---|---|---|
| 61 | HEATINGOIL | 0x211806 | liquid | flam 150,000; combustible LOW 100,000; LIQUID VISCOUS P_OIL |
| 62 | RECLAIMED | 0x332B22 | liquid | flam 100,000; combustible LOW 200,000; LIQUID VISCOUS P_FUEL |
| 63 | PETROIL | 0x44413D | liquid | flam 125,000; combustible MEDIUM 300,000; LIQUID P_FUEL |
| 65 | LPG | 0x4747EA | liquid | flam 200,000; combustible HIGH 400,000; LIQUID P_LIQUID_GAS |
| 67 | BIOFUEL | 0xEEF274 | liquid | flam 150,000; combustible HIGH 400,000; LIQUID P_FUEL |
| 78 | COALGAS | 0x445772 | liquid | flam 75,000; combustible MEDIUM 150,000; LIQUID P_FUEL |
| 89 | NAPHTHA_CRACK | 0x595744 | liquid | flam 125,000; combustible MEDIUM 200,000; LIQUID VISCOUS P_FUEL |
| 90 | LIGHTOIL_CRACK | 0x8C7451 | liquid | flam 200,000; combustible MEDIUM 500,000; LIQUID P_FUEL |
| 91 | DIESEL_CRACK | 0xF2EED5 | liquid | flam 200,000; combustible HIGH 450,000; LIQUID P_FUEL |
| 104 | SYNGAS | 0x131313 | gas | GASEOUS only (calculated fuel unported) |
| 107 | HEAVYOIL_VACUUM | 0x131214 | liquid | LIQUID VISCOUS P_OIL |
| 108 | REFORMATE | 0x835472 | liquid | LIQUID VISCOUS P_FUEL |
| 109 | LIGHTOIL_VACUUM | 0x8C8851 | liquid | LIQUID P_FUEL |
| 110 | SOURGAS | 0xC9BE0D | gas | ACID; GASEOUS corrosive 10, poison; polluting |
| 111 | XYLENE | 0x5C4E76 | liquid | LIQUID VISCOUS P_FUEL |
| 112 | HEATINGOIL_VACUUM | 0x211D06 | liquid | LIQUID VISCOUS P_OIL |
| 113 | DIESEL_REFORM | 0xCDC3C6 | liquid | LIQUID P_FUEL |
| 114 | DIESEL_CRACK_REFORM | 0xCDC3CC | liquid | LIQUID P_FUEL |
| 115 | KEROSENE_REFORM | 0xFFA5F3 | liquid | LIQUID P_FUEL |
| 116 | REFORMGAS | 0x6362AE | gas | GASEOUS P_GAS |
| 124 | FISHOIL | 0x4B4A45 | liquid | LIQUID P_FUEL |
| 125 | SUNFLOWEROIL | 0xCBAD45 | liquid | LIQUID P_FUEL |
| 146 | NAPHTHA_DS | 0x63614E | liquid | LIQUID VISCOUS P_FUEL |
| 147 | LIGHTOIL_DS | 0x63543E | liquid | LIQUID P_FUEL |
| 156 | TITANIUM_TETRACHLORIDE | 0xDBF796 | liquid | LIQUID (NOWATER symbol, no acid flag) |

Plus the already-present partners these recipes use: COALCREOSOTE (54), WOODOIL (55),
OIL_COKER/NAPHTHA_COKER/GAS_COKER (51/52/53), LUBRICANT (64), VITRIOL (148), SLOP (149),
WATZ (72), REDMUD (127), CALCIUM_SOLUTION (133), SULFURIC_ACID (98), SPENTSTEAM (5),
COLLOID (117), MERCURY (56), BIOGAS (66). Forge-level fluids (`com.hbm.port.fluid.HbmFluids`,
AIRBLAST/FLUE) are a separate layer and unchanged; the originals have no per-fluid textures or
buckets beyond the canister/gastank container layer, which the port omits globally.

### Calculation convention for the auto recipes (deviation, documented)

`registerSFAuto` (pyro/solidifier) and coker `registerAuto` divide by the fluid's
`FT_Flammable` (pyro/solidifier) or max(flammable, combustible) (coker) **at original runtime**,
i.e. after `Fluids.registerCalculatedFuel` replaced/added those traits from the spreadsheet
formulas. The port deliberately does not port that pass and carries constructor values instead
(existing decision, see `HbmFluids` SMEAR/CRACKOIL comments and the 13 pre-existing pyro
recipes, e.g. SMEAR 14,000 mB from the constructor 50,000). This slice follows the port table
where a constructor trait exists, and uses the original calculated value where the port has no
trait at all (the calculated pass is the only source of those traits in 1.7.10):

calculated flammable used: HEATINGOIL_VACUUM 1,370,000; DIESEL_REFORM 1,370,000
(= DIESEL calc 550,000 x 2.5); DIESEL_CRACK_REFORM 1,280,000; KEROSENE_REFORM 6,400,000;
LIGHTOIL_VACUUM 3,000,000; REFORMATE 2,400,000; XYLENE 3,150,000; SOURGAS 250,000;
REFORMGAS 10,500,000; HEAVYOIL_VACUUM comb 234,000; NAPHTHA_DS comb 330,000;
LIGHTOIL_DS comb 4,400,000; COALCREOSOTE flam 250,000; WOODOIL flam 110,000;
FISHOIL flam 75,000; SUNFLOWEROIL flam 50,000; SYNGAS flam 1,650,000.
Rounding (`>10000: -%1000; >1000: -%100; >100: -%10`) and the `(int)` cast are the originals'.

## 2. Recipes ported (145 new JSONs + 2 tag files)

### Pyro oven `hbm:pyro_oven`: 13 -> 40 loaded, 30 skipped (bedrock, §3)

Solid-fuel auto (60 t, -> 1 `hbm:solid_fuel`): HEATINGOIL 4,800; HEATINGOIL_VACUUM 520;
RECLAIMED 7,200; PETROIL 5,700; NAPHTHA_CRACK 5,700; DIESEL_REFORM 520; DIESEL_CRACK 3,600;
DIESEL_CRACK_REFORM 560; LIGHTOIL_CRACK 3,600; LIGHTOIL_VACUUM 240; KEROSENE_REFORM 110;
SOURGAS 2,800; REFORMGAS 68; LPG 3,600; BIOFUEL 4,800; REFORMATE 300; XYLENE 220.

Explicit: STEAM 500 + coal gem/dust -> SYNGAS 1,000 (100 t); STEAM 250 + any coke -> SYNGAS
1,000 (100 t, new tag `hbm:any_coke` = coke_coal/coke_lignite/coke_petroleum, the port form of
`ANY_COKE.gem()`); biomass x4 -> SYNGAS 1,000 + charcoal (100 t); SYNGAS 2,000 + tungsten dust
(`forge:dusts/tungsten`) -> SPENTSTEAM 1,000 + ingot_tungsten_carbide (300 t);
HEAVYOIL 500 + coal gem/dust/any coke -> COALGAS 1,000 (50 t); GAS_COKER 4,000 -> REFORMGAS 100
(60 t); TITANIUM_TETRACHLORIDE 1,000 -> CHLORINE 125 + ingot_titanium x5 (60 t).
Original total is 70 entries (26 SF + 30 bedrock + 14 explicit); the pyrocoker notes' "56"
counted only SF+bedrock. Loaded 40, skipped 30 (bedrock only).

### Coker `hbm:coker`: 7 -> 33 loaded, 0 skipped

registerAuto (-> 1 coke_petroleum + byproduct = max(10, mB/10)): HEAVYOIL_VACUUM 3,500 ->
REFORMATE 350; COALCREOSOTE 3,200 -> NAPHTHA_COKER 320; HEATINGOIL 5,400 -> OIL_COKER 540;
HEATINGOIL_VACUUM 470 -> OIL_COKER 47; RECLAIMED 4,100 -> NAPHTHA_COKER 410; NAPHTHA_DS 2,400 ->
NAPHTHA_COKER 240; NAPHTHA_CRACK 4,100 -> NAPHTHA_COKER 410; DIESEL_REFORM 230 -> NAPHTHA_COKER 23;
DIESEL_CRACK 1,800 -> GAS_COKER 180; DIESEL_CRACK_REFORM 250 -> GAS_COKER 25; LIGHTOIL_DS 180 ->
GAS_COKER 18; LIGHTOIL_CRACK 1,600 -> GAS_COKER 160; LIGHTOIL_VACUUM 180 -> GAS_COKER 18;
BIOFUEL 2,000 -> GAS_COKER 200; REFORMATE 130 -> GAS_COKER 13; XYLENE 100 -> GAS_COKER 10;
FISHOIL 10,000 -> MERCURY 1,000; SUNFLOWEROIL 16,000 -> GAS_COKER 1,600.
All other: WOODOIL 3,000 -> charcoal + GAS_COKER 300. Explicit: WATZ 4,000 -> ingot_mud x4 (no
byproduct); REDMUD 450 -> iron_ingot + MERCURY 50; LUBRICANT 12,000 -> coke + OIL_COKER 1,200;
CALCIUM_SOLUTION 125 -> powder_calcium + SPENTSTEAM 100; SOURGAS 1,000 -> sulfur + GAS_COKER 150;
SLOP 1,000 -> powder_limestone + COLLOID 250; VITRIOL 4,000 -> powder_iron + SULFURIC_ACID 500.

### Catalytic cracker `hbm:cracking`: 6 -> 12 loaded, 0 skipped

DIESEL_CRACK -> KEROSENE 40 + PETROLEUM 30; WOODOIL -> HEATINGOIL 40 + AROMATICS 10;
XYLENE -> AROMATICS 80 + PETROLEUM 20; HEATINGOIL_VACUUM -> HEATINGOIL 80 + REFORMGAS 20;
REFORMATE -> UNSATURATEDS 40 + REFORMGAS 60; BIOGAS -> PETROLEUM 20 + AROMATICS 20 (per 100 mB).

### Fraction tower `hbm:fraction`: 1 -> 19 loaded, 0 skipped

HEAVYOIL_VACUUM -> SMEAR 40 + HEATINGOIL_VACUUM 60; SMEAR -> HEATINGOIL 60 + LUBRICANT 40;
NAPHTHA -> HEATINGOIL 40 + DIESEL 60; NAPHTHA_DS -> XYLENE 60 + DIESEL_REFORM 40;
NAPHTHA_CRACK -> HEATINGOIL 30 + DIESEL_CRACK 70; LIGHTOIL -> DIESEL 40 + KEROSENE 60;
LIGHTOIL_DS -> DIESEL_REFORM 60 + KEROSENE_REFORM 40; LIGHTOIL_CRACK -> KEROSENE 70 + PETROLEUM 30;
COALOIL -> COALGAS 30 + OIL 70; COALCREOSOTE -> COALOIL 10 + BITUMEN 90;
REFORMATE -> AROMATICS 40 + XYLENE 60; LIGHTOIL_VACUUM -> KEROSENE 70 + REFORMGAS 30;
EGG -> CHOLESTEROL 50 + RADIOSOLVENT 50; OIL_COKER -> CRACKOIL 30 + HEATINGOIL 70;
NAPHTHA_COKER -> NAPHTHA_CRACK 75 + LIGHTOIL_CRACK 25; GAS_COKER -> AROMATICS 25 + CARBONDIOXIDE 75;
CHLOROCALCITE_MIX -> CHLOROCALCITE_CLEANED 50 + COLLOID 50;
BAUXITE_SOLUTION -> REDMUD 50 + SODIUM_ALUMINATE 50 (per 100 mB).

### Refinery `hbm:refinery`: 1 -> 4 loaded, 0 skipped

HOTCRACKOIL -> NAPHTHA_CRACK 40/LIGHTOIL_CRACK 30/AROMATICS 15/UNSATURATEDS 15 + oil_tar_crack;
HOTOIL_DS -> HEAVYOIL 30/NAPHTHA_DS 35/LIGHTOIL_DS 20/UNSATURATEDS 15 + oil_tar_paraffin;
HOTCRACKOIL_DS -> NAPHTHA_DS 35/LIGHTOIL_DS 35/AROMATICS 15/UNSATURATEDS 15 + oil_tar_paraffin
(per 100 mB; the tar items already existed as solidifier outputs).

### Solidifier `hbm:solidifier`: 10 -> 47 loaded, 0 skipped

Explicit: LAVA 1,000 -> obsidian; MERCURY 125 -> ingot_mercury; BIOGAS 250 -> biomass_compressed x4;
SALIENT 1,280 -> bio_wafer x8; ENDERJUICE 100 -> ender_pearl; WATZ 1,000 -> ingot_mud;
REDMUD 450 -> iron_ingot; SODIUM 100 -> powder_sodium; LEAD 100 -> ingot_lead;
SLOP 250 -> ore_oil_sand. Solid-fuel auto (penalty 1.25, -> 1 solid_fuel): SMEAR 36,000;
HEATINGOIL 12,000; HEATINGOIL_VACUUM 1,300; RECLAIMED 18,000; PETROIL 14,000; NAPHTHA 14,000;
NAPHTHA_CRACK 14,000; DIESEL 9,000; DIESEL_REFORM 1,300; DIESEL_CRACK 9,000;
DIESEL_CRACK_REFORM 1,400; LIGHTOIL 9,000; LIGHTOIL_CRACK 9,000; LIGHTOIL_VACUUM 600;
KEROSENE 6,000; KEROSENE_REFORM 280; SOURGAS 7,200; REFORMGAS 170; SYNGAS 1,000;
PETROLEUM 72,000; LPG 9,000; BIOFUEL 12,000; AROMATICS 72,000; UNSATURATEDS 1,800;
REFORMATE 750; XYLENE 570; BALEFIRE 30,000 -> solid_fuel_bf (the SF-auto entry overwrites the
explicit 250 mB one in the original HashMap, so 30,000 is the effective original value).
SMEAR/PETROLEUM/AROMATICS/BALEFIRE amounts exceed the 24,000 mB tank: dead entries, kept
faithful like the coker AROMATICS precedent. The original food->SALIENT fallback in
`LiquefactionRecipes.getOutput` is dynamic, not a recipe, and stays unported.

### Liquefactor `hbm:liquefactor`: 6 -> 34 loaded, 0 skipped

Coal gem/dust -> COALOIL 250; lignite gem/dust -> COALOIL 150 (`forge:gems|dusts/lignite`);
oil_tar -> BITUMEN 75; oil_tar_crack -> BITUMEN 100; oil_tar_coal -> BITUMEN 50;
`minecraft:logs` -> MUG 100 (original `logWood`); powder_sodium -> SODIUM 100 (no sodium dust
tag exists, item used directly, mixer precedent); lead ingot/dust/block tags -> LEAD 100/100/900;
netherrack/cobblestone/stone -> LAVA 250; obsidian -> LAVA 500; ender_pearl -> ENDERJUICE 100;
ore_oil_sand -> BITUMEN 100; sugar/melon -> ETHANOL 100; biomass -> BIOGAS 125;
glyphid_gland_empty -> BIOGAS 2,000; fish wildcard -> FISHOIL 100 (new tag `hbm:liquefactor_fish`
= cod/salmon/tropical_fish/pufferfish, the mixer fishoil precedent, cooked variants excluded);
sunflower (double_plant 0) -> SUNFLOWEROIL 100; wheat_seeds -> SEEDSLURRY 50;
grass (tallgrass 1; `minecraft:grass` in 1.20.1) -> SEEDSLURRY 100; fern (tallgrass 2) -> 100;
vine -> SEEDSLURRY 100.

### Inspected, no change needed

Chemical plant already 82 loaded / 0 skipped at HEAD. Mixer 48 loaded with 2 remaining skips,
neither fluid-caused (PHEROMONE_M needs `pill_herbal`, BAUXITE_SOLUTION needs the unported
`stone_resource` BAUXITE block). Vacuum refinery (2 entries, hard-coded in `MachineEntity`),
reforming (9/9 JSONs) and hydrotreating (7 entries in code) are already complete.

## 3. ItemBedrockOreNew: documented skip (too large / blocked)

The item is **not** ported in this slice. Precisely why:

- 6 types x 26 grades = **156 variants** (`grade.ordinal() << 4 | type.ordinal()`), each with
  remapped-icon + overlay rendering and two-part lang names.
- The port already has `BedrockOreItem` (slopperradiolysis slice) carrying only grade BASE as an
  NBT `BedrockOreVariant` tag + CustomModelData; the other 25 grades do not exist port-side.
- Its processing chain spans six machines, none of which can select NBT variants through their
  current recipe serializers: pyro oven roast (30), combination oven roast (30), centrifuge
  (~102), crystallizer (~54), arc furnace (~66), electrolyser-metal (18), plus slopper production
  of BASE and the shredder wildcard. Porting it is a dedicated slice (variant-aware ingredient
  type + 156 item variants or an NBT-variant generalization + ~300 recipes).
- Remaining pyro skips are exactly those 30 bedrock roast entries (5 grades x 6 types,
  -> roasted grade + 50 mB VITRIOL, 10 t), asserted absent by
  `loadedAndSkippedCountsAreExact`.

## 4. Test updates in pre-existing tests (exact count/skip changes)

- `PyroCokerGameTests.cokerRecipeTableIsExact`: coker count 7 -> 33; the
  "COALCREOSOTE must not be invented" check replaced by its original registerAuto expectation
  (3,200 -> coke + 320 NAPHTHA_COKER). Doc comment de-counted; the SYNGAS-absence comment in
  `pyroRecipeTableIsExact` updated (no assertion changed there).
- `CrackerGameTests.crackingRecipesKeepOriginalPairs`: loaded 6 -> 12; the six formerly-skipped
  ids now asserted present with exact pairs instead of absent.
- `FractionGameTests.fractionRecipeKeepsOriginalSplit`: loaded 1 -> 19; the invented-recipe
  check now only excludes OIL (still genuinely absent); SMEAR/NAPHTHA/LIGHTOIL are ported.
- `LiquefactorGameTests.onlyPortedRecipesExist`: liquefaction 6 -> 34, solidification 10 -> 47;
  skipped-present checks inverted to presence checks (COALOIL/LAVA/ENDERJUICE, DIESEL solid-fuel
  9,000 present, GAS/NONE still absent). `missingInputStopsLiquefaction`: rejected probe item
  COAL -> STICK (coal gained a recipe). `solidifierStopsWithoutPowerFluidOrSpace`: DIESEL probe
  -> HYDROGEN (diesel gained a 9,000 mB solid-fuel entry; the check's intent is unchanged).
- `RefineryGameTests`: no count assertion existed; unchanged.

## 5. New tests

`PyroFluids1GameTests` (package `com.hbm.port.machine.pyrocoker`, batch `pyrofluids1`, 11 tests,
template `empty`): fluid identity table; pyro solid-fuel table; pyro explicit entries; complete
coker table; cracking+fraction+refinery tables; solidifier+liquefactor tables; machine
spot-checks (pyro STEAM+coal -> SYNGAS and HEATINGOIL -> solid_fuel; coker HEATINGOIL ->
coke+OIL_COKER; cracker DIESEL_CRACK 40/30; refinery HOTCRACKOIL fractions); loaded/skipped
counts (pyro 40/30-bedrock, coker 33/0, cracking 12/0, fraction 19/0, refinery 4/0,
liquefactor 34/0, solidifier 47/0).

## 6. Files

New: `PyroFluids1GameTests.java`; 145 recipe JSONs under
`data/hbm/recipes/{pyro_oven,coker,cracking,fraction,refinery,solidifier,liquefactor}/`;
2 tag files (`data/hbm/tags/items/any_coke.json`, `liquefactor_fish.json`);
`merge/pyrofluids1/{NOTES.md,TEST_OUTPUT.txt,lang_<code>.json x10 (empty, no new keys)}`.
Edited: the 4 test files in §4. Nothing else. No textures/models were needed (no new items or
fluids; originals use the shared container layer the port omits).

## 7. Verification

Deleted `run/world`; `.\gradlew.bat build runGameTestServer --console=plain`:
**All 2228 required tests passed, BUILD SUCCESSFUL** (2217 pre-existing + 11 new). Intermediate
runs and the one unrelated flake (`placementfacingmatchestheoriginalmetadatatables`, passed in
runs 1 and 3) are documented in `TEST_OUTPUT.txt`. Temporary generator/audit scripts were kept
outside the worktree and deleted.
