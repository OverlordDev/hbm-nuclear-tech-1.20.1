# Nuclear stage: MK5 explosion core, fallout, tier 4 warheads

Slice: `com.hbm.port.nuke` (new) + `com.hbm.port.missile` (extended)
Originals: `com.hbm.entity.logic.EntityNukeExplosionMK5`, `EntityNukeExplosionMK3`,
`com.hbm.entity.effect.EntityNukeTorex` / `EntityFalloutRain`,
`com.hbm.explosion.ExplosionNukeRayBatched` / `ExplosionNukeGeneric` / `ExplosionLarge`,
`com.hbm.blocks.generic.BlockFallout`, `com.hbm.blocks.bomb.BlockVolcano`,
`com.hbm.entity.missile.EntityMissileTier4`, `com.hbm.config.BombConfig`.

## Files

| File | Original |
| --- | --- |
| `nuke/NukeExplosion.java` | `EntityNukeExplosionMK5` (+ the `statFac`, `statFacNoRad`, `moreFallout`, `radiate`, `dealDamage` calls) |
| `nuke/NukeRay.java` | `ExplosionNukeRayBatched` (generalized spiral, resistance falloff, chunk cache/destruction) |
| `nuke/NukeEffects.java` | the blast half of `ExplosionNukeGeneric` (`dealDamage`) + `Library.isObstructed` |
| `nuke/FalloutRain.java` | `EntityFalloutRain` (chunk spiral + `stomp`) |
| `nuke/FalloutBlock.java` | `BlockFallout` |
| `nuke/VolcanoCoreBlock.java` | the block half of `BlockVolcano` (static core) |
| `nuke/NukeTorex.java` | the server-side statistics of `EntityNukeTorex` (scale + lifetime only) |
| `nuke/NukeConfig.java` | the read part of `BombConfig` |
| `nuke/NukeRegistration.java` | `ModBlocks.fallout`, `volcano_core`, `volcano_rad_core`, tier 4 items, entity types |
| `nuke/ForcedChunkTicket.java` | the single-chunk ticket of `EntityExplosionChunkloading` |
| `nuke/NukeGameTests.java` | 11 new game tests |
| `missile/Missile4Type.java` | `EntityMissileTier4` rows as `MissileProfile`s |
| `missile/MissileEffects.java` | + `nuke(...)` and `volcano(...)` warhead helpers |
| `missile/MissileEntity.java` | + `NUKE, MIRV` and `VOLCANO` dispatch arms |
| `missile/MissileProfiles.java` | + the tier 4 rows after the tier 3 rows |
| `missile/MissileType.java` | + the `NUKE`, `MIRV`, `VOLCANO` effect values (appended, ordinals stable) |
| `missile/MissileProfile.java` | + `falloutAdd()` (default 0) |
| `missile/MissileItem.java` | + the `Missile4Type` constructor |
| `missile/MissileRegistration.java` | + `NukeRegistration.register(modBus)` |

Assets: `textures/item/missile_{nuclear,nuclear_cluster,volcano}.png` (originals),
`textures/block/fallout.png` (the original `ash.png`), `volcano_core` / `volcano_rad_core`
PNGs + `.mcmeta`, the blockstates/models for the three blocks and the four item models.

## Value tables

### `EntityNukeExplosionMK5.statFac(world, r, x, y, z)`

`r == 0` becomes 25, then `strength = r * 2`, `speed = ceil(100000 / strength)`,
`length = strength / 2`. The entity re-damages everything in `length * 2` every tick with
`250 * (radius - distance) / radius` and contaminates living entities while
`ticksExisted < 10 && strength >= 75` with `2500000 / (ticksExisted * 5 + 1)` RAD, divided by the
summed explosion resistance on the line of sight and by `distance^2`.

| caller | radius arg | strength | speed | length | entity damage radius | fallout scale (`falloutAdd = 0`) |
| --- | --- | --- | --- | --- | --- | --- |
| default (`r == 0`) | 25 | 50 | 2,000 | 25 | 50 | 62 |
| `fatmanRadius` | 35 | 70 | 1,429 | 35 | 70 | 87 |
| `fleijaRadius` | 50 | 100 | 1,000 | 50 | 100 | 125 |
| `missileRadius` | 100 | 200 | 500 | 100 | 200 | 250 |
| MIRV (`missileRadius * 2`) | 200 | 400 | 250 | 200 | 400 | 500 |
| `mikeRadius` | 250 | 500 | 200 | 250 | 500 | 625 |
| `tsarRadius` | 500 | 1,000 | 100 | 500 | 1,000 | 1,250 |

`fallout scale = (int)(length * 2.5 + falloutAdd) * falloutRange / 100` with `falloutRange = 100`.

### Tier 4 missiles (`EntityMissileTier4`)

