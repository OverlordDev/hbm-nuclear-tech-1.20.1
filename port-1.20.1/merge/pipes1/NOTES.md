# Autogen pipe items + unblocked recipes (pipes1) — NOTES

Worktree `wt-pipes1`, project `port-1.20.1`. Originals: `src/main/java/com/hbm/inventory/material/Mats.java`,
`MaterialShapes.java` (`PIPE = "ntmpipe"`), `OreDictManager.java:552,760`, `items/ModItems.java:2545`
(`pipe = new ItemAutogen(PIPE).oun("pipentm")`, texture `pipe`), `items/special/ItemAutogen.java`.

## Original autogen pipes

Seven materials had `PIPE` in their `Mats` autogen set. The original is one metadata item
(`hbm:pipe`) sharing `textures/items/pipe.png`, display name `item.pipentm.name` (`%s Pipe`)
with the localized material name, ore dict `ntmpipe<Material>` per material. The port splits
autogen shapes into per-material items (`plate_welded_<mat>`, `wire_dense_<mat>`, ...); for
pipes it already had the deprecated steel item `pipes_steel`, so the new ids follow that
spelling: `pipes_<material>`.

| Material (Mats) | Port item id | Forge tag | Original ore dict | Molten tint | Status |
|---|---|---|---|---|---|
| IRON | `pipes_iron` | `forge:pipes/iron` | `ntmpipeIron` | `0xFFA259` | new |
| COPPER (`CU`) | `pipes_copper` | `forge:pipes/copper` | `ntmpipeCopper` | `0xC18336` | new |
| ALUMINIUM (`AL`) | `pipes_aluminium` | `forge:pipes/aluminum` | `ntmpipeAluminum` | `0xD0B8EB` | new |
| LEAD (`PB`) | `pipes_lead` | `forge:pipes/lead` | `ntmpipeLead` | `0x646470` | new |
| STEEL | `pipes_steel` | `forge:pipes/steel` | `ntmpipeSteel` | `0x4A4A4A` (not applied, see below) | already in port (`MissingItemsRegistration`), not re-registered |
| DURA | `pipes_dura_steel` | `forge:pipes/durasteel` | `ntmpipeDuraSteel` | `0x42665C` | new |
| RUBBER | `pipes_rubber` | `forge:pipes/rubber` | `ntmpipeRubber` | `0x4B4A3F` | new |

Tag names keep the original ore-dict spelling lower-cased (`aluminum`, `durasteel`), exactly
as the existing `forge:ingots/aluminum` / `forge:ingots/durasteel` tags do; item ids keep the
port's `aluminium` / `dura_steel` spelling. Texture: `assets/hbm/textures/item/pipe.png` is a
byte-identical copy of the original `textures/items/pipe.png` (181 bytes, SHA-256 verified
against the original tree); all six new item models point at it. Solid light/dark colours are
carried on `PipeMaterial` and checked in tests.

## Files

| File | Lines |
|---|---:|
| `src/main/java/com/hbm/port/item/pipes/PipeMaterial.java` | 64 |
| `src/main/java/com/hbm/port/item/pipes/PipesRegistration.java` | 112 |
| `src/main/java/com/hbm/port/item/pipes/PipesClient.java` | 18 |
| `src/main/java/com/hbm/port/item/pipes/PipesGameTests.java` | 317 |
| `src/main/java/com/hbm/port/machine/anvil/AnvilRecipes.java` | 754 (+92) |
| Assembly recipe JSONs (26, below) | 34–70 each, 1,073 total |
| Forge pipe tags (7 per-material ×6 lines + parent `pipes.json` 12) | 54 |
| Item models (6 ×6) | 36 |
| `textures/item/pipe.png` | binary, 181 bytes |
| Lang fragments `merge/pipes1/lang_<code>.json` (10 ×8) | 80 |
| `merge/pipes1/TEST_OUTPUT.txt` | 230 |
| `merge/pipes1/NOTES.md` (this file) | 178 |
| Test-count edits: `AssemblyDataGameTests.java` (223), `AssemblyGameTests.java` (441), `AnvilRecipePortGameTests.java` (321) | counts only |

