# Steam condenser (`machine_condenser`)

Port of `com.hbm.tileentity.machine.TileEntityCondenser` and
`com.hbm.blocks.machine.MachineCondenser` from 1.7.10 to 1.20.1 / Forge 47.4.29.

## Behaviour transferred from the original

- Single block, `Material.iron`: hardness 5, blast resistance 10, metal sound,
  pickaxe-mineable, loot table dropping `hbm:machine_condenser`.
- Two tanks: index 0 receives `SPENTSTEAM` (100 mB, config static
  `inputTankSize`), index 1 sends `WATER` (100 mB, config static
  `outputTankSize`). Both statics keep the original names and values.
- `IFluidStandardTransceiver`: input tank is the receiving tank, output tank is
  the sending tank.
- Every server tick, before conversion:
  - `age++`, wrapping at 2 (original client animation counter, kept);
  - `waterTimer--` when positive;
  - `convert = min(input.fill, output.max - output.fill)`;
  - `throughput = convert`;
  - when `convert > 0`: subtract `convert` from the input, set `waterTimer = 20`,
    add `convert` to the output and mark the block entity changed. 1:1, no rate
    limit beyond the tanks.
- No power, no GUI, no right-click handler, no explosion.
- Ports: the original `TilePortShapes.around(x, y, z)` is one port group with
  connections on all six faces. `CondenserEntity.getPorts()` exposes the six
  connection cells, and `canConnect` accepts the two tank fluids on every side.
- NBT keys are the original ones: the SPENTSTEAM input is stored under `water`
  and the WATER output under `steam` (`water`, `water_max`, `water_type`,
  `water_p`, `steam`, `steam_max`, `steam_type`, `steam_p`). The transient
  `waterTimer`, `age` and `throughput` are not saved, matching the original.
- `isLoaded` is cleared in `onChunkUnloaded`/`setRemoved` like the other ported
  machines, so the fluid nodespace prunes unloaded machines.

## Registration

`CondenserRegistration.register(IEventBus)` is the single registration entry
point (blocks, items, block entity type, functional-blocks creative tab entry).
`HbmPort.java` is untouched. Because `HbmPort` does not call the module yet,
`CondenserModEvents` is an automatic `Bus.MOD` subscriber that resolves the
`hbm` `FMLModContainer` from `ModList` and calls `register` on
`FMLConstructModEvent`, which is dispatched before the registry events. The
`registered` guard makes a later explicit `HbmPort` integration call harmless.

## Files

Java (`port-1.20.1/src/main/java/com/hbm/port/machine/condenser/`):

- `CondenserEntity.java` - tanks, conversion, timer, ports, fluid network, NBT.
- `CondenserBlock.java` - single block with a server ticker; no GUI.
- `CondenserRegistration.java` - deferred registers and `register(IEventBus)`.
- `CondenserModEvents.java` - non-invasive registration hook.
- `CondenserGameTests.java` - contract tests.

Resources:

- `assets/hbm/blockstates/machine_condenser.json`
- `assets/hbm/models/block/machine_condenser.json` (cube, original `condenser` texture)
- `assets/hbm/models/item/machine_condenser.json`
- `assets/hbm/textures/block/condenser.png` (copied from the original `textures/blocks/condenser.png`)
- `data/hbm/loot_tables/blocks/machine_condenser.json`
- `data/minecraft/tags/blocks/mineable/pickaxe.json` (appended `hbm:machine_condenser`)

Lang fragments for integration (`merge/condenser/lang_<code>.json`) for all ten
locales, key `block.hbm.machine_condenser`, values taken from the original
`tile.machine_condenser.name`. `fr_fr` has no original entry, so it uses the
en_US fallback; `it_it` and `pl_pl` are the original English strings.

## Tests

Seven new game tests (231 existing + 7 = 238):

1. `condenserBlockContractAndTanks` - hardness/resistance, pickaxe tag, loot,
   no consumed right click, two 100 mB tanks, transceiver roles, six ports.
2. `convertsOneToOneAndRespectsOutputSpace` - 70 mB free converts 70, 5 free
   converts 5, full output converts nothing.
3. `emptyInputDoesNotConvert` - ten ticks with no input stay empty; age wraps.
4. `waterTimerIsSetOnConversionAndCountsDown` - 20 on conversion, then 19, 18,
   reset on a new conversion, stops at 0.
5. `savesAndLoadsOriginalKeys` - original `water`/`steam` keys, round trip,
   transient `waterTimer` absent.
6. `allSixSidesAreDiscoveredByFluidNodespace` - six ducts (alternating
   SPENTSTEAM/WATER) around one condenser; every net subscribes the condenser
   as receiver and provider.
7. `turbineSpentSteamThroughDuctBecomesWater` - industrial turbine produces
   1 mB SPENTSTEAM, two real ducts carry it into the condenser, which returns
   1 mB WATER.

Command from `port-1.20.1`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 238 required tests passed :)`, `BUILD SUCCESSFUL in 1m 19s`.
The saved tail is in `merge/condenser/TEST_OUTPUT.txt`. `run/world` was deleted
before the run, as noted for the previous turbine task.

## Deviations / out of scope

- `TileEntityCondenserPowered` (the powered multiblock variant) is deliberately
  not ported.
- The 1.7.10 look-overlay hook (`ILookOverlay`) is omitted because the port has
  no look-overlay system; there is no gameplay effect.
- The original `serialize`/`deserialize` network payload (tanks plus
  `waterTimer`) is omitted. Nothing in the port renders or reads the condenser
  on the client, and it has no GUI, so there is no client consumer.
- `canConnect` is narrowed to `SPENTSTEAM` and `WATER`. The original generic
  `IFluidConnectorMK2` default accepts any direction/type, but the machine only
  ever creates one typed port group per tank, so only those two fluids could
  actually reach it. Behaviour is otherwise unchanged.
- The original JSON machine config (`IConfigurableMachine`, config name
  `condenser`, keys `I:inputTankSize` / `I:outputTankSize`) is represented by the
  mutable statics `inputTankSize` / `outputTankSize`; the port has no machine
  config loader yet.
- Creative tab: the original `machineTab` does not exist in the port, so the
  item is added to `FUNCTIONAL_BLOCKS`, consistent with the boiler, tank and
  turbine.
- Texture path follows the 1.20.1 convention `textures/block/condenser.png`
  (the original used `textures/blocks/condenser.png`); the model is a
  `minecraft:block/cube_all` using the original 16 x 16 texture on all faces.