All four are `new ItemMissile(MissileFormFactor.ATLAS, MissileTier.TIER4)`: tier 4, `ATLAS`
default fuel `JETFUEL_LOXY`, capacity 16,000 mB, stack size 1, launchable.

| item id | original entity | effect | radius arg | strength / length | fallout add | fallout scale | rare drop |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `missile_nuclear` | `EntityMissileNuclear` | `statFac(missileRadius)` | 100 | 200 / 100 | 0 | 250 | `warhead_nuclear` |
| `missile_nuclear_cluster` (alias `missile_mirv`) | `EntityMissileMirv` | `statFac(missileRadius * 2)` | 200 | 400 / 200 | 0 | 500 | `warhead_mirv` |
| `missile_volcano` | `EntityMissileVolcano` | `ExplosionLarge.explode(..., 10F, true, true, true)` + 3x3x3 lava + core | 10 | 10F explosion | 0 | - | `warhead_volcano` |
| `missile_doomsday` | `EntityMissileDoomsday` | `statFac(missileRadius).moreFallout(100)` | 100 | 200 / 100 | 100 | 350 | - |

Common debris (original `getDebris`): 16 `plate_titanium`, 20 `plate_steel`,
12 `plate_aluminium`, 1 `thruster_large`. The doomsday row has `getDebris() == null` and
`getDebrisRareDrop() == null` in the original, so its ported lists are empty.

### Fallout

* `FalloutRain` scale (radius in blocks) is the `falloutScale` column above.
* Per column the fallout layer is placed with chance `0.1 - ((dist / 100) - 0.7)^2` on top of the
  first solid block; the column is abandoned after 3 solid blocks; flammables inside 65% catch
  fire with a 1 in 5 chance; volcano cores become rad volcano cores.
* `fDelay = 4` ticks between chunk passes, `mk5 = 50` ms per pass.
* Chunk radiation: **deviation**, see below.

## Registration

`MissileRegistration.register(modBus)` now chains `NukeRegistration.register(modBus)` after
`Missile3Registration`; `HbmPort` is not edited. Ids are the original ones:

* items `missile_nuclear`, `missile_nuclear_cluster`, `missile_mirv` (alias), `missile_volcano`,
  `missile_doomsday`, `volcano_core`, `volcano_rad_core`;
* blocks `fallout`, `volcano_core`, `volcano_rad_core`;
* entity types `entity_nuke_mk5`, `entity_fallout`, `entity_effect_torex`
  (`EntityMappings` names).
* The warheads `warhead_nuclear` / `warhead_mirv` / `warhead_volcano` and the item `fallout`
  already exist in `MissingItems2Registration`; `NukeRegistration` reuses them instead of
  registering duplicates.
* Creative: the five tier 4 items in `COMBAT`, both cores in `BUILDING_BLOCKS`.

## Deviations

Server-side / gameplay:

1. **No Torex particle simulation.** `EntityNukeTorex` is reduced to the synced scale
   (`squirt(scale * 0.01) * 1.5` clamped to 0.5..5), the derived core/convection/torus/roller
   sizes and the original `45 * 20 * scale` lifetime. No cloudlets, no shock/ring/condensation
   shells, no lightning, no sound. It is a no-render entity.
2. **No renderer or particles for the fallout rain.** The original drew falling ash client side.
   The rain still stamps fallout blocks; it is invisible in this port.
3. **Chunk radiation is a documented bridge.** The 1.7.10 MK5 wrote *no* chunk radiation: it
   contaminated entities (`radiate`) and left the long lived contamination to the fallout blocks.
   The port feeds the ported chunk radiation system with `6.0F` RAD per chunk, deposited once at
   ground zero and once per chunk the rain processes. `6.0` is not invented: the original fallout
   block's hazard is `HazardRegistry.fo * powder * 2 = 10 * 3 * 2 = 60` and every original hazard
   block emits `hazard * 0.1` per 20 ticks (`BlockHazard`/`BlockHazardFalling`). The deposit is per
   chunk (not per placed block) so a dense fallout field cannot stack into an unbounded reading.
4. **MIRV does not split.** The slice brief mentions a MIRV split, but the 1.7.10
   `EntityMissileMirv` is a single `statFac(missileRadius * 2)` blast; the port transfers that
   source value and the test pins strength 400 / length 200. `warhead_mirvlet` and the
   custom-assembly multi-warhead missiles are not part of this slice.
5. **Chunk loading** uses `ServerLevel#setChunkForced` for the single center chunk
   (`ForgeChunkManager` does not exist on 1.20.1); it is released on removal. Chunks outside the
   forced one are never generated by the ray: positions in unloaded chunks are skipped instead of
   loading them.
6. **Achievement and satellite hooks omitted.** `triggerAchievement(MainRegistry.achManhattan)`
   and `SatelliteDetector.reportEvent` have no ported counterpart.
