# asmfluid1 — assembly / precision-assembler fluid recipes

Worktree `wt-asmfluid1`, project `port-1.20.1` (Forge 1.20.1). Originals:
`src/main/java/com/hbm/inventory/recipes/AssemblyMachineRecipes.java`,
`.../recipes/loader/GenericRecipe.java`, `.../tileentity/machine/TileEntityMachineAssemblyMachine.java`,
`.../module/machine/ModuleMachineAssembler.java` + `ModuleMachineBase.java`, and
`.../inventory/recipes/PrecAssRecipes.java`.
Context: `merge/audit_gaps/REPORT.md` §E item 5 and §C (assembly serializer limits),
`merge/assembly3/NOTES.md` (15 fluid rows plus the two package templates),
`merge/orbusprecass/NOTES.md` (precision-assembler fluid rows).

No new recipe type and no `HbmPort.java` change: the existing `hbm:assembly` serializer in
`AssemblyRecipe` was extended in place, so the merge needs no registration call. No new
item/fluid keys, hence no lang fragments. Chemical-plant counts (67 loaded / 15 skipped) and
anvil count (112) are untouched.

## Serializer and runtime changes

### `hbm:assembly` recipe (`AssemblyRecipe.java`, 224 lines)

New optional JSON fields, following the `hbm:assembly_factory` shape (which mirrors the same
original `GenericRecipe`):

- `fluid_input`: `{"fluid": "<HbmFluids name>", "amount": <mB>}` — consumed once per completed
  operation (original `inputFluids`, limit 1; pressure is 0 in every original assembly
  registration, `new FluidStack(type, amount)`).
- `fluid_output`: `{"fluid": ..., "amount": ...}` — produced once per completed operation.
- `fluid_input_ex`: the original `inputFluidsEx` expensive-mode alternate. Only
  `ass.pwrheatex` has one (`PERFLUOROMETHYL`, 4,000 mB); it is now recorded in
  `pwr_heatex.json`. The port has no expensive-mode config, mirroring the original default
  `enableExpensiveMode = false` under which `inputFluidsEx` is a no-op, so the field is stored
  but never consumed. `inputItemsEx` alternates remain dropped, exactly as all previous
  assembly slices did (28 recipes).

Unknown/`NONE` fluid names and non-positive amounts are rejected. Network format gains six
fields (fluid id + amount for input, output and expensive input; id 0 = none). The old
8-argument constructor is kept (fluid-less default), so `Machines3Registration.strandRecipe()`
and existing test recipes compile unchanged; `PileRecipe`'s copy constructor now preserves the
fluid fields when wrapping.

One port adaptation is required by the package templates: the port's full fluid containers
encode their fluid in stack NBT (`FluidContainerItem`, key `Fluid`), which a 1.20.1 vanilla
`Ingredient` cannot test. `AssemblyRecipe.matchesInput(index, stack, checkCount)` therefore
additionally requires that a full fluid-container input in a fluid-output recipe carry exactly
that output fluid. In the original the unpackage input pack is keyed by the same fluid, so
this is the faithful equivalent; it is used by `matchesInputs`, the machine's `hasInput` and
its slot-validity check.

### Assembly machine runtime (`AssemblyEntity.java`, 430 lines; `AssemblyMenu.java`, 94 lines; `AssemblyScreen.java`, 120 lines)

The original `TileEntityMachineAssemblyMachine` owns `inputTank`/`outputTank`
(`new FluidTank(Fluids.NONE, 4_000)` each, NBT prefixes `i`/`o`) driven by
`ModuleMachineAssembler`. The port entity now does the same:

- implements `IFluidStandardTransceiver` (`getReceivingTanks` = input tank,
  `getSendingTanks` = output tank), so fluid ducts reach the single block directly (the
  multiblock `TilePort` layer remains unported, as before);
