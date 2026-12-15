# exp1 — expensive items, singularities, BIGMT/Saturnite and precision-assembler blockers

Worktree `wt-exp1`, project `port-1.20.1` (Forge 1.20.1). Originals (1.7.10):
`items/special/ItemExpensive.java`, `items/ItemEnums.java` (`EnumExpensiveType`,
`EnumLegendaryType`), `items/special/ItemSingularity.java`, `items/machine/ItemOrbitalAssembly.java`,
`items/machine/ItemBlueprintFolder.java`, `items/machine/ItemMachineUpgrade.java`,
`inventory/material/Mats.java` (`MAT_SATURN` = BIGMT), `inventory/OreDictManager.java` (BIGMT frame),
`inventory/recipes/AssemblyMachineRecipes.java`, `inventory/recipes/PrecAssRecipes.java`,
`inventory/recipes/PlasmaForgeRecipes.java`, `inventory/recipes/ParticleAcceleratorRecipes.java`,
`inventory/recipes/ChemicalPlantRecipes.java`, `inventory/recipes/SolderingRecipes.java`,
`main/CraftingManager.java`, `crafting/ArmorRecipes.java`, `crafting/WeaponRecipes.java`, and the
ten original `.lang` files.
Context: `merge/audit_gaps/REPORT.md` §B rows 5/8/17/21, §E; `merge/asmfluid1/NOTES.md`
(6 assembly rows still skipped for `item_expensive`; precass skip list of 10);
`merge/exotic1/NOTES.md` (`plsm.dfccore` + AMS cores skipped for singularity);
`merge/parts1/NOTES.md`; `merge/deton1/NOTES.md` (`ass.explosivelenses1` skipped for BIGMT plate);
`merge/world1/NOTES.md` (padlock_unbreakable recipe absent for BIGMT plate).

Package: `com.hbm.port.item.exp` (new). `ExpRegistration.register(IEventBus)` is guarded and
self-registers from `FMLConstructModEvent` (`@Mod.EventBusSubscriber`), so this isolated worktree
needs no `HbmPort.java` edit; the merge step is one optional call
`com.hbm.port.item.exp.ExpRegistration.register(modBus);` in `HbmPort` (guard makes it a no-op).
Existing lang JSONs, `MaterialGameTests.java`, originals and unrelated tests were not edited.

## Items registered (24 new; 1 existing reused)

| Port id | Original | Stack | Notes |
|---|---|---:|---|
| `item_expensive_steel_plating` | `EnumExpensiveType.STEEL_PLATING` (0) | 64 | `ExpensiveItem`, red "Expensive mode item" tooltip |
| `item_expensive_heavy_frame` | `HEAVY_FRAME` (1) | 64 | |
| `item_expensive_circuit` | `CIRCUIT` (2) | 64 | |
| `item_expensive_lead_plating` | `LEAD_PLATING` (3) | 64 | |
| `item_expensive_ferro_plating` | `FERRO_PLATING` (4) | 64 | |
| `item_expensive_computer` | `COMPUTER` (5) | 64 | |
| `item_expensive_bronze_tubes` | `BRONZE_TUBES` (6) | 64 | texture `item_expensive.bronze_tubes.png` (the `_alt` sprite is unused by the original icon path) |
| `item_expensive_plastic` | `PLASTIC` (7) | 64 | |
| `item_expensive_gold_dust` | `GOLD_DUST` (8) | 64 | |
| `item_expensive_degenerate_matter` | `DEGENERATE_MATTER` (9) | 64 | no assembly recipe in the original; PA + plasma expensive-mode input only |
| `item_expensive_cmb_tubes` | `CMB_TUBES` (10) | 64 | `plsm.cmbtubes` output; otherwise expensive-mode alternate input only |
| `singularity_proto` | `EnumSingularityType.PROTO` (0) | 1 | `SingularityItem`, `nuclear_waste` crafting remainder; animated `singularity.proto.png.mcmeta` copied |
| `singularity_standard` | `STANDARD` (1) | 1 | |
| `singularity_bhole` | `BHOLE` (2) | 1 | |
| `singularity_spark` | `SPARK` (3) | 1 | |
| `orbital_assembly_crystal_circuit` | `EnumOrbitalAssembly.CRYSTAL_CIRCUIT` (0) | 64 | shared `orbital_assembly.png` sprite |
| `orbital_assembly_singularity` | `SINGULARITY` (1) | 64 | |
| `parts_legendary_tier1` | `EnumLegendaryType.TIER1` (0) | 64 | one shared original lang name |
| `parts_legendary_tier2` | `TIER2` (1) | 64 | RPA plate input |
| `parts_legendary_tier3` | `TIER3` (2) | 64 | |
| `blueprint_folder` | `ItemBlueprintFolder` subtype 0 | 1 | subtypes 1/2 already exist port-side as `blueprint_folder_discover` (geology) / `blueprint_folder_secret` (stones) and are reused, not re-registered |
| `upgrade_fortune_1` | `ItemMachineUpgrade(FORTUNE, 1)` | 1 | `MachineUpgradeItem` with the new `FORTUNE` type |
| `upgrade_fortune_2` | `ItemMachineUpgrade(FORTUNE, 2)` | 1 | |
| `upgrade_fortune_3` | `ItemMachineUpgrade(FORTUNE, 3)` | 1 | |

