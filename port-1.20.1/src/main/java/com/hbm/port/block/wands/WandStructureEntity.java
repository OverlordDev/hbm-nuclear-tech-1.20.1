package com.hbm.port.block.wands;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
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
