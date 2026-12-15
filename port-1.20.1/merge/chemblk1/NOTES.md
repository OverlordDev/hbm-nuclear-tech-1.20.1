# Chem-plant small blockers (`chemblk1`) — 1.7.10 plain items -> 1.20.1

Sources: audit `merge/audit_gaps/REPORT.md` §E item 6 and §B rows 12/14/15/16/22;
`merge/chemplant3/NOTES.md`; originals `items/ModItems.java`,
`items/ItemEnums.java` (`EnumTarType`, `EnumBacteriaType`, `EnumChunkType`,
`EnumFuelAdditive`), `items/food/ItemLemon.java`, `items/food/ItemPill.java`,
`inventory/OreDictManager.java` (tar keys, `ANY_TAR`, `ILMENITE`/`RAREEARTH`/
`MALACHITE`/`CRYOLITE` frames), `inventory/recipes/ChemicalPlantRecipes.java`,
`inventory/fluid/Fluids.java` (no tar fluid exists — `oil_tar` is an item only),
and the ten original `assets/hbm/lang/*.lang` files.

Package: `com.hbm.port.item.chemblk` (new). `HbmPort.java`, existing lang JSONs,
`MaterialGameTests.java`, originals in `wt-chemblk1/src` and unrelated tests were
not edited. Registration is guarded `register(IEventBus)` plus a guarded
`@Mod.EventBusSubscriber` `FMLConstructModEvent` self-registration
(`ChemBlkRegistration.onConstruct`), so this isolated worktree needs no
`HbmPort` edit; a later merge call to `register(modBus)` is a no-op.

## Item/fluid table

Seventeen new items, all stack 64 (original default). All fluids the fourteen
recipes consume or produce already exist in `HbmFluids`
(`TITANIUM_TETRACHLORIDE`, `CHLORINE`, `BITUMEN`, `PETROLEUM`, `STEAM`, `GAS`,
`HYDROGEN`, `WATER`, `CONCRETE`, `LUBRICANT`, `PEROXIDE`, `UNSATURATEDS`,
`SALIENT`); no new fluid was needed and none was invented. There is no tar
*fluid* in the original (`Fluids` has no tar type, only the `oil_tar` item
metas), so the tar work is items + tags only.

| Original item (meta) | Port id | Variants / meta | Source texture (byte-identical copy, SHA-256 verified at copy time) |
|---|---|---|---|
| `powder_cement` (`ItemLemon(2, 0.5F, false)`) | `powder_cement` | food 2 / 0.5, not always-edible | `textures/items/powder_cement.png` |
| `ingot_c4` (`ItemLemon(4, 5F, true)`) | `ingot_c4` | food 4 / 5.0 | `textures/items/ingot_c4.png` |
| `chocolate` (`ItemPill(0)`) | `chocolate` | always-edible pill, 10 t use, Haste/Speed/Jump III 1200 t | `textures/items/chocolate.png` |
| `fuel_additive` meta 0 `ANTIKNOCK` | `fuel_additive_antiknock` | meta 0 | `textures/items/fuel_additive.antiknock.png` -> `fuel_additive_antiknock.png` |
| `fuel_additive` meta 1 `DEICER` | `fuel_additive_deicer` | meta 1 | `textures/items/fuel_additive.deicer.png` -> `fuel_additive_deicer.png` |
| `bacteria` meta 0 `AGAR` | `bacteria_agar` | meta 0 | `textures/items/bacteria.agar.png` |
| `bacteria` meta 1 `ANTHRAX_INERT` | `bacteria_anthrax_inert` | meta 1 | `textures/items/bacteria.anthrax_inert.png` |
| `bacteria` meta 2 `ANTHRAX_DEAD` | `bacteria_anthrax_dead` | meta 2 | `textures/items/bacteria.anthrax_dead.png` |
| `bacteria` meta 3 `ANTHRAX_MUTATED` | `bacteria_anthrax_mutated` | meta 3 | `textures/items/bacteria.anthrax_mutated.png` |
| `chunk_ore` meta 0 `RARE` | `chunk_rare` | meta 0 | `textures/items/chunk_ore.rare.png` -> `chunk_rare.png` |
| `chunk_ore` meta 3 `MOONSTONE` | `chunk_moonstone` | meta 3 | `textures/items/chunk_ore.moonstone.png` -> `chunk_moonstone.png` |
| `chunk_ore` meta 4 `ILMENITE` | `chunk_ilmenite` | meta 4 | `textures/items/chunk_ore.ilmenite.png` -> `chunk_ilmenite.png` |
| `oil_tar` meta 1 `CRACK` | `oil_tar_crack` | meta 1 | `textures/items/oil_tar.crack.png` -> `oil_tar_crack.png` |
| `oil_tar` meta 2 `COAL` | `oil_tar_coal` | meta 2 | `textures/items/oil_tar.coal.png` -> `oil_tar_coal.png` |
| `oil_tar` meta 3 `WOOD` | `oil_tar_wood` | meta 3 | `textures/items/oil_tar.wood.png` -> `oil_tar_wood.png` |
| `oil_tar` meta 4 `WAX` | `oil_tar_wax` | meta 4 | `textures/items/oil_tar.wax.png` -> `oil_tar_wax.png` |
| `oil_tar` meta 5 `PARAFFIN` | `oil_tar_paraffin` | meta 5 | `textures/items/oil_tar.paraffin.png` -> `oil_tar_paraffin.png` |

