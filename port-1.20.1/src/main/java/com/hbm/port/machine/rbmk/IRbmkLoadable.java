package com.hbm.port.machine.rbmk;

import net.minecraft.world.item.ItemStack;

/** Port of {@code com.hbm.tileentity.machine.rbmk.IRBMKLoadable} (used by the RBMK autoloader). */
public interface IRbmkLoadable {
    boolean canLoad(ItemStack toLoad);

    void load(ItemStack toLoad);

    boolean canUnload();

    ItemStack provideNext();

    void unload();
}
