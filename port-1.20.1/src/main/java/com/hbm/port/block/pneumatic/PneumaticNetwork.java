package com.hbm.port.block.pneumatic;

import com.hbm.port.block.fluidvalves.PneumoPipeAnchorEntity;
import com.hbm.port.block.pneumatic.PneumaticRegistration.Kind;
import com.hbm.port.machine.ammopress.AutocrafterEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

/** A loaded component, scoped to a single machine operation. Never retains unloaded inventories. */
final class PneumaticNetwork {
    record Key(Item item, CompoundTag tag) {
        Key(ItemStack stack) { this(stack.getItem(), stack.getTag()); }
        ItemStack stack() {
            ItemStack result = new ItemStack(item);
            if (tag != null) result.setTag(tag.copy());
            return result;
        }
    }
    private final PneumaticEntity origin;
    private final List<PneumaticEntity> stores = new ArrayList<>();
    private final Map<BlockPos, PneumaticEntity> receivers = new LinkedHashMap<>();

    PneumaticNetwork(PneumaticEntity origin) {
        this.origin = origin;
        Level level = origin.getLevel();
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockEntity> queue = new ArrayDeque<>();
        queue.add(origin);
        while (!queue.isEmpty()) {
            BlockEntity current = queue.remove();
            BlockPos pos = current.getBlockPos();
            if (!visited.add(pos) || current.isRemoved()) continue;
            if (current instanceof PneumaticEntity be) {
                if (be.kind.storage() && be.air.getFill() > 0 && pos.distSqr(origin.getBlockPos()) <= be.range() * be.range()) stores.add(be);
                if (be.kind.tube() && be.output != null && inventory(be, be.output) != null) receivers.put(pos.relative(be.output), be);
            } else if (current instanceof PneumoPipeAnchorEntity anchor) {
                for (BlockPos link : anchor.getConnected()) {
                    if (level.hasChunkAt(link) && level.getBlockEntity(link) instanceof PneumoPipeAnchorEntity peer) queue.add(peer);
                }
            }
            for (Direction dir : Direction.values()) {
                if (current instanceof PneumoPipeAnchorEntity anchor && !anchor.canConnectPneumatic(dir)) continue;
                BlockPos next = pos.relative(dir);
                if (visited.contains(next) || !level.hasChunkAt(next)) continue;
                BlockEntity adjacent = level.getBlockEntity(next);
                if (adjacent instanceof PneumaticEntity || adjacent instanceof PneumoPipeAnchorEntity a && a.canConnectPneumatic(dir.getOpposite())) queue.add(adjacent);
            }
        }
    }

    Map<Key, Long> listing() {
        Map<Key, Long> totals = new LinkedHashMap<>();
        for (PneumaticEntity store : stores) for (int i = 0; i < store.kind.slots; i++) {
            ItemStack stack = store.items.getItem(i);
            int count = store.kind == Kind.MONO ? store.amounts[i] : stack.getCount();
            if (!stack.isEmpty() && count > 0) totals.merge(new Key(stack), (long) count, Long::sum);
        }
        return totals;
    }
    long count(ItemStack key) {
        long count = 0;
        for (PneumaticEntity store : stores) for (int i = 0; i < store.kind.slots; i++) {
            ItemStack stack = store.items.getItem(i);
            if (ItemStack.isSameItemSameTags(stack, key)) count += store.kind == Kind.MONO ? store.amounts[i] : stack.getCount();
        }
        return count;
    }
    int deposit(ItemStack stack, int amount) { return move(stack, amount, true); }
    int withdraw(ItemStack stack, int amount) { return move(stack, amount, false); }

