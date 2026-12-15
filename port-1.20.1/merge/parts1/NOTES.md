# Autogen part items: part_generic, mechanisms, remaining shells (parts1) — NOTES

Worktree `wt-parts1`, branch `port/parts1`, project `port-1.20.1` (Forge 1.20.1).
Originals: `src/main/java/com/hbm/items/ItemGenericPart.java` (`EnumPartType`),
`items/ModItems.java` lines 2168 (`part_generic`), 2544 (`shell`), 2743 (`part_mechanism`),
`inventory/material/Mats.java` autogen sets, `MaterialShapes.java` (`SHELL`, `MECHANISM`).

This slice closes audit §B rows 4/8/9 (`merge/audit_gaps/REPORT.md` §E item 3): the
`part_generic` family, the `<material>_mechanism` autogen items and the two specialty
shells that the parts2 slice did not port. It then ports the assembly / anvil /
chemical-plant recipe rows that were skipped solely because these items (together with the
pipe items merged by pipes1 and other items registered since) were missing.

## Items added (12)

All are plain items, stack size 64 (the original metadata items had no stack override), in
the ingredients creative tab (the port equivalent of the original parts tab). Generic parts
keep their own untinted sprites; mechanisms and new shells share the original greyscale
sprites tinted with the material `moltenColor`, mirroring `ItemAutogen` and the
shell/pipe slices. The four basic shells (`shell_titanium`, `shell_copper`,
`shell_aluminium`, `shell_steel`) already exist in `Parts2Registration` and are not
re-registered; they keep their own tint handler.

### `part_generic` variants (from `ItemGenericPart.EnumPartType`)

| Port item id | Original variant (meta) | Texture (`textures/items/`) | Status |
|---|---|---|---|
| `part_generic_piston_pneumatic` | `PISTON_PNEUMATIC` (0) | `piston_pneumatic.png` | new |
| `part_generic_piston_hydraulic` | `PISTON_HYDRAULIC` (1) | `piston_hydraulic.png` | new |
| `part_generic_piston_electric` | `PISTON_ELECTRIC` (2) | `piston_electric.png` | new |
| `part_generic_lde` | `LDE` (3) | `low_density_element.png` | new |
| `part_generic_hde` | `HDE` (4) | `heavy_duty_element.png` | new |
| `part_generic_glass_polarized` | `GLASS_POLARIZED` (5) | `glass_polarized.png` | new |
| `part_generic_alclad` | `ALCLAD` (6) | `plate_alclad_generic.png` | new |

Ids follow the spellings already cited in `assembly3/NOTES.md`
(`part_generic_lde`, `part_generic_alclad`, `part_generic_glass_polarized`,
`part_generic_piston_hydraulic`). Textures are byte-identical copies of the originals
(SHA-256 verified, 264–389 bytes each); lang names are the original
`item.part_generic.<variant>.name` strings per locale.

### Mechanisms (`Mats.*.mechanism()`, shape `gunMechanism`, 4 ingots)

| Port item id | Source material (`Mats`) | Original ore dict | Molten tint | Status |
|---|---|---|---|---|
| `gunmetal_mechanism` | `MAT_GUNMETAL` | `gunMechanismGunMetal` | `0xF9C62C` | new |
| `weaponsteel_mechanism` | `MAT_WEAPONSTEEL` | `gunMechanismWeaponSteel` | `0x808080` | new |
| `saturnite_mechanism` | `MAT_SATURN` (`BIGMT`) | `gunMechanismSaturnite` | `0x30A4B7` | new |

New Forge tags `forge:mechanisms/<gunmetal|weaponsteel|saturnite>` plus the
`forge:mechanisms` parent, following the `shells`/`pipes` convention. Shared sprite
`part_mechanism.png` (byte-identical, 359 bytes). Lang names apply the original
`item.part_mechanism.name` template (`%s Mechanism`) to the original `hbmmat.*` names.

### Shells (`Mats.*.shell()`, shape `shell`, 4 ingots)

| Port item id | Source material (`Mats`) | Original ore dict | Molten tint | Status |
|---|---|---|---|---|
| `shell_titanium` | `MAT_TITANIUM` | `shellTitanium` | `0xA99E79` | already in port (parts2) |
| `shell_copper` | `MAT_COPPER` | `shellCopper` | `0xC18336` | already in port (parts2) |
| `shell_aluminium` | `MAT_ALUMINIUM` | `shellAluminum` | `0xD0B8EB` | already in port (parts2) |
| `shell_steel` | `MAT_STEEL` | `shellSteel` | `0x4A4A4A` | already in port (parts2) |
| `shell_weaponsteel` | `MAT_WEAPONSTEEL` | `shellWeaponSteel` | `0x808080` | new |
| `shell_saturnite` | `MAT_SATURN` (`BIGMT`) | `shellSaturnite` | `0x30A4B7` | new |

