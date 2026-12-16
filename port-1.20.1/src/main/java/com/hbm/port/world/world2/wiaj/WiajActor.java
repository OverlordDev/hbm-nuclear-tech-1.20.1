package com.hbm.port.world.world2.wiaj;

import net.minecraft.nbt.CompoundTag;

/** Common headless actor contract (the original ISpecialActor without GL draw methods). */
public interface WiajActor {
    default void updateActor(JarScene scene) { }
    default void setActorData(CompoundTag data) { }
    default void setDataPoint(String tag, Object value) { }
}
