package com.hbm.port.item.lock;

/**
 * Port of the {@code muffled} flag on {@code com.hbm.tileentity.TileEntityLoadedBase} that
 * {@code ItemMuffler} sets. The 1.7.10 base class carried the flag (and its NBT) for every
 * machine; the port's block entities extend {@code BlockEntity} directly, so only entities
 * that already persist a {@code muffled} flag implement this (currently the power3 receiver
 * base). {@code ItemMuffler} still refuses every other entity, exactly like the original
 * refused non-loaded bases.
 */
public interface IMuffled {
    boolean isMuffled();

    void setMuffled(boolean muffled);
}
