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

## Powder, billet and shape hazards (follow-up)

- Powders: `powder_au198`, `powder_i131`, `powder_xe135`, `powder_cs137`, `powder_at209` and `powder_balefire` now carry their original RADIATION, the `_tiny` (dustSmall) powders use the 0.3 shape factor instead of being unmapped, and every original HOT/HYDROACTIVE/BLINDING/ASBESTOS/COAL entry is restored (polonium, Co-60, Au-198, I-131, Xe-135, Cs-137, Sr-90, strontium, lithium, sodium).
- Billets: all 42 hazardous billets match the original RADIATION values (material entries plus the explicit neutron-source, balefire and flashlead lines) and the original HOT/BLINDING/HYDROACTIVE extras. Billets that the original left unregistered stay inert.
- Plates: `plate_schrabidium` 15 RAD/s and `plate_cast_schrabidium` 45 RAD/s through the plate/plateCast shape factors.
- Lithium: HYDROACTIVE on the `lithium` ingot (1), `block_lithium` (10) and `ore_gneiss_lithium` (1), in addition to the powders.
- RBMK fuel rods: `RbmkFuelRodItem` now carries the original fresh/depleted RADIATION table with the xenon term, the hull-heat HOT modifier, and the Digamma rod's DIGAMMA hazard.
- The dropped Digamma Particle now spawns the 5F quasar black hole (`QuasarEntity`) and is consumed, matching `ItemDigamma.onEntityItemUpdate`.

## Validation (follow-up)

- 28 selected GameTests passed: `PowderHazardsGameTests`, `MaterialShapeHazardsGameTests`, `DigammaParticleGameTests`, `ItemHazardsGameTests`, `RemainingOreHazardsGameTests` and `RbmkGameTests`.
- `gradlew.bat build` succeeded.

## Nuggets and RBMK digamma rods (second follow-up)

- Nuggets: HOT on Au-198 (0.5), Co-60 (0.1), Pb-209 (0.7), polonium (0.3), Pu-238 (0.3) and Sr-90 (0.1); BLINDING on Pb-209 (5), schrabidium (5), schrabidium fuel (0.5) and solinium (5); HYDROACTIVE on Sr-90 (0.1). Radiation already follows the material table at the nugget shape factor.
- The Digamma RBMK rod's DIGAMMA hazard is applied to its holder (1/3 level, 1/60 dose per tick) and shown in the tooltip; the Digamma pellet's stored 1/24 digamma is now consumed by the same path.
- `MaterialShapeHazardsGameTests` covers every billet and nugget (including rejects for hazards not in the original table), the plates, the lithium forms, the RBMK rod fresh/depleted radiation, the hull-heat HOT modifier and the digamma rod's tooltip and applied dose.

## Validation (second follow-up)

- 49 selected GameTests passed, including `MaterialShapeHazardsGameTests`, `PowderHazardsGameTests`, `DigammaParticleGameTests`, `ItemHazardsGameTests`, `RemainingOreHazardsGameTests`, `RbmkGameTests`, `RbmkPelletGameTests` and `SilexGameTests`.
- `gradlew.bat build` succeeded.
