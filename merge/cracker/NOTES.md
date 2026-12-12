# Catalytic Cracking Tower port (`machine_catalytic_cracker`)

Source: `src/main/java/com/hbm/blocks/machine/MachineCatalyticCracker.java`,
`TileEntityMachineCatalyticCracker.java`, `inventory/recipes/CrackingRecipes.java`,
`inventory/fluid/Fluids.java`.
Target package: `com.hbm.port.machine.oil` in `port-1.20.1`.

## Files

Java (all under `port-1.20.1/src/main/java/com/hbm/port/`):

- `api/fluid/HbmFluids.java` (edited): appended `AROMATICS` (20), `UNSATURATEDS` (21),
  `KEROSENE` (22) and `CRACKOIL` (23).
- `machine/oil/CrackerLayout.java`: the five original dimension boxes, 368-cell footprint,
  anchor/core offset, the eight ports, placement check.
- `machine/oil/CrackerBlock.java`: core block, placement, shells, identifier interaction,
  dismantling.
- `machine/oil/CrackerPartBlock.java`: invisible shell, part offsets and port flag.
- `machine/oil/CrackerPartEntity.java`: `IFluidProxy` to the core.
- `machine/oil/CrackerEntity.java`: five tanks, cracking loop, NBT, isLoaded cleanup.
- `machine/oil/CrackingRecipe.java`: `hbm:cracking` recipe + serializer + network code.
- `machine/oil/CrackingRecipes.java`: recipe lookup/count helpers.
- `machine/oil/CrackerRegistration.java`: blocks, item, block entities, recipe type/serializer.
- `machine/oil/CrackerModEvents.java`: `FMLConstructModEvent` bridge so `HbmPort` stays
  untouched (same pattern the fractioning tower used before its integration).
- `machine/oil/CrackerGameTests.java`: fourteen game tests.

Resources:

- `assets/hbm/blockstates/machine_catalytic_cracker.json` (four facing variants, one cube model)
- `assets/hbm/blockstates/machine_catalytic_cracker_part.json` (air)
- `assets/hbm/models/block/machine_catalytic_cracker.json` (`cube_all`, `hbm:block/block_steel`)
- `assets/hbm/models/item/machine_catalytic_cracker.json`
- `data/hbm/loot_tables/blocks/machine_catalytic_cracker.json`
- `data/hbm/recipes/cracking/{oil,bitumen,smear,gas,diesel,kerosene}.json`
- `data/minecraft/tags/blocks/mineable/pickaxe.json` (both blocks appended)

Lang fragments: `merge/cracker/lang_<code>.json` for the ten locales
`de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru, uk_ua, zh_cn`
(block name, original tile key and the four `hbmfluid.*` keys; `fr_fr` has no original values
for four of the five keys, so the en_US values are used exactly as the merge contract asks).

## Fluids

Original constructor lines (`Fluids.init` and the later `setupCustom` pass):

```
AROMATICS    = new FluidType("AROMATICS",    0x68A09A, 1, 4, 1, NONE).addTraits(new FT_Flammable(25_000), LIQUID, VISCOUS, P_GAS);
UNSATURATEDS = new FluidType("UNSATURATEDS", 0x628FAE, 1, 4, 1, NONE).addTraits(new FT_Flammable(1_000_000), GASEOUS, P_GAS);
KEROSENE     = new FluidType("KEROSENE",     0xffa5d2, 1, 2, 0, NONE).addTraits(new FT_Flammable(300_000), new FT_Combustible(AERO, 1_250_000), LIQUID, P_FUEL);
CRACKOIL     = new FluidType("CRACKOIL",     0x020202, 2, 1, 0, NONE).addTraits(new FT_Flammable(10_000), LIQUID, VISCOUS, P_OIL);
```

Ported as ids 20-23 (after `SMEAR` 19), room temperature (20), colours and traits exactly as
above. The shared `P_OIL` / `P_FUEL` / `P_GAS` instances carry the original pollution rates:
SOOT 0.004 / 0.001 / 0.0002 per second respectively, POISON 0.00005 per second in all three.
The original canister colours (`0xFF377D`, `0x424242`, `0x68A09A`, `0x628FAE` and their gas
tank counterparts) belong to the unported container item layer; the port generates its generic
tank/barrel variants from `HbmFluids.all()`.

`CRACKOIL`'s later `setupCustom` heating step to `HOTCRACKOIL` (`10 TU, 1 mB in, 1 mB out`) is
omitted because `HOTCRACKOIL` is not ported, the same convention as the omitted HOTSTEAM /
ULTRAHOTSTEAM steps. The `registerCalculatedFuel` pass is omitted with the unported fuel registry,
as for SMEAR/HEAVYOIL.

## Block and multiblock

