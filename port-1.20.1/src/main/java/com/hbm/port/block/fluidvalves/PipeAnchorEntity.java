package com.hbm.port.block.fluidvalves;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentities.network.TileEntityPipelineBase} for the three pipe anchors:
 * the facing-derived attachment direction ({@code getOppositeDir}), the persisted linked-anchor
 * list ({@code conCount}, {@code con0..n} int arrays) and {@code disconnectAll} on removal.
 */
public abstract class PipeAnchorEntity extends BlockEntity {
    public enum NetworkType { FLUID, EXHAUST, PNEUMATIC }

    protected final List<BlockPos> connected = new ArrayList<>();

    protected PipeAnchorEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public abstract NetworkType networkType();

    /** {@code getOppositeDir()}: the face of this anchor that touches the attached block. */
    public Direction getAttachmentDirection() {
        return this.getBlockState().getValue(PipeAnchorBlock.FACING).getOpposite();
    }

    public List<BlockPos> getConnected() {
        return Collections.unmodifiableList(this.connected);
    }

    /** {@code addNodeConnection}: extends this anchor's node(s) with a link to {@code pos}. */
    protected abstract void addNodeConnection(BlockPos pos);

    /** Destroys this anchor's node(s) and forgets the cached references. */
    protected abstract void destroyNode(BlockPos pos);

    /** Called on this anchor when {@code peerPos} disconnects from it. */
    protected abstract void disconnectLink(BlockPos peerPos);

    /** {@code TileEntityPipelineBase.addConnection}: records the link and extends the node. */
    public void addConnection(BlockPos pos) {
        BlockPos immutable = pos.immutable();
        if (this.connected.add(immutable)) this.addNodeConnection(immutable);
        this.sync();
    }

    /**
     * {@code TileEntityPipelineBase.disconnectAll}: tells every linked anchor to drop this anchor
     * from its list and rebuild its node, then destroys this anchor's own node(s). The own
     * {@code connected} list is left untouched, like the original.
     */
    public void disconnectAll() {
        if (this.level == null || this.level.isClientSide) return;
        for (BlockPos pos : new ArrayList<>(this.connected)) {
            if (this.level.getBlockEntity(pos) instanceof PipeAnchorEntity peer && peer != this) {
                peer.disconnectLink(this.worldPosition);
            }
        }
        this.destroyNode(this.worldPosition);
    }

    @Override public void setRemoved() {
        if (this.level != null && !this.level.isClientSide) this.disconnectAll();
        super.setRemoved();
    }

    protected void sync() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Hook for {@code FluidPipeAnchorEntity.canConnect(TileEntityPipelineBase)}. */
    protected int canConnectAnchor(PipeAnchorEntity other) {
        return 0;
    }

    /// NBT ///

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("conCount", this.connected.size());
        for (int i = 0; i < this.connected.size(); i++) {
            BlockPos pos = this.connected.get(i);
            tag.putIntArray("con" + i, new int[] {pos.getX(), pos.getY(), pos.getZ()});
        }
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        int count = tag.getInt("conCount");
        this.connected.clear();
        for (int i = 0; i < count; i++) {
            int[] pos = tag.getIntArray("con" + i);
            if (pos.length == 3) this.connected.add(new BlockPos(pos[0], pos[1], pos[2]));
        }
    }

    @Override public CompoundTag getUpdateTag() {
        return this.saveWithoutMetadata();
    }
}
