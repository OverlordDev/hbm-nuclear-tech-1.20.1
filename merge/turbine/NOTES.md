# Industrial steam turbine (`machine_industrial_turbine`) — 1.20.1 port notes

## What was ported

* `com.hbm.port.machine.turbine`:
  * `TurbineRegistration` — `machine_industrial_turbine`, `machine_industrial_turbine_part`,
    the block item, the core block entity type and the port block entity type. Public
    `register(IEventBus)` entry point.
  * `TurbineModEvents` — `@Mod.EventBusSubscriber` bridge that calls `TurbineRegistration.register`
    from `FMLConstructModEvent`; `HbmPort.java` is untouched as required.
  * `TurbineLayout` — the original `MachineIndustrialTurbine` geometry: dimensions
    {2, 0, 3, 3, 1, 1}, offset 3, the rotated 7 x 3 x 3 volume, the six fluid ports and the one
    power port with their outward directions, and the `checkSpace` replacement check.
  * `IndustrialTurbineBlock` — the registered core block with `FACING`, hardness 5 / resistance 10,
    pickaxe mineable, loot table, blockstate + static `block_steel` model + item model. No GUI and
    no right-click action.
  * `IndustrialTurbinePartBlock` — the invisible 62-block shell. The state stores the part's world
    offset from the core (DX/DZ biased by 3, DY the vertical offset) and a `PORT` flag. Only the
    seven original `getAllPorts` cells create a block entity, so a duct/cable can only connect
    where the original `makeExtra` created a `TileEntityProxyCombo().fluid().power()`.
  * `IndustrialTurbinePortEntity` — `IFluidProxy` + `IEnergyProxy`, resolves to the core and
    forwards capabilities to it. Both nodespaces resolve proxies to the core before subscribing,
    so several ports on the same net keep exactly one subscription per role.
  * `IndustrialTurbineEntity` — two `HbmFluidTank`s, `IFluidStandardTransceiver`,
    `IEnergyProvider`, the flywheel logic, `isLoaded` cleanup and the original NBT keys.
  * `IndustrialTurbineGameTests` — 10 game tests (details below).
* `com.hbm.port.api.fluid.HbmFluids` gained `SPENTSTEAM` (id 5, `0x445772`, room temperature,
  NOCON/GASEOUS in the original). Ids are appended after `STEAM`; none of the existing ids changed.
  HOTSTEAM / SUPERHOTSTEAM / ULTRAHOTSTEAM were not added, as required by this slice.
* Resources: blockstate, static `block_steel` cube model, item model, loot table, the two pickaxe
  tag entries and the `turbine_layout` game-test structure (12 x 6 x 12, all air).
* Lang fragments for all 10 locales in `merge/turbine/lang_<code>.json`, using the original
  `tile.machine_industrial_turbine.name` values and the en_US value only for fr_FR, it_IT and pl_PL,
  which have no entry in the 1.7.10 sources.

## Values transferred

* Input tank STEAM 750,000 mB; output tank SPENTSTEAM 3,000,000 mB.
* `efficiency = 1.0`, `consumptionPercent = 0.2`, flywheel mass `0.5e8` HE.
* STEAM `FT_Coolable` step: 100 mB STEAM -> 1 mB SPENTSTEAM, 200 HE, TURBINE efficiency 1.0.
* Per server tick, exactly like `TileEntityTurbineBase.updateEntity`:
  * `inputOps = floor(min(ceil(fill * 0.2), fill) / 100)`;
  * `outputOps = (outputMax - outputFill) / 1`;
  * `ops = min(inputOps, outputOps)`;
  * on `ops > 0`: consume `ops * 100`, produce `ops * 1`, generate `ops * 200 * efficiency` HE;
  * the output tank type is set to SPENTSTEAM while the input is coolable and to NONE otherwise.
* `maxPower = ceil((inputMax * 0.2) / 100) * 200 * efficiency` = 300,000 HE for the 750,000 mB
  tank, computed inside `generatePower` exactly like the original.