New tags `forge:shells/weaponsteel`, `forge:shells/saturnite`; the `forge:shells` parent
gains both items. Shared sprite `shell.png` already in the port (byte-identical).

No other material defines `MECHANISM` or `SHELL`, and no `part_generic_*`, mechanism or
specialty-shell item existed in the port before this slice (checked against port Java,
lang keys, models and textures).

## Files

| File | Lines |
|---|---:|
| `src/main/java/com/hbm/port/item/partsauto/GenericPartType.java` | 45 |
| `src/main/java/com/hbm/port/item/partsauto/MechanismMaterial.java` | 50 |
| `src/main/java/com/hbm/port/item/partsauto/AdditionalShellMaterial.java` | 49 |
| `src/main/java/com/hbm/port/item/partsauto/PartsAutoRegistration.java` | 124 |
| `src/main/java/com/hbm/port/item/partsauto/PartsAutoClient.java` | 18 |
| `src/main/java/com/hbm/port/item/partsauto/PartsAutoGameTests.java` | 425 |
| `src/main/java/com/hbm/port/machine/anvil/AnvilRecipes.java` | 775 (+21) |
| `src/main/java/com/hbm/port/machine/chemical/ChemicalPlantRecipes.java` | 66 (skip list −3) |
| Assembly recipe JSONs (14, below) | 576 total |
| Chemical-plant recipe JSONs (3, below) | 104 total |
| Item models (12 × 6) | 72 |
| Textures (8 binary, byte-identical) | 2,777 bytes total |
| Forge tags: `mechanisms.json` + 3 per-material, 2 shell additions (parent edited) | 38 new + 2 |
| Lang fragments `merge/parts1/lang_<code>.json` (10 × 14) | 140 |
| `merge/parts1/TEST_OUTPUT.txt` | 204 |
| `merge/parts1/NOTES.md` (this file) | 235 |
| Test-count edits (7 files, counts only except the noted probe/comment swaps) | — |

`PartsAutoRegistration.register(IEventBus)` is guarded and self-registers via
`@Mod.EventBusSubscriber` + `onConstruct(FMLConstructModEvent)`; `HbmPort.java` was not
edited. Merge note: add `com.hbm.port.item.partsauto.PartsAutoRegistration.register(modBus);`
to `HbmPort` (the guard makes the automatic call a no-op). `PartsAutoClient` is an
auto-discovered client subscriber. Lang fragments contain only the 12 new items; existing
lang JSONs were not edited. Merge fragments by key.

## Assembly recipes added (14)

Rows from `assembly3/NOTES.md` whose normal inputs/outputs now all exist in the port at
HEAD (verified item by item: every referenced item has a port model/lang/registration and
every tag resolves). Ingredient representation follows assembly3/pipes1: forge tag when one
exists, otherwise the single port item; `ANY_PLASTIC.ingot` ->
`[ingot_polymer, ingot_bakelite]`, `ANY_RUBBER.ingot`/`RUBBER.ingot` -> `ingot_rubber`,
`ANY_HIGHEXPLOSIVE.ingot` -> `[ball_tnt, ball_tatb]`, `PURG.billet()` -> `billet_pu_mix`
(registered since assembly3 by the nuclear-materials slice), drives ->
`drive_flash_flightsim` / `drive_disk_flightdata_processed` (registered since assembly3 by
machines7), `missile_soyuz`/`missile_lambda`/`missile_soyuz_lander` items likewise.
Expensive alternates are dropped and 528 pools are not represented, as in assembly3;
`setupNamed` carries no pool (precedent: `ass.analogAlt`).