- every tick after the blueprint-pool gate, `setupTanks` conforms both tanks to the selected
  recipe (type change voids the contents, pressure 0), resets an unused tank, and resizes a
  used tank to `max(fill, 2 x recipe amount, 4_000)` — the exact original rule, so a 32,000 mB
  package recipe grows its tank to 64,000 mB;
- `canProcess` additionally requires the input tank to hold the recipe amount and the output
  tank to have room for the recipe amount (original `hasInput`/`canFitOutput`);
- on completion only (original `consumeInput`/`produceItem`): item inputs and the fluid input
  amount are consumed, the item output and the fluid output amount are produced. Power is
  still per tick; fluids are per operation, never per tick;
- tanks persist under the original `i`/`o` NBT prefixes, are included in the update tag, and
  are synced to the menu (`DATA_COUNT` 8 -> 12: input fill/type at 8/9, output fill/type at
  10/11; indices 0..7 unchanged). The screen draws the two original 52x16 gauges at
  (8, 115) and (80, 115) as colour fills over the original windows, like the precision
  assembler screen, with fill/type tooltips.

### Precision assembler (`PrecAssRecipes.java`, 244 lines)

`PrecAssEntity` already conformed its tanks, checked fluid inputs and produced fluid outputs;
only the recipe table lacked the fluid rows. `pair(...)` gained a fluid-input overload:
the main recipe carries the fluid input, and — exactly like the original `registerPair` — the
`.recycle` recipe carries a fluid output of `round(amount x reclaim%)` (pressure 0). Chance
and reclaim use the original non-expensive values (the port has no expensive-mode config);
all added recipes keep the port's existing 528 handling (`enable528 = true`, hidden unless
`PrecAssRecipes.ENABLE_528`, original pools kept where the original sets one).

## Assembly recipes added (283 files; total 240 -> 523)

All durations/powers/counts/fluids are the original `AssemblyMachineRecipes` values; pools are
null except where noted (528 pools are dropped, following the `warhead_nuclear` /
assembly-factory precedent; no new recipe carries a pool or group).

| Original | File | Duration | Power | Item inputs (count) | Fluid in | Fluid out |
|---|---|---:|---:|---|---|---|
| `ass.entanglementkit` (165) | `entanglement_kit.json` | 200 | 100 | cast dura plate (`forge:plates/cast_durasteel`) 4, copper plate (`forge:plates/copper`) 24, dense gold wire (`forge:wires/dense/gold`) 16 | XENON 8,000 | — |
| `ass.capacitorspark` (463) | `battery_pack_capacitor_spark.json` | 100 | 100,000 | cast CMB plate (`forge:plates/cast_cmbsteel`) 12, `powder_spark_mix` 32, `pellet_charged` 32, `circuit_chip_quantum` 16 | PERFLUOROMETHYL_COLD 8,000 | PERFLUOROMETHYL 8,000 |
| `ass.mikedeut` (719) | `mike_deut.json` | 600 | 100 | `plate_weaponsteel` 16, titanium plate (`forge:plates/titanium`) 16 | DEUTERIUM 10,000 | — |
| `ass.warheadthermonuke` (815) | `warhead_mirv.json` | 600 | 100 | cast titanium plate 12, cast lead plate 6, `billet_pu239` 8, `ball_tatb` 12, `circuit_controller_advanced` 2 | DEUTERIUM 4,000 | — |
| `chem.shellchlorine` (940) | `ammo_arty_chlorine.json` | 100 | 1,000 | `ammo_arty` 1, any plastic ingot (`ingot_polymer`/`ingot_bakelite`) 1 | CHLORINE 4,000 | — |
| `ass.shellphosgene` (943) | `ammo_arty_phosgene.json` | 100 | 1,000 | `ammo_arty` 1, any plastic ingot 1 | PHOSGENE 4,000 | — |
| `ass.shellmustard` (946) | `ammo_arty_mustard_gas.json` | 100 | 1,000 | `ammo_arty` 1, any plastic ingot 1 | MUSTARDGAS 4,000 | — |
| `ass.package<Type>` loop (1137) | `fluid_pack_full_<fluid>.json` x138 | 40 | 100 | `fluid_pack_empty` 1 | `<Type>` 32,000 | — (output `fluid_pack_full` carrying `<Type>` in its `Fluid` NBT) |
| `ass.unpackage<Type>` loop (1139) | `fluid_pack_unpackage_<fluid>.json` x138 | 40 | 100 | `fluid_pack_full` 1 (must carry `<Type>`, see matching rule above) | — | `<Type>` 32,000 (output `fluid_pack_empty`) |

