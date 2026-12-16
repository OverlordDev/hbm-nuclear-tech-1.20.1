package com.hbm.port.entity.fx;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Port of {@code EntityVortex}: a black hole shrinking by {@code shrinkRate} (default 0.0025) per tick. */
public class VortexEntity extends BlackHoleEntity {
    public float shrinkRate = 0.0025F;

    public VortexEntity(EntityType<? extends VortexEntity> type, Level level) {
        super(type, level);
    }

    public VortexEntity(EntityType<? extends VortexEntity> type, Level level, float size) {
        super(type, level, size);
    }

    public VortexEntity setShrinkRate(float shrinkRate) {
        this.shrinkRate = shrinkRate;
        return this;
    }

    @Override
    public void tick() {
        this.setHoleSize(this.getHoleSize() - this.shrinkRate);
        if (this.getHoleSize() <= 0F) {
            this.discard();
            return;
        }
        super.tick();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.shrinkRate = tag.getFloat("shrinkRate");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("shrinkRate", this.shrinkRate);
    }
}
