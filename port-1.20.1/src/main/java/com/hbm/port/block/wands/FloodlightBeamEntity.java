package com.hbm.port.block.wands;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code FloodlightBeam.TileEntityFloodlightBeam}. */
public class FloodlightBeamEntity extends BlockEntity {
    public FloodlightEntity cache;
    public int sourceX;
    public int sourceY;
    public int sourceZ;
    public int index;

    FloodlightBeamEntity(BlockPos pos, BlockState state) {
        super(WandsRegistration.FLOODLIGHT_BEAM_ENTITY.get(), pos, state);
    }

    void serverTick() {
        if (level == null || level.isClientSide) return;
        if (level.getGameTime() % 5 != 0) return;
        updateBeam();
    }

    /** Body of the original {@code updateEntity}; the 5-tick guard lives in {@link #serverTick()}. */
    void updateBeam() {
        if (level == null || level.isClientSide) return;
        if (cache == null) {
            if (level.hasChunk(sourceX >> 4, sourceZ >> 4)) {
                BlockEntity tile = level.getBlockEntity(new BlockPos(sourceX, sourceY, sourceZ));
                if (tile instanceof FloodlightEntity floodlight) {
                    cache = floodlight;
                } else {
                    level.setBlock(worldPosition, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        boolean invalidIndex = index < 0 || index >= FloodlightEntity.LIGHT_COUNT;
        if ((cache != null && (cache.isRemoved() || !cache.isOn || invalidIndex
                || !worldPosition.equals(cache.lightPos[index]))) || sourceY == 0) {
            level.setBlock(worldPosition, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    public void setSource(FloodlightEntity floodlight, int x, int y, int z, int i) {
        cache = floodlight;
        sourceX = x;
        sourceY = y;
        sourceZ = z;
        index = i;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("sourceX", sourceX);
        tag.putInt("sourceY", sourceY);
        tag.putInt("sourceZ", sourceZ);
        tag.putInt("index", index);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        sourceX = tag.getInt("sourceX");
        sourceY = tag.getInt("sourceY");
        sourceZ = tag.getInt("sourceZ");
        index = tag.getInt("index");
    }
}
