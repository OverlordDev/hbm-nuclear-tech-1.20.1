# Missile stage 3 — tier 3 conventional missiles, large/rusted launch pads, designators

Slice: `com.hbm.port.missile` in `port-1.20.1`. Worktree: `wt-missile3`.
Original sources read: `com.hbm.entity.missile.EntityMissileTier3/BaseNT`, `com.hbm.items.weapon.ItemMissile`,
`com.hbm.blocks.bomb.LaunchPadLarge/LaunchPadRusted/LaunchPad`, `com.hbm.tileentity.bomb.TileEntityLaunchPadBase/
LaunchPadLarge/LaunchPadRusted/LaunchPad`, `com.hbm.items.tool.ItemDesingator/ItemDesingatorRange/
ItemDesingatorManual`, `com.hbm.explosion.ExplosionNT/ExplosionChaos/ExplosionLarge`,
`com.hbm.inventory.recipes.ArcWelderRecipes`, `com.hbm.inventory.container.ContainerLaunchPadRusted`,
`com.hbm.inventory.gui.GUILaunchPadRusted`, `com.hbm.blocks.ModBlocks`, `com.hbm.items.ModItems`,
`assets/hbm/lang/*.lang`.

Nothing outside `com.hbm.port.missile` and the new resources was edited: `HbmPort`, `MaterialGameTests`,
every existing lang JSON and every original 1.7.10 source are untouched. Verified with `git status`.

## Test result

```
[01:34:21] [Server thread/INFO] [minecraft/GameTestServer]: 859 tests are now running!
[01:35:00] [Server thread/INFO] [minecraft/GameTestServer]: ========= 859 GAME TESTS COMPLETE ======================
[01:35:00] [Server thread/INFO] [minecraft/GameTestServer]: All 859 required tests passed :)
BUILD SUCCESSFUL in 1m 32s
```

Command: `.\gradlew.bat build runGameTestServer --console=plain` from `port-1.20.1` with `run/` deleted first.
859 = the pre-existing 848 + the 11 new tests in `Missile3GameTests`. Tail saved in `TEST_OUTPUT.txt`.

## Tier 3 missiles

All four are `new ItemMissile(MissileFormFactor.HUGE, MissileTier.TIER3)` in the original: `HUGE` default fuel
`KEROSENE_LOXY`, capacity 12,000 mB, `setMaxStackSize(1)`, missile creative tab. The port keeps every value.

| id | original entity | effect | strength | resolution | fire | count | extra | debris | rare drop |
|---|---|---|---|---|---|---|---|---|---|
| `missile_burst` | `EntityMissileBurst` | `explodeStandard` | 50F | 48 | false | 0 | `composeEffectLarge` (client particles, not ported) | plate_steel ×16, plate_titanium ×10, thruster_large ×1 | `warhead_generic_large` |
| `missile_inferno` | `EntityMissileInferno` | `explodeStandard` | 50F | 48 | true | 0 | `igniteAllBlocks(10)` + `igniteFlammableBlocks(25)` | same | `warhead_incendiary_large` |
| `missile_rain` | `EntityMissileRain` | vanilla `createExplosion` + `ExplosionChaos.cluster` | 25F | – | true | 100 submunitions | `isCluster = true`, `cluster()` re-runs the impact | same | `warhead_cluster_large` |
| `missile_drill` | `EntityMissileDrill` | 30 × `ExplosionNT(10F)` | 10F | 16 (`ExplosionNT` default) | – | 30 stages, one per block down | `ExAttrib.ERRODE` (60% concrete erosion), no `ExplosionCreator`/shrapnel | same | `warhead_buster_large` |

Implementation:

* `Missile3Type` — the four rows, `Missile3Type.FUEL_CAP = 12_000`, lazy `debris()`/`rareDrop()` (the items do not
  exist while the enum class initialises).
* `MissileProfile` — the union of the original `ItemMissile` metadata and the `EntityMissileBaseNT` warhead values.
  `MissileType` (tier 0..2, untouched table) and `Missile3Type` both implement it.
* `MissileProfiles` — ordered union used as the entity data-watcher/NBT index. Tier 0..2 keep their enum ordinals, so
  old `missile` NBT values stay valid; tier 3 follows at index 10..13.
* `MissileEntity` — one entity type for all warheads, dispatch on the profile. `killMissile()` now reproduces
  `ExplosionLarge.spawnMissileDebris` (per stack `rand.nextInt(size+1)` items, rare drop 1/10, original motion).
