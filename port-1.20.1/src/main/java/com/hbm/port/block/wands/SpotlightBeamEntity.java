package com.hbm.port.block.wands;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code com.hbm.tileentity.TileEntityData}: stores the six incoming-light direction bits. */
public class SpotlightBeamEntity extends BlockEntity {
    public int metadata;

    SpotlightBeamEntity(BlockPos pos, BlockState state) {
        super(WandsRegistration.SPOTLIGHT_BEAM_ENTITY.get(), pos, state);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("meta", metadata);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        metadata = tag.getInt("meta");
    }
}
