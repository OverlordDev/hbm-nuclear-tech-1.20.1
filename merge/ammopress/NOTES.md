# Ammo press and automatic crafting table (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.machine.ammopress`.

Original sources: `com.hbm.blocks.machine.MachineAmmoPress`, `MachineAutocrafter`;
`com.hbm.tileentity.machine.TileEntityMachineAmmoPress`, `TileEntityMachineAutocrafter`;
`com.hbm.inventory.recipes.AmmoPressRecipes`; `com.hbm.inventory.container.ContainerMachineAmmoPress`,
`ContainerAutocrafter`; `com.hbm.inventory.gui.GUIMachineAmmoPress`, `GUIAutocrafter`;
`com.hbm.module.ModulePatternMatcher`; the two `ModBlocks` registrations and the two
`com.hbm.main.CraftingManager` entries.

## Files

New Java (all under `port-1.20.1/src/main/java/com/hbm/port/machine/ammopress`):

- `AmmoPressBlock.java`, `AmmoPressPartBlock.java`, `AmmoPressPartEntity.java`, `AmmoPressItem.java`,
  `AmmoPressEntity.java`, `AmmoPressMenu.java`, `AmmoPressScreen.java` - the ammo press multiblock,
  block entity, menu and screen.
- `AmmoPressRecipes.java` - the ported recipe table and matcher.
- `AutocrafterBlock.java`, `AutocrafterEntity.java`, `AutocrafterMenu.java`, `AutocrafterScreen.java`,
  `AutocrafterPattern.java` - the automatic crafting table and the pattern-matcher port.
- `AmmoPressRegistration.java` - blocks, items, three block entity types, two menus, creative entries
  and the required `register(IEventBus)` entry point.
- `AmmoPressAutoRegistration.java` - mod-bus subscriber that calls `register` from
  `FMLConstructModEvent`; `HbmPort` is not edited.
- `AmmoPressClientSetup.java` - `MenuScreens` wiring.
- `AmmoPressGameTests.java` - 14 game tests.

New assets and data:

- `assets/hbm/blockstates/{machine_ammo_press,machine_ammo_press_part,machine_autocrafter}.json`.
- `assets/hbm/models/block/{machine_ammo_press,machine_autocrafter}.json`,
  `assets/hbm/models/item/{machine_ammo_press,machine_autocrafter}.json`.
- `assets/hbm/textures/block/machine_autocrafter_{top,side,bottom}.png` and
  `assets/hbm/textures/gui/processing/{gui_ammo_press,gui_autocrafter}.png`, copied from the
  original pack. `block_steel.png` already existed.
- `data/hbm/loot_tables/blocks/{machine_ammo_press,machine_ammo_press_part,machine_autocrafter}.json`.
  Both press blocks drop one `machine_ammo_press`, exactly like the original dummy break.
- `data/hbm/recipes/{machine_ammo_press,machine_autocrafter}.json`.
- `data/hbm/tags/blocks/ammopress_mineable.json` (slice-local pickaxe list) and one reference line
  `#hbm:ammopress_mineable` added to `data/minecraft/tags/blocks/mineable/pickaxe.json`.

Helper scripts: `build_ammopress_assets.py` (texture copy) and `build_ammopress_lang.py` (ten lang
fragments). Full game-test log: `port-1.20.1/ammopress_test_run.log`.

Not edited: `HbmPort.java`, `MaterialGameTests.java`, any existing lang JSON, any original source.

## Exact values transferred

### Ammo press (`MachineAmmoPress` / `TileEntityMachineAmmoPress`)

- Block: material iron, hardness 5, resistance 10, `block_steel` on all faces.
- Footprint: original `getDimensions() = {1, 0, 0, 0, 1, 1}` -> three wide, two tall, one deep;
  the core is the bottom centre and five invisible shells complete the 3 x 2 x 1 volume. Offset 0.
  `MultiblockHandlerXR.rotate` turns the long axis onto Z when the player faces east or west; the
  `along_z` block state keeps that behaviour.
- `super(10)`: slots 0..8 are the selected recipe's 3 x 3 input grid, slot 9 is the output.
- No power and no progress time. Every server tick the selected recipe is produced until the
  ingredients run out or the output blocks; the original called `performRecipe()` recursively, the
  port uses an equivalent loop. `playAnimation = 40` was animation-only and is not stored.
- `selectedRecipe` defaults to -1. `isItemValidForSlot(slot, stack)` is only true for slots 0..8
  when the selected recipe has an ingredient there and the item matches.
- Automation: accessible slots 0..9 from every side; only slot 9 can be extracted.
- NBT: `recipe` (selected index), plus the ten item stacks.
- GUI: 176 x 200 `gui_ammo_press.png`; inputs (116, 18) 3 x 3; output (134, 72); player inventory
  (8, 118) and hotbar (8, 176); recipe list 4 x 3 at (16, 17); page arrows at (7, 17) and (88, 17);
  search field at (10, 75), 66 x 12; selected / unselected icon frames at texture u = 194 / 212.
  Page stride is three recipes, `size = ceil((recipes - 12) / 3)`, exactly the original.