    private int move(ItemStack key, int amount, boolean insert) {
        if (key.isEmpty() || amount <= 0) return 0;
        int left = amount;
        // Match existing types first. Only clutter may assign an empty slot a new type.
        for (int pass = 0; pass < (insert ? 2 : 1); pass++) for (PneumaticEntity store : stores) {
            boolean bulk = store.kind == Kind.MONO;
            if (pass == 1 && bulk) continue;
            for (int i = 0; i < store.kind.slots; i++) {
                ItemStack old = store.items.getItem(i);
                if (pass == 0 ? !ItemStack.isSameItemSameTags(key, old) : !old.isEmpty()) continue;
                int size = bulk ? store.amounts[i] : old.getCount();
                int limit = bulk ? PneumaticEntity.CAPACITY : Math.min(64, key.getMaxStackSize());
                int moved = Math.min(left, insert ? limit - size : size);
                if (moved <= 0) continue;
                int after = size + (insert ? moved : -moved);
                if (bulk) store.amounts[i] = after;
                else store.items.setItem(i, key.copyWithCount(after));
                store.setChanged();
                left -= moved;
                if (left == 0) return amount;
            }
        }
        return amount - left;
    }

    static int identifier(BlockPos pos) { return (pos.getY() + pos.getZ() * 27644437) * 27644437 + pos.getX(); }
    static IItemHandler inventory(PneumaticEntity tube, Direction dir) {
        BlockPos pos = tube.getBlockPos().relative(dir);
        if (!tube.getLevel().hasChunkAt(pos)) return null;
        BlockEntity be = tube.getLevel().getBlockEntity(pos);
        return be == null || be.isRemoved() ? null : be.getCapability(ForgeCapabilities.ITEM_HANDLER, dir.getOpposite()).resolve().orElse(null);
    }

    private static ItemStack insert(IItemHandler dest, ItemStack stack, boolean simulate, boolean autocrafter) {
        if (!autocrafter) return ItemHandlerHelper.insertItemStacked(dest, stack, simulate);
        ItemStack left = stack.copy();
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < dest.getSlots() && !left.isEmpty(); i++) {
            if (dest.getStackInSlot(i).isEmpty() != (pass == 1)) continue;
            if (dest.insertItem(i, stack.copyWithCount(1), simulate).isEmpty()) left.shrink(1);
        }
        return left;
    }

    boolean send(IItemHandler source) {
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < source.getSlots(); i++) slots.add(i);
        if (origin.sendOrder == 1) Collections.reverse(slots);
        if (origin.sendOrder == 2) Collections.shuffle(slots);
        List<BlockPos> targets = new ArrayList<>(receivers.keySet());
        if (origin.receiveOrder == 1) Collections.shuffle(targets);
        else targets.sort(Comparator.comparingDouble((BlockPos p) -> p.distSqr(origin.getBlockPos())).thenComparingInt(PneumaticNetwork::identifier));
        BlockPos from = origin.getBlockPos().relative(origin.input);
        for (int attempt = 0; attempt < Math.min(5, targets.size()); attempt++) {
            BlockPos to = targets.get(Math.floorMod(attempt + (origin.receiveOrder == 0 ? origin.counter : 0), targets.size()));
            if (to.equals(from) || from.distSqr(to) > origin.range() * origin.range()) continue;
            PneumaticEntity endpoint = receivers.get(to);
            IItemHandler dest = inventory(endpoint, endpoint.output);
            if (dest == null || dest == source) continue;
            boolean autocrafter = origin.getLevel().getBlockEntity(to) instanceof AutocrafterEntity;
            int budget = 64;
            for (int slot : slots) {
                ItemStack stack = source.extractItem(slot, budget, true);
                if (stack.isEmpty() || !origin.allows(stack) || !endpoint.allows(stack)) continue;
                int mass = Math.max(1, 64 / stack.getMaxStackSize());
                int count = Math.min(stack.getCount(), budget / mass);
                if (count == 0) continue;
                count -= insert(dest, stack.copyWithCount(count), true, autocrafter).getCount();
                if (count <= 0) continue;
                ItemStack extracted = source.extractItem(slot, count, false);
                int taken = extracted.getCount();
                ItemStack rest = insert(dest, extracted, false, autocrafter);
                budget -= (taken - rest.getCount()) * mass;
                if (!rest.isEmpty()) {
                    ItemStack spill = source.insertItem(slot, rest, false);
                    if (!spill.isEmpty()) Containers.dropItemStack(origin.getLevel(), from.getX(), from.getY(), from.getZ(), spill);
                }
                if (budget <= 0) break;
            }
            if (budget < 64) return true;
        }
        return false;
    }
}
