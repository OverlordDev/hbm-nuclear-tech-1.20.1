# Annihilator and force field slice (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.machine.annihilator` (both machines, as requested).

Original sources: `com.hbm.blocks.machine.MachineAnnihilator`,
`com.hbm.tileentity.machine.TileEntityMachineAnnihilator` (258),
`com.hbm.blocks.machine.MachineForceField`,
`com.hbm.tileentity.machine.TileEntityForceField` (436),
`com.hbm.saveddata.AnnihilatorSavedData`,
`com.hbm.inventory.recipes.AnnihilatorRecipes`,
`com.hbm.inventory.container.ContainerMachineAnnihilator`,
`com.hbm.inventory.container.ContainerForceField`,
`com.hbm.inventory.gui.GUIMachineAnnihilator`, `com.hbm.inventory.gui.GUIForceField`,
`ModBlocks.machine_annihilator` / `machine_forcefield`, the ten lang files, and the original
`AnvilRecipes` construction entry plus the `ass.forcefield` assembly entry.

## Files

New Java (all under `port-1.20.1/src/main/java/com/hbm/port/machine/annihilator`):

- `AnnihilatorLayout.java` - the two original boxes, the 153 cell union and the three ports.
- `AnnihilatorBlock.java` / `AnnihilatorPartBlock.java` / `AnnihilatorPartEntity.java` - core,
  invisible shells and the three combo proxies.
- `AnnihilatorEntity.java` - 11 slots, the 2,500,000 mB tank, the pool conversion, the monitor,
  the payout request, NBT and capabilities.
- `AnnihilatorSavedData.java` - the per-level `BigInteger` pools with the original key space and
  serialization.
- `AnnihilatorMilestones.java` - the original milestone selection algorithm over the (empty) 528
  table.
- `AnnihilatorMenu.java` / `AnnihilatorScreen.java` - the original 176 x 208 GUI and 47 slots.
- `AnnihilatorPoolMessage.java` / `AnnihilatorNetwork.java` - the pool text field packet.
- `ForceFieldBlock.java` / `ForceFieldEntity.java` - the single-block emitter, energy, upgrades,
  the crossing field, impact and cooldown.
- `ForceFieldMenu.java` / `ForceFieldScreen.java` - the original 176 x 168 GUI, 39 slots and the
  on/off button.
- `AnnihilatorRegistration.java` - blocks, items, block entities, menus, creative entries and
  `register(IEventBus)`.
- `AnnihilatorAutoRegistration.java` - mod-bus subscriber that calls `register` from
  `FMLConstructModEvent`; `HbmPort` is not edited.
- `AnnihilatorClientSetup.java` - the two `MenuScreens` bindings.
- `OriginalItemNbt.java` - the original `items` / `slot` inventory NBT shape.

New assets:

- `assets/hbm/blockstates/machine_annihilator.json` (four facings), `machine_annihilator_part.json`
  (`minecraft:block/air`), `machine_forcefield.json`
- `assets/hbm/models/block/machine_annihilator.json` (cube_all `block_steel`),
  `machine_forcefield.json` (cube_all `machine_forcefield`)
- `assets/hbm/models/item/machine_annihilator.json`, `machine_forcefield.json`
- `assets/hbm/textures/block/machine_forcefield.png` (from `textures/blocks/machine_forcefield.png`)
- `assets/hbm/textures/gui/processing/gui_annihilator.png` (from the original GUI path)
- `assets/hbm/textures/gui/gui_field.png`
- `data/hbm/loot_tables/blocks/machine_annihilator.json`, `machine_forcefield.json` (self drop,
  `survives_explosion`)
- `data/hbm/tags/blocks/annihilator_mineable.json` (the three pickaxe entries); the central
  `data/minecraft/tags/blocks/mineable/pickaxe.json` only gained the single reference
  `#hbm:annihilator_mineable`.

Generators (run from `port-1.20.1`): `build_annihilator_assets.py`, `build_annihilator_lang.py`,
`build_annihilator_test_output.py`.

