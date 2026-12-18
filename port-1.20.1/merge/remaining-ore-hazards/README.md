# Remaining ore hazards

Based on `d9e3e502d`, on branch `fix/remaining-ore-hazards`, in a separate worktree.

## Behaviour restored from 1.7.10

- Basalt asbestos now uses `BasaltAsbestosOreBlock`: normal harvesting leaves `gas_asbestos`; walking over the ore has the original 1/10 chance of emitting gas above and produces five dust particles. Like `BlockOreBasalt`, it does not randomly outgas or react to neighbour changes. Silk Touch bypasses the harvest emission, as it bypassed `dropBlockAsItemWithChance` in 1.7.10. Other basalt ores keep their existing behaviour and loot tables.
- Add the missing `OreDictManager` blinding entries for schrabidium, solinium, schrabidate, and schraranium, including all four schrabidium ore variants. The base 50-tick hazard uses the original shape multipliers: nugget 5, billet 25, ingot/plate/ore 50, powder 150, block 500. Storage blocks already applied blindness through their block-item implementation; the central entries also provide their warning and inventory handling. Crystals have separate radiation-only registrations and do not acquire blindness.
- Restore radiation for refined crystals: uranium 3.5, thorium 1, plutonium 75, schraranium 15, schrabidium 150, trixite 250 RAD/s per item. These are the original material values times `HazardRegistry.crystal = 10`.
- Restore 25 RAD/s per item for `gem_rad` and `ore_sellafield_radgem`.
- Restore the explicit uranium/thorium ore blacklist from the original `HazardRegistry.registerItems`. Raw ores have no carried radiation hazard or radioactive tooltip. Uranium ore still emits harmful radon in the world; processed materials remain radioactive. This also corrects the older ore tests that expected inventory radiation from uranium ore.

All restored carried-item hazards use the existing inventory, offhand, tooltip, radiation-protection, and light-protection paths.

## Validation

- All 73 selected GameTests passed, including nine new regression tests.
- `gradlew.bat build` completed successfully, including compilation of the complete port and the remapped JAR.

The new `RemainingOreHazardsGameTests` covers actual player harvesting, Silk Touch, walking emissions and blocked air, all restored blinding durations, light protection, per-stack crystal doses, hazard tooltips, radioactive gems, raw-ore exemptions, and independent radon emission/exposure. Existing ore, gas, dust, resource-stone, and radiation-source regressions are run alongside it.

Client particles use existing vanilla particle types; their appearance has not been manually inspected in a graphical client.

## Assigned item radiation and dust descriptions

`ItemRadiation` restores the original `hfrHazRadiation` numeric NBT key, measured in RAD/s per item. The value is added to intrinsic radiation and used by the normal carried-item radiation and tooltip paths, including the offhand. It works on vanilla and other mods' items as well as HBM items. The original raw uranium/thorium ore blacklist still applies before the NBT transformer.

Example for Minecraft 1.20.1:

```mcfunction
/give @s minecraft:coal{hfrHazRadiation:2.0f} 8
```

This stack emits 2 RAD/s per item, 16 RAD/s in total. Ordinary untagged coal stays safe to carry. The tooltip identifies the assigned contamination as already included in the displayed total. Protection and the reacher reduce exposure through the existing system. This restores assigned radiation; it does not introduce automatic environmental contamination of items.

Code can use `ItemRadiation.get(stack)` and `ItemRadiation.set(stack, radsPerSecondPerItem)`. Setting zero removes only this key; intrinsic radiation and unrelated NBT are preserved. Negative, non-finite, or non-numeric stored values are ignored, and the setter rejects negative/non-finite input. Standard item saving, splitting, and network synchronization preserve the assigned value.

Coal and asbestos tooltips now also show the exposure per second from the current stack, before protection and recovery at 20 ticks/s, plus the required particle protection. They describe lung exposure units, not immediate health damage. Coal exposure is stack-scaled, capped at 10 per tick; asbestos is per stack, capped at 10 per tick. Integer rounding is shared with the actual exposure calculation, including a single tiny coal pile's zero increment. English and Russian translations are included. A disabled dust hazard is identified as disabled.

`ItemContaminationGameTests` additionally checks assigned vanilla-item radiation in both hands, combined intrinsic/assigned doses, independent clearing, save/split/network round trips, malformed tags, creative/reacher protection, the raw-ore exemption, and dust tooltip rates against actual exposure.

The combined ore/dust/contamination suite passes all 79 GameTests, including the six new item-contamination tests. Tooltip layout has not been manually inspected in a graphical client.
