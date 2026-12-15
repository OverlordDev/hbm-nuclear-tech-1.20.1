# bedrock1 — ItemBedrockOreNew (156 variants) + all bedrock-ore recipes (1.7.10 -> 1.20.1)

Worktree `wt-bedrock1`, project `port-1.20.1`. No commit. `HbmPort.java`, existing lang JSONs,
`MaterialGameTests.java` and originals untouched.

## 1. Variant representation: the existing NBT item, extended (no flattening)

The port already had `hbm:bedrock_ore` (`BedrockOreItem`, slopperradiolysis slice) carrying
grade BASE as NBT `BedrockOreVariant` + `CustomModelData` = the original metadata. This slice
extends that same item to all 156 variants instead of flattening to 156 item ids:

- Original metadata identity is kept exactly: `meta = grade.ordinal() << 4 | type.ordinal()`
  (0..405, grades 0..25, types 0..5), stored in the `BedrockOreVariant` tag **and**
  `CustomModelData`. The tag is now written for every variant, including meta 0 (BASE/light),
  so recipes can match it with `forge:partial_nbt` ingredients (the port precedent:
  `barbed_wire_acid.json`, `fusion_component` outputs). Tagless stacks still read as meta 0.
- `BedrockOreItem.make(grade, type[, count])`, `.grade(stack)`, `.type(stack)`, `.meta(stack)`
  mirror `ItemBedrockOreNew.make/getGrade/getType` (`EnumUtil.grabEnumSafely` semantics:
  `abs((meta >> 4) % 26)` / `abs((meta & 15) % 6)`). The slopper's BASE output is unchanged
  except that meta 0 now also carries the tag.
- Names/tooltips: `getName` = grade key formatted with the type key for all 26 grades
  (`item.bedrock_ore.grade.<grade>.name` % type key); `appendHoverText` adds one line per
  processing trait (`item.bedrock_ore.trait.<trait>`), exactly the original `addInformation`.
  `getDescriptionId` stays the type key, as before.
- Recipes (JSON machines) use `"type": "forge:partial_nbt"` inputs and `"nbt": "{...}"` outputs
  on `hbm:bedrock_ore`; no serializer changes were needed. The combination oven (code table)
  uses `PartialNBTIngredient.of(item, tag)` directly. The shredder wildcard is a plain
  `{"item": "hbm:bedrock_ore"}` ingredient (any variant -> 1 gravel), the port form of the
  original `WILDCARD_VALUE` entry.
- `BedrockOreGrade` (new file in `slopperradiolysis`): the 26 grades in original order with
  tint / icon prefix / traits:

  | # | grade | tint | prefix | traits |
  |---:|---|---|---|---|
  | 0 | BASE | FFFFFF | base | |
  | 1 | BASE_ROASTED | CFCFCF | base | ROASTED |
  | 2 | BASE_WASHED | DBE2CB | base | WASHED |
  | 3 | PRIMARY | FFFFFF | primary | CENTRIFUGED |
  | 4 | PRIMARY_ROASTED | CFCFCF | primary | ROASTED |
  | 5 | PRIMARY_SULFURIC | FFFFD3 | primary | SULFURIC |
  | 6 | PRIMARY_NOSULFURIC | D3D4FF | primary | CENTRIFUGED, SULFURIC |
  | 7 | PRIMARY_SOLVENT | D3F0FF | primary | SOLVENT |
  | 8 | PRIMARY_NOSOLVENT | FFDED3 | primary | CENTRIFUGED, SOLVENT |
  | 9 | PRIMARY_RAD | ECFFD3 | primary | RAD |
  | 10 | PRIMARY_NORAD | EBD3FF | primary | CENTRIFUGED, RAD |
  | 11 | PRIMARY_FIRST | FFD3D4 | primary | CENTRIFUGED |
  | 12 | PRIMARY_SECOND | D3FFEB | primary | CENTRIFUGED |
  | 13 | CRUMBS | FFFFFF | crumbs | CENTRIFUGED |
  | 14 | SULFURIC_BYPRODUCT | FFFFFF | sulfuric | CENTRIFUGED, SULFURIC |
  | 15 | SULFURIC_ROASTED | CFCFCF | sulfuric | ROASTED, SULFURIC |
  | 16 | SULFURIC_ARC | C3A2A2 | sulfuric | ARC, SULFURIC |
  | 17 | SULFURIC_WASHED | DBE2CB | sulfuric | WASHED, SULFURIC |
  | 18 | SOLVENT_BYPRODUCT | FFFFFF | solvent | CENTRIFUGED, SOLVENT |
  | 19 | SOLVENT_ROASTED | CFCFCF | solvent | ROASTED, SOLVENT |
  | 20 | SOLVENT_ARC | C3A2A2 | solvent | ARC, SOLVENT |
  | 21 | SOLVENT_WASHED | DBE2CB | solvent | WASHED, SOLVENT |
  | 22 | RAD_BYPRODUCT | FFFFFF | rad | CENTRIFUGED, RAD |
  | 23 | RAD_ROASTED | CFCFCF | rad | ROASTED, RAD |
  | 24 | RAD_ARC | C3A2A2 | rad | ARC, RAD |
  | 25 | RAD_WASHED | DBE2CB | rad | WASHED, RAD |

