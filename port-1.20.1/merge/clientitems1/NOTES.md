# clientitems1 — weapon item renderers, missile parts, mask models/overlays, ObjTester POD

Port of the 1.7.10 client renderers the audit (§D) lists as missing: the `ItemRender*`
family (26 files under `render/item` plus the 58-file Sedna weapon subfamily), the mask
worn models (`ModelGasMask`, `ModelM65`) and blur overlays, and `RendererObjTester`
(dropship POD). New package `com.hbm.port.client.items1`. All models/textures are
byte-identical copies of the originals (315 files; SHA-256 pins in the tests).
`HbmPort.java` is untouched: `ClientItems1Client` self-subscribes

(`@Mod.EventBusSubscriber(Dist.CLIENT)`, the `MobClient` pattern), and the shared item
classes gained a Dist-guarded `initializeClient` hook delegating to
`ClientItems1.attach` (the `DoorItem` precedent). No merge call is required; the guard
makes any future explicit `register` call harmless.

Note on scope vs. the task text: at this HEAD (074fbecbc) there is no
`com.hbm.port.client.tesr` / `clienttesr1` batch in the tree, so nothing here duplicates
it — but its machine TESRs are also not available to reuse, which is why the
`ItemRenderLibrary` block-item entries (other than `obj_tester`, ported here) stay
skipped below.

## Files

New, all in `com.hbm.port.client.items1` (lines):

| File | Lines | Role |
|---|---|---|
| `GunSpec.java` | 174 | Pure-data per-gun spec (transforms, model/texture, parts). No client refs. |
| `GunSpecs.java` | 213 | The 44-gun table (see mapping below). |
| `MissilePartSpecs.java` | 158 | Transcribed `MissilePart.registerAllParts` table (117 parts). |
| `ClientItemObjMesh.java` | 128 | OBJ loader (tri + quad fan, optional vt/vn, negative indices); missing file → empty mesh + sprite fallback. |
| `ItemObjRenderer.java` | 270 | BEWLR base + sprite fallback + the Sedna `Gun` renderer (all contexts). |
| `OtherRenderers.java` | 405 | Grenade, generic missiles, battery pack, boltgun, chainsaw, transformer. |
| `CustomMissileRenderers.java` | 137 | Missile-part item renderer + assembled custom missile (MissilePronter stack). |
| `B92Model.java` | 58 | `ModelB92` box-for-box LayerDefinition (21 boxes). |
| `B92ItemRenderer.java` | 52 | `ItemRenderGunAnim` transform chains. |
| `MaskModels.java` | 114 | `ModelGasMask`/`ModelM65` LayerDefinitions + head-pivot render. |
| `MaskArmorLayer.java` | 82 | Worn-mask render layer (filter shapes only when fitted). |
| `ObjTesterRenderer.java` | 102 | Dropship POD BER + soyuz-module item renderer. |
| `ClientItems1Client.java` | 100 | Layer/BER/layer/overlay registration subscriber. |
| `ClientItems1.java` | 135 | `attach(item, consumer)` resolution (GunFactoryClient/ClientProxy tables). |
| `BoltgunItem.java` / `ObjTesterItem.java` | 22 / 23 | Item classes for the two plain-`Item` registrations. |
| `ClientItems1GameTests.java` | 342 | 11 tests, batch `clientitems1`. |

Modified (hooks and supplier swaps only; no behaviour change):

| File | Change |
|---|---|
| `weapon/ItemGunBase.java` | +6: `initializeClient` hook (covers all Sedna guns + B92 subclass). |
| `missile/MissileItem.java`, `missile/assembly/ItemCustomMissile.java`, `missile/assembly/ItemCustomMissilePart.java` | +6 each: hook. |
| `weapon/grenade/ItemGrenadeUniversal.java`, `item/battpack/ItemBatteryPack.java`, `material/tool/special/ChainsawItem.java`, `material/tool/HbmSwordItem.java`, `HbmPickaxeItem.java`, `HbmAxeItem.java` | +6 each: hook. |
| `block/watz/WatzRegistration.java` | `boltgun` supplier `Item` → `BoltgunItem` (1 line). |
| `block/final1/Final1Registration.java` | `obj_tester` item supplier → `ObjTesterItem` (1 branch in `add`). |
| 203 item model JSONs | parent → `minecraft:builtin/entity` (required for BEWLR invocation); the previous `layer0` texture is kept verbatim as `particle`. |
| `item/battpack/BattPackGameTests.java`, `material/tool/ToolGameTests.java`, `material/tool/advanced/AdvancedToolGameTests.java` | Honest consequential update: accept `builtin/entity` + `particle` (same texture) for the BEWLR-covered items; texture-identity assertions unchanged. |

