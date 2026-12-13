# Nuclear bombs stage 2 (`nuke_custom`, `nuke_fleija`, `nuke_tsar`, `nuke_prototype`, `nuke_solinium`, `nuke_n2`, `nuke_fstbmb`)

Port of:

- `com.hbm.blocks.bomb.NukeCustom`, `NukeFleija`, `NukeTsar`, `NukePrototype`, `NukeSolinium`,
  `NukeN2`, `NukeBalefire`
- `com.hbm.tileentity.bomb.TileEntityNukeCustom`, `TileEntityNukeFleija`, `TileEntityNukeTsar`,
  `TileEntityNukePrototype`, `TileEntityNukeSolinium`, `TileEntityNukeN2`,
  `TileEntityNukeBalefire`
- `com.hbm.inventory.container.ContainerNuke*`, `com.hbm.inventory.gui.GUINuke*`
- `com.hbm.entity.logic.EntityNukeExplosionMK3`, `EntityBalefire`,
  `com.hbm.entity.effect.EntityCloudFleija`, `EntityCloudSolinium`,
  `EntityCloudFleijaRainbow`, `com.hbm.entity.projectile.EntityFallingNuke`
- items `tsar_core`, `fleija_*`, `solinium_*`, `n2_charge`, `egg_balefire`,
  `egg_balefire_shard`, `battery_spark`, `battery_trixite`, `igniter`, `custom_*`,
  `rod_quad` (lead/uranium/NP-237 variants)

All new code lives in `com.hbm.port.block.bomb.nuke`; the only change to stage 1 is that
`NukeBombRegistration.register(IEventBus)` calls `NukeBomb2Registration.register(modBus)`
(`HbmPort.java` is untouched). `NukeTorex` gained `statFacBale`/`setType`/`getTorexType`
and `statFacStandard` now returns the spawned entity.

## Bomb table

| id | slots | stack | radius / strength | path | cloud | gate |
|---|---|---|---|---|---|---|
| nuke_custom | 27 | 64 | computed (caps 150/200/350/350/100/250) | custom stage cascade | FLEIJA/RAINBOW cloud, standard/bale torex | none |
| nuke_fleija | 11 | 64 | 50 (`fleijaRadius`) | MK3 fleija `statFacFleija`, no fallout | `entity_cloud_fleija`, maxAge 50 | 2 igniter, 3 propellant, 6 core |
| nuke_tsar | 6 | 1 | 175 when stage 1, 500 when filled | MK5 `statFac`, fallout | standard torex | 4 lenses + man core; +1 tsar core = filled |
| nuke_prototype | 14 | 64 | 150 (`prototypeRadius`) | MK3 fleija `statFacFleija`, no fallout | `entity_cloud_fleija`, maxAge 150 | 4 cell_sas3, 4 quad uranium, 4 quad lead, 2 quad NP-237 |
| nuke_solinium | 9 | 64 | 150 (`soliniumRadius`) | MK3 solinium + 15k..250k RAD | `entity_cloud_solinium`, maxAge 150 | igniter/propellant/propellant/igniter/core/igniter/propellant/propellant/igniter |
| nuke_n2 | 12 | 64 | 200 (`n2Radius`) | MK5 `statFacNoRad` (no fallout) | standard torex | 12 n2_charge |
| nuke_fstbmb | 2 | 64 | 250 (balance constant) | balefire crater + `statFacBale` | balefire torex + lingering fire | egg_balefire + spark/trixite battery |

Custom nuke cascade (exact original branch order and offsets; the caller passes block centre
`x+0.5, y+0.5, z+0.5` and the stage code adds the same `+0.5` the original did):

| stage | condition | effect |
|---|---|---|
| euphemium | `euph > 0` | MK3 fleija carve 150 at the centre, rainbow cloud maxAge 50, explosion sound at volume 100000 |
| schrabidium | `schrab > 0` | `schrab += amat/2 + hydro/4 + nuke/8 + tnt/16`, cap 250; MK3 fleija + fleija cloud maxAge `(int)schrab` at +0.5 |
| antimatter | `amat > 0` | `amat += hydro/2 + nuke/4 + tnt/8`, cap 350; balefire blast range `(int)amat` at +0.5, balefire cloud at +5 |
| hydrogen | `hydro > 0` | `hydro += nuke/2 + tnt/4`, cap 350; salted fallout ×0.25; MK5 at +0.5 `.moreFallout((int)dirty)`, standard torex at +5 |
| nuclear | `nuke > 0` | `nuke += tnt/2`, cap 200; MK5 at **y+5** `.moreFallout((int)dirty)`, standard torex at +5 |
| TNT >= 75 | | MK5 no-rad at +0.5, standard torex at +5 |
| TNT > 0 | | vanilla explosion (`ExplosionLarge.explode`) at +0.5 |

Custom level gating (`tnt < 16` zeroes nuke, `nuke < 100` zeroes hydro, `nuke < 50` zeroes
amat/schrab, `schrab == 0` zeroes euph) and the `get*Adj` divisors are in `NukeCustomNuke`.
MULT entries keep the original `value * stackSize` per slot.

## Deviations

