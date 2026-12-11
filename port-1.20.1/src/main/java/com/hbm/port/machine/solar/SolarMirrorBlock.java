package com.hbm.port.machine.solar;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.blocks.machine.SolarMirror}: a single non-opaque block with no facing
 * state. The original has no orientation metadata either; its orientation is entirely derived
 * from the block entity target, and {@code RenderMirror} rotated the mirror group towards it. The
 * port keeps the same target-driven behaviour (the static base is the block model, the moving
 * panel is drawn by {@code SolarMirrorRenderer}).
 */
public class SolarMirrorBlock extends BaseEntityBlock {
    public SolarMirrorBlock(Properties properties) {
        super(properties);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    /**
     * The original mirror is a non-opaque block, and the tile entity reads the sky light at its own
     * position. A light-blocking full cube would make that value zero and break the sun check, so
     * the block is made transparent to sky light like the original render-as-normal-block=false
     * block effectively was.
     */
    @Override public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) { return 0; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SolarMirrorEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, SolarRegistration.SOLAR_MIRROR_ENTITY.get(), SolarMirrorEntity::tick);
    }

    /** The original block name key; the merge fragments use the original {@code tile.*} keys. */
    @Override public String getDescriptionId() { return "tile.solar_mirror.name"; }
}
