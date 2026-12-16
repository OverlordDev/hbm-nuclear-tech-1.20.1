# bedrock2 — ore_bedrock block + generation, electrolyser metal branch, excavator vein, faithful Perlin (1.7.10 -> 1.20.1)

Worktree `wt-bedrock2`, project `port-1.20.1`. No commit. `HbmPort.java`, existing lang JSONs,
`MaterialGameTests.java`, originals and unrelated tests untouched (the one temporary diagnostic
print in `PlantsGameTests` used for §9 was reverted byte-identically; `git status` is clean for
that file).

## 1. `ore_bedrock` block (`BlockBedrockOreTE` / `ModBlocks.ore_bedrock`)

New `com.hbm.port.machine.bedrock.BedrockOreBlock` + `BedrockOreEntity`, registered in the
existing `BedrockRegistration` (which `HbmPort` already calls — **the merge needs no `HbmPort`
change**; the guarded `register(IEventBus)` now also registers the block, block-item, block-entity
type and the worldgen feature type):

| property | original | port |
|---|---|---|
| material / sound | `Material.rock` | stone sound, `MapColor.STONE` |
| hardness | unbreakable (`setBlockUnbreakable`, -1) | strength -1 |
| blast resistance | 1,000,000 | 1,000,000 |
| drops | `getItemDropped` = null | `noLootTable` (loot table = EMPTY, drops empty) |
| creative tab | `setCreativeTab(null)` | block item registered, in no tab |
| item form | yes: `ModBlocks.register` = `GameRegistry.registerBlock(b, ItemBlockBase.class, ...)` | `hbm:ore_bedrock` BlockItem |
| creature spawn | `canCreatureSpawn` false | `isPathfindable` false + documented `canCreatureSpawn` false |
| piston | rock | `PushReaction.BLOCK` |
| pickaxe tag | none set (unbreakable) | none added |

Block entity `BedrockOreEntity` (original `TileEntityBedrockOre`, BE type id `ore_bedrock` here;
the original `TileMappings` name was `tileentity_bedrock_ore`):

- fields `resource`, `acidRequirement` (port: `acidFluid` + `acidAmount`, null fluid = none),
  `tier`, `color`, `shape`, plus `setStyle(color, shape)` — all original.
- NBT keys are the original ones: `0id`, `size`, `meta`, `fluid`, `amount`, `tier`, `color`,
  `shape`. Two values cannot be literal in 1.20.1: the numeric 1.7.10 item id is stored as the
  registry-id string under `0id`, and the item damage under `meta` is the `hbm:bedrock_ore`
  variant meta for bedrock-ore resources (rebuilt via `BedrockOreItem.make(grade, type, count)`
  from `grabEnumSafely` semantics), the durability value otherwise. Unknown/missing `0id` falls
  back to `powder_iron` (count 1), exactly like the original fallback. Acid uses the port fluid id
  int under `fluid` with `HbmFluids.fromId` (unknown -> none, like `Fluids.fromID` -> `NONE`).
- Creative activation (`onBlockActivated`, creative only): drill bit (`ItemDrillbit`) sets `tier`;
  a fluid-container item sets acid type + full-container amount; anything else becomes the
  resource copy with `shape = rand.nextInt(10)`. The original `IFillableItem` branch has no port
  equivalent class; fluid containers cover the same items in the port.
- Assets: blockstate `ore_bedrock.json`, block model `cube_all` on `minecraft:block/bedrock`
  (the original pass-0 texture), item model parented to the block, and the ten overlay textures
  `ore_random_1..10.png` copied **byte-identically** from the 1.7.10 assets (sha256-verified
  during generation). Deviation: the original two-pass multipass rendering (bedrock pass +
  tinted overlay pass, colour from the BE) has no 1.20.1 cube-model equivalent; the block renders
  only the bedrock pass. The overlay textures are present for a future custom renderer.
  Client rendering was not visually checked (dedicated-server suite only), as in earlier slices.

## 2. World generation (`BedrockOre.generate/generateAuto` + `HbmWorldGen`)

New `BedrockOreGeneration` (exact original loops) behind `BedrockOreFeature`
(`hbm:bedrock_ore_feature`, registered in `BedrockRegistration.onRegister` like
`DepthRegistration`), configured features `hbm:ore_bedrock` / `hbm:ore_bedrock_nether`, placed
features of the same names (rarity 10 = the original `rand.nextInt(10) == 0`, absolute Y 0,
biome filter; no in-square placement because the feature itself adds the original
`origin + rand.nextInt(2) + 8` chunk-centre offset), and biome modifiers
(`#minecraft:is_overworld` / `#minecraft:is_nether`, step `underground_ores`).

