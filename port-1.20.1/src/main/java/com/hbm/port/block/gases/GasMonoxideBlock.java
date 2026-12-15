package com.hbm.port.block.gases;

import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code BlockGasMonoxide}: colour (0.1, 0.1, 0.1), DOWN then horizontal fallback, 1/100
 * dissipation per tick, 1 damage through the bypassing {@code monoxide} source unless the helmet
 * protects GAS_MONOXIDE (then the gas mask filter takes 1 damage).
 */
public class GasMonoxideBlock extends GasBlock {
    public GasMonoxideBlock(Properties properties) {
        super(0.1F, 0.1F, 0.1F, properties);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity living)) return;
        if (GasProtection.hasAllProtection(living, HazardClass.GAS_MONOXIDE)) {
            GasProtection.damageGasMaskFilter(living, 1);
        } else {
            living.hurt(GasDamage.monoxide(level), 1F);
        }
    }

    @Override
    public Direction getFirstDirection(ServerLevel level, BlockPos pos, RandomSource random) {
        return Direction.DOWN;
    }

    @Override
    public Direction getSecondDirection(ServerLevel level, BlockPos pos, RandomSource random) {
        return randomHorizontal(random);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.isClientSide && random.nextInt(100) == 0) {
            removeGas(level, pos);
            return;
        }
        super.tick(state, level, pos, random);
    }
}
