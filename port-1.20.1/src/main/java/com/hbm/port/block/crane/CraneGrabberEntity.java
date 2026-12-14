package com.hbm.port.block.crane;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.network.TileEntityCraneGrabber} (11 slots: nine filters,
 * stack upgrade 9, ejection-speed upgrade 10).
 *
 * <p>The original grabbed {@code EntityMovingItem}s from the lane on its input face and inserted
 * them into the container (or belt) on its output face, with the cooldown
 * {@code gameTime >= lastGrabbedTick + delay} and the 1/4/16/64 amount table. The port reads the
 * adjacent container on the input face instead of moving-item entities; the cooldown, filter
 * direction, {@code lastGrabbedTick} persistence and amount budget are unchanged.</p>
 */
public class CraneGrabberEntity extends CraneBlockEntity implements MenuProvider {
    public static final int FILTER_SLOTS = 9;
    public static final int SLOT_STACK = 9;
    public static final int SLOT_EJECTOR = 10;
    public static final int INVENTORY_SIZE = 11;
    public static final int DATA_WHITELIST = 0;
    public static final int DATA_COUNT = 1;
    public static final int DEFAULT_DELAY = 20;

    public boolean isWhitelist;
    public final CranePatternMatcher matcher = new CranePatternMatcher(FILTER_SLOTS);
    public long lastGrabbedTick;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) { return index == DATA_WHITELIST ? (isWhitelist ? 1 : 0) : 0; }
        @Override public void set(int index, int value) { if (index == DATA_WHITELIST) isWhitelist = value != 0; }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public CraneGrabberEntity(BlockPos pos, BlockState state) {
        super(CraneRegistration.CRANE_GRABBER_ENTITY.get(), pos, state, INVENTORY_SIZE);
    }

    public ContainerData data() { return this.data; }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.craneGrabber"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CraneGrabberMenu(id, inventory, this, this.data);
    }

    @Override public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        int delay = delayTicks();
        if (this.level.getGameTime() < this.lastGrabbedTick + delay || this.level.hasNeighborSignal(this.worldPosition)) return;
        int amount = amountPerOperation();
        Direction inputSide = getInputSide();
        Direction outputSide = getOutputSide();
        Container source = CraneTransfer.containerAt(this.level, this.worldPosition, inputSide);
        Container target = CraneTransfer.containerAt(this.level, this.worldPosition, outputSide);
        if (source != null && target != null) grab(source, target, inputSide, outputSide, amount);
    }

    public int delayTicks() {
        int tier = CraneUpgradeItem.tierOf(this.items.get(SLOT_EJECTOR).getItem(), CraneUpgradeItem.Kind.EJECTOR);
        return switch (tier) { case 0 -> 10; case 1 -> 5; case 2 -> 2; default -> DEFAULT_DELAY; };
    }

    public int amountPerOperation() {
        int tier = CraneUpgradeItem.tierOf(this.items.get(SLOT_STACK).getItem(), CraneUpgradeItem.Kind.STACK);
        return switch (tier) { case 0 -> 4; case 1 -> 16; case 2 -> 64; default -> 1; };
    }

    /** The original grab loop, reading the input container instead of the moving-item lane. */
    public int grab(Container source, Container target, Direction inputSide, Direction outputSide, int amount) {
        int sent = 0;
        int[] access = CraneTransfer.masquerade(source, inputSide.getOpposite());
        for (int index : access) {
            ItemStack stack = source.getItem(index);
            if (stack.isEmpty() || !CraneTransfer.canTake(source, index, stack, inputSide.getOpposite())) continue;
            boolean match = matchesFilter(stack);
            if (this.isWhitelist != match) continue;

            this.lastGrabbedTick = this.level == null ? this.lastGrabbedTick : this.level.getGameTime();
            ItemStack moving = stack.copy();
            int toAdd = Math.min(stack.getCount(), amount);
            moving.setCount(toAdd);
            ItemStack remainder = CraneTransfer.insert(target, outputSide.getOpposite(), moving);
            int added = toAdd - remainder.getCount();
            if (added > 0) source.removeItem(index, added);
            amount -= added;
            sent += added;
            setChanged();
            if (amount <= 0) break;
        }
        return sent;
    }

    public boolean matchesFilter(ItemStack stack) {
        for (int i = 0; i < FILTER_SLOTS; i++) {
            ItemStack filter = this.items.get(i);
            if (!filter.isEmpty() && this.matcher.isValidForFilter(filter, i, stack)) return true;
        }
        return false;
    }

    public void nextMode(int index) { this.matcher.nextMode(this.items.get(index), index); }
    public void initPattern(int index) { this.matcher.initPatternStandard(this.items.get(index), index); }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_STACK) return CraneUpgradeItem.tierOf(stack.getItem(), CraneUpgradeItem.Kind.STACK) >= 0;
        if (slot == SLOT_EJECTOR) return CraneUpgradeItem.tierOf(stack.getItem(), CraneUpgradeItem.Kind.EJECTOR) >= 0;
        return false;
    }

    /** {@code TileEntityCraneGrabber} keeps the {@code TileEntityMachineBase} default: no hopper access. */
    @Override public int[] getSlotsForFace(Direction side) { return new int[0]; }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    @Override public void dropOnBreak() { dropRange(FILTER_SLOTS, INVENTORY_SIZE); }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.isWhitelist = tag.getBoolean("isWhitelist");
        this.matcher.readFromNBT(tag);
        this.lastGrabbedTick = tag.getLong("lastGrabbedTick");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("isWhitelist", this.isWhitelist);
        this.matcher.writeToNBT(tag);
        tag.putLong("lastGrabbedTick", this.lastGrabbedTick);
    }
}
