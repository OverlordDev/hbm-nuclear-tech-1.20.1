# Niobium, tantalum, bismuth and gold plate — port notes

Slice root: `port-1.20.1` (Forge 47.4.29 / MC 1.20.1, Java 17).

## What was ported

Original sources read:

- `com/hbm/items/ModItems.java` — `ingot_niobium`, `nugget_niobium`, `powder_niobium`,
  `ingot_tantalium`, `nugget_tantalium`, `powder_tantalium`, `ingot_bismuth`, `nugget_bismuth`,
  `powder_bismuth`, `billet_bismuth`, `plate_bismuth`, `plate_gold`, `powder_gold`.
- `com/hbm/blocks/ModBlocks.java` — `block_niobium`, `block_tantalium`, `block_bismuth`.
- `com/hbm/crafting/MineralRecipes.java` — `addMineralSet` and `addBillet` semantics.
- `com/hbm/inventory/OreDictManager.java` — `NB`, `TA`, `BI` and `GOLD.plate(...).dust(...)`.
- `com/hbm/main/CraftingManager.java` and `AssemblyMachineRecipes.java` — gold plate sources.
- `assets/hbm/lang/*.lang` (10 locales).

### Items (plain `Item`, default stack size 64)

| Item | Original class | Notes |
| --- | --- | --- |
| `ingot_niobium`, `nugget_niobium` | `Item` | |
| `powder_niobium` | `ItemCustomLore`, epic | rarity/lore not ported (see deviations) |
| `ingot_tantalium`, `nugget_tantalium` | `ItemCustomLore` | |
| `powder_tantalium` | `ItemCustomLore` | |
| `ingot_bismuth` | `ItemCustomLore` | |
| `nugget_bismuth` | `Item` | |
| `powder_bismuth` | `Item` | |
| `billet_bismuth` | `Item` | |
| `plate_bismuth` | `ItemCustomLore` | |
| `plate_gold` | `Item` | |
| `powder_gold` | `Item` | |

Textures copied unchanged from `src/main/resources/assets/hbm/textures/items/`. All 13 item
models are `minecraft:item/generated` with `hbm:item/<name>`.

### Blocks

| Block | Hardness | Resistance | Sound | Light |
| --- | --- | --- | --- | --- |
| `block_niobium` | 5.0 | 50.0 | metal | 0 |
| `block_tantalium` | 5.0 | 50.0 | metal | 0 |
| `block_bismuth` | 5.0 | 90.0 | metal | 0 |

All are `Material.iron` equivalents: `requiresCorrectToolForDrops()`, `mineable/pickaxe` and
`beacon_base_blocks` (the original used `BlockBeaconable`). Textures copied from
`textures/blocks/`. Each has blockstate, block model, block-item model and a
`survives_explosion` loot table. No worldgen, ores or block entities.

### Recipes (exactly `MineralRecipes`)

For each of niobium, tantalum and bismuth (`addMineralSet(nugget, ingot, block)`):

- `block_<m>`: 3×3 ingots → 1 block
- `ingot_<m>_from_block_<m>`: 1 block → 9 ingots
- `ingot_<m>_from_nuggets`: 3×3 nuggets → 1 ingot
- `nugget_<m>_from_ingot`: 1 ingot → 9 nuggets

Bismuth only (`addBillet(billet_bismuth, ingot_bismuth, nugget_bismuth)`):

- `billet_bismuth_from_nuggets`: 3×2 nuggets → 1 billet
- `nugget_bismuth_from_billet`: 1 billet → 6 nuggets
- `billet_bismuth_from_ingots`: 2 ingots → 3 billets
- `ingot_bismuth_from_billets`: 3 billets → 2 ingots

No plate/billet/ore recipes exist for niobium or tantalum because the original has no such
items or textures.

### Tags

- `forge:ingots/{niobium,tantalum,bismuth}`
- `forge:nuggets/{niobium,tantalum,bismuth}`
- `forge:dusts/{niobium,tantalum,bismuth}`
- `forge:storage_blocks/{niobium,tantalum,bismuth}` (item and block tags)
- `forge:plates/gold` (`plate_gold`), `forge:dusts/gold` (`powder_gold`)
- `minecraft:mineable/pickaxe` and `minecraft:beacon_base_blocks` gained the three blocks

