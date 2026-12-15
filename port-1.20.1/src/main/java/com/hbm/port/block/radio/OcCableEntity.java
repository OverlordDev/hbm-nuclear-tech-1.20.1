package com.hbm.port.block.radio;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code BlockOpenComputersCablePaintable.TileEntityOpenComputersCablePaintable}. */
public class OcCableEntity extends BlockEntity {
    Block block;
    int meta;
    private Block lastBlock;
    private int lastMeta;
    private OCColors color = OCColors.LIGHTGRAY;

    public enum OCColors {
        BLACK(0x444444, "dyeBlack"), RED(0xB3312C, "dyeRed"), GREEN(0x339911, "dyeGreen"), BROWN(0x51301A, "dyeBrown"),
        BLUE(0x6666FF, "dyeBlue"), PURPLE(0x7B2FBE, "dyePurple"), CYAN(0x66FFFF, "dyeCyan"), LIGHTGRAY(0xABABAB, "dyeLightGray"),
        GRAY(0x666666, "dyeGray"), PINK(0xD88198, "dyePink"), LIME(0x66FF66, "dyeLime"), YELLOW(0xFFFF66, "dyeYellow"),
        LIGHTBLUE(0xAAAAFF, "dyeLightBlue"), MAGENTA(0xC354CD, "dyeMagenta"), ORANGE(0xEB8844, "dyeOrange"),
        WHITE(0xF0F0F0, "dyeWhite"), NONE(0x0, "");

        public final int color;
        public final String dictName;

        OCColors(int color, String dictName) {
            this.color = color;
            this.dictName = dictName;
        }

        public int getColor() { return color; }

        public static OCColors fromInt(int value) {
            for (OCColors entry : values()) if (value == entry.color) return entry;
            return NONE;
        }
    }

    OcCableEntity(BlockPos pos, BlockState state) {
        super(RadioRegistration.OC_CABLE_ENTITY.get(), pos, state);
    }

    void sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public int getColor() { return color.getColor(); }

    public void setColor(int newColor) {
        color = OCColors.fromInt(newColor);
        sync();
    }

    public CompoundTag getSettings() {
        CompoundTag tag = new CompoundTag();
        if (block != null) {
            tag.putInt("paintblock", BuiltInRegistries.BLOCK.getId(block));
            tag.putInt("paintmeta", meta);
        }
        return tag;
    }

    public void pasteSettings(CompoundTag tag, int index, Level world, Player player, int x, int y, int z) {
        if (tag.contains("paintblock")) {
            block = BuiltInRegistries.BLOCK.byId(tag.getInt("paintblock"));
            meta = tag.getInt("paintmeta");
            color = OCColors.fromInt(tag.getInt("dyeColor"));
            sync();
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (block != null) tag.putInt("block", BuiltInRegistries.BLOCK.getId(block));
        tag.putInt("meta", meta);
        tag.putInt("dyeColor", color.getColor());
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        int id = tag.getInt("block");
        Block loaded = id == 0 ? null : BuiltInRegistries.BLOCK.byId(id);
        block = loaded == Blocks.AIR ? null : loaded;
        meta = tag.getInt("meta");
        color = OCColors.fromInt(tag.getInt("dyeColor"));
    }

    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
