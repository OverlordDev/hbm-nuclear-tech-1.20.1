package com.hbm.port.item.miscitems;

import net.minecraft.world.entity.LivingEntity;

/**
 * The per-entity contagion timer of {@code HbmLivingProps} ({@code hfr_contagion}), stored in
 * Forge persistent data so it survives save/load. Only the MKU syringe writes it in this slice;
 * the contagion on-death explosion and mob infection systems are not ported.
 */
public final class Contagion {
    public static final String NBT_KEY = "hfr_contagion";
    public static final int MKU_TICKS = 3 * 60 * 60 * 20;

    private Contagion() { }

    public static void setContagion(LivingEntity entity, int ticks) {
        if (entity == null) return;
        entity.getPersistentData().putInt(NBT_KEY, ticks);
    }

    public static int getContagion(LivingEntity entity) {
        return entity == null ? 0 : entity.getPersistentData().getInt(NBT_KEY);
    }
}
