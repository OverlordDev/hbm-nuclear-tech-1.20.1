# Crates 2: `crate_supply`, `crate_tungsten`, `crate_weapon`, `drone_crate`

## Per-crate table

| ID | Original class | Sound | Hardness | Resistance | Gravity / BE | Slots / GUI | Original mechanics |
| --- | --- | --- | ---: | ---: | --- | --- | --- |
| `crate_supply` | `BlockSupplyCrate` + `TileEntitySupplyCrate` | wood | 1 | 2.5 | no gravity / BE | unbounded item list, no GUI | Non-opaque. Water-equivalent render type (`BlockCanCrate.renderID`) and texture `crate_can`. Harvest by a non-creative player packs the list into the dropped crate item as `slot0..slotN-1` + `amount=list.size()` (empty gaps preserved; an empty crate carries `amount:0`). Placement unpacks `amount` entries. Creative, non-player and non-harvest removal drop nothing (`getItemDropped` was null). Crowbar right click ejects every non-empty list entry with the original `spawnAsEntity` offset/motion, removes the crate and plays `block.crateBreak` at 0.5/1. |
| `crate_tungsten` | `BlockStorageCrate` (tungsten branch) + `TileEntityCrateTungsten` + `ItemBlockStorageCrate` | metal | 7.5 | 300 | no gravity / BE | 27 slots (9 x 3), 176 x 168 GUI (`gui_crate_tungsten.png`, `gui_crate_tungsten_hot.png`) | Requires correct tool. Uses the shared storage-crate held-open/lock/spiders/6 kB-NBT packing. Crate slots at (8 + col*18, 18 + row*18), player rows at (8, 86/104/122), hotbar y = 144. Laser energy sets `heatTimer = 5`; each server tick decrements it and switches the hot block state (hot texture + 5 flame/smoke pairs around the block). Each energy pulse smelts every smeltable slot via furnace recipes, keeping stack size when `result.count * size <= maxStackSize`; `billet_polonium` becomes `billet_yharonite` only when `energy > 10,000,000`. Automation may not extract locked slots, `billet_polonium`, or any stack that has a smelting recipe. Default GUI title key `container.hbm.crateTungsten`. |
| `crate_weapon` | `BlockCrate` | wood | 5 | 10 | falling block / no BE | none | Crowbar draws 1–2 entries with replacement, except `rand.nextInt(100) == 34` (1%) which draws 25. One weighted list: `gun_light_revolver` 10, `gun_maresleg` 7, `gun_heavy_revolver` 5, `gun_greasegun` 5, `gun_liberator` 2, `gun_flaregun` 8, `gun_panzerschreck` 1, `gun_fliegerfaust` 2. Each roll is a single item stack with the original ejection motion and `block.crateBreak` 0.5/1. |
| `drone_crate` | `DroneCrate` + `TileEntityDroneCrate` + `ContainerDroneCrate` + `GUIDroneCrate` | stone (default step sound; original never set one) | 0.1 | 10 | no gravity / BE | 19 slots, 176 x 185 GUI (`gui_crate_drone.png`) | Requires correct tool. 18 item slots (3 rows x 6 cols at (8 + col*18, 17 + row*18)) plus identifier slot 18 at (125, 53); player rows at (8, 103/121/139), hotbar at y = 161. 64,000 mB `HbmFluidTank` starting as `NONE`; slot 18 identifier retypes the tank and voids its fill on a type change, while staying in slot 18. Type button at (151, 16), mode button at (151, 52), 16 x 34 tank gauge above y = 51. NBT keys: `items` (byte `slot`), `name`, `pos` int[3], `mode`, `type`, tank prefix `t` (`t`, `t_max`, `t_type`, `t_p`). Breaking spills all 19 slots and drops the crate itself. Right click opens (sneak passes); a held `hbm:drone_linker` passes. |

## Deviations and skipped parts

