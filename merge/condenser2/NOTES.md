# High-Power Steam Condenser (`machine_condenser_powered`) — 1.20.1 port notes

Port of `com.hbm.tileentity.machine.TileEntityCondenserPowered` and
`com.hbm.blocks.machine.MachineCondenserPowered` from 1.7.10 to 1.20.1 / Forge 47.4.29,
including the base `TileEntityCondenser` conversion loop that the powered variant inherits.

## Files

Java (`port-1.20.1/src/main/java/com/hbm/port/machine/condenser/`):

* `CondenserPoweredLayout.java` — original geometry: dimensions {2, 0, 1, 1, 3, 3}, offset 1,
  the 7 x 3 x 3 volume, the six core-relative ports and the `checkSpace` replacement check.
* `CondenserPoweredBlock.java` — the registered core block with `FACING`, the invisible shell
  builder, dismantling through the core or through any shell block, and the server ticker.
* `CondenserPoweredPartBlock.java` — the invisible 62-cell shell. The state stores the part's
  world offset from the core (DX/DZ biased by the radius, DY the vertical offset) and a `PORT`
  flag. Only the six original `getAllPorts` cells create a block entity.
* `CondenserPoweredPortEntity.java` — `IFluidProxy` + `IEnergyProxy`; forwards capabilities to
  the core so both nodespaces subscribe the core exactly once per net.
* `CondenserPoweredEntity.java` — the two tanks, the 10,000,000 HE buffer, the conversion loop,
  the tank/energy network roles, `isLoaded` cleanup and the original NBT keys.
* `CondenserPoweredRegistration.java` — deferred registers for the core block, the shell block,
  the block item, the core block entity type and the port block entity type; public
  `register(IEventBus)`.
* `CondenserPoweredModEvents.java` — automatic `Bus.MOD` subscriber that calls
  `CondenserPoweredRegistration.register` from `FMLConstructModEvent`.
* `CondenserPoweredGameTests.java` — eight game tests (see below).

Resources:

* `assets/hbm/blockstates/machine_condenser_powered.json`
* `assets/hbm/blockstates/machine_condenser_powered_part.json` (air model; the block is invisible)
* `assets/hbm/models/block/machine_condenser_powered.json` — `minecraft:block/cube_all` with
  `hbm:block/block_steel_machine`, the original `setBlockTextureName`
* `assets/hbm/models/item/machine_condenser_powered.json`
* `data/hbm/loot_tables/blocks/machine_condenser_powered.json`
* `data/hbm/structures/condenser_powered_layout.nbt` — 12 x 6 x 12 all-air game-test template
* `data/minecraft/tags/blocks/mineable/pickaxe.json` — appended
  `hbm:machine_condenser_powered` and `hbm:machine_condenser_powered_part`

Lang fragments (`merge/condenser2/lang_<code>.json`) contain two keys:

* `block.hbm.machine_condenser_powered` — the translated block name, table below.
* `container.hbm.machineCondenserPowered` — the container label named by the brief, filled with
  the same localized machine name (en_US fallback for fr_FR/pl_PL). The 1.7.10 machine has no
  container or GUI, so nothing consumes this key; it is emitted only because requirement 4 asks
  for a container name and is documented under deviations.

Block name values:

| locale | value | source |
| --- | --- | --- |
| en_US | High-Power Steam Condenser | original |
| de_DE | Hochleistungs-Dampfkondensierer | original |
| fr_FR | High-Power Steam Condenser | en_US fallback (no original entry) |
| it_IT | High-Power Steam Condenser | original English entry |
| ja_JP | 高出力蒸気凝縮装置 | original |
| pl_PL | High-Power Steam Condenser | en_US fallback (no original entry) |
| pt_BR | Condensador de Vapor de Alta Potência | original |
| ru_RU | Мощный конденсатор пара | original |
| uk_UA | Потужний конденсатор пару | original |
| zh_CN | 大功率蒸汽冷凝器 | original |

## Values transferred

* Input tank: SPENTSTEAM, `inputTankSizeP = 1_000_000` mB.
* Output tank: WATER, `outputTankSizeP = 1_000_000` mB.
* Buffer: `maxPower = 10_000_000` HE.
* `powerConsumption = 10` HE per mB.
* Original update order, every server tick:
  * `age++`, wrapping at 2;
  * `waterTimer--` when positive;
  * `convert = min(input.fill, output.max - output.fill)`;
  * `throughput = convert`;
  * if `extraCondition(convert)`:
    * subtract `convert` from the input;
    * if `convert > 0`, set `waterTimer = 20`;
    * add `convert` to the output;
    * `postConvert(convert)`.