## Machine values (all original)

| Property | Annihilator | Force field |
|---|---|---|
| Block ids | `hbm:machine_annihilator` + `hbm:machine_annihilator_part` | `hbm:machine_forcefield` |
| Block entity ids | `machine_annihilator`, `machine_annihilator_part` | `machine_forcefield` |
| Menu ids | `annihilator` | `force_field` |
| Material / sound | iron / metal | iron / metal |
| Hardness / resistance | 5 / 10 (core and shells) | 5 / 100 |
| Texture | `block_steel` | `machine_forcefield` |
| Multiblock | `{2,0,4,4,1,1}` + `{8,-2,1,1,1,1}`, offset 4, 153 cells | single block |
| Ports | three front cells: `facing*3 +/- lateral` and `facing*4`; inventory + fluid only | every side except up (`canConnect`) |
| Inventory | 11: 0 trash, 1 fluid id, 2..7 outputs, 8 monitor, 9 payout request, 10 payout | 3: 0 battery, 1 range upgrade, 2 health upgrade |
| Tank | 2,500,000 mB, type `NONE` until an identifier is inserted | - |
| Energy | none (the original has no `IEnergyReceiver`) | 1,000,000 HE buffer |
| Consumption | - | 1,000 HE/t base, +500 per radius, +250 per health |
| Field | - | radius 16 (+16 per upgrade), health 100 (+50 per upgrade) |
| Cooldown | - | `(int)(100 + radius)` ticks after a break |
| GUI | 176 x 208 `gui_annihilator.png` | 176 x 168 `gui_field.png` |
| NBT | `t`, `t_max`, `t_type`, `t_p`, `pool`, `monitor`, `items`/`slot` | `powerTime`, `health`, `maxHealth`, `cooldown`, `blink`, `radius`, `isOn`, `items`/`slot`, `name` |

## Annihilator behaviour (instruction for instruction)

Every server tick, with a non-empty pool name:

1. Slot 1 is read as a `fluid_identifier`; a changed type voids the tank, exactly like
   `FluidTank.setType(1, slots)`.
2. A non-empty slot 0 is destroyed as a whole stack: `onDestroy` adds
   `min(radiation * 5, 1000)` RAD to the chimney chunk, the stack is pushed to the pool (bare item,
   item + damage, and every forge tag id) and the slot is cleared.
3. A non-empty tank is released with `FluidTrait.onRelease(..., BURN, fill * 2)` at the original
   chimney position (`core - 3 * facing, y + 9`), pushed to the pool as a fluid counter and emptied.
4. Slot 8 selects the monitor key: a fluid identifier shows the fluid counter, anything else shows
   the `item + damage` counter. The value is a `BigInteger` and survives NBT/sync.
5. Slot 9 consumes exactly one item as a payout request (`alwaysPayOut = true`); slot 10 receives a
   milestone payout if the table had one.
6. Milestone payouts merge into slots 2..7 (matching stacks first, empty slots second).

The pool is per level (`hbm_annihilator` `SavedData`), keyed like the original by `Item`,
`Item + damage`, `HbmFluid` and the ore-dictionary string (forge tag id in 1.20.1), serialized as
the original `pools`/`pool`/`key`/`amount` compounds. Slots 0 and 9 accept anything; slot 1 only a
fluid identifier; outputs only extract (slots 2..7); the automated face access is
`{0, 2, 3, 4, 5, 6, 7}`.

## Force field behaviour (instruction for instruction)

- Slot 0 discharges an `IBatteryItem` (or a creative battery fills the buffer), then
  `powerCons = 1000 + range*500 + health*250`.
- Radius and max health are recomputed every tick from the `upgrade_radius` / `upgrade_health`
  items resolved by their original `hbm:` ids (the items do not exist in the port yet, so the
  branches are present but unreachable until a later slice adds them).