- **Weapon pool dependencies:** `gun_liberator` and `gun_flaregun` are not registered in this worktree, so the slice's registry-resolving helper omits them and preserves the relative weights of the six available guns (total 30). Their entries return automatically once those IDs exist. `CrateGameTests` is untouched.
- **Tungsten heat property:** the original stored hot/cold in block metadata 0/1 and overwrote the facing metadata placed by `BlockStorageCrate`; the textures never depended on facing. The port state therefore carries a single `hot` boolean instead of `HORIZONTAL_FACING`.
- **Tungsten laser entry point:** `api.hbm.block.ILaserable` and the fusion core emitter are not ported. `TungstenCrateEntity` implements the slice-local `LaserEnergyTarget` (`addEnergy(Level, BlockPos, long, Direction)`) and exposes `addEnergy(long)`; a future emitter only needs to call it. The original `> 10,000,000` repair of a damaged `crucible` is skipped because 1.7.10 item damage and the crucible weapon are not ported.
- **Drone crate logistics:** `EntityDeliveryDrone`, `ItemDroneLinker`, the drone waypoint/dock blocks and the 1.7.10 look-at overlay are not ported. The crate still stores and exposes the link endpoint (`getPoint()` = block above, `setNextTarget(x, y, z)`, NBT `pos`), the identifier-driven tank and the item/fluid mode flags; actual drone load/unload, `item.unpack` sound, particle line and linker item behaviour are not present. The linker pass check matches the eventual registry ID `hbm:drone_linker`, so no edit is needed when that item lands.
- **Drone crate fluid network:** the original `IFluidStandardTransceiverMK2` + `TilePortShapes.around` port setup is adapted to the port's `IFluidStandardTransceiver`: sending mode exposes only `getFluidAvailable`/`getProviderSpeed` (1,000,000,000 mB/t), receiving mode exposes only `getDemand`/`getReceiverSpeed` (1,000,000,000 mB/t), and connections require the tank's fluid type. `ItemFluidIdentifier` (primary fluid) stands in for the original `IItemFluidIdentifier` family.
- **Drone crate screen tank:** the 1.7.10 fluid texture atlas is not ported, so the tank is drawn as a tinted colour fill (same adaptation as `BarrelScreen`); the tooltip shows fluid internal name and `fill/capacity mB`.
- **Supply crate world data:** the original `TileEntitySupplyCrate.items` list is saved as `items`; the packed item keys are unchanged. No in-slice block places supply-crate contents (the original source, `EntityParachuteCrate`, is outside this slice); tests drive the BE list directly. The render uses the existing conserve-crate OBJ model with the original `crate_can` texture.
- **Creative tabs:** the original missile/machine/consumable tabs do not exist one-to-one in 1.20.1; all four blocks are added to Functional Blocks, like the existing crates.
- **Registry names:** new block entity types use `hbm:supply_crate`, `hbm:tungsten_crate`, `hbm:drone_crate` and the drone menu uses `hbm:drone_crate` (the existing `hbm:storage_crate` entity/menu types are unchanged; tungsten reuses the storage crate menu/screen).
- **Loot tables:** all four blocks get self-drop loot tables with `survives_explosion`, matching the existing crate slice. `crate_supply` overrides `getDrops` to swap that self-drop for the packed item only when a player harvests, reproducing the original custom drop; the weighted supply/weapon/drone contents are hardcoded draw pools like the originals, not loot tables.

## Files changed in existing code

- `CrateLoot`: added `WEAPON` pool/count and a shared `eject` helper (existing pools and counts unchanged).
- `BlockStorageCrate`: removed `final` so `TungstenCrateBlock` can subclass it.
- `CrateEntity`: removed `final`, added a `BlockEntityType` constructor and a `defaultTitle()` hook used by tungsten.
- `CrateMenu`: added the synced `hot` data slot and the 27-slot tungsten layout; existing iron/desh layouts unchanged.
- `CrateScreen`: added the 176 x 168 tungsten screen and hot texture selection; existing iron/desh screens unchanged.

