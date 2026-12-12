package com.hbm.port.material.tool.ability;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * Port of {@code com.hbm.handler.ability.AvailableAbilities}: all abilities available on one tool
 * instance, each with the highest level it supports.
 *
 * <p>Insertion order is kept (the original comment asked for it even though it used a
 * {@code HashMap}), which also makes {@code ToolAbilityConfiguration.reset} deterministic before it
 * sorts the presets.</p>
 */
public final class AvailableAbilities {
    private final Map<IBaseAbility, Integer> abilities = new LinkedHashMap<>();

    public AvailableAbilities() { }

    public AvailableAbilities addAbility(IBaseAbility ability, int level) {
        if (level < 0 || level >= ability.levels()) {
            level = ability.levels() - 1;
        }
        if (ability.isAllowed()) {
            abilities.put(ability, level);
        }
        return this;
    }

    public AvailableAbilities addToolAbilities() {
        addAbility(IToolAreaAbility.NONE, 0);
        addAbility(IToolHarvestAbility.NONE, 0);
        return this;
    }

    public AvailableAbilities removeAbility(IBaseAbility ability) {
        abilities.remove(ability);
        return this;
    }

    public boolean supportsAbility(IBaseAbility ability) {
        return abilities.containsKey(ability);
    }

    public int maxLevel(IBaseAbility ability) {
        Integer level = abilities.get(ability);
        return level == null ? -1 : level;
    }

    public Map<IBaseAbility, Integer> get() {
        return Collections.unmodifiableMap(abilities);
    }

    public Map<IWeaponAbility, Integer> getWeaponAbilities() {
        return abilities.entrySet().stream()
                .filter(entry -> entry.getKey() instanceof IWeaponAbility)
                .collect(Collectors.toMap(entry -> (IWeaponAbility) entry.getKey(), Map.Entry::getValue,
                        (first, second) -> first, LinkedHashMap::new));
    }

    public Map<IBaseAbility, Integer> getToolAbilities() {
        return abilities.entrySet().stream()
                .filter(entry -> entry.getKey() instanceof IToolAreaAbility || entry.getKey() instanceof IToolHarvestAbility)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (first, second) -> first, LinkedHashMap::new));
    }

    public Map<IToolAreaAbility, Integer> getToolAreaAbilities() {
        return abilities.entrySet().stream()
                .filter(entry -> entry.getKey() instanceof IToolAreaAbility)
                .collect(Collectors.toMap(entry -> (IToolAreaAbility) entry.getKey(), Map.Entry::getValue,
                        (first, second) -> first, LinkedHashMap::new));
    }

    public Map<IToolHarvestAbility, Integer> getToolHarvestAbilities() {
        return abilities.entrySet().stream()
                .filter(entry -> entry.getKey() instanceof IToolHarvestAbility)
                .collect(Collectors.toMap(entry -> (IToolHarvestAbility) entry.getKey(), Map.Entry::getValue,
                        (first, second) -> first, LinkedHashMap::new));
    }

    public int size() {
        return abilities.size();
    }

    public boolean isEmpty() {
        return abilities.isEmpty();
    }

    /** Port of the original item tooltip block. The customization-GUI hint is omitted (no GUI). */
    public void addInformation(List<Component> tooltip) {
        List<Map.Entry<IBaseAbility, Integer>> toolAbilities = abilities.entrySet().stream()
                .filter(entry -> (entry.getKey() instanceof IToolAreaAbility && entry.getKey() != IToolAreaAbility.NONE)
                        || (entry.getKey() instanceof IToolHarvestAbility && entry.getKey() != IToolHarvestAbility.NONE))
                .sorted(Map.Entry.<IBaseAbility, Integer>comparingByKey().thenComparing(Map.Entry.comparingByValue()))
                .collect(Collectors.toList());

        if (!toolAbilities.isEmpty()) {
            tooltip.add(Component.literal("Abilities: "));
            for (Map.Entry<IBaseAbility, Integer> entry : toolAbilities) {
                tooltip.add(Component.literal("  ").append(entry.getKey().getFullName(entry.getValue()))
                        .withStyle(ChatFormatting.GOLD));
            }
            tooltip.add(Component.literal("Right click to cycle through presets!"));
            tooltip.add(Component.literal("Sneak-click to go to first preset!"));
        }

        List<Map.Entry<IBaseAbility, Integer>> weaponAbilities = abilities.entrySet().stream()
                .filter(entry -> entry.getKey() instanceof IWeaponAbility && entry.getKey() != IWeaponAbility.NONE)
                .sorted(Map.Entry.<IBaseAbility, Integer>comparingByKey().thenComparing(Map.Entry.comparingByValue()))
                .collect(Collectors.toList());

        if (!weaponAbilities.isEmpty()) {
            tooltip.add(Component.literal("Weapon modifiers: "));
            for (Map.Entry<IBaseAbility, Integer> entry : weaponAbilities) {
                tooltip.add(Component.literal("  ").append(entry.getKey().getFullName(entry.getValue()))
                        .withStyle(ChatFormatting.RED));
            }
        }
    }
}
