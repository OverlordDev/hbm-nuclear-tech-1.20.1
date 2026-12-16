package com.hbm.port.entity.fx;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Port of {@code EntityQuasar}: a black hole rendered with the quasar disc texture. */
public class QuasarEntity extends BlackHoleEntity {
    public QuasarEntity(EntityType<? extends QuasarEntity> type, Level level) {
        super(type, level);
    }

    public QuasarEntity(EntityType<? extends QuasarEntity> type, Level level, float size) {
        super(type, level, size);
    }
}