- `BedrockOreType` gains the eleven `BedrockOreOutput`s per type (primary1/2, sulfuric,
  solvent and rad triples) with the original materials and amounts.
- `ItemBedrockOreNew.extract(o, amount)` -> fragment stack of `min(ceil(o.amount * amount), 64)`;
  `toFluid(o, amount)` -> `ceil(8 * o.amount * amount)` quanta (FRAGMENT.q(1) = 8) for smeltable
  materials, `null` otherwise. Both are ported on `BedrockOreItem` (`BedrockOreOutput` record).

### Fragment items (new registration)

`ModItems.bedrock_ore_fragment` was one `ItemAutogen(FRAGMENT)` item keyed by material id.
Following the port's flattening precedent for autogen shapes, the 43 materials
`BedrockOreType` outputs can produce are registered as `hbm:bedrock_ore_fragment_<tag>` items
(`BedrockMaterial` enum: original id, `names[0]`, light/dark/molten colours, smeltable flag;
`BedrockFragmentItem` keeps the two-part display name). Registration:
`com.hbm.port.machine.bedrock.BedrockRegistration` with guarded `register(IEventBus)` plus
`@Mod.EventBusSubscriber` `FMLConstructModEvent` self-registration (no `HbmPort` edit).
**Merge call: `BedrockRegistration.register(modBus);`** Creative tab: INGREDIENTS.

Materials (43): iron, copper, ilmenite, bauxite, cryolite, chlorocalcite, lithium, sodium,
tungsten, lead, gold, beryllium, bismuth, tantalium, cobalt, rareeearth, boron, lanthanium,
niobium, neodymium, strontium, zirconium, uranium, thorium, radium, polonium, technetium,
u238, coal, sulfur, lignite, kno, fluorite, phosphorus, silicon, redstone, cinnabar, sodalite,
asbestos, diamond, emerald, borax, molysite. (Spelled `tantalium`/`lanthanium` like the port's
existing flattened items; the `hbmmat.*` keys keep the original `Tantalum`/`Lanthanum`.)

## 2. Textures/models (156 variants + 43 fragments)

Original rendering is procedural: grayscale template per (prefix, type)
(`bedrock_ore_<prefix>_<type>.png`, 6 prefixes x 6 types) remapped per channel
(white -> type light, 0x505050 -> type dark, interpolated — ported exactly from
`RGBMutatorInterpolatedComponentRemap`), multiplied by the grade tint (pass 0), with the
trait overlay textures (`bedrock_ore_overlay.<trait>.png`) drawn over. The generator baked
that stack into one texture per variant (`bedrock_ore_<grade>_<type>.png`, 156) with a
generated model per variant; `bedrock_ore.json` now overrides `custom_model_data` 1..405
(meta 0 keeps the main model). BASE keeps the slopper slice's model names
(`bedrock_ore_<type>.json`, textures `bedrock_ore_base_<type>.png`, regenerated).

Deviation found while generating: the slopper slice's BASE textures interpolated the remap
backwards (white -> dark, grey -> light); they are regenerated here with the original
direction, using each type's own template instead of the light template for every type.
Fragment textures are the same remap of `bedrock_ore_fragment.png` by material colours;
bismuth is a byte-identical copy of the original override texture. Client rendering was not
visually checked (dedicated-server suite only), as in earlier slices.

## 3. Recipes ported (468 new JSONs + 30 combination-oven code entries)

Per type (x6 types) unless noted. All counts verified against the loaded recipe manager.

