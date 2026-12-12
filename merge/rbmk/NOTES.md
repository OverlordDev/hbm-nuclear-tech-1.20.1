# RBMK core – stage 1 port notes

Package: `com.hbm.port.machine.rbmk`
Source baseline: HBM 1.7.10 `com.hbm.tileentity.machine.rbmk.*`,
`com.hbm.blocks.machine.rbmk.*`, `com.hbm.items.machine.ItemRBMKRod`,
`com.hbm.handler.neutron.RBMKNeutronHandler` and the `ModItems` RBMK table.

## What was ported

### Dial table

`RBMKDials` keeps the original 25 keys, defaults and effective values. The original stores
them as world game rules and caches them per world; stage 1 keeps one static, mutable
`RBMKDials.Config` (exposed as `RBMKDials.config`), with the original `getX(Level)` getters and
setters for every value. `Config.reset()` restores the table.

| Key | Default | Effective |
|---|---|---|
| `dialSaveDials` | `true` | – |
| `dialPassiveCooling` | `2.5` | edge cooling per tick |
| `dialPassiveCoolingInner` | `0.1` | fully surrounded cooling per tick |
| `dialColumnHeatFlow` | `0.2` | horizontal heat equalization step |
| `dialDiffusionMod` | `1.0` | fuel core → hull diffusion multiplier |
| `dialHeatProvision` | `0.2` | hull → column heat transfer multiplier |
| `dialColumnHeight` | `4` (rule) | `getColumnHeight` = **3** (four blocks including the core) |
| `dialEnablePermaScrap` | `true` | – |
| `dialBoilerHeatConsumption` | `0.1` | heat per mB of ReaSim water |
| `dialControlSpeed` | `1.0` | control movement multiplier |
| `dialReactivityMod` | `1.0` | output flux multiplier |
| `dialOutgasserSpeedMod` | `1.0` | – (outgasser deferred) |
| `dialControlSurgeMod` | `1.0` | manual-control surge multiplier |
| `dialFluxRange` | `5` | stream length in blocks |
| `dialReasimRange` | `10` | – (ReaSim blocks deferred) |
| `dialReasimBoilers` | `false` | enables `boilWater` on every column |
| `dialReasimBoilerSpeed` | `0.05` | ReaSim conversion speed |
| `dialDisableMeltdowns` | `false` | – |
| `dialEnableMeltdownOverpressure` | `false` | – (pipe overpressure deferred) |
| `dialModeratorEfficiency` | `1.0` | ratio reduction per moderator |
| `dialAbsorberEfficiency` | `1.0` | flux multiplier per absorber |
| `dialReflectorEfficiency` | `1.0` | flux multiplier before reflection |
| `dialDisableDepletion` | `false` | – |
| `dialDisableXenon` | `false` | – |
| `dialAbsorberHeatConversion` | `0.05` | °C per absorbed flux |

### Column physics

`RbmkColumnEntity` ports `TileEntityRBMKBase`: `heat`, `reasimWater`, `reasimSteam`, the
16,000 mB ReaSim buffers, `maxHeat = 1500`, passive cooling
`min + (max - min) * ((4 - clamp(neighbors, 0, 4)) / 4)`, minimum heat 20, the four-way
horizontal heat equalization (`target = sum / members`, `+= (target - heat) * 0.2`) and the
ReaSim `boilWater` (100 °C threshold, 0.1 heat per mB, 0.05 speed).

`RbmkSimulation` holds the pending streams and all loaded columns per `ServerLevel`. Each game
tick the first column tick processes the streams emitted during the previous tick and then
ticks every column once in `BlockPos` order. That preserves the original one-tick stream
latency and makes tests deterministic. The normal ticker is installed on every column block;
game tests call `tickOnce()` directly.

`RbmkNeutronStream` ports the original stream interaction order:

1. Move one block at a time up to `dialFluxRange` (5).
2. A non-RBMK target: count opaque blocks over `columnHeight + 1`; fully blocked stops the
   stream, partial blocking multiplies by `1 - hits / columnHeight`.
3. `OTHER`: pass through.
4. Moderator or moderated column: `ratio *= 1 - moderatorEfficiency`.
5. Rod with a loaded fuel rod: `receiveFlux` and stop.
6. Control rod: extraction `level == 0` stops the stream; otherwise
   `flux *= getMult()` and continue.
7. Reflector: apply moderation of the origin, multiply by reflector efficiency if not 1,
   otherwise `origin.receiveFlux(stream)` and stop.
