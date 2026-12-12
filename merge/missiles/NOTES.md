# Missile stage 1 — normal launch pad and conventional tier 0–2 missiles

## What was ported

| Port file | Original |
|---|---|
| `port/missile/LaunchPadBlock.java` | `com.hbm.blocks.bomb.LaunchPad` |
| `port/missile/LaunchPadPartBlock.java`, `LaunchPadPartEntity.java` | `BlockDummyable` cells + `TileEntityProxyCombo().inventory().power().fluid()` |
| `port/missile/LaunchPadEntity.java` | `TileEntityLaunchPadBase` (594 lines) + `TileEntityLaunchPad` (93) |
| `port/missile/LaunchPadMenu.java`, `LaunchPadScreen.java` | `ContainerLaunchPadLarge`, `GUILaunchPadLarge` |
| `port/missile/MissileItem.java`, `MissileType.java` | `ItemMissile` + `ModItems` missile rows + `EntityMissileTier0/1/2` warhead values |
| `port/missile/MissileEntity.java` | `EntityMissileBaseNT` flight + impact dispatch |
| `port/missile/ClusterBombEntity.java` | `XFactoryCatapult.cluster_submunition` / `LAMBDA_SUBMUNITION` |
| `port/missile/MissileEffects.java` | `ExplosionVNT` standard path, `ExplosionChaos`, `ExplosionLarge` subset |
| `port/missile/SellafieldBlock.java` | `BlockSellafieldSlaked` (test missile target block) |
| `port/missile/MissileRegistration.java` | `ModBlocks`/`ModItems`/entity/menu registration |
| `port/missile/MissileGameTests.java` | 12 contract tests |

`HbmPort.java` is untouched. `MissileRegistration` self-bootstraps from
`FMLConstructModEvent` (fires after mod construction, before the registry events) and also exposes
the requested `register(IEventBus)`; the guard makes a duplicate call a no-op.

## Missile table (original values)

| id | tier | form | fuel | fuel cap | impact |
|---|---|---|---|---|---|
| `missile_test` | TIER0 | MICRO | SOLID | 0 | 50 block sellafield conversion (no explosion) |
| `missile_generic` | TIER1 | V2 | ETHANOL_PEROXIDE | 4,000 | `explodeStandard(15F, 24, false)` |
| `missile_decoy` | TIER1 | V2 | ETHANOL_PEROXIDE | 4,000 | vanilla `newExplosion(4F, false, false)` |
| `missile_incendiary` | TIER1 | V2 | ETHANOL_PEROXIDE | 4,000 | `explodeStandard(15F, 24, true)` |
| `missile_cluster` | TIER1 | V2 | ETHANOL_PEROXIDE | 4,000 | vanilla 5F + 25 submunitions |
| `missile_buster` | TIER1 | V2 | ETHANOL_PEROXIDE | 4,000 | 15 × vanilla 5F, one per block down |
| `missile_strong` | TIER2 | STRONG | KEROSENE_PEROXIDE | 8,000 | `explodeStandard(30F, 32, false)` |
| `missile_incendiary_strong` | TIER2 | STRONG | KEROSENE_PEROXIDE | 8,000 | `explodeStandard(30F, 32, true)` + ignite 25 |
| `missile_cluster_strong` | TIER2 | STRONG | KEROSENE_PEROXIDE | 8,000 | vanilla 15F + 50 submunitions |
| `missile_buster_strong` | TIER2 | STRONG | KEROSENE_PEROXIDE | 8,000 | 20 × vanilla 7.5F, one per block down |

`MissileEffects.damageAt` is the original `EntityProcessorCross` formula
`(int)((knockback² + knockback) / 2 * 8 * size + 1)` with `size = strength * 2 * 2`; the centre
damage is 481 for 15F and 961 for 30F, which the tests pin.

Flight: spawn motion `(0, 2, 0)`, `accelXZ = 1/distance`, `decelY = 2/distance`, speed multiplier
starts at 0 and grows by `clamp(age / 60 * 0.05, 0, 0.05)` up to 4, horizontal thrust while rising,
reverse thrust after apogee, block-only hitscan and the cluster `motionY < -1.5` airburst.

Pellet dust: cluster submunitions use speed 10, life 1,200, gravity 0.025 and the original
`LAMBDA_SUBMUNITION` 7.5F/0.5-range-mod explosion with fixed 50 distance-scaled damage.

## Launch pad

* 3 × 3 footprint: core in the middle, eight `launch_pad_part` cells. Breaking any cell dismantles
  the whole pad; breaking the core drops its inventory. All parts proxy energy/fluid/item
  capabilities to the core (original `TileEntityProxyCombo`).
* Seven slots at the original coordinates: missile, designator, battery, fuel in/out,
  oxidizer in/out. Slot 0 accepts only launchable `MissileItem`s; slots 3/5 accept full
  `FluidContainerItem`s; slots 1/2 reject everything (see deviations).
* 100,000 HE buffer, 75,000 HE launch cost, two 24,000 mB tanks, 100 tick loading delay,
  MISSING/LOADING/READY states, original redstone rising-edge launch.
* Fuel mapping: ETHANOL_PEROXIDE and KEROSENE_PEROXIDE → kerosene/peroxide; KEROSENE_LOXY and
  JETFUEL_LOXY → kerosene/oxygen (see deviations).
