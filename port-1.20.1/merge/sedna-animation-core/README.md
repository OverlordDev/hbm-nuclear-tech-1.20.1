# Sedna animation bus core

First part of the full Sedna animation port: the keyframe bus itself, copied from `com.hbm.render.anim` into `com.hbm.port.client.anim` with the package adapted and the `ClientConfig.GUN_ANIMATION_SPEED` factor fixed at 1.0 (the port has no equivalent config yet).

## Ported

- `BusAnimationKeyframe`: every interpolation type and easing curve from the original (constant, linear, the sine variants, Blender bezier solving, and the back/bounce/circ/cubic/elastic/expo/quad/quart/quint/sine easing functions).
- `BusAnimationSequence`: per-dimension keyframe lists, `addPos`/`addRot`/`hold`/`holdUntil`, time multiplication and `getTransformation(millis)`, which evaluates the 9 transform dimensions plus offset and rotation order.
- `BusAnimation`: named buses, total duration and `getTimedTransformation`.
- `AnimationBusGameTests`: linear interpolation and last-frame hold, default scale, the original CONSTANT semantics (a constant keyframe holds during the following segment), SIN_FULL quarter-time easing, and named bus lookup/duration.

## Rails and first consumer

- `GunAnimations` is the port of `HbmAnimations`: nine hotbar slots with eight rails, keyed by item id, with expiry and item-change cancellation. The 1.7.10 start packet is unnecessary because the gun state machine is already synced in item NBT.
- `GunAnimator` starts the original `XFactoryEnergy` RECOIL bus on every shot and applies its translation through the ported bus instead of the previous ad-hoc curve.
- `GunAnimationData` carries the ported `XFactory762mm.LAMBDA_MINIGUN_ANIMS` buses for the minigun family (EQUIP, CYCLE, CYCLE_DRY, RELOAD, INSPECT), and `GunAnimator` starts them on the matching state transitions, applies EQUIP/RECOIL to the gun and ROTATE to the `Barrels` part.
- The same layer now carries `XFactory762mm.LAMBDA_MAS36_ANIMS` (EQUIP, CYCLE, CYCLE_DRY, RELOAD, JAMMED, INSPECT, including the magazine-aware BULLET bus) and applies `STOCK`, `BOLT_TURN`, `BOLT_PULL` and `LIFT` to the MAS36 model parts.
- `XFactory9mm.LAMBDA_UZI_ANIMS` is ported for `gun_uzi`/`gun_uzi_akimbo` (EQUIP, CYCLE, CYCLE_DRY, RELOAD, JAMMED, INSPECT), with the generic bus-to-part map covering `MAG`, `SLIDE`, `STOCKFRONT`, `STOCKBACK`, `CLIP`, `BULLET` and `BULLETS`, plus `YEET`/`SPEEN` on the whole gun.
- `XFactory9mm.LAMBDA_GREASEGUN_ANIMS` is ported too; the greasegun spec now lists its six OBJ parts, `STOCK` moves the stock on Z (negated, as the original), `HANDLE`/`FLAP` rotate around their original pivots, `TURN` rotates the gun while not aiming, and the chambered `Bullet` part is skipped when the BULLET bus moves it away.
- `AnimationLoader` is ported from the original Blender-JSON loader (classpath resources instead of the Minecraft resource manager; the original's unpopulated `rotmode` map is kept verbatim). All six original animation files are copied into the port resources.
- `gun_spas12`, `gun_lag`, `gun_am180`, `gun_stg77`, `gun_congolake` and the three flamethrower variants now read their buses from the original JSON files with the original per-animation mappings.
- `GunAnimator` also starts `RELOAD_CYCLE`/`RELOAD_END` from the reload decider's last animation and `JAMMED` from the jammed state.
- `XFactory12ga.LAMBDA_LIBERATOR_ANIMS` is ported (the original switch body copied verbatim into `liberator(type, ammo)`); `BREAK` rotates the barrel and `LATCH` the latch around their original pivots, and the four shell buses translate `Shell1..4`.
- `XFactory12ga.LAMBDA_SHREDDER_ANIMS` is ported the same way for `gun_autoshotgun`/`gun_autoshotgun_shredder`; the magazine combines `MAG` with the `SPEEN` pivot rotation and the shell strip uses `MAG` plus the `CYCLE` pivot rotation.
- `XFactory12ga.LAMBDA_SEXY_ANIMS` is ported for `gun_autoshotgun_sexy`; the barrel translation, recoil-spring stretch, hood and lever pivots, lock-spring compression and magazine rotation all use the original pivots. The procedural belt/shell rendering of the original is still not ported.
- `XFactory12ga.LAMBDA_MARESLEG_ANIMS` is ported; the lever rotates around its pivot, the shell translates with the `SHELL` bus, and `TURN`/`FLIP` act on the whole gun.
- `XFactory12ga.LAMBDA_MARESLEG_SHORT_ANIMS` is ported for the akimbo/short/broken mareslegs, including its original fallback to the long maresleg data.
- `XFactory22lr.LAMBDA_STAR_F_ANIMS` is ported for `gun_star_f`/`gun_star_f_akimbo`; the hammer rotates around its pivot, the slide uses its scaled translation and the magazine carries the bullet.
- `XFactory10ga.LAMBDA_DOUBLE_BARREL_ANIMS` is ported for the double barrel and its sacred dragon variant; barrel, buckle, lever and shell pivots match the original.
- `XFactory762mm.LAMBDA_CARBINE_ANIMS` is ported; the slide, magazine, carried bullet (`MAG` + `REL`) and bayonet stab are applied to their parts.
- `XFactory44.LAMBDA_HENRY_ANIMS` is ported for the three Henry variants; sight, hammer, lever and front pivots plus the carried bullet are applied to their parts, and the inspect roll rotates the gun.
- `XFactory556mm.LAMBDA_G3_ANIMS` is ported; the bolt, plug/handle and magazine (with its two-axis `SPEEN` pivot) animate their parts.
- `XFactory44.LAMBDA_HANGMAN_ANIMS` is ported; the lid rotates around its pivot, the magazine and bullet strip move together, and the `TURN` Y rotation now also applies (fixing the double barrel's turn).
- `XFactoryBlackPowder.LAMBDA_PEPPERBOX_ANIMS` is ported; the cylinder, hammer and trigger move on their buses and the speedloader/shot parts are shown only while their buses are active.
- `XFactory44.LAMBDA_LILMAC_ANIMS` is ported together with its `LAMBDA_NOPIP_ANIMS` fallback; the heavy revolver's pivot, cylinder, hammer and bullet/casing parts follow the original buses and the bullet strip is hidden on `RELOAD_BULLETS_CON`.
- `XFactory357.LAMBDA_ATLAS_ANIMS` is ported; the barrel, latch, drum (with its push) and hammer of the light revolver follow the original buses.
- `XFactory357.LAMBDA_DANI_ANIMS` is ported: a three-turn equip spin, with every other animation falling back to the ATLAS data as in the original.
- `XFactoryEnergy.LAMBDA_TESLA_ANIMS` is ported; the cog spins on its pivot and the capacitor ring is drawn up to eight times from the magazine amount, exactly like the original renderer.
- `XFactoryAccelerator.LAMBDA_TAU_ANIMS` is ported; the rotor spins around its pivot from the `ROTATE` bus, with the original cycle, alt-cycle, inspect and spin-up sequences.
- `XFactoryAccelerator.LAMBDA_COILGUN_ANIMS` is ported; its `RELOAD` bus rotates the whole gun, as the original renderer does.
- `XFactoryAccelerator.LAMBDA_NI4NI_ANIMS` is ported; the cylinder and its highlights rotate around their pivot on the `DRUM` bus.
- `XFactoryCatapult.LAMBDA_FATMAN_ANIMS` is ported; the lid and gauge rotate around their pivots, the handle, piston and mini-nuke translate, and the loaded-part draw now also runs through the part animation.
- `XFactoryFolly.LAMBDA_FOLLY_ANIMS` is ported; the barrel, shell and breech translate on their buses and the cog rotates around its pivot inside the breech.
- `XFactoryRocket.LAMBDA_PANZERSCHRECK_ANIMS` is ported; the rocket translates on its bus and the reload tilts the whole launcher.
- `XFactoryRocket.LAMBDA_QUADRO_ANIMS` is ported; the rocket rack follows `RELOAD_PUSH` and the launcher tilts with `RELOAD_ROTATE`.
- `XFactoryRocket.LAMBDA_FLIEGERFAUST_ANIMS` is ported; the drum and its nine rocket tubes share the drum transform, the rocket count follows the magazine while unloading, and the reload tilts the launcher.
- `XFactoryRocket.LAMBDA_MISSILE_LAUNCHER_ANIMS` is ported; the front hatch, barrel and loaded missile share the original opening pivot and their own offsets.
- `XFactoryDrill.LAMBDA_DRILL_ANIMS` is ported; the three pistons oscillate out of phase, the back and front drill heads counter-rotate, and the deploy offset moves the gun. The seamless continuation now reads the previous DEPLOY/SPEED/SPIN values exactly like the original.
- `XFactoryFlamer.LAMBDA_CHEMTHROWER_ANIMS` is ported (the equip motion; the chemthrower has no other animation).
- `XFactory50.LAMBDA_M2_ANIMS` is ported (equip and recoil on the whole gun; the M2 has no other animation).
- `XFactory40mm.LAMBDA_FLAREGUN_ANIMS` is ported; the hammer and break-open barrel pivot around their original points, with the flare riding the barrel and the `SHELL` offset.
- `XFactory40mm.LAMBDA_MK108_ANIMS` is ported; the barrel, lid pivot and drum follow their buses, with the shell count bus from the magazine.
- `XFactory50.LAMBDA_AMAT_ANIMS` is ported; the bolt turns and pulls around its pivot and the bipod hinges swing on both axes.
- `XFactory75Bolt.LAMBDA_BOLTER_ANIMS` is ported; the magazine translates, the chambered bullet hides when it is seated and the gun tilts during reload and jams.
- `ArmorNCRPAMelee.playAnim` is ported for `gun_pa_melee` (equip, both arm swings and the sweep), and the two power-armor arm parts are posed with the original transform sequence from the renderer.
- `Lego.LAMBDA_DEBUG_ANIMS` is ported for `gun_debug`, reusing the heavy-revolver part poses for its cylinder, pivot, hammer and bullet strip.
- The sexy belt is now procedural like the original: `GunPartAnimation.shellChain` strings seven shells together from the loaded/unloaded angle tables, and `ItemObjRenderer` draws a Belt slot plus a Shell for each segment, interpolated by the reload and cycle buses.
- Whole-gun translations (recoil, equip, lift, yeet, drill deploy and bayonet stab) are now multiplied by the gun's model scale instead of fixed magic factors, matching the original renderers, which apply them after `glScaled(scale)`.
- `AnimationBusGameTests` additionally pins the rail expiry and item-key rules, the minigun bus values, the MAS36 bus presence, the UZI magazine bus, the greasegun flap bus and that the JSON animations load with a positive duration.

## Still to come

The original animation data lives across the `XFactory*` weapon classes and is consumed by about forty `ItemRender*` renderer classes with bespoke part transforms. Hooking the ported bus into `ItemGunBase` state changes and porting those per-gun definitions and transforms is the next stage; the ported core is what they will run on.
