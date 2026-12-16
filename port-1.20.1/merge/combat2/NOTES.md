# Combat2 — armor-mod hooks, DR JSON config, jackt, maggots, VNT packets/classes

Closes the combat1 deviations listed in `merge/combat1/NOTES.md` (armor-mod tick/render/tooltip
hooks, DR JSON layer + tooltip event, jackt items, infected maggots, muke/balefire packets,
compat `Explosion`, exact `getBlockDensity`, player knockback packet, PLASMA/MICROWAVE/SUBATOMIC
classes) against the 1.7.10 originals in `com.hbm.handler.ArmorModHandler`,
`com.hbm.items.armor.ItemArmorMod`, `com.hbm.util.DamageResistanceHandler`,
`com.hbm.util.ArmorUtil`, `com.hbm.main.ModEventHandler{,Client}` (tick/hurt/tooltip dispatch),
`com.hbm.explosion.vanillant.*` and the three client packets. Forge 1.20.1 / 47.4.29.

## Files

New (5 files, 930 lines):

| File | Lines | Role |
|---|---|---|
| `port/armor/ArmorModEvents.java` | 177 | Common dispatch: living tick (`modUpdate` + modifier apply/remove on change), hurt (`modDamage`), tooltip (`addInfo` + installed-mods section). |
| `port/armor/CombatClientEvents.java` | 44 | Client adapters: tooltip expanded state (`Screen.hasShiftDown()` or armor-table screen) and `RenderPlayerEvent.Post` render dispatch. |
| `port/armor/Combat2GameTests.java` | 543 | 9 tests, batch `combat2`. |
| `port/explosion/CombatNetwork.java` | 174 | `hbm:combat` channel: knockback (3 floats), affected-blocks (original byte-delta format), aux muke (typed fields instead of NBT). |
| `port/explosion/CombatClientHandler.java` | 87 | Client sink: knockback add, `performClient` particle math, muke particles + hurt timers. Pattern copied from `SatelliteClientHandler`. |

Modified in place (no `HbmPort.java` change needed; it already calls
`CombatRegistration.register(modBus)` at line 393, and the new `FMLConstructModEvent`
self-registration is a guarded no-op second call):

| File | Change |
|---|---|
| `port/armor/ArmorModItem.java` (92) | Original hook surface: `appendHoverText` (applicable-to + slot lines), `addDesc`, `modUpdate`, `modDamage`, `getModifiers`, `modRender(Post,…)`. |
| `port/armor/IronCladdingItem.java` (62) | `getModifiers` with per-type `ArmorModHandler.UUIDs`, +0.5 knockback, name `NTM Armor Mod Knockback`, operation ADDITION (0); tooltip lines incl. original `resistence` spelling in `addDesc`. |
| `port/armor/AttachmentMaskItem.java` (95) | `appendHoverText` (green gas line, base lines, `GasMaskFilters.addTooltip` incl. blacklist) and `addDesc` (green line + filter lines, no blacklist, as original). |
| `port/armor/DamageResistanceHandler.java` (771) | JSON layer `init(Path)`/`reload(Path)`/`serialize`/`deserialize` + `ResistanceStats.serialize/deserialize`; nuclear creeper innate stats; `microwave` removed from the absolute set (below). |
| `port/armor/ArmorUtil.java` (269) | `checkForFiend{,2}` and documented no-op `resetFlightTime`. |
| `port/armor/CombatRegistration.java` (121) | `jackt`/`jackt2` items, construct self-registration, `CombatNetwork.register()`. |
| `port/explosion/ExplosionVNT.java` (133) | Real compat `Explosion`, rebuilt at `explode()`; affected blocks/players copied into `getToBlow()`/`getHitPlayers()`. |
| `port/explosion/EntityProcessorCross.java` (211) | Exact vanilla density sampling (max over nodes), blast-protection factor, bullet/grenade knockback exemption, detonate event. |
| `port/explosion/EntityProcessorStandard.java` (87) | Same density via the cross sampler, blast-protection factor, detonate event. |
| `port/explosion/EntityProcessorCrossSmooth.java` (96) | PLASMA/MICROWAVE/SUBATOMIC mapped to new `hbm:` damage types. |
| `port/explosion/ExplosionEffectStandard.java` (21) | Sends the affected-blocks packet (range 250) from the compat explosion. |
| `port/explosion/PlayerProcessorStandard.java` (25) | Sends the knockback packet to each affected `ServerPlayer`. |
| `port/explosion/BlockAllocator{Standard,Water,Bulkie,GlyphidDig}.java` | Resistance queried with `explosion.compat` instead of `null`. |
| `port/entity/glyphid/EntityGlyphid.java` (649) | `die()` infected-maggot branch (`2 + rand(3)`), `doesInfectedSpawnMaggots()`, `spawnParasiteMaggots(count)` with the original offset/motion formula. |
| `port/entity/glyphid/EntityGlyphidNuclear.java` (176) | `doesInfectedSpawnMaggots() == false`; infected death blast spawns `15 + rand(6)` maggots; muke aux packet (1% balefire). `explodeNuclear()` widened to public for tests. |
| `port/armor/CombatGameTests.java` | `stillBlockedPiecesStayAbsent`: jackt/jackt2 now expected registered (see Test updates). |

