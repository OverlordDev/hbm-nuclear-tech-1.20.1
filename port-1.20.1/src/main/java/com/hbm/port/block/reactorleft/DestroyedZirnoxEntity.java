package com.hbm.port.block.reactorleft;

import com.hbm.port.radiation.RadiationContamination;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class DestroyedZirnoxEntity extends BlockEntity {
    private boolean onFire = true;
    DestroyedZirnoxEntity(BlockPos pos, BlockState state) { super(ReactorLeftRegistration.WRECK_ENTITY.get(), pos, state); }
    void extinguish() { onFire = false; setChanged(); }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        onFire = tag.getBoolean(tag.contains("onFire") ? "onFire" : "fire");
    }
    @Override protected void saveAdditional(CompoundTag tag) { super.saveAdditional(tag); tag.putBoolean("onFire", onFire); }

    static void tick(Level level, BlockPos pos, BlockState state, DestroyedZirnoxEntity wreck) {
        if (!(level instanceof ServerLevel server)) return;
        Vec3 center = Vec3.atCenterOf(pos);
        for (LivingEntity entity : server.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(100))) {
            Vec3 delta = entity.getEyePosition().subtract(center);
            RadiationContamination.contaminate(entity, RadiationContamination.ContaminationType.CREATIVE, wreck.dose(delta));
            if (wreck.onFire && delta.length() < 5) entity.hurt(level.damageSources().onFire(), 2);
        }
        if (level.random.nextInt(5000) == 0) wreck.extinguish();
        if (wreck.onFire && level.getGameTime() % 50 == 0) flame(server, pos);
    }

    float dose(Vec3 delta) {
        Vec3 center = Vec3.atCenterOf(worldPosition);
        double len = delta.length();
        Vec3 step = delta.normalize();
        float resistance = 0;
        for (int i = 1; i < len; i++) {
            BlockPos sample = BlockPos.containing(center.add(step.scale(i)));
            resistance += level.getBlockState(sample).getBlock().getExplosionResistance();
        }
        return (onFire ? 500000F : 75000F) / Math.max(1F, resistance) / (float) (len * len);
    }

    static void flame(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.25 + level.random.nextDouble() * 0.5, pos.getY() + 1.75,
                pos.getZ() + 0.25 + level.random.nextDouble() * 0.5, 1, 0, 0, 0, 0);
        level.playSound(null, pos, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 1 + level.random.nextFloat(), level.random.nextFloat() * 0.7F + 0.3F);
    }
}
