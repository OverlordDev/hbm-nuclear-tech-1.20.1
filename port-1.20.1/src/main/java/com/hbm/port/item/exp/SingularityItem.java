package com.hbm.port.item.exp;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code ItemSingularity}: one flattened item per {@code EnumSingularityType}, stack 1,
 * with {@code nuclear_waste} as the crafting remainder (the original container item). The
 * on-ground drop explosion needs the unported black-hole/vortex entities and stays unported.
 */
public class SingularityItem extends Item {
    public SingularityItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        Item waste = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", "nuclear_waste"));
        return waste == null ? ItemStack.EMPTY : new ItemStack(waste);
    }
}