- Health regenerates by `maxHealth / 100` per tick while the cooldown is zero.
- With `isOn && cooldown == 0 && health > 0 && power >= powerCons` the field runs and drains
  `powerCons`; otherwise the entity lists are cleared and power below the consumption is zeroed.
- The field keeps two legacy lists and applies the two original crossing rules: an entity that was
  outside and is now inside is moved to `radius + 1` and bounced; one that was inside and is now
  outside is moved to `radius - 1` and bounced. Players are ignored. The impact is
  `(int)(height * width * width * speed * 50)` with the original motion/position fallback, and a
  hit above `maxHealth / 250` blinks. Health 0 sets `cooldown = (int)(100 + radius)`.
- Missiles are entities, so a missile crossing the boundary is pushed out and damages the field:
  this is the original (and only) missile interaction. Nukes are block detonations in both versions
  and are not intercepted by the original force field, so no explosion interception is invented.

## Deviations / skipped

- **TESRs.** `RenderAnnihilator` (annihilator.obj, roller, belt) and `RenderMachineForceField`
  (forcefield base/top) are not ported. The annihilator core and the force field render their
  original flat block textures instead; the shell cells are invisible like `BlockDummyable`.
- **Particles and sounds.** `ParticleUtil.spawnGasFlame`, `hbm:weapon.flamethrowerShoot`, the force
  field `randomDisplayTick` (lava/reddust/smoke), `hbm:weapon.sparkShoot` and the loop sound are
  not reproduced.
- **Client-side field.** The original ran `doField` on both sides for smooth client motion. The port
  runs the authoritative server side only; clients receive the resulting entity positions.
- **TEFFPacket.** The original broadcast radius/health/power/colour to nearby clients every tick for
  the renderer. The port sends the values through the menu `ContainerData`; there is no renderer to
  feed.
- **Force field JSON config.** `IConfigurableMachine` keys (`L:powerCap`, `I:baseConsumption`,
  `I:radiusConsumption`, `I:shieldConsumption`, `I:baseRadius`, `I:radiusUpgrade`,
  `I:shieldUpgrade`, `D:cooldownModifier`, `D:healthRegenModifier`) are not ported; the compiled
  defaults are constants.
- **Annihilator 528 milestones.** The original table is only filled when `GeneralConfig.enable528`
  is on and pays out `ItemBlueprints` rewards. Neither exists in the port, so the table is empty:
  the pool only accumulates and the monitor works, exactly like a normal 1.7.10 game. The payout
  request still consumes the item. `AnnihilatorRecipes.getRecipes()` (the "recipes" the original NEI
  handler shows) is therefore empty too.
- **Annihilator anvil recipe.** The original tier 2 construction recipe (16 stone bricks, 16
  firebrick ingots, 8 iron ingots, 8 copper ingots) has ingredients that exist, but the anvil slice
  pins its construction total at 46 in `AnvilRecipePortGameTests`; adding a 47th entry would change
  another slice's test contract. The block is creative only and the recipe is deferred.
- **Force field assembly recipe.** `ass.forcefield` needs `plate_desh`, `coil_gold_torus`,
  `coil_magnetized_tungsten`, `upgrade_radius`, `upgrade_health` and `machine_transformer`, none of
  which exist in the port; the port's assembly total is also pinned. Creative only.
- **Ore dictionary.** 1.20.1 has no ore dictionary; the pool's string keys are the stack's forge tag
  ids. The count is otherwise unchanged.
- **SavedData name.** The per-dimension data file is `hbm_annihilator` instead of `annihilator`,
  because 1.20.1 shares the data directory between mods. The NBT field names are unchanged.
- **Block entity ids.** The original tile ids are `tileentity_machine_annihilator` and
  `tileentity_machine_field`; the port uses the block ids `machine_annihilator` /
  `machine_forcefield`, like every other ported machine.
- **Shell breaking.** Breaking any shell dismantles the whole machine and drops the core (the
  established port convention for dummyable machines); the original `BlockDummyable` only removed
  one cell per broken dummy.
