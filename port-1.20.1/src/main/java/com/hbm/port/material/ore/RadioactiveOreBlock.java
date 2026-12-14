package com.hbm.port.material.ore;

import com.hbm.port.radiation.RadiationData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of the deprecated chunk-radiation part of {@code BlockOre(Material, float rad, float max)}.
 *
 * <p>In 1.7.10 the constructor stored {@code rad}, enabled random ticks and {@code onBlockAdded}
 * scheduled a block update after {@code tickRate(world) = 20} ticks; every {@code updateTick}
 * incremented the chunk radiation by {@code rad} and rescheduled. The only ore that used the
 * constructor is {@code ore_schrabidium} with {@code rad = 0.1} ({@code ModBlocks} line 1251), so
 * this class keeps that literal value instead of deriving it from the item hazard like
 * {@code HazardBlock} does.</p>
 */
public class RadioactiveOreBlock extends Block {
    /** {@code BlockOre.tickRate(world)} for an ore with a radiation value. */
    public static final int TICK_RATE = 20;

    private final float rad;

    public RadioactiveOreBlock(Properties properties, float rad) {
        super(properties);
        this.rad = rad;
    }

    /** {@code BlockOre.rad}; copied from the 1.7.10 constructor call. */
    public float getRadiation() {
        return rad;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level.isClientSide || rad <= 0F) return;
        level.scheduleTick(pos, this, TICK_RATE);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getBlockState(pos).is(this)) return;
        RadiationData.increment(level, pos.getX(), pos.getY(), pos.getZ(), rad);
        level.scheduleTick(pos, this, TICK_RATE);
    }
}
