package com.hbm.port.material.oreworld;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.blocks.generic.BlockSmolder} for {@code ore_nether_smoldering}:
 * 0.4 hardness, 10 resistance, light level 15 (the original {@code setLightLevel(1F)}), fire on
 * walk and the client-only lava/flame display particles when the block above is air. Drops
 * {@code powder_fire} without fortune, carried by the loot table.
 */
public class SmolderingBlock extends Block {
    public SmolderingBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide) entity.setSecondsOnFire(3);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (level.getBlockState(pos.above()).isAir()) {
            double x = pos.getX() + 0.25D + random.nextDouble() * 0.5D;
            double y = pos.getY() + 1.1D;
            double z = pos.getZ() + 0.25D + random.nextDouble() * 0.5D;
            level.addParticle(ParticleTypes.LAVA, x, y, z, 0D, 0D, 0D);
            level.addParticle(ParticleTypes.FLAME, x, y, z, 0D, 0D, 0D);
        }
    }
}
