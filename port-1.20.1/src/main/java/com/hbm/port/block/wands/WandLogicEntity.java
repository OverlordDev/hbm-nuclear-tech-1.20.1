package com.hbm.port.block.wands;

import com.hbm.port.block.radio.LogicBlock;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;

/** Port of {@code BlockWandLogic.TileEntityWandLogic}. */
public class WandLogicEntity extends BlockEntity {
    private static final Logger LOGGER = LogUtils.getLogger();

    public boolean triggerReplace;
    public int placedRotation;
    public Block disguise;
    public int disguiseMeta = 0;
    public String actionID = "FODDER_WAVE";
    public String conditionID = "PLAYER_CUBE_5";
    public String interactionID;

    WandLogicEntity(BlockPos pos, BlockState state) {
        super(WandsRegistration.WAND_LOGIC_ENTITY.get(), pos, state);
    }

    void serverTick() {
        if (level == null || level.isClientSide) return;
        if (triggerReplace) replace();
        else if (level.getGameTime() % 20 == 0) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    /** Original {@code replace()}: swap this placeholder for the real logic block and copy settings. */
    void replace() {
        if (!(level.getBlockState(worldPosition).getBlock() instanceof WandLogicBlock)) {
            LOGGER.warn("Somehow the block at: {}, {}, {} isn't a logic block but we're doing a TE update as if it is, cancelling!",
                    worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
            return;
        }
        Block target = disguise == null ? WandUtil.hbmBlock("logic_block_invis") : WandUtil.hbmBlock("logic_block");
        BlockState newState = target.defaultBlockState();
        level.setBlock(worldPosition, newState, 3);
        BlockEntity te = level.getBlockEntity(worldPosition);
        if (te == null || te instanceof WandLootEntity) {
            LOGGER.warn("TE for logic block set incorrectly at: {}, {}, {}.", worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
            if (target instanceof EntityBlock entityBlock) {
                te = entityBlock.newBlockEntity(worldPosition, newState);
                if (te != null) level.setBlockEntity(te);
            }
        }
        if (te instanceof LogicBlock.TileEntityLogicBlock logic) {
            logic.actionID = actionID;
            logic.conditionID = conditionID;
            logic.interactionID = interactionID;
            logic.direction = placedRotation >= 0 && placedRotation <= 5 ? Direction.from3DDataValue(placedRotation) : null;
            logic.disguise = disguise;
            logic.disguiseMeta = disguiseMeta;
            logic.setChanged();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("triggerReplace", triggerReplace);
        tag.putString("actionID", actionID);
        tag.putString("conditionID", conditionID);
        if (interactionID != null) tag.putString("interactionID", interactionID);
        tag.putInt("rotation", placedRotation);
        if (disguise != null) {
            tag.putString("disguise", WandUtil.blockId(disguise));
            tag.putInt("disguiseMeta", disguiseMeta);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        triggerReplace = tag.getBoolean("triggerReplace");
        actionID = tag.getString("actionID");
        conditionID = tag.getString("conditionID");
        if (tag.contains("interactionID")) interactionID = tag.getString("interactionID");
        placedRotation = tag.getInt("rotation");
        if (tag.contains("disguise")) {
            disguise = WandUtil.blockById(tag.getString("disguise"), null);
            disguiseMeta = tag.getInt("disguiseMeta");
        }
    }

    /** Original {@code ICopiable.getSettings}. */
    public CompoundTag getSettings() {
        CompoundTag nbt = new CompoundTag();
        nbt.putString("actionID", actionID);
        nbt.putString("conditionID", conditionID);
        if (interactionID != null) nbt.putString("interactionID", interactionID);
        nbt.putInt("rotation", placedRotation);
        if (disguise != null) {
            nbt.putString("disguise", WandUtil.blockId(disguise));
            nbt.putInt("disguiseMeta", disguiseMeta);
        }
        return nbt;
    }

    /** Original {@code ICopiable.pasteSettings}, including its {@code disguiseMeta} rotation read. */
    public void pasteSettings(CompoundTag nbt, int index, Level world, Player player, int x, int y, int z) {
        actionID = nbt.getString("actionID");
        conditionID = nbt.getString("conditionID");
        interactionID = nbt.getString("interactionID");
        placedRotation = nbt.getInt("disguiseMeta");
        if (nbt.contains("disguise")) {
            disguise = WandUtil.blockById(nbt.getString("disguise"), null);
            disguiseMeta = nbt.getInt("disguiseMeta");
        }
        setChanged();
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
