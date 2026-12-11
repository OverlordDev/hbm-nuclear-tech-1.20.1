package com.hbm.port.fluid;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidPipe;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.network.TileEntityPipeBaseNT} for the universal fluid duct.
 *
 * <p>The node is created lazily on the first server tick (or reused if one already exists at this
 * position and type) and destroyed when the block entity is removed. Deliberately no
 * {@code onChunkUnloaded} override: the original pipe only sets its {@code isLoaded} flag there
 * and keeps the nodespace node, and the 1.7.10 duct's {@code invalidate} is what destroys it.
 * Changing the type destroys the old node immediately and the next tick builds a new one, exactly
 * like {@code setType} in the original.</p>
 *
 * <p>NONE is a disabled type in the port: a duct without a real fluid creates no node and refuses
 * every connection until it is given a fluid.</p>
 */
public class FluidDuctEntity extends BlockEntity implements IFluidPipe {
    public static final String NBT_TYPE = "type";

    private HbmFluid type = HbmFluids.NONE;
    private HbmFluid lastType = HbmFluids.NONE;
    @Nullable private FluidNode node;

    public FluidDuctEntity(BlockPos pos, BlockState state) {
        this(FluidRegistration.FLUID_DUCT_ENTITY.get(), pos, state);
    }

    protected FluidDuctEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FluidDuctEntity duct) {
        if (level instanceof ServerLevel serverLevel) duct.tick(serverLevel);
    }

    /** {@code TileEntityPipeBaseNT.updateEntity}, server side only. */
    public void tick(ServerLevel level) {
        if (this.type == null || this.type.isNone()) return;

        if (this.node == null || this.node.expired || this.node.fluid != this.type) {
            FluidNode existing = FluidNodespace.getNode(level, this.worldPosition, this.type);
            if (existing == null || existing.expired) {
                existing = this.createNode();
                FluidNodespace.createNode(level, existing);
            }
            this.node = existing;
        }
    }

    /** {@code IFluidPipeMK2.createNode()}: one position, all six standard connections. */
    public FluidNode createNode() {
        return new FluidNode(this.type, this.worldPosition);
    }

    @Override
    public HbmFluid getFluidType() {
        return this.type;
    }

    /** {@code TileEntityPipeBaseNT.setType}: destroys the old node, the next tick recreates it. */
    @Override
    public void setFluidType(HbmFluid type) {
        HbmFluid next = type == null ? HbmFluids.NONE : type;
        HbmFluid previous = this.type;
        this.type = next;
        this.setChanged();

        if (this.level instanceof ServerLevel serverLevel) {
            serverLevel.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
            this.destroyNode(serverLevel, previous);
        }

        this.node = null;
        if (this.level != null && this.level.isClientSide) this.onTypeSynced();
    }

    @Override
    public boolean canConnect(HbmFluid type, Direction side) {
        return side != null && !this.type.isNone() && type == this.type;
    }

    @Nullable
    public FluidNode getNode() {
        return this.node;
    }

    @Override
    public void setRemoved() {
        if (this.level instanceof ServerLevel serverLevel) this.destroyNode(serverLevel, this.type);
        super.setRemoved();
    }

    private void destroyNode(ServerLevel level, HbmFluid fluid) {
        FluidNode current = this.node;
        this.node = null;
        if (current != null) FluidNodespace.destroyNode(level, current);
        else FluidNodespace.destroyNode(level, this.worldPosition, fluid);
    }

    /// NBT AND SYNC ///

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt(NBT_TYPE, this.type.getId());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.type = HbmFluids.fromId(tag.getInt(NBT_TYPE));
        this.onTypeSynced();
    }

    /** {@code getDescriptionPacket}/{@code onDataPacket} of the original: the type is synced. */
    @Override
    public CompoundTag getUpdateTag() {
        return this.saveWithoutMetadata();
    }

    public void onTypeSynced() {
        if (this.level != null && this.level.isClientSide && this.lastType != this.type) {
            this.lastType = this.type;
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
        }
    }
}