| Original | File (`data/hbm/recipes/assembly/`) | Output | Duration/power | Decisive inputs |
|---|---|---|---|---|
| `ass.epress` (354) | `machine_epress.json` | `machine_epress` | 100/100 | piston_hydraulic ×2 |
| `ass.alclad` (960) | `part_generic_alclad.json` | `part_generic_alclad` | 200/50000 | aluminium dust ×8, copper plate ×2 |
| `ass.titaniumconstruction` (962) | `part_generic_alclad_alt.json` | `part_generic_alclad` | 600/1000 | titanium plate ×4, plastic ingots ×8 |
| `ass.soyuz` (965) | `missile_soyuz.json` | `missile_soyuz` | 6000/25000 | LDE ×32, titanium shells ×32, flightsim drive ×4 |
| `ass.lander` (974) | `missile_soyuz_lander.json` | `missile_soyuz_lander` | 2400/25000 | LDE ×12, aluminium shells ×4, flightsim drive ×8 |
| `ass.lambdarocket` (982) | `missile_lambda.json` | `missile_lambda` | 1200/50000 | alclad ×32, processed flight-data drive ×1 |
| `ass.spacelab` (989) | `satellite_science.json` | `satellite_science` | 1200/25000 | LDE ×16, aluminium shells ×16 |
| `ass.sensorrelay` (996) | `satellite_science_sensor.json` | `satellite_science_sensor` | 600/25000 | LDE ×1, quantum circuit ×1 |
| `ass.spysat` (1011) | `satellite_spy.json` | `satellite_spy` | 1200/25000 | glass_polarized ×8, LDE ×16 |
| `ass.scansat` (1018) | `satellite_scanner.json` | `satellite_scanner` | 1200/25000 | LDE ×16, dense gold wire ×32 |
| `ass.radarsat` (1025) | `satellite_radar.json` | `satellite_radar` | 1200/25000 | LDE ×4, cast gold plates ×16 |
| `ass.relaysat` (1067) | `satellite_relay.json` | `satellite_relay` | 1200/25000 | LDE ×16, aluminium shells ×16 |
| `ass.asat` (1088) | `satellite_asat.json` | `satellite_asat` | 1200/25000 | saturnite shells ×24, LDE ×16, `billet_pu_mix` ×12 |
| `ass.asatmissile` (1094) | `satellite_asat_ammo.json` | `satellite_asat_ammo` | 600/25000 | weapon-steel shells ×12, alclad ×16 |

Still skipped in assembly (each verified to still lack at least one other input/output):
all `ass.turret*`/`ass.maxwell`/`ass.arty`/`ass.himars`/`ass.fritz` rows and `ass.fel`,
`ass.orbitallaser`, `ass.deathray` (still need `battery_pack_*`); `ass.0gassembler`
(bismoid-bronze cast plate), `ass.astrominer`/`ass.lunarminer` (`plate_cast_saturnite`),
`ass.trackingradar` (resistant-alloy cast plate — `plate_cast_tcalloy`/`_cdalloy` absent),
`ass.xenrelay` (`crystal_xen`), `ass.detectorsat` (`wire_dense_bscco`),
`ass.rayscansat` (`wire_dense_schrabidate`). Asserted absent in
`PartsAutoGameTests.stillBlockedRecipesStayAbsent`.

## Anvil recipes added (2)

Appended in `AnvilRecipes.registerPartsShellConstruction()` after
`registerPipesConstruction()`, so first-match lookups for earlier entries are unchanged.
Original loop (AnvilRecipes 191–193): four plates -> one shell, tier 1. The port has no
`forge:plates/weaponsteel` / `forge:plates/saturnite` tag, so the plate items
(`plate_weaponsteel`, `plate_saturnite` from MissingItems2) are used directly, mirroring
the DuraSteel pipe-loop representation in pipes1.

| Original lines | Recipe | Tier |
|---|---|---:|
| 191–193 (loop remainder) | 4 weapon-steel plates -> `shell_weaponsteel` | 1 |
| 191–193 (loop remainder) | 4 saturnite plates -> `shell_saturnite` | 1 |

No other anvil entry uses `part_generic` or a mechanism (checked against the original
`AnvilRecipes.java`); the steel-shell smithing mold already existed.

## Chemical-plant recipes added (3)

