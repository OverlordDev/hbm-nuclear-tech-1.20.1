# Fluid containers (stage 4)

Port of the 1.7.10 fluid container item system and its slot integration:

- `com.hbm.inventory.FluidContainer` / `FluidContainerRegistry`
- `com.hbm.items.machine.ItemFluidTank` (tank, lead tank, barrel, pack) and
  `ItemCanister` (subtype, display name, overlay tint, container item)
- `FluidTank.loadTank` / `unloadTank` and `FluidLoaderStandard` for barrel and machine tank
  slots 2..5
- `ModItems` registrations for `fluid_tank_empty/full`, `fluid_tank_lead_empty/full`,
  `fluid_barrel_empty/full`, `fluid_pack_empty/full`, `canister_empty/full`

Everything is keyed by the internal `HbmFluid`, so adding a fluid to
`com.hbm.port.api.fluid.HbmFluids` automatically adds its container entries. No Forge fluid id
is used anywhere in this slice.

## Registered containers

`FluidContainerRegistry.init()` is called at the end of the item registration and builds the map
from `HbmFluids.all()`, skipping `NONE` exactly like the original loop starting at id 1:

| fluid | universal tank | lead tank | barrel |
|---|---|---|---|
| `AIRBLAST` | 1,000 mB | 1,000 mB | 16,000 mB |
| `FLUE` | 1,000 mB | 1,000 mB | 16,000 mB |
| `NONE` | — | — | — |

`getContainers(fluid)` therefore returns three entries per real fluid. The original also gave
FLUE a `CD_Gastank` entry (`gas_full`/`gas_empty`); the gas tank item is outside this slice and
was not ported, so the entry is absent. The fluid pack and the canister have no
`FluidContainerRegistry` entry in the original either (see deviations).

API: `register(FluidContainer)`, `clearRegistry()`, `getContainers(HbmFluid)`,
`getContainer(HbmFluid, ItemStack)` (empty side, original signature), `getContainer(ItemStack)`
(full or empty, new convenience), `getFluid(ItemStack)` (original `getFluidType`, alias kept),
`getAmount(ItemStack)`, `getFluidContent(ItemStack, HbmFluid)`, `getFullContainer`,
`getEmptyContainer`, `isContainer`, `fillContainer(ItemStack, HbmFluid, int)` and
`drainContainer(ItemStack)`.

Matching follows the original `isItemEqual` intent, extended for NBT subtypes: same item, plus
the same `Fluid` tag for typed prototypes. Custom names and stack counts never affect matching.
`getContainers` returns an empty list for an unknown fluid instead of the original `null`.

## Items

All item ids and stack sizes are the original ones (default 64, the canister and pack included).
The fluid subtype lives in NBT key `Fluid` (the internal `HbmFluid` id), the same key and format
as the typed fluid duct. The item id selects the container kind:

| item | amount used by the registry | texture |
|---|---|---|
| `fluid_tank_empty/full` | 1,000 mB | `fluid_tank` + `fluid_tank_overlay` |
| `fluid_tank_lead_empty/full` | 1,000 mB | `fluid_tank_lead` + `fluid_tank_lead_overlay` |
| `fluid_barrel_empty/full` | 16,000 mB | `fluid_barrel` + `fluid_barrel_overlay` |
| `fluid_pack_empty/full` | not registered (32,000 mB assembly amount) | `fluid_pack` + `fluid_pack_overlay` |
| `canister_empty/full` | not registered (1,000 mB nominal) | `canister_empty` + `canister_overlay` |

Models use `minecraft:item/generated` with `layer0` as the body and `layer1` as the tinted
overlay. `ContainerClientEvents` registers the item colours: layer 0 white, layer 1
`HbmFluid.getColor()` (white for negative colours), like the two render passes of
`ItemFluidTank`. The textures were copied from
`src/main/resources/assets/hbm/textures/items/` to the 1.20.1 `textures/item/` directory.

