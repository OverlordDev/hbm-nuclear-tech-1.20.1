# Specialty tools — screwdriver, hand drill, blowtorch, acetylene welding torch, chainsaw

Slice: `com.hbm.port.material.tool.special` in `port-1.20.1`. Worktree: `wt-tools`.
Original source read: `com.hbm.items.tool.ItemTooling`, `ItemCraftingDegradation`, `ItemBlowtorch`,
`ItemChainsaw`, `ItemToolAbilityFueled`, `ItemToolAbility`, `com.hbm.items.ModItems`
(`initializeItem()` / `initializeItem2()`), `com.hbm.crafting.ToolRecipes`, `api.hbm.block.IToolable`,
`com.hbm.tileentity.IRepairable`, `com.hbm.handler.ability.IWeaponAbility.CHAINSAW`,
`com.hbm.main.MainRegistry.tMatChainsaw` and `assets/hbm/lang/*.lang`.

Nothing outside `com.hbm.port.material.tool.special`, the new resources, `merge/tools` and the one
documented merge point in `ToolRegistration.java` was touched. `HbmPort.java`,
`MaterialGameTests.java`, every existing lang JSON and every original 1.7.10 source are untouched.

## Test result

```
[02:17:52] [Server thread/INFO] [minecraft/GameTestServer]: 888 tests are now running!
[02:18:28] [Server thread/INFO] [minecraft/GameTestServer]: ========= 888 GAME TESTS COMPLETE ======================
[02:18:28] [Server thread/INFO] [minecraft/GameTestServer]: All 888 required tests passed :)
BUILD SUCCESSFUL in 1m 39s
```

Command: `.\gradlew.bat build runGameTestServer --console=plain` from `port-1.20.1` with `run/`
deleted first. 888 = the 878 tests present before this slice + the 10 tests in
`SpecialToolGameTests`. The brief mentioned 873 existing tests; the checkout already contained later
merged slices, so the actual baseline is 878. Tail saved in `TEST_OUTPUT.txt`.

The 10 new tests: registration/durability/creative/recipes, screwdriver rotation + wear, hand drill
dismantle + wear, desh tools never wearing, blowtorch repair (6 plates, 250 mB), acetylene repair
(6 plates, 20 + 10 mB), chainsaw tree felling, chainsaw fuel/tier/attributes, chainsaw CHAINSAW
kill drops, NBT/durability round-trip + crafting remainder.

## Tool value table

| id | original construction | item class | durability | fuel / NBT |
|---|---|---|---|---|
| `screwdriver` | `ItemTooling(ToolType.SCREWDRIVER, 100)` | `SpecialToolItem` | 100 | - |
| `screwdriver_desh` | `ItemTooling(ToolType.SCREWDRIVER, 0)` | `SpecialToolItem` | 0 = unbreakable | - |
| `hand_drill` | `ItemTooling(ToolType.HAND_DRILL, 100)` | `SpecialToolItem` | 100 | - |
| `hand_drill_desh` | `ItemTooling(ToolType.HAND_DRILL, 0)` | `SpecialToolItem` | 0 = unbreakable | - |
| `blowtorch` | `ItemBlowtorch`, `Fluids.GAS` | `BlowtorchItem` | none | 4,000 mB gas, 250 mB/use, 50 mB/fill |
| `acetylene_torch` (welding torch) | `ItemBlowtorch`, `Fluids.UNSATURATEDS` + `Fluids.OXYGEN` | `BlowtorchItem` | none | 8,000 + 16,000 mB, 20 + 10 mB/use, 50 mB/fill |
| `chainsaw` | `ItemChainsaw(25, -0.05, tMatChainsaw, AXE, 5000, 1, 250, ...)` | `ChainsawItem` | 1 nominal (fuel is the durability) | 5,000 mB fuel, 1 mB/use, 250 mB/fill |

