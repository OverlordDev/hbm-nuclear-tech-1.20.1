# Fractioning Tower port (`machine_fraction_tower`)

Source: `src/main/java/com/hbm/blocks/machine/MachineFractionTower.java`,
`FractionSpacer.java`, `TileEntityMachineFractionTower.java`,
`inventory/recipes/FractionRecipes.java`, `inventory/fluid/Fluids.java`.
Target package: `com.hbm.port.machine.oil` in `port-1.20.1`.

## Files

Java (all under `port-1.20.1/src/main/java/com/hbm/port/`):

- `api/fluid/HbmFluids.java` (edited): appended `BITUMEN` (id 18) and `SMEAR` (id 19).
- `machine/oil/FractionLayout.java`: dimensions, volume, core/anchor offset, four ports,
  placement check.
- `machine/oil/FractionTowerBlock.java`: core block, placement, shells, identifier interaction,
  dismantling.
- `machine/oil/FractionTowerPartBlock.java`: invisible shell, part offsets and port flag.
- `machine/oil/FractionTowerPartEntity.java`: `IFluidProxy` to the core.
- `machine/oil/FractionTowerEntity.java`: three tanks, linked-tower transfer, recipe processing,
  NBT, isLoaded cleanup.
- `machine/oil/FractionRecipe.java`: `hbm:fraction` recipe + serializer + network code.
- `machine/oil/FractionRecipes.java`: recipe lookup helper.
- `machine/oil/FractionRegistration.java`: blocks, item, block entities, recipe type/serializer.
- `machine/oil/FractionModEvents.java`: `FMLConstructModEvent` bridge so `HbmPort` stays
  untouched (same pattern the heat boiler used before its integration).
- `machine/oil/FractionGameTests.java`: twelve game tests.
- `machine/mixer/MixerGameTests.java` (edited): the "unported fluid" guard no longer lists
  `BITUMEN`, because this slice legitimately adds it. See "Cross-slice" below.

Resources:

- `assets/hbm/blockstates/machine_fraction_tower.json` (four facing variants, one cube model)
- `assets/hbm/blockstates/machine_fraction_tower_part.json` (air)
- `assets/hbm/models/block/machine_fraction_tower.json` (`cube_all`, `hbm:block/block_steel`)
- `assets/hbm/models/item/machine_fraction_tower.json`
- `data/hbm/loot_tables/blocks/machine_fraction_tower.json`
- `data/hbm/recipes/fraction/heavyoil.json`
- `data/minecraft/tags/blocks/mineable/pickaxe.json` (both blocks appended)

Lang fragments: `merge/fraction/lang_<code>.json` for the ten locales
`de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru, uk_ua, zh_cn`
(block/tile/container + `hbmfluid.bitumen` + `hbmfluid.smear`; `fr_fr` has no original block
name, so the en_US value is used).

## Fluids

Original constructor lines (`Fluids.init`):

```
BITUMEN = new FluidType("BITUMEN", 0x1f2426, 2, 0, 0, NONE).addContainers(new CD_Canister(0x5A5877)).addTraits(LIQUID, VISCOUS, P_OIL);
SMEAR   = new FluidType("SMEAR",   0x190f01, 2, 1, 0, NONE).addContainers(new CD_Canister(0x624F3B)).addTraits(new FT_Flammable(50_000), LIQUID, VISCOUS, P_OIL);
```

Ported as ids 18/19 (after `FRACKSOL` 17), room temperature (20), traits exactly as above.
`P_OIL` is the shared `FT_Polluting` instance (`SOOT 0.004/s`, `POISON 0.00005/s`). BITUMEN has no
flammable/combustible trait; SMEAR has the constructor's `FT_Flammable(50_000)`.

The original later `registerCalculatedFuel` pass would overwrite SMEAR to 82,500 flammable /
103,000 combustible. That pass also overwrites HEAVYOIL's ported constructor values, and the port
already follows the constructor values for HEAVYOIL; the same convention is used here. The
canister colours (`0x5A5877`, `0x624F3B`) are not modelled because the port generates its own
generic tank/barrel container variants from `HbmFluids.all()`.

## Block and multiblock

- `getDimensions()` `{2, 0, 1, 1, 1, 1}`, `getOffset()` 1, large 3 x 3 x 3 volume with the core on
  the bottom layer and one block in front of the clicked anchor. 26 invisible shells.
- `MachineFractionTower.getAllPorts` / `TilePortShapes.flare`: four edge-centre cells of the bottom
  layer, directions north/east/south/west. The block rotation leaves the cell set unchanged, so
  the four proxy cells are facing-independent; the core state still stores `FACING` to reproduce
  the anchor-to-core move deterministically.
