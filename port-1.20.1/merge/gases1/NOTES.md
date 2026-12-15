# Airborne gas blocks (gases1) · 1.7.10 → 1.20.1 / Forge 47.4.29

Package: `com.hbm.port.block.gases` (new). Entry point: `GasesRegistration.register(IEventBus)`,
guarded and self-registered from `FMLConstructModEvent` through `@Mod.EventBusSubscriber`;
`HbmPort.java` is not edited.

Original sources: `com.hbm.blocks.gas.BlockGasBase`, `BlockGasClorine`, `BlockGasAsbestos`,
`BlockGasCoal`, `BlockGasExplosive`, `BlockGasFlammable`, `BlockGasMeltdown`, `BlockGasMonoxide`,
`BlockGasRadon`, `BlockGasRadonDense`, `BlockGasRadonTomb`; `com.hbm.blocks.MaterialGas`;
`com.hbm.blocks.ModBlocks` (lines 1155-1165, 2301-2311, 3500-3509); `HbmLivingProps` asbestos /
black-lung section; `ArmorRegistry`, `ArmorUtil`, `ContaminationUtil`, `ModDamageSource`,
`ChunkRadiationManager`; `BlockFallout`; `HbmWorldGen` (the only non-zero metadata placement:
`gas_flammable` / `gas_explosive` meta 1 in ore pockets).

## Shared base and common values (all 10 blocks)

| Property | Original | Port |
|---|---|---|
| Material | `MaterialGas`: `MapColor.airColor`, `setNoPushMobility()`, `setReplaceable()`, `isSolid() == true`, `getCanBlockGrass() == false`, `blocksMovement() == false` | `Properties.of().mapColor(MapColor.NONE).strength(0F, 0F).sound(SoundType.STONE).noCollission().noOcclusion().replaceable().pushReaction(PushReaction.DESTROY)` |
| Hardness / resistance | `setHardness(0.0F)`, `setResistance(0.0F)` (chlorine also explicit 0/0) | destroySpeed **0.0F**, explosionResistance **0.0F** |
| Sound | no `setStepSound` → default stone | `SoundType.STONE` |
| Light | none set (`lightOpacity = 0`, emission 0) | light emission 0, no occlusion (skylight passes) |
| Collision / selection | `getCollisionBoundingBoxFromPool` null, `canCollideCheck` false, `isOpaqueCube` / `renderAsNormalBlock false` | `noCollission()` + empty `getCollisionShape`; `getShape` overridden to `Shapes.empty()` (no outline, matching `canCollideCheck == false`) |
| Replaceable | `isReplaceable` true | `replaceable()` → `canBeReplaced()` true |
| Random ticking | none (scheduled updates only) | `isRandomlyTicking()` false |
| Drops | `getItemDropped` → null; no harvest level/tool | `noLootTable()`; `Block.getDrops` empty even with a diamond pickaxe; no loot-table files; **no pickaxe/minable tag** (not applicable, original had no tool) |
| Block item | registered `ItemBlock` in `MainRegistry.machineTab`, break drops nothing | `BlockItem` registered for all 10, added to `CreativeModeTabs.FUNCTIONAL_BLOCKS` (`machineTab` has no one-to-one port tab, same convention as `merge/cm1/NOTES.md` item 9) |
| Metadata | `0` = active, non-zero = dormant. `onBlockAdded`: meta 0 schedules first update in **10** ticks. `onNeighborBlockChange`: if meta != 0 → set meta 0 (flag 4) and schedule **10** ticks. `tryMove` places with default meta 0 and schedules `getDelay` | `DORMANT` boolean block state property (default **false**). `onPlace`: active gas newly placed/replaced schedules **10** ticks; dormant does not. `neighborChanged`: a dormant gas is switched to `dormant=false` (UPDATE_CLIENTS, no place-tick) and scheduled **10** ticks. `tryMove` places default state (`dormant=false`) and schedules `getDelay` |
| Movement (`updateTick`) | `if (!tryMove(first)) if (!tryMove(second)) scheduleBlockUpdate(getDelay(world))`; `tryMove`: target must be exactly `Blocks.air`; source → air, target → this, target scheduled `getDelay(world)` | `tick(BlockState, ServerLevel, BlockPos, RandomSource)` identical call order: `getFirstDirection` → `tryMove` (only `Blocks.AIR`, not cave/void air or fluid) → else `getSecondDirection` → `tryMove` → else reschedule `getDelay`; `getDelay` default **2** |
| Directions | `world.rand`: `ForgeDirection.getOrientation(nextInt(6))` (DOWN, UP, NORTH, SOUTH, WEST, EAST), `randomHorizontal` = `getOrientation(nextInt(4)+2)` (N, S, W, E) | `Direction.from3DDataValue(nextInt(6))`, `randomHorizontal = Direction.from3DDataValue(nextInt(4)+2)`; same `RandomSource` order as the original `world.rand` |
| Rendering | `getRenderType()` -1 = nothing in world for 9 gases; `BlockGasClorine` overrides to **0** (standard cube) with render pass **1** (translucent), `shouldSideBeRendered` = standard opaque-neighbour culling. Original item icon = flat block texture | 9 gases: block model with empty `elements` and `particle` texture (discarded when broken, invisible in world); `chlorine_gas`: `minecraft:block/cube_all` + `"render_type": "minecraft:translucent"` + `textures.all = hbm:block/chlorine_gas`; all 10 item models are `minecraft:item/generated` with `layer0 = hbm:block/<id>` (flat icon like 1.7.10 `ItemBlock`) |
| Blockstate | — | `dormant=false` and `dormant=true` both map to `hbm:block/<id>` (2 variants per block) |
| Client particles | `BlockGasBase.randomDisplayTick`: if local player wears `ashglasses` (helmet slot), sends `vanillaExt`/`cloud` particle with the gas colour `(red, green, blue)` | `ashglasses` is not ported, so the gated coloured cloud is omitted; the three colour channels are kept per block as `GasBlock.red()/green()/blue()`. The unconditional subclasses' particles are implemented with `animateTick` (`townaura` → `ParticleTypes.MYCELIUM`, `smoke` → `ParticleTypes.SMOKE`, zero velocity, same `x/y/z + nextFloat()` expression) |
| Fire/worldgen metadata | `HbmWorldGen` places `gas_flammable` / `gas_explosive` pockets as meta 1 → dormant; awakened by a fire-source neighbour schedule (`flammable.neighborChanged` sees the adjacent source and schedules 2 ticks) | `dormant=true` state is the direct equivalent; no gas-pocket worldgen is added in this slice |