- `generate`: 3x3 at the bedrock layer — centre always, every other cell one
  `nextBoolean()` (only consumed for cells that are vanilla bedrock, short-circuit preserved);
  BE gets resource copy, acid, tier, `color`, `shape = rand.nextInt(10)`. Then the 7x7 shell,
  `iy` 1..6: cells with `iy < 3` or bedrock become the depth rock when they are stone or bedrock.
  `layerY` is a parameter (0 in worldgen) so GameTests can run at structure height; the method
  returns the placed count (original: void). The 1.7.10 `isReplaceableOreGen(..., bedrock/stone)`
  checks are the vanilla block identities in 1.20.1.
- `generateAuto`: `totalLevel` = mean of `getOreLevel(x, z, type)` over the six types;
  `getTier` thresholds >1.5/1/0.75 -> 4/3/2 else 1; bore fluids tier2 WATER 1,000, tier3
  SULFURIC_ACID 1,000, tier4 SOLVENT 2,000, tier1 none; resource is a plain (tagless)
  `bedrock_ore_base` stack; colour `0xD78A16`; filler `stone_depth`.
- Nether (`HbmWorldGen`): weighted pick over the three original `BedrockOre.init` definitions —
  glowstone dust x4 (`0xF9FF4D`, weight 100 = `bedrockGlowstoneSpawn` default), `powder_fire` x4
  (`0xD7341F`, 50), quartz x4 (`0xF0EFDD`, 100), all tier 1, no acid, filler `stone_depth_nether`.
  The world is still gated on the original `netherOre` config in 1.7.10; the port's biome
  modifier is unconditional (the port has no WorldConfig values for it — documented deviation).
- The `WorldConfig.overworldOre` gate of the surface call likewise has no port config; the
  overworld biome modifier is unconditional.

## 3. Perlin ore levels are now the faithful 1.7.10 values

`BedrockOreBaseItem` (slopperradiolysis) replaces its local 2D Perlin with a verbatim port of
1.7.10 `NoiseGeneratorPerlin`/`NoiseGeneratorSimplex`: one simplex per octave (4) built in order
from a single `java.util.Random(seed)` (three offset `nextDouble()` draws, then the
`nextInt(256-i)+i` permutation shuffle, per octave — the 2D sampler never reads the offsets but
they advance the shared Random), sampled by `func_151601_a` (factor halved each octave, term
divided by the factor), with the 12-gradient simplex kernel, `func_151607_a` floor quirk and
70.0 scale kept verbatim. Seeds, 0.01 scale, chunk-centre snap and
`clamp(abs(level * ore) * 0.05, 0, 2)` were already exact. Reference values now asserted in
`Bedrock2GameTests.perlinLevelsMatchFaithful1710` (cross-checked with an independent Python
replication of the same algorithm): LIGHT(100,-50)=0.806848475794423,
RARE_EARTH(100,-50)=0.9263289795868188, LIGHT(0,0)=5.534917097541017e-05,
CRYSTALLINE(-37,123)=0.059814289431489004, HEAVY_METAL(1000,2000)=1.6238049201766729.
This closes bedrock1 deviation (d) and the slopperradiolysis `setOreAmount` note. The excavator
and slopper amounts computed from these levels change accordingly (their tests assert
consistency, not absolute values, and still pass).

## 4. Electrolyser metal branch is live; 18 crystal entries ported

All 18 crystal items already existed in the port (`crystal_*` in `MissingItemsRegistration` x16
plus `crystal_schrabidium`/`crystal_schraranium` in `MissingItems2Registration`; textures and
models present) — only the recipes, the branch and three molten materials were missing.

New data `data/hbm/recipes/electrolyser_metal/crystal_<name>.json` (18), `hbm:electrolyser_metal`,
duration 600 (the original default), outputs in quanta (`INGOT.q(6)=432`, `q(2)=144`, `q(3)=216`,
`q(4)=288`, `NUGGET.q(4)=32`, `q(5)=40`, `q(6)=48`, `q(2)=16`):

