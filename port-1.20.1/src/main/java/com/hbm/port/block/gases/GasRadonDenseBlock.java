package com.hbm.port.block.gases;

import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import com.hbm.port.nuke.FalloutBlock;
import com.hbm.port.nuke.NukeRegistration;
import com.hbm.port.radiation.RadiationContamination;
import com.hbm.port.radiation.RadiationContamination.ContaminationType;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code BlockGasRadonDense}: colour (0.1, 0.5, 0.1), townaura particle every display
 * tick, 1/5 UP else DOWN, horizontal fallback. Unprotected living entities receive 0.5 RAD with
 * CREATIVE, radiation 15s/0 and 5 asbestos. Per tick: 1/20 chance to turn grass below into
 * waste_earth; 1/30 chance to dissipate and place the fallout layer if the ported fallout block
 * accepts the position.
 */
public class GasRadonDenseBlock extends GasBlock {
    public GasRadonDenseBlock(Properties properties) {
        super(0.1F, 0.5F, 0.1F, properties);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity living)) return;
        if (GasProtection.hasAllProtection(living, HazardClass.PARTICLE_FINE)) {
            GasProtection.damageGasMaskFilter(living, 1);
        } else {
            RadiationContamination.contaminate(living, ContaminationType.CREATIVE, 0.5F);
            living.addEffect(new MobEffectInstance(RadiationRegistration.RADIATION_EFFECT.get(), 15 * 20, 0));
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
        if (random.nextInt(5) == 0) return Direction.UP;
        return Direction.DOWN;
    }

    @Override
    public Direction getSecondDirection(ServerLevel level, BlockPos pos, RandomSource random) {
        return randomHorizontal(random);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.isClientSide) {
            if (random.nextInt(20) == 0) {
                BlockPos below = pos.below();
                if (level.getBlockState(below).is(Blocks.GRASS_BLOCK)) {
                    level.setBlockAndUpdate(below, DecoRegistration.WASTE_EARTH.get().defaultBlockState());
                }
            }
            if (random.nextInt(30) == 0) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                Block fallout = NukeRegistration.FALLOUT.get();
                if (fallout instanceof FalloutBlock falloutBlock && falloutBlock.canPlaceAt(level, pos)) {
                    level.setBlock(pos, fallout.defaultBlockState(), Block.UPDATE_ALL);
                }
                return;
            }
        }
        super.tick(state, level, pos, random);
    }
}