## Per-block table (class, exact values, mechanics)

Colour is the original `(red, green, blue)` passed to `BlockGasBase`. `getDelay` is **2** unless
noted. `randomHorizontal` is the second direction for every block.

| ID / original class → port class | Colour | First direction (original random rule) | Dissipation / extra tick rules (exact) | Entity contact (`entityInside`; living only, server) | Render / particles |
|---|---|---|---|---|---|
| `chlorine_gas` · `BlockGasClorine` → `ChlorineGasBlock` | 0.7, 0.8, 0.6 | `nextInt(5)==0` → UP, else DOWN | `nextInt(10)==0` → air + return, else super. First tick delay 10, moves every 2 | `hasAllProtection(helmet, GAS_LUNG)` → `damageGasMaskFilter(1)`; else potion effects: blindness **100** ticks amp **0**, poison **400** ticks amp **2**, wither **20** ticks amp **1**, slowness **600** ticks amp **1**, mining fatigue **600** ticks amp **2** | translucent cube; no unconditional particles |
| `gas_radon` · `BlockGasRadon` → `GasRadonBlock` | 0.1, 0.8, 0.1 | `nextInt(5)==0` → UP, else DOWN | `nextInt(50)==0` → air + return, else super | `hasAllProtection(helmet, PARTICLE_FINE)` → `damageGasMaskFilter(1)`; else `contaminate(RADIATION, RAD_BYPASS, 0.05F)` + `incrementAsbestos(1)` | invisible; none |
| `gas_radon_dense` · `BlockGasRadonDense` → `GasRadonDenseBlock` | 0.1, 0.5, 0.1 | `nextInt(5)==0` → UP, else DOWN | `nextInt(20)==0`: if block below is `Blocks.grass` → `waste_earth`. Then `nextInt(30)==0`: self → air, then if `fallout.canPlaceBlockAt(x,y,z)` → place `fallout`, return (no super). `nextInt(20)` and `nextInt(30)` are always both consumed before the return; no super after dissipation | `hasAllProtection(helmet, PARTICLE_FINE)` → `damageGasMaskFilter(1)`; else `contaminate(RADIATION, CREATIVE, 0.5F)` + radiation effect **300** ticks amp **0** + `incrementAsbestos(5)` | invisible; `townaura` particle every display tick |
| `gas_radon_tomb` · `BlockGasRadonTomb` → `GasRadonTombBlock` | 0.1, 0.3, 0.1 | `nextInt(3)==0` → UP, else DOWN | `nextInt(10)==0`: block below `grass` → `nextInt(5)==0 ? dirt:1 (coarse dirt) : waste_earth`; then if below has original `Material.grass/leaves/plants/vine` and `!isNormalCube` → air (uses the block read before the grass replacement). Then `nextInt(600)==0` → air + return, else super | **No protection check**: remove `radaway` and `radx` effects; `contaminate(RADIATION, RAD_BYPASS, 0.5F)`; `incrementAsbestos(10)` | invisible; none |
| `gas_meltdown` · `BlockGasMeltdown` → `GasMeltdownBlock` | 0.1, 0.4, 0.1 | `nextInt(2)==0` → UP, else DOWN | `dir = random 6`; `nextInt(7)==0 && target air` → dense radon at target; if `canBlockSeeTheSky(x,y,z)` → `incrementRad(x,y,z, 5)`; `nextInt(350)==0` → air + return; else super. Order of random calls: `nextInt(6)`, `nextInt(7)`, (sky check no random), `nextInt(350)` | `contaminate(RADIATION, CREATIVE, 0.5F)` + radiation effect **1200** ticks amp **2** **unconditionally**; then `hasAllProtection(helmet, PARTICLE_FINE)` → `damageGasMaskFilter(1)`, else `incrementAsbestos(5)` | invisible; `townaura` particle every display tick |
| `gas_monoxide` · `BlockGasMonoxide` → `GasMonoxideBlock` | 0.1, 0.1, 0.1 | DOWN (constant, consumes no random) | `nextInt(100)==0` → air + return, else super | `hasAllProtection(helmet, GAS_MONOXIDE)` → `damageGasMaskFilter(1)`; else `attackEntityFrom(ModDamageSource.monoxide, 1)` → `hurt(hbm:monoxide, 1F)` | invisible; none |
| `gas_asbestos` · `BlockGasAsbestos` → `GasAsbestosBlock` | 0.6, 0.6, 0.5 | `nextInt(5)==0` → DOWN, else random 6 directions | `nextInt(50)==0` → air + return, else super | `!hasProtection(helmet, PARTICLE_FINE)` → `incrementAsbestos(1)` (**no** filter damage) | invisible; if `nextInt(5)==0`, `townaura` particle at `x+rand,y+rand,z+rand` |
| `gas_coal` · `BlockGasCoal` → `GasCoalBlock` | 0.2, 0.2, 0.2 | `nextInt(5)==0` → DOWN, else random 6 directions | `nextInt(20)==0` → air + return, else super | `!hasProtection(helmet, PARTICLE_COARSE)` → `incrementBlackLung(10)` (**no** filter damage) | invisible; one `smoke` particle every display tick |
| `gas_flammable` · `BlockGasFlammable` → `GasFlammableBlock` | 0.8, 0.8, 0.2 | `nextInt(3)==0` → vertical (`nextInt(2)`: 0 DOWN, 1 UP), else horizontal (`nextInt(4)+2`) | `getDelay = nextInt(5) + 16` (**16..20**). `tick`: scan DOWN, UP, N, S, W, E for a fire source → `combust` + return (no random, no super). Else `nextInt(20)==0 && below is air` → air + return. Else super. Fire sources: `Blocks.fire`, `Blocks.lava`, `Blocks.torch`, `Blocks.lit_pumpkin` (+ TIC `decoration.stonetorch` if TIC loaded; skipped). `neighborChanged`: does **not** call super and never clears dormant; scans 6 neighbours and schedules a **2**-tick update for each fire source. `isFlammable` true on all faces. `combust` = set `Blocks.fire` (flag 3) | `entity.isBurning()` → `combust` | invisible; none |
| `gas_explosive` · `BlockGasExplosive` → `GasExplosiveBlock` | 0.8, 0.8, 0.2 (inherited) | inherited from flammable | inherited from flammable | inherited from flammable | invisible; none |

