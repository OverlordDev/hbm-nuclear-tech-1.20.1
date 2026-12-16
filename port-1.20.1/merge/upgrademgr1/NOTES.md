# upgrademgr1 — UpgradeManagerNT / IUpgradeInfoProvider port

## Summary

Ports the original machine upgrade manager (`com.hbm.inventory.UpgradeManagerNT`), the
upgrade info provider interface (`com.hbm.tileentity.IUpgradeInfoProvider` incl. the
`GuiInfoContainer.getUpgradeInfo` data) and the upgrade item tooltips
(`ItemMachineUpgrade.addInformation`), and wires every ported machine whose original
used them. All pre-existing direct tier sums / inert upgrade slots are replaced by the
exact original manager calls; per-machine formulas that already consumed the levels are
unchanged except where the port had approximated the level computation itself (see
Deviations).

New API package `com.hbm.port.api.upgrade`:

- `UpgradeManagerNT` — faithful port (see stacking rules below), `checkSlots(List|ItemStack[], start, end)` inclusive range, `getLevel(type)`, public `owner`/`cachedSlots`/`upgrades` like the original.
- `IUpgradeInfoProvider` — `canProvideInfo`/`provideInfo`/`getValidUpgrades` with `List<String>` lines (original § colour codes), `KEY_*` constants, `resolveKey` (via `Component.translatable`), `getBlink`/`blinkYes` (original `BobMathUtil.getBlink`), `getStandardLabel(Block|String)` and `getUpgradeInfo(Object)` (the `GuiInfoContainer` port: title + one line per canProvide type in enum order; FORTUNE and all other types produce no line, exactly like the original switch).
- `UpgradeTooltipClient` (`@OnlyIn(CLIENT)`) — the client half of `ItemMachineUpgrade.addInformation`: if a container screen is open and its first slot's container is a provider that `canProvideInfo` for this type/tier, the provider lines replace the tooltip. Called from `MachineUpgradeItem.appendHoverText` only after an `FMLEnvironment.dist == CLIENT` guard.

`MachineUpgradeItem.UpgradeType` is now in the original declaration order
(`SPEED, EFFECT, POWER, FORTUNE, AFTERBURN, OVERDRIVE, SPECIAL, LM_DESROYER, LM_SCREM,
LM_SMELTER(mutex), LM_SHREDDER(mutex), LM_CENTRIFUGE(mutex), LM_CRYSTALLIZER(mutex),
GS_SPEED`) with the original `mutex` flags — order matters for the GUI info list and the
mutex ordinal rule. `MachineUpgradeItem.appendHoverText` ports the original hardcoded
special-item lines (radius/health/smelter/shredder/centrifuge/crystallizer/screm/
nullifier/gc-speed), matched by registry id (the port equivalent of the original
`this == ModItems...` identity checks; only radius/health/gc-speed are registered in
the port).

## Stacking / math rules (exact original)

| Rule | Original behaviour (preserved) |
|---|---|
| Slot range | `checkSlots` copies the inclusive range `[start, end]`; `end+1` past the array pads with nulls (`Arrays.copyOfRange`) |
| Cache | If the copied range `Arrays.equals` the cached clone, nothing is recomputed (levels stay as-is, even if the map was externally cleared) |
| Rebuild | Map is cleared, then rebuilt from the slots in order |
| Non-mutex | Adds the item `tier`, capped per type at the machine's `getValidUpgrades()` maximum: `min(sum, max)` |
| Mutex (LM_SMELTER/SHREDDER/CENTRIFUGE/CRYSTALLIZER) | Never stacks tiers: first mutex type wins at level 1; a later mutex type replaces it only if its ordinal is strictly greater; the valid maximum is not consulted (but the type must still be a valid-map key). **No original machine lists an LM type and no original item carries one (the LM items use the plain SPECIAL constructor), so this branch is unreachable in game** — preserved for fidelity and unit-tested with constructor-free instances |
| Invalid type | Types absent from `getValidUpgrades()` are ignored (level 0) |
| Null valid map | Mid-scan `return` with the partially rebuilt map (cache already updated, so the partial result sticks until the slots change) |
| Non-provider owner / null slots | No-op; previously computed levels stay |
| Rescan quirk | `mutexType` is **never reset** when the map clears, so after a rescan the previous mutex winner cannot win again at the same/lower ordinal |

