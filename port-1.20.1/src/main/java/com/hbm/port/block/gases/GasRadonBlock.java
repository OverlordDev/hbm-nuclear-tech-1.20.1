package com.hbm.port.block.gases;

import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import com.hbm.port.radiation.RadiationContamination;
import com.hbm.port.radiation.RadiationContamination.ContaminationType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code BlockGasRadon}: colour (0.1, 0.8, 0.1), 1/5 UP else DOWN, horizontal fallback,
 * 1/50 dissipation per tick. Unprotected living entities receive 0.05 RAD with RAD_BYPASS and
 * 1 asbestos; a helmet protecting PARTICLE_FINE instead loses 1 filter damage.
 */
public class GasRadonBlock extends GasBlock {
    public GasRadonBlock(Properties properties) {
        super(0.1F, 0.8F, 0.1F, properties);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity living)) return;
        if (GasProtection.hasAllProtection(living, HazardClass.PARTICLE_FINE)) {
            GasProtection.damageGasMaskFilter(living, 1);
        } else {
            RadiationContamination.contaminate(living, ContaminationType.RAD_BYPASS, 0.05F);
            GasExposure.incrementAsbestos(living, 1);
        }
    }

    @Override
    public Direction getFirstDirection(ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) == 0) return Direction.UP;
        return Direction.DOWN;
    }

    @Override
    public Direction getSecondDirection(ServerLevel level, BlockPos pos, RandomSource random) {
        return randomHorizontal(random);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.isClientSide && random.nextInt(50) == 0) {
            removeGas(level, pos);
            return;
        }
        super.tick(state, level, pos, random);
    }
}