- `getDimensions()` `{0, 0, 3, 3, 2, 3}`, `getOffset()` 3. `getAllDimensions()` is the original
  five-box table:

  ```
  {0, 0, 3, 3, 2, 3}
  {8, -1, 3, -1, 2, 0}
  {13, 0, 0, 3, 2, 1}
  {14, -13, -1, 2, 1, 0}
  {3, -1, 2, 3, -1, 3}
  ```

  The union is 368 cells for every facing (the boxes are rotated by `MultiblockHandlerXR.rotate`,
  whose reference frame is facing south): the 42-cell base slab plus the four upper prisms, 15
  blocks tall at the highest point. 367 invisible shells, one core.
- The eight ports are `TileEntityMachineCatalyticCracker.getPorts()` in declaration order:
  two front-face cells, two back-face cells and four lateral cells at three and two blocks along
  the facing/rotated axes. The tile's `rot = dir.getRotation(UP)` is clockwise in 1.20 terms, and
  `MachineCatalyticCracker.getAllPorts` + `rotatePorts` produce the same eight core-relative cells;
  the game test checks both the south-facing table and the north-facing rotation.
- Only the eight port cells get a block entity (`CrackerPartEntity`), mirroring
  `makeExtra` -> `TileEntityProxyCombo(false, false, true).fluid()`. The other 359 shells have no
  block entity.
- Hardness 5, resistance 10, `SoundType.METAL`, `block_steel` texture, pickaxe tag for core and
  part, `machine_catalytic_cracker` drops itself once, part has no loot table.
- The original TESR model and the `ILookOverlay` tank display are not ported; the core renders as
  the steel cube, like the refinery and fractioning tower ports.

## Block entity

- `tanks[0]` BITUMEN 4,000 mB, `tanks[1]` STEAM 8,000 mB, `tanks[2]` first output 4,000 mB,
  `tanks[3]` second output 4,000 mB, `tanks[4]` SPENTSTEAM 800 mB.
- No power, no item slots, no inventory.
- Each tick, server side:
  1. `setupTanks`: look up the cracking recipe for `tanks[0]`; if present, set tank 1 to STEAM,
     tank 2/3 to the recipe outputs and tank 4 to SPENTSTEAM; otherwise set tanks 2/3/4 to NONE
     (which voids them, like the original). Tank 1 is not reset in the no-recipe branch, exactly
     like the original.
  2. Every five ticks: `crack`, the original `for(i = 0; i < 2; i++)` loop. Each iteration needs
     at least 100 mB input, 200 mB steam and free space for both outputs plus 2 mB spent steam,
     then consumes 100 mB + 200 mB and adds the recipe amounts + 2 mB. One call therefore runs at
     most two operations (200 mB input + 400 mB steam + 4 mB spent steam).
- `getSendingTanks` = `{tanks[2], tanks[3], tanks[4]}`, `getReceivingTanks` = `{tanks[0], tanks[1]}`,
  `getAllTanks` = all five; `canConnect` is the original interface default (any known side).
- NBT keys `tank0` .. `tank4` with `_max`, `_type`, `_p`; `isLoaded` is cleared on
  `setRemoved`/`onChunkUnloaded`.
- No `networkPackNT` (no GUI/overlay to sync) and no `IFluidCopiable` (no such port system).
- Dismantling scans the 7 x 15 x 7 bounding box and removes every shell whose stored core offset
  points at the broken core. This keeps the behaviour independent of the facing still being
  readable during `onRemove`, which the fractioning tower did not need (its footprint is
  rotation-invariant).

## Recipes

Recipe type/serializer: `hbm:cracking`. JSON shape:

```json
{
  "type": "hbm:cracking",
  "input":   { "fluid": "BITUMEN" },
  "output1": { "fluid": "OIL",       "amount": 80 },
  "output2": { "fluid": "AROMATICS", "amount": 20 }
}
```

Input is always 100 mB and the steam is always 200 mB in / 2 mB spent out; those fixed amounts
live on the entity, not in the recipe. The second output may be `NONE` with amount 0, exactly
like the original KEROSENE pair. The operation interval is the original five ticks
(`world.getTotalWorldTime() % 5 == 0`), exposed as `CrackerEntity.OPERATION_INTERVAL`.

**Ported: 6 of the original 12 entries**, all with the original percentages:

| input | output 1 | output 2 |
| --- | --- | --- |
| OIL | CRACKOIL 80 | PETROLEUM 20 |
| BITUMEN | OIL 80 | AROMATICS 20 |
| SMEAR | NAPHTHA 60 | PETROLEUM 40 |
| GAS | PETROLEUM 30 | UNSATURATEDS 20 |
| DIESEL | KEROSENE 40 | PETROLEUM 30 |
| KEROSENE | PETROLEUM 60 | NONE 0 |

