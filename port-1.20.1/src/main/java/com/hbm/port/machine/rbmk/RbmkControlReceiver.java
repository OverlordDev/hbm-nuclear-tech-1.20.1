package com.hbm.port.machine.rbmk;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/** Port of {@code com.hbm.interfaces.IControlReceiver} for the RBMK panel family. */
public interface RbmkControlReceiver {
    boolean hasPermission(Player player);

    void receiveControl(Player player, CompoundTag data);
}
