package com.hbm.port.block.radiation;

import com.hbm.port.radiation.RadiationRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;

final class TrinititeOre extends Block {
    TrinititeOre() {
        super(Properties.of().strength(0.5F, 2.5F).sound(SoundType.SAND));
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide && entity instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(RadiationRegistration.RADIATION_EFFECT.get(), 100, 2));
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) == 0) level.addParticle(ParticleTypes.MYCELIUM,
                pos.getX() + random.nextFloat(), pos.getY() + 1.0625, pos.getZ() + random.nextFloat(), 0, 0, 0);
    }
}
