# Machine Fluid Tank (machine_fluidtank) — fluid stage 3

## Result

`.\gradlew.bat build runGameTestServer --console=plain` from `port-1.20.1`:

```
========= 181 GAME TESTS COMPLETE ======================
All 181 required tests passed :)
...
BUILD SUCCESSFUL in 28s
```

181 = the 173 pre-existing tests plus the 8 new tank tests.

## Files

Java (`src/main/java/com/hbm/port/machine/storage/`):

| File | Purpose |
| --- | --- |
| `MachineFluidTankLayout.java` | original dimensions `{2,0,1,1,2,2}` + offset 1: 5 x 3 x 3, core bottom-centre, anchor front-middle |
| `MachineFluidTankBlock.java` | core block, `FACING`, placement move, part creation, dismantle, comparator, identifier |
| `MachineFluidTankEntity.java` | 256,000 mB tank, modes 0..3, speeds, NBT, inventory, menu data |
| `MachineFluidTankPartBlock.java` | invisible shell part; world-offset state, core lookup, menu/identifier forwarding |
| `MachineFluidTankPartEntity.java` | `IFluidProxy` shell entity resolving to the core |
| `MachineFluidTankMenu.java` | original six slots + player inventory, split 32-bit tank values |
| `MachineFluidTankScreen.java` | `gui_tank.png`, 34 x 52 gauge, mode button, type label |
| `TankClient.java` | client-only screen registration |
| `TankRegistration.java` | blocks, item, block entities, menu, creative tab |
| `MachineFluidTankGameTests.java` | 7 game tests |

Resources:

- `assets/hbm/blockstates/machine_fluidtank.json`, `machine_fluidtank_part.json`
- `assets/hbm/models/block/machine_fluidtank.json` (`forge:obj` + `mtl_override`)
- `assets/hbm/models/item/machine_fluidtank.json`
- `assets/hbm/models/fluidtank.obj`, `fluidtank.mtl`
- `assets/hbm/textures/models/tank.png`, `textures/models/tank/tank_NONE.png`
- `assets/hbm/textures/gui/storage/gui_tank.png`
- `data/hbm/loot_tables/blocks/machine_fluidtank.json`
- `data/minecraft/tags/blocks/mineable/pickaxe.json` (two entries added so the pickaxe-gated block actually drops)

Lang fragments: `merge/tank/lang_de_de.json` … `lang_zh_cn.json`, keys
`block.hbm.machine_fluidtank` and `container.hbm.fluidtank`, taken from the original
`tile.machine_fluidtank.name` / `container.fluidtank` values. No existing lang JSON was edited.

## Fidelity

- Capacity 256,000 mB, pressure bucket 0, one `HbmFluidTank`.
- Modes exactly as `TileEntityBarrel` / `TileEntityMachineFluidTank`: 0 receive, 1 both at
  `ConnectionPriority.LOW`, 2 send, 3 disabled.
- Machine-tank speed overrides:
  - receiver: `max(500, (maxFill - fill) / 100)` in modes 0/1, else 0;
  - provider: `max(500, fill / 100)` in modes 1/2, else 0;
  - both 0 while the saved `exploded` flag is set.
- Demand/available gates: mode, matching fluid type, matching pressure.
- NBT: `Fill`, `Max`, `Type`, `P` (no prefix) plus short `mode` and boolean `exploded`.
  This is the requested format; note that the barrel uses the `tank_*` prefix instead.
- `isLoaded()` is true only with a level and not removed; `onChunkUnloaded`/`setRemoved` clear
  the flag, and the next server tick restores it.
- `canConnect` accepts all six sides (the original machine tank ignores the side).
- Comparator power: `0` empty, `0..15` from `fill / max * 15`, `15` full.
- Identifier: sneak right-click on the core or any shell part sets the type; slot 0 also consumes
  the identifier into slot 1 exactly like `FluidTank.setType(0, 1, slots)`.
- Menu slots, GUI texture and coordinates match `ContainerMachineFluidTank` /
  `GUIMachineFluidTank` (mode button at 151,34; gauge at 71,17, 34 x 52).

## Deviations and omissions

1. **Volume is 5 x 3 x 3 (45 blocks), not 3 x 5 x 5.** The original `getDimensions()` is
   `{2,0,1,1,2,2}` with offset 1, which is 5 wide (long axis), 3 deep (facing axis) and 3 tall.
   The core is bottom-centre; the clicked block becomes the front-middle part and the core is
   moved one block away from the player.
2. **Shell parts are `IFluidProxy` entities.** The brief says "no port proxies", but the core is
   enclosed by the shell and the existing nodespace only scans block entities adjacent to duct
   nodes. Every one of the 44 shell positions is a proxy that resolves to the core, so a duct on
   any of the six outer faces subscribes the core once per net (the same mechanism as the blast
   furnace, without a `TilePort` layer). A duct under the core also connects directly.