- The client selection is sent through `AbstractContainerMenu.clickMenuButton`; selecting the
  current recipe again clears the selection, exactly like `receiveControl`.
- Slot 9 is a normal output slot (`mayPlace = false`, extractable). Input slots are plain slots,
  because the original container also allowed manual placement of any item there; the recipe rule
  is enforced for automation through `canPlaceItem`.

### Ammo press recipe table

The original `AmmoPressRecipes` has 92 entries. 13 are ported because every ingredient and the
output exist in the port. Slot numbers are 0..8, row-major (0 1 2 / 3 4 5 / 6 7 8).

| # | Output | Count | Inputs |
|---|--------|-------|--------|
| 1 | `ammo_flame_napalm` | 1 | s1 `plate_steel`, s4 `canister_napalm`, s7 `plate_steel` |
| 2 | `ammo_capacitor` | 4 | s1 polymer/bakelite, s4 `billet_silicon` x4, s7 polymer/bakelite |
| 3 | `ammo_capacitor_overcharge` | 4 | s1 polymer/bakelite, s4 `billet_silicon` x6, s7 polymer/bakelite |
| 4 | `ammo_capacitor_ir` | 4 | s1 polymer/bakelite, s4 `ingot_niobium`, s7 polymer/bakelite |
| 5 | `ammo_tau_uranium` | 16 | s1 `plate_lead`, s4 `ingot_u238`, s7 `plate_lead` |
| 6 | `ammo_coil_tungsten` | 4 | s4 `ingot_tungsten` |
| 7 | `ammo_coil_ferrouranium` | 4 | s4 `ingot_ferrouranium` |
| 8 | `ammo_nuke_standard` | 1 | s1 `nugget_pu239`, s4 `assembly_nuke` |
| 9 | `ammo_nuke_demo` | 1 | s1 `nugget_pu239` x2, s4 `assembly_nuke` |
| 10 | `ammo_nuke_high` | 1 | s1 `nugget_pu239` x4, s4 `assembly_nuke` |
| 11 | `ammo_nuke_tots` | 1 | s1 `nugget_pu239` x2, s4 `ball_tatb` x2, s7 `plate_steel` x4 |
| 12 | `ammo_nuke_balefire` | 1 | s1 `egg_balefire_shard`, s4 `assembly_nuke` |
| 13 | `ammo_dgk` | 1 | s1 `ingot_steel` x5, s4 ballistite/cordite x5, s7 `plate_gunmetal` x5 |

Original ore-dictionary groups were expanded to the concrete port items that carry the same Forge
tags: `ANY_PLASTIC.ingot()` -> `ingot_polymer` or `ingot_bakelite`; `ANY_SMOKELESS.dust()` ->
`ballistite` or `cordite`; `ANY_HIGHEXPLOSIVE.ingot()` -> `ball_tnt` or `ball_tatb`. Matching uses
item identity only (the original `matchesRecipe(stack, false)`), and the required count is consumed
with `shrink`, exactly like `decrStackSize`.

Skipped 79 entries:

- 74 recipes need a `ModItems.casing` subtype that the port does not register: `.357` 6, `.44` 6,
  `.22` 4, 9 mm 4, `.45` 5, 5.56 mm 4, 7.62 mm 6, .50 BMG 6, 12 gauge 10, 10 gauge 5, 26 mm flare 1,
  40 mm 5, rockets 11, `NUKE_HIVE` 1.
- 3 need a fluid-dictionary ingredient with no concrete port item: `FLAME_DIESEL` (diesel),
  `FLAME_GAS` (gas), `FLAME_BALEFIRE` (balefire).
- 2 have an output item the guns slices did not port: `CT_HOOK` (`ammo_ct_hook`) and `CT_MORTAR`
  (`ammo_ct_mortar`).

### Automatic crafting table (`MachineAutocrafter` / `TileEntityMachineAutocrafter`)

- Block: material iron, hardness 10, resistance 20; textures `machine_autocrafter_top`,
  `machine_autocrafter_side`, `machine_autocrafter_bottom`.
- `super(21)`: 0..8 template ghost slots, 9 recipe preview, 10..18 recipe grid, 19 output, 20
  battery. Template slots store a one-item copy and cannot be picked up; the preview stores up to
  64 and cannot be picked up or placed into, exactly `SlotPattern`.
- `consumption = 100`; `maxPower = consumption * 100 = 10,000`. One craft per tick while the
  selected recipe matches and the output has room; each craft costs 100 HE.
- Recipe lookup is the vanilla crafting recipe manager: every `RecipeType.CRAFTING` recipe that
  matches the nine template slots is collected, and the preview slot shows the selected result.
  Right-clicking a template slot cycles `exact` -> `wildcard` -> each item tag -> `exact`;
  right-clicking the preview cycles the recipe list.
