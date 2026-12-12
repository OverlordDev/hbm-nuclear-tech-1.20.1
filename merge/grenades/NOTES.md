# Universal grenade system — port notes

Sources: `src/main/java/com/hbm/items/weapon/grenade/*`, `com/hbm/items/weapon/ItemGrenade.java`,
`ItemGenericGrenade.java`, `com/hbm/entity/grenade/EntityGrenadeUniversal.java`,
`EntityGrenadeBouncy*`, `com/hbm/entity/projectile/EntityThrowableNT.java`,
`com/hbm/crafting/handlers/GrenadeCraftingHandler.java`, the grenade block of
`com/hbm/crafting/WeaponRecipes.java` and the `item.grenade_*` lang keys.

Everything lives in `port-1.20.1` under `com.hbm.port.weapon.grenade`.

## Files

| File | Port of |
| --- | --- |
| `GrenadeShell.java` | `ItemGrenadeShell.EnumGrenadeShell` |
| `GrenadeFilling.java` | `ItemGrenadeFilling.EnumGrenadeFilling` |
| `GrenadeFuze.java` | `ItemGrenadeFuze.EnumGrenadeFuze` |
| `GrenadeExtra.java` | `ItemGrenadeExtra.EnumGrenadeExtra` |
| `ItemGrenadeShell/Filling/Fuze/Extra.java` | the four `ItemEnumMulti` components |
| `ItemGrenadeUniversal.java` | `ItemGrenadeUniversal` (minus the animation/equip layer) |
| `EntityGrenadeUniversal.java` | `EntityGrenadeUniversal` |
| `GrenadePelletEntity.java` | the three `EntityBulletBaseMK4` configs the fillings use |
| `GrenadeEffects.java` | the filling/extra lambdas of `ItemGrenadeFilling` / `ItemGrenadeExtra` |
| `GrenadeExplosion.java` | `ExplosionVNT` + `EntityProcessorCrossSmooth` entity damage, `BlockAllocatorStandard` block damage |
| `GrenadeAssemblyRecipe.java` | `GrenadeCraftingHandler` |
| `GrenadeRegistration.java` | item/entity/serializer registration |
| `GrenadeGameTests.java` | 11 new game tests |

## Items

The 1.7.10 metadata items are split into one registry id per enum constant, the convention already
used by the ammo/circuit/part slices. The enum ordinals are unchanged because the grenade NBT stores
them.

| Item | Ids | Stack |
| --- | --- | --- |
| shell | `grenade_shell_frag`, `grenade_shell_stick`, `grenade_shell_tech`, `grenade_shell_nuke` | 4, 4, 2, 1 |
| filling | `grenade_filling_` + `powder he demo inc wp cluster emp plasma laser cluster_heavy nuclear nuclear_demo schrab` | 64 |
| fuze | `grenade_fuze_` + `s3 s7 s15 impact airburst` | 64 |
| extra | `grenade_extra_` + `glue proxy_fuze frag_sleeve triplex` | 64 |
| universal | `grenade_universal` | shell limit (max stack read from the NBT shell) |

All 27 sprites are the original `textures/items/grenade_*.png` files, copied to
`assets/hbm/textures/item/<id>.png`; every id has a `minecraft:item/generated` model. Names are the
original `item.grenade_*` values, moved to the port's default `item.hbm.<id>` keys in the lang
fragments.

Assembly NBT is unchanged: integer `shell`, `filling`, `fuze`, optional `extra`, holding the original
ordinals. Missing NBT falls back to FRAG / HE / S3 / no extra. The uncommon FRAG/STICK fillings,
TECH fillings and NUKE fillings are enforced by `GrenadeAssemblyRecipe`, exactly like the original
`compatibleShells` check.

## Fillings

`range` is the original `ExplosionVNT` size; the cross-smooth entity processor doubles it, so the
effective entity radius is `2 * range` (times `rangeMod`). Damage is
`fixedDamage * (1 - distance / effectiveRadius)`, halved for the thrower.

