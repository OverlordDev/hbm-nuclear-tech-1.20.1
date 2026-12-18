# Ore dust and lung disease fix

Based on `8baf21c30`, implemented on `fix/ore-dust-lung-disease` in an isolated worktree.

## Changes

- Restore `ModEventHandler.onBlockBreak` coal dust emission: independently check each of the six adjacent air cells with a 50% chance. Covers coal ore, coal blocks, lignite ore, and the 1.20.1 deepslate coal ore. Cancelled break events do not emit dust. The existing gas block provides smoke particles, movement, dissipation, and inhalation damage.
- Restore carried asbestos hazards from `OreDictManager.ASBESTOS`: ingot and ore dose 1, powder dose 3, block dose 10. Includes the flattened basalt ore and resource stone variants. Existing tooltips, fine-particle protection, and filter wear apply.
- Include the offhand in carried-item hazard processing. Ordinary coal remains safe to carry; coal/lignite powders retain their original stack-scaled hazard.
- Restore `EntityEffectHandler.handleLungDisease`: coal exposure recovers by one per tick below 50%; asbestos does not recover. Creative players clear both counters. Coughs start above 25% exposure or soot above 30, with the original severity-dependent cadence. Combined lung disease above 75% causes weakness III and above 95% causes nausea. Severe cases emit redstone-block dust and smoke from the mouth, using vanilla 1.20.1 particle packets.

Coal dust continues to appear in creative mode and with Silk Touch, as in the original. Existing uranium/asbestos ore outgassing and lethal exposure thresholds are reused.

## Validation

- `gradlew.bat compileJava`
- 40 selected GameTests passed: `OreDustGameTests` (10 new regressions), `OutgasGameTests`, `GasesGameTests`, `ItemHazardsGameTests`, and `Deco6GameTests`.
- `gradlew.bat build` builds the complete port and remapped JAR.

The new tests exercise registered Forge event handlers, carried-item tooltips and doses, masks/filter wear, offhand exposure, recovery boundaries, combined disease severity, creative reset, cough cadence, and soot protection. They are also included by the normal `gradlew.bat runGameTestServer` run. Client rendering has not been manually inspected.
