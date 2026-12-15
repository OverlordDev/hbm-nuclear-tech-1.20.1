# persist1 — persistent machine item NBT (`IPersistentNBT` / `IPersistentInfoProvider`)

Ports the 1.7.10 system in which breaking a machine carries a slice of its state on the
dropped block item under the `persistent` tag, placing the item restores that state, and the
item tooltip shows the stored amounts through `IPersistentInfoProvider`.

## New API (`com.hbm.port.api.persist`, 172 lines)

- `IPersistentNBT` (91 lines) — port of `com.hbm.tileentity.IPersistentNBT`.
  `NBT_PERSISTENT_KEY = "persistent"`; `writePersistentNBT(CompoundTag)` receives the fresh
  drop tag, `readPersistentNBT(CompoundTag)` receives the whole stack tag. The original
  default `getDrops(Block)` is kept as `getPersistentDrops` (one block item, tagged only
  when the written data is non-empty), the static `getDrops(Level, BlockPos, Block)` and
  `restoreData(Level, BlockPos, ItemStack)` (including the original catch-and-print failure
  behaviour) are kept, and `applyToDrops(drops, blockEntity, item)` is the 1.20.1 drop
  entry point used from `Block#getDrops(BlockState, LootParams.Builder)` overrides, since
  1.20.1 drops come from loot tables rather than the removed `Block#getDrops(World,…)` hook.
  `restoreData` is called from `setPlacedBy` at the multiblock **core** position, the
  counterpart of the original `BlockDummyable.onBlockPlacedBy` (core-relative) and the two
  single-block machines (`MachineBattery`, `BlockFluidBarrel`).
- `IPersistentInfoProvider` (24 lines) — port of `com.hbm.blocks.IPersistentInfoProvider`,
  implemented by the blocks. Signature analogue: `(stack, persistentTag, player, list, ext)`
  with `Component` list entries.
- `PersistentInfo` (57 lines) — the original `ItemBlockBase.addInformation` dispatch:
  the provider only runs when the stack tag contains the `persistent` key, plus the shared
  yellow tank line (`<fill>/<max>mB <fluid>`, read from a scratch `HbmFluidTank(NONE, 0)`
  exactly like the original).

**No `HbmPort.java` change is needed**: no new registrations and no event handlers are
introduced. Drops, placement restore and tooltips are overrides on the already-registered
block/BE/item classes, and GameTests are discovered by Forge's `@GameTestHolder` scanning.
No guarded `register(IEventBus)` self-registration is required for this slice.

## Original-implementor migration table

Original sequenced from `rg "IPersistentNBT|IPersistentInfoProvider" src/main/java/com/hbm`
(TE implementors in the first group, block tooltip providers in the second; blocks that only
*call* `IPersistentNBT.getDrops/restoreData` follow their TE row).

### Block entities (`IPersistentNBT`) — all wired