Chainsaw tier (`MainRegistry.tMatChainsaw`): harvest level 3, uses 1,500, efficiency 50.0,
damage-vs-entity 22 (unused: `ItemToolAbility` emitted its own attack modifier), enchantability 0.
Port attributes: attack damage modifier 25 (the original `ItemToolAbility.damage`, base player 1 on
top), attack speed -3.0 (vanilla axe; 1.7.10 had none), movement -0.05 multiply-total (original
operation 1). Chainsaw abilities exactly as `ModItems`: `SILK 0`, `RECURSION 2`, `CHAINSAW 1`,
`BEHEADER 0`.

Blowtorch/acetylene torch original accepted fluids: `GAS`; `UNSATURATEDS` + `OXYGEN`. Chainsaw
original accepted fuels: `DIESEL, DIESEL_CRACK, KEROSENE, BIOFUEL, GASOLINE, GASOLINE_LEADED,
PETROIL, PETROIL_LEADED, COALGAS, COALGAS_LEADED`; the port only registers `DIESEL` and `KEROSENE`,
so `ChainsawItem.ACCEPTED_FUELS` lists those two (documented deviation below).

## Implemented behaviour

* **Screwdriver / desh screwdriver** — port of `ItemTooling.onItemUse`: dispatch
  `IToolable.onScrew(..., SCREWDRIVER)` through the new `ISpecialToolable`; one durability point per
  successful action, never for the 0-durability desh variant. Because no 1.7.10 `IToolable` block is
  ported yet, it also rotates a block with a horizontal facing clockwise (the original screwdriver's
  machine-rotation action). Crafting remainder adds one damage point, like
  `ItemCraftingDegradation.getContainerItem`.
* **Hand drill / desh hand drill** — same class, `HAND_DRILL` dispatch only; the original hand drill
  had no generic mining behaviour, every action lived in a block's `onScrew` (e.g. MachinePress
  un-multiblocking). The game test uses a scaffolding block that performs exactly that
  `world.setBlockToAir` action.
* **Blowtorch / acetylene torch** — gas gate first (250 mB; 20 + 10 mB), then
  `IToolable.onScrew(..., TORCH)`, then `IRepairable.tryRepairMultiblock` semantics: damaged check,
  material check against the player inventory, consume the materials, repair, and spend the gas only
  after a successful action. New stacks start full; `getEmptyTool()` produces a 0-fill stack.
* **Chainsaw** — fuel-gated axe: no fuel means dig speed 1 and no felling; `mineBlock` and
  `hurtEnemy` convert one durability point into 1 mB (`ItemToolAbilityFueled.setDamage`); the
  ability framework provides `RECURSION 2` tree felling (same oak-log flood fill as the original),
  `SILK`, `BEHEADER` and a port of `IWeaponAbility.CHAINSAW` (small nitra + XP per kill).

## Test-only blocks

`special_tool_test_drillable` and `special_tool_test_repairable` (no item, no loot, no creative
entry) expose the two ported block contracts. The repairable one uses the original fluid tank repair
list: 6 steel plates, one damaged flag. They exist because the 1.7.10 blocks that implemented
`IToolable`/`IRepairable` (MachinePress, MachineFluidTank, MachineRefinery, BlockLanternBehemoth) are
not ported in this checkout; this is the same scaffolding pattern as `FluidTestContent`.

## Recipes

Added 4 shaped recipes under `data/hbm/recipes` where every ingredient exists in the port:

* `screwdriver` — `"  I" / " I " / "S  "`, 2 iron ingots + 1 steel ingot (original `ToolRecipes`).
* `screwdriver_desh` — same pattern, 2 desh ingots + 1 polymer ingot (`ANY_PLASTIC`).
* `hand_drill` — `" D" / "S " / " S"`, 1 dura steel ingot + 2 sticks.
* `hand_drill_desh` — same pattern, 1 desh ingot + 2 polymer ingots (`ANY_PLASTIC`).

Creative-only (no recipe JSON):

