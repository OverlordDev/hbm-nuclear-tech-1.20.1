package com.hbm.port.block.gases;

import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code BlockGasCoal}: colour (0.2, 0.2, 0.2), smoke particle every display tick, 1/20
 * dissipation per tick, 1/5 DOWN else random of 6 directions, horizontal fallback.
 */
public class GasCoalBlock extends GasBlock {
    public GasCoalBlock(Properties properties) {
        super(0.2F, 0.2F, 0.2F, properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        level.addParticle(ParticleTypes.SMOKE, pos.getX() + random.nextFloat(), pos.getY() + random.nextFloat(),
                pos.getZ() + random.nextFloat(), 0D, 0D, 0D);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity living)) return;
        if (!GasProtection.hasProtection(living, HazardClass.PARTICLE_COARSE)) {
            GasExposure.incrementBlackLung(living, 10);
        }
    }

    @Override
    public Direction getFirstDirection(ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) == 0) return Direction.DOWN;
        return randomDirection(random);
    }

    @Override
    public Direction getSecondDirection(ServerLevel level, BlockPos pos, RandomSource random) {
        return randomHorizontal(random);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.isClientSide && random.nextInt(20) == 0) {
            removeGas(level, pos);
            return;
        }
        super.tick(state, level, pos, random);
    }
}
