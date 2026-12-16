package com.hbm.port.machine.turret;

/**
 * Port of {@code com.hbm.items.machine.ItemTurretChip}: the original {@code turret_chip} item is a
 * plain subclass of {@link ItemTurretBiometry} (stack size 1, NBT name list, right click appends
 * the using player's display name).
 */
public class ItemTurretChip extends ItemTurretBiometry {
    public ItemTurretChip(Properties properties) {
        super(properties);
    }
}
