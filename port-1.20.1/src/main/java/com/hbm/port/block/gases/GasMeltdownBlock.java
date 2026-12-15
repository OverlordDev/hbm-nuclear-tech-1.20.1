package com.hbm.port.block.gases;

import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import com.hbm.port.radiation.RadiationContamination;
import com.hbm.port.radiation.RadiationContamination.ContaminationType;
import com.hbm.port.radiation.RadiationData;
import com.hbm.port.radiation.RadiationRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code BlockGasMeltdown}: colour (0.1, 0.4, 0.1), townaura particle every display tick,
 * 1/2 UP else DOWN, horizontal fallback. Per tick: random of 6 directions, 1/7 chance to place
 * dense radon into plain air, +5 chunk RAD when the gas can see the sky, 1/350 dissipation.
 */
public class GasMeltdownBlock extends GasBlock {
    public GasMeltdownBlock(Properties properties) {
        super(0.1F, 0.4F, 0.1F, properties);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity living)) return;
        RadiationContamination.contaminate(living, ContaminationType.CREATIVE, 0.5F);
        living.addEffect(new MobEffectInstance(RadiationRegistration.RADIATION_EFFECT.get(), 60 * 20, 2));
        if (GasProtection.hasAllProtection(living, HazardClass.PARTICLE_FINE)) {
            GasProtection.damageGasMaskFilter(living, 1);
        } else {
            GasExposure.incrementAsbestos(living, 5);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        level.addParticle(ParticleTypes.MYCELIUM, pos.getX() + random.nextFloat(), pos.getY() + random.nextFloat(),
                pos.getZ() + random.nextFloat(), 0D, 0D, 0D);
    }

    @Override
    public Direction getFirstDirection(ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(2) == 0) return Direction.UP;
        return Direction.DOWN;
    }

    @Override
    public Direction getSecondDirection(ServerLevel level, BlockPos pos, RandomSource random) {
        return randomHorizontal(random);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.isClientSide) {
            Direction dir = randomDirection(random);
            BlockPos target = pos.relative(dir);
            if (random.nextInt(7) == 0 && level.getBlockState(target).is(Blocks.AIR)) {
                level.setBlockAndUpdate(target, GasesRegistration.GAS_RADON_DENSE.get().defaultBlockState());
            }
            if (level.canSeeSky(pos)) {
                RadiationData.increment(level, pos.getX(), pos.getY(), pos.getZ(), 5F);
            }
            if (random.nextInt(350) == 0) {
                removeGas(level, pos);
                return;
            }
        }
        super.tick(state, level, pos, random);
    }
}