- Only the four port cells get a block entity (`FractionTowerPartEntity`), mirroring
  `makeExtra` → `TileEntityProxyCombo(false, false, true).fluid()`. The other 22 shells have no
  block entity.
- Hardness 5, resistance 10, `SoundType.METAL`, `block_steel` texture, pickaxe tag for core and
  part, `machine_fraction_tower` drops itself once, part has no loot table.
- The original TESR (`RenderFractionTower` + `fraction_tower` model) and the `ILookOverlay` tank
  display are not ported; the core renders as the steel cube, like the refinery port. The original
  `fraction_spacer` block is not part of this slice and is not used by the tower's own logic.

## Block entity

- `tanks[0]` HEAVYOIL 4,000 mB, `tanks[1]` BITUMEN 4,000 mB, `tanks[2]` SMEAR 4,000 mB.
- No power, no item slots, no inventory.
- Each tick, server side:
  1. If the block entity three blocks above is a fractioning tower, copy this tile's three tank
     types to it, move all input oil upwards (`min(fill, upper free)`) and move both fraction
     tanks downwards (`min(upper fill, free)`), exactly the original two-tower interaction.
  2. `setupTanks`: look up the fraction recipe for `tanks[0]`; if present, set tank 1/2 to the two
     recipe fluids, otherwise set all three tanks to `NONE` (which voids them, like the original).
  3. Every ten ticks: `fractionate`; if the input has at least 100 mB and both product tanks have
     room, consume 100 mB and add the recipe amounts.
- `getSendingTanks` = `{tanks[1], tanks[2]}`, `getReceivingTanks` = `{tanks[0]}`,
  `getAllTanks` = all three; `canConnect` is the original interface default (any known side).
- NBT keys `tank0`, `tank1`, `tank2` with `_max`, `_type`, `_p`; `isLoaded` is cleared on
  `setRemoved`/`onChunkUnloaded`.
- No `networkPackNT` (no GUI/overlay to sync) and no `IFluidCopiable` (no such port system).

## Recipes

Recipe type/serializer: `hbm:fraction`. JSON shape:

```json
{
  "type": "hbm:fraction",
  "input":  { "fluid": "HEAVYOIL" },
  "output1": { "fluid": "BITUMEN", "amount": 30 },
  "output2": { "fluid": "SMEAR",  "amount": 70 }
}
```

Input is always 100 mB; the operation interval is the original ten ticks
(`world.getTotalWorldTime() % 10 == 0`), exposed as `FractionTowerEntity.OPERATION_INTERVAL`.

**Ported: 1 of 19 entries.** `data/hbm/recipes/fraction/heavyoil.json`:
HEAVYOIL → BITUMEN 30 + SMEAR 70.

**Skipped: 18 entries**, all because at least one fluid in the pair is not ported:

| original entry | blocked by |
| --- | --- |
| HEAVYOIL_VACUUM → SMEAR 40 + HEATINGOIL_VACUUM 60 | input, HEATINGOIL_VACUUM |
| SMEAR → HEATINGOIL 60 + LUBRICANT 40 | HEATINGOIL, LUBRICANT |
| NAPHTHA → HEATINGOIL 40 + DIESEL 60 | HEATINGOIL |
| NAPHTHA_DS → XYLENE 60 + DIESEL_REFORM 40 | input, XYLENE, DIESEL_REFORM |
| NAPHTHA_CRACK → HEATINGOIL 30 + DIESEL_CRACK 70 | input, HEATINGOIL, DIESEL_CRACK |
| LIGHTOIL → DIESEL 40 + KEROSENE 60 | KEROSENE |
| LIGHTOIL_DS → DIESEL_REFORM 60 + KEROSENE_REFORM 40 | input, both outputs |
| LIGHTOIL_CRACK → KEROSENE 70 + PETROLEUM 30 | KEROSENE |
| COALOIL → COALGAS 30 + OIL 70 | input, COALGAS |
| COALCREOSOTE → COALOIL 10 + BITUMEN 90 | input, COALOIL |
| REFORMATE → AROMATICS 40 + XYLENE 60 | input and both outputs |
| LIGHTOIL_VACUUM → KEROSENE 70 + REFORMGAS 30 | input and both outputs |
| EGG → CHOLESTEROL 50 + RADIOSOLVENT 50 | input and both outputs |
| OIL_COKER → CRACKOIL 30 + HEATINGOIL 70 | input and both outputs |
| NAPHTHA_COKER → NAPHTHA_CRACK 75 + LIGHTOIL_CRACK 25 | input and both outputs |
| GAS_COKER → AROMATICS 25 + CARBONDIOXIDE 75 | input and both outputs |
| CHLOROCALCITE_MIX → CHLOROCALCITE_CLEANED 50 + COLLOID 50 | input and both outputs |
| BAUXITE_SOLUTION → REDMUD 50 + SODIUM_ALUMINATE 50 | input and both outputs |

