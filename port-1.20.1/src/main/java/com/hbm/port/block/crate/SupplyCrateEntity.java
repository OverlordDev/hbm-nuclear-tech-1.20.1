package com.hbm.port.block.crate;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code TileEntitySupplyCrate}; the item list keeps empty gaps added from a packed item. */
final class SupplyCrateEntity extends BlockEntity {
    public final List<ItemStack> items = new ArrayList<>();

    SupplyCrateEntity(BlockPos pos, BlockState state) {
        super(Crate2Registration.SUPPLY_ENTITY.get(), pos, state);
    }

    /** {@code BlockSupplyCrate.onBlockPlacedBy}: reads {@code amount} entries, missing slots become empty. */
    void unpack(ItemStack stack) {
        items.clear();
        if (stack.hasTag()) {
            CompoundTag tag = stack.getTag();
            int amount = tag.getInt("amount");
            for (int i = 0; i < amount; i++) items.add(ItemStack.of(tag.getCompound("slot" + i)));
        }
        setChanged();
    }

    /** {@code BlockSupplyCrate.removedByPlayer} packing: every non-empty list index keeps its slot number. */
    ItemStack pack() {
        ItemStack drop = new ItemStack(getBlockState().getBlock());
        CompoundTag tag = new CompoundTag();
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if (stack.isEmpty()) continue;
            tag.put("slot" + i, stack.save(new CompoundTag()));
        }
        tag.putInt("amount", items.size());
        if (!tag.isEmpty()) drop.setTag(tag);
        return drop;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag list = new ListTag();
        for (ItemStack stack : items) list.add(stack.isEmpty() ? new CompoundTag() : stack.save(new CompoundTag()));
        tag.put("items", list);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.clear();
        ListTag list = tag.getList("items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) items.add(ItemStack.of(list.getCompound(i)));
    }
}