All in the INGREDIENTS creative tab (port equivalent of the original parts/control/template tabs,
following the partsauto/exotic/machine-upgrade precedents). Textures are byte-identical copies of
the originals (hash-verified for circuit/proto/orbital/legendary/folder/fortune samples), models are
`minecraft:item/generated` referencing `hbm:item/<id>`. No new tags: the original registers no ore
dictionary frame for `item_expensive`, `singularity` subtypes or `parts_legendary` subtypes beyond
the items themselves. The BIGMT plate/mechanism blockers needed no new items: `BIGMT` is the
Saturnite frame, and `plate_saturnite` (MissingItems2), `plate_cast_saturnite` (exotic1) and
`saturnite_mechanism` (parts1) already exist in the port. Note the original `OreDictManager` BIGMT
frame registers only ingot+plate; cast plate/mechanism exist as autogen items (`Mats.MAT_SATURN`
CASTPLATE/MECHANISM shapes), which is exactly the asmfluid1 observation — the port recipes use those
existing autogen items directly.

Lang fragments `merge/exp1/lang_<code>.json` (10 locales, 24 keys each, values extracted from the
original `.lang` files; en_US fallback where a locale lacks the key — de_de 0, en_us 0, fr_fr 21,
it_it 18, ja_jp 7, pl_pl 18, pt_br 7, ru_ru 5, uk_ua 6, zh_cn 6).

## Recipes ported

### Assembly (10 JSONs in `data/hbm/recipes/assembly/`; exact original values, no pools)

| Original | File | Dur/power | Inputs (count) | Fluid in/out |
|---|---|---:|---|---|
| `ass.exsteelplating` (91) | `item_expensive_steel_plating.json` | 200/400 | cast steel plate tag 4, titanium plate tag 4, steel bolt tag 16 | — |
| `ass.exheavyframe` (93) | `item_expensive_heavy_frame.json` | 600/800 | exp steel plating 3, any-plastic ingot [polymer, bakelite] 8, welded copper tag 4, desh ingot tag 1, `bolt_dura_steel` 32 | — |
| `ass.excircuit` (95) | `item_expensive_circuit.json` | 400/4,000 | circuit basic 12, capacitor 8, rubber ingot 4 | SULFURIC_ACID 1,000 |
| `ass.exleadplating` (98) | `item_expensive_lead_plating.json` | 400/4,000 | exp steel plating 2, cast lead tag 8, boron ingot 2, tungsten bolt 32 | LUBRICANT 1,000 |
| `ass.exferroplating` (101) | `item_expensive_ferro_plating.json` | 1,200/10,000 | exp lead plating 3, cast ferrouranium tag 4, resistant ingot [tcalloy, cdalloy] 4 | UNSATURATEDS 1,000 |
| `ass.excomputer` (104) | `item_expensive_computer.json` | 1,200/16,000 | exp circuit 3, controller 4, capacitor board 4, `glass_quartz` 8 | PERFLUOROMETHYL 2,000 |
| `ass.bronzetubes` (107) | `item_expensive_bronze_tubes.json` | 3,000/250,000 | exp heavy frame 3, exp ferro plating 1, bismoid-bronze cast [bismuth, arsenic] 4, welded zirconium 1 | PERFLUOROMETHYL_COLD 4,000 / PERFLUOROMETHYL 4,000 |
| `ass.explastic` (111) | `item_expensive_plastic.json` | 600/20,000 | hard-plastic [pc, pvc] 4, any-plastic 16, rubber 8 | SOLVENT 1,000 |
| `ass.exgold` (114) | `item_expensive_gold_dust.json` | 600/10,000 | gold dust (`powder_gold`) 64 + gold dust 64 (two original entries kept) | — |
| `ass.explosivelenses1` (695) | `early_explosive_lenses.json` | 400/100 | aluminium plate tag 8, `det_cord` 8, `plate_saturnite` (BIGMT.plate) 2, high-explosive [ball_tnt, ball_tatb] 20, any-plastic 4 | — |

