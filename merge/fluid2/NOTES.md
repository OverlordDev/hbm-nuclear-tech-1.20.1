# Fluid stage 2 — steel barrel + blast furnace fluid integration

Worktree: `C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-fluid2`
Port: `port-1.20.1` (Minecraft 1.20.1 / Forge 47.4.29, Java 17)

## What was ported

### Steel barrel (`com.hbm.port.machine.storage`)
* `BarrelRegistration` registers `hbm:barrel_steel` (block + block item + block entity + menu),
  `hbm:fluid_identifier`, and the `hbm:barrel` menu. `HbmPort.java` is not edited; the class
  self-registers through `@Mod.EventBusSubscriber(bus = MOD)` because Forge loads that class
  during mod construction, so the static initialiser attaches the deferred registers before the
  registry events. `BarrelRegistration.register(IEventBus)` is public and idempotent for a future
  `HbmPort` hook.
* `BarrelEntity` ports `TileEntityBarrel`: `HbmFluidTank` of 16,000 mB, modes
  0 receive-only (default), 1 both at `ConnectionPriority.LOW`, 2 send-only, 3 disabled. The
  original demand/availability gates (mode, pressure, exact type) and speeds
  (1,000,000,000 mB/t) are kept, as are the comparator formula and the item slot 0 → 1 identifier
  consumption of `FluidTank.setType(0, 1, slots)`.
* Save/load uses the original single-tank keys (`tank`, `tank_max`, `tank_type`, `tank_p`) plus
  the short `mode`; the item inventory is saved with `ContainerHelper`.
* `BarrelBlock` keeps the 12/16 × 1 × 12/16 shape, sneak-with-identifier type change (yellow
  "Changed type to X!" message) and GUI opening on any other right click. Comparator output is
  wired through `getAnalogOutputSignal`.
* `BarrelMenu` / `BarrelScreen` use the original 176 × 166 `gui_barrel.png`, the six slot
  coordinates (8/35/125, 17/53), the mode button at (151, 34) and the 34 × 52 tank gauge at
  (71, 17). The mode button cycles modes server-side through `clickMenuButton`.
* Recipes/assets: `data/hbm/recipes/barrel_steel.json` is the original CraftingManager recipe
  (6 × `forge:plates/steel`, 2 × `forge:ingots/steel`), blockstate/model/item model, block loot
  table, `minecraft:mineable/pickaxe` entry, `textures/block/barrel_steel.png`,
  `textures/gui/storage/gui_barrel.png`. The barrel is added to FUNCTIONAL_BLOCKS.

### Fluid identifier
* `ItemFluidIdentifier` ports `ItemFluidIDMulti`'s data model: primary/secondary fluid in the item
  NBT under the original `fluid1` / `fluid2` integer keys; `NONE` when absent.
* Plain use in air swaps primary/secondary and plays the original `random.orb` sound (ported as
  `EXPERIENCE_ORB_PICKUP`, 0.25/1.25) and reports the new primary; shift use advances the primary
  through the registered fluids. Sneak right click on the barrel sets the tank type, matching
  `BlockFluidBarrel.onBlockActivated`.
* Item id `hbm:fluid_identifier`, texture `textures/item/fluid_identifier.png`, item model,
  TOOLS_AND_UTILITIES creative tab entry.

### Fluid proxy and nodespace
* `com.hbm.port.fluid.IFluidProxy#getFluidCore()` is the fluid counterpart of `IEnergyProxy`.
* `BlastFurnacePortEntity` implements it and resolves the port part to
  `BlastFurnacePartBlock.core(...)`; its capability forwarding is unchanged.
* `FluidNodespace.refreshHandlers` resolves a neighbour through `IFluidProxy` before the
  `isLoaded`/`canConnect` checks and adds the core to identity sets, so all seven port parts of
  the furnace subscribe the core exactly once per net. This is the 1.20 equivalent of the
  original per-tank `TilePort` node group that covered all seven `BlastFurnaceLayout.ports`
  positions; no second subscription is possible.

### Blast furnace
* `BlastFurnaceProcess` now owns the two `HbmFluidTank`s (AIRBLAST 4,000 at pressure 0, FLUE 1,000
  at pressure 0) as the single storage source; `air()`/`flue()`/`fillAir`/`drainFlue`, the speed
  bonus, the 5 %/t air decay and the flue overflow all read/write those tanks.