Already ported, deliberately **not** re-registered (following the
`chunk_cryolite`/`chunk_malachite` flattening precedent of
`chunk_<variant>` and the crude-tar precedent of the oil slice):

- `oil_tar` meta 0 `CRUDE` = existing `hbm:oil_tar` (`OilRegistration.OIL_TAR`,
  texture `oil_tar_crude.png`, itself a byte-identical copy of
  `oil_tar.crude.png`).
- `chunk_ore` meta 1 `MALACHITE` = existing `hbm:chunk_malachite`;
  meta 2 `CRYOLITE` = existing `hbm:chunk_cryolite`.

No ore-dictionary entries existed in the original for `powder_cement`,
`fuel_additive`, `bacteria` or `chocolate`, and the chunk variants were named
only through the single-item material frames (`ILMENITE.ingot()`,
`RAREEARTH.ingot()`), so — following the chemplant3 convention — recipes name
those items directly and no chunk tags are invented (the existing cryolite and
malachite items likewise have no forge tag). The one new tag family is tar:

- `data/forge/tags/items/oil_tar.json` — aggregate holding exactly the four
  original `ANY_TAR.any()` subtypes (`KEY_OIL_TAR`, `KEY_COAL_TAR`,
  `KEY_CRACK_TAR`, `KEY_WOOD_TAR` in `OreDictManager` declaration order).
- `data/forge/tags/items/oil_tar/<subtype>.json` (crude/coal/crack/wood/wax/
  paraffin) — one item each, mirroring `forge:mechanisms/<material>`.
  Wax and paraffin stay **out** of the aggregate: the original `ANY_TAR`
  group is only the four subtypes above; wax/paraffin are named specifically
  (solidifier, crystallizer, dye entries).

Creative entries: ingredients tab for everything except `chocolate`
(food-and-drinks, the port equivalent of the original consumable tab);
`powder_cement`/`ingot_c4` also sit in ingredients (their original tab is the
parts tab, not the food tab — they are recipe inputs first, foods second).

## Chemical-plant recipes ported (14 of the 15 skipped)

All in `data/hbm/recipes/chemical_plant/chem_<suffix>.json`, exact original
duration/power/counts/fluid amounts. Config defaults as in chemplant3:
`enable528PressurizedRecipes = true` (chem.c4 `UNSATURATEDS` pressure 1),
`enableLBSM = false` (chem.concreteasbestos asbestos count 4, not 1).
`Items.dye` meta 3 is cocoa beans in 1.7.10, ported as `minecraft:cocoa_beans`
(the same substitution the original `chocolate_milk`/`ingot_smore` recipes use).