### Precision assembler (10 recipes in `PrecAssRecipes`, `SKIPPED` now empty)

| Original | Values |
|---|---|
| `precass.crystalcircuit` (600/20,000, pair 50/100, non-expensive branch) | chip quantum 4, `ingot_cft` 4, PCB 16, fine gold wire 32 → `orbital_assembly_crystal_circuit` (+`.recycle`) |
| `precass.singularity` (600/20,000, pair 50/100) | `singularity_proto` 1, schrabidium powder 32, resistant welded plate [tcalloy, cdalloy] 8, dense BSCCO wire 16 → `orbital_assembly_singularity` (+`.recycle`) |
| `precass.upgrade_fortune_ii` (300/10,000, pair 50/75) | chip 8, tantalium capacitor 4, `upgrade_fortune_1` 1, any-plastic ingot 4 → `upgrade_fortune_2` (+recycle) |
| `precass.upgrade_fortune_iii` (400/25,000, pair 25/75, SOLVENT 500) | chip 16, tantalium capacitor 16, `upgrade_fortune_2` 1, rubber ingot 4 (+recycle) |
| `precass.blueprints` (3,600/20,000, plain weighted) | paper 16, blue dye 16 (`KEY_BLUE` = dyeBlue), pufferfish 4 → `blueprint_folder` w10 / paper 16 w90 |
| `precass.beigeprints` (3,600/50,000, plain weighted) | paper 24, `cinnebar` 24, pufferfish 8 → `blueprint_folder_discover` w5 / paper 24 w95 |
| `precass.rpahelmet` (3,600/25,000, pool `discover.rpa`) | ajr plate 12, cast saturnite 4, advanced circuit 4, kevlar plate 8 → `rpa_helmet` |
| `precass.rpaplate` | ajr 24, cast saturnite 8, `saturnite_mechanism` 8, desh motor 8, kevlar 16, `parts_legendary_tier2` 1 → `rpa_plate` |
| `precass.rpalegs` | ajr 24, cast saturnite 8, desh motor 8, kevlar 16 → `rpa_legs` |
| `precass.rpaboots` | ajr 12, cast saturnite 4, kevlar 8 → `rpa_boots` |

Expensive-mode alternates (`inputItemsEx`, incl. the DEGENERATE_MATTER input of
`precass.singularity`) stay dropped, as everywhere in the port (no expensive-mode config; original
default is off, so the non-expensive branches above are the exact defaults).

### Plasma forge (13 entries in `FusionForgeRecipes#addExp1Recipes`, all single-item inputs)