* `blowtorch`, `acetylene_torch`, `chainsaw` — the original recipes output
  `ItemBlowtorch.getEmptyTool(...)` / `ItemToolAbilityFueled.getEmptyTool(...)`, i.e. a stack with
  explicit 0-fill NBT. 1.20.1 shaped-recipe results cannot carry item NBT, so a JSON recipe would
  hand out a *full* tank; the originals are omitted rather than changed.
* The original chainsaw recipe also needs `ModBlocks.chain`, `piston_selenium`, `steel shell`,
  `blades_steel` and `canister_empty`; all but the shell/chain/piston are present, but the NBT
  blocker above already excludes it.

`ANY_PLASTIC` is the original ore-dictionary group `POLYMER | BAKELITE`; the port has both
`ingot_polymer` and `ingot_bakelite` but no group tag, so the two desh recipes use
`ingot_polymer`, the group's first member.

## Lang

Fragments in `merge/tools/lang_<code>.json` for all 10 locales. Values are the original
`item.<id>.name` / `weapon.ability.chainsaw` strings; `fr_FR` is missing six originals and uses the
en_US fallback for them. No existing lang JSON was edited.

## Deviations

* `welder` in the brief maps to the original `acetylene_torch` ("Acetylene Welding Torch"); there is
  no separate `welder` item in this 1.7.10 checkout. Both are ported under their original ids.
* The blowtorch/acetylene fill NBT uses the original per-fluid integer keys
  (`Integer.toString(fluid.getID())`). The original's legacy name-key migration branch is omitted
  (only relevant to pre-id HBM saves). 1.7.10 only initialised the fill when the whole tag was
  absent; the port initialises the specific fluid key when it is missing, because 1.20.1 ability
  presets are written into the same tag and would otherwise turn a fresh tool into an empty one.
  `getEmptyTool()` still writes explicit zeroes, so empty tools stay empty.
* `IFillableItem` is not a ported interface yet; `BlowtorchItem`/`ChainsawItem` expose
  `acceptsFluid`, `tryFill`, `getFill`, `setFill` with the original rates so a future fluid-item
  bridge can call them, but nothing calls them automatically today.
* Chainsaw accepted fuels are limited to the ported `DIESEL` and `KEROSENE` (see above).
* The chainsaw's `fuel` key is initialised when it is missing, not only when the whole tag is
  missing: 1.20.1 writes ability presets into the same tag, and the original quirk (a tag without
  `fuel` reads 0) would empty a fresh chainsaw on the first preset cycle. `getEmptyTool()` writes an
  explicit 0 and stays empty.
* Chainsaw `CHAINSAW` ability: the visual `ConfettiUtil.gib` burst and the
  `hbm:weapon.chainsaw` sound are not ported (no confetti renderer, no sound registration for that
  id); the nitra/XP drops are.
* Chainsaw movement modifier is `MULTIPLY_TOTAL -0.05` on `Attributes.MOVEMENT_SPEED`, the 1.20.1
  equivalent of the original operation-1 modifier.
* The chainsaw keeps `maxDamage = 1` (`setMaxDamage(1)` in `ItemToolAbilityFueled`) but
  `canBeDepleted()` is false so a stray vanilla durability path cannot destroy it; fuel is the real
  wear value, as in the original `setDamage` override.
* Machine-side torch repair and the `IRepairable` HUD overlay are not ported; the repair action
  itself (materials consumed, damaged flag cleared, gas spent) is.
* `ToolRegistration.register` gained one import and one
  `SpecialToolRegistration.register(modBus);` call. That is the documented merge point: HbmPort
  already calls `ToolRegistration.register(modBus)`, so HbmPort itself is untouched.

## Merge

`SpecialToolRegistration` exposes only `register(IEventBus modBus)` plus `item`/`block` accessors.
To merge into a clean tree, keep the chained call in `ToolRegistration.register` or add
`com.hbm.port.material.tool.special.SpecialToolRegistration.register(modBus);` to the `HbmPort`
constructor next to the other registrations. Lang fragments are in `merge/tools/lang_<code>.json`
(10 files); item textures, models and recipes are already in place under
`port-1.20.1/src/main/resources`.
