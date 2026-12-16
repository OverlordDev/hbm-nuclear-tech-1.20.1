package com.hbm.port.entity.mob2;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.projectile.EntityBoxcar}: falls with gravity 0.03 (terminal
 * -1.5), on a non-air own cell plays {@code weapon.trainImpact} at volume 100, spawns the
 * {@code boxcar} block at {@code (floor x, floor(y+0.5), floor z)}, deals 1000 {@code boxcar}
 * damage to every entity in the 4 x 4 x 4 box and removes itself. Client bf particles omitted.
 */
public class EntityBoxcar extends Entity {
    public EntityBoxcar(EntityType<? extends EntityBoxcar> type, Level level) {
        super(type, level);
    }

    @Override protected void defineSynchedData() { }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }

    @Override
    public void tick() {
        super.tick();
        Vec3 motion = this.getDeltaMovement();
        this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
        double my = motion.y - 0.03D;
        if (my < -1.5D) my = -1.5D;
        this.setDeltaMovement(motion.x, my, motion.z);
        BlockPos cell = new BlockPos((int) this.getX(), (int) this.getY(), (int) this.getZ());
        if (!this.level().getBlockState(cell).isAir()) {
            Mob2Hooks.tryPlay(this.level(), "weapon.trainImpact", getX(), getY(), getZ(), 100.0F, 1.0F);
            this.discard();
            DamageSource source = Mob2Hooks.source(this.level(), Mob2Hooks.BOXCAR);
            AABB box = new AABB(getX() - 2, getY() - 2, getZ() - 2, getX() + 2, getY() + 2, getZ() + 2);
            List<Entity> list = this.level().getEntitiesOfClass(Entity.class, box);
            for (Entity e : list) e.hurt(source, 1000.0F);
            if (!this.level().isClientSide()) {
                var block = Mob2Hooks.block("boxcar");
                BlockPos place = new BlockPos((int) Math.floor(this.getX()),
                        (int) Math.floor(this.getY() + 0.5D), (int) Math.floor(this.getZ()));
                this.level().setBlock(place, block.defaultBlockState(), 3);
            }
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 25000.0D;
    }
}
