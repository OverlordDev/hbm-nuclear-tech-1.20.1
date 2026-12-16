package com.hbm.port.item.miscitems;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;

/** Plain item with a fixed furnace burn time ({@code FuelHandler} briquette values). */
public class BurnItem extends Item {
    private final int burnTime;

    public BurnItem(int burnTime, Properties properties) {
        super(properties);
        this.burnTime = burnTime;
    }

    public int burnTime() {
        return this.burnTime;
    }

    @Override
    public int getBurnTime(ItemStack stack, RecipeType<?> type) {
        return this.burnTime;
    }
}