### Explosive combustion

`BlockGasExplosive.combust`: `super.combust()` (set fire) then
`world.newExplosion(null, x+0.5, y+0.5, z+0.5, 3F, true, false)`. In 1.7.10 `isSmoking=false`
only suppresses the particle/block-destruction pass in `doExplosionB` while `doExplosionA` still
damages entities and `isFlaming=true` still places fire; the port uses
`level.explode(null, x+0.5, y+0.5, z+0.5, 3F, true, Level.ExplosionInteraction.NONE)`, which keeps
entity damage/knockback and fire placement but does not destroy blocks. Tested: stone floor under
and around the gas remains stone, the fire block is present, and the cow at the centre is damaged.

### Lung disease capability (`GasExposure`)

Port of the `HbmLivingProps` asbestos / black-lung fields, attached to every living entity by
`GasesEvents` (Forge bus `AttachCapabilitiesEvent<Entity>`, capability id `hbm:gas_exposure`,
registered through `RegisterCapabilitiesEvent`):

- `maxAsbestos = 60 * 60 * 20 = 72000`; reaching it stores **0** and deals **1000** bypassing
  `asbestos` damage (`ModDamageSource.asbestos`).
- `maxBlacklung = 2 * 60 * 60 * 20 = 144000`; reaching it stores **0** and deals **1000**
  bypassing `blacklung` damage.