7. **NBT is a superset.** The original only saved `ticksExisted` (a reloaded MK5 therefore reset
   `strength` to 0 and died); the port saves strength, speed, length, fallout and fallout add as
   well, so the entity survives a save/load cycle.
8. **Fallout rain content.** `FalloutConfigJSON` (grass to waste earth, sand to trinitite, ore
   scorching, ...), `EntityFallingBlockNT`, the crater biomes and the ash particles are not
   ported. The fallout layer, the fire and the volcano core conversion remain. The column scan
   walks the 1.20.1 world height (320..-64) instead of the fixed 255..0 of 1.7.10.
9. **`block_fallout` (Block of Fallout) is not ported.** It is a `BlockHazardFalling` that needs
   the hazard registry and the falling-block entity; the nuke only ever places the thin `fallout`
   layer, which is ported. The `fallout` *item* already existed.
10. **The fallout block has no `BlockItem`.** 1.20.1 has one item namespace and `hbm:fallout` is
    already the material item; the 1.7.10 block and item could share the name because the
    registries were separate. The block still drops the `fallout` item and is placed by the rain.
11. **Volcanic lava is vanilla lava.** `volcanic_lava_block` is a Forge fluid with a solidification
    chain (basalt/ore_basalt) that this slice does not port; the 3x3x3 cube uses `minecraft:lava`.
12. **Volcano core is static.** The original `TileEntityVolcanoCore` grows the volcano, blasts
    magma channels, melts the surface and spews shrapnel. The port keeps the original unbreakable
    block, resistance 10,000 and texture; the fallout rain still converts it to the rad core.
13. **Recipes: none.** Every original recipe is an assembly-machine recipe requiring titanium/lead
    cast plates, U235/U238/Pu239 billets, deuterium, `det_nuke` and advanced circuits, and the
    ported assembly machine only carries the plate recipes. The tier 4 items are creative only.
14. **Pickaxe/shovel tags** live in the slice-local fragments `merge/nuke/mineable_pickaxe.json`
    and `merge/nuke/mineable_shovel.json`; the merge step appends them to
    `data/minecraft/tags/blocks/mineable/*.json`. Both blocks are cosmetic for tools (the cores
    are unbreakable, the fallout layer drops its item regardless), so leaving the shared tag files
    untouched loses no behaviour.

## Lang

`merge/nuke/lang_<locale>.json` for all ten port locales, generated by
`merge/nuke/build_lang.py` from the original 1.7.10 lang files (UTF-8, original values, en_US only
when the locale has no entry). Fallbacks used:

* `fr_fr`: `item.missile_volcano.name`, `item.missile_volcano.desc`, `item.warhead_volcano.name`,
  `item.fallout.name`, `tile.fallout.name`, `tile.volcano_core.name`,
  `tile.volcano_rad_core.name`, `item.missile.fuel.jetfuel_loxy`
* `de_de`, `it_it`, `pl_pl`: `item.missile.fuel.jetfuel_loxy`
* `pl_pl`: `tile.volcano_rad_core.name`

`item.missile.fuel.jetfuel_loxy` is missing from the port's existing `en_us.json`; the fragment
supplies it for the tier 4 tooltip.

## Tests

11 new game tests in `com.hbm.port.nuke.NukeGameTests`:

1. `nukeContentIsRegistered`
2. `statFacTableMatchesTheOriginal` (strength/speed/length/damage/radiation/fallout tables)
3. `explosionDestroysBlocksAndLeavesRadiation` (blocks removed, chunk rad, cow contaminated)
4. `falloutRainStampsTheOriginalFalloutLayer` (chance curve, layer placement, core conversion)
5. `nuclearMissileSpawnsTheMissileRadiusNuke` (strength 200 + reduced torex scale)
6. `mirvWarheadUsesTheDoubledRadius` (strength 400, fallout scale 500)
7. `doomsdayWarheadAddsOneHundredFalloutUnits` (fallout add 100, scale 350)
8. `volcanoWarheadExplodesAndBuildsTheCore` (26 lava cells, core, destroyed platform)
9. `nukeAndFalloutRoundTripThroughNbt` (MK5, rain, torex)
10. `tier4MissileTableMatchesTheOriginal` (tier/form/fuel/radii/debris/rare drops/alias)
11. `tier4MissileRoundTripsThroughNbt` (profile index 14, target, velocity)

Existing tests untouched: 937. Total: 948.

Final run (`.\gradlew.bat build runGameTestServer --console=plain`, `run/world` deleted first):

```
948 GAME TESTS COMPLETE
All 948 required tests passed :)
BUILD SUCCESSFUL
```

Full tail in `merge/nuke/TEST_OUTPUT.txt`.