8. Absorber: `heat += 0.05 * flux`; efficiency 1 stops, otherwise `flux *= efficiency`.

`RbmkRodEntity` ports `TileEntityRBMKRod`: `fluxFastRatio`, `fluxQuantity`,
`lastFluxQuantity`, `lastFluxRatio`, `hasRod`, `rodColor`, the four cardinal output streams,
the slow/fast input conversion (`slow + fast*0.5`, `fast + slow*0.3`, `any`), and the exact
burn → hull heat → column heat ordering. `lastInFlux` and `lastOutFlux` are diagnostics only.

`RbmkFuelRodItem` ports `ItemRBMKRod`: xenon generation `flux * xGen` / burn
`flux^2 / xBurn`, poisoning of the input, enrichment `yield / rodYield`, the depletion
functions (`LINEAR`, `RAISING_SLOPE`, `BOOSTED_SLOPE`, `GENTLE_SLOPE`, `STATIC`), the burner
functions (`PASSIVE`, `LOG_TEN`, `PLATEU`, `ARCH`, `SIGMOID`, `SQUARE_ROOT`, `LINEAR`,
`QUADRATIC`, `EXPERIMENTAL`), heat coefficients, diffusion, heat provision, the original
`rectify` clamps (20 … 1,000,000), and the original NBT keys (`yield`, `xenon`, `core`,
`hull`).

### Blocks and items

Blocks registered with the original ids and hardness/resistance 3/30, pickaxe tag, metal
sound and self loot: `rbmk_blank`, `rbmk_moderator`, `rbmk_absorber`, `rbmk_reflector`,
`rbmk_rod`, `rbmk_rod_mod`, `rbmk_control`, `rbmk_control_mod`.

Items: `rbmk_fuel_empty` plus all 33 original RBMK fuel/neutron-source rods
(`rbmk_fuel_ueu`, `meu`, `heu233`, `heu235`, `uzh`, `thmeu`, `lep`, `mep`, `hep`, `hep241`,
`lea`, `mea`, `hea241`, `hea242`, `men`, `hen`, `mox`, `les`, `mes`, `hes`, `leaus`, `heaus`,
`po210be`, `ra226be`, `pu238be`, `balefire_gold`, `flashlead`, `balefire`, `zfb_bismuth`,
`zfb_pu241`, `zfb_am_mix`, `drx`, `test`) with the exact yield, reactivity, self-rate, burner,
depletion, heat, diffusion, melting point, xenon and neutron-type values from `ModItems`.

`rbmk_rod` accepts a held fuel rod with a right click and drops the inserted rod when broken.
Control rods use the original `level` = extraction semantics (0 fully inserted, 1 fully
withdrawn), the 0.00277/tick movement and the manual sine surge.

### Registration

`RbmkRegistration.register(IEventBus)` registers blocks, block items, block entity types,
fuel items and the creative-tab listener. `HbmPort.java` is not edited;
`RbmkRegistrationHook` is an `@Mod.EventBusSubscriber` that receives the mod bus in
`FMLConstructModEvent` and calls `register`. The guard makes the merge-time direct call
harmless.

## Deviations / out of scope (documented, not replaced)

* **Single-block columns.** The original four-block dummyable shell (core tile plus three
  dummy blocks and a removable lid) is collapsed into one block entity. The original column
  height dial is still used by stream blocking and meltdown arithmetic; lids, covers, glass,
  dummy blocks and the TESR column rendering are deferred. Models are ordinary
  `cube_bottom_top` models using the original side/top textures; the original rods/control
  rods were TESR-rendered.
* **Dials are a static config, not world game rules.** Values are not persisted in the world
  save (the original `dialSaveDials` path); stage 1 exposes the same keys/defaults and setters.
* **No chunk radiation spray, satellite scan, particles/sounds** from the stream code. The
  port's radiation system is entity-based; RBMK chunk radiation is deferred.
* **Meltdown is a state transition only.** A rod over its 1,500 °C column heat destroys its
  fuel item and removes the column block. Corium/pribris/digamma blocks, debris entities,
  the explosion, pipe overpressure and the digamma spear are not ported. `dialDisableMeltdowns`
  keeps the original flame-particle branch.
* **No GUI/menu.** The manual control GUI, the 25% buttons, color groups, rod GUI and all
  container screens are deferred. Fuel insertion is a right click; control targets are set
  through `RbmkControlManualEntity.setTarget`.