* NBT: `power`, `t0_*`, `t1_*`, `delay`, `redstonePower`, `prevRedstonePower`, plus the new
  `targetX`/`targetZ`; inventory uses the standard `Items` tag. Power is also received through the
  ported UNINOS power net and fluid through the ported UNINOS fluid net.

## Deviations and omissions

* **Designator/battery slots are inert.** `IDesignatorItem` and `IBatteryItem` are not ported. The
  target is a pair of block coordinates stored on the pad and edited by two GUI boxes (new
  `PadTargetMessage`); the original read it from the designator in slot 1. Launching is by redstone
  edge or the pad API; there is no designator item.
* **ETHANOL and KEROSENE_REFORM are not registered as `HbmFluid`s.** The existing
  `ChemicalPlantGameTests` explicitly asserts that unported `ETHANOL` stays absent, so the pad uses
  kerosene for the ethanol/jet-fuel side. All fuel enum names, capacities (4,000/8,000/16,000) and
  consumption values remain original.
* **Chunk loading is not ported.** 1.7.10 `ForgeChunkManager` entity tickets do not exist on
  1.20.1; missiles fly only through already-loaded chunks. A 2,400 tick safety lifetime replaces
  the original unbounded in-air life.
* **Rendering is static.** The pad and parts use a flat 3 × 3 `launch_pad` texture model. The
  original `launch_pad_silo.obj`, the 3D missile item renderer and the contrail particle system
  are omitted; the missile spawns a cheap smoke particle every two ticks. No launch sound is
  played (the original `hbm:weapon.missileTakeOff` sound is not in the port). There is no entity
  renderer for the missile or submunition, so they are invisible in flight; this is the intended
  no-op renderer compromise. The GUI is drawn as a plain panel with the original slot coordinates
  instead of the original `gui_launch_pad_large.png` texture.
* **Explosion effects are a faithful subset.** `MissileEffects.standard` ports
  `BlockAllocatorStandard(resolution)`, `BlockProcessorStandard.setNoDrop`, `BlockMutatorFire` and
  `EntityProcessorCross(7.5).withRangeMod(2)` including the 2 × 2 × 2 density sampling. Item
  debris, shrapnel showers, `ExplosionLarge` particles, player-knockback maps, the vanilla
  explosion drop table nuance and the `ExplosionCreator` effects are omitted. Decoy, cluster
  primary and buster stages call `Level.explode(..., TNT)` with the original radius/fire flag.
* **Cluster submunitions are a dedicated entity**, not the full Sedna `BulletConfig`/MK4 stack;
  speed, life, gravity, 7.5F radius, fixed 50 damage and the 25/50 counts are original.
* **Test missile sellafield block** uses one texture for all 13 `char` values; the original picked
  one of thirteen textures. The conversion curve and 50 block radius are original.
* **Not ported:** `missile_micro` and `missile_schrabidium` (nuclear/schrabidium),
  `missile_bhole` (black hole entity), `missile_taint` (taint biome), `missile_emp` and
  `missile_emp_strong` (EMP wave), the tier 3/4 family, `missile_stealth`, anti-ballistic
  missiles, radar, the large/rusted launch pads, custom missile assembly and the missile item
  pools. They need systems outside this stage.
* **Recipes are creative-only.** The original launch pad is an assembly-machine recipe needing
  `ANY_HARDPLASTIC` (not ported); the missile items come from the arc welder/assembly machine and
  need warheads, thrusters and fuel tanks that are not ported. No recipe JSON was invented.
* **Pickaxe tag** is a merge fragment: `merge/missiles/pickaxe.json` lists
  `hbm:launch_pad`, `hbm:launch_pad_part` and `hbm:sellafield_slaked` for the
  `minecraft:mineable/pickaxe` tag. Because the tag is merged outside this slice, the blocks do not
  set `requiresCorrectToolForDrops` in the slice build, so they still drop with any tool.

## Assets

* `textures/item/missile_*.png` copied from the original (including `missile_micro` for
  `missile_test`, which reuses that texture).
* `textures/block/launch_pad.png`, `textures/block/sellafield_slaked.png`.
* Models/blockstates added for `launch_pad`, `launch_pad_part` (9 part variants) and
  `sellafield_slaked` (13 char variants).

## Localisation

`merge/missiles/lang_<code>.json` exists for all ten locales (`en_us`, `de_de`, `fr_fr`, `it_it`,
`ja_jp`, `pl_pl`, `pt_br`, `ru_ru`, `uk_ua`, `zh_cn`). Values are taken from the original
`assets/hbm/lang/*.lang` (`tile.launch_pad`, `tile.sellafield_slaked`, `container.launchPad`, the
missile item names, tier/fuel/description keys). Missing originals fall back to `en_US`; the
`item.missile_test.name` fallback and the new GUI keys are English because they have no original
translation. The port's `item.hbm.*` key style is used for the item names, while the tier/fuel keys
keep the original `item.missile.*` names used by `MissileItem`.

## Tests

`MissileGameTests` (12) checks registration ids, the complete table, the 3 × 3 build/dismantle,
missile acceptance and fuel mapping, the 100 tick sequence and resource consumption, the no
missile/no fuel/below-power/loading-delay refusals, fluid-container loading, NBT round-trips, the
redstone rising edge, a live flight and crater, the VNT damage formula and a centre explosion.
All 750 pre-existing tests stay green: 762 total.