Original OreDict names were `Niobium`, `Tantalum` and `Bismuth`, hence the lower-case tag
paths; this matches the existing port convention (`aluminum` for `Aluminum`, etc.).

### Language

`merge/materials2/lang_<code>.json` for `de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br,
ru_ru, uk_ua, zh_cn`. Display keys are translated to the port format:

- `item.hbm.<name>` from `item.<name>.name`
- `block.hbm.<name>` from `tile.<name>.name`

Values are the original locale values; a missing locale value falls back to `en_US`. The
optional `ItemCustomLore` tooltip keys (`item.hbm.ingot_tantalium.desc`, `.desc.P11`,
`item.hbm.powder_tantalium.desc`, `.desc.P11`, `item.hbm.plate_bismuth.desc`) are carried
over where the original locale has them, but are inert until `ItemCustomLore` is ported.

## Registration

`com.hbm.port.material.ExtraMaterialsRegistration` owns the deferred registers and exposes
`item(String)`, `block(String)` and the idempotent `register(IEventBus)` entry point.
`HbmPort.java` was deliberately not edited. Because of that, the class is annotated
`@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Bus.MOD)`; Forge's automatic subscriber
injection loads the class while the mod container is built, and its static initializer binds
the registers before registry events. Adding `ExtraMaterialsRegistration.register(modBus)` to
`HbmPort` later is safe because of the `registered` guard.

## Deviations / documented gaps

1. **Gold plate has no crafting-table recipe in the default 1.7.10 config.** The 2×2
   `4 plate_gold from 1 gold ingot` recipe lives inside `if(GeneralConfig.enableLBSM &&
   enableLBSMSimpleCrafting)`; `enableLBSM` defaults to `false`. Its default sources are the
   metal press (PLATE stamp + gold ingot) and the assembly machine (`ass.plategold`: 60 ticks,
   100 HE, 1 gold ingot → 1 plate). Neither route is part of the `MineralRecipes` slice, and
   the assembly route is explicitly asserted absent by the existing
   `AssemblyDataGameTests.documentedSkippedRecipesAreAbsent`. `plate_gold` is therefore
   supplied as an item only, and a game test records that no crafting-table recipe produces
   it. `powder_gold` has no recipe in this slice either (original: macerator/centrifuge).
2. **No niobium/tantalum plate, billet or ore, and no bismuth ore.** The original has no such
   items and the original tree has no textures for them (`plate_niobium`, `billet_niobium`,
   `ore_niobium`, etc. are absent). A game test verifies these ids stay unregistered and have
   no recipes.
3. **No `plate_bismuth` production recipe.** The original `ass.platebismuth` assembly recipe
   (2 bismuth nuggets + 2 U238 billets + 1 niobium dust → 1 plate, 200 ticks) is an assembly
   recipe, not a `MineralRecipes` entry, and assembly recipe changes are outside this slice;
   the item is provided for the downstream recipes that consume it.
4. **Item rarity/lore are not ported.** 1.7.10 used `ItemCustomLore` for tantalum
   ingot/nugget/powder, bismuth ingot, `plate_bismuth` and `powder_niobium` (epic). As with the
   already-ported cobalt/powder materials, this slice registers plain `Item`s; only the lang
   tooltip keys are preserved.
5. **Tool-tier tags.** `Material.iron` is represented the way the rest of the port represents
   it: `requiresCorrectToolForDrops()` plus `mineable/pickaxe`; no `forge:needs_*_tool` tag was
   added, consistent with `block_cobalt` and the nuclear metal blocks.

## Verification

Command (from `port-1.20.1`, after deleting `run/world`):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `263 GAME TESTS COMPLETE` — `All 263 required tests passed :)` — `BUILD SUCCESSFUL`.
That is the 259 pre-existing tests plus the 4 new tests in
`com.hbm.port.material.ExtraMaterialsGameTests`:

- `extraMaterialsAreRegistered`
- `extraMaterialForgeTagsResolve`
- `extraMaterialConversionRecipes`
- `documentedMissingMaterialsStayAbsent`

The exact tail is in `merge/materials2/TEST_OUTPUT.txt`. Nothing was committed.