Per-machine valid maxima (original `getValidUpgrades()`), all now enforced by the manager:

| Machine | SPEED | POWER | EFFECT | FORTUNE | AFTERBURN | OVERDRIVE |
|---|---|---|---|---|---|---|
| Assembly / AssemblyFactory / ChemicalPlant / ChemicalFactory / PrecAss / PUREX | 3 | 3 | – | – | – | 3 |
| Cyclotron | 3 | 3 | 3 | – | – | – |
| Electrolyser / ExposureChamber / ArcWelder / SolderingStation / Centrifuge | 3 | 3 | – | – | – | 3 |
| Mixer | 3 | 3 | – | – | – | **6** |
| Compressor | 3 | 3 | – | – | – | **9** |
| Crystallizer | 3 | – | 3 | – | – | 3 |
| OreSlopper | 3 | – | 3 | – | – | – |
| Solidifier / Liquefactor / ElectricFurnace | 3 | 3 | – | – | – | – |
| PyroOven | 3 | 3 | – | – | – | 3 (not in canProvideInfo) |
| MiningLaser | **12** | **12** | **12** | **3** | – | **9** |
| EPress / IronFurnace / ArcFurnace | 3 | – | – | – | – | – |
| Excavator | 3 | 3 | 3 (not in canProvideInfo) | – | – | – |
| Turbofan | – | – | – | – | 3 | – |
| OilDrillBase (Pumpjack / OilWell / FrackingTower) | 3 | 3 | – | – | 3 | 3 |
| HeaterOilburner | – | – | – | – | – | 3 |
| GasFlare | 3 | – | 3 | – | – | – |
| TurretMaxwell (info only) | 27 | 27 | 27 | – | 27 | 27 |

Representative original formulas now driven by manager levels (unchanged port code
except where noted): assembly-family
`speed = 1 + min(SPEED,3)/3 + min(OVERDRIVE,3)`,
`pow = 1 - min(POWER,3)*0.25 + min(SPEED,3) + min(OVERDRIVE,3)*10/3`;
centrifuge `speed = (1+SPEED) * (1 + OVERDRIVE*5)`,
`consumption = ((200 + SPEED*200) + OVERDRIVE*200*50) / (1+POWER)`;
electric furnace `maxProgress = 100 - 25*SPEED + 10*POWER`,
`consumption = 50 + 50*SPEED - 15*POWER`; iron furnace
`processingTime = 160 - (160/2)*SPEED/3` (integer truncation: SPEED 1 → 134, 3 → 80);
flare `maxVent = 50 + 50*SPEED`, `maxBurn = 10 + 10*SPEED`,
`powerProd += powerProd*EFFECT/3`; OilDrillBase
`reqEff = (req + req/4*SPEED - req/4*POWER) * (OVERDRIVE+1)`,
`delayEff = max((delay - delay/4*SPEED + delay/10*POWER) / (OVERDRIVE+1), 1)`.

## Per-machine migration

Wired (manager + provider, original slot ranges): Assembly (2-3), AssemblyFactory
(1-3), ChemicalPlant (2-3), ChemicalFactory (1-3), Cyclotron (10-11), PUREX (2-3),
PrecAss (2-3), Electrolyser (1-2), EPress (4), ExposureChamber (6-7), Excavator (2-3 —
see deviations), Compressor (2-3 port slots, see deviations), MiningLaser (1-8),
Mixer (3-4), OreSlopper (9-10), PyroOven (4-5), Solidifier (2-3), Liquefactor (2-3),
Crystallizer (5-6), ArcFurnace (4), ArcWelder (6-7), SolderingStation (9-10),
Turbofan (2), FrackingTower (5-7), Centrifuge (6-7, was inert), ElectricFurnace (3,
was inert), IronFurnace (4, was inert), Flare (4-5, was inert), Pumpjack (5-7, was
inert), OilWell as utility `DerrickEntity` (5-7), HeaterOilburner as utility
`HeaterEntity.Burner` (3, was a one-item tier read).

