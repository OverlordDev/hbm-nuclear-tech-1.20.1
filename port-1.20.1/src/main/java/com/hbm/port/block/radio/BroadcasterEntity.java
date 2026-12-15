package com.hbm.port.block.radio;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Port of {@code com.hbm.tileentity.machine.TileEntityBroadcaster}. */
public class BroadcasterEntity extends BlockEntity {
    private AABB renderBox;

    BroadcasterEntity(BlockPos pos, BlockState state) {
        super(RadioRegistration.BROADCASTER_ENTITY.get(), pos, state);
    }

    static void clientTick(Level level, BlockPos pos, BroadcasterEntity entity) {
        BroadcasterSound.tick(level, pos);
    }

    /** {@code TileEntityBroadcaster.updateEntity}, server gameplay half. */
    void tick() {
        if (level == null || level.isClientSide) return;
        double cx = worldPosition.getX() + 0.5;
        double cy = worldPosition.getY() + 0.5;
        double cz = worldPosition.getZ() + 0.5;
        AABB box = new AABB(cx - 25, cy - 25, cz - 25, cx + 25, cy + 25, cz + 25);
        for (Entity entity : level.getEntities((Entity) null, box)) {
            if (!(entity instanceof LivingEntity living)) continue;
            double d = Math.sqrt(living.distanceToSqr(cx, cy, cz));
            if (d <= 25) {
                MobEffectInstance active = living.getEffect(MobEffects.CONFUSION);
                if (active == null || active.getDuration() < 100) {
                    living.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 300, 0));
                }
            }
            if (d <= 15) {
                double t = (15 - d) / 15 * 10;
                living.hurt(RadioDamage.source(level, RadioDamage.BROADCAST), (float) t);
            }
        }
    }

    @Override public AABB getRenderBoundingBox() {
        if (renderBox == null) renderBox = new AABB(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                worldPosition.getX() + 1, worldPosition.getY() + 2, worldPosition.getZ() + 1);
        return renderBox;
    }
}