* `MissileEffects` — added `igniteAll`, `drill` (`ExplosionNT` ray grid + `errosion` map of
  concrete/concrete_smooth/brick_concrete/brick_concrete_broken → gravel/broken) and `missileDebris`.
* `MissileItem` — carries the profile; the tier 0..2 `missileType` field is still there (existing tests read it). A
  third constructor builds the inert documentation item (`missile_doomsday_rusted`): tier 4 line + red
  "Not launchable!", no profile, so no pad accepts it.

## Launch pads

| | `launch_pad` (existing) | `launch_pad_large` (new) | `launch_pad_rusted` (new) |
|---|---|---|---|
| original class | `LaunchPad` | `LaunchPadLarge` | `LaunchPadRusted` |
| dimensions / footprint | `{0,0,1,1,1,1}`, 3 × 3 | `{0,0,4,4,4,4}`, 9 × 9 = 81 cells (core + 80 parts, the eight `makeExtra` cells among them) | `{0,0,1,1,1,1}`, 3 × 3 |
| offset | 1 | 4 | 1 |
| texture | `launch_pad` | `block_steel` | `block_rust` |
| slots | 7 (missile, designator, battery, fuel in/out, oxidizer in/out) | 7 (same) | 4 (released missile, launch code, launch key, designator) |
| energy | 100,000 HE buffer, 75,000 per launch | 100,000 HE buffer, 75,000 per launch, erector gated on `power >= 75,000` | none |
| fuel | two 24,000 mB tanks | two 24,000 mB tanks | none |
| launch offset | 1 | **2** | n/a |
| readiness | `delay <= 0` after 100 ticks | `erected && readyToLoad` from the erector/lift machine | `missileLoaded` + code + key + designator |
| timer | 100 tick loading delay | `delay = 20` phase timer, erector 1.5/tick, lift 0.025/tick, halved for `HUGE`/`ATLAS` | none |
| GUI | `LaunchPadMenu`/`LaunchPadScreen` (reused) | `LaunchPadMenu`/`LaunchPadScreen` (reused) | `LaunchPadRustedMenu`/`LaunchPadRustedScreen` (176 × 236, slots 26/72, 116/45, 134/45, 26/99) |
| NBT | `power`, `t0/t1`, `delay`, `targetX/Z`, `redstonePower*` | plus `erected`, `readyToLoad`, `lift`, `erector`, `formFactor` | `missileLoaded`, `redstonePower`, `prevRedstonePower`, items |

The large pad's erector machine is a literal port, including the dead original comparison `if(erector == 1F)` in the
lift-extension branch (documented in the class, behaviour identical). `finalizeLaunch` clears `erected` and does not
re-arm a delay, exactly like the original. `redstone` is a rising edge on a signal sampled from the core and all 80
cells.

The rusted pad keeps its complete original gate; `launch()` returns `MISSING_COMPONENT` for every failing branch
(original `BombReturnCode.ERROR_MISSING_COMPONENT`) and `PAYLOAD_NOT_PORTED` when the gate passes, because the payload
is the tier 4 `EntityMissileDoomsdayRusted` that this stage explicitly excludes. Nothing is consumed in that case. The
release control clears `missileLoaded` (the original also placed the unregistered `missile_doomsday_rusted` in slot 0).
`missileLoaded` was only ever set by the silo worldgen in the original; the port exposes
`LaunchPadRustedEntity.setMissileLoaded(boolean)` for the same purpose.

Footprints are materialised the way the existing normal pad is: one core block plus N `PadPartBlock` cells whose
`part` index encodes the offset (`PadPartBlock.offsetX/offsetZ`, 80 cells for the 9 × 9, 8 for the 3 × 3). Every
large-pad cell carries a `PadPartEntity` proxy (energy/fluid/item + nodespace forwarding), the counterpart of the
original `TileEntityProxyCombo`; the rusted cells have no proxy, matching `createNewTileEntity` returning `null` there.
Breaking any cell dismantles the pad; placement fails and returns the item when a cell is obstructed.

## Designators

| id | original | behaviour | NBT |
|---|---|---|---|
| `designator` | `ItemDesingator` | click a block: store its X/Z, chat "Position set!" | `xCoord`, `zCoord` |
| `designator_range` | `ItemDesingatorRange` | right click: 300 block ray trace (`Library.rayTrace(player, 300, 1)`), store the hit block | same |
| `designator_manual` | `ItemDesingatorManual` | right click opens the coordinate screen, values sent by packet | same |