| Original | Ignition / dur / power | Fluid in | Inputs |
|---|---|---:|---|
| `plsm.bhole` | 10,000,000 / 1,200 / 10,000,000 | STELLAR_FLUX 16,000 | `singularity_standard` 1 → `singularity_bhole` |
| `plsm.sparksing` | 10,000,000 / 1,200 / 10,000,000 | ASCHRAB 4,000 | standard 1, spark mix powder 24, sparkticle 1 → `singularity_spark` |
| `plsm.exsteelplating` | 1,000,000 / 40 / 100,000 | — | cast steel 4, titanium plate 4, steel bolt 16 |
| `plsm.excircuit` | 1,000,000 / 80 / 100,000 | SULFURIC_ACID 1,000 | basic 12, capacitor 8, rubber ingot 4 |
| `plsm.exleadplating` | 1,000,000 / 80 / 100,000 | LUBRICANT 1,000 | exp steel plating 2, cast lead 8, boron ingot 2, tungsten bolt 32 |
| `plsm.excomputer` | 1,000,000 / 240 / 100,000 | PERFLUOROMETHYL 2,000 | exp circuit 3, controller 4, capacitor board 4, `glass_quartz` 8 |
| `plsm.exgold` | 1,000,000 / 120 / 100,000 | — | gold dust 64 + 64 |
| `plsm.cmbtubes` | 12,500,000 / 6,000 / 10,000,000 | REFORMGAS 4,000 | exp bronze tubes 3, cast combine steel 4, chlorophyte powder 12 |
| `plsm.dfccore` | 50,000,000 / 12,000 / 100,000,000 | STELLAR_FLUX 12,000 | welded osmiridium 16, dense dineutronium wire 16, controller quantum 12, `singularity_spark` 1, chlorophyte powder 64 → `dfc_core` |
| `plsm.dfccoresing` | 50,000,000 / 1,200 / 10,000,000 | — | standard 1, dense schrabidate 16, euphemium plate 16 → `ams_core_sing` |
| `plsm.dfccorewormhole` | 50,000,000 / 1,200 / 10,000,000 | ASCHRAB 16,000 | bhole 1, dense schrabidate 32, dineutronium plate 16 → `ams_core_wormhole` |
| `plsm.dfccoreeoh` | 50,000,000 / 1,200 / 10,000,000 | ASCHRAB 16,000 | bhole 1, dense schrabidate 32, dalekanium plate 64, `part_generic_hde` 32 → `ams_core_eyeofharmony` |
| `plsm.dfccorespark` | 50,000,000 / 1,200 / 10,000,000 | STELLAR_FLUX 64,000 | spark 1, dense schrabidate 64, dense starmetal 64, `part_generic_hde` 32, dineutronium plate 64 → `ams_core_thingy` |

### Crafting (7 JSONs)

- `padlock_unbreakable.json` shaped `" P "/"PBP"/"PDP"`, P = BIGMT.plate() = `plate_saturnite`,
  B = DURA.bolt() = `bolt_dura_steel`, D = `minecraft:diamond` (CraftingManager 552).
- `rune_dagaz/hagalaz/jera/thurisaz.json` shapeless: `rune_blank` + `powder_spark_mix` +
  `singularity_standard/proto/spark/bhole` (CraftingManager 684-687).
- `parts_legendary_tier1_from_tier2.json` shapeless: 1× tier2 → 3× tier1; and tier3 → 3× tier2
  (CraftingManager 904/906). The chainsteel shapeless recipes (903/905/907) stay out:
  `ingot_chainsteel` is not registered in the port.

### Soldering (3 JSONs in `data/hbm/recipes/soldering/`)

`upgrade_fortune_1.json` (200/1,000: vacuum tube 4 + capacitor 1; template + niobium powder 4),
`upgrade_fortune_2.json` (300/10,000: chip 8 + capacitor 4; fortune_1 + any-plastic ingot tag 4),
`upgrade_fortune_3.json` (400/25,000, SOLVENT 500: chip 16 + capacitor 16; fortune_2 + rubber
ingot 4) — mirroring the ported speed/effect/power files and `SolderingRecipes` 183-187/211-212
with the non-LBSM counts.

### Particle accelerator (2 collisions in `Particle.DEFAULTS`)

`particle_copper + billet_u238 @10000 -> singularity_proto + nuclear_waste_tiny` and
`item_expensive_gold_dust + ingot_schrabidium @10000 -> item_expensive_degenerate_matter`
(ParticleAcceleratorRecipes 86-106). The digamma collision (93-99) stays out: `particle_digamma`
is not ported.

### Chemical plant `chem.mutateanthrax` (serializer extension, see below)

600 t / 2,000 HE, WATER 4,000 in; inputs inert anthrax 1, agar 1, Co-60 nugget 1; weighted output
mutated 1 / dead 79 / inert 20 (exactly one pick); plus `nuclear_waste_tiny` 1 (deterministic).

### Bobmazon

`BobmazonOffers.STANDARD` gained the two original offers at sourceIndex 6/7:
`blueprint_folder` ×1 ASSEMBLY 64 caps and `blueprint_folder_discover` ×1 OIL 256 caps
(BobmazonOfferFactory 43-44), and lost the two `STANDARD_SKIPPED` entries. No other Bobmazon,
crate or world-loot entry is resolved by the new items: the world1 unresolved list
(`bottle_nuka`, `siox`, `wrench`, `canteen_vodka`, taurun set, `ammo_container`, `powder_ash`,
`casing_*`, `ammo_g40_he`) matches none of the exp1 ids, and `ingot_semtex` was already resolved by
deton1. `defuser` in POOL_PILE_MECHANICAL resolves dynamically by registry id since deton1.