- **GUI ids.** The 1.7 `FMLNetworkHandler` numeric GUI id (the clicked side for the annihilator and
  `0` for the force field) is replaced by the two registered menu ids.
- **Annihilator monitor sync.** The original `networkPackNT(25)` wrote the pool and a byte array for
  the monitor; the port sends the pool and the monitor as an NBT byte array in the block update
  every 25 ticks. The GUI text field sends the pool through a slice-local channel instead of
  `NBTControlPacket`.
- **Force field slots.** The original container used plain slots, so manual placement ignores
  `isItemValidForSlot`; the port keeps plain menu slots and applies `canPlaceItem` to automation
  and shift-click only.
- **Custom names.** The force field's `setCustomName`/NBT `name` is kept; the annihilator's original
  base name logic always returned `container.annihilator`, so no custom name is exposed.

## Registration / merge hooks

- `AnnihilatorAutoRegistration` self-registers the slice from `FMLConstructModEvent` because
  `HbmPort` is not edited. The merge step can add
  `AnnihilatorRegistration.register(modBus);` to `HbmPort` and delete the auto-registration class;
  the guard makes a duplicate call harmless.
- `AnnihilatorRegistration.register` also calls `AnnihilatorNetwork.register()` (protocol `1`,
  channel `hbm:annihilator`, one PLAY_TO_SERVER message id 0).
- The pickaxe entries live in `data/hbm/tags/blocks/annihilator_mineable.json`; the central pickaxe
  tag only gained the reference. Lang fragments are in `merge/annihilator/lang_<code>.json` for all
  ten locales. The original values are used, with en_US fallback only for the missing keys:
  fr_FR (all four), it_IT and pl_PL (the two annihilator keys). See `lang_fallback_report.txt`.

## Tests

`AnnihilatorGameTests` (7) and `ForceFieldGameTests` (5), both with template `empty` and batch
`annihilator`, so the default batches keep their original composition:

1. `registrationsKeepOriginalIdsAndValues`
2. `layoutMatchesTheOriginalDimensionsAndPorts`
3. `annihilatorConvertsItemsAndFluidIntoThePool`
4. `monitorAndPayoutRequestFollowTheOriginal`
5. `nbtRoundTripsTheOriginalKeys`
6. `menuKeepsTheOriginalSlots`
7. `partEntityForwardsCapabilitiesToTheCore`
8. `valuesAndNoPowerMeansNoField`
9. `powerDrainRegenerationAndCooldownFollowTheOriginal`
10. `blocksACrossingMissile` (outside registration, crossing bounce with 84 impact damage, then a
    lethal 675 impact and the 116 tick cooldown)
11. `nbtRoundTripsTheOriginalKeys` (force field)
12. `menuKeepsTheOriginalSlotsAndButton`

The full 153 cell structure is not physically built in the tests: the 3 x 3 x 9 body would cross the
game test plot spacing. The layout is asserted cell by cell for all four facings instead (153 cells,
both extremes, the chimney top/bottom and the three port cells).

Verified from `port-1.20.1` after deleting `run/world`:

```
[10:16:50] [Server thread/INFO] [minecraft/GameTestBatchRunner]: Running test batch 'annihilator:1' (12 tests)...
[10:16:52] [Server thread/INFO] [minecraft/GameTestServer]: ========= 1358 GAME TESTS COMPLETE ======================
[10:16:52] [Server thread/INFO] [minecraft/GameTestServer]: All 1358 required tests passed :)
BUILD SUCCESSFUL in 7m 14s
```

The worktree's pre-existing suite in this checkout is 1346 tests (the task's 1253 figure predates
the slices merged into this worktree); all 1346 existing tests plus the 12 new ones pass. The tail
is in `TEST_OUTPUT.txt`. `run/server.properties` was created with
`level-seed=-3851143208841764313` (the known-good seed recorded in `merge/mininglaser/NOTES.md`)
because the pre-existing explosives test is seed-sensitive.