All three refuse to target a pad core (the click falls through to the pad GUI), have no cooldown and no durability —
the originals have neither, so none was invented. Tooltips reproduce the original English lines.

Linking: the pad's designator slot now accepts `Designator` items (the previous slice left it inert). A ready
designator overrides the pad's stored target in `launchFromTarget()`; without one the stored pair is used (the
existing GUI-based behaviour, kept so the tier 0..2 tests stay valid). The normal and large pads both behave this way;
the rusted pad requires a ready designator in slot 3, as in the original.

Packets (`MissileNetwork`, protocol `1`, all `PLAY_TO_SERVER`, all server-authoritative):

* `PadTargetMessage` (id 0) — pad GUI target box; validates the open menu, the distance and the container type
  through `PadTargetHolder`.
* `DesignatorTargetMessage` (id 1) — manual designator; the server resolves the designator in the player's own hands,
  writes the tags and echoes the stack with `ClientboundContainerSetSlotPacket(-2, ...)`. No slot or item id is taken
  from the client.
* `PadReleaseMessage` (id 2) — rusted pad release hotspot; no payload, validated against the open menu and distance.

Click-based designators need no packet: `useOn`/`use` run on the server, write the tag there and push the changed
held stack to its owner (main hand slot or offhand slot 40).

## Recipes

**Creative-only, no recipes added.** Evidence:

* The four tier 3 missiles were arc welder recipes in the original
  (`warhead_*_large` + `fuel_tank_medium` ×2 + `thruster_medium` ×4, 300 ticks, 25,000 HE/tick). `thruster_medium` is
  not registered in the port, and `ArcWelderGameTests.skippedRecipesAndItemsAreAbsent` pins the arc welder recipe
  count at exactly 10, so adding the four entries would break an existing contract test. Requirement: recipes only
  when all ingredients exist.
* `launch_pad_large` was an assembly-machine recipe needing `STEEL.plateCast()` and 24 × `steel_scaffold`; neither the
  cast steel plate item nor the `steel_scaffold` block exists in the port and the assembly recipe set is a data pack
  owned by another slice.
* `launch_pad_rusted` and the three designators have no recipe at all in the original (rusted pads come from the silo
  worldgen; designators are craft-less).

All new items are therefore registered in the creative tabs (COMBAT: missiles + designators + damaged doomsday;
FUNCTIONAL_BLOCKS: both pads; INGREDIENTS: warheads, thruster_large, launch code and key).

## Deviations, all deliberate

1. **Tier 4 payload not ported.** Rusted pad launch stops at `PAYLOAD_NOT_PORTED`; `missile_doomsday_rusted` is an
   inert item (tier 4 tooltip, not launchable) used only by the release/inspection flow.
2. **No 3D renderers, OBJ models, item renderers or animations.** Pads are flat cube models (`block_steel` /
   `block_rust`), parts are invisible cells, missiles use generated item sprites. The large pad's `lift`/`erector`
   floats are still simulated and saved server-side but not synced/rendered; the two looped door sounds, the launch
   smoke emitters, the `toRender` missile model and the missile contrail offsets are omitted with the rest of the
   client effects.
3. **No `ExplosionCreator.composeEffectLarge` / `ExplosionLarge.spawnParticles/spawnShrapnels/jolt`.** Those are
   client particle systems; the block/entity damage of every warhead is the original. Debris items are spawned with the
   original counts/motion.
4. **ForgeChunkManager has no 1.20.1 equivalent** (existing slice note): missiles do not force-load neighbour chunks.
5. **Battery slots stay inert** (`IBatteryItem` unported); pads take energy from the ported power network. Fluid
   arrives through the ported network and `FluidContainerSlots`; `ETHANOL`/`KEROSENE_REFORM` are pinned absent by the
   fluid audit, so the ethanol and jet-fuel sides use `KEROSENE` (existing slice note, unchanged).
6. **Redstone sampling.** The original counted neighbour-change events into a counter; the port samples the signal of
   the core and every cell each tick (the existing normal pad already does this for its 8 cells). Same rising-edge
   behaviour, no `activatedBlocks` NBT set.
7. **Placement anchor.** The original offset the core by `-facing * getOffset()`; the port places the core on the
   clicked block, like the existing normal pad.