- Counters are not clamped below the threshold (as in the original). NBT keys `hfr_asbestos`,
  `hfr_blacklung`. `getAsbestos` returns 0 when disabled; `set`/`increment` are no-ops when
  disabled. `RadiationConfig.disableAsbestos` / `disableCoal` are kept as `false` constants
  (`DISABLE_ASBESTOS`, `DISABLE_COAL`), matching the port's compile-time `RadiationConfig`.
- `incrementAsbestos` / `incrementBlackLung` send the original `info.asbestos` /
  `info.coaldust` red gas-hazard overlay as a red action-bar message to a `ServerPlayer`.

### Damage types

`ModDamageSource.monoxide`, `.asbestos`, `.blacklung` were
`new DamageSource(id).setDamageIsAbsolute().setDamageBypassesArmor()`.
Added `data/hbm/damage_type/monoxide.json`, `asbestos.json`, `blacklung.json` (`message_id` =
id, `exhaustion: 0.0`, `scaling: never`, `effects: hurt`) and appended all three to
`data/minecraft/tags/damage_type/bypasses_armor.json` and `bypasses_effects.json` (the same
mapping the ported `hbm:cloud` uses). Death messages `death.attack.<id>` are included in the
lang fragments.

### Helmet protection (`GasProtection`)

`ArmorRegistry.hasProtection` / `hasAllProtection(entity, 3, hazard)` (slot 3 = helmet, 1.7.10
equipment index 4) plus `ArmorUtil.damageGasMaskFilter(entity, 1)`:

- protection set = `MaskProtection.getProtection(helmet)` (mask base hazards + fitted filter
  hazards minus the mask blacklist) plus `HbmArmorItem.getAbilities().hazardClasses()` for
  non-mask armour helmets (powered armour, e.g. `t51_helmet` with `FULL_NO_LIGHT`);
- `damageGasMaskFilter` only applies to `GasMask` helmets (`GasMaskFilters.damage`, original
  `ArmorUtil.damageGasMaskFilter(ItemStack, int)`); original `ArmorModHandler` helmet-only
  attachment recursion is not ported.

## Assets, language, recipes, tags

- Textures copied byte-identically from `src/main/resources/assets/hbm/textures/blocks/` to
  `assets/hbm/textures/block/`: `chlorine_gas.png`, `gas_asbestos.png`, `gas_coal.png`,
  `gas_explosive.png`, `gas_flammable.png`, `gas_meltdown.png`, `gas_monoxide.png`,
  `gas_radon.png`, `gas_radon_dense.png`, `gas_radon_tomb.png` (10 files; test compares port
  classpath bytes against the original files).