## Serializer / runtime changes

- `ChemicalPlantRecipe`: new optional weighted group. JSON field `weighted_item_output`:
  `[{"item": ..., "count": 1, "weight": 1}, ...]` (weights are the original `ChanceOutput`
  itemWeights). New record `WeightedOutput(stack, weight)`, accessors `weightedOutputCount()`,
  `weightedOutput(i)`, `weightedTotal()`, `collapseWeighted(RandomSource)` (one weighted pick,
  `ChanceOutputMulti.collapse` semantics). The weighted group occupies output slot 0; plain
  `item_outputs` shift by one. Network format gains count + (stack, weight) per candidate after
  the plain item outputs. Old constructor kept (no weighted group), so existing callers/tests
  compile unchanged.
- `ChemicalPlantEntity` / `ChemFactoryEntity`: `canFitOutput` requires the weighted slot to be
  empty (the original `ModuleMachineBase.canFitOutput` rule for `possibleMultiOutput`); `produce`
  rolls the weighted pick into slot 0 and the plain outputs into the following slots.
- `MachineUpgradeItem.UpgradeType`: added `FORTUNE`.
- `ExcavatorEntity.upgradeLevel`: the exhaustive switch gained `FORTUNE -> 0` (unsupported type,
  same cap as OVERDRIVE/AFTERBURN there). Required for compilation.

## Count updates (computed from the sorted recipe lists, verified by script before editing)

| Table | Before | After |
|---|---:|---:|
| Assembly `all` | 527 | **537** (+10) |
| Assembly `available(POOL_PLATES)` | 524 | **534** |
| `plate_copper` menu index in available list | 457 | **467** (all 10 new ids sort before `plate_copper`; predecessor `plate_combine_steel` and first/second cycled recipes unchanged) |
| Chemical plant loaded | 81 | **82** (`SKIPPED_NAMES` 1 → 0) |
| Plasma-forge table / weld group | 16 / 11 | **29** / 11 |
| Precision-assembler entries (`PrecAssRecipes.all`) | 36 | **50** (`SKIPPED` 10 → 0) |
| Soldering recipes | 22 | **25** |
| Bobmazon standard retained / skipped offers | 5 / 29 | **7 / 27** (original total still 34; caps 50 → 370; standard pages 1 → 2) |

Test files edited for these counts/probes only: `AssemblyGameTests`, `AssemblyDataGameTests`,
`AssemblyFluidGameTests` (expensive-output absence loop → exactly-9 count; precass skip probe →
ported probe), `PipesGameTests`, `PartsAutoGameTests` (assembly + chem counts, mutateanthrax
probe), `DetonGameTests` (counts; `early_explosive_lenses` absent-assert removed, `mine_naval`
kept), `ChemicalPlantGameTests` (skippedRecipesAreAbsent: 82/0, mutateanthrax present),
`Uf6GameTests` (82/0, mutateanthrax loaded), `ChemFactoryGameTests` (82),
`ChemBlkGameTests` (82, empty skip list, mutateanthrax loaded),
`ChemicalPlantAudit2GameTests` (mutateanthrax loaded probe), `ExoticGameTests` (plasma 29,
dfccore present), `FusionStage2GameTests` (plasma 29), `WorkshopGameTests` (soldering 25, fortune
names out of the skipped loop), `World1GameTests` (padlock_unbreakable recipe present),
`BobmazonGameTests` (standard table rows, pageCount 2, page clamp 2, get(5)/get(6), ratingBar
index 6, counts 7+27, caps 370).

## Still skipped, with exact reasons

- `plsm.exheavyframe` / `plsm.exferroplating` / `plsm.explastic` — inputs are ANY-group ingots
  (`ANY_PLASTIC`, `ANY_RESISTANTALLOY`, `ANY_HARDPLASTIC`); the port plasma-forge `Input` is a
  single concrete item, so these cannot be expressed without a recipe-system change.
- `plsm.bronzetubes` — ANY_BISMOIDBRONZE cast group input plus a PERFLUOROMETHYL fluid **output**;
  the port plasma-forge recipe has no fluid-output field.
- `ass.minenaval` — verified expressible at HEAD (`sphere_steel`, `forge:pipes/steel`,
  plastic-explosive tag all exist), but it was not blocked by any exp1 item; out of this slice's
  scope, flagged for a follow-up slice.