Assets: 315 byte-identical copies — 82 OBJs (`models/weapons/*.obj` ×31,
`models/missile_parts/*.obj` ×42, `models/machines/battery.obj`, `models/armor/ncrpa.obj`,
`models/dropship.obj`, `models/soyuz_module.obj`, and the five generic-missile models),
weapon/grenade/battery/missile/mask/overlay textures, the three mask model textures,
`ModelB92SM.png`, the dropship and soyuz-capsule textures, and 14 overlay PNGs. Lang: **no new keys** (no new items); `lang_<code>.json` ×10 are empty
objects for the merge tooling.

## Renderer mapping (original → port)

Sedna guns: original `GunFactoryClient` item → renderer class → `GunSpec` transforms.
Base setups are the original `ItemRenderWeaponBase` ones verbatim (third-person
0.125 scale, rotZ 15 / rotY 12.5 / rotX 15, translate (3.5,0,0); akimbo rotX 10 /
translate (5,0,0); inventory scale(1,1,-1), translate (8,8,0), rotZ 225, rotY 90;
entity 0.125, rotY -90). Aim endpoints below are the original `standardAimingTransform`
arguments with the 0.8 offset multiplied in. 44 specs:

| Port item(s) | Original renderer | Model / texture | Notes |
|---|---|---|---|
| gun_pepperbox | ItemRenderPepperbox | pepperbox | fpZ 1.5; parts Grip/Cylinder/Hammer/Trigger |
| gun_light_revolver (+_atlas) | ItemRenderAtlas | bio_revolver | texture per variant |
| gun_light_revolver_dani | ItemRenderDANI | bio_revolver | celestial right / lunar left; akimbo |
| gun_heavy_revolver (+_lilmac, _protege) | ItemRenderHeavyRevolver | lilmac | unscoped aim (no mods) |
| gun_henry (+_lincoln) | ItemRenderHenry | henry | aim rotX -2.5 kept |
| gun_maresleg (+_broken) | ItemRenderMaresleg | maresleg | long-barrel inv branch |
| gun_maresleg_akimbo / gun_uzi_akimbo / gun_minigun_dual | *Akimbo | maresleg / uzi / minigun | no-aim FP; mirror parts GunMirror/GunDual on left |
| gun_greasegun | ItemRenderGreasegun | greasegun | clean variant tex dropped (no refurb state) |
| gun_lag | ItemRenderLAG | mike_hawk | FP rotY 90 kept; BusAnimation at rest |
| gun_uzi | ItemRenderUzi | uzi | saturnite tex dropped (no material state) |
| gun_g3 (+_zebra) | ItemRenderG3 | g3 | unscoped aim; attachments excluded |
| gun_stg77 | ItemRenderSTG77 | stg77 | |
| gun_carbine | ItemRenderCarbine | carbine (huntsman.png) | unscoped aim; scope/bayonet excluded |
| gun_minigun | ItemRenderMinigun | minigun | long-barrel inv branch |
| gun_mas36 | ItemRenderMAS36 | mas36 | unscoped aim |
| gun_tesla_cannon | ItemRenderTeslaCannon | tesla_cannon | YOMI plushie part tex dropped |
| gun_laser_pistol (+_pew_pew, _morning_glory) | ItemRenderLaserPistol | laser_pistol | texture per variant |
| gun_lasrifle | ItemRenderLasrifle | lasrifle | mods model/parts excluded |
| gun_bolter | ItemRenderBolter | bolter | FP/other rotY 180 kept; font label dropped |
| gun_tau | ItemRenderTau | tau | aim start == end |
| gun_coilgun | ItemRenderCoilgun | coilgun | FP rotY -90 kept |
| gun_n_i_4_n_i | ItemRenderNI4NI | n_i_4_n_i | translate-first TP kept; coin tint layers dropped |
| gun_flamer (+_topaz, _daybreaker) | ItemRenderFlamer | flamethrower | texture per variant |
| gun_fatman | ItemRenderFatMan | fatman | MiniNuke part when loaded (mininuke tex, balefire tex for NUKE_BALEFIRE); piston +3z unloaded |
| gun_folly | ItemRenderFolly | folly (moonlight.png) | |
| gun_panzerschreck | ItemRenderPanzerschreck | panzerschreck | Tube only (Shield is a mod) |
| gun_stinger | ItemRenderStinger | stinger | TP rotY 180, inv rotY 225 kept |
| gun_quadro | ItemRenderQuadro | quadro | Launcher only (Rockets is reload-anim) |
| gun_fliegerfaust | ItemRenderFliegerfaust | fliegerfaust | aimed FP rotZ -45 kept |
| gun_missile_launcher (+_laser) | ItemRenderMissileLauncher | missile_launcher | Missile part when magcount > 0 |
| gun_pa_melee | ItemRenderPAMelee | armor/ncrpa | arms pose (see deviations) |
| gun_b92 | ItemRenderGunAnim | ModelB92 boxes | box model, not OBJ |
| gun_pa_ranged | — (none in original) | sprite | faithful: original registers no renderer |

