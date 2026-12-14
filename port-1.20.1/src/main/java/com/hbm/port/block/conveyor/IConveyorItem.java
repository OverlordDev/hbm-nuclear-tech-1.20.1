package com.hbm.port.block.conveyor;

import net.minecraft.world.item.ItemStack;

/** Port of {@code api.hbm.conveyor.IConveyorItem}: the item stack that rides the belt. */
public interface IConveyorItem {
    ItemStack getItemStack();
}