| Filling | Ordinal | Shells | Effect | Status |
| --- | --- | --- | --- | --- |
| POWDER | 0 | FRAG, STICK | entity explosion range 5 / damage 10 | exact |
| HE | 1 | FRAG, STICK | entity explosion range 7.5 / damage 25 | exact |
| DEMO | 2 | FRAG, STICK | range 5 / damage 10 + standard 16-ray block destruction, 5 block radius, drops at 1/5 | damage exact, block pass approximated |
| INC | 3 | FRAG, STICK | range 3 / damage 10, 6x2 lingering diesel fire for 200 ticks, fire in a 5^3 volume next to flammables | exact values |
| WP | 4 | FRAG, STICK | range 3 / damage 10, 6x2 phosphorus fire for 600 ticks (300 fire ticks), 7^3 ignition, haze smoke | values exact, haze particles approximated with campfire smoke |
| CLUSTER | 5 | FRAG, STICK | range 7.5 / damage 15 + 30 pellets (37 on FRAG), damage 15, life 100, gravity 0.04, speed 1.5, tiny explosion 1.5 | exact |
| EMP | 6 | TECH | range 3 / damage 15 energy damage | damage exact, `ExplosionNukeGeneric.empBlast` block disabling absent |
| PLASMA | 7 | TECH | range 5 / damage 50 | damage exact, original had no unique effect (TODO in 1.7.10) |
| LASER | 8 | TECH | range 2 / damage 5 tiny explosion + 30 damage hitscan on every living entity within 15 blocks with line of sight | damage/range exact, beam entity replaced by direct hitscan |
| CLUSTER_HEAVY | 9 | NUKE | range 7.5 / damage 15 + 15 pellets, damage 30, life 100, gravity 0.04, speed 1.5, standard explosion 5 | exact |
| NUCLEAR | 10 | NUKE | range 10 / damage 100 with the original 1.5 range modifier, 5x5 chunk radiation diamond (50 RAD/s / taxicab distance), mushroom sound/particles | damage/radius/radiation exact, visuals approximated |
| NUCLEAR_DEMO | 11 | NUKE | — | skipped: needs `BlockAllocatorStandard(64)` + `BlockMutatorFire` at nuke scale, which this slice does not reproduce |
| SCHRAB | 12 | NUKE | — | skipped: needs the unported `EntityNukeExplosionMK3` / `EntityCloudFleija` |

FRAG shell fragmentation: `standardFragmentation` is 25 pellets (38 with a FRAG shell, matching the
original `for (int i = 0; i < frags` float loop), damage 10, life 3, speed 10, two ricochets at 90°.

## Fuzes

| Fuze | Ordinal | Timer | Behaviour |
| --- | --- | --- | --- |
| S3 | 0 | 60 ticks | timed |
| S7 | 1 | 140 ticks | timed |
| S15 | 2 | 300 ticks | timed |
| IMPACT | 3 | 10 tick safety | explodes at the hit vector |
| AIRBURST | 4 | 30 tick safety | explodes when a block is within 10 blocks below |

Extras: GLUE sticks to the hit block face; PROXY_FUZE checks every third tick after tick 10 for a
living entity within 10 blocks (thrower excluded); FRAG_SLEEVE adds 25 frags (38 on FRAG);
TRIPLEX spawns three S3 grenades with the same shell/filling at 0.25 horizontal / 0.75 vertical
motion, 120° apart.

## Entity

`entity_grenade_universal` (MISC, 0.25 hitbox), no renderer/invisible. Original values:
throw speed = shell `yeetForce` (FRAG/TECH 1.0, STICK/NUKE 1.5), air drag 0.99, water drag 0.8,
gravity 0.03, bounce factor 0.5 (FRAG/TECH) or 0.25 (STICK/NUKE) on the hit axis and 0.8 on the
others, no ground despawn, self-hit delay 5 ticks. Impact detection is the original ray clip plus the
0.3-inflated entity box. The synced item stack carries the assembly NBT; timers, bounces, trail,
stuck block and thrower UUID are saved.

The draw/deployment counter (`HbmPlayerProps.grenadeDeployment`, the equip sounds and the 30/43 tick
hold) is not ported: the item throws immediately on right click. The shell draw durations remain as
data.

## Recipes

Ported from `WeaponRecipes` (ingredients exist in the port):

| Result | Count | Pattern | Keys |
| --- | --- | --- | --- |
| `grenade_shell_frag` | 4 | `B/P/S` | bolt_steel, plate_aluminium, shell_steel |
| `grenade_shell_stick` | 4 | `S/B/W` | shell_steel, bolt_steel, `minecraft:planks` |
| `grenade_filling_powder` | 4 | `F/I/F` | gunpowder, plate_polymer |
| `grenade_extra_glue` | 1 | ` P /PSP/ P ` | paper, slime_ball |

The assembly recipe is the port of `GrenadeCraftingHandler`: one shell + one filling + one fuze +
optional extra, no shape, `hbm:grenade_assembly`, special (not in the recipe book). It is registered
as a `SimpleCraftingRecipeSerializer` and its `RecipeType` is `minecraft:crafting`, so the vanilla
crafting table finds it.

Creative-only because ingredients are absent: TECH/NUKE shells (`WEAPONSTEEL` mechanism/shell), all
five fuzes (`safety_fuse`, smokeless powder), HE/DEMO/INC/WP/CLUSTER/EMP/PLASMA/LASER fillings
(`ball_dynamite`, high explosive ingot, red/white phosphorus, `pellet_cluster`, `cell_tritium`,
`crystal_redstone`), NUCLEAR/NUCLEAR_DEMO/SCHRAB fillings (`ball_tatb`, neutron reflector, CMB/SAS3),
and PROXY_FUZE/FRAG_SLEEVE (`safety_fuse`, `ducttape`).