| recipe | t / HE/t | item inputs | fluid inputs | item outputs | fluid outputs |
|---|---|---|---|---|---|
| `chem.ticl4` | 60/500 | 4 `chunk_ilmenite`, 1 any coke (array) | `CHLORINE` 500 | – | `TITANIUM_TETRACHLORIDE` 4000 |
| `chem.tarsand` | 200/100 | 16 `ore_oil_sand`, 1 `#forge:oil_tar` | – | 16 `minecraft:sand` | `BITUMEN` 1000 |
| `chem.tel` | 40/100 | 1 `#forge:oil_tar`, 1 `#forge:dusts/lead` | `PETROLEUM` 100, `STEAM` 1000 | 1 `fuel_additive_antiknock` | – |
| `chem.deicer` | 40/100 | – | `GAS` 100, `HYDROGEN` 50 | 1 `fuel_additive_deicer` | – |
| `chem.concrete` | 100/100 | 1 `powder_cement`, 8 gravel, 8 `#forge:sand` | `WATER` 2000 | 16 `concrete_smooth` | – |
| `chem.concreteasbestos` | 100/100 | 4 `powder_cement`, 4 `#forge:ingots/asbestos`, 8 `#forge:sand` | `WATER` 2000 | 16 `concrete_asbestos` | – |
| `chem.ducrete` | 150/100 | 4 `powder_cement`, 1 `#forge:ingots/ferrouranium`, 8 `#forge:sand` | `WATER` 2000 | 8 `ducrete_smooth` | – |
| `chem.liquidconk` | 100/100 | 1 `powder_cement`, 8 gravel, 8 `#forge:sand` | `WATER` 2000 | – | `CONCRETE` 16000 |
| `chem.meth` | 60/300 | 1 wheat, 2 cocoa beans | `LUBRICANT` 400, `PEROXIDE` 500 | 4 `chocolate` | – |
| `chem.c4` | 100/1000 | 1 `#forge:dusts/saltpeter` | `UNSATURATEDS` 500@1 | 4 `ingot_c4` | – |
| `chem.agar` | 100/250 | 1 sugar, 1 `powder_sawdust` | `SALIENT` 1000 | 1 `bacteria_agar` | – |
| `chem.anthraxrecycling` | 100/250 | 4 `bacteria_anthrax_dead` | `SALIENT` 250 | 1 `bacteria_agar` | – |
| `chem.growinertanthrax` | 600/500 | 1 inert, 1 agar | `WATER` 4000 | 2 inert | – |
| `chem.growmutatedanthrax` | 600/500 | 1 mutated, 1 agar | `WATER` 4000 | 2 mutated | – |

### Remaining skipped (1)

| recipe | reason |
|---|---|
| `chem.mutateanthrax` | Its first output slot is a `ChanceOutputMulti` — a weighted, mutually exclusive pick of 1 mutated / 79 dead / 20 inert anthrax (`GenericRecipes.ChanceOutputMulti.collapse` via `WeightedRandom`) — plus a second deterministic `nuclear_waste_tiny` output. The port `hbm:chemical_plant` serializer only supports independent per-item `chance` rolls with at most three item outputs (`ChemicalPlantRecipe.ItemOutput.collapse`); encoding the pick as three independent chances (0.01/0.79/0.20) plus the waste would need four outputs and would roll independently (zero-to-many bacteria per operation), which is not the original behaviour. It stays on `SKIPPED_NAMES` with this reason recorded there. |

Result: **82 original = 81 loaded + 1 skipped** (67 + 14 loaded; skip list
15 -> 1).

## Elsewhere recipes unblocked by these items (ported, straightforward)