### Pyro oven `hbm:pyro_oven`: 40 -> 70 loaded, 0 skipped (+30)

10 t, 1 variant in -> roasted variant + 50 mB VITRIOL: BASE->BASE_ROASTED, PRIMARY->
PRIMARY_ROASTED, SULFURIC_BYPRODUCT->SULFURIC_ROASTED, SOLVENT_BYPRODUCT->SOLVENT_ROASTED,
RAD_BYPRODUCT->RAD_ROASTED. Files `pyro_oven/bedrock_roast_<grade>_<type>.json`.

### Combination oven (code table): 16 -> 46 entries (+30)

The same five roasts per type: roasted grade + 50 mB VITRIOL, exact (partial-NBT) entries
ahead of the tag entries, as in the original two-pass lookup.

### Centrifuge `hbm:centrifuge`: 9 -> 105 loaded (+96, 16 per type)

BASE/BASE_ROASTED -> PRIMARY + gravel; BASE_WASHED -> PRIMARY x2 (separate stacks) + gravel;
PRIMARY_SULFURIC -> PRIMARY_NOSULFURIC x2 + SULFURIC_BYPRODUCT x2; PRIMARY_SOLVENT ->
NOSOLVENT x2 + SULFURIC_BYPRODUCT x2 + SOLVENT_BYPRODUCT x2; PRIMARY_RAD -> NORAD x2 +
SULFURIC_BYPRODUCT x2 + SOLVENT_BYPRODUCT x2 + RAD_BYPRODUCT x2; PRIMARY/PRIMARY_ROASTED ->
extract(p1,1) + extract(p2,1); PRIMARY_NO* -> extract(p1) + extract(p2) + CRUMBS;
PRIMARY_FIRST -> extract(p1) + extract(p1) + extract(p2) + CRUMBS;
PRIMARY_SECOND -> extract(p1) + extract(p2) + extract(p2) + CRUMBS;
SULFURIC_WASHED -> extract(acid1..3) + CRUMBS; SOLVENT_WASHED / RAD_WASHED likewise.
Files `centrifuge_bedrock_<grade>_<type>.json` (recipe root, like the existing nine).

### Crystallizer `hbm:crystallizer`: 4 -> 226 loaded (+222, 37 per type)

Durations: washing 100 t, bedrock steps 200 t; productivity 0 (original default).
BASE, BASE_ROASTED -> BASE_WASHED (WATER 250, req 1); PRIMARY, PRIMARY_ROASTED ->
PRIMARY_SULFURIC (SULFURIC_ACID 250), PRIMARY_SOLVENT (SOLVENT 250), PRIMARY_RAD
(RADIOSOLVENT 250); PRIMARY_NOSULFURIC -> PRIMARY_SOLVENT / PRIMARY_RAD; PRIMARY_NOSOLVENT ->
PRIMARY_RAD; SULFURIC_*/SOLVENT_*/RAD_* (byproduct, roasted, arc) -> *_WASHED (WATER 250,
req 4); PRIMARY, PRIMARY_ROASTED, PRIMARY_SULFURIC, PRIMARY_NOSULFURIC, PRIMARY_SOLVENT,
PRIMARY_NOSOLVENT, PRIMARY_RAD, PRIMARY_NORAD -> PRIMARY_FIRST (HYDROGEN 250) and ->
PRIMARY_SECOND (CHLORINE 250); CRUMBS -> BASE (SLOP 1000, req 64). Files
`crystallizer/bedrock_<in>_<type>_to_<out>_<fluid>.json`.

### Arc furnace `hbm:arc_furnace`: 11 -> 77 loaded (+66; 6 dead entries documented)