Display names use the original lang strings: `Universal Fluid Tank: %s`,
`Hazardous Material Tank: %s`, `Fluid Barrel: %s`, `Packaged %s` and, because the original
canister appends instead of formatting, `Canister:` + space + fluid name. The empty items keep
`Empty Universal Fluid Tank`, `Empty Hazardous Material Tank`, `Empty Fluid Barrel`,
`Large Fluid Container` and `Empty Canister`.

`FluidContainerItem` implements the original `setContainerItem(empty)` through
`getCraftingRemainingItem`, returning the matching empty item (tank, lead tank, barrel, pack or
canister). No recipes exist in this stage.

## Barrel and machine tank slots

`FluidContainerSlots` is a direct port of `FluidLoaderStandard` as invoked by
`FluidTank.loadTank(2, 3, slots)` and `unloadTank(4, 5, slots)`; `BarrelEntity.tick()` and
`MachineFluidTankEntity.tick()` call it after the identifier slot, in the original order:

- slot 2 (filled container) drains into the tank and leaves the empty container in slot 3;
- slot 4 (empty container) is filled from the tank and leaves the full container in slot 5;
- one item is processed per tick; the output is placed or merged into a matching stack below its
  max count; a custom display name is copied to the output;
- a transfer that would exceed the tank capacity is not split and does not happen at all;
- a container of another fluid is ignored (the lookup is by the tank's `HbmFluid`);
- a non-zero tank pressure disables the handler, like `FluidLoaderStandard`;
- the block entity is marked changed when a transfer happened; no sound is played.

Right-click behaviour is unchanged: the original barrel and machine tank only open the GUI, and
the fluid identifier sets the type on sneak right-click. No extra transfer-on-use was invented.
`BarrelMenu` needed no slot changes; only the "handlers not ported" comments in the entity/menu
javadocs were updated.

## Deviations / scope notes

1. **Vanilla buckets and bottle are dormant.** The original registers water bucket ↔ bucket
   (1,000 mB), lava bucket ↔ bucket (1,000 mB) and water bottle ↔ glass bottle (250 mB). This
   port's registry has no `WATER` or `LAVA` `HbmFluid` yet, and the task forbids inventing fluid
   types. `registerVanillaContainers()` looks the fluids up by name and registers the entries only
   when they exist, so nothing is registered today and the entries appear automatically once
   `WATER`/`LAVA` are added. The water bottle uses `PotionUtils.setPotion(..., Potions.WATER)`.
2. **Fluid pack is not a container.** In the original, `fluid_pack_full` exists and has creative
   subtypes, but `FluidContainerRegistry` never registers it; the only amount in the source is
   32,000 mB in the assembly-machine pack/unpack recipes (not 4,000). The item pair is ported with
   NBT subtype, model overlay and `Packaged %s` name, but it is neither fillable nor drainable.
3. **Canister has no registered fluid.** `FluidContainerRegistry` only registers a canister for
   fluids with a `CD_Canister` descriptor; none of `NONE`/`AIRBLAST`/`FLUE` has one. The item pair
   is ported with the original name/overlay logic, but no container entry exists today.
4. **Gas tanks are out of scope.** `gas_full`/`gas_empty` (FLUE's `CD_Gastank`) were not ported,
   so FLUE has three entries instead of four.
5. **`fluid_barrel_infinite` is not registered.** It needs `ItemInfiniteFluid`, which belongs to a
   later stage.
6. **No Forge `FluidUtil` bridge.** The internal `HbmFluid` and Forge `Fluid` layers are
   independent in this port (see `com.hbm.port.api.fluid.HbmFluids`), and stage 4 explicitly
   builds the map from `HbmFluids` without an automatic Forge bridge. A capability-based
   fill/drain would need a fluid mapping that the port does not define, so it was not added;
   adding one later must not bypass `FluidContainerRegistry`.
7. **Lead-container gating.** The original marks some fluids as needing a lead tank
   (`needsLeadContainer`). That lives in the unported fluid trait system. All real fluids get the
   lead tank entry (as non-lead fluids do in the original); a future trait-aware registry can
   gate it without changing the API.
8. **Registration wiring.** `HbmPort.java` cannot be edited in this slice. `ContainerRegistration`
   is therefore a `@Mod.EventBusSubscriber` on the mod bus and registers the items from
   `RegisterEvent`, calling `FluidContainerRegistry.init()` when they exist.
   `ContainerRegistration.register(IEventBus)` is still provided in the usual port style and is
   idempotent if the parent adds the call to `HbmPort`.
9. **Lang fragments.** The live 1.20.1 keys are `item.hbm.<item id>` (that is what
   `Item.getDescriptionId` produces); the fragments contain those keys, the original
   `item.<id>.name` keys for traceability/merge compatibility, and the `hbmfluid.none`,
   `hbmfluid.airblast`, `hbmfluid.flue` names used by the display-name argument. Values come from
   the matching original locale file, with `en_US` only where the locale has no entry.
10. `FluidContainerRegistry.getContainer(ItemStack)` is new; the original only had
    `getContainer(FluidType, ItemStack)` (empty side), which is kept with the same semantics.

## Tests

`FluidContainerGameTests` (6 tests, `@GameTestHolder(HbmPort.MOD_ID)`,
`@PrefixGameTestTemplate(false)`, template `empty`):

1. `registryExposesEveryRegisteredFluid` — AIRBLAST/FLUE/NONE lookups, amounts, full/empty
   lookups and three entries per real fluid.
2. `fillAndDrainRoundTripKeepsTypeAndAmount` — tank/lead/barrel fill thresholds, drain copy,
   original stack untouched.
3. `subtypeNbtSurvivesItemStackSave` — `ItemStack.save`/`ItemStack.of` keeps the `Fluid` tag and
   amount.
4. `barrelSlotsDrainAndFillWithCapacityAndTypeRules` — 2→3, 4→5, capacity stop at 16,000 mB and
   wrong-fluid rejection.
5. `machineTankSlotsDrainAndFillWithCapacityAndTypeRules` — same for the 256,000 mB tank.
6. `fullLoopFilledContainerFillsBarrelThenRefillsContainer` — placed barrel, FLUE tank in slot 2
   puts 1,000 mB into the tank, then slot 4 gets the same 1,000 mB back.

Command (from `port-1.20.1`):

```
gradlew.bat build runGameTestServer --console=plain
```

Result: `All 187 required tests passed :)` (181 existing + 6 new), `BUILD SUCCESSFUL`.
The tail is saved in `merge/containers/TEST_OUTPUT.txt`.

## Files

New Java (all under `port-1.20.1/src/main/java/com/hbm/port/fluid/container/`):

- `FluidContainer.java`
- `FluidContainerRegistry.java`
- `FluidContainerItem.java`
- `FluidContainerSlots.java`
- `ContainerRegistration.java`
- `ContainerClientEvents.java`
- `FluidContainerGameTests.java`

Modified:

- `machine/storage/BarrelEntity.java` (tick slots 2..5 + javadoc)
- `machine/storage/MachineFluidTankEntity.java` (tick slots 2..5 + javadoc)
- `machine/storage/MachineFluidTankMenu.java` (javadoc only)

Resources:

- 10 item models in `assets/hbm/models/item/`
- 10 textures in `assets/hbm/textures/item/`

Merge artifacts:

- `merge/containers/lang_<code>.json` for `en_us`, `de_de`, `fr_fr`, `it_it`, `ja_jp`, `pl_pl`,
  `pt_br`, `ru_ru`, `uk_ua`, `zh_cn`
- `merge/containers/TEST_OUTPUT.txt`
- `merge/containers/NOTES.md`
