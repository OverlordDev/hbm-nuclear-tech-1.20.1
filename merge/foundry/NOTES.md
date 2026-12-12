# Crucible / Foundry port — notes

Slice: `machine_crucible`, `foundry_mold`, `foundry_basin`, `foundry_channel`, `foundry_tank`,
`foundry_outlet`, `foundry_slagtap`, plus the minimal molten-material support (materials, shapes,
scraps, molds, slag block). Target: Minecraft 1.20.1 / Forge 47.4.29, package
`com.hbm.port.machine.foundry`.

No original source, `HbmPort.java`, `MaterialGameTests.java` or existing lang JSON was modified.
Everything is under the worktree; nothing was committed.

## Result

```
.\gradlew.bat build runGameTestServer --console=plain
[22:07:12] [Server thread/INFO] [minecraft/GameTestServer]: ========= 751 GAME TESTS COMPLETE ======================
[22:07:12] [Server thread/INFO] [minecraft/GameTestServer]: All 751 required tests passed :)
BUILD SUCCESSFUL in 1m 48s
```

751 = the existing 740 tests + 11 new foundry tests. The tail is in `merge/foundry/TEST_OUTPUT.txt`;
the full console log is `merge/foundry/TEST_OUTPUT_full.log`.

## New Java files (`port-1.20.1/src/main/java/com/hbm/port/machine/foundry/`)

| Area | Files |
| --- | --- |
| Molten material model | `MoltenMaterial`, `MoltenShapes`, `MoltenStack`, `MoltenMaterials` |
| Shared foundry API | `FoundryAcceptor`, `FoundryUtil` |
| Crucible | `CrucibleBlock`, `CruciblePartBlock`, `CrucibleItem`, `CrucibleLayout`, `CrucibleEntity`, `CrucibleMenu`, `CrucibleScreen` |
| Casting | `FoundryCastingBlock`, `FoundryCastingEntity`, `FoundryMoldBlock/Entity`, `FoundryBasinBlock/Entity` |
| Transport | `FoundryChannelBlock/Entity`, `FoundryTankBlock/Entity`, `FoundryOutletBlock/Entity`, `FoundrySlagtapBlock/Entity` |
| Support items/blocks | `ItemMold`, `ItemScraps`, `SlagBlock`, `SlagEntity` |
| Recipes/GUI/registration | `CrucibleRecipe`, `CrucibleRecipes`, `FoundryRegistration`, `FoundryClient`, `FoundryGameTests` |

Resources added (all new files): blockstates, block/item models, original textures
(`foundry_*`, `block_slag`, `slag`, `lava_gray` is not used), `gui_crucible.png`, 7 block loot
tables, 6 foundry crafting recipes, 4 alloy ingot tags, and the slice-local pickaxe tag fragment
`data/hbm/tags/blocks/foundry_mineable.json`.

## Crucible recipes

The original list contains 13 recipes plus 3 GT6-only variants. `n = NUGGET.q(1) = 8`,
`i = INGOT.q(1) = 72`. All amounts below are quanta (72 = one ingot, 648 = one block).

Ported 6 / skipped 7 (plus 3 GT6-only not applicable):

| Recipe | Freq | Input | Output | Status |
| --- | --- | --- | --- | --- |
| `crucible.steel` | 20 | iron 16, carbon 24, flux 8 | steel 16 | ported |
| `crucible.redcopper` | 2 | copper 8, redstone 8 | mingrade 16 | ported |
| `crucible.hss` | 9 | steel 40, tungsten 24, cobalt 8 | dura steel 72 | ported |
| `crucible.ferro` | 3 | steel 16, U-238 8 | ferrouranium 24 | ported |
| `crucible.tcalloy` | 9 | steel 64, technetium 8 | Tc-alloy 72 | ported |
| `crucible.bbronze` | 9 | copper 64, bismuth 8, flux 24 | bismuth bronze 72, slag 24 | ported |
| `crucible.hematite` | 6 | hematite 144, flux 16 | iron 72, slag 24 | skipped: no hematite ingot / `stone_resource` block |
| `crucible.malachite` | 6 | malachite 144, flux 16 | copper 72, slag 24 | skipped: no malachite ingot / `stone_resource` block |
| `crucible.cdalloy` | 9 | steel 64, cadmium 8 | Cd-alloy 72 | skipped: no cadmium item |
| `crucible.abronze` | 9 | copper 64, arsenic 8, flux 24 | arsenic bronze 72, slag 24 | skipped: no arsenic item |
| `crucible.cmb` | 3 | magtung 48, mud 24 | combine steel 72 | skipped: no magnetized tungsten or Watz mud item |
| `crucible.magtung` | 3 | tungsten 72, schrabidium 8 | magtung 72 | skipped: no schrabidium item |
| `crucible.bscco` | 3 | bismuth 16, strontium 16, calcium 16, copper 24 | BSCCO 72 | skipped: no strontium/calcium items |
| `crucible.steelWrought` / `steelPig` / `steelMeteoric` | 20 | GT6 metals | steel 16 | not applicable (GT6-only in the original) |