Investigated every other skipped recipe in the port that named a chemblk item
as its blocker. The ones whose *only* blocker was a chemblk item and whose
recipe system is plain JSON (or an existing recipe's ingredient broadening)
were ported:

| recipe | file | exact values (original source) |
|---|---|---|
| mixer `PETROIL_LEADED` | `recipes/mixer/petroil_leaded.json` | 10000 PETROIL + 1 `fuel_additive_antiknock` -> 12000 `PETROIL_LEADED`, 40 t (`MixerRecipes` line 85) |
| mixer `GASOLINE_LEADED` | `recipes/mixer/gasoline_leaded.json` | 10000 GASOLINE + 1 antiknock -> 12000, 40 t (line 86) |
| mixer `COALGAS_LEADED` | `recipes/mixer/coalgas_leaded.json` | 10000 COALGAS + 1 antiknock -> 12000, 40 t (line 87) |
| shredder `block_slag` | `recipes/shredder_block_slag.json` | 1 `block_slag` -> 4 `powder_cement` (`ShredderRecipes` line 209) |
| shredder `chunk_rare` | `recipes/shredder_chunk_rare.json` | 1 `chunk_rare` -> 1 `powder_desh_mix` (`ShredderRecipes` line 207) |
| solidifier CRACKOIL | `recipes/solidifier/crackoil_to_oil_tar_crack.json` | 200 `CRACKOIL` -> 1 `oil_tar_crack` (`SolidificationRecipes` `SF_CRACK`) |
| solidifier COALOIL | `recipes/solidifier/coaloil_to_oil_tar_coal.json` | 200 `COALOIL` -> 1 `oil_tar_coal` (`SF_COALOIL`) |
| solidifier HEAVYOIL | `recipes/solidifier/heavyoil_to_oil_tar.json` | 150 -> 1 crude `oil_tar` (`SF_HEAVY`) |
| solidifier HEAVYOIL_VACUUM | `recipes/solidifier/heavyoil_vacuum_to_oil_tar.json` | 150 -> 1 crude (`SF_HEAVY`) |
| solidifier BITUMEN | `recipes/solidifier/bitumen_to_oil_tar.json` | 100 -> 1 crude (`SF_BITUMEN`) |
| solidifier COALCREOSOTE | `recipes/solidifier/coalcreosote_to_oil_tar_coal.json` | 200 -> 1 `oil_tar_coal` (`SF_CREOSOTE`) |
| solidifier WOODOIL | `recipes/solidifier/woodoil_to_oil_tar_wood.json` | 1000 -> 1 `oil_tar_wood` (`SF_WOOD`) |
| solidifier LUBRICANT | `recipes/solidifier/lubricant_to_oil_tar_paraffin.json` | 100 -> 1 `oil_tar_paraffin` (`SF_LUBE`) |

Two already-ported recipes had their ingredient broadened from the
crude-only deviation to the full original `ANY_TAR.any()` group
(now `#forge:oil_tar`): mixer `bitumen.json` (solid) and pyro-oven
`soot_from_tar.json` (input item).

Investigated and deliberately **not** ported here, with reasons:

- `ass.minenaval` / `ass.explosivelenses2` / `ass.himarssmallhe` and the
  twelve-charge bomb recipes: input is `ANY_PLASTICEXPLOSIVE.ingot()`
  (semtex **or** C4); `ingot_semtex` is still unported, so chemblk items are
  not their sole blocker.
- Crafting `ingot_c4` shapeless (`PowderRecipes`): consumes
  `Fluids.UNSATURATEDS.getDict(1000)` — a fluid-dict container item with no
  vanilla-crafting equivalent in the port — so it cannot be expressed as a
  crafting JSON.
- Ores2 smelting `ore_meteor_rareearth` -> 16 `chunk_rare`: now expressible,
  but the recipe set is driven by the ore slice's `Ores2Registration`
  definition table and its `Ores2GameTests` absence probe; left to that slice
  (the item and its tag-free direct id are ready for it).
- Combination-oven non-crude tar entries, crystallizer cement/tar/moonstone
  entries, outgasser/rockmill/ammo-press/pedestal entries naming these items:
  all sit in other slices' Java recipe tables (or partial tables) with their
  own pinned counts, and several carry additional non-chemblk blockers
  (briquette items, bedrock-ore grades, fluid-dict inputs). The items now
  exist for those slices; porting them here would mean editing their tables
  and count tests wholesale, which is not the chemblk scope.
- Crafting `powder_cement` shapeless (limestone dust + 3 clay balls): its
  recipe system (vanilla crafting JSONs from `PowderRecipes`) is owned by the
  crafting slices; noted here so it is not lost.

Side effect, intended: the machines3 vending-machine snack pool already lists
`chocolate` (weight 10); it now resolves instead of being filtered out as
`Items.AIR`.

## Test-assertion updates (exact counts/probes only)

- `ChemicalPlantGameTests`: javadoc 67/15 -> 81/1; loaded `67 -> 81`,
  skip list `15 -> 1`, negative id probe `chem_tarsand` -> `chem_mutateanthrax`,
  blocker comment rewritten, `available(null)` `67 -> 81`.
- `Uf6GameTests`: loaded `67 -> 81`; skip list `15 -> 1`; skipped probes
  `chem.c4`/`chem.tarsand`/`chem.concrete` -> `chem.mutateanthrax`;
  id probe `chem_c4` -> `chem_mutateanthrax`; comment updated.
- `ChemFactoryGameTests`: shared chemical-plant count `67 -> 81`.
- `PartsAutoGameTests`: loaded `67 -> 81`, skip list `15 -> 1`;
  `stillBlockedRecipesStayAbsent` chem probes
  `chem.c4`/`chem.concrete`/`chem.tarsand`/`chem.tel` -> `chem.mutateanthrax`.
- `ChemicalPlantAudit2GameTests`: skip probes `chem.tarsand` + `chem.concrete`
  -> the single still-skipped `chem.mutateanthrax` (constants renamed
  accordingly); the ported `chem.asphalt` case is untouched.
- `MixerGameTests` + `MixerRecipes`: loaded `45 -> 48`, skip lists `5 -> 2`
  (leaded fuels removed; `PHEROMONE_M`/`BAUXITE_SOLUTION` remain), skipped-id
  probe `petroil_leaded` -> `bauxite_solution`, javadoc counts updated.
- `LiquefactorGameTests.onlyPortedRecipesExist`: solidification recipe count
  `2 -> 10` (2 pre-existing + 8 tar entries); failure text parenthetical
  `(solid fuel / bitumen)` -> `(solid fuel)` (bitumen solidifier now ported;
  the DIESEL/GAS/NONE absence checks are unchanged).
- `PyroCokerGameTests`: `soot_from_tar` input spec `hbm:oil_tar` ->
  `#forge:oil_tar` (the helper already supports `#tag` specs).

No other test references the removed skip names or the old counts (verified by
grep over `src/main/java` for `chem.c4`, `chem.tarsand`, `chem.concrete`,
`chem.tel`, the `67`/`15` chemical-plant counts and `petroil_leaded`).
`BattPackGameTests`, `ExoticGameTests` and `ColtanGameTests` only assert that
their own recipes are *off* the skip list, which is unchanged.

## Tests (8 new, batch `chemblk1`, template `empty`)

`ChemBlkGameTests`: `itemsKeepOriginalIdsStacksAndMetas`,
`foodValuesKeepOriginalValues` (cement/C4 nutrition; chocolate pill use
duration + effects + consumption), `tarTagsMatchAnyTarGroup`,
`modelsAndTexturesExist`, `concreteAndC4RecipesKeepOriginalValues`,
`ticTarAndFuelRecipesKeepOriginalValues`,
`methAndBacteriaRecipesKeepOriginalValues` (incl. `chem.mutateanthrax` still
absent), `elsewhereRecipesUnblocked` (mixer leaded + bitumen ANY_TAR,
shredder slag/rare, solidifier tar entries, pyro soot ANY_TAR).

## Deviations

- **`chem.mutateanthrax` stays skipped** (see table above): weighted
  mutually-exclusive `ChanceOutputMulti` is not expressible in the port
  serializer without a recipe-system change.
- **Chocolate overdose/potion-sickness omitted**: `ItemPill.onFoodEaten` also
  applied `VersatileConfig` potion sickness and a 1-in-25 lethal
  `ModDamageSource.overdose` hit. Neither system has a port counterpart (no
  overdose damage source is registered), so `ChocolateItem` applies only the
  three movement/haste effects; the roll is documented here and in the class
  javadoc rather than silently dropped.
- **`ingot_c4` wolf-food flag has no 1.20.1 equivalent**: the original
  `ItemLemon(4, 5F, true)` third argument (`isWolfFood`) does not exist in
  1.20.1; nutrition 4 / saturation 5.0 are exact.
- **Tar aggregate tag scope**: `forge:oil_tar` holds the four `ANY_TAR`
  subtypes only, mirroring the original `DictGroup`; wax/paraffin have their
  own per-subtype tags but are not in the aggregate.
- **Lang fallback**: fragment values are the original `.lang` names verbatim;
  where a locale's original file lacks a key the en_US original is used
  (de_de 0, en_us 0, fr_fr 17, it_it 7, ja_jp 5, pl_pl 10, pt_br 5, ru_ru 0,
  uk_ua 5, zh_cn 4 of 17 — the originals' own gaps, e.g. fr_FR has none of
  these keys). No name was invented or translated.
- Merge step: fold `merge/chemblk1/lang_<code>.json` into the ten
  `assets/hbm/lang/<code>.json` files (17 keys each), and optionally call
  `ChemBlkRegistration.register(modBus)` from `HbmPort` — the guard makes it
  harmless next to the self-registration subscriber used in this worktree.
  Client rendering was not exercised by the dedicated-server tests (same
  limit as the earlier item slices).

## Files

New Java (`src/main/java/com/hbm/port/item/chemblk/`):
`ChemBlkRegistration.java` 130, `TarType.java` 50, `BacteriaType.java` 33,
`ChunkType.java` 42, `FuelAdditiveType.java` 32, `ChocolateItem.java` 34,
`ChemBlkGameTests.java` 516 lines.

New resources: 17 item models, 17 textures (byte-identical copies, hash
verified), 7 tar tag files, 14 chemical-plant recipes, 3 mixer recipes,
2 shredder recipes, 8 solidifier recipes.

Edited existing files: `ChemicalPlantRecipes.java` (skip list),
`MixerRecipes.java` (skip lists), `mixer/bitumen.json` and
`pyro_oven/soot_from_tar.json` (ANY_TAR broadening), and the eight test files
itemised above (counts/probes only).

## Verification

From `port-1.20.1` after deleting `run/world`:
`.\gradlew.bat build runGameTestServer --console=plain`.

- Run 1: 2165 tests, 1 failure — `onlyportedrecipesexist`
  (`Expected two ported solidification recipes, found 10`), the stale count
  for the eight new solidifier tar recipes; all 8 new chemblk tests passed.
- Run 2 (clean world, after the count update): **All 2165 required tests
  passed :)**, `BUILD SUCCESSFUL in 8m 47s` (2157 pre-existing + 8 new).
  No known-flake failures appeared in either run. Full log tail:
  `merge/chemblk1/TEST_OUTPUT.txt`. No commit was created.