Non-gun items:

| Port item(s) | Original renderer | Model / texture |
|---|---|---|
| grenade_universal | ItemRenderGrenade | grenades.obj; layered body/label/fuze tints by filling/fuze colours |
| missile_test, missile_generic/-incendiary/-cluster/-buster/-decoy, missile_strong×4, missile_burst/-inferno/-rain/-drill, missile_nuclear/-cluster, missile_volcano/-doomsday/-doomsday_rusted | ItemRenderMissileGeneric | missile_micro/v2/strong/huge/atlas; per-type GUI scale/offset + spin |
| missile_custom + 117 mp_* parts | ItemRenderMissile / ItemRenderMissilePart + MissilePronter | missile_parts models/textures; thruster→fins→fuselage→warhead stack |
| battery_pack ×12 | ItemRenderBatteryPack | machines/battery.obj Battery/Capacitor by variant |
| boltgun | ItemRenderBoltgun | boltgun.obj Gun+Barrel |
| chainsaw | ItemRenderChainsaw | chainsaw.obj Saw + 20 animated Teeth |
| steel/titanium/alloy/cobalt/cobalt_decorated/starmetal/schrabidium/cmb/dnt swords; desh_sword; bismuth/volcanic/chlorophyte/mese pickaxes+axes | ItemRenderTransformer | sprite quads under the original pose arrays |
| obj_tester (block + item) | RendererObjTester / ItemRenderLibrary entry | dropship Pod+4 Legs (BER); soyuz_module item |
| gas_mask / gas_mask_m65 / _mono / _olde worn | ModelGasMask / ModelM65 | 64×32 / 32×32 box models; M65 filter shapes gated on fitted filter |
| gas_mask, gas_mask_m65, hazmat_helmet_red/_grey, hazmat_helmet, hazmat_paa_helmet, asbestos_helmet (view) | ArmorGasMask/ArmorModel/ArmorHazmat/ArmorAsbestos overlays | damage-indexed blur (gasmask/goggles ×6) or constant hazmat/asbestos overlay |

## Skipped (with reasons)

- Sedna renderers whose items are **not ported**: Debug, Flaregun, Am180, Liberator,
  CongoLake, SPAS12, StarF, StarFAkimbo, MK108, Chemthrower, Amat (×3 variants), M2,
  Shredder, Sexy (+heretic), Hangman, Aberrator, EOTT, DoubleBarrel (+sacred dragon),
  ChargeThrower, Drill. Also absent port items: gun_henry_counter, gun_minigun_lacunae/_hell.
- `ItemRendererHot` (hot ingots/blade), `ItemRendererMeteorSword` (meteorite swords),
  `ItemRenderBigSword`, `ItemRenderRedstoneSword`, `ItemRenderShim` (shimmer weapons and
  signs), `ItemRenderGavel`, `ItemRenderCrucible`, `ItemRenderFireExt`,
  `ItemRenderDetonatorLaser`: the items do not exist port-side.
- `ItemRenderBlock` (conveyor_wand absent), `ItemRenderDecoBlock` (steel_roof),
  `ItemRenderPoleTop`, `ItemRenderSatelliteReceiver`: block items already have baked
  models; their visuals belong to the block/TESR work, not this slice.