- Crafting consumes one item from each non-empty recipe slot; the item's crafting remainder is put
  back when the slot becomes empty. This is the original container-item branch.
- Automation: accessible slots 10..19 from every side; the output is always extractable; a recipe
  slot is extractable when its template is empty or the stack no longer matches the template filter.
  `isItemValidForSlot` keeps the original four-item cap and the "other matching slot needs it more"
  rule.
- NBT: `power`, `rec` (selected recipe index), `mode0..8` (pattern modes), plus the 21 item stacks.
- GUI: 176 x 240 `gui_autocrafter.png`; template (44, 22) 3 x 3; preview (116, 40); recipe grid
  (44, 86); output (116, 104); battery (17, 99); player inventory (8, 158) and hotbar (8, 216);
  energy bar (17, 97), 16 x 52. Hovering shows the original right-click hints and mode labels.
- Break drops: slots 10..20 only, exactly the original `breakBlock` range; the template and preview
  are lost.

### Crafting recipes

- `machine_ammo_press`: `"IPI", "C C", "SSS"`; I = `forge:ingots/iron`, P = `minecraft:piston`,
  C = `forge:ingots/copper`, S = `minecraft:stone`. Original `ModBlocks` entry:
  `"IPI", "C C", "SSS"` with iron ingot, piston, copper ingot, stone.
- `machine_autocrafter`: `"SCS", "MWM", "SCS"`; S = `forge:plates/steel`, C =
  `hbm:circuit_vacuum_tube`, M = `hbm:motor`, W = `minecraft:crafting_table`. Original:
  steel plate, vacuum tube, motor, crafting table.

## Deviations

1. `RenderAmmoPress` (the animated OBJ press head and bullet shells) is not ported. The block renders
   as its original `block_steel` cube. The animation state fields were therefore omitted; the
   gameplay timing (instant production) is unchanged.
2. `Library.chargeTEFromItems` is omitted because the port has no `IBatteryItem`; the autocrafter's
   battery slot is inert, as in the other ported machines. Power still arrives through
   `IEnergyReceiver`/`PowerNet`.
3. The ammo press recipe table is a Java table following the existing `PressRecipes` schema. The port
   has no ammo press recipe type or JSON serializer, and the original recipes have no power/time
   fields to serialize; a new JSON schema would have been invented values.
4. `ModulePatternMatcher` used ore-dictionary keys. The port stores the equivalent Forge item tag
   (`forge:ingots/lead`). Exact vs wildcard both compare the item id because 1.7.10 metadata
   variants are separate items in the port; both modes and the original labels/cycle are kept.
5. The original autocrafter `breakBlock` scattered drops with random offsets; the port drops them at
   the block centre with `Block.popResource`. The slot range is unchanged.
6. Special/custom recipes that reject the synthetic 3 x 3 grid without throwing and return an empty
   result are skipped by the recipe list; they could not be automated in the original either.
7. The selected autocrafter recipe index is clamped on load. The original read it blindly and could
   throw when a data pack reduced the recipe list.
8. The NEI handler `AmmoPressHandler` and the original NEI page are not ported (the port has no NEI
   integration). The GUI list, search and recipe selection cover the same information.

## Lang fragments

`merge/ammopress/lang_<code>.json` (also copied to `port-1.20.1/merge/ammopress`) contains the same
eight keys for all ten port locales:

- `block.hbm.machine_ammo_press`, `block.hbm.machine_autocrafter`
- `container.hbm.ammo_press`, `container.hbm.autocrafter`
- `tile.machine_ammo_press.name`, `tile.machine_autocrafter.name`
- `container.machineAmmoPress`, `container.autocrafter`

Values are the original `en_US.lang` / `de_DE.lang` / `ja_JP.lang` / `pt_BR.lang` / `ru_RU.lang` /
`uk_UA.lang` / `zh_CN.lang` entries. `fr_FR` has no original entry and uses en_US. `it_IT` and `pl_PL`
have only the autocrafter entry, so the ammo press keys fall back to en_US and the autocrafter keeps
its original translated value. No value was invented.

## Verification

Command, from `port-1.20.1`, after deleting `run/world`:

    .\gradlew.bat build runGameTestServer --console=plain

Result: `All 1191 required tests passed :)` and `BUILD SUCCESSFUL in 5m 9s`. The 1191 tests are
1177 pre-existing tests plus the 14 `AmmoPressGameTests` of this slice. The full tail is in
`merge/ammopress/TEST_OUTPUT.txt`; the complete log is `port-1.20.1/ammopress_test_run.log`.

Two intermediate runs of the same code hit the pre-existing random explosives tests
(`fusevaluesandtriggersmatchoriginal` and once `blastradiiandblockdestruction`); rerunning produced
the green run above. Neither test is touched by this slice and both consume vanilla explosion RNG.
