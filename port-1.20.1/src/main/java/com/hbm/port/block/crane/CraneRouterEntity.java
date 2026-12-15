package com.hbm.port.block.crane;

import com.hbm.port.block.conveyor.IConveyorBelt;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.network.TileEntityCraneRouter} (the original 30-slot pattern
 * bank: six sides x five filter slots).
 *
 * <p>The sorting rules are the original {@code CraneRouter.getOutputDir}: disabled and wildcard
 * sides are skipped in the first pass, a whitelist side is valid when any filter matches, a
 * blacklist side when none does, and wildcard sides are only used when the first pass found
 * nothing. The chosen side is a uniform pick among the valid ones, and no valid side means the item
 * is dropped at the router.</p>
 *
 * <p>The original was fed by moving items and packages entering the block and had no item
 * storage: {@link #routeItem} and {@link #routePackage} are {@code CraneRouter.onItemEnter} /
 * {@code onPackageEnter} - sort every stack, spawn a moving item or package on the belt of the
 * chosen side, or drop it (at the router centre for an unsortable stack, toward the side
 * otherwise) when there is no belt. Slot 30 stays as a port-only one-stack ingress buffer
 * (hidden from the GUI) so hoppers can still feed the router; the block entry path does not use
 * it.</p>
 */
public class CraneRouterEntity extends CraneBlockEntity implements MenuProvider {
    public static final int MODE_NONE = 0;
    public static final int MODE_WHITELIST = 1;
    public static final int MODE_BLACKLIST = 2;
    public static final int MODE_WILDCARD = 3;

    public static final int MODE_COUNT = 6;
    public static final int PATTERN_SLOTS = 5;
    public static final int FILTER_SLOTS = MODE_COUNT * PATTERN_SLOTS;
    public static final int BUFFER_SLOT = FILTER_SLOTS;
    public static final int INVENTORY_SIZE = FILTER_SLOTS + 1;
    public static final int DATA_COUNT = MODE_COUNT;

    public final CranePatternMatcher[] patterns = new CranePatternMatcher[MODE_COUNT];
    public int[] modes = new int[MODE_COUNT];

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) { return index >= 0 && index < MODE_COUNT ? modes[index] : 0; }
        @Override public void set(int index, int value) { if (index >= 0 && index < MODE_COUNT) modes[index] = value; }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public CraneRouterEntity(BlockPos pos, BlockState state) {
        super(CraneRegistration.CRANE_ROUTER_ENTITY.get(), pos, state, INVENTORY_SIZE);
        for (int i = 0; i < this.patterns.length; i++) this.patterns[i] = new CranePatternMatcher(PATTERN_SLOTS);
    }

    public ContainerData data() { return this.data; }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.craneRouter"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CraneRouterMenu(id, inventory, this, this.data);
    }

    @Override public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        ItemStack stack = this.items.get(BUFFER_SLOT);
        if (stack.isEmpty()) return;
        routeItem(stack.copy());
        this.items.set(BUFFER_SLOT, ItemStack.EMPTY);
        setChanged();
    }

    /** {@code CraneRouter.onItemEnter}: sort the stack and send it on its route (or drop it). */
    public void routeItem(ItemStack stack) {
        if (this.level == null || stack.isEmpty()) return;
        Direction direction = getOutputDir(stack, this.level.random);
        if (direction == null) {
            CraneTransfer.dropAt(this.level, this.worldPosition, null, stack);
        } else {
            sendOnRoute(stack, direction);
        }
    }

    /** {@code CraneRouter.sendOnRoute}: a moving item on the side's belt, a drop toward it otherwise. */
    private void sendOnRoute(ItemStack stack, Direction direction) {
        IConveyorBelt belt = CraneTransfer.beltAt(this.level, this.worldPosition, direction);
        if (belt != null) {
            CraneTransfer.spawnItemOnBelt(this.level, this.worldPosition, direction, belt, stack);
        } else {
            CraneTransfer.dropTowards(this.level, this.worldPosition, direction, stack);
        }
    }

    /** {@code CraneRouter.getOutputDir}, with the original wildcard fallback and random pick. */
    @Nullable public Direction getOutputDir(ItemStack stack, RandomSource random) {
        List<Direction> valid = new ArrayList<>();
        for (int side = 0; side < MODE_COUNT; side++) {
            int mode = this.modes[side];
            if (mode == MODE_NONE || mode == MODE_WILDCARD) continue;
            boolean matchesFilter = false;
            for (int slot = 0; slot < PATTERN_SLOTS; slot++) {
                ItemStack filter = this.items.get(side * PATTERN_SLOTS + slot);
                if (filter.isEmpty()) continue;
                if (this.patterns[side].isValidForFilter(filter, slot, stack)) { matchesFilter = true; break; }
            }
            if ((mode == MODE_WHITELIST && matchesFilter) || (mode == MODE_BLACKLIST && !matchesFilter)) {
                valid.add(Direction.from3DDataValue(side));
            }
        }
        if (valid.isEmpty()) {
            for (int side = 0; side < MODE_COUNT; side++) {
                if (this.modes[side] == MODE_WILDCARD) valid.add(Direction.from3DDataValue(side));
            }
        }
        if (valid.isEmpty()) return null;
        return valid.get(random.nextInt(valid.size()));
    }

    /** {@code CraneRouter.onPackageEnter}: sort stack by stack, regroup per side, send packages out. */
    public void routePackage(ItemStack[] stacks) {
        if (this.level == null) return;
        List<List<ItemStack>> buckets = new ArrayList<>();
        for (int i = 0; i <= MODE_COUNT; i++) buckets.add(new ArrayList<>());
        for (ItemStack stack : stacks) {
            if (stack == null || stack.isEmpty()) continue;
            Direction direction = getOutputDir(stack, this.level.random);
            buckets.get(direction == null ? MODE_COUNT : direction.get3DDataValue()).add(stack.copy());
        }
        for (int side = 0; side < MODE_COUNT; side++) {
            List<ItemStack> bucket = buckets.get(side);
            if (bucket.isEmpty()) continue;
            Direction direction = Direction.from3DDataValue(side);
            IConveyorBelt belt = CraneTransfer.beltAt(this.level, this.worldPosition, direction);
            if (belt != null) {
                CraneTransfer.spawnPackageOnBelt(this.level, this.worldPosition, direction, belt,
                        bucket.toArray(new ItemStack[0]));
            } else {
                for (ItemStack stack : bucket) CraneTransfer.dropTowards(this.level, this.worldPosition, direction, stack);
            }
        }
        for (ItemStack stack : buckets.get(MODE_COUNT)) CraneTransfer.dropAt(this.level, this.worldPosition, null, stack);
        setChanged();
    }

    /** Package hand-over kept for the contract tests; the block entry path is {@link #routePackage}. */
    public void acceptPackage(List<ItemStack> stacks) {
        routePackage(stacks.toArray(new ItemStack[0]));
    }

    public void nextMode(int index) {
        this.patterns[index / PATTERN_SLOTS].nextMode(this.items.get(index), index % PATTERN_SLOTS);
    }

    public void initPattern(ItemStack stack, int index) {
        this.patterns[index / PATTERN_SLOTS].initPatternSmart(stack, index % PATTERN_SLOTS);
    }

    public void cycleMode(int side) {
        this.modes[side] = (this.modes[side] + 1) % 4;
        setChanged();
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot == BUFFER_SLOT; }

    @Override public int[] getSlotsForFace(Direction side) { return new int[]{BUFFER_SLOT}; }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    /** {@code CraneRouter} does not override {@code breakBlock}: nothing is dropped, not even filters. */
    @Override public void dropOnBreak() { }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < this.patterns.length; i++) this.patterns[i].readFromNBT(tag.getCompound("pattern" + i));
        int[] loaded = tag.getIntArray("modes");
        if (loaded.length == MODE_COUNT) this.modes = loaded;
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < this.patterns.length; i++) {
            CompoundTag compound = new CompoundTag();
            this.patterns[i].writeToNBT(compound);
            tag.put("pattern" + i, compound);
        }
        tag.putIntArray("modes", this.modes);
    }
}