| Original TE | Port BE | Block(s) | Persisted fields (original `writeNBT`/`readNBT`) |
|---|---|---|---|
| `TileEntityMachineBattery` | `BatteryEntity` | `BatteryBlock` (5 capacities) | `persistent{power:long, prevPowerState:long, redLow:short, redHigh:short, priority:int ordinal}` — always written |
| `TileEntityBatteryREDD` | `BatteryReddEntity` | `BatteryReddBlock` (via `BatteryMultiblockBlock`) | `persistent{power:byte[] BigInteger, muffled:boolean}` — always written; redstone config is **not** carried |
| `TileEntityBarrel` | `BarrelEntity` | `BarrelBlock` (steel) + `FluidBarrelBlock` (plastic/corroded/tcalloy/antimatter) | `persistent{tank…: tank/tank_max/tank_type/tank_p, mode:short}` — nothing while fill is 0 |
| `TileEntityMachineBigAssTank` (extends Barrel) | `BigAssTankEntity` | `BigAssTankBlock` | inherited barrel pair |
| `TileEntityMachineOrbus` (extends Barrel) | `OrbusEntity` | `OrbusBlock` | inherited barrel pair |
| `TileEntityMachineBAT9000` (extends Barrel, deprecated) | `BatteryTankEntity` | `BatteryTankBlock` (via `BatteryMultiblockBlock`) | inherited barrel pair |
| `TileEntityMachineFluidTank` (extends Barrel, overrides) | `MachineFluidTankEntity` | `MachineFluidTankBlock` | `persistent{tank…, mode:short, hasExploded:boolean, onFire:boolean}` — nothing while fill 0 and unexploded |
| `TileEntityOilDrillBase` → `…MachineOilWell` | `DerrickEntity` (utility `machine_well`) | `UtilityBlock` | **flat root** `{power:long, t0…, t1…}` — nothing while power 0 and both tanks empty; no `persistent` key |
| `TileEntityOilDrillBase` → `…MachinePumpjack` | `PumpjackEntity` | `PumpjackBlock` | same flat pair, tanks `t0`/`t1` |
| `TileEntityOilDrillBase` → `…MachineFrackingTower` | `FrackingTowerEntity` | `FrackingTowerBlock` | same flat pair, tanks `t0`/`t1`/`t2` (3-tank subclass) |
| `TileEntityMachineRefinery` | `RefineryEntity` | `RefineryBlock` | `persistent{"0"…"4" tanks, hasExploded:boolean, onFire:boolean}` — nothing while all tanks empty and unexploded |
| `TileEntityMachineHydrotreater` | `HydrotreaterEntity` | `HydrotreaterBlock` | `persistent{"0"…"3" tanks}` — nothing while all empty |
| `TileEntityMachineCatalyticReformer` | `ReformerEntity` | `ReformerBlock` | `persistent{"0"…"3" tanks}` — nothing while all empty |
| `TileEntityMachineVacuumDistill` | machines5 `MachineEntity` (vacuum kind) | machines5 `MachineBlock` (height 9) | `persistent{"0"…"4" tanks}` — nothing while all empty |

Tank sub-keys are the original `FluidTank.writeToNBT` scheme kept by `HbmFluidTank`:
`<prefix>`, `<prefix>_max`, `<prefix>_type` (int fluid id), `<prefix>_p` (short pressure).
Only the fields above are carried — never the full TE NBT (inventories travel by the port's
existing `Containers.dropContents` on break, exactly as the original dropped them separately).

### Blocks (`IPersistentInfoProvider`) — wired where the original block implemented it

| Original block | Port block | Persistent tooltip lines (exact original text/format) |
|---|---|---|
| `MachineBattery` | `BatteryBlock` (+ inner `Item`) | gold `Stores up to <short(max)>HE`, `Charge speed: <short(max/200)>HE`, `Discharge speed: <short(max/600)>HE`; yellow `<short(power)>/<short(max)>HE` |
| `MachineBatteryREDD` | `BatteryReddBlock` (via base) | yellow `<%,d BigInteger> HE`, only when `power` key present |
| `MachineBigAssTank9000` | `BatteryTankBlock` (via base) | yellow tank line, prefix `tank` |
| `BlockFluidBarrel` (all barrels) | `BarrelBlock` / `FluidBarrelBlock` | yellow tank line, prefix `tank` |
| `MachineBigAssTank` | `BigAssTankBlock` | yellow tank line, prefix `tank` |
| `MachineOrbus` | `OrbusBlock` | yellow tank line, prefix `tank` |
| `MachineFluidTank` | `MachineFluidTankBlock` | yellow tank line, prefix `tank` |
| `MachineOilWell` / `MachinePumpjack` / `MachineFrackingTower` | `UtilityBlock` (well) / `PumpjackBlock` / `FrackingTowerBlock` | green `<short(power)>HE`, then yellow tank lines `t0`, `t1` — **never displayed** (see deviations) |
| `MachineRefinery` | `RefineryBlock` | five yellow tank lines, prefixes `"0"…"4"` |
| `MachineHydrotreater` | `HydrotreaterBlock` | four yellow tank lines, prefixes `"0"…"3"` |
| `MachineCatalyticReformer` | `ReformerBlock` | four yellow tank lines, prefixes `"0"…"3"` |
| `MachineVacuumDistill` | machines5 `MachineBlock` | none in the original — none added |

In every case the fluid name is a translatable component of the fluid's unlocalized name,
the 1.20.1 counterpart of the original client-side `getLocalizedName()` interpolation.

