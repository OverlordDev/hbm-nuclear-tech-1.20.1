package com.hbm.port.block.ladders;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class LootPile extends BlockEntity {
    public record Entry(ItemStack stack, double x, double y, double z) { }
    private final List<Entry> items = new ArrayList<>();

    LootPile(BlockPos pos, BlockState state) {
        super(LaddersRegistration.PILE.get(), pos, state);
    }

    public List<Entry> items() { return items; }

    public LootPile addItem(ItemStack stack, double x, double y, double z) {
        if (!stack.isEmpty()) {
            items.add(new Entry(stack, x, y, z));
            setChanged();
            if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
        return this;
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.clear();
        for (int i = 0; i < tag.getInt("count"); i++) {
            ItemStack stack = ItemStack.of(tag.getCompound("item" + i));
            if (!stack.isEmpty()) items.add(new Entry(stack, tag.getDouble("x" + i), tag.getDouble("y" + i), tag.getDouble("z" + i)));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("count", items.size());
        for (int i = 0; i < items.size(); i++) {
            Entry entry = items.get(i);
            tag.put("item" + i, entry.stack().save(new CompoundTag()));
            tag.putDouble("x" + i, entry.x());
            tag.putDouble("y" + i, entry.y());
            tag.putDouble("z" + i, entry.z());
        }
    }

    @Override
    public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition.offset(-1, 0, -1), worldPosition.offset(2, 3, 2));
    }
}
