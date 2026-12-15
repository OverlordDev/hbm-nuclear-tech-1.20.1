package com.hbm.port.api.persist;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of {@code com.hbm.tileentity.IPersistentNBT}: the part of a machine's state that
 * survives being broken and re-placed, carried on the dropped block item.
 *
 * <p>The original contract, kept exactly: {@link #NBT_PERSISTENT_KEY} is {@code "persistent"};
 * {@link #writePersistentNBT} receives a fresh empty tag (the would-be stack tag) and every
 * implementor except {@code TileEntityOilDrillBase} stores one sub-compound under that key;
 * {@link #readPersistentNBT} receives the whole stack tag. The oil drills write {@code power}
 * and their {@code t0}/{@code t1} tank keys flat at the root instead, so their dropped items
 * never carry a {@code persistent} sub-compound (see {@link PersistentInfo} for why that also
 * suppresses their tooltip). {@link #getPersistentDrops} mirrors the original default
 * {@code getDrops(Block)}: one block item, tagged only when the written data is non-empty.
 * {@link #restoreData} mirrors the original static helper, including swallowing failures with
 * a stack trace.</p>
 *
 * <p>In 1.20.1 drops come from loot tables, so blocks use {@link #applyToDrops} from their
 * {@code getDrops(BlockState, LootParams.Builder)} override instead of the original
 * {@code Block#getDrops} override, and placement contexts call {@link #restoreData} from
 * {@code setPlacedBy} at the core position (the original called it from
 * {@code BlockDummyable.onBlockPlacedBy} and from the two single-block machines).</p>
 */
public interface IPersistentNBT {

    /** {@code IPersistentNBT.NBT_PERSISTENT_KEY}. */
    String NBT_PERSISTENT_KEY = "persistent";

    /** {@code writeNBT}: write the carried state into the fresh drop tag. */
    void writePersistentNBT(CompoundTag nbt);

    /** {@code readNBT}: read the carried state back from the stack tag. */
    void readPersistentNBT(CompoundTag nbt);

    /** Original default {@code getDrops(Block)}: one block item, tagged when non-empty. */
    default List<ItemStack> getPersistentDrops(Block block) {
        List<ItemStack> list = new ArrayList<>();
        ItemStack stack = new ItemStack(block);
        CompoundTag data = new CompoundTag();
        writePersistentNBT(data);
        if (!data.isEmpty()) stack.setTag(data);
        list.add(stack);
        return list;
    }

    /** Original static {@code getDrops(World, x, y, z, Block)} at the given position. */
    static List<ItemStack> getDrops(Level level, BlockPos pos, Block block) {
        if (level.getBlockEntity(pos) instanceof IPersistentNBT persistent) {
            return persistent.getPersistentDrops(block);
        }
        return new ArrayList<>();
    }

    /** Original static {@code restoreData}: apply the stack tag to the tile at {@code pos}. */
    static void restoreData(Level level, BlockPos pos, ItemStack stack) {
        try {
            if (stack == null || !stack.hasTag()) return;
            if (!(level.getBlockEntity(pos) instanceof IPersistentNBT persistent)) return;
            persistent.readPersistentNBT(stack.getTag());
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * Attaches this block entity's persistent data to the block-item stacks of a loot drop
     * list, leaving the list untouched when the written data is empty. This is the 1.20.1
     * counterpart of overriding {@code Block#getDrops} with {@code IPersistentNBT.getDrops}.
     */
    static List<ItemStack> applyToDrops(List<ItemStack> drops, @Nullable BlockEntity blockEntity, Item item) {
        if (!(blockEntity instanceof IPersistentNBT persistent)) return drops;
        CompoundTag data = new CompoundTag();
        persistent.writePersistentNBT(data);
        if (data.isEmpty()) return drops;
        for (ItemStack stack : drops) {
            if (stack.is(item)) stack.setTag(data.copy());
        }
        return drops;
    }
}