## Merge instructions

1. `com.hbm.port.block.crate.Crate2Registration` self-registers through `@Mod.EventBusSubscriber` + `FMLConstructModEvent`; optionally add `Crate2Registration.register(modBus);` in `HbmPort` (guard makes it a no-op if the self-registration already ran).
2. Merge the ten `merge/crate2/lang_*.json` fragments into `assets/hbm/lang/`. French uses original English for all four names and both container keys; Italian lacks `tile.crate_supply.name`; Polish lacks `tile.crate_supply.name`, `tile.drone_crate.name` and `container.droneCrate`; those fall back to original English.
3. Add `#hbm:crate2_mineable` to the vanilla pickaxe tag (or merge its values: `hbm:crate_tungsten`, `hbm:drone_crate`). The two wood blocks (`crate_supply`, `crate_weapon`) do not require tools.
4. Screen registration for the drone crate is `Crate2Client` (`@Mod.EventBusSubscriber`, client bus, `FMLClientSetupEvent`), registered against `Crate2Registration.DRONE_MENU`; tungsten reuses the existing `CrateScreen`.

## Verification

After deleting `run/world` (and `run/world_nether` / `run/world_the_end`), `.\gradlew.bat build runGameTestServer --console=plain` completed with **All 1714 required tests passed :)** and `BUILD SUCCESSFUL` (7m 44s). The complete clean-world run log is `merge/crate2/TEST_OUTPUT.txt`.

`Crate2GameTests` adds 10 tests, all passing:

1. `weaponCrateMatchesOriginal` — registration, 5/10 wood falling crate, self-drop, exact weapon weights for available IDs and selector weights for absent IDs, 1–2 draws plus the exact `nextInt(100) == 34` 25-draw jackpot, single-item rolls, crowbar opening.
2. `supplyCratePacksOriginalNbt` — registration, 1/2.5 wood non-falling BE crate, unpack of `amount`/`slotN` with gap, world `items` save/load, non-player drop empty, empty `amount:0` pack, player harvest packed drop.
3. `supplyCrateCrowbarDropsContents` — crowbar-only opening, empty gaps skipped, exact ejected stack counts.
4. `tungstenCrateValuesLayoutAndMenu` — registration, 7.5/300 metal tool-requiring crate, 27 slots, `StorageCrateItem`, title key, held-menu layout (crate slots, player rows y=86, hotbar y=144), held-slot lock, held NBT, placement unpack, comparator output.
5. `tungstenCrateHeatingSmeltingAndExtraction` — cold initial state, 5-tick hot timer/state/menu flag, furnace smelting with stack-size preservation, `>=` vs `>` 10,000,000 polonium threshold, automation extraction rules and lock insertion/extraction block.
6. `tungstenCratePacksOnHarvest` — lock/lockMod/spiders/name/slotN unpack, packed harvest item with original NBT keys and name.
7. `droneCrateValuesSlotsAndMenu` — registration, 0.1/10 stone tool-requiring crate, 19 slots, 64,000 mB NONE tank, defaults, above-block link point, title key, 55-slot menu layout at original coordinates, shift-click crate→player, identifier→slot 18, item→slots 0..17.
8. `droneCrateTankIdentifierNbtAndControls` — slot 18 identifier retype/void/retention, synced menu data (type/mode/fill low+high/fluid/colour), type and mode button toggles, send/receive fluid network gating, `pos`/`mode`/`type`/`t*`/`items` NBT round trip.
9. `droneCrateUseAndBreakSpill` — sneak passes, right click consumes, breaking spills all 19 slots including slot 18 and drops the crate itself.
10. `crate2AssetsAndTagArePackaged` — all blockstate/block+item model/loot/PNG/GUI resources present on the classpath and `crate2_mineable` values correct.

All 12 copied PNG/mcmeta files were verified byte-identical to the originals. Client-only rendering was not exercised by the dedicated GameTest server.