Assets: `textures/item/jackt{,2}.png` and `textures/armor/jackt{,2}.png` copied byte-identical
from the originals (hash-verified in the jackt test), generated item models
`models/item/jackt{,2}.json`, shaped recipes `data/hbm/recipes/jackt{,2}.json`, damage types
`data/hbm/damage_type/{plasma,microwave,subatomic}.json` (message id = class name, scaling
never, exhaustion 0 — the `laser.json` shape). Lang fragments `merge/combat2/lang_<code>.json`
for the 10 locales, 11 new keys each (`item.hbm.jackt{,2}`, 6 `armorMod.*`, 3 `death.attack.*`),
values from the original `.lang` files with English fallback (fr_fr: 1 of 11 translated in the
original, the rest English).

## Per-item status

| # | Original | Port | Status |
|---|---|---|---|
| 1 | `ItemArmorMod` hooks + `ModEventHandler` tick dispatch (modUpdate every tick; modifiers removed from previous piece and applied to the new one only on change) | `ArmorModEvents.tickArmorMods`: `modUpdate` each tick; apply/remove keyed on `ItemStack.matches` vs tracked previous armor; first tick reapplies (original `previousEquipment` started as empty slots) | Ported. Previous armor tracked in a `WeakHashMap` (no 1.7.10 `previousEquipment` array); the original's `HazardSystem.applyHazards(mod,…)` feed inside the same loop has no port call (hazards read worn stacks directly). |
| 2 | Hurt dispatch (`modDamage` per worn mod, slots 1..4) | `dispatchModDamage` on `LivingHurtEvent`, HEAD..FEET enum order | Ported (order deviation documented in the handler; no ported mod mutates the amount). |
| 3 | Client render dispatch (`RenderPlayerEvent.SetArmorModel`) | `RenderPlayerEvent.Post` dispatch in `CombatClientEvents` | Partially: dispatch ported, hook signature re-pointed (SetArmorModel does not exist in 1.20.1); the M65 worn-mask body (`ItemModGasmask.modRender` + `ModelM65`) is not ported — no port model class exists. |
| 4 | Tooltip: DR lines first, then installed-mods section (LSHIFT or armor-table GUI expands; loop `i < 8`, so slot 8 battery mods never show) | `ArmorModEvents.applyTooltip(event, expanded)`; client adapter computes expanded from shift key or the port `TableScreen` | Ported with two deviations: the expanded check uses the port's combined armor/weapon table screen instead of `GUIArmorTable` only, and the hazard-info/`HazardSystem` tooltip sections of the same original handler are not part of this slice. |
| 5 | `DamageResistanceHandler.init()` JSON layer: no file → defaults + `_hbmArmor.json` template (comment + serialize); file → full replacement; read failure → defaults | `init(Path)`/`reload(Path)` with the same semantics against `<config>/hbmConfig/`; `serialize`/`deserialize` byte-shape identical (registry-id item names, `null` set pieces, class-name entities) | Ported. Deviations: malformed JSON also falls back to defaults (original propagated), missing arrays deserialize as empty and unknown item ids are skipped (original NPE / null keys), entity class names map the 1.7.10 creeper names to port classes. This is **not** the `MachineDynConfig` rewrite protocol — the original armor file is only rewritten as the `_` template when absent. |
| 6 | DR `addInfo` tooltip lines | Wired into real tooltips via `ItemTooltipEvent` (client adapter) + `appendHoverText` for the mod items themselves | Ported. |
| 7 | `ArmorUtil.resetFlightTime` (reflection reset of `floatingTickCount`) | Documented no-op | Not expressible as-is: 1.20.1's anti-fly check is time-based (`firstFloatingTick`/80-tick counter in `ServerGamePacketListenerImpl`, no `floatingTickCount`), the same conclusion the port already reached in `PoweredArmorHandler`. Kept as a call-site-parity method. |
| 8 | `ArmorUtil.checkForFiend{,2}` (jackt chest + held shimmer sledge/axe) | Implemented by registry id | Ported but fails closed: `shimmer_sledge`/`shimmer_axe` items are not ported (only their heads/handle exist), so both checks are false until those weapons land. |
| 9 | `jackt`/`jackt2`: `ModArmor(aMatSteel, 1)`, recipes `S S/LIL/LIL` and `S S/LIL/III` (STEEL.plate, leather, ANY_RUBBER.ingot), DR PHYS 1/0.20 and 2/0.25, hazmat 0.1 in `HazmatRegistry` | Steel chestplate (defense 8, durability 30×16, enchant 5, toughness 0, repair `ingot_steel`), same recipes (`forge:plates/steel` tag, leather, `hbm:ingot_rubber`), DR defaults now resolve, textures/models byte-identical | Ported. deviations: ANY_RUBBER covers LATEX+RUBBER in the original; the port has no latex ingot, so the recipe uses `ingot_rubber` (the port's existing convention). The hazmat 0.1 registry entry: jackt carries no `ArmorAbilities`, so radiation resistance value is the plain-armor 0 — the `HazmatRegistry` 0.1 piece value is not reproduced (documented deviation, no test asserted it). |
| 10 | Infected maggots: base glyphid `2+rand(3)`, nuclear infected `15+rand(6)`, same offset formula; `EntityParasiteMaggot` 0.3×0.7, 8 HP, speed 1.0, damage 2, arthropod, 16-block player search | Entity already ported (`MobRegistration`); spawn mechanics now wired in `EntityGlyphid.die` and `EntityGlyphidNuclear.explodeNuclear`; nuclear base branch disabled via `doesInfectedSpawnMaggots()` | Ported. Loot: none in either version (no loot table / no drop override in the original). The `giblets` aux packet from the same original branch is not ported. |
| 11 | `AuxParticlePacketNT("muke")` + balefire flag (wave + flash particles, hurtTime 15/15, yaw 0) | `CombatNetwork.AuxMukeMessage` → `hbm:muke`/`hbm:muke_bf` particle + hurt timers, range 250 from `y+0.5` | Ported with substitutions: custom wave/flash particle entities become one `hbm:muke{,_bf}` particle; balefire roll is 1-in-100 only (the always-balefire polaroid branch has no port asset/id); `attackedAtYaw` has no 1.20.1 field (`hurtDuration` is the `maxHurtTime` rename). |
| 12 | Compat `Explosion` + Forge detonate event + resistance queries with exploder context | Real `net.minecraft.world.level.Explosion` kept on the VNT, `ForgeEventFactory.onExplosionDetonate` fired in both processors, allocators pass `explosion.compat` | Ported. Deviation: 1.20.1 compat fields are final and there is no `getRadius()`, so the compat object is rebuilt at `explode()` from the current VNT fields instead of mutating `exploder`/`explosionSize`. |
| 13 | `World.getBlockDensity` + cross-processor max over 7 nodes; blast-protection factor; bullet/grenade knockback exemption | `EntityProcessorCross.getBlockDensity` replicates the vanilla seen-percent sampling (grid `1/(size*2+1)`, x/z centering offsets, sample→blast collision rays), max over nodes; `ProtectionEnchantment.getExplosionKnockbackAfterDampener`; exemption for port `BulletMK4Entity`/`EntityGrenadeUniversal` | Ported exactly. |
| 14 | `ExplosionKnockbackPacket` (3 floats added client-side) + compressed affected-block packet (float origin/size, int count, signed-byte deltas, range 250) | Same wire formats on `hbm:combat`; `PlayerProcessorStandard` sends per player, `ExplosionEffectStandard` sends the compat block list; client math cloned in `CombatClientHandler.performAffectedBlocks` | Ported. Deviations: client particle names map hugeexplosion→`EXPLOSION_EMITTER`, largeexplode/explode→`EXPLOSION`, smoke→`SMOKE`; a zero delta (sample exactly at the blast point) is skipped instead of dividing by zero. Server-side push in the processors is kept, as the original also pushed motion server-side in addition to the packet. |
| 15 | PLASMA/MICROWAVE/SUBATOMIC classes (Sedna sources, ENERGY category, not absolute) | New `hbm:plasma/microwave/subatomic` damage types; `EntityProcessorCrossSmooth` maps them; DR category ENERGY (msgId match), absolute check false | Ported. Note: `microwave` was removed from `DamageResistanceHandler.ABSOLUTE_TYPES` — `ModDamageSource.microwave` was absolute, but the Sedna `BulletConfig` source the VNT classes use was not, and 1.20.1 has a single type for the name. |

## Test updates (with reasons)

* `CombatGameTests.stillBlockedPiecesStayAbsent`: the jackt-absence assertion is inverted —
  jackt/jackt2 are registered by this slice. The volcanic-lava/balefire block assertions in the
  same test are unchanged. No other existing test was edited.
* No machine recipe counts changed (Assembly/chemplant/anvil/plasma-forge/soldering/press/coils/
  CM/arc-welder/pyro/coker/cracking/fraction/refinery/solidifier/liquefactor/centrifuge/
  combination/crystallizer/arc-furnace/shredder/cyclotron/PUREX/exposure/SILEX/Bobmazon values
  from the task header are untouched; the two new recipes are vanilla shaped crafting recipes,
  not machine recipes).

## Tests (9 new, batch `combat2`)

`armorModTickAppliesIronKnockback` (base+0.5 exactly once, no stacking on re-tick, modifier
UUID/name/amount/operation exact, hurt dispatch leaves amount, removal on unequip),
`armorModTooltipHooksExact` (iron lines + `resistence` spelling, mono gas/bad-filter/3-blacklist
lines, full-mask filter block at 100%), `drJsonConfigParseApplyReload` (custom PHYS 3/0.5 →
damage 8.5 and `3.0/50%` line; file removal → defaults 15.2 + `_hbmArmor.json` template with
comment/`hbm:jackt`/`itemStats`; template-as-config round-trip 15.2; defaults restored),
`drTooltipEventOutputExact` (set header + 4 piece lines + FIRE `10.0/90%`, real
`ItemTooltipEvent` collapsed mods hint and expanded `Mods:` + addDesc),
`jacktItemsStatsRecipesAssets` (steel chestplate stats, durability = steel plate, byte-identical
textures, models, both recipe patterns cell-by-cell, DR 15.2/13.5, fiend chest-piece half),
`infectedMaggotSpawnBehaviour` (grunt 2–4 maggots, normal 0, maggot stats/arthropod/size,
nuclear 15–20 and dirt block intact), `vntDensityClassesAndCompat` (open density 1.0, sealed
0.0, class msgIds + ENERGY + none absolute, piercing 16.2/18/plasma-20, compat exploder +
toBlow), `packetCodecsRoundTrip` (all three messages byte-exact),
`stillBlockedAbsenceWithReasons` (shimmer weapons absent → fiend false, resetFlightTime no-op
callable, muke particle types present).

## Merge calls

None. `HbmPort.java` already calls `CombatRegistration.register(modBus)`; this slice only adds
items/network registration inside that guarded method (plus a construct self-registration for
isolated worktrees, no-op when merged). Lang merge: append each `merge/combat2/lang_<code>.json`
fragment into `assets/hbm/lang/<code>.json` (11 new keys per locale).

## Verification

`.\gradlew.bat build runGameTestServer --console=plain` from `port-1.20.1` after deleting
`run/world`, final run: **2440 GAME TESTS COMPLETE — 1 required test failed**:
`mushspreadtransposition` (plants2). Per the integrator this is a known pre-existing flake at
base 8bf7be4af (its structure row puts `abs.z` above build height; fixed on main in 8d05c158b by
relocating the test) and is untouched by this slice. All 9 `combat2` tests and every other
pre-existing test pass in that run; full output (blank lines stripped) in
`merge/combat2/TEST_OUTPUT.txt`. Earlier iterations of this slice also surfaced the known
listed flakes (`parasitemaggotisarthropodandhunts`, plus load-timing `tritiumpowerdelay` /
`spotlightinvertedpower`), all of which passed on re-run; no test was weakened. No commit made.