Solid (36): SULFURIC_BYPRODUCT->SULFURIC_ARC x2, SULFURIC_ROASTED->SULFURIC_ARC x4,
SOLVENT_BYPRODUCT->SOLVENT_ARC x2, SOLVENT_ROASTED->SOLVENT_ARC x4, RAD_BYPRODUCT->RAD_ARC x2,
RAD_ROASTED->RAD_ARC x4. Liquid (36 registered in the original, 30 loaded): PRIMARY_FIRST
toFluid(p1,5)+toFluid(p2,2), PRIMARY_SECOND toFluid(p1,2)+toFluid(p2,5), CRUMBS
toFluid(p1,1)+toFluid(p2,1), SULFURIC_WASHED/SOLVENT_WASHED/RAD_WASHED toFluid(byproduct1..3, 3).
`fluidNull` drops non-smeltable outputs; where every output is non-smeltable the original
recipe is empty and can never match, so it is **not** loaded (documented skip): PRIMARY_FIRST,
PRIMARY_SECOND, CRUMBS, SULFURIC_WASHED and SOLVENT_WASHED of NON_METAL, and SULFURIC_WASHED
of LIGHT_METAL. Partial drops are kept (e.g. PRIMARY_FIRST of RARE_EARTH yields only cobalt).
To express the liquid outputs, `MoltenMaterials` gained the 18 missing smeltable bedrock
materials with their original ids/colours (gold, lead, beryllium, tantalum, boron, borax,
lanthanum, niobium, neodymium, zirconium, uranium, thorium232, radium226, polonium210,
lithium, sodium, silicon, asbestos); side effect: the arc autogen now also covers those
materials through their forge tags, as the original autogen did.

### Electrolyser metal `hbm:electrolyser_metal`: 0 -> 18 loaded (+18, 3 per type)

`makeBedrockOreProduct` ported exactly: PRIMARY_FIRST (p1 x8, p2 x4, + CRUMBS byproduct),
PRIMARY_SECOND (p1 x4, p2 x8, + CRUMBS), CRUMBS (p1 x2, p2 x2); smeltable primaries become
molten outputs `8 * amount * factor` quanta (max 2), anything else becomes extract()
byproduct fragments (64-capped); if nothing melts, output1 is SLAG 144 (2 ingots).
Duration 20 (the original `ElectrolysisMetalRecipe(..., 20, ...)`). Files
`electrolyser_metal/bedrock_<grade>_<type>.json`. Remaining skip: the 18 crystal entries stay
absent (no crystal items ported) and the entity's metal branch stays dark
(`METAL_BRANCH_PORTED = false`): the left/right material buffers, `CrucibleUtil` pouring and
the metal GUI of `TileEntityElectrolyser` are not ported, so the recipes are data only —
same state as the `hbm:electrolyser_metal` serializer slice, now with the bedrock third
loaded. Slot 14 validation already follows `ElectrolyserMetalRecipe.find`, so bedrock inputs
are accepted by the slot while the branch remains inert (documented).

### Shredder `hbm:shredder`: 132 -> 133 loaded (+1)

One wildcard recipe: any `hbm:bedrock_ore` variant -> 1 gravel (`shredder/bedrock_ore.json`),
the original `WILDCARD_VALUE` entry. Slopper production of BASE is unchanged.

### Custom-machine pattern matcher (Legacy3)

`Legacy3PatternMatcher` bedrock mode now implements the original: `initPatternSmart` and the
exact->bedrock->wildcard cycle recognise `BedrockOreItem`, and `isValidForFilter` matches
same item + same grade (any type) instead of always refusing. The pneumatic tube needs no
change (it already grade-matches via `meta >> 4`, which now covers all grades).

## 4. Worldgen / ore amounts

`BedrockOreBaseItem.setOreAmount(stack, x, z, mult)` and `getOreLevel(x, z, type)` are ported
with the original seeds (2114043 shared, 2082127 + ordinal per type), 4 octaves, 0.01 scale,
chunk-centre snap `((x >> 4) << 4) + 8`, `clamp(abs(level * ore) * 0.05, 0, 2)`. Deviation:
the noise core is a local 2D Perlin implementation (1.7.10 `NoiseGeneratorPerlin` has no
1.20.1 equivalent in the port), so absolute values differ from 1.7.10; determinism, snap and
clamp are exact. Not ported: `BedrockOre.generate/generateAuto` block placement at y=0 and
the excavator's bedrock-vein branch — both need the unported `ore_bedrock` block (lookup-only
as before); the ore-density scanner item is likewise not ported, so the base-item tooltip
keeps the port's existing plain form.

## 5. Test count updates in pre-existing tests

- `PyroFluids1GameTests.loadedAndSkippedCountsAreExact`: pyro 40 -> 70; the bedrock-absence
  probe replaced by an exactness probe (exactly one pyro recipe accepts BASE/light: 10 t ->
  roasted + 50 VITRIOL). Class comment updated.