* `extraCondition(convert)` is exactly
  `power >= (convert * powerConsumption) * 0.95` — the original 5% tolerance.
* `postConvert(convert)` subtracts the full `convert * powerConsumption` and clamps at 0, so a
  conversion accepted at 95% can empty the buffer.
* The four configuration values keep the original names and are mutable statics
  (`maxPower`, `inputTankSizeP`, `outputTankSizeP`, `powerConsumption`); the port has no machine
  JSON config loader, so they are not reloaded at runtime.
* No recipe is registered.

## Geometry and ports

The original dimensions {2, 0, 1, 1, 3, 3} with offset 1 are applied to
`MultiblockHandlerXR` as up 2, down 0, north 1, south 1, west 3, east 3. `fillSpace` therefore
fills 3 blocks along the facing axis, 7 across and 3 high: **3 x 7 x 3 = 63 cells**. The core sits
on the bottom middle cell and the clicked block becomes the front-middle cell one block in front
of the core, exactly like `BlockDummyable.onBlockPlacedBy` with `o = -getOffset()`.

`getAllPorts(dir)` and `TilePortShapes.condenser` resolve to the same six core-relative cells at
height 1:

| position relative to the core | outward side |
| --- | --- |
| `+3 lateral` | lateral |
| `-3 lateral` | opposite lateral |
| `+1 facing, +1 lateral` | facing |
| `+1 facing, -1 lateral` | facing |
| `-1 facing, +1 lateral` | opposite facing |
| `-1 facing, -1 lateral` | opposite facing |

`lateral` is the facing rotated 90 degrees clockwise around UP, the 1.20.1 equivalent of
`ForgeDirection.getRotation(UP)`. Every port is the counterpart of
`TileEntityProxyCombo().power().fluid()`, so all six accept both SPENTSTEAM/WATER and HE. Only
those six shell cells create a block entity; the other 56 shells have none and cannot connect.
`canConnect(type, side)` accepts SPENTSTEAM and WATER on any side; other fluids are refused.

## NBT keys

`HbmFluidTank` uses the original prefix scheme, so the entity writes:

* `water`, `water_max`, `water_type`, `water_p` — the **input** SPENTSTEAM tank. The original
  base class uses the key `water` for tank 0, so it is kept for save compatibility.
* `steam`, `steam_max`, `steam_type`, `steam_p` — the **output** WATER tank.
* `power` (`long`) — the buffer.

`age`, `waterTimer` and `throughput` are not saved, exactly like the original, which only
serializes the tanks, `power` and `waterTimer` for the client packet.

## GUI: the 1.7.10 machine has none

The task brief mentioned `ContainerMachineCondenserPowered` / `GUIMachineCondenserPowered`, a
`container.hbm.machineCondenserPowered` title key and tank/power gauges. No such GUI exists in
the original, and the port deliberately does not invent one:

* `MachineCondenserPowered` does not override `onBlockActivated`, does not call
  `standardOpenBehavior`, and `BlockDummyable` has no GUI hook; the default right-click result is
  false.
* `TileEntityCondenserPowered` only adds `IEnergyReceiverMK2` to `TileEntityCondenser`; neither
  class implements `IGUIProvider` or `IInventory` and neither opens a container.
* A search of the whole 1.7.10 tree (including all git revisions reachable with
  `git log --all --name-only`) finds only these condenser files:
  `MachineCondenser`, `MachineCondenserPowered`, `RenderCondenser`, `TileEntityCondenser`,
  `TileEntityCondenserPowered`. There is no `ContainerMachineCondenserPowered` or
  `GUIMachineCondenserPowered` in any revision.
* No original (1.7.10) `*.lang` file contains `container.hbm.machineCondenserPowered`,
  `machineCondenserPowered` or `condenserPowered`; the only key is
  `tile.machine_condenser_powered.name`.
* The block has no inventory and the conversion is instantaneous per tick, so there are no
  slots, no progress value and no gauge values beyond the two tanks and the buffer.

The faithful port therefore has no menu, screen or slots. The game test
`hasNoGuiLikeTheOriginal` asserts that right-clicking is not consumed and that the entity is not
a `MenuProvider`. The requested `container.hbm.machineCondenserPowered` key is present in the lang
fragments with the localized machine name, but it is a label-only entry: no menu or screen exists
to consume it. No GUI layout, gauge or progress rendering was invented.