* `generatePower` adds the generated heat to `flywheel_energy`.
* `onServerTick`:
  * `spin = flywheel_energy / 0.5e8`;
  * `lastPowerTarget = min(max(spin, 0.05) * maxPower, flywheel_energy)`;
  * `flywheel_energy -= lastPowerTarget`;
  * `powerBuffer = lastPowerTarget`.
* `getPower()` and `getMaxPower()` both return `powerBuffer`; `setPower` writes it. No separate
  buffer cap was invented, so a `PowerNet` drains exactly what the flywheel released.

## Geometry and ports

The original dimensions {2, 0, 3, 3, 1, 1} with offset 3 are applied to `MultiblockHandlerXR` as
up 2, down 0, north 3, south 3, west 1, east 1. `fillSpace` therefore fills 7 blocks along the
facing axis (3 in front of the core, 3 behind it), 3 across and 3 high: **7 x 3 x 3 = 63 cells**.
The brief described the machine as 5 x 3 x 3; that is the span of the seven port cells (-1..+3
along the facing axis), while the authoritative dimension array and `fillSpace` produce 7 x 3 x 3.
The port layout itself is exactly the original one; the extra two cells are the part of the body
behind the fluid ports that carries the rear power port. This is documented rather than "fixed",
because changing the volume would deviate from the original block's placement and dismantling
behaviour.

The original `getAllPorts(dir)` list is anchor-relative and `rotatePorts` subtracts the placement
offset; `TurbineLayout` exposes the equivalent core-relative list:

| group | position relative to the core | outward side |
| --- | --- | --- |
| fluid | `+3 facing +1 lateral` | lateral |
| fluid | `+3 facing -1 lateral` | opposite lateral |
| fluid | `-1 facing +1 lateral` | lateral |
| fluid | `-1 facing -1 lateral` | opposite lateral |
| fluid | `+3 facing, +2 up` | UP |
| fluid | `-1 facing, +2 up` | UP |
| power | `-3 facing, +1 up` | opposite facing |

`lateral` is the facing rotated 90 degrees clockwise around UP, the 1.20.1 equivalent of
`ForgeDirection.getRotation(UP)` used by the original. Fluid connection is allowed on any side
except the front and rear faces, and only for STEAM (the only coolable type in this slice) and
SPENTSTEAM; energy connection is allowed only on the rear face. This reproduces the original
`canConnect(type, dir)` and `canConnect(dir)`.

## NBT keys

`HbmFluidTank` uses the original prefixed scheme, so the entity writes:

* `water`, `water_max`, `water_type`, `water_p`: the **input** STEAM tank. The 1.7.10 base class
  `TileEntityTurbineBase` uses the key `water` for tank 0 even on the turbine; this is kept for
  save compatibility.
* `steam`, `steam_max`, `steam_type`, `steam_p`: the **output** SPENTSTEAM tank (the original base
  class uses `steam` for tank 1).
* `power`: `powerBuffer` (`long`).
* `lastPowerTarget`, `flywheel_energy`, `maxPower` (`long`) and `spin` (`double`), the original
  subclass keys.

The task text mentioned "steam"/"power" keys. Both exist: `steam` is the output tank in the
original scheme and `power` is the buffer. The input tank's `water` prefix is the original key and
was not renamed to avoid inventing a different save format.

## Registration

`HbmPort.java` is not modified. `TurbineModEvents` is discovered as a mod-bus
`@Mod.EventBusSubscriber` and calls `TurbineRegistration.register` from `FMLConstructModEvent`,
which is early enough for the `DeferredRegister`s to receive the registry events. The block item is
added to the functional-blocks creative tab.

## Out of scope / deviations

* No GUI in the original and no GUI here; right-clicking (core or shell) does nothing.
* The original lever at the front-top switches STEAM -> HOTSTEAM -> SUPERHOTSTEAM -> ULTRAHOTSTEAM
  and resizes the tanks. Those fluids are not part of this slice, so the lever and the
  `doesResizeCompressor` tank resizing are omitted.