`PipesRegistration.register(IEventBus)` is guarded and self-registers via
`@Mod.EventBusSubscriber` + `onConstruct(FMLConstructModEvent)`; `HbmPort.java` was not edited.
Merge note: add `com.hbm.port.item.pipes.PipesRegistration.register(modBus);` to `HbmPort`
(the guard makes the automatic call a no-op). `PipesClient` is an auto-discovered client subscriber.
Lang fragments contain only the six new items (`item.hbm.pipes_<mat>`); `pipes_steel` already
has port lang entries and existing lang JSONs were not edited. Merge fragments by key.

## Tags created

`data/forge/tags/items/pipes/{iron,copper,aluminum,lead,steel,durasteel,rubber}.json` (one item
each; steel contains the existing `hbm:pipes_steel`) plus the parent
`data/forge/tags/items/pipes.json` with all seven, following the `wires/dense` / `shells`
convention. Populating `forge:pipes/steel` also activates the pre-existing gated
`data/hbm/recipes/deco_pipe.json` crafting recipe (2 steel pipes -> 6 deco pipes), which is
not otherwise changed.

## Assembly recipes added (26)

Rows from `assembly3/NOTES.md` whose normal inputs contain a non-steel `.pipe()`; all other
inputs and outputs were verified to exist in the port at HEAD (outputs of sal9000/slopper/
chemfac/gasturbine/leviturbine were the blockers listed in assembly3 and have since been
ported by their own slices). Ingredient representation follows assembly3: forge tag when one
exists, otherwise the single port item; `ANY_PLASTIC` -> `[ingot_polymer, ingot_bakelite]`,
`ANY_HARDPLASTIC` -> `[ingot_pc, ingot_pvc]`, `ANY_RESISTANTALLOY.ingot` -> tag
`forge:ingots/tcalloy`, `RUBBER.ingot`/`DURA.plate`/`BIGMT.plate`/`STAR.ingot` -> direct items.
Expensive alternates are dropped and 528 pools are not represented, as in assembly3.

