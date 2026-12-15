package com.hbm.port.block.deco6;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

final class EmitterEntity extends BlockEntity {
    int effect, color, beam;
    float girth = .5F;

    static BlockEntityType<EmitterEntity> type(BlockState state) {
        return (state.getBlock() instanceof BlockEmitter ? Deco6Registration.LIGHT_TYPE : Deco6Registration.PARTICLE_TYPE).get();
    }

    EmitterEntity(BlockPos pos, BlockState state) { super(type(state), pos, state); }

    static void tick(Level level, BlockPos pos, BlockState state, EmitterEntity e) {
        if (level.isClientSide) {
            if (e.effect != 0) EmitterClient.particle(e);
        } else if (level.getGameTime() % 20 == 0) {
            e.scan(level, pos, state.getValue(BlockEmitter.FACING));
        }
    }

    void scan(Level level, BlockPos pos, Direction dir) {
        int previous = beam;
        for (int i = 1; i <= 100; i++) {
            beam = i;
            BlockPos target = pos.relative(dir, i);
            if (level.getBlockState(target).isSolidRender(level, target)) break;
        }
        if (beam != previous) level.sendBlockUpdated(pos, getBlockState(), getBlockState(), 2);
    }

    void sync() {
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("effect", effect);
        if (getBlockState().getBlock() instanceof BlockEmitter) {
            tag.putInt("color", color);
            tag.putFloat("girth", girth);
        }
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        effect = tag.getInt("effect");
        color = tag.getInt("color");
        if (tag.contains("girth")) girth = tag.getFloat("girth");
        beam = tag.getInt("beam");
    }

    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = saveWithoutMetadata();
        tag.putInt("beam", beam);
        return tag;
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public AABB getRenderBoundingBox() { return INFINITE_EXTENT_AABB; }
}