- Blockstates (10): `assets/hbm/blockstates/<id>.json`, two variants `dormant=false` /
  `dormant=true` → `hbm:block/<id>`.
- Block models (10): `models/block/<id>.json` — translucent `cube_all` for `chlorine_gas`;
  empty-elements particle-only model for the other nine.
- Item models (10): `models/item/<id>.json`, `minecraft:item/generated`, `layer0 =
  hbm:block/<id>`.
- Loot tables: none (`noLootTable`, matching `getItemDropped` null); no `gases1_mineable.json`
  because the original blocks are not tool-mineable (`MaterialGas`, hardness 0, no harvest
  level). `GasesGameTests` asserts the blocks are not in `mineable/pickaxe`.
- Language fragments: `merge/gases1/lang_<code>.json` for `de_de, en_us, fr_fr, it_it, ja_jp,
  pl_pl, pt_br, ru_ru, uk_ua, zh_cn`, 15 keys each: `block.hbm.<id>` for all 10 blocks plus
  `death.attack.asbestos`, `death.attack.blacklung`, `death.attack.monoxide`, `info.asbestos`,
  `info.coaldust`; original `.lang` values per locale with en_US fallback for missing entries.
  Missing-key fallback counts: `fr_fr` 15, `it_it` 1 (`death.attack.blacklung`), `pl_pl` 1
  (`death.attack.blacklung`), the other seven 0. Original names in en_US: Chlorine Gas, Radon
  Gas, Dense Radon Gas, Tomb Gas, Meltdown Gas, Carbon Monoxide, Airborne Asbestos Particles,
  Airborne Coal Dust, Flammable Gas, Explosive Gas.
- Damage types: `data/hbm/damage_type/{monoxide,asbestos,blacklung}.json`.
- Test structure: `data/hbm/structures/gases_test.nbt` (25 × 12 × 25 all-air, copy of
  `empty.nbt` with enlarged `ListTag` size; DataVersion 3465).
- Recipes: none. `com.hbm.crafting.*` contains no recipe for any of the ten gas blocks (grep
  over `src/main/java/com/hbm/crafting`).
- Shared-file edits (only): appended `hbm:monoxide`, `hbm:asbestos`, `hbm:blacklung` to
  `data/minecraft/tags/damage_type/bypasses_armor.json` and `bypasses_effects.json`.
  `HbmPort.java`, existing lang JSONs, `MaterialGameTests.java`, originals and other tests
  were not edited.

## Deviations / skipped pieces

1. **Material/rendering in 1.20.1**: `MaterialGas` has no 1.20.1 equivalent; properties above
   reproduce its flags. The nine invisible gases use empty-elements block models with the
   original texture as `particle`; chlorine uses a translucent cube. The original item icon
   (flat block texture) is reproduced with `item/generated`.
2. **Metadata → `DORMANT` property**: original metadata 0/1 becomes a boolean block state
   (default false). When `tryMove` places a gas, the port suppresses the `onPlace` 10-tick
   schedule so the single scheduled tick uses `getDelay` (16..20 for flammable/explosive, 2 for
   the rest); the original called `onBlockAdded` on `world.setBlock` and then scheduled
   `getDelay` as well, and 1.7.10 `NextTickListEntry` dedupes same-position/block entries.
3. **`ashglasses` cloud particle**: `ashglasses` is not ported, so the gated coloured particle is
   omitted; colour channels are retained on `GasBlock`. Client `animateTick` particles are
   implemented but not exercised by the dedicated game test server.
4. **TIC stone torch**: the Tinkers' Construct compat fire source is skipped (TIC not ported).
   `Blocks.lit_pumpkin` is `Blocks.JACK_O_LANTERN` in 1.20.1; `Blocks.lava` covers both still and
   flowing lava because 1.20.1 has one lava block.
5. **Fire placement**: `combust` uses `level.setBlock(pos, Blocks.FIRE.defaultBlockState(),
   UPDATE_ALL)` like the original `world.setBlock(..., Blocks.fire)`. In 1.20.1 `BaseFireBlock.onPlace`
   removes fire that cannot survive (no sturdy below/flammable neighbour); 1.7.10 did not check
   survival on direct placement.
