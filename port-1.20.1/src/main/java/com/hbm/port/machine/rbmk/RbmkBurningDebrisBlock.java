package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code RBMKDebrisBurning}: the flaming debris shell with the original 100-120 tick
 * reschedule, the one-in-five flame burst and the one-in-a-hundred conversion back to cold
 * {@code pribris}.
 *
 * <p>Two neighbours of the original are not ported: the {@code gas_meltdown} block is not placed
 * on one-in-ten air neighbours, and the foam/boron sand check that lowers the conversion chance
 * to one in ten has no equivalent block in the port, so the chance stays at the original 100.</p>
 */
public class RbmkBurningDebrisBlock extends RbmkDebrisBlock {
    public RbmkBurningDebrisBlock(Properties properties) {
        super(properties);
    }

    /** {@code RBMKDebrisBurning.tickRate}. */
    public int tickRate(ServerLevel level) {
        return 100 + level.random.nextInt(20);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level.isClientSide) return;
        if (level.random.nextInt(3) == 0) this.flame(level, pos);
        level.scheduleTick(pos, this, this.tickRate((ServerLevel) level));
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) == 0) {
            this.flame(level, pos);
            level.playSound(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                    SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS,
                    1F + random.nextFloat(), random.nextFloat() * 0.7F + 0.3F);
        }

        // Original: foam, block_foam and boron sand drop the chance to 10. None is ported.
        int chance = 100;

        if (random.nextInt(chance) == 0) {
            level.setBlock(pos, RbmkStage3Registration.PRIBRIS.get().defaultBlockState(), 3);
        } else {
            level.scheduleTick(pos, this, this.tickRate(level));
        }
    }

    protected void flame(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server)) return;
        RandomSource random = level.random;
        server.sendParticles(ParticleTypes.FLAME,
                pos.getX() + 0.25D + random.nextDouble() * 0.5D, pos.getY() + 1.75D,
                pos.getZ() + 0.25D + random.nextDouble() * 0.5D, 1, 0D, 0D, 0D, 0D);
    }
}