The template loop follows the original exactly over the port fluid registry: every one of the
157 port fluids except `NONE` (loop starts at index 1) and the 18 fluids carrying
`FT_NoContainer` (`SPENTSTEAM`, `SMOKE`, `SMOKE_LEADED`, `SMOKE_POISON`, `WASTEFLUID`,
`WASTEGAS`, `PLASMA_DT/HD/HT/XM/BF/DH3`, `CHLOROCALCITE_SOLUTION/MIX/CLEANED`,
`POTASSIUM_CHLORIDE`, `CALCIUM_CHLORIDE`, `CALCIUM_SOLUTION`) — 138 fluids, hence
138 + 138 = 276 template recipes. The packaged output encodes the fluid with the port's own
`FluidContainerItem` NBT id.

Also changed: `pwr_heatex.json` gained `fluid_input_ex` PERFLUOROMETHYL 4,000 (see above);
its normal inputs/duration/power are unchanged.

### Still skipped (assembly), with reasons

The six remaining fluid rows from `assembly3` are **not** skipped for fluids any more; they
stay absent because their outputs/inputs are `item_expensive` items, which the port does not
register at all (no `item_expensive` item, lang key or registration anywhere in the port tree):

- `ass.excircuit` (95) — output `item_expensive` CIRCUIT; fluid SULFURIC_ACID 1,000 now expressible.
- `ass.exleadplating` (98) — output `item_expensive` LEAD_PLATING (+ inputs STEEL_PLATING, cast lead plate, bolts); fluid LUBRICANT 1,000.
- `ass.exferroplating` (101) — output `item_expensive` FERRO_PLATING; fluid UNSATURATEDS 1,000.
- `ass.excomputer` (104) — output `item_expensive` COMPUTER; fluid PERFLUOROMETHYL 2,000.
- `ass.bronzetubes` (107) — output `item_expensive` BRONZE_TUBES; fluid PERFLUOROMETHYL_COLD 4,000 in / PERFLUOROMETHYL 4,000 out.
- `ass.explastic` (111) — output `item_expensive` PLASTIC; fluid SOLVENT 1,000.

(`ass.exsteelplating`, `ass.exheavyframe`, `ass.exgold` were already skipped for the same
missing item and are unchanged.) Every other `assembly3` skip reason is untouched: no other
skipped recipe became unblocked by fluid fields alone, and `ass.package*`/`unpackage*` are
now ported (above) rather than blocked.

## Precision-assembler recipes added

