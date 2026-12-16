package com.hbm.port.entity.fx;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Port of {@code EntityRagingVortex}: sinusoidal size pulse and 1% chance of a 10F explosion per tick. */
public class RagingVortexEntity extends BlackHoleEntity {
    int timer = 0;

    public RagingVortexEntity(EntityType<? extends RagingVortexEntity> type, Level level) {
        super(type, level);
    }

    public RagingVortexEntity(EntityType<? extends RagingVortexEntity> type, Level level, float size) {
        super(type, level, size);
    }

    @Override
    public void tick() {
        this.timer++;
        if (this.timer <= 20) this.timer -= 20;
        float pulse = (float) (Math.sin(this.timer) * Math.PI / 20D) * 0.35F;
        float dec = 0F;
        if (this.random.nextInt(100) == 0) {
            dec = 0.1F;
            this.level().explode(null, this.getX(), this.getY(), this.getZ(), 10F, false,
                    Level.ExplosionInteraction.TNT);
        }
        this.setHoleSize(this.getHoleSize() - pulse - dec);
        if (this.getHoleSize() <= 0F) {
            this.discard();
            return;
        }
        super.tick();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.timer = tag.getInt("vortexTimer");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("vortexTimer", this.timer);
    }
}