| input | output1 | output2 | byproducts |
|---|---|---|---|
| crystal_iron | Iron 432 | Titanium 144 | powder_lithium_tiny 3 |
| crystal_gold | Gold 432 | Lead 144 | powder_lithium_tiny 3, ingot_mercury 2 |
| crystal_uranium | Uranium 432 | Radium226 32 | powder_lithium_tiny 3 |
| crystal_thorium | Thorium232 432 | Uranium 144 | powder_lithium_tiny 3 |
| crystal_plutonium | Plutonium 432 | Polonium210 144 | powder_lithium_tiny 3 |
| crystal_titanium | Titanium 432 | Iron 144 | powder_lithium_tiny 3 |
| crystal_copper | Copper 432 | Lead 32 | powder_lithium_tiny 3, sulfur 2 |
| crystal_tungsten | Tungsten 432 | Iron 144 | powder_lithium_tiny 3 |
| crystal_aluminium | Aluminum 144 | Iron 144 | chunk_cryolite 4, powder_lithium_tiny 3 |
| crystal_beryllium | Beryllium 432 | Lead 32 | powder_lithium_tiny 3, powder_quartz 2 |
| crystal_lead | Lead 432 | Gold 144 | powder_lithium_tiny 3 |
| crystal_schraranium | Schrabidium 40 | Uranium 16 | nugget_neptunium 2 |
| crystal_schrabidium | Schrabidium 432 | Plutonium 144 | powder_lithium_tiny 3 |
| crystal_rare | Zirconium 48 | Boron 16 | powder_desh_mix 3 |
| crystal_trixite | Plutonium 216 | Cobalt 288 | powder_niobium 4, powder_nitan_mix 2 |
| crystal_lithium | Lithium 432 | Boron 144 | powder_quartz 2, fluorite 2 |
| crystal_starmetal | DuraSteel 288 | Cobalt 288 | powder_astatine 3, ingot_mercury 8 |
| crystal_cobalt | Cobalt 216 | Iron 288 | powder_copper 4, powder_lithium_tiny 3 |

(`Aluminum` is the original `names[0]` spelling of `MAT_ALUMINIUM`; the port tag is
`ingots/aluminum`, matching the existing tag file. The aluminium by-product is the port's
`chunk_cryolite` item for the original `chunk_ore` CRYOLITE meta.)

`MoltenMaterials` gains the three missing smeltable materials with original ids/colours:
TITANIUM 2200, PLUTONIUM 9400, ALUMINIUM 1300 ("Aluminum"). Side effect, as in bedrock1: those
materials now also resolve through the forge shape tags in the crucible/arc paths, as the
original autogen did. No recipe counts change outside the electrolyser table.