- `ItemRenderLibrary` (remaining ~69 block entries) and `ItemRenderLibraryDoors`: doors
  were already ported by the doors slices (DoorRenderer BEWLR); the rest delegate to
  machine TESRs that are not in this tree (see scope note), so porting them here would
  duplicate the TESR batch. `RenderTurret*`/`RenderNuke*` deferred from that batch are
  likewise absent at this HEAD; turret/nuke blocks keep their existing models.
- Generic-missile variants with no port item (stealth, shuttle, micro family, ABM,
  emp_strong) and the 5 missile chips (no rows in the original render table).
- `goggles` blur entry (item absent port-side; the same textures serve m65/red/grey),
  `ArmorFSB` generic overlay field and `ArmorLiquidator` overlay_dark (powered-armor
  territory, not mask items).

## Animation fidelity / deviations

- **Dropped (GL/shader/projection-only)**: the Sedna custom first-person projection, FOV
  scaling, viewbob sway and turn lag (`setupTransformsAndRender`); smoke nodes and
  muzzle/laser/gap flashes (no client `lastShot` state in the port); font labels drawn on
  Bolter/Folly/Stinger/MissileLauncher first-person views.
- **Static at rest**: all gun part animations (bolt, slide, hammer, drum, magazine…)
  because the ported `ItemGunBase` explicitly has no Sedna animation buses (its own
  class docs say so); pivot pairs therefore sit at their identity rest pose.
  Aiming is binary from the NBT `aiming` flag (the original lerps with prev-progress).
  Chainsaw swing and grenade pull-ring/body animations likewise rest; the chainsaw tooth
  run and inventory spins (missiles, parts, assembled missile) are time-driven and kept.
- **Weapon mods unported** in the port gun logic, so scoped variants use the unscoped
  aim endpoints and attachment parts (Scope, Silencer, Bayonet, Stock, Shield, short
  barrels, underbarrel/shotgun lasrifle parts, G3 attachments texture) are excluded —
  matching the original's no-mod configuration.
- FatMan balefire glint, NI4NI coin glow/tints and custom colours, TeslaCannon YOMI
  plushie texture, saturnite/clean-greasegun material textures: part-local texture
  effects without port state; parts draw with the base texture.
- PA melee first/third person delegate to the original PA component renderer; the port
  draws the `renderOther` arm pose in those contexts instead, and third person draws the
  arms (original EQUIPPED draws nothing without the component).
- GUI transforms convert the original 16px inventory math to block units (÷16);
  first-person keeps the original 180° yaw from `setupTransformsAndRender` minus its
  projection/viewbob. Nothing was visually verified in a running client (dedicated-server
  suite only), as with every port slice.
- Missing OBJ → empty mesh → sprite-quad fallback (originals always shipped assets).
- Masks: the vanilla armor layer still draws beneath the worn model (originals replaced
  it); scale is about the head pivot instead of the original model origin. The blur
  overlay draws whenever the helmet is worn (1.7.10 gated on its helmet-overlay path).

## Tests

`ClientItems1GameTests` (`@GameTest(batch = "clientitems1")`, 11 tests): gun spec count
(44) + every spec resolves to a registered `ItemGunBase` + Tau/Pepperbox spot values +
B92 not in the Sedna table; client renderer class presence from compiled bytes (incl.
missile table markers); 16 byte-identical asset pins (size + SHA-256 prefix); 117
missile-part specs resolve to `ItemCustomMissilePart` + thruster spot values; mask items
and all 18 overlay/model textures resolve; spec tables carry no `net/minecraft/client`
references (server-safe load); obj_tester/boltgun item classes + block entity type
resolve; `initializeClient`+`ClientItems1` hooks present in the 8 shared item classes'
bytes; empty-mesh/sprite fallback wiring + every spec model asset ships;
`builtin/entity` models installed for representative covered items; the 10 lang fragments
exist and parse.

Counts: no recipes or items added/removed — the recipe/item counts asserted across the
suite are untouched. Total suite: 2358 → **2369 tests** (+11).

Verification (`.\gradlew.bat build runGameTestServer`, `run/world` deleted first,
full log in `TEST_OUTPUT.txt`): run 1 — 5 failures (3 pre-existing model assertions this
slice legitimately changes, fixed honestly above; 2 own-test bugs, fixed).
Run 2 — only `dronerequesterdispatchendtoend` failed (timed dispatch; passed runs 1
and 3). Run 3 (saved) — only the listed known flake `landminetriggersonlywhenprimed`
failed; all 11 clientitems1 tests and the three updated tests pass. No commit made.