| Original (`PrecAssRecipes`) | Duration | Power | Pool | Inputs (positional) | Fluid in | Chance / reclaim (recycle fluid out) |
|---|---:|---:|---|---|---|---|
| `precass.chip_bismoid` | 200 | 1,000 | `528.chip_bismoid` | silicon 4, polymer plate 8, bismoid nugget (`nugget_bismuth`/`nugget_arsenic`) 2, fine gold wire 4 | PERFLUOROMETHYL 500 | 75 / 75 (375) |
| `precass.chip_quantum` | 300 | 20,000 | `528.chip_quantum` | silicon 8, dense BSCCO wire 2, hard plastic ingot (`ingot_pc`/`ingot_pvc`) 4, `pellet_charged` 4, fine gold wire 8 | HELIUM4 250 | 90 / 75 (188) |
| `precass.atomic_clock` | 200 | 2,000 | `528.strontium` | chip 8, plastic ingot 4, fine zirconium wire 8, `powder_strontium` 1 | — | 50 / 75 |
| `precass.controller` | 400 | 15,000 | — | chip 32, capacitor 32, tantalium capacitor 16, controller chassis 1, `upgrade_speed_1` 1, fine lead wire 16 | PERFLUOROMETHYL 1,000 | 75 / 90 (900) |
| `precass.controller_advanced` | 600 | 25,000 | — | chip bismoid 16, tantalium capacitor 48, atomic clock 1, controller chassis 1, `upgrade_speed_3` 1, fine lead wire 24 | PERFLUOROMETHYL 4,000 | 50 / 75 (3,000) |
| `precass.controller_quantum` | 600 | 250,000 | — | chip quantum 16, chip bismoid 48, atomic clock 8, controller advanced 2, `upgrade_overdrive_1` 1, fine lead wire 32 | PERFLUOROMETHYL_COLD 6,000 | 75 / 75 (4,500) |
| `precass.upgrade_speed_iii` | 400 | 25,000 | — | chip 16, tantalium capacitor 16, `upgrade_speed_2` 1, rubber ingot 4 | SOLVENT 500 | 25 / 75 (375) |
| `precass.upgrade_effect_iii` | 400 | 25,000 | — | chip 16, tantalium capacitor 16, `upgrade_effect_2` 1, rubber ingot 4 | SOLVENT 500 | 25 / 75 (375) |
| `precass.upgrade_power_iii` | 400 | 25,000 | — | chip 16, tantalium capacitor 16, `upgrade_power_2` 1, rubber ingot 4 | SOLVENT 500 | 25 / 75 (375) |
| `precass.upgrade_ab_iii` | 400 | 25,000 | — | chip 16, tantalium capacitor 16, `upgrade_afterburn_2` 1, rubber ingot 4 | SOLVENT 500 | 25 / 75 (375) |

Each pair also registers its `.recycle` recipe (broken output in, reclaimed items plus the
reclaimed fluid share out), as in the original `registerPair`.
`precass.atomic_clock` is not a fluid row; it is included because its only blocker at the
orbusprecass slice, fine zirconium wire, now exists (exotic slice), verified against the
original values above.

### Still skipped (precision assembler), with reasons

Kept in `PrecAssRecipes.SKIPPED` (10 names):

- `precass.crystalcircuit`, `precass.singularity` — output/input `orbital_assembly`,
  `singularity` (PROTO), welded tcalloy/cdalloy inputs and BSCCO dense wire for the
  non-expensive branch are partly present now, but the outputs themselves are not registered.
- `precass.upgrade_fortune_ii`, `precass.upgrade_fortune_iii` — `upgrade_fortune_1/2/3`
  items are not registered (the SOLVENT fluid side is now expressible).
- `precass.blueprints`, `precass.beigeprints` — output `blueprint_folder` (meta 0/1) absent.
- `precass.rpahelmet/rpaplate/rpalegs/rpaboots` — `plateCastSaturnite`/`mechanismSaturnite`
  are never registered by the original ore-dict either, and `parts_legendary` is absent.

## Test count updates (exact-number assertions only)

Assembly totals: `AssemblyRecipes.all` 240 -> **523** (+283),
`available(POOL_PLATES)` 237 -> **520** (+283; the 3 `alt..circuit` recipes stay excluded),
`plate_copper` menu index 171 -> **453**, first available recipe
`ammo_himars_single` -> `ammo_arty_chlorine`, second `ammo_himars_standard` ->
`ammo_arty_mustard_gas` (both sort ahead of the HIMARS pods).

Updated files (assertions only, plus the spark probe):

- `AssemblyGameTests` — 240->523, 237->520, index 171->453 (twice), first/second cycled recipe.
- `AssemblyDataGameTests` — 240->523 (twice), 237->520.
- `PipesGameTests.assemblyRecipesUnblocked` — 240->523, 237->520.
- `PartsAutoGameTests.assemblyRecipesUnblocked` — 240->523, 237->520.
- `ExoticGameTests.assemblyCapacitorFusionWatzRecipesMatchOriginal` — the
  `battery_pack_capacitor_spark == null` probe is replaced by exact loaded-value assertions.