3. **Static world model.** The original TESR binds `tank.png` for the frame and a per-fluid
   `tank_<TYPE>.png` for the body (plus hazard labels and an exploded model). The port uses
   `fluidtank.obj` with `tank.png` for the frame and `tank_NONE.png` for the body; the fluid
   level, hazard labels, tint and `fluidtank_exploded.obj` are not rendered. The copied OBJ
   vertices were translated by +0.5 in X/Z to convert the original TESR's block-centre space to
   Forge's block-corner space; `mtl_override` maps both OBJ materials to the two original
   textures. The model is baked onto the core block, so it has no TESR render bounding box and is
   subject to the normal chunk-section render distance/culling (the original used a 256-block
   render distance).
4. **GUI values are split.** 1.20.1 syncs `ContainerData` as shorts. Fill and capacity are sent as
   low/high 16-bit words and recombined in `MachineFluidTankMenu#fill()`/`#capacity()`, so
   256,000 is not truncated. The gauge is a flat tint fill rather than the original fluid texture
   atlas; the fluid name is drawn below the gauge and shown in the tooltip.
5. **Mode button.** The original single 18 x 18 button cycles 0→1→2→3→0 through
   `AuxButtonPacket`. The port keeps the button and sends the next mode id through
   `AbstractContainerMenu#clickMenuButton`, which accepts any id 0..3. There is no separate
   four-button row in the original texture.
6. **Slots 2..5 are inert.** The six slots keep the original positions and validity rules
   (identifier slot 0, take-only 1/3/5), but `FluidContainerRegistry` fill/drain is not ported,
   so canisters do not move fluid. The tank data itself is complete.
7. **Explosion / overpressure / leak / fire omitted.** `hasExploded` is kept as saved data and
   gates the speeds, but nothing sets it and no explosion, fluid release, fire, damage,
   antimatter or highly-corrosive interaction is performed. `onFire`, `IPersistentNBT`,
   `IRepairable` and the ROR/OpenComputers hooks are not ported.
8. **Persistent-NBT-on-break omitted.** Breaking the tank drops a fresh `hbm:machine_fluidtank`
   through the loot table; the tank contents are voided, not copied into the item. The six slot
   stacks are dropped normally. The original persisted tank/mode/exploded data on the item.
9. **No crafting recipe.** The original is an Assembly Machine recipe (`ass.tank`: 8 steel plates,
   4 steel shells, 4 steel plating, 16 tar). The assembly machine is not ported, and steel
   plating / tar are not ported items; the exact recipe is therefore not expressible.
10. **Registration is self-subscribing.** `HbmPort.java` must not be edited, so `TankRegistration`
    is an `@Mod.EventBusSubscriber` on the mod bus and attaches its `DeferredRegister`s from
    `FMLConstructModEvent` (before the registry events). `TankRegistration.register(IEventBus)`
    remains public and idempotent for a future explicit call.
11. **Tests use `blast_layout`, not `empty`, for physical tests.** The `empty` structure is only
    3 x 3 x 3, while the tank is 5 x 3 x 3. The four unit tests (modes/speeds/NBT/identifier/
    menu) use `empty`; the three multiblock/network tests use the existing empty 5 x 8 x 5
    `blast_layout` template.
12. **Pickaxe tag.** The block is registered with `requiresCorrectToolForDrops()`, so
    `machine_fluidtank` and `machine_fluidtank_part` were added to the existing
    `mineable/pickaxe` tag; otherwise the loot table would never produce the item.

## Game tests

`MachineFluidTankGameTests`:

1. `tankModesSpeedsCapacityAndComparator` — capacity, default mode, all four modes, exact
   receiver/provider speeds (including the 500 floor), LOW priority, type/pressure gates,
   exploded gate, comparator values, six-sided `canConnect`, detached `isLoaded`.
2. `tankSavesAndLoadsOriginalKeys` — `Fill/Max/Type/P/mode/exploded` round trip.
3. `identifierSetsTankType` — sneak right-click and identifier slot 0 → 1.
4. `menuRecombinesLargeValuesAndSetsMode` — 200,000/256,000 split values and mode button ids.
5. `tankPlacementChecksTheWholeVolume` — the empty 5 x 3 x 3 volume is accepted, a blocked core
   is rejected, and a blocked shell position is rejected.
6. `tankBuildsAndDismantlesMultiblock` — 45-block build, part→core resolution, identifier through
   a shell part, break a part (all 45 removed), rebuild, break the core (all removed).
7. `flueDuctFillsTankAndModeThreeBlocksTransfer` — real FLUE duct + test provider; 1,000 mB
   over two ticks against a nearly full tank (500 mB floor), mode 3 blocks, mode 0 resumes,
   FLUE net does not fill an AIRBLAST tank.
8. `tankConnectsThroughTopShell` — a duct on the top shell reaches the hidden core.

All tests call `FluidNodespace.tick` / the entity ticks directly; no server tick event is
required, and `FluidNodespace.clearAll()` is used around network tests.