| Original | File (`data/hbm/recipes/assembly/`) | Output | Duration/power | Pipe input |
|---|---|---|---|---|
| `ass.chemplant` (264) | `machine_chemical_plant.json` | `machine_chemical_plant` | 200/100 | copper ×2 |
| `ass.chemplantAlt` (267) | `machine_chemical_plant_alt.json` | `machine_chemical_plant` | 200/100 | copper ×4 |
| `ass.purex` (270) | `machine_purex.json` | `machine_purex` | 300/100 | rubber ×8 |
| `ass.sal9000` (276) | `machine_supercomputer.json` | `machine_supercomputer` | 400/1000 | copper ×8 |
| `ass.pyrooven` (338) | `machine_pyrooven.json` | `machine_pyrooven` | 300/100 | copper ×12 |
| `ass.compactcompressor` (351) | `machine_compressor_compact.json` | `machine_compressor_compact` | 200/100 | copper ×4 |
| `ass.slopper` (385) | `machine_ore_slopper.json` | `machine_ore_slopper` | 200/100 | copper ×3 |
| `ass.chemfac` (406) | `machine_chemical_factory.json` | `machine_chemical_factory` | 400/100 | copper ×8 |
| `ass.pistonsetdesh` (421) | `piston_set_desh.json` | `piston_set_desh` | 200/100 | dura ×4 |
| `ass.pistonsetstar` (423) | `piston_set_starmetal.json` | `piston_set_starmetal` | 200/100 | dura ×4 |
| `ass.turbofan` (425) | `machine_turbofan.json` | `machine_turbofan` | 300/100 | dura ×4 |
| `ass.gasturbine` (428) | `machine_turbinegas.json` | `machine_turbinegas` | 400/100 | dura ×4, steel ×4 |
| `ass.iturbine` (434) | `machine_industrial_turbine.json` | `machine_industrial_turbine` | 200/100 | dura ×4 |
| `ass.leviturbine` (437) | `machine_chungus.json` | `machine_chungus` | 600/100 | dura ×16, steel ×16 |
| `ass.fusionpipes` (586) | `fusion_pipes.json` | `fusion_component` ×4, variant 3 (motor) | 100/100 | copper ×2 |
| `ass.mpt10solid` (835) | `mp_thruster_10_solid.json` | `mp_thruster_10_solid` | 100/100 | dura ×1 |
| `ass.mpt15solid` (845) | `mp_thruster_15_solid.json` | `mp_thruster_15_solid` | 200/100 | dura ×3 |
| `ass.mpt15solid16` (847) | `mp_thruster_15_solid_hexdecuple.json` | `mp_thruster_15_solid_hexdecuple` | 200/100 | dura ×3 |
| `ass.mpt15hydro` (849) | `mp_thruster_15_hydrogen.json` | `mp_thruster_15_hydrogen` | 200/100 | dura ×3 |
| `ass.mpt15hydrodual` (851) | `mp_thruster_15_hydrogen_dual.json` | `mp_thruster_15_hydrogen_dual` | 200/100 | dura ×3 |
| `ass.mpt15bfshort` (853) | `mp_thruster_15_balefire_short.json` | `mp_thruster_15_balefire_short` | 200/100 | dura ×5 |
| `ass.mpt15bf` (855) | `mp_thruster_15_balefire.json` | `mp_thruster_15_balefire` | 200/100 | dura ×5 |
| `ass.mpt15bflarge` (857) | `mp_thruster_15_balefire_large.json` | `mp_thruster_15_balefire_large` | 200/100 | dura ×10 |
| `ass.mpt20solid` (865) | `mp_thruster_20_solid.json` | `mp_thruster_20_solid` | 400/100 | dura ×6 |
| `ass.mpt20solidmulti` (867) | `mp_thruster_20_solid_multi.json` | `mp_thruster_20_solid_multi` | 400/100 | dura ×6 |
| `ass.mpt20solidmultier` (869) | `mp_thruster_20_solid_multier.json` | `mp_thruster_20_solid_multier` | 400/100 | dura ×6 |

Still skipped in assembly: `ass.fusionbscco` (578) — `BSCCO.wireDense()` has no port item/tag
(`wire_dense_bscco` absent), so it stays absent despite the copper pipe now existing; asserted
in `PipesGameTests.stillBlockedRecipesStayAbsent`.

## Anvil recipes added (15)

Appended in `AnvilRecipes.registerPipesConstruction()` after `registerRemainingConstruction()`,
so first-match lookups for earlier entries are unchanged. Pipe-loop inputs use the plate tag
where the port has one; DuraSteel (no `forge:plates/durasteel`) uses the `plate_dura_steel`
item and rubber (no plate or ingot tag) uses the `ingot_rubber` item, mirroring the assembly
representations above.

| Original lines | Recipe | Tier |
|---|---|---:|
| 194–200 | Pipe loop ×7: 3 plates (dura: plates as items; rubber: ingots) -> 1 pipe, per material incl. steel -> `pipes_steel` | 1 |
| 226–232 | Rockmill: 16 stone, 4 steel plates, 1 copper pipe, 1 motor | 2 |
| 242–248 | Steam pump: 8 cobblestone, 16 planks, 8 copper plates, 2 lead pipes | 2 |
| 250–257 | Electric pump: 8 stone bricks, 16 steel plates, 4 lead pipes, 2 motors, 4 vacuum-tube circuits | 3 |
| 280–286 | Oil burner: 4 steel tanks, 3 steel pipes, 12 titanium ingots, 8 copper ingots | 2 |
| 297–303 | Heat exchanger: 4 rubber ingots, 16 copper ingots, 16 steel plates, 3 steel pipes | 3 |
| 937–942 | RBMK boiler recycling: blank ×1, copper pipes ×6, copper shells ×2 | 4 |
| 984–989 | Fusion heater recycling: steel pipes ×4, copper pipes ×2, analog circuit ×1 @0.5 | 1 |
| 990–995 | Fusion hatch recycling: steel pipes ×4, copper pipes ×4, analog circuit ×1 @0.75 | 1 |