**Skipped: 6 entries**, each blocked by an input fluid that is not ported (all of their outputs
are also unported except where noted):

| original entry | blocked by |
| --- | --- |
| DIESEL_CRACK -> KEROSENE 40 + PETROLEUM 30 | input DIESEL_CRACK |
| WOODOIL -> HEATINGOIL 40 + AROMATICS 10 | input WOODOIL, output HEATINGOIL |
| XYLENE -> AROMATICS 80 + PETROLEUM 20 | input XYLENE |
| HEATINGOIL_VACUUM -> HEATINGOIL 80 + REFORMGAS 20 | input, both outputs |
| REFORMATE -> UNSATURATEDS 40 + REFORMGAS 60 | input, output REFORMGAS |
| BIOGAS -> PETROLEUM 20 + AROMATICS 20 | input BIOGAS |

The game test asserts the six loaded entries and their exact pair amounts, the `hbm:cracking`
type id and a network round trip, and that no recipe id exists for the six skipped labels.

## GUI / menu

**The 1.7.10 source has no `ContainerMachineCatalyticCracker`, no `GUIMachineCatalyticCracker`,
no `container.machineCatalyticCracker` lang key and no GUI texture.** The tile has no `getName`
override and no slots. `MachineCatalyticCracker.onBlockActivated` only handles the fluid
identifier; every other right click returns false (client side returns true).

The port therefore registers no menu/screen and keeps only the identifier interaction:

- right click with `ItemFluidIdentifier`: retype `tanks[0]`, yellow `Changed type to <fluid>!`;
- shift right click: consumed, no change;
- any other right click: `PASS` on the server.

No `container.*` lang key is added, because the original has no container. Fluid names are
printed as internal names (`HbmFluid` has no localized-name method), like the other ported
machines.

## Registration

`CrackerRegistration.register(IEventBus)` registers blocks, item, block entities and the
`hbm:cracking` recipe type/serializer. It is called by `CrackerModEvents` on
`FMLConstructModEvent`; `HbmPort.java` is not modified. At integration, add
`CrackerRegistration.register(modBus)` to `HbmPort` and delete `CrackerModEvents`.

The port's generic fluid container registration iterates `HbmFluids.all()`, so the four new
fluids automatically gain tank/barrel variants; no existing test counts those items.

## Tests

`CrackerGameTests` (14 tests):

1. fluid ids/names/colours/temps/traits, the KEROSENE AERO combustible, absence of the unported
   CRACKOIL heating step, and the P_OIL/P_FUEL/P_GAS pollution rates;
2. block hardness/resistance/pickaxe/loot/description id and self-drop;
3. the five dimension boxes, 368-cell footprint in all four facings, the eight ports (south table
   plus the north rotation), part offsets/proxies, `getPorts`, dismantle from a shell and from the
   core, rebuild;
4. six loaded recipes with exact amounts, type/id, skipped ids absent, network round trip,
   single-output KEROSENE flag;
5. five-tick cadence and two BITUMEN operations per call (200 mB + 400 mB -> 160 OIL + 40
   AROMATICS + 4 SPENTSTEAM), repeated for a second period;
6. SMEAR -> 60 NAPHTHA + 40 PETROLEUM;
7. KEROSENE -> 60 PETROLEUM only, second tank NONE;
8. OIL -> 80 CRACKOIL + 20 PETROLEUM (CRACKOIL tank type);
9. 99 mB input stops, 199 mB steam stops, exactly 100/200 runs one operation;
10. full first/second product tank stops, 798/799 mB spent steam boundary;
11. an unported input resets the three output tanks to NONE and voids them, steam untouched;
12. original `tank0` .. `tank4` NBT keys and round trip;
13. OIL out and BITUMEN in through real ducts/ports/nodespace;
14. no `MenuProvider` (original has no GUI), identifier retyping from the core and from a shell,
    shift click consumed without a change.

Final run: **all 498 required tests passed** (484 existing + 14 new), `BUILD SUCCESSFUL`.
Tail saved in `merge/cracker/TEST_OUTPUT.txt`.

## Deviations from the original

- Tick cadence uses a per-tile counter with the original five-tick period instead of
  `world.getTotalWorldTime() % 5`; this makes direct tick-driven tests deterministic and only
  changes the phase after a chunk reload.
- TESR model, `ILookOverlay` tank overlay, `networkPackNT`, `IFluidCopiable`, the overpressure /
  fire / repair system and fluid-container canister colours are not ported (port systems absent).
- No GUI/menu: the original has none; see above.
- `Changed type to ...` prints the internal fluid name, not a localized one.
- The recipe is a datapack recipe type (`hbm:cracking`) rather than the original config file
  `hbmCracking.json`.
- `CRACKOIL` keeps its constructor traits only; the HOTCRACKOIL heating step is omitted with the
  unported target fluid.
