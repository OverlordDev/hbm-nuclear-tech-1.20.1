package com.hbm.port.block.conveyor;

import net.minecraft.world.item.ItemStack;

/** Port of {@code api.hbm.conveyor.IConveyorPackage}: the boxed stacks that ride the belt. */
public interface IConveyorPackage {
    ItemStack[] getItemStacks();
}