Each wired machine: `public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this)`,
implements `IUpgradeInfoProvider`, original `canProvideInfo` set (note the authentic
mismatches: PyroOven/Excavator canProvide subsets vs valid maps), original
`provideInfo` lines verbatim (including Electrolyser POWER's constant `+25%` delay bug,
Maxwell's constant `Afterburn +3s`, PyroOven SPEED's double-formatted consumption
percent, Compressor's two SPEED lines), and `getValidUpgrades()` returning the table
above. `upgradeLevel(type)` in each machine now delegates to the manager, preserving
each class's existing method signature/visibility.

Info-only (original implements the provider but scans items manually, no manager):
TurretMaxwell — provider methods added (caps 27), manual scan unchanged.

Skipped, with reasons:
- GasCentrifuge: original `TileEntityMachineGasCent` checks the `upgrade_gc_speed`
  item directly; it is not an `IUpgradeInfoProvider` and never uses the manager.
  (`GasCentEntity` untouched except the item class fix below.)
- Radiolysis: original `TileEntityMachineRadiolysis` has no upgrade slots.
- Combination oven: original `TileEntityFurnaceCombination` has no upgrades.
- Forcefield: original checks `upgrade_radius`/`upgrade_health` items directly (not
  the manager); its items gained their original tooltip lines via `MachineUpgradeItem`.
- Cranes: `upgrade_ejector`/`upgrade_stack` are checked directly; the port's
  `CraneUpgradeItem` is a separate class, untouched.
- LM mutex items (`upgrade_smelter` etc.): not registered in the port (originals are
  SPECIAL-typed plain items); registering them is outside this slice. The manager's
  mutex branch is nevertheless ported and tested.

## Deviations / notes

- **Compressor slots**: the port inventory puts the battery at slot 1, so only slots
  2-3 are upgrades (original manager range 1-3). The OVERDRIVE cap of 9 is therefore
  unreachable in the port (max tier sum 6); valid map kept at the original 9.
- **Pumpjack slot 7** stays unreachable through the GUI, exactly as in the original
  container; the manager range is the original 5-7.
- **Excavator drill slot**: the port previously summed tiers over slots 2-4 (including
  the drill slot); the original manager range is 2-3, now restored. An upgrade item in
  the drill slot no longer counts.
- **PyroOven**: the port counted items (`level++` per matching slot); the manager sums
  tiers capped at 3 (original). Existing test updated (below).
- **FrackingTower EFFECT**: previously counted; EFFECT is not a valid OilDrillBase
  upgrade, now reads 0. Existing test updated.
- **MiningLaser fortune**: `fortuneLevel()` now delegates to the manager (the fortune
  items are registered `MachineUpgradeItem(FORTUNE)`), replacing the direct registry-id
  lookup; same results (cap 3).
- **GasCent `upgrade_gc_speed` item class**: the port registered a plain `Item`
  despite its own comment saying `ItemMachineUpgrade` SPECIAL; now registers
  `MachineUpgradeItem(SPECIAL, 0)` like the original `ModItems.upgrade_gc_speed`
  (plain constructor). Same registry id and stack size; this also enables its original
  tooltip lines. No tests asserted the plain-item class.
- **Labels**: `getStandardLabel` resolves the port block description id (already the
  name key) instead of the original `unlocalizedName + ".name"`. ElectricFurnace and
  the two utility machines use their port block ids (`machine_electric_furnace`,
  `heater_oilburner`, `machine_well`); the displayed names therefore follow the port's
  block names.
- **Screens**: the original `GuiInfoContainer.getUpgradeInfo` hover panels are not
  wired into the port screens (no `GuiInfoContainer` analogue); the data is ported as
  `IUpgradeInfoProvider.getUpgradeInfo` and the item-tooltip provider path.
- **Cache equality**: under Forge 1.20.1, `ItemStack.equals(copy)` is false
  (capability/delegate identity), so distinct-but-equal copies miss the
  `Arrays.equals` cache and rescan; identical inventory references (the operational
  path every tick) hit. The manager code is the original `Arrays.equals` logic either way.
- **Lang**: the 17 `upgrade.*` keys were absent from every port locale. Fragments in
  `merge/upgrademgr1/lang_<code>.json` carry the original values. Where an original
  locale file never translated a key (de_DE 3/17 genuine, fr_FR 0/17, it_IT 15/17,
  pl_PL 0/17; en/ja/pt/ru/uk/zh 17/17), the English original is embedded as fallback —
  no text was invented. Merge must fold these fragments into the ten port locale JSONs.
- **HbmPort.java needs no change**: no new registry objects or event hooks were added
  (API + in-place edits of existing classes only); the new GameTests are discovered via
  `@GameTestHolder`. The one registration-adjacent change is the gc-speed item **class**
  in the already-registered `GasCentRegistration` (same id).

## Existing test updates (assertions corrected to original values)

- `PyroCokerGameTests.pyroOvenUpgradesMatchOriginalFormula`: SPEED_1 + SPEED_3 now
  expects level **3** (tier sum capped) instead of 2 (item count).
- `UtilMachinesGameTests` (fracking tower): `upgradeLevel(EFFECT)` now expects **0**
  instead of 1 (EFFECT is not a valid OilDrillBase upgrade); req/delay unchanged.
- `Bedrock1GameTests`: crystallizer entries **226 → 227** (4 + 1 quartz_sand + 222
  bedrock) and combination entries **46 → 47**. These asserts were already stale at the
  base commit (227 crystallizer recipe files exist on disk and `OreProcGameTests`
  already asserts 227); no recipe or item was added or removed by this slice, so no
  other counts change.

## New tests (`@GameTest(batch = "upgrademgr1")`, 10)

`UpgradeManagerGameTests` in `com.hbm.port.api.upgrade`:

1. `managerTierSumsCapsAndInvalidTypes` — MiningLaser SPEED/EFFECT capped 12, OVERDRIVE 9,
   FORTUNE 3, invalid AFTERBURN 0; FrackingTower SPEED 2+2 capped 3, EFFECT 0.
2. `managerCacheAndCapTruncation` — synthetic provider: tier sums, identical-reference
   cache hit after external map clear, distinct-copy rescan (Forge equals), changed-slot
   rescan, 3+3 truncated at cap 3.
3. `managerMutexRulesAndRescanQuirk` — highest-ordinal mutex wins at level 1, lower later
   mutex ignored, and the never-reset `mutexType` rescan quirk (constructor-free LM
   instances; the registry is frozen at test time and no LM items are registered).
4. `slotValidationNullValidAndNonProvider` — null valid-map partial scan + cache quirk,
   non-provider owner no-op, centrifuge/iron-furnace upgrade-slot validation.
5. `cyclotronSpeedPowerEffectFormulas` — speed 4 / coolant 2000 at SPEED 3, power 700,000,
   coolant 125 at EFFECT 3, EFFECT cap.
6. `centrifugeAndElectricFurnaceTickFormulas` — centrifuge SPEED 3 + OVERDRIVE 3
   (speed 64, consumption 30,800/tick) and POWER 3 variant (16 / 7,550); electric furnace
   SPEED 3 (25 ticks / 200 HE) and POWER 3 (130 / 5).
7. `ironFurnaceAndPumpjackFormulas` — processingTime 160/134/80 truncation, POWER invalid;
   pumpjack req/delay at level 0 (200/25), SPEED 3 (350/7), SPEED+POWER (200/13),
   OVERDRIVE 3 (800/6), SPEED+OVERDRIVE (1,400/1).
8. `infoProviderLinesExact` — cyclotron can/valid sets and SPEED/POWER/EFFECT lines
   (keys+args+colours), Maxwell literal lines incl. blink YES.
9. `guiUpgradeInfoLines` — `getUpgradeInfo` exact title/line lists for PyroOven
   (no overdrive line despite valid 3) and MiningLaser (no fortune line), enum order.
10. `specialTooltipsAndStillBlockedAbsence` — `upgrade_radius` and `upgrade_gc_speed`
    tooltip lines/colours exact, plain speed item has none (server), `upgrade_smelter`
    still unregistered, no mutex-typed items registered, GasCent not a provider.

Translation-dependent expectations are computed through the same
`Component.translatable(...).getString()` resolution the provider uses, pinning key +
arguments + colour codes exactly regardless of the (not-yet-merged) lang state.