## Registration

`GrenadeRegistration.register(IEventBus)` registers the item/entity/serializer deferred registers and
the creative listener (COMBAT tab: 27 component items and the original 475-combination assembly
matrix). `HbmPort` is not edited; the call hangs off `Guns6Registration.register`, the existing
weapon registration chain, and the method is idempotent.

## Deviations

1. No 3D renderer: the thrown grenade and the pellets are invisible, as allowed by the task.
2. Immediate throw instead of the deployment/draw counter; shell draw durations kept as data.
3. `LingeringFireEntity` gained `TYPE_PHOSPHORUS = 2` and the original 300 fire ticks so the WP
   filling can use the already ported fire entity. That is the only edit outside the grenade package
   besides the registration chain call.
4. Sounds: no `hbm:weapon.grenadeBounce`/`explosionTiny`/`ufoBlast` assets in the port, so vanilla
   `minecraft:entity.arrow.hit`, `minecraft:entity.generic.explode` and `minecraft:item.arrow.shoot`
   are used.
5. Explosion block density is a line-of-sight test from the centre and the six node points rather
   than the 1.7.10 AABB ray sampling; open-air damage is identical, partial cover is binary.
6. DEMO block destruction is the standard 16-ray allocator approximated with the same power budget,
   resistance cost and `1/size` drop chance; block entities and the exact `onBlockExploded` chain are
   not reproduced.
7. EMP block disabling (`ExplosionNukeGeneric.empBlast`) is absent.
8. LASER uses a direct line-of-sight hit for 30 damage instead of spawning `EntityBulletBeamBase`.
9. NUCLEAR visuals are an explosion emitter plus a loud explosion; the original `muke` aux particle,
   satellite report and mini-nuke sound are absent. Radiation uses `RadiationData` (and is subject to
   its config flag).
10. NUCLEAR_DEMO (64-ray nuke block/fire pass) and SCHRAB (nuke explosion entity) have no effect and
    are creative-only; their items still exist.
11. No dispenser behaviour is registered (the original had a custom `grenade_universal` dispense
    behaviour); `EntityGrenadeUniversal.dispensed` keeps the original placement/velocity maths for a
    later slice.
12. Damage sources are vanilla ones (`explosion`, `thrown`, `indirectMagic` for the laser); the 1.7.10
    DR/damage-class handler is not ported, so the class data on the fillings has no gameplay effect.

## Language

`merge/grenades/lang_<code>.json` contains all 10 locales (de_de, en_us, fr_fr, it_it, ja_jp, pl_pl,
pt_br, ru_ru, uk_ua, zh_cn), 27 keys each. Original `.lang` values are used where the locale has
them; fr_FR, it_IT and pl_PL had no grenade keys, so those three fragments carry the en_US values.
`en_us` is the fallback source for any individual missing key.

## Tests

`gradlew.bat build runGameTestServer --console=plain` from `port-1.20.1`, after deleting `run/world`.

11 new tests in `GrenadeGameTests`:

1. `grenadeItemsRegistered` — ids, translation keys, stack sizes, subtypes, 26 components, 475
   creative combinations and both entity types.
2. `assemblyNbtMatchesOriginal` — keys/ordinals, defaults, item NBT round trip, FRAG default stack 4,
   TECH stack 2.
3. `componentRecipesExact` — the four component recipes match, assemble the original counts and are
   selected by the recipe manager.
4. `assemblyRecipeMatchesOriginal` — special crafting recipe, exact NBT output, optional extra,
   incompatible shell, foreign item and duplicate shell rejection.
5. `throwPhysicsAndFuseTicks` — 1.0/1.5 throw speed, original spawn offset, fuze thresholds
   60/140/300/10/30, one item consumed, one entity spawned.
6. `timedFuzeExplodesAtSixtyTicks` — no explosion at 59 ticks, explosion at 60.
7. `powderAndHeDealOriginalDamage` — POWDER damage 10 at the centre, no damage at 12 blocks, HE kills
   at 2 blocks.
8. `incendiarySetsFireAndSpawnsLingeringFire` — fire blocks, 6x2 200-tick diesel entity, no block
   destruction.
9. `clusterSpawnsOriginalPelletCounts` — 37 pellets on FRAG, 75 with the frag sleeve, pellet values.
10. `grenadeNbtRoundTrip` — entity NBT round trip for assembly, trail and timers.
11. `glueSticksAndUnsupportedFillingsAreDocumented` — glue stickiness, exact implemented flags, only
    NUCLEAR_DEMO/SCHRAB unsupported and creative-only.

Result: 630 existing + 11 new = 641 tests, all passing. The tail of the run is in
`merge/grenades/TEST_OUTPUT.txt`.