- `BattPackGameTests.assemblyCapacitorAndTeleporterRecipesKeepOriginalValues` — same probe
  replaced by exact loaded-value assertions (counts, inputs, both fluids, output).

Chem-plant (67/15) and anvil (112) assertions are unchanged.

## New tests (`AssemblyFluidGameTests`, batch `asmfluid1`, 7 tests)

1. `serializerRoundTripCarriesFluids` — JSON and network round-trips of all three fluid
   fields; fluid-less constructor defaults.
2. `namedFluidRecipesCarryOriginalValues` — every named recipe above with exact
   duration/power/inputs/fluids/outputs, plus `pwr_heatex` expensive-alt field.
3. `packageTemplatesCoverEveryContainerFluid` — all 138 fluids round-trip through both
   templates with exact values; no-container fluids absent; wrong-fluid packs rejected.
4. `machinePackagesFluidOncePerOperation` — real assembly machine: tank conform/resize to
   64,000, 31,999 mB blocks without draining, 32,000 mB consumed once at completion.
5. `machineUnpackagesFluidAndRejectsWrongPack` — real machine: wrong-fluid pack cannot be
   inserted; completion yields the empty pack and 32,000 mB in the output tank.
6. `saveLoadKeepsTanksAndCountsStayExact` — 523/520 counts, no `item_expensive` output
   recipe loaded, `machine_rtg` still absent, tank NBT (`i`/`o`) round-trip.
7. `precisionAssemblerFluidRecipesAndMachineRun` — exact precass fluid values, chances and
   recycle fluid shares; fortune/orbital recipes still skipped and absent; a full
   `chip_bismoid` cycle in the real precision assembler consumes 500 mB perfluoromethyl.

## Deviations

- Pressure is not a serializer field for `hbm:assembly`: every original assembly fluid stack
  is constructed with pressure 0 and the tanks conform to pressure 0 (the assembly-factory
  precedent). The chemical-plant serializer's optional `pressure` field was not copied.
- `fluid_input_ex` is recorded but inert (no expensive-mode config in the port; original
  default has it inert too). `inputItemsEx` remains dropped everywhere, as before.
- 528 blueprint pools on the ported assembly recipes (`ass.warheadthermonuke`) are dropped,
  following the existing assembly precedent (the recipes were only registered under
  `enable528` in the original).
- Unpackage input packs are discriminated by the container-fluid matching rule described
  above, because 1.20.1 `Ingredient` cannot test NBT; package outputs carry the fluid in the
  port's `Fluid` NBT (the port's fluid ids, not the original meta ids).
- Tank gauges are colour fills over the original windows (no fluid texture atlas in the
  port), like the precision-assembler screen; the gauge width uses the 4,000 mB base
  capacity, as in the precass screen, even when a tank has been resized larger.
- Precision-assembler expensive-mode chance/reclaim alternates use the original
  non-expensive values (no config in the port), matching the existing precass recipes.
- Client rendering/sound of the assembly machine was not exercised (dedicated-server
  GameTests only), as in previous slices.

## Verification

Command (in `port-1.20.1`, after deleting `run/world`):
`.\gradlew.bat build runGameTestServer --console=plain`

- Run 1: `2174 GAME TESTS COMPLETE`, 1 failure — the known unrelated flake
  `landminetriggersonlywhenprimed` (listed in the task). The `asmfluid1` batch (7 tests)
  passed in that run.
- Run 2 (final, saved as `TEST_OUTPUT.txt`): `All 2174 required tests passed :)`,
  `BUILD SUCCESSFUL`. 2174 = 2167 pre-existing + 7 new `asmfluid1` tests.
- No commits made. No edits to `HbmPort.java`, existing lang JSONs, `MaterialGameTests.java`,
  originals, or unrelated tests. Temporary generation scripts and run logs were deleted.