- `plsm.platednt` — likewise expressible before exp1 and not exp1-blocked; untouched.
- Crafting `dns_plate` (needs `ingot_chainsteel`) and `missile_bhole` (needs the `missile_bhole`
  item), legendary chainsteel shapeless recipes (need `ingot_chainsteel`), PA digamma collision
  (needs `particle_digamma`) — inputs/outputs genuinely missing in the port.
- Exposure-chamber DEGENERATE_MATTER entry — expensive-mode branch only (original default off);
  correctly stays out, as before.
- `ItemSingularity.onEntityItemUpdate` drop explosions (PROTO blast, vortex/black-hole entities)
  — those entities are unported; the items themselves, remainder and recipes are exact.

## Deviations

- `PrecAssRecipes.build()` is a static table built on first class access; the new entries resolve
  items by registry id at build time (same pattern as the existing string-lookup inputs), so they
  appear once the game registries are baked, exactly like the pre-existing pairs.
- Singularity tooltip (`[trait.drop]`) and the on-ground explosion behaviour are not ported
  (entities unported); expensive items keep the original hardcoded red tooltip line.
- `getResultItem` of a weighted chemical-plant recipe still returns the first plain item output
  (`nuclear_waste_tiny` for mutateanthrax), matching the port's previous behaviour for the field.
- Client rendering was not exercised (dedicated-server GameTests only), as in previous slices; the
  proto singularity texture carries the original `.mcmeta` animation file.

## Tests (10 new, batch `exp1`, template `empty`)

`ExpGameTests` in `com.hbm.port.item.exp` (491 lines):
`expensiveItemsKeepOriginalValues`, `singularityOrbitalLegendaryFolderAndFortuneItems`,
`expensiveAssemblyRecipesMatchOriginal` (counts 537/534, copper index 467, mine_naval absent),
`padlockRuneAndLegendaryCraftingRecipes` (dns_plate/missile_bhole absent),
`precassExp1RecipesMatchOriginal` (pairs, weighted blueprints, RPA, table 50, skips empty),
`plasmaForgeExp1RecipesMatchOriginal` (13 recipes exact, 4 ANY-group absent probes, 29/11),
`solderingFortuneRecipesMatchOriginal`, `particleAcceleratorExp1Collisions`,
`chemMutateAnthraxWeightedOutput` (exact values, 3,000-roll seeded distribution, network
round-trip, weighted-slot-occupied refusal via `canProcess`, chem 82/0),
`bobmazonFolderOffersAndStillSkipped`.

## Verification

Deleted `run/world`, then ran `.\gradlew.bat build runGameTestServer --console=plain` in
`port-1.20.1` twice. Run 1: 2217 tests, 2 failures — both in the new exp1 batch and both inverted
assertions in the test itself (`precassexp1recipesmatchoriginal`,
`expensiveassemblyrecipesmatchoriginal`), fixed. Run 2: **All 2217 required tests passed**,
BUILD SUCCESSFUL in 9m 20s (2207 pre-existing + 10 new). No known-flake failures occurred. Full
log excerpt in `merge/exp1/TEST_OUTPUT.txt`. Temporary generation script and run log deleted.
No commits made. `HbmPort.java`, existing lang JSONs, `MaterialGameTests.java` and the originals
are untouched.

## Files

New Java (`src/main/java/com/hbm/port/item/exp/`): `ExpRegistration.java` 117 lines,
`ExpensiveItem.java` 22, `SingularityItem.java` 28, `ExpGameTests.java` 491.
New resources: 24 item models, 24 item textures (+1 mcmeta, byte-identical), 10 assembly recipes,
1 chem recipe, 7 crafting recipes, 3 soldering recipes. Lang: 10 fragments à 24 keys in
`merge/exp1/` (merge step: fold into `assets/hbm/lang/<code>.json`).
Edited existing files: `ChemicalPlantRecipe.java`, `ChemicalPlantEntity.java`,
`ChemicalPlantRecipes.java`, `ChemFactoryEntity.java`, `PrecAssRecipes.java`,
`FusionForgeRecipes.java`, `Particle.java`, `MachineUpgradeItem.java`, `ExcavatorEntity.java`,
`BobmazonOffers.java`, plus the test files listed above (26 modified files total in git diff).
