package com.hbm.port.block.wands;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code BlockWandJigsaw.TileEntityWandJigsaw}. */
public class WandJigsawEntity extends BlockEntity {
    public int selectionPriority = 0;
    public int placementPriority = 0;
    public String pool = "default";
    public String name = "default";
    public String target = "default";
    public net.minecraft.world.level.block.Block replaceBlock = Blocks.AIR;
    public int replaceMeta = 0;
    public boolean isRollable = true;

    WandJigsawEntity(BlockPos pos, BlockState state) {
        super(WandsRegistration.WAND_JIGSAW_ENTITY.get(), pos, state);
    }

    void serverTick() {
        if (level != null && !level.isClientSide && level.getGameTime() % 20 == 0) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** Original {@code receiveControl}: read the full config NBT from the client editor. */
    public void receiveControl(CompoundTag tag) {
        readConfig(tag);
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("direction", getBlockState().hasProperty(WandJigsawBlock.FACING)
                ? getBlockState().getValue(WandJigsawBlock.FACING).get3DDataValue() : 0);
        tag.putInt("selection", selectionPriority);
        tag.putInt("placement", placementPriority);
        tag.putString("pool", pool);
        tag.putString("name", name);
        tag.putString("target", target);
        tag.putString("block", BuiltInRegistries.BLOCK.getKey(replaceBlock).toString());
        tag.putInt("meta", replaceMeta);
        tag.putBoolean("roll", isRollable);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        readConfig(tag);
    }

    void readConfig(CompoundTag tag) {
        selectionPriority = tag.getInt("selection");
        placementPriority = tag.getInt("placement");
        pool = tag.getString("pool");
        name = tag.getString("name");
        target = tag.getString("target");
        replaceBlock = WandUtil.blockById(tag.getString("block"), Blocks.AIR);
        if (replaceBlock == null) replaceBlock = Blocks.AIR;
        replaceMeta = tag.getInt("meta");
        isRollable = tag.getBoolean("roll");
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