* Rotor/flywheel TESR rendering, `rotor`/`lastRotor`, the gauge and the `TURBINE_LARGE_LOOP` audio
  are omitted. `spin` is kept because the power logic uses it. The in-world model is the static
  `block_steel` cube requested by the task.
* Explosion/overpressure, redstone-over-radio, OpenComputers (`ntm_turbine` component) and the
  large turbine variants are out of scope. The Energy Control `info` triple is still computed as
  data (consumed mB, produced mB, generated HE) but is not published to any integration.
* `inputTankSize`, `outputTankSize` and `efficiency` are the original constants; the config object
  (`steamturbineIndustrialMk2`) is not ported, so they are not runtime-mutable.
* The base `TileEntityTurbineBase` also serves the large turbine; only the industrial turbine's
  branch is ported. The `onClientTick` hook has no client counterpart because no client state is
  needed.

## Tests (10 new, 231 total)

1. `buildsAndDismantlesMultiblock` — the 63-cell volume, 62 parts, the seven port entities
   resolving to the core, dimensions/offset, every fluid/power port position and direction,
   `canConnect` filtering, dismantling through a shell and through the core, and the
   `isLoaded` cleanup.
2. `oneOperationConsumesHundredSteamIntoOneSpentSteam` — 500 mB STEAM becomes 400 mB + 1 mB
   SPENTSTEAM in one tick, with the 100/1/200 info triple, 200 HE through the flywheel, 300,000
   maxPower and the 4e-6 spin.
3. `flywheelHoldsPowerAndReleasesTheOriginalTarget` — a full tank consumes 1,500 operations
   (150,000 mB), generates 300,000 HE, keeps 285,000 in the flywheel and releases 15,000; the
   second tick follows the geometric 20% consumption.
4. `emptySteamStopsConsumptionAndGeneration` — no operations or power from an empty tank, and no
   generation after an operation once the input is emptied and the flywheel drained.
5. `fullSpentSteamTankStops` — a full output tank blocks conversion; one free mB allows exactly
   one 100 mB operation.
6. `noSpentSteamWithoutInput` — ten ticks with empty STEAM leave the output empty; a non-coolable
   input disables and clears the output tank.
7. `savesAndLoadsOriginalKeys` — the `water`/`steam`/`power` plus
   `lastPowerTarget`/`flywheel_energy`/`maxPower`/`spin` round-trip.
8. `powerPortFeedsPowerNetReceiver` — a real red cable on the rear power port subscribes the core
   once, and the 200 HE buffer is drained into a test receiver through `PowerNet`.
9. `twoPortsOnOneDuctNetSubscribeTheCoreOnce` — two different fluid ports of the same turbine on
   one duct net are kept once as receiver and once as provider (the transceiver contract).
10. `boilerDuctTurbineChain` — a firebox heats a real heat boiler, water becomes steam, six ducts
    carry it into the turbine, and the turbine turns it into spent steam and power
    (160,000 mB in, 32,000 mB consumed, 320 mB spent, 15,000 HE released, 49,000 HE in the
    flywheel).

All ticks are driven directly (`tick()`, `FluidNodespace.tick`, `UniNodespace.tick`); no server
tick event is required.

## Verification

From `port-1.20.1`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 231 required tests passed :)` and `BUILD SUCCESSFUL in 1m 11s`. The tail is saved in
`merge/turbine/TEST_OUTPUT.txt`.

One harness note: the game-test world (`port-1.20.1/run/world`) persists item entities between
runs. The existing press and wood-burner drop tests scan a 4-block AABB and count their machine
item, so repeated runs without deleting `run/world` accumulate drops at the same test positions
and make those pre-existing tests fail. That is a test-world artifact, not a change in this
module; the recorded run used a clean `run/world`.