### Checked and deliberately not wired (original counterpart is not an implementor)

| Machine (port) | Why skipped |
|---|---|
| Deuterium extractor / tower (`DeuteriumExtractorEntity`/`DeuteriumTowerEntity`) | Original TEs implement only energy/fluid/copiable interfaces; the deuterium slice's persistent item was the **big tank** (above). The audit line naming the extractor/tower does not match the original code. |
| Fluid valve family (`FluidValveEntity`, counter valve, pumps, anchors) | Original `TileEntityFluidValve`/`TileEntityPipeBaseNT` family has no `IPersistentNBT`; no original block provider either. |
| Industrial boiler (`IndustrialBoilerEntity`, `TileEntityHeatBoilerIndustrial`) | No persistent interface in the original; its tanks survive only in TE NBT. |
| Precision assembler (`PrecAssEntity`) | `TileEntityMachinePrecAss` has no persistent interface and `MachinePrecAss` no provider/drops hook. |
| Battery socket (`BatterySocketEntity`) | `TileEntityBatterySocket` extends `TileEntityBatteryBase` without `IPersistentNBT` (only the REDD subclass adds it). Shared-base wiring guards on `instanceof IPersistentNBT`, so the socket stays plain. |
| Storage drum (`machine_storage_drum`, machines7) | `TileEntityStorageDrum` is not an implementor. |
| Solar/fusion/RBMK boilers, oil cracker/fraction/liquefactor/solidifier, combination oven, large turbine | No original implementor in their TE lineage. |
| `wand_loot` (`WandLootEntity`) | Original `TileEntityWandLoot.replace()` places a **fresh** stack with no tag; persistent state was never carried through wand-loot replacement. |
| Bobmazon / crates | Original offers and crate contents are freshly generated stacks; no persistent preservation exists to port. |

`nonPersistentMachinesHaveNoPersistentTag` asserts the plain-drop behaviour for the
extractor, tower, fluid valve, industrial boiler, precass, socket and storage drum.

## Deviations and exact-semantics notes

1. **Barrel mode bug preserved.** `TileEntityBarrel.readNBT` reads mode from the key
   `"nbt"` that `writeNBT` never writes, so every barrel-family restore (steel/plastic/…,
   big tank, orbus, BAT9000) resets the mode to 0. This is replicated and asserted;
   `TileEntityMachineFluidTank.readNBT` reads `"mode"` correctly and is replicated as such.
2. **Oil-drill flat tags and the dead tooltip gate.** `TileEntityOilDrillBase.writeNBT`
   writes `power`/`t{i}` at the stack-tag root instead of under `persistent`, while
   `ItemBlockBase` only calls the info provider when a `persistent` key exists. The
   oil-well/pumpjack/fracking tooltip lines therefore never displayed in 1.7.10, and do
   not display in the port either (asserted). Restoring still works because
   `restoreData` passes the whole stack tag.
3. **Hydrotreater / catalytic reformer / vacuum distill drops.** Their TEs have always
   implemented `writeNBT`/`readNBT` and placement restores via `BlockDummyable`, but the
   original blocks never overrode `getDrops` (hydrotreater/reformer) or had any
   provider/drops hook (vacuum distill), so the write side was dead code. The port wires
   the drop side as well so the TE contract is actually reachable in 1.20.1; the
   persisted fields are unchanged. This is the one deliberate behaviour addition.
4. **Battery capacity tooltip now gated.** The port previously showed the three gold
   capacity lines on every battery item. In the original they live inside the persistent
   provider method, so an untagged battery item shows nothing. The port now gates all
   four lines on the `persistent` tag (asserted both ways).
5. **Fields with no port counterpart.** REDD `muffled` (audio/muffler state is not ported
   for that machine) is written `false` and ignored on read, keeping the tag shape exact.
   `onFire` is written `false` for the fluid tank and refinery and ignored on read (their
   explosion/fire systems are not ported; `hasExploded` is carried for the fluid tank,
   which has the flag). Battery priority read guards out-of-range ordinals to `LOW`
   instead of the original direct indexing; REDD power read tolerates a missing key.
