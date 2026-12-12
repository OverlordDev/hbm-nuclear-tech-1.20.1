package com.hbm.port.material.tool.ability;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code ItemToolAbility.Configuration}: the list of presets stored on one tool stack plus
 * the active preset index. NBT keys ({@code ability}, {@code abilityPresets}) are unchanged.
 */
public final class ToolAbilityConfiguration {
    public static final String TAG_ABILITY = "ability";
    public static final String TAG_PRESETS = "abilityPresets";

    public List<ToolPreset> presets;
    public int currentPreset;

    public ToolAbilityConfiguration() {
        this.presets = null;
        this.currentPreset = 0;
    }

    public ToolAbilityConfiguration(List<ToolPreset> presets, int currentPreset) {
        this.presets = presets;
        this.currentPreset = currentPreset;
    }

    public static ToolAbilityConfiguration get(IAbilityTool tool, ItemStack stack) {
        ToolAbilityConfiguration config = new ToolAbilityConfiguration();
        CompoundTag tag = stack.getTag();

        if (tag == null || !tag.contains(TAG_ABILITY) || !tag.contains(TAG_PRESETS)) {
            config.reset(tool.abilities());
            return config;
        }

        config.readFromNBT(tag);
        config.restrictTo(tool.abilities());
        return config;
    }

    public static void set(ItemStack stack, ToolAbilityConfiguration config) {
        if (stack == null) return;
        config.writeToNBT(stack.getOrCreateTag());
    }

    public void writeToNBT(CompoundTag nbt) {
        nbt.putInt(TAG_ABILITY, currentPreset);

        ListTag nbtPresets = new ListTag();
        for (ToolPreset preset : presets) {
            CompoundTag nbtPreset = new CompoundTag();
            preset.writeToNBT(nbtPreset);
            nbtPresets.add(nbtPreset);
        }
        nbt.put(TAG_PRESETS, nbtPresets);
    }

    public void readFromNBT(CompoundTag nbt) {
        currentPreset = nbt.getInt(TAG_ABILITY);

        ListTag nbtPresets = nbt.getList(TAG_PRESETS, Tag.TAG_COMPOUND);
        int numPresets = Math.min(nbtPresets.size(), 99);

        presets = new ArrayList<>(numPresets);
        for (int i = 0; i < numPresets; i++) {
            ToolPreset preset = new ToolPreset();
            preset.readFromNBT(nbtPresets.getCompound(i));
            presets.add(preset);
        }

        if (presets.isEmpty()) {
            presets.add(new ToolPreset());
            currentPreset = 0;
        } else {
            currentPreset = Math.max(0, Math.min(currentPreset, presets.size() - 1));
        }
    }

    public void reset(AvailableAbilities availableAbilities) {
        currentPreset = 0;

        presets = new ArrayList<>(availableAbilities.size());
        presets.add(new ToolPreset());

        availableAbilities.getToolAreaAbilities().forEach((ability, level) -> {
            if (ability == IToolAreaAbility.NONE) return;
            presets.add(new ToolPreset(ability, level, IToolHarvestAbility.NONE, 0));
        });

        availableAbilities.getToolHarvestAbilities().forEach((ability, level) -> {
            if (ability == IToolHarvestAbility.NONE) return;
            presets.add(new ToolPreset(IToolAreaAbility.NONE, 0, ability, level));
        });

        presets.sort(
                Comparator.comparing((ToolPreset preset) -> preset.harvestAbility)
                        .thenComparingInt(preset -> preset.harvestAbilityLevel)
                        .thenComparing(preset -> preset.areaAbility)
                        .thenComparingInt(preset -> preset.areaAbilityLevel));
    }

    public void restrictTo(AvailableAbilities availableAbilities) {
        for (ToolPreset preset : presets) {
            preset.restrictTo(availableAbilities);
        }
        if (presets.isEmpty()) {
            presets.add(new ToolPreset());
        }
        currentPreset = Math.max(0, Math.min(currentPreset, presets.size() - 1));
    }

    public ToolPreset getActivePreset() {
        return presets.get(currentPreset);
    }
}