The ported recipe has a game test asserting the exact 30/70 split, the `hbm:fraction` type/id,
that only one `hbm:fraction` recipe is loaded, and that no recipe exists for OIL, NAPHTHA,
LIGHTOIL or SMEAR (whose original partner fluids are missing).

## GUI / menu

**The 1.7.10 source has no `ContainerMachineFractionTower`, no `GUIMachineFractionTower`, no
`container.machineFractionTower` lang key and no GUI texture.** `MachineFractionTower.onBlockActivated`
only handles the fluid identifier; every other right click returns false. The tank readout is the
`ILookOverlay.printHook` WAILA-style overlay, which the port does not have.

The port therefore registers no menu/screen and keeps the identifier interaction:

- right click with `ItemFluidIdentifier`: retype `tanks[0]`;
- if a fractioning tower exists three blocks below: refuse with the original red message
  `You can only change the type in the bottom segment!`;
- otherwise: yellow `Changed type to <fluid>!` (the port has no localized fluid name, so the
  internal name is printed, like the other ported machines);
- shift right click or any other item: no GUI, `PASS` on the server.

Because the task's merge contract asks for a container key, the fragments contain
`container.hbm.machineFractionTower` with the block's translated name. It is intentionally unused:
the original has no such menu, and inventing one would change right-click behavior. If a GUI is
added later, this key is ready.

## Registration

`FractionRegistration.register(IEventBus)` registers blocks, item, block entities and the
`hbm:fraction` recipe type/serializer. It is called by `FractionModEvents` on
`FMLConstructModEvent`; `HbmPort.java` is not modified. At integration, add
`FractionRegistration.register(modBus)` to `HbmPort` and delete `FractionModEvents`, exactly like
the boiler integration.

## Tests

`FractionGameTests` (12 tests):

1. fluid ids/names/colours/temps/traits/pollution and the SMEAR 50,000 flammable value;
2. block hardness/resistance/pickaxe/loot/description id and self-drop;
3. 27-cell multiblock build, port flags/proxies, `getPorts`, dismantle from a shell and the core,
   rebuild;
4. recipe values, id/type, single loaded entry, skipped entries absent, network round trip;
5. ten-tick HEAVYOIL → 30 BITUMEN + 70 SMEAR conversion (two periods);
6. 99 mB stops, 100 mB runs;
7. BITUMEN space 29 stops / 30 runs and SMEAR space 69 stops / 70 runs;
8. an unported input resets all three tanks to NONE and voids them;
9. stacked two-tower transfer: oil up, fractions down, upper segment refuses a type change,
   lower segment accepts it;
10. original `tank0/1/2` NBT keys and round trip;
11. BITUMEN output and HEAVYOIL input through real ducts/ports/nodespace;
12. no `MenuProvider` (original has no GUI) and identifier retyping.

Final run: **all 478 required tests passed** (466 existing + 12 new), `BUILD SUCCESSFUL`.
Tail saved in `merge/fraction/TEST_OUTPUT.txt`.

## Cross-slice note

`MixerGameTests.skippedRecipesAreAbsent` had `BITUMEN` in a hardcoded list of fluids that must not
exist. Adding the fluid makes that guard stale, so `BITUMEN` was removed from that one array; the
mixer slice's `MixerRecipes.SKIPPED_OUTPUTS` / `SKIPPED_ENTRIES` still list its BITUMEN recipe
(solid tar → 50 mB BITUMEN), because porting that mixer entry is outside this slice and would
change the mixer's "1 loaded recipe" contract. A later mixer task should revisit it now that the
fluid exists.

## Deviations from the original

- Tick cadence uses a per-tile counter with the original ten-tick period instead of
  `world.getTotalWorldTime() % 10`; this makes direct tick-driven tests deterministic and only
  changes the phase after a chunk reload.
- TESR model, `ILookOverlay` tank overlay, `networkPackNT`, `IFluidCopiable`, the overpressure/fire/
  repair system and fluid-container canister colours are not ported (port systems absent).
- No GUI/menu: the original has none; see above.
- `Changed type to ...` prints the internal fluid name, not a localized one, because `HbmFluid`
  has no localized-name method.
- The recipe is a datapack recipe type (`hbm:fraction`) rather than the original config file
  `hbmFractions.json`.
