package com.hbm.port.entity.mob2;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.projectile.EntityDuchessGambit}: gravity 0.03 (terminal -1.5);
 * on a non-air own cell plays {@code alarm.gambit} at volume 10000, deals 1000 {@code boat}
 * damage in the 10 x 4 x 18 box, explodes five strength-2 blasts along Z at -6..+6, places the
 * {@code boat} block at {@code (int)(x-0.5), (int)(y+0.5), (int)(z-0.5)} and removes itself.
 * Client bf particles and the shock particle rings are omitted.
 */
public class EntityDuchessGambit extends Entity {
    public EntityDuchessGambit(EntityType<? extends EntityDuchessGambit> type, Level level) {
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
            Mob2Hooks.tryPlay(this.level(), "alarm.gambit", getX(), getY(), getZ(), 10000.0F, 1.0F);
            this.discard();
            DamageSource source = Mob2Hooks.source(this.level(), Mob2Hooks.BOAT);
            AABB box = new AABB(getX() - 5, getY() - 2, getZ() - 9, getX() + 5, getY() + 2, getZ() + 9);
            for (Entity e : this.level().getEntitiesOfClass(Entity.class, box)) {
                e.hurt(source, 1000.0F);
            }
            if (!this.level().isClientSide()) {
                for (int dz : new int[]{-6, -3, 0, 3, 6}) {
                    this.level().explode(null, getX(), getY(), getZ() + dz, 2.0F,
                            Level.ExplosionInteraction.TNT);
                }
                var block = Mob2Hooks.block("boat");
                BlockPos place = new BlockPos((int) (this.getX() - 0.5D),
                        (int) (this.getY() + 0.5D), (int) (this.getZ() - 0.5D));
                this.level().setBlock(place, block.defaultBlockState(), 3);
            }
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 25000.0D;
    }
}