6. **Explosion**: `isSmoking=false` is mapped to `Level.ExplosionInteraction.NONE` (no block
   destruction, still entity damage, knockback and fire). 1.20.1's explosion sound/particle pass
   is not separable from that flag; the original `isSmoking=false` skipped smoke particles only.
7. **Lung disease**: `HbmLivingProps.asbestos` / `blacklung` are stored in a new per-entity
   capability `hbm:gas_exposure` (NBT keys kept). No client HUD sync (no HUD system in the port).
   The original 3000 ms `PlayerInformPacket` overlay is approximated by a red action bar message.
   `PillHerbalItem`'s asbestos reset (noted there as unported) is outside this slice and was not
   edited; `RadiationConfig` switches are compile-time constants like the rest of the port.
8. **Armor mods**: `ArmorModHandler` helmet-only attachment/recursion is not ported;
   `GasProtection` reads the helmet item itself (`MaskProtection` + `HbmArmorItem` abilities).
9. **Tomb flora mapping**: the 1.7.10 `Material.grass/leaves/plants/vine && !isNormalCube`
   check is mapped to 1.20.1 `BlockTags.LEAVES/SAPLINGS/CROPS/SMALL_FLOWERS/TALL_FLOWERS` plus an
   explicit set of plant block singletons and `!isSolidRender`; 1.20.1-only plants of the same
   classes are included. Grass/mycelium are normal cubes and excluded as in the original.
10. **Radon dense fallout**: uses the ported `FalloutBlock.canPlaceAt` (its port omits the
    original 7-layer self-stacking check, which is a property of the unported fallout stacking).
    Grass is `Blocks.GRASS_BLOCK`; `dirt:1` is `Blocks.COARSE_DIRT`; `waste_earth` is
    `DecoRegistration.WASTE_EARTH`.
11. **Sky check**: `world.canBlockSeeTheSky` → `level.canSeeSky(pos)`; chunk radiation uses
    `RadiationData.increment(level, x, y, z, 5F)` (the port's `ChunkRadiationManager` equivalent,
    gated by the ported chunk-radiation config).
12. **Scheduled tick timing**: 1.20.1 keeps one pending tick per position/block and runs ticks on
    the server tick loop; tests call `tick` directly with controlled `RandomSource`s and verify
    the exact random-call order against a reference `RandomSource.create(seed)`.

## Tests

`GasesGameTests` (12 `@GameTest`s, template `gases_test`, 25 × 12 × 25 all-air):

1. `registrationPropertiesShapesAndDrops` — ids, block items, description ids, exact
   hardness/explosion resistance/light/sound/map colour/no-occlusion/no-collision/empty shape/
   replaceable/DESTROY push/no random ticks/no pickaxe/noLootTable, empty drops with and without a
   diamond pickaxe, exact colour channels for all 10.
2. `assetsTexturesAndLangFragments` — blockstate `dormant=false/true` variants, chlorine
   translucent cube model, nine invisible particle models, generated item models, texture bytes
   equal to the original files, three damage-type JSONs and bypass tags, 10 lang fragments × 15
   keys, exact English/Japanese/Russian names and French fallback.
3. `dormantLifecycleAndScheduling` — active placement schedules the 10-tick update; dormant gas
   does not; neighbour change clears dormant + schedules; flammable ignores non-fire neighbours
   and schedules on a fire-source neighbour without clearing dormant.
4. `directionAndDelayRules` — all 10 blocks across 40 seeds: first direction rule, horizontal
   second direction, delay (2 vs `nextInt(5)+16`), and exact random consumption vs a reference.
5. `baseMotionStrictAirAndScheduling` — monoxide DOWN blocked → horizontal move; radon UP 1/5
   branch; move only into plain air (cave air blocks movement); blocked flammable reschedules with
   its 16..20 delay; random consumption checks.
6. `chlorineEffectsAndDissipation` — exact five potion effects; gas mask + filter blocks and
   wears the filter by 1; half mask with combo filter is blacklisted for GAS_LUNG; 1/10
   dissipation and 4/5 fall branch with random-order checks.
7. `asbestosCoalAndLungDiseaseCapability` — asbestos +1, blacklung +10, `mask_rag` rules
   (fine particles pass, coarse blocked), masked exposure leaves the filter undamaged, 72000 /
   144000 thresholds reset + 1000 damage, damage source ids and bypass tags, NBT keys/round trip,
   constants.