`ElectrolyserEntity`: `METAL_BRANCH_PORTED = true`. `canProcessMetal` is the original check
sequence (input present, power >= `usageOre`, tank3 >= 100 mB nitric acid, recipe exists, both
outputs resolvable, buffer material equality and `MAX_MATERIAL = BLOCK.q(16) = 10368` capacity,
by-product room in slots 15..). `processMetal` adds both outputs to the left/right `MoltenStack`
buffers, fills by-product slots, deducts 100 mB and one input. The tick loop runs the metal
branch per cycle exactly like the fluid branch, then pours both buffers with `FoundryUtil`
(the port of `CrucibleUtil.pourFullStack`): left opposite the facing, right along it, 5.875
blocks out at core Y+2, range 6, safe, `NUGGET.q(3) * max(cycles * speedLevel, 1)` quanta/tick;
the original foundry particle packet is omitted. Buffer NBT uses the original
`leftType`/`leftAmount`/`rightType`/`rightAmount` material-id keys (written only when non-null,
so the pre-existing no-buffer NBT test still passes), and both buffers are synced through four
new `ContainerData` entries (15..18, `DATA_COUNT` 15 -> 19). Remaining deviations: the metal GUI
screen/container of the original is still not ported (the fluid menu is the only menu; slot 14
automation and tick processing are live), `IMetalCopiable` is still absent, and battery charging
remains absent (no `IBatteryItem` use in this machine's tick, as before).

## 5. Excavator bedrock vein (`TileEntityMachineExcavator.collectBedrock`)

`ExcavatorEntity.tryDrill` now enters the bedrock branch: an `ore_bedrock` cell fixes
`combinedHardness = 5 * 60 * 20`, sets `bedrockDrilling`, clears `enableCrusher` and breaks the
inner (z) loop exactly like the original; when the work ticks elapse it calls `collectBedrock`
instead of breaking the ring. `collectBedrock` (public): tier gate
(`ore.tier > drill.tier` -> nothing; a null drill is guarded where the original would NPE),
acid gate (tank type must equal the requirement and hold the amount, deducted on success),
`bedrock_ore_base` resources gain `setOreAmount(pos, 1 + fortune * 0.1)`, the stack goes to the
chute container first (`supplyContainer`, the port's existing helper), then merges into buffer
slots 5..13 with `chuteTimer = 40`. The conveyor-belt branch stays unported (no conveyor
network in the port, as documented by the excavator slice). Faithful quirk kept: the original
never removes the `ore_bedrock` block in `collectBedrock`, so a worked vein cell remains and can
be harvested again after another 6000/speed ticks; the test asserts this. The depth-rock
`BlockDepth` drill-stop from the original is still not ported (the port's `stone_depth` is a
plain block; out of this slice's scope).

Knock-on: `BlockFissureBomb`'s `ore_bedrock` registry lookup now resolves (its conversion loop
still needs the absent `ore_volcano` to do anything, and `ore_bedrock_oil` is still absent, so
observed behaviour is unchanged).

## 6. Arc furnace dead entries re-verified (bedrock1 deviation (c) stands)

`ArcFurnaceRecipes.fluidNull` keeps only non-null `toFluid` outputs; `toFluid` is null exactly
for non-smeltable materials (`BedrockOreMaterial.smeltable`). Re-checking all 36 liquid entries
against the type tables confirms exactly the 6 documented dead entries, still absent:

- PRIMARY_FIRST / PRIMARY_SECOND / CRUMBS of NON_METAL (coal + sulfur all non-smeltable),
- SULFURIC_WASHED of NON_METAL (lignite, saltpeter, fluorite) and of LIGHT_METAL
  (ilmenite, bauxite, cryolite),
- SOLVENT_WASHED of NON_METAL (phosphorus, fluorite, sulfur).

Everything else has at least one smeltable output (e.g. RAD_WASHED of NON_METAL keeps both
silicon outputs, 48+48). Arc total stays 77; no new arc JSONs. The adding of TITANIUM /
PLUTONIUM / ALUMINIUM to `MoltenMaterials` does not affect these (none of the dead entries'
materials is smeltable in the original either).

## 7. Count updates in pre-existing tests

- Electrolyser metal table: 18 -> **36** (18 bedrock + 18 crystal).
  - `Bedrock1GameTests.electrolyserMetalBedrockRecipesAreExact`: count assert updated.
  - `ElectrolyserGameTests.waterRecipeKeepsOriginalAmountsAndSkipsMissingFluids`: count assert updated.
  - `ElectrolyserGameTests.metalBranchIsDocumentedDark` renamed to `metalBranchProcessesCrystals`:
    now asserts the branch is enabled, steel still has no recipe, and one `crystal_iron`
    `processMetal` keeps the original buffer/by-product values (Iron 432 / Titanium 144).
- `ElectrolyserEntity.DATA_COUNT`: 15 -> 19 (four buffer sync entries; no test asserted the old count).
- Everything else from the base-commit list is unchanged and re-verified by the full suite:
  Assembly 547/544/copper 477, chemplant 82/0, anvil 123, plasma-forge 51/weld 11, soldering 27,
  press 21/WIRE 11, coils 8, CM 26, arc-welder 30, pyro 70/0, coker 33/0, cracking 12/0,
  fraction 19/0, refinery 4/0, solidifier 47/0, liquefactor 34/0, centrifuge 149, combination 47,
  crystallizer 283, arc furnace 77, shredder 135, cyclotron 40/2 skipped, PUREX 50/2 skipped,
  exposure chamber 4, SILEX 39, Bobmazon standard 31+3 (caps 1414, pages 10), special 26+29
  (caps 165, pages 8). The only totals that moved are the electrolyser metal table (above) and
  the test total itself (2431 -> 2442 with the 11 new tests).

## 8. New tests

`Bedrock2GameTests` (package `com.hbm.port.machine.bedrock`, batch `bedrock2`, 11 tests):

1. `oreBedrockBlockRegistrationAssetsAndDrops` — ids, -1/1,000,000/stone, EMPTY loot + no drops,
   BE present, blockstate/models + all ten overlay textures exist, bedrock texture model.
2. `oreBedrockEntityNbtRoundTripAndFallback` — original keys/values, variant meta 178 round-trip,
   unknown-id powder_iron fallback.
3. `perlinLevelsMatchFaithful1710` — five exact reference levels, chunk snap, tier thresholds,
   bore fluids/amounts.
4. `generationAutoPlacesOreAndDepthRock` — centre BE (plain base stack, tier/acid from the mean
   level, colour 0xD78A16, shape range), placed count, full 7x7x6 depth shell.
5. `generationSeededPatternIsExact` — seeded `RandomSource(777)` coin-flip/shape pattern,
   stone-cell skip without consuming a flip, high bedrock cells in the shell replaced.
6. `netherDefinitionsAndPick` — the three weighted definitions exact + seeded pick consistency.
7. `electrolyserCrystalRecipesAreExact` — all 18 crystal entries (duration, outputs, by-products
   in order) + total 36 + steel/iron absence.
8. `electrolyserMetalBranchRealRunAndPour` — stop conditions (99 mB, 9,999 HE, mismatched
   buffer), a real 600-tick `crystal_gold` run (buffers 432/144, by-products, acid, power),
   then the lead buffer pouring 24 quanta/tick into a foundry basin.
9. `electrolyserBufferNbtAndCapacity` — `leftType`/`leftAmount` keys round-trip, capacity gate.
10. `excavatorBedrockVeinCollectsOre` — tier and acid gates, then a real 2,400-tick FERRO_DIAMOND
    run (6000/2.5) collecting `bedrock_ore_base` with amounts at x1.4, acid deducted, crusher
    off, ore block left in place (original quirk).
11. `arcDeadEntriesAndFeatureRegistration` — arc total 77, the 6 dead entries absent,
    RAD_WASHED/nonmetal silicon 48+48 present, feature + configured/placed features registered.

## 9. Verification

Deleted `run/world`; `.\gradlew.bat build runGameTestServer --console=plain`:

- Run 1 (clean): **2442 tests, 1 failure** — `mushspreadtransposition` (see below). All 11
  bedrock2 tests passed, as did every other pre-existing test.
- Control run (clean, bedrock2 test class temporarily removed): **all 2431 passed**, including
  `mushspreadtransposition`.
- Run 2 without deleting `run/world` (33 failures from leftover state) was discarded as invalid.
- Run 3 (clean, with a temporary diagnostic print in the mush test, since reverted): same
  single failure, with `abs=BlockPos{x=9, y=-59, z=342}`,
  `transposed=BlockPos{x=9, y=342, z=-59}`, both states `minecraft:void_air`.

`mushspreadtransposition` is a pre-existing placement-fragile test, unrelated to this slice: it
transposes the structure's absolute coordinates (`origin=(x,z,y)`), so the spread target's Y is
the structure's Z. Vanilla `GameTestBatchRunner` places batches cumulatively (first corner
`(0,-60,0)`, 8 tests per row, Z advancing by row depth + 6 per wrap). In this worktree the
`bedrock2` batch sorts before `plants2` (batch index 36 vs 35 in the control run), and its one
row wrap (first-row depth 21 from an `electrolyser_layout` arena + 6) moves the mush structure
from z=315 to z=342; 342 is above the build height (319), so the test's own `setBlockAndUpdate`
calls at the transposed position are no-ops (`void_air`) and the spread can never land. No
template choice for a mandated ≥8-test `bedrock2` batch can shrink the shift under the 4 blocks
of headroom (minimum possible shift is 7: depth 1 + 6 padding), and the unrelated test was not
edited. In an environment where the batch order places `plants2` earlier (as in the control run
and the base-commit runs), it passes. This is the same class of unrelated flake as the listed
known flakes; it is documented here rather than weakened.

## 10. Files

New Java (5): `machine/bedrock/{BedrockOreBlock,BedrockOreEntity,BedrockOreGeneration,BedrockOreFeature,BedrockOreFeatureConfig}.java`,
plus `machine/bedrock/Bedrock2GameTests.java`.
Edited Java: `machine/bedrock/BedrockRegistration.java` (block/BE/item/feature registration),
`machine/slopperradiolysis/BedrockOreBaseItem.java` (faithful Perlin),
`machine/foundry/MoltenMaterials.java` (+3 materials),
`machine/electrolyser/{ElectrolyserEntity,ElectrolyserMetalRecipe}.java` (live metal branch),
`machine/excavator/ExcavatorEntity.java` (vein branch), and the tests in §7.
New data: 18 crystal electrolyser recipes; worldgen configured/placed features
`ore_bedrock`/`ore_bedrock_nether` + 2 biome modifiers. New assets: `ore_bedrock` blockstate +
block/item models, 10 byte-identical `ore_random_*.png` textures.
Lang: `merge/bedrock2/lang_<code>.json` x10 (2 keys each: `block.hbm.ore_bedrock` +
`tile.ore_bedrock.name`, values from the original locale files — ja/zh/ru/uk decoded from
Shift_JIS/GB18030/UTF-8/CP1251 respectively; fr/it/pl have no original line and fall back to the
English "Bedrock Ore"). Generator scripts and run logs were kept outside the worktree or
deleted; no helper files remain in the worktree. Client rendering of the new block was not
visually checked.