* `BlastFurnaceEntity` implements `IFluidStandardTransceiver`: receiving tank = air, sending tank
  = flue, `getProviderSpeed = max(flueFill * 50 / 1000, 8)` mB/t. `isLoaded()` follows the port
  removal state. The Forge capability path still uses the unchanged `BlastFurnaceFluidHandler`
  adapter over the same process, so the MaterialGameTests contract (capacity, SIMULATE/EXECUTE,
  drain) is byte-for-byte unchanged in observable behaviour.
* `BlastFurnacePortEntity` + `FluidNodespace` make one AIRBLAST in-port and one FLUE out-port over
  the seven port positions, one subscription per tank/net.

### Language fragments
`merge/fluid2/lang_<code>.json` for `de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru,
uk_ua, zh_cn` with:
* `block.hbm.barrel_steel` ← original `tile.barrel_steel.name`
* `container.hbm.barrel` ← original `container.barrel`
* `item.hbm.fluid_identifier` ← original `item.fluid_identifier.name`

Values are the original 1.7.10 translations. `fr_FR.lang` has no barrel entries, so only those
two keys fall back to en_US; every other key is the locale's own value. Existing lang JSONs were
not touched.

## Deviations / not ported
* **Barrel model**: the 1.7.10 ISBRH/TESR model with dynamic connector arms, hazard diamond and
  fluid-level rendering is replaced by a static 12 × 16 × 12 cube over `barrel_steel.png`. The
  texture, shape and collision box are the originals.
* **Barrel GUI fluid rendering**: the tank is a colour fill using `HbmFluid#getColor` because the
  port has no fluid texture atlas yet. The frame, mode button and layout are original.
* **Container fill/drain**: `FluidContainerRegistry` and the `FluidLoadingHandler` chain are not
  ported, so slots 2..5 keep their original GUI positions but are inert; the barrel is filled by
  the fluid network and retyped by the identifier. `canPlaceItemThroughFace`/`canTake...` keep the
  original sided slot ranges for future container handlers.
* **Persistent block item**: `IPersistentNBT` is not ported, so breaking the barrel drops its item
  and inventory but loses the stored fluid (the original kept the tank in the dropped item).
* **Fluid traits**: antimatter explosion, hot/corrosive checks, steel → corroded conversion and the
  Tom firestorm interaction are not ported (the trait system is out of scope).
* **OpenComputers / ROR**: the OC component and redstone-over-radio functions of
  `TileEntityBarrel` are not ported.
* **Identifier GUI**: `GUIScreenFluid` is not ported. Primary/secondary swapping (plain use) is
  the original behaviour; shift use cycling is the documented stand-in for selecting a fluid in
  the GUI. The item is intentionally inert on the blast furnace and its ports: the original
  `TileEntityMachineBlastFurnace` implements `IFluidCopiable` but returns `null` from
  `getTankToPaste()`, so there is no faithful tank to retype and the fixed AIRBLAST/FLUE tanks are
  left alone.
* **Barrel subscription**: the barrel subscribes as a direct adjacent block entity (no small port
  block); the original `TilePortShapes.around` port group is only an adjacency mechanism and the
  result is the same one subscription per face.
* `BlastFurnaceEntity.canConnect` keeps the original permissive default (`true`); the standard
  transceiver tank filters (`getDemand`/`getFluidAvailable`) already prevent cross-type transfer.

## Tests
`BarrelGameTests` (5): modes/speeds/capacity/comparator, save-load with original keys, identifier
sets the type and is consumed by slot 0, identifier swap/cycle NBT, barrel receive + mode gate
through a real duct.
`BlastFurnaceFluidGameTests` (3): two port parts resolve to one core subscription, blast air
enters through a port, and flue gas produced by the furnace flows through a FLUE duct into the
barrel (1,000 mB, no AIRBLAST mixing), stops when the duct is broken and resumes when it is
replaced.

All 172 tests pass (the 164 pre-existing tests are unchanged).

Command: `.\gradlew.bat build runGameTestServer --console=plain`
Tail: `merge/fluid2/TEST_OUTPUT.txt`