The recipe fields (`frequency`, icon, input/output order and amounts) are copied verbatim; the
skipped list and reasons are also in `CrucibleRecipes.SKIPPED` / `GT6_ONLY`.

Smelting item→material mapping is the original `MatDistribution` behaviour expressed with 1.20.1
tags: `forge:ingots|nuggets|billets|dusts|plates|gems|shells|storage_blocks|wires/fine|wires/dense`
plus the fixed entries coal (72 coal → 36 carbon), charcoal (24 carbon), `powder_flux` (72 flux),
and `ingot_slag` (72 slag). Material ids, colours and conversions are the original `Mats` values.

## Crafting recipes

Ported from `CraftingManager` (all ingredients exist):

* `foundry_mold`: `B B` / `BSB` (firebrick, smooth stone slab)
* `foundry_basin`: `B B` / `B B` / `BSB`
* `foundry_channel` x4: `B B` / ` S `
* `foundry_tank`: `B B` / `I I` / `BSB` (I = steel ingot)
* `foundry_outlet`: shapeless channel + steel plate
* `foundry_slagtap`: shapeless channel + stone bricks
* Crucible: creative-only. The original has no crafting recipe; it is a tier-2 anvil construction
  recipe, and that anvil entry is not part of this slice.
* Molds and scraps: creative-only. The original molds come from anvil `mold_base` recipes; those
  are not ported here. `mold_base` itself is therefore also absent.

## Machine values (all original)

Crucible (`TileEntityCrucible`):

* Footprint 3 x 3 x 2, core at the centre of the bottom layer (`getDimensions {1,0,1,1,1,1}`).
* Heat capacity 100,000 TU; heat diffusion 0.25 from the block below (`IHeatSource`); passive loss
  `max(heat / 1000, 1)` per tick.
* Process time 20,000 TU; per-tick progress `(heat - maxHeat/2) * 0.05`, paid from stored heat.
* Recipe buffer 10,368 quanta, waste buffer 10,368 quanta (`BLOCK.q(16)`).
* Input slots 1..9, stack limit 1; slot 0 is unused, exactly like the original 10-slot inventory.
* Pour quantum 24 (`NUGGET.q(3)`), pour range 6, from 1.875 blocks in front of the core.
* Lava damage 5 + 5 s fire to entities above the molten level; dropped smeltable items are
  collected every 5 ticks.

Foundry:

* Channel: 144 quanta (`INGOT.q(2)`), 5-tick flow, four horizontal directions, last-flow priority,
  1:4 amount swap / equalisation.
* Tank: 2,592 quanta (`BLOCK.q(4)`), 5–10 tick update, pushes down first, then sideways, then
  equalises with neighbouring tanks.
* Outlet: capacity 0, four-block downward pour, material filter + inverted filter, redstone invert.
* Slagtap: 15-block downward pour into slag blocks.
* Slag block: 10,368 quanta, flows down first, spreads sideways at 1/5 capacity.
* Casting: capacity = installed mold cost; `cooloff` 100 on the first full tick, 200 while idle and
  after a cast; output into slot 1; only slot 1 is extractable.
* Mold costs: nugget 8, billet 48, ingot 72, plate 72, wire 72 (8 wires), cast plate 216,
  dense wire 72, shell 288, pipe 216; large: 9 ingots 648, 9 plates 648, 3 cast plates 648,
  9 dense wires 648, block 648.

## Deviations / documented omissions

