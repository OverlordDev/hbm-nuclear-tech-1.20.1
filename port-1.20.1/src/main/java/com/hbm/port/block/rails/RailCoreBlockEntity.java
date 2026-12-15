package com.hbm.port.block.rails;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Core block entity of the dummyable rails; switches use the original {@code isSwitched} flag. */
public class RailCoreBlockEntity extends BlockEntity {
    public static final String NBT_SWITCHED = "isSwitched";
    public boolean isSwitched = false;

    public RailCoreBlockEntity(BlockPos pos, BlockState state) {
        super(RailsRegistration.RAIL_CORE.get(), pos, state);
    }

    public void toggleSwitch() {
        isSwitched = !isSwitched;
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, 3);
            level.blockEntityChanged(worldPosition);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        isSwitched = tag.getBoolean(NBT_SWITCHED);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean(NBT_SWITCHED, isSwitched);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
