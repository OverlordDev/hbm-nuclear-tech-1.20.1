package com.hbm.port.material.tool.ability;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Port of {@code com.hbm.handler.ability.ToolPreset}: one area ability plus one harvest ability,
 * each with its level. NBT keys are unchanged so presets written by the original can be read.
 */
public final class ToolPreset {
    public IToolAreaAbility areaAbility = IToolAreaAbility.NONE;
    public int areaAbilityLevel = 0;
    public IToolHarvestAbility harvestAbility = IToolHarvestAbility.NONE;
    public int harvestAbilityLevel = 0;

    public ToolPreset() { }

    public ToolPreset(IToolAreaAbility areaAbility, IToolHarvestAbility harvestAbility) {
        this.areaAbility = areaAbility;
        this.harvestAbility = harvestAbility;
    }

    public ToolPreset(IToolAreaAbility areaAbility, int areaAbilityLevel, IToolHarvestAbility harvestAbility,
            int harvestAbilityLevel) {
        this.areaAbility = areaAbility;
        this.areaAbilityLevel = areaAbilityLevel;
        this.harvestAbility = harvestAbility;
        this.harvestAbilityLevel = harvestAbilityLevel;
    }

    public Component getMessage() {
        if (isNone()) {
            return Component.literal("[Tool ability deactivated]").withStyle(ChatFormatting.GOLD);
        }

        boolean hasArea = areaAbility != IToolAreaAbility.NONE;
        boolean hasHarvest = harvestAbility != IToolHarvestAbility.NONE;

        MutableComponent message = Component.literal("[Enabled ").withStyle(ChatFormatting.YELLOW);
        if (hasArea) {
            message.append(areaAbility.getFullName(areaAbilityLevel));
        }
        if (hasArea && hasHarvest) {
            message.append(" + ");
        }
        if (hasHarvest) {
            message.append(harvestAbility.getFullName(harvestAbilityLevel));
        }
        return message;
    }

    public boolean isNone() {
        return areaAbility == IToolAreaAbility.NONE && harvestAbility == IToolHarvestAbility.NONE;
    }

    public void writeToNBT(CompoundTag nbt) {
        nbt.putString("area", areaAbility.getName());
        nbt.putInt("areaLevel", areaAbilityLevel);
        nbt.putString("harvest", harvestAbility.getName());
        nbt.putInt("harvestLevel", harvestAbilityLevel);
    }

    public void readFromNBT(CompoundTag nbt) {
        areaAbility = IToolAreaAbility.getByName(nbt.getString("area"));
        areaAbilityLevel = nbt.getInt("areaLevel");
        harvestAbility = IToolHarvestAbility.getByName(nbt.getString("harvest"));
        harvestAbilityLevel = nbt.getInt("harvestLevel");

        areaAbilityLevel = Math.min(areaAbilityLevel, areaAbility.levels() - 1);
        harvestAbilityLevel = Math.min(harvestAbilityLevel, harvestAbility.levels() - 1);
    }

    public void restrictTo(AvailableAbilities availableAbilities) {
        int maxAreaLevel = availableAbilities.maxLevel(areaAbility);

        if (maxAreaLevel == -1) {
            areaAbility = IToolAreaAbility.NONE;
            areaAbilityLevel = 0;
        } else if (areaAbilityLevel > maxAreaLevel) {
            areaAbilityLevel = maxAreaLevel;
        } else if (areaAbilityLevel < 0) {
            areaAbilityLevel = 0;
        }

        if (!areaAbility.allowsHarvest(areaAbilityLevel)) {
            harvestAbility = IToolHarvestAbility.NONE;
            harvestAbilityLevel = 0;
        }

        int maxHarvestLevel = availableAbilities.maxLevel(harvestAbility);

        if (maxHarvestLevel == -1) {
            harvestAbility = IToolHarvestAbility.NONE;
            harvestAbilityLevel = 0;
        } else if (harvestAbilityLevel > maxHarvestLevel) {
            harvestAbilityLevel = maxHarvestLevel;
        } else if (harvestAbilityLevel < 0) {
            harvestAbilityLevel = 0;
        }
    }
}
