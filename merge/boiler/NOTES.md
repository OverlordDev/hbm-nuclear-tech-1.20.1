# Copper heat boiler (`machine_boiler`) — 1.20.1 port notes

## What was ported

* `com.hbm.port.machine.boiler`:
  * `BoilerRegistration` — `machine_boiler`, `machine_boiler_part`, item, core and port block
    entity types. Public `register(IEventBus)` entry point.
  * `BoilerModEvents` — `@Mod.EventBusSubscriber` bridge that calls `BoilerRegistration.register`
    from `FMLConstructModEvent`; `HbmPort.java` is untouched as required.
  * `HeatBoilerBlock` — single registered block with `FACING`/`LIT`, dimensions
    {3, 0, 1, 1, 1, 1} and placement offset 1, hardness 5 / resistance 10, pickaxe mineable,
    loot table, blockstate + models + item model. No GUI. Right-click with the fluid identifier
    sets the WATER tank type; only boilable types are accepted.
  * `HeatBoilerPartBlock` — invisible 3 x 4 x 3 shell, world-offset state (DX/DY/DZ) and a `PORT`
    flag. Only the three original port cells create a block entity, so a duct can only connect
    where the original `TileEntityProxyCombo().fluid()` extras were.
  * `HeatBoilerPortEntity` — `IFluidProxy`, resolves to the core; the nodespace identity sets keep
    one subscription per core/net even when several ports touch the same duct net.
  * `HeatBoilerLayout` — dims/offset geometry, `getPorts()` positions (lateral ± and top), and
    the axis-aligned 3 x 4 x 3 box used for placement checks and dismantling.
  * `HeatBoilerEntity` — two `HbmFluidTank`s, `IFluidStandardTransceiver`, heat pull/decay,
    conversion, NBT, `isLoaded` cleanup, `getPorts()`.
  * `HeatBoilerGameTests` — 11 game tests.
* `com.hbm.port.api.fluid.HbmFluids` gained `WATER` (id 3, `0x3333FF`, room temperature) and
  `STEAM` (id 4, `0xE5E5E5`, 100 C). Ids are appended after `FLUE`, so existing NBT is unchanged.
  The other steam types (HOTSTEAM/SUPERHOTSTEAM/ULTRAHOTSTEAM/SPENTSTEAM) were not added.
* `FluidContainerRegistry` documentation refreshed. No code change was needed there: its
  `registerVanillaContainers` already exposes the water bucket (1,000 mB) and water bottle
  (250 mB) as soon as `HbmFluids.WATER` exists. This is covered by a test.

## Values transferred

* `maxHeat = 3,200,000`, `diffusion = 0.1`.
* WATER tank 16,000 mB; STEAM tank derived from water's first heating step:
  `16,000 * 100 / 1 = 1,600,000` mB.
* Heat pull from the block below when it implements `IHeatSource`:
  `diff = source.heat - heat`; `diff == 0` returns without decay; `diff > 0` uses
  `ceil(diff * 0.1)`, capped at `maxHeat - heat`; otherwise
  `heat = max(heat - max(heat / 1000, 1), 0)`.
* Conversion (water selected only): 200 TU per operation, 1 mB water -> 100 mB steam,
  BOILER efficiency 1.0, `ops = min(water / 1, freeSteam / 100, heat / 200)`.
* Ports: `core ± lateral` (lateral = facing rotated clockwise, matching 1.7.10
  `ForgeDirection.getRotation(UP)`) and `core.above(3)`.
* NBT: `water` / `steam` tank prefixes (plus the tank `_max`, `_type`, `_p` sub-keys) and `heat`.

## Deliberate deviations / omissions

* **Explosion on full output is not ported** (task scope). The original `hasExploded` flag, the
  block removal + explosion, the damaged item variant (`item damage 1` on placement) and the
  steel/copper drop replacement are all absent. A full steam tank simply stops conversion.
* **Heat-up from sky/fire** (`TomSaveData`), **muffler**, **audio loop**, **redstone-over-radio**
  and **OpenComputers** values are not ported (task scope).
* **Look-overlay tooltip** (`ILookOverlay.printHook`: TU + tank contents) is omitted because the
  port has no look-overlay system yet.
* **World renderer**: the 1.7.10 boiler is an OBJ model (`models/machines/boiler.obj` with
  `textures/models/machines/boiler.png`), not a cube. The task specified the block textures
  `machine_boiler_base/side/front`, so the port ships a 3 x 4 x 3 block model built from those
  textures instead of the OBJ. The `LIT` blockstate swaps to a lit model.
* The 1.7.10 source tree contains **no `machine_boiler_front_lit.png`**. A pixel-identical copy
  of `machine_boiler_front.png` is shipped under that name so the lit model path exists; the lit
  state is therefore mechanically present but visually identical to the unlit front.
* The original `getAABBExtras` custom collision/highlight box is not ported; the core keeps the
  default 1 x 1 x 1 collision shape while the block model renders the full 3 x 4 x 3 volume.
* **Port dummies**: only the three `getPorts()` cells carry `IFluidProxy` block entities, matching
  the original `makeExtra` + `TileEntityProxyCombo().fluid()` behaviour. The other 32 shells are
  plain invisible blocks with no block entity and cannot be used as fluid connections.
* The heat-pull test uses a real `FireboxEntity` (which implements `IHeatSource`) below the core
  instead of a bespoke fake block entity.
* The conversion test sets 201 TU before a tick because the original update order applies heat
  decay before conversion; 201 - 1 = 200 TU performs exactly one operation.

## Verification

Command, from `port-1.20.1`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 221 required tests passed :)` and `BUILD SUCCESSFUL` (210 pre-existing + 11 boiler
tests). The tail is saved in `TEST_OUTPUT.txt`.

## Lang fragments

`merge/boiler/lang_<code>.json` for de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru,
uk_ua and zh_cn. Values are the original `tile.machine_boiler.name`, `hbmfluid.water` and
`hbmfluid.steam` entries; only missing entries fall back to en_US (`fr_fr` block name, `ja_jp`
water name). The fragments use the port's modern keys (`block.hbm.machine_boiler`,
`hbmfluid.water`, `hbmfluid.steam`). Existing lang JSONs were not modified.