* **No RBMK crafting.** Pellets, the empty-rod container item behaviour, crafting recipes and
  the original item tooltips/creative metadata are not ported.
* **No ReaSim variants or block systems.** `rbmk_rod_reasim*`, `rbmk_control_reasim*`,
  `rbmk_control_auto` are not registered. The ReaSim water/steam fields and the
  `dialReasimBoilers` boiling behaviour are ported at the column level, but the inlet/outlet
  and boiler blocks are not.
* **Deferred blocks:** console, crane console, display, graph, gauge, numitron, lever,
  keypad, terminal, boiler, cooler, heater, outgasser, storage, autoloader, loader, debris
  blocks/entities, and the RBMK lid items. `IRbmkLoadable` is implemented for the future
  autoloader.
* **No control-rod item.** The 1.7.10 source has no `rbmk_control_rod` item; control rods are
  blocks configured through their tile entity. Only the fuel rods were needed as items.
* `RbmkNeutronStream` uses `BlockState.isSolidRender` for the original `isOpaqueCube` check,
  and the terminal radiation-only control-rod branch is omitted with the radiation spray.
* Leftover original hooks not ported: OpenComputers, redstone-over-radio, Energy Control,
  Achievements, BossSpawnHandler/FBI, sounds, and the RBMK book entries.

## Game tests

11 game tests in `RbmkGameTests`, using the 9×9×9 `rbmk_layout` structure:

1. `dialDefaultsMatchTheOriginal` – all 25 dials, effective column height 3, rule default 4,
   setters/reset, plus all eight block hardness/resistance/tag/item and moderated-flag checks.
2. `fuelRodProducesOriginalFluxHeatAndDepletes` – Ra226Be passive rod for two ticks: yield
   99,999,980 → 99,999,960, xenon 0, core 20.525 → 20.458125, hull 18.1575 → 20 (rectified),
   column heat 20, input 0 (self-rate is added inside `burn`), output 20.
3. `moderatorChangesTheNeutronRatio` – fast MeA source: unmoderated ratio 1.0 / input
   3.493, moderated ratio 0 / input 6.986 (the original slow+fast factor).
4. `moderatorEfficiencyScalesTheRatio` – 0.5 dial: ratio 0.5, input 5.2395.
5. `absorberBlocksAndConvertsHeat` – efficiency 1 stops the stream; 1,000 + 1 − 2.5 = 998.5
   heat, target receives 0.
6. `absorberEfficiencyScalesFlux` – 0.5 dial: target receives 10 and burns it, absorber 998.5.
7. `reflectorReturnsFluxToTheSource` – full reflection 20 back to the source; 0.5 efficiency
   returns nothing.
8. `controlRodExtractionScalesFlux` – extraction 0.5 → 10, 0 → 0, 0.25 → 5.
9. `manualControlMovesTowardTarget` – 0.00277/tick, ×2 speed, retraction, sine surge.
10. `heatTransferAndPassiveCooling` – 1000/0 → 898.1/100, 0.5 flow → 748.1/250, isolated
    100 → 97.5, full tick 818.29/177.91/97.5.
11. `nbtRoundTripKeepsColumnState` – heat, ReaSim buffers, buffered flux, `hasRod`, fuel item
    yield/xenon/core/hull, control level/target/starting level.

The original test plan had a separate block-properties test; it was merged into test 1 so the
suite has 664 tests instead of 665. Forge's final game-test batch is capped at 64 structures;
a 65th test in that batch leaves the existing Tesla beam test without its structure/entity
context and it fails. Keeping 664 (653 existing + 11 RBMK) avoids that harness boundary and
all checks still execute.

## Verification

From `port-1.20.1`, after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 664 required tests passed :)` and `BUILD SUCCESSFUL`. The tail is in
`merge/rbmk/TEST_OUTPUT.txt`.

## Language fragments

`merge/rbmk/lang_<code>.json` for all ten port locales (`de_de`, `en_us`, `fr_fr`, `it_it`,
`ja_jp`, `pl_pl`, `pt_br`, `ru_ru`, `uk_ua`, `zh_cn`), 42 keys per locale when the original
has a value. Original values are copied from the matching 1.7.10 `.lang`; missing locale
entries fall back to `en_US`; the only key absent even in `en_US` is the debug
`rbmk_fuel_test`, which has no original English name (only `pt_BR` has one). Existing language
JSONs were not edited.