- `OreProcGameTests.crystallizerRecipeCoverageIsExact`: 4 -> 226.
- `UtilMachinesGameTests.combinationRecipeTableIsExact`: 16 -> 46.
- `ElectrolyserGameTests.waterRecipeKeepsOriginalAmountsAndSkipsMissingFluids`: metal table
  empty -> exactly 18 bedrock entries; steel/crystal recipes still absent.
  (`metalBranchIsDocumentedDark` unchanged: branch still dark, steel still unmatched.)
- Unchanged, verified: Assembly 538/535/copper 468, chemplant 82/0, anvil 112, coker 33/0,
  cracking 12/0, fraction 19/0, refinery 4/0, solidifier 47/0, liquefactor 34/0,
  plasma-forge 29/weld 11, soldering 25, press 21/WIRE 11, coils 8, CM 26, arc-welder 15,
  Bobmazon standard 7+27 (caps 370, pages 2), special 20+35 (caps 124, pages 6) — no slice
  recipe touches those types. Slopper tests pass unchanged (BASE stacks gain the meta-0 tag).

New totals asserted in `Bedrock1GameTests`: pyro 70, combination 46, centrifuge 105,
crystallizer 226, arc 77, electrolyser-metal 18, shredder 133.

## 6. New tests

`Bedrock1GameTests` (package `com.hbm.port.machine.bedrock`, batch `bedrock1`, 13 tests,
template `empty`): variant meta/identity for all 156; names + trait tooltips + fragment name;
asset existence for every variant/fragment model+texture and the 405 override; fragment
registration + extract/toFluid exact values (incl. the 64 cap); ore amounts + Perlin
determinism/snap/clamp/scaling; exact pyro table (all 30 by id, input/output/fluid/duration);
exact combination table (all 30 + negatives); centrifuge spots incl. fragment counts and the
full 105 count; crystallizer spots (washing, req 4, crumbs req 64/SLOP, PRIMARY_FIRST) + 226;
arc spots (solid x4, liquid 360/144, rare 200 cobalt-only, 6 dead absent, no invented solid)
+ 77; electrolyser spots (576/288 + crumbs, slag fallback 144 + 64/36 fragments, crumbs-rare
80 + 10) + exactly-18; shredder wildcard for all 26 grades + fragment rejection + a real
centrifuge run (BASE light -> PRIMARY light + gravel in 200 ticks); remaining skips absent
(crystal electrolyser) + CM bedrock pattern mode. Asset checks read the dev classpath/source
tree because the dedicated server does not pack client assets.

## 7. Files

New Java (6): `machine/bedrock/{BedrockMaterial,BedrockFragmentItem,BedrockRegistration,Bedrock1GameTests}.java`,
`machine/slopperradiolysis/{BedrockOreGrade,BedrockOreOutput}.java`.
Edited Java: `slopperradiolysis/{BedrockOreItem,BedrockOreType,BedrockOreBaseItem}.java`,
`machine/foundry/MoltenMaterials.java`, `machine/utilmachines/CombinationRecipes.java`,
`block/legacy3/Legacy3PatternMatcher.java`, and the 4 test files in §5.
New data: 468 bedrock recipe JSONs (pyro_oven 30, centrifuge root 96, crystallizer 222,
arc_furnace 66, electrolyser_metal 18, shredder 1); assets: 156 variant textures + 150 variant
models + updated `bedrock_ore.json` (155 overrides) + regenerated 6 BASE textures, 43 fragment
textures + 43 fragment models; `merge/bedrock1/lang_<code>.json` x10 (66 keys each: 25 grades,
7 traits, fragment name, 33 missing `hbmmat.*`; BASE grade + 6 type keys already exist in the
slopperradiolysis fragment, so they are not repeated). Generator scripts were kept outside the
worktree and deleted; no helper files remain in the worktree.

## 8. Verification

Deleted `run/world`; `.\gradlew.bat build runGameTestServer --console=plain`:
run 1 found 4 failures in the new tests only (asset lookup on a dedicated server, a helper
cast bug, two wrong pre-existing counts: arc 77 not 76, shredder 133 not 9) — all fixed in
the tests, no production change. Run 2: 2256 tests, 1 unrelated failure
(`parasitemaggotisarthropodandhunts`, mob movement). Run 3 (re-run): **All 2256 required
tests passed, BUILD SUCCESSFUL** (2243 pre-existing + 13 new). Tail in `TEST_OUTPUT.txt`.
Client rendering of the new models/textures was not visually checked.
