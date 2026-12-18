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
