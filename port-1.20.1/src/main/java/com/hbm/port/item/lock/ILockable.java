package com.hbm.port.item.lock;

import net.minecraft.world.entity.player.Player;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityLockableBase}: the lock state every
 * lockable block entity carries.
 *
 * <p>The original fields and accessors are kept one-to-one: the pin {@code lock}, the
 * {@code isLocked} flag, the pick chance multiplier {@code lockMod} (default 0.1) and
 * {@code cheesable} (whether a counterfeit key can be made, default true). The NBT keys stay
 * {@code lock}, {@code isLocked}, {@code lockMod} and {@code cheesable} in each implementing
 * entity. {@link #canAccess(Player)} delegates to {@link LockLogic}, the port of the original
 * {@code canAccess} / {@code tryPick} pair.</p>
 */
public interface ILockable {
    boolean isLocked();

    void lock();

    void unlock();

    void setPins(int pins);

    int getPins();

    void setMod(double mod);

    double getMod();

    boolean isCheesable();

    void setCheesable(boolean cheesable);

    /** {@code TileEntityLockableBase.canAccess}. */
    default boolean canAccess(Player player) {
        return LockLogic.canAccess(this, player);
    }
}
