package com.hbm.port.block.wands;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code BlockWandStructure.TileEntityWandStructure}. */
public class WandStructureEntity extends BlockEntity {
    public static final int MAX_SAVE_VOLUME = 8 * 1024 * 1024;

    public String name = "";
    public int sizeX = 1;
    public int sizeY = 1;
    public int sizeZ = 1;
    public final Set<WandUtil.BlockMeta> blacklist = new HashSet<>();

    WandStructureEntity(BlockPos pos, BlockState state) {
        super(WandsRegistration.WAND_STRUCTURE_ENTITY.get(), pos, state);
    }

    /** Original {@code receiveControl}: apply name/sizes, then run the requested save or load. */
    public void receiveControl(CompoundTag tag, Player player) {
        this.name = tag.getString("name");
        if (tag.contains("sizeX")) this.sizeX = tag.getInt("sizeX");
        if (tag.contains("sizeY")) this.sizeY = tag.getInt("sizeY");
        if (tag.contains("sizeZ")) this.sizeZ = tag.getInt("sizeZ");
        setChanged();
        if (this.level != null) this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        if (tag.getBoolean("save")) saveStructure(player);
        if (tag.getBoolean("load")) loadStructure(player);
    }

    /**
     * Original {@code saveStructure} validation (name, dimensions, {@code MAX_SAVE_VOLUME}); the
     * 1.7.10 client-directory {@code NBTStructure} file write itself is not ported, so a valid
     * request is answered with the unsupported notice instead of a file.
     */
    public void saveStructure(Player player) {
        if (this.name.isEmpty()) {
            message(player, "Could not save: invalid name");
            return;
        }
        if (this.sizeX <= 0 || this.sizeY <= 0 || this.sizeZ <= 0) {
            message(player, "Could not save: invalid dimensions");
            return;
        }
        if ((long) this.sizeX * this.sizeY > MAX_SAVE_VOLUME / this.sizeZ) {
            message(player, "Could not save: selection exceeds " + MAX_SAVE_VOLUME + " blocks");
            return;
        }
        unsupported(player);
    }

    /** Original {@code loadStructure} validation; see {@link #saveStructure(Player)}. */
    public void loadStructure(Player player) {
        if (this.name.isEmpty()) {
            message(player, "Could not load: no filename specified");
            return;
        }
        unsupported(player);
    }

    private static void message(Player player, String text) {
        player.displayClientMessage(Component.literal(text).withStyle(ChatFormatting.RED), false);
    }

    private static void unsupported(Player player) {
        player.displayClientMessage(Component.translatable("gui.hbm.clientgui1.wand_structure.unsupported"), false);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("name", name);
        tag.putInt("sizeX", sizeX);
        tag.putInt("sizeY", sizeY);
        tag.putInt("sizeZ", sizeZ);
        int[] blocks = new int[blacklist.size()];
        int[] metas = new int[blacklist.size()];
        int i = 0;
        for (WandUtil.BlockMeta bm : blacklist) {
            blocks[i] = BuiltInRegistries.BLOCK.getId(bm.block());
            metas[i] = bm.meta();
            i++;
        }
        tag.putIntArray("blocks", blocks);
        tag.putIntArray("metas", metas);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        name = tag.getString("name");
        sizeX = tag.getInt("sizeX");
        sizeY = tag.getInt("sizeY");
        sizeZ = tag.getInt("sizeZ");
        int[] blocks = tag.getIntArray("blocks");
        int[] metas = tag.getIntArray("metas");
        blacklist.clear();
        for (int i = 0; i < blocks.length && i < metas.length; i++) {
            blacklist.add(new WandUtil.BlockMeta(BuiltInRegistries.BLOCK.byId(blocks[i]), metas[i]));
        }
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
