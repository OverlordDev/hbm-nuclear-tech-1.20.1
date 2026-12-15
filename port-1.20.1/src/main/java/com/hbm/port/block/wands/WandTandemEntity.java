package com.hbm.port.block.wands;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code BlockWandTandem.TileEntityWandTandem}. */
public class WandTandemEntity extends BlockEntity {
    public static boolean copyMode = false;

    public String pool = "default";
    public String target = "default";
    public Block replaceBlock = Blocks.AIR;
    public int replaceMeta = 0;
    public boolean isRollable = true;
    public boolean isArmed = false;
    /** Original {@code SpawnCondition structure}; only its registry name is kept because the port has no jigsaw registry. */
    public String structureName = "";

    WandTandemEntity(BlockPos pos, BlockState state) {
        super(WandsRegistration.WAND_TANDEM_ENTITY.get(), pos, state);
    }

    void serverTick() {
        if (level == null || level.isClientSide) return;
        tryGenerate();
        if (level.getGameTime() % 20 == 0) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    /**
     * Original tried to pick a piece from the armed jigsaw pool and offset its connection to this
     * block's facing. The port has no NBTStructure/JigsawPool system, so an armed tandem never has
     * a structure entry to generate from and returns here, exactly like the original's
     * {@code this.structure == null} guard.
     */
    private void tryGenerate() {
        if (!isArmed || target == null || target.isEmpty() || pool == null || pool.isEmpty() || structureName == null || structureName.isEmpty()) return;
    }

    /** Original {@code writeToNBT}; {@code copyMode} omits block-entity fields and armed structure data. */
    public void writeToNbt(CompoundTag tag, boolean copy) {
        if (!copy) {
            tag.putInt("direction", getBlockState().hasProperty(WandTandemBlock.FACING)
                    ? getBlockState().getValue(WandTandemBlock.FACING).get3DDataValue() : 0);
            if (isArmed) {
                tag.putBoolean("isArmed", true);
                tag.putString("structure", structureName);
            }
        }
        tag.putString("pool", pool);
        tag.putString("target", target);
        tag.putString("block", BuiltInRegistries.BLOCK.getKey(replaceBlock).toString());
        tag.putInt("meta", replaceMeta);
        tag.putBoolean("roll", isRollable);
    }

    /** Original {@code readFromNBT}. */
    public void readFromNbt(CompoundTag tag, boolean copy) {
        if (!copy) {
            isArmed = tag.getBoolean("isArmed");
            structureName = tag.getString("structure");
        }
        pool = tag.getString("pool");
        target = tag.getString("target");
        replaceBlock = WandUtil.blockById(tag.getString("block"), Blocks.AIR);
        if (replaceBlock == null) replaceBlock = Blocks.AIR;
        replaceMeta = tag.getInt("meta");
        isRollable = tag.getBoolean("roll");
    }

    /** Original {@code receiveControl}. */
    public void receiveControl(CompoundTag tag) {
        readFromNbt(tag, false);
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        writeToNbt(tag, false);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        readFromNbt(tag, false);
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