Still skipped in anvil: electric heater (288–295, `ANY_PLASTIC.ingot` has no forge tag and the
anvil ingredient cannot express the assembly member array) and the deuterium tower (461–470,
sour-gas fluid-dict ingredient cannot be expressed in an anvil recipe); both asserted absent.

## Deviations

- **Tint model:** the original remaps the shared sprite two-tone (white/`0x505050` ->
  solid light/dark) and then multiplies by molten colour. A single `ItemColor` cannot express
  the remap, so — as in the cast/welded plate, bolt and shell slices — the shared greyscale
  sprite is kept byte-identical and tinted with `moltenColor` only. Solid colours are recorded
  on `PipeMaterial` and verified, but not baked into per-material sprites.
- **Steel:** `pipes_steel` is the pre-existing deprecated item with its own coloured sprite;
  it is not re-registered or tinted by this slice, but it now populates `forge:pipes/steel`
  (and the `forge:pipes` parent), which is the ore-dict role the original steel pipe played.
  Existing recipes that reference `hbm:pipes_steel` directly are unchanged; the new recipes
  reference steel pipes through the tag.
- **Lang:** names are the original `item.pipentm.name` template applied to the original
  `hbmmat.<material>` names per locale. `fr_fr` and `pl_pl` have no original template (fr has
  no material names either), so they use the English fallback, matching the port's existing
  fr/pl fallback for `pipes_steel`; `ja_jp` has no template, so its names are
  material + `shape.ntmpipe` (`パイプ`), matching the port's `鋼鉄パイプ` for steel.
- **Anvil plate inputs for dura/rubber** use direct items (see above) instead of forge tags,
  because the port has no `forge:plates/durasteel`, `forge:plates/rubber` or
  `forge:ingots/rubber` tag.

## Test assertion updates (only exact counts/indices, plus the skipped-example swap)

- `AssemblyDataGameTests.portedRecipesLoadAndCarryOriginalValues`: total `185 -> 211`, plates-pool available `182 -> 208`.
- `AssemblyDataGameTests.documentedSkippedRecipesAreAbsent`: total `185 -> 211`; skipped example `machine_purex` (now ported) -> `machine_rtg` (still absent).
- `AssemblyGameTests.menuKeepsOriginalSlotsAndShortSyncData`: `recipeIndex 125 -> 151`, `availableCount 182 -> 208`.
- `AssemblyGameTests.recipesMatchPositionallyWithCounts`: total `185 -> 211`.
- `AssemblyGameTests.recipeCyclingIsDeterministicAndResetsProgress`: menu `recipeIndex 125 -> 151`.
  (First/second cycled recipes and the copper predecessor `plate_combine_steel` are unchanged:
  all 26 new ids sort before `plate_copper`; index computed from the sorted recipe-id list.)
- `AnvilRecipePortGameTests.TOTAL_CONSTRUCTION`: `91 -> 106`.

New tests: `PipesGameTests` (batch `pipes1`, 5 tests) — items/tags/palettes/tints/creative,
models/textures, assembly counts + spot-checks, anvil counts + spot-checks (pipe loop, pumps,
heaters, RBMK boiler, fusion heater/hatch recycling), still-blocked absence.

## Verification

Deleted `run/world`, then ran `.\gradlew.bat build runGameTestServer --console=plain` twice
in `port-1.20.1`. Both runs: `2129 GAME TESTS COMPLETE`, `All 2129 required tests passed`,
`BUILD SUCCESSFUL`. The saved `TEST_OUTPUT.txt` is the second (clean) run; the first run was
the same 2129/2129 pass with PowerShell-wrapped warning formatting. No known-flake failures
occurred in either run. No commits made. No edits to `HbmPort.java`, existing lang JSONs,
`MaterialGameTests.java`, originals, or unrelated tests.