8. `monoxideAndHelmetProtection` — 1 damage to an unprotected cow; half mask + mono filter
   protects and wears filter; full mask + standard filter does not protect; half mask + combo
   protects; powered-armor `t51_helmet` hazard classes protect from monoxide and chlorine.
9. `radonFamilyContamination` — radon 0.05 RAD_BYPASS + 1 asbestos; dense 0.5 CREATIVE + 15s/0 +
   5 asbestos; meltdown 0.5 CREATIVE + 60s/2 + 5 asbestos and still contaminates with a mask
   while protecting from asbestos and wearing the filter; tomb 0.5 RAD_BYPASS + 10 asbestos,
   removes radaway/radx, keeps night vision, ignores mask protection.
10. `radonDenseAndTombWorldInteractions` — dense grass → waste_earth, dissipation → fallout on
    solid floor / air over air; tomb grass → coarse dirt (1/5) or waste_earth (4/5), leaves and
    tall grass cleared, 1/600 dissipation, exact random orders.
11. `meltdownSkyRadiationSpreadAndDissipation` — +5 chunk RAD only under the sky, none in a
    covered box; 1/7 dense-radon spread into air; 1/350 dissipation; exact random orders.
12. `flammableAndExplosiveBehaviour` — fire-source set, `isFlammable` all faces, neighbour fire
    source combusts into fire with no random, burning entity ignites, calm entity does not, 1/20
    dissipation over air, explosive gas sets fire, leaves the 3×3 stone floor intact and damages
    the cow at its centre.

## Files

| Path | Lines |
|---|---:|
| `src/main/java/com/hbm/port/block/gases/GasBlock.java` | 141 |
| `src/main/java/com/hbm/port/block/gases/ChlorineGasBlock.java` | 57 |
| `src/main/java/com/hbm/port/block/gases/GasAsbestosBlock.java` | 58 |
| `src/main/java/com/hbm/port/block/gases/GasCoalBlock.java` | 56 |
| `src/main/java/com/hbm/port/block/gases/GasExplosiveBlock.java` | 23 |
| `src/main/java/com/hbm/port/block/gases/GasFlammableBlock.java` | 94 |
| `src/main/java/com/hbm/port/block/gases/GasMeltdownBlock.java` | 77 |
| `src/main/java/com/hbm/port/block/gases/GasMonoxideBlock.java` | 51 |
| `src/main/java/com/hbm/port/block/gases/GasRadonBlock.java` | 55 |
| `src/main/java/com/hbm/port/block/gases/GasRadonDenseBlock.java` | 84 |
| `src/main/java/com/hbm/port/block/gases/GasRadonTombBlock.java` | 98 |
| `src/main/java/com/hbm/port/block/gases/GasProtection.java` | 49 |
| `src/main/java/com/hbm/port/block/gases/GasExposure.java` | 132 |
| `src/main/java/com/hbm/port/block/gases/GasDamage.java` | 36 |
| `src/main/java/com/hbm/port/block/gases/GasesEvents.java` | 22 |
| `src/main/java/com/hbm/port/block/gases/GasesRegistration.java` | 110 |
| `src/main/java/com/hbm/port/block/gases/GasesGameTests.java` | 1019 |
| `src/main/resources/assets/hbm/blockstates/<10 gas ids>.json` | 10 each |
| `src/main/resources/assets/hbm/models/block/chlorine_gas.json` | 7 |
| `src/main/resources/assets/hbm/models/block/gas_*.json` | 6 each (9) |
| `src/main/resources/assets/hbm/models/item/<10 gas ids>.json` | 6 each |
| `src/main/resources/assets/hbm/textures/block/<10 gas ids>.png` | binary, byte-identical copies |
| `src/main/resources/data/hbm/damage_type/{monoxide,asbestos,blacklung}.json` | 6 each |
| `src/main/resources/data/hbm/structures/gases_test.nbt` | binary 25 × 12 × 25 |
| `merge/gases1/lang_<10 codes>.json` | 17 each (15 keys) |
| `merge/gases1/NOTES.md` | this file |
| `merge/gases1/TEST_OUTPUT.txt` | full `gradlew build runGameTestServer` log |