1. **Registration wiring.** The slice cannot edit `HbmPort.java`, so `FoundryRegistration` exposes
   the requested `register(IEventBus)` and additionally has a slice-local
   `@Mod.EventBusSubscriber` (`FoundryRegistration.AutoWire`) that feeds the same guarded
   `RegisterEvent`/creative handlers. This is also why blocks/items are registered directly in
   `RegisterEvent` rather than through `DeferredRegister`. The merge can add
   `FoundryRegistration.register(modBus);` to `HbmPort`; the guards make that idempotent.
2. **Crucible model/rendering.** Static firebrick cube models for the core and parts, no TESR, no
   open-basin geometry, no molten liquid surface, no foundry particles/smoke, no sounds. The GUI
   texture is the original `gui_crucible.png`.
3. **Crucible GUI.** The original recipe-selector screen is replaced by a click-to-cycle recipe
   button at the original icon position. The two vertical tanks are drawn as a single dominant
   colour per buffer (the original split the bar per material). Tooltip amounts use the original
   quanta formatting logic but English unit words instead of `matshape.*` keys.
4. **Pollution/config/copy-tool.** Soot pollution, the config-file hooks (`IConfigurableMachine`),
   `IControlReceiver`, `IMetalCopiable`, NEI handlers and the copy tool are not ported.
5. **Foundry network.** The original `UniNodespace`/`FoundryNetwork` is replaced by a bounded
   flood fill over adjacent channels, preserving the "one material per network" pour rule.
6. **Connection-aware rendering.** Channels/tanks/outlets/slagtaps use static cubes with the
   original top/side/bottom textures; the original connection geometry, inner-liquid renderer and
   outlet lock/filter icons are not drawn.
7. **Slag colour.** The original per-material RGB-mutated slag texture is replaced by the base
   `block_slag` texture; the material is still stored and dropped as scraps.
8. **Molds.** Only the 14 shape molds whose output tags exist are ported. The multi-output molds
   (blade, blades, stamp, casings, gun barrels, receivers, mechanism, stock, grip) are omitted
   because their output item sets are not ported.
9. **New alloy items.** `ingot_dura_steel`, `ingot_ferrouranium`, `ingot_tcalloy` and
   `ingot_bismuth_bronze` are registered by this slice (with original textures, names and
   `forge:ingots/*` tags) so the six ported recipes have their original icons and castable outputs.
   They are registered here rather than in the existing material modules to keep the slice local.
10. **Pickaxe tags.** The entries are in the slice-local `data/hbm/tags/blocks/foundry_mineable.json`
    (merge into `data/minecraft/tags/blocks/mineable/pickaxe.json`). The blocks do not use
    `requiresCorrectToolForDrops()` yet, so they remain harvestable before that merge.
11. **Lang.** Ten UTF-8 fragments are in `merge/foundry/lang_<code>.json` (original translations
    where they exist, en_US fallback otherwise). They must be merged into the existing locale
    JSONs; the slice did not edit them.
12. **Interactions without tools.** There is no screwdriver/hand drill in the port. Shift-right-click
    on an outlet clears its filter (screwdriver substitute); a plain right-click toggles the
    redstone invert; right-click with scraps sets the filter.
13. **Casting NBT** additionally persists `cooloff` (the original did not save it); all other NBT
    keys match the original (`type`, `amount`, `items` with byte `slot`; crucible `recipe`, `rec`,
    `was`, `progress`, `heat`; channel `flow`).
14. **Crucible part item.** The technical `machine_crucible_part` block has no BlockItem and no
    loot table, like the original dummy parts.

## Merge checklist

1. Add `FoundryRegistration.register(modBus);` to the `HbmPort` constructor; optionally delete the
   `AutoWire` nested class (it is harmless and idempotent).
2. Merge `merge/foundry/lang_*.json` into the matching `assets/hbm/lang/*.json`.
3. Append the values from `data/hbm/tags/blocks/foundry_mineable.json` to
   `data/minecraft/tags/blocks/mineable/pickaxe.json` (and add
   `.requiresCorrectToolForDrops()` to the block properties if the original harvest gate is wanted).
4. Decide whether the four alloy ingots should move to an existing material registration; their
   ids and the four `forge:ingots/*` tags are already in place.
5. Optional follow-ups: multi-output molds and their anvil recipes, foundry particles/sounds,
   connection-aware models, per-material slag tint, original recipe-selector screen.
