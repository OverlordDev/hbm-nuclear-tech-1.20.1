package com.hbm.port.machine.rbmk;

import com.hbm.port.radiation.RadiationContamination;
import com.hbm.port.radiation.RadiationContamination.ContaminationType;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code RBMKDebrisRadiating}: the smoldering debris shell. Metadata 0..15 becomes the
 * {@link #CHARGE} block state; every completed charge step converts the shell into
 * {@code pribris_burning}, exactly like the original.
 *
 * <p>{@code radiate} is copied literally: 1,000,000 RAD at the shell, a 100 block search radius,
 * the summed explosion resistance of every block along the line of sight, then
 * {@code rads / resistance / distance^2} through {@code ContaminationUtil.contaminate} as a
 * CREATIVE contamination. Targets closer than 5 blocks also take 100 fire damage. The original
 * marshmallow-in-hand easter egg is dropped because the item is not ported.</p>
 */
public class RbmkRadiatingDebrisBlock extends RbmkBurningDebrisBlock {
    public static final IntegerProperty CHARGE = IntegerProperty.create("charge", 0, 15);

    public RbmkRadiatingDebrisBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(CHARGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(CHARGE);
    }

    /** {@code RBMKDebrisRadiating.tickRate}. */
    @Override
    public int tickRate(ServerLevel level) {
        return 20 + level.random.nextInt(20);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        this.radiate(level, pos);

        if (random.nextInt(5) == 0) {
            serverFlame(level, pos, random);
            level.playSound(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                    SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS,
                    1F + random.nextFloat(), random.nextFloat() * 0.7F + 0.3F);
        }

        // Original: boron sand drops the chance to 25. The block is not ported, so 1000 stays.
        int chance = 1000;

        if (random.nextInt(chance) == 0) {
            int charge = state.getValue(CHARGE);
            if (charge < 15) {
                level.setBlock(pos, state.setValue(CHARGE, charge + 1), 2);
                level.scheduleTick(pos, this, this.tickRate(level));
            } else {
                level.setBlock(pos, RbmkStage3Registration.PRIBRIS_BURNING.get().defaultBlockState(), 3);
            }
        } else {
            level.scheduleTick(pos, this, this.tickRate(level));
        }
    }

    private void serverFlame(ServerLevel level, BlockPos pos, RandomSource random) {
        level.sendParticles(ParticleTypes.FLAME,
                pos.getX() + random.nextDouble(), pos.getY() + 1.75D, pos.getZ() + random.nextDouble(),
                1, 0D, 0D, 0D, 0D);
    }

    /** {@code RBMKDebrisRadiating.radiate}. */
    public void radiate(ServerLevel level, BlockPos pos) {
        float rads = 1_000_000F;
        double range = 100D;
        double centerX = pos.getX() + 0.5D;
        double centerY = pos.getY() + 0.5D;
        double centerZ = pos.getZ() + 0.5D;

        AABB box = new AABB(centerX - range, centerY - range, centerZ - range,
                centerX + range, centerY + range, centerZ + range);
        List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, box);

        for (LivingEntity entity : entities) {
            Vec3 vec = new Vec3(entity.getX() - centerX,
                    entity.getY() + entity.getEyeHeight() - centerY, entity.getZ() - centerZ);
            double len = vec.length();
            if (len == 0D) continue;
            vec = vec.normalize();

            float resistance = 0F;
            for (int i = 1; i < len; i++) {
                BlockPos sample = BlockPos.containing(centerX + vec.x * i, centerY + vec.y * i, centerZ + vec.z * i);
                resistance += level.getBlockState(sample).getExplosionResistance(level, sample, null);
            }
            if (resistance < 1F) resistance = 1F;

            float entityRads = rads / resistance / (float) (len * len);
            RadiationContamination.contaminate(entity, ContaminationType.CREATIVE, entityRads);

            if (len < 5D) entity.hurt(level.damageSources().inFire(), 100F);
        }
    }
}