6. **Machines5 vacuum and derrick tag migration.** The port previously used a bespoke
   item-root `tanks` sub-tag (vacuum distill) and vanilla `BlockEntityTag` loot copying
   (`machine_well`, `machine_orbus` root keys). All three now use the original persistent
   structure only; the `tanks`/`BlockEntityTag` copies were removed from the loot tables
   (`machine_orbus.json`, `machine_well.json`) and from `MachineBlock`'s drops/placement.
7. **Break paths.** Survival breaks and any other loot-mediated destruction
   (`destroyBlock(true)`, explosions passing `survives_explosion`) carry the tag through
   `getDrops`; creative breaks drop no block item at all (asserted), matching the
   original `onBlockHarvested` creative suppression (inventory dumping on break is the
   port's pre-existing `onRemove` behaviour, unchanged). Pistons cannot move these
   block-entity blocks under vanilla rules in either version. Creative pick-block returns
   a fresh item without persistent data, as in the original; no `getCloneItemStack`
   override was added.

## Test updates

- `UtilityGameTests.derrickUsesWorldTimeAndDeposits`: the derrick drop assertion now
  restores through `IPersistentNBT.readPersistentNBT(drop.getTag())` instead of loading
  the removed `BlockEntityTag`. All original assertions (fills, types, power) are kept.
- `Machines5GameTests.machines5RefineryPorts` is **unchanged** and still passes: it
  asserts restored fill/pressure through `getDrops` + `setPlacedBy`, now via the
  `persistent` tag instead of the bespoke `tanks` tag.
- `TanksGameTests.tanksTechnetiumPersistence` is unchanged and still passes, including
  its mode-0-after-restore assertion (the preserved barrel bug).
- No recipe/item/block counts changed; no existing test was weakened.

## GameTests (`PersistGameTests`, batch `persist1`, 11 tests)

1. `batteryPersistentDropRestoresExactState` — exact key set/types/values, root tag shape,
   `setPlacedBy` restore of power/prev/redLow/redHigh/priority.
2. `batteryTooltipLinesExactAndGated` — the original four lines; untagged item shows none.
3. `fensuPersistentDropAndTooltip` — BigInteger byte-array round-trip, only
   `power`/`muffled` carried, formatted tooltip line.
4. `barrelFamilyDropsAndModeReadBug` — steel barrel (incl. pressure), empty-barrel no-tag,
   BAT9000, plastic `FluidBarrelBlock` inheritance.
5. `fluidTankPersistentDropRestoresModeAndExploded` — correct mode key, flags, empty case.
6. `bigAssAndOrbusDrops` — big tank matrix case, orbus root-key absence, orbus
   `setPlacedBy` restore.
7. `numberedTankMachinesMatrix` — hydrotreater (4), catalytic reformer (4), refinery (5 +
   flags), vacuum distill (5, `persistent` key, no legacy `tanks` root).
8. `oilDrillsFlatDropsAndDeadTooltip` — pumpjack/fracking/derrick flat keys, restores,
   empty case, gated-off tooltip.
9. `tankTooltipLinesExact` — barrel, hydrotreater (×4) and refinery (×5) component-exact
   tank lines.
10. `creativeBreakDropsNothingSurvivalDropsTag` — creative mock-player break drops
    nothing; survival `destroyBlock` drops the tagged item entity.
11. `nonPersistentMachinesHaveNoPersistentTag` — extractor, tower, fluid valve, industrial
    boiler, precass, battery socket, storage drum remain plain.

## Language fragments

No new lang keys: every tooltip line is a literal in the original code as well, and the
fluid names reuse the existing `hbmfluid.*` keys. `merge/persist1/lang_<code>.json` for
all ten locales (`de_de en_us fr_fr it_it ja_jp pl_pl pt_br ru_ru uk_ua zh_cn`) are
therefore empty objects. No new items, hence no new textures.

## Verification

`.\gradlew.bat build runGameTestServer --console=plain` after deleting `run/world`:
**2289 tests, all passed** (batch `persist1:1` = 11 tests), `BUILD SUCCESSFUL`.
Full log in `TEST_OUTPUT.txt`. An earlier run failed only the two new tests above on a
pressure assertion in the test helper itself; no pre-existing test failed in either run.
A final import-only tidy of `FrackingTowerBlock` (unused import removal/reorder)
post-dates the logged run and recompiles clean.