1. **Effects layer.** `NukeExplosion3`, `NukeBalefireExplosion` and `NukeCloud` are new ports
   of the MK3/balefire/cloud entities. The MK3 waste path (`waste = true`, vapor/waste block
   conversion + fallout rain) is not ported: none of the seven warheads used it.
   - F.L.E.I.J.A. carve: every block in the sphere is removed except the original
     `DecoBlockAlt` protection class, which has no ported equivalent; the port protects
     unbreakable blocks (negative destroy speed) instead.
   - Solinium conversion: grass/mycelium/waste earth/waste mycelium → dirt; cactus, sponge,
     vine, melon, pumpkin, leaves, logs, planks, flowers, saplings, crops and coral blocks are
     removed. The 1.7.10 `Material.coral` list entry has no 1.20.1 material and is covered by
     the coral block tag.
   - Balefire crater: height/depth curve, 1/10 fire chance and the `sellafield_slaked`
     conversion are kept. `ModBlocks.balefire` is not ported: vanilla fire is placed per
     column and one `entity_fire_lingering` balefire patch is spawned at ground zero. The
     schrabidium/euphemium cluster conversion is omitted (those blocks are not ported).
2. **No 3D renderers.** The seven blocks use static cutout cube models with the original
   16×16 textures; the original TESRs, the custom bomb's multi-part model and the falling
   bomb model are not reproduced. GUI textures are the original schematic PNGs, lowercased.
3. **Sounds.** `weapon.fstbmbPing`/`weapon.fstbmbStart` ogg files are copied and added to
   `sounds.json` under the lowercased registry ids `weapon.fstbmb_ping`/`weapon.fstbmb_start`
   (1.20.1 resource locations are case-sensitive/lowercase).
4. **Networking.** The original `networkPackNT` state sync is replaced by 10 `ContainerData`
   slots (7 custom levels as raw float bits, timer, started, loaded). The balefire text field
   and start button use menu button ids `0` and `1001..1999` (seconds + 1000) because 1.20.1
   menu buttons carry one int.
5. **Persistence.** The port also saves the custom levels and the balefire timer/started/
   loaded flags; 1.7.10 recomputed levels and reset the timer on reload.
6. **Items.**
   - `rod_quad` was a damage-subtype item (`BreedingRodType.LEAD/URANIUM/NP237`); the port
     registers `rod_quad_lead`, `rod_quad_uranium`, `rod_quad_np237` and uses those in the
     prototype gate. `cell_sas3` is reused from `MissingItems2Registration`.
   - `battery_spark`/`battery_trixite` are plain stack-1 items; the balefire bomb only reads
     their presence, so the original charge state never mattered.
   - Custom components whose items are not ported (`det_cord`, `det_charge`, `red_barrel`,
     `pink_barrel`, `yellow_barrel`, `block_schrabidium`, `cell_antimatter`,
     `cell_anti_schrabidium`, `ingot_semtex`, `ingot_pu240`, `nugget_plutonium`,
     `ingot_euphemium`, `nugget_euphemium`) are skipped by the lazily built table, exactly like
     an item that cannot be inserted. Because the only two EUPH entries are the unported
     euphemium ingot/nugget (the port has only plate/powder euphemium, which the original table
     did not accept), the euphemium stage cannot be armed through the grid; the gate and the
     rainbow/MK3 effect are still implemented and tested through `NukeCustomNuke.Levels`.
     Registering the two items here was rejected because it activated two dormant Silex recipes
     and broke that slice's recipe-count contract.
7. **Recipes.** None. Every original assembly-machine recipe needs unported ingredients
   (steel shells/lenses/circuits, Schrabidium plates, deuterium tanks), so the bombs and
   components are creative-only in the vanilla Combat tab, like stage 1.
8. **Drops.** `breakBlock`'s random item spray is `Containers.dropContents`; the block itself
   drops from a generated loot table (`survives_explosion`).
9. **Pickaxe tag.** The seven blocks are appended to the existing slice-local
   `data/hbm/tags/blocks/nukebombs_mineable.json`, which the vanilla pickaxe tag already
   includes; no vanilla tag file was edited.
10. **Lang.** `merge/bombs2/lang_<code>.json` has the original values for all 10 locales,
    with en_US fallback only where the original locale file has no key (notably fr_FR).

## Tests

`NukeBomb2GameTests` (15 tests): registration, placement facing, component gating, menu
layouts, shift-click direction, custom component table/caps, the full custom cascade, each
bomb's exact explosion parameters, balefire timer/start, prototype igniter, redstone/detonator,
NBT/drops, falling custom nuke, MK3 carve/solinium conversion, cloud lifetime.

Effects are asserted through the entity list returned by `NukeBomb2Effects`, then discarded
before the level ticks, so a 500-block Tsar or 250-block balefire crater never runs in the
test world.

### Pre-existing flake

`ExplosivesGameTests.fuseValuesAndTriggersMatchOriginal` queried three freshly spawned
`PrimedExplosiveEntity` objects with `level.getEntitiesOfClass` in the same tick. 1.20.1 only
returns entities from tracked entity sections, so that query intermittently missed the entity
depending on chunk/ticket timing (observed failing on the untouched slice). The test now uses a
small `primedNear` helper that scans `ServerLevel.getAllEntities()` with the same bounding box;
the size and fuse-range assertions and the cleanup are unchanged. This is the only edit outside
`com.hbm.port.block.bomb.nuke`.

## Test output

Run from `port-1.20.1` after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result (`TEST_OUTPUT.txt`):

```
[11:24:18] [Server thread/INFO] [minecraft/GameTestServer]: ========= 1106 GAME TESTS COMPLETE ======================
[11:24:18] [Server thread/INFO] [minecraft/GameTestServer]: All 1106 required tests passed :)
BUILD SUCCESSFUL in 5m 22s
```

1106 = the 1091 pre-existing tests + the 15 `NukeBomb2GameTests` tests.