## Registration

`HbmPort.java` is untouched. `CondenserPoweredModEvents` is an automatic mod-bus
`@Mod.EventBusSubscriber` that calls `CondenserPoweredRegistration.register` from
`FMLConstructModEvent`, early enough for the module's `DeferredRegister`s to receive the registry
events. The block item is added to the functional-blocks creative tab (the original `machineTab`
does not exist in the port).

## Tests (8 new, 452 total)

1. `buildsAndDismantlesMultiblock` — dimensions/offset, 63 cells, placement refusal on an
   obstructed shell, actual `BlockItem.place`, 62 parts (6 port proxies + 56 plain shells), the
   original core-relative port table, both tank fluids accepted and STEAM refused,
   hardness 5 / resistance 10, pickaxe tag, loot drop, dismantling through the core and through a
   shell, and the `isLoaded` cleanup.
2. `thousandSpentSteamBecomesWaterForTenThousandEnergy` — 1,000 mB SPENTSTEAM becomes 1,000 mB
   WATER and costs exactly 10,000 HE, with `throughput = 1,000` and `waterTimer = 20`.
3. `powerToleranceAcceptsNinetyFivePercentAndRejectsLess` — 9,500 HE is enough for a 1,000 mB
   conversion (and is emptied by the full 10,000 HE price); 9,499 HE refuses the conversion and
   keeps the offered throughput but no timer.
4. `doesNotConvertWithoutPowerSpaceOrInput` — a full output tank, an empty input tank and a
   zero-power buffer each block conversion.
5. `powerBufferCapsAtTenMillion` — `getMaxPower()`/`getReceiverSpeed()` are 10,000,000; the buffer
   accepts only the free 500 HE, then rejects 1,000, and a 20,000,000 HE transfer stops at the cap.
6. `savesAndLoadsOriginalKeys` — `water`/`steam`/`power` and the tank metadata round-trip; the
   transient timer/age/throughput are absent.
7. `portsConnectFluidAndPowerNetworks` — every port proxy resolves to the core; a real red cable
   on the north port subscribes the core as a single receiver and moves 50,000 HE; a SPENTSTEAM
   duct on the west port discovers it as a receiver; a WATER duct on the east port discovers it as
   a provider after the conversion.
8. `hasNoGuiLikeTheOriginal` — right-click returns `PASS` and the core is not a `MenuProvider`.

All ticks are driven directly (`tick()`, `UniNodespace.tick`, `FluidNodespace.tick`); no server
tick event is required.

## Verification

From `port-1.20.1`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 452 required tests passed :)` and `BUILD SUCCESSFUL in 1m 32s`. The tail is saved in
`merge/condenser2/TEST_OUTPUT.txt`. `port-1.20.1/run/world` was deleted before the recorded run.

## Out of scope / other deviations

* No GUI/menu/screen. The `container.hbm.machineCondenserPowered` lang key is label-only; no
  menu, slots, gauges or progress rendering exist, as explained above.
* `ILookOverlay` (`printHook`: power and both tanks) is not ported because the port has no
  look-overlay system; there is no gameplay effect.
* `RenderCondenser` (the spinning fan and the two cloud particle streams) is not ported. There is
  no TESR, no `spin`/`lastSpin`, no `getRenderBoundingBox` and no `getMaxRenderDistanceSquared`;
  the in-world appearance is the static `block_steel_machine` cube.
* The original `serialize`/`deserialize` packet (power, both tanks, `waterTimer`) is omitted.
  Nothing in the port renders or reads this machine on the client and it has no GUI, so there is
  no client consumer.
* The original JSON machine config (`IConfigurableMachine`, config name `condenserPowered`, keys
  `L:maxPower`, `I:inputTankSize`, `I:outputTankSize`, `I:powerConsumption`) is represented by the
  mutable statics; the port has no machine config loader yet.
* `IFluidCopiable`/`IInfoProviderEC` integration is omitted because the port has no Energy Control
  integration; `throughput` is still kept as data.
* Creative tab: the original `machineTab` does not exist in the port, so the item is added to
  `FUNCTIONAL_BLOCKS`, consistent with the other ported machines.
* Texture path follows the 1.20.1 convention `textures/block/block_steel_machine.png` (the
  original used `textures/blocks/block_steel_machine.png`).