From `chemplant3/NOTES.md` remaining-skipped rows; all other inputs/outputs verified at
HEAD. `ANY_COKE.gem` -> `[coke_coal, coke_lignite, coke_petroleum]` and `KEY_ANYPANE` ->
`forge:glass_panes` (the port's established `paneGlass` translation), blueprint pools
omitted as in chemplant3. `ChemicalPlantRecipes.SKIPPED_NAMES` drops these three names
(23 -> 20).

| Recipe | File (`data/hbm/recipes/chemical_plant/`) | t / HE-t | Item inputs | Fluid inputs | Output |
|---|---|---|---|---|---|
| `chem.lightconstruction` | `chem_lightconstruction.json` | 400/25000 | 2 `plate_dura_steel` | XYLENE 1000, PHOSGENE 1000, SOURGAS 4000 | 1 `part_generic_alclad` |
| `chem.carboncarbon` | `chem_carboncarbon.json` | 400/100000 | 8 any coke, 1 titanium plate | HEAVYOIL_VACUUM 1000, SYNGAS 8000 | 1 `part_generic_alclad` |
| `chem.polarized` | `chem_polarized.json` | 100/500 | 1 glass pane (tag) | PETROLEUM 1000 | 16 `part_generic_glass_polarized` |

## Deviations

- **Tint model:** as in the parts2/pipes slices, the shared greyscale sprites are kept
  byte-identical and tinted with `moltenColor` only; the original two-tone remap
  (white/`0x505050` -> solid light/dark) is recorded on the enums, not baked into sprites.
  Generic-part sprites are already coloured in the original and stay untinted.
- **Mechanism/shell tag names** keep the original ore-dictionary material spelling
  lower-cased (`forge:mechanisms/weaponsteel`, `forge:shells/saturnite`), as the existing
  shell tags do (`forge:shells/aluminum`).
- **Lang:** names are the original templates applied to the original `hbmmat.*` names.
  `fr_fr` has neither template nor material names, so it uses the English fallback
  (precedent: pipes1 `fr_fr`); `it_it`/`pl_pl` use the port's existing English material
  names with the English shape word where the original has no template (precedent: the
  port's `shell_*` names in those locales); `ja_jp` likewise appends `Mechanism`/`Shell`
  to the Japanese material names (precedent: port `shell_*` ja names). Missing
  generic-part names in `it_it`/`ja_jp`/`pl_pl`/`pt_br` fall back to English, as in the
  originals.
- **Assembly `ass.asat`** consumes `billet_pu_mix` and `satellite_science_sensor` as direct
  items; `ass.soyuz`/`ass.lander`/`ass.lambdarocket` were listed in assembly3 as also
  blocked by the soyuz/lambda items and drives, which have since been registered by their
  own slices and are verified present at HEAD — hence they are ported here.

## Test assertion updates (exact counts only, plus two required swaps)

- `AssemblyDataGameTests.portedRecipesLoadAndCarryOriginalValues`: total `211 -> 225`,
  plates-pool available `208 -> 222`.
- `AssemblyDataGameTests.documentedSkippedRecipesAreAbsent`: total `211 -> 225` (skipped
  example `machine_rtg` unchanged).
- `AssemblyGameTests.menuKeepsOriginalSlotsAndShortSyncData`: `recipeIndex 151 -> 157`,
  `availableCount 208 -> 222`.
- `AssemblyGameTests.recipesMatchPositionallyWithCounts`: total `211 -> 225`.
- `AssemblyGameTests.recipeCyclingIsDeterministicAndResetsProgress`: menu
  `recipeIndex 151 -> 157`. Index computed from the sorted recipe-id list: six new ids
  (`machine_epress`, `missile_lambda`, `missile_soyuz`, `missile_soyuz_lander`,
  `part_generic_alclad`, `part_generic_alclad_alt`) sort before `plate_copper`; the copper
  predecessor `plate_combine_steel` and the first/second cycled recipes are unchanged.
- `AnvilRecipePortGameTests.TOTAL_CONSTRUCTION`: `106 -> 108`.
- `PipesGameTests`: assembly `211 -> 225`, plates-available `208 -> 222`, anvil `106 -> 108`.
- `ChemicalPlantGameTests.skippedRecipesAreAbsent`: loaded `59 -> 62`, skip list
  `23 -> 20`, `available(null)` `59 -> 62`; javadoc counts and the stale `part_generic`
  word in the blocker comment updated to match.
- `Uf6GameTests.uf6RecipesKeepOriginalValues`: loaded `59 -> 62`;
  `Uf6GameTests.portedAndSkippedProbesStayCorrect`: skip list `23 -> 20`, skipped probe
  `chem.polarized` (now ported) -> `chem.tarsand`.
- `ChemFactoryGameTests`: shared chemical-plant count `59 -> 62`.

`ChemicalPlantAudit2GameTests` needed no change (`chem.tarsand`/`chem.concrete` remain
skipped). No other test files were touched; `HbmPort.java`, existing lang JSONs,
`MaterialGameTests.java` and the originals are untouched.

New tests: `PartsAutoGameTests` (batch `parts1`, 7 tests) — generic-part ids/textures/
stacks, mechanism+shell ids/palettes/tags/invented-item absence, models/textures, assembly
counts + all-new-recipe spot-checks, chemical-plant counts + spot-checks, anvil shell loop,
still-blocked absence.

## Verification

Deleted `run/world`, then ran `.\gradlew.bat build runGameTestServer --console=plain`
in `port-1.20.1` twice. Run 1: 2136 tests, one failure — this slice's own palette
expectation (`gunMechanismGunmetal` vs the original `gunMechanismGunMetal`); fixed.
Run 2 (saved as `TEST_OUTPUT.txt`): `2136 GAME TESTS COMPLETE`,
`All 2136 required tests passed`, `BUILD SUCCESSFUL`. 2129 pre-existing tests + 7 new.
No known-flake failures occurred. No commits made.
