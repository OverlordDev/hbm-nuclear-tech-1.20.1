# Armor effect flags

The armor ability handler applied set effects as ambient mob effects. The original `ArmorFSB.addEffect` stores a plain `PotionEffect(id, duration, amplifier)`, which is not ambient and shows particles.

`ArmorAbilityHandler` now creates `MobEffectInstance(effect, duration, amplifier, false, true)`, and `ArmorGameTests.armorEffectsUseTheOriginalPotionEffectFlags` pins the duration, amplifier, ambient and visibility flags.

The rest of the worn-set abilities was audited against `ArmorFSB` and already matches: effects, step height, hard landing, radiation resistance shares (0.2/0.4/0.3/0.1), hazard classes and reinforced chest. Still documented as unported: dash (needs player props and keybinds), armor geiger sound/HUD, VATS, thermal sight, helmet overlay, part hiding and the custom step/jump/fall sounds.
