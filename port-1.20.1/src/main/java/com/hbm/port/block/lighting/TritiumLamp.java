package com.hbm.port.block.lighting;

import com.hbm.port.HbmPort;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

class TritiumLamp extends Block {
    private final ResourceLocation other;
    private final boolean lit;
    private final boolean inverted;

    TritiumLamp(String other, boolean lit) {
        this(other, lit, false, Properties.of().strength(3).sound(SoundType.GLASS));
    }

    TritiumLamp(String other, boolean lit, boolean inverted, Properties properties) {
        super(properties.lightLevel(state -> lit ? 15 : 0));
        this.other = new ResourceLocation(HbmPort.MOD_ID, other);
        this.lit = lit;
        this.inverted = inverted;
    }

    BlockState switched(BlockState state) {
        return ForgeRegistries.BLOCKS.getValue(other).withPropertiesOf(state);
    }

    boolean broken(BlockState state) {
        return false;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!old.is(this)) updatePower(state, level, pos);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        updatePower(state, level, pos);
    }

    private void updatePower(BlockState state, Level level, BlockPos pos) {
        if (level.isClientSide || broken(state) || lit == (level.hasNeighborSignal(pos) != inverted)) return;
        if (lit) level.scheduleTick(pos, this, 4);
        else level.setBlock(pos, switched(state), UPDATE_CLIENTS);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (lit && level.hasNeighborSignal(pos) == inverted) level.setBlock(pos, switched(state), UPDATE_CLIENTS);
    }
}