8. **Tick order on the large pad.** Power is charged from the network and fuel is mapped at the top of the tick, so the
   erector sees energy one tick earlier than in the original (the normal pad of this slice already reorders this way).
9. **Client-side scrolls.** The original large pad GUI had no editable target; the port reuses the pad screen with its
   target boxes for both pads. The rusted pad screen draws its panel, lamps, deterministic 8-digit launch code
   (`new Random(x * 131071 + z).nextInt(100_000_000)`) and release hotspot without a texture.
10. **Large pad loot.** The original large pad dropped itself (default `getItemDropped`), so
    `data/hbm/loot_tables/blocks/launch_pad_large.json` drops `hbm:launch_pad_large`; the rusted pad returned `null`
    and has no loot table, exactly like the original.

## Files

New (port):

* `MissileProfile.java`, `MissileProfiles.java`, `Missile3Type.java`, `Missile3Registration.java`
* `PadTargetHolder.java`, `PadPartBlock.java`, `PadPartEntity.java`
* `LaunchPadLargeBlock.java`, `LaunchPadLargeEntity.java`
* `LaunchPadRustedBlock.java`, `LaunchPadRustedEntity.java`, `LaunchPadRustedMenu.java`, `LaunchPadRustedScreen.java`
* `PadReleaseMessage.java`
* `Designator.java`, `DesignatorItem.java`, `DesignatorManualItem.java`, `DesignatorScreen.java`,
  `DesignatorTargetMessage.java`, `MissilePad.java`
* `Missile3GameTests.java` (11 tests)

Modified (port):

* `MissileType.java` — implements `MissileProfile`, `Effect.DRILL` added (no tier 0..2 row changed)
* `MissileItem.java` — profile field, tier 3 and inert constructors, profile-based tooltip
* `MissileEntity.java` — profile index instead of the `MissileType` ordinal, DRILL/ignite/debris dispatch
* `MissileEffects.java` — `igniteAll`, `drill` (+`erode`/`allocateErode`/`erodeTarget`), `missileDebris`
* `MissileRegistration.java` — calls `Missile3Registration.register(modBus)`
* `MissileNetwork.java` — two extra messages
* `PadTargetMessage.java` — `PadTargetHolder` instead of `LaunchPadEntity`
* `LaunchPadEntity.java` — designator slot + designator override in `launchFromTarget`, profile-based getters
* `LaunchPadMenu.java` — designator slot accepts `Designator`, profile-based fuel gauges
* `LaunchPadBlock.java` — implements `MissilePad`
* `MissileClientSetup.java` — binds the rusted pad screen

Resources (port): textures for the 4 missiles, 4 large warheads, `thruster_large`, 3 designators, `launch_code`,
`launch_key`, `missile_doomsday`, `block_rust`; 15 item models; 2 block models; 4 blockstates; 1 loot table.

Slice-local merge inputs:

* `merge/missile3/lang_<code>.json` — 25 keys × 10 locales (`en_us`, `de_de`, `fr_fr`, `it_it`, `ja_jp`, `pl_pl`,
  `pt_br`, `ru_ru`, `uk_ua`, `zh_cn`), UTF-8, flat JSON object in the port's key style (`item.hbm.<id>`,
  `block.hbm.<id>`, `container.hbm.<id>`). Values are the original `*.lang` values of each locale, converted from the
  1.7.10 keys (`item.<id>.name` → `item.hbm.<id>`, `tile.<id>.name` → `block.hbm.<id>`,
  `container.launchPadRusted` → `container.hbm.launch_pad_rusted`). `en_US` is used only where a locale lacks the
  key (de/it: the four missile tier/fuel/desc keys; fr/pl: those plus the doomsday, launch code/key and both pad
  names). Three GUI keys do not exist in 1.7.10 at all (the original hardcoded them) and carry their English text in
  every locale: `gui.hbm.missile.designator`, `gui.hbm.missile.rusted.locked`, `gui.hbm.missile.rusted.release`.
  `item.missile.tier.tier3/tier4`, `item.missile.fuel.kerosene_loxy` and `item.missile.desc.notLaunchable` are not in
  the port yet and are included here (the tier 0..2 slice only added tier 0..2, solid and two fuels).
* `merge/missile3/mineable_pickaxe.json` — the four new block ids to append to
  `data/minecraft/tags/blocks/mineable/pickaxe.json`. The shared tag is not edited by this slice.
* `merge/missile3/TEST_OUTPUT.txt` and this file.
