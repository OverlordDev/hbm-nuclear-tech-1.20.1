package com.hbm.port.material.oreworld;

import com.hbm.port.block.gases.GasesRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.blocks.generic.BlockNetherCoal} ({@code BlockOutgas} subclass) for
 * {@code ore_nether_coal}: 0.4 hardness, 10 resistance, light level 10 (the original
 * {@code 10F/15F}), stone sound, fire on walk, and the original break outgas replacing the
 * broken block with {@code gas_monoxide}. The original registration passed
 * {@code randomTick = false, rate = 5, onBreak = true, onNeighbour = false}, so no random tick is
 * scheduled; item drops come from the loot table ({@code coal_infernal}, fortune-scaled). Client
 * display particles are ported to {@code animateTick}. The {@code BlockOre} neighbour oil swap is
 * not inherited because {@code BlockOutgas} overrides it without calling super.
 */
public class NetherCoalBlock extends Block {
    public NetherCoalBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide) entity.setSecondsOnFire(3);
    }

    @Override
    public void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean xp) {
        level.setBlock(pos, GasesRegistration.GAS_MONOXIDE.get().defaultBlockState(), 3);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        for (Direction dir : Direction.values()) {
            if (dir == Direction.DOWN) continue;
            if (!level.getBlockState(pos.relative(dir)).isAir()) continue;
            double ix = pos.getX() + 0.5F + dir.getStepX() + random.nextDouble() - 0.5D;
            double iy = pos.getY() + 0.5F + dir.getStepY() + random.nextDouble() - 0.5D;
            double iz = pos.getZ() + 0.5F + dir.getStepZ() + random.nextDouble() - 0.5D;
            if (dir.getStepX() != 0) {
                ix = pos.getX() + 0.5F + dir.getStepX() * 0.5D + random.nextDouble() * 0.125D * dir.getStepX();
            }
            if (dir.getStepY() != 0) {
                iy = pos.getY() + 0.5F + dir.getStepY() * 0.5D + random.nextDouble() * 0.125D * dir.getStepY();
            }
            if (dir.getStepZ() != 0) {
                iz = pos.getZ() + 0.5F + dir.getStepZ() * 0.5D + random.nextDouble() * 0.125D * dir.getStepZ();
            }
            level.addParticle(ParticleTypes.FLAME, ix, iy, iz, 0D, 0D, 0D);
            level.addParticle(ParticleTypes.SMOKE, ix, iy, iz, 0D, 0D, 0D);
            level.addParticle(ParticleTypes.SMOKE, ix, iy, iz, 0D, 0.1D, 0D);
        }
    }
}
