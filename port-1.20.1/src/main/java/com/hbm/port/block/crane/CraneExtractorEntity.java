package com.hbm.port.block.crane;

import com.hbm.port.block.conveyor.IConveyorBelt;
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
 * Port of {@code com.hbm.tileentity.network.TileEntityCraneExtractor} (20 slots).
 *
 * <p>Slots 0..8 are the nine pattern filters, 9..17 the buffer, 18 the stack upgrade and 19 the
 * ejection-speed upgrade. Every {@code delay} ticks (20, or 10/5/2 with the ejector tiers) while
 * unpowered the crane pulls up to {@code amount} items (1, or 4/16/64 with the stack tiers) from the
 * container on its output face. That is the original's {@code getOutputSide()} switcheroo: with a
 * belt on the input face the pulled stack is sent straight onto the belt as a moving item (with
 * the original enterable hand-off), otherwise it goes into the filtered buffer. If nothing was
 * sent, the first buffered stack is ejected onto that belt; without a belt nothing is ejected.</p>
 *
 * <p>{@code maxEject} keeps the original gate {@code sourceCount < min(amount, maxStackSize)}.
 * The filter list is applied in both directions exactly like
 * {@code matchesFilter}/{@code isItemValidForSlot}: whitelist takes matching items, blacklist takes
 * everything else.</p>
 */
public class CraneExtractorEntity extends CraneBlockEntity implements MenuProvider {
    public static final int FILTER_SLOTS = 9;
    public static final int BUFFER_START = 9;
    public static final int BUFFER_END = 18;
    public static final int SLOT_STACK = 18;
    public static final int SLOT_EJECTOR = 19;
    public static final int INVENTORY_SIZE = 20;
    public static final int DATA_WHITELIST = 0;
    public static final int DATA_MAX_EJECT = 1;
    public static final int DATA_COUNT = 2;
    public static final int DEFAULT_DELAY = 20;

    public boolean isWhitelist;
    public boolean maxEject;
    public final CranePatternMatcher matcher = new CranePatternMatcher(FILTER_SLOTS);

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) { case DATA_WHITELIST -> isWhitelist ? 1 : 0; case DATA_MAX_EJECT -> maxEject ? 1 : 0; default -> 0; };
        }
        @Override public void set(int index, int value) {
            if (index == DATA_WHITELIST) isWhitelist = value != 0;
            if (index == DATA_MAX_EJECT) maxEject = value != 0;
        }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public CraneExtractorEntity(BlockPos pos, BlockState state) {
        super(CraneRegistration.CRANE_EXTRACTOR_ENTITY.get(), pos, state, INVENTORY_SIZE);
    }

    public ContainerData data() { return this.data; }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.craneExtractor"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CraneExtractorMenu(id, inventory, this, this.data);
    }

    @Override public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        int delay = delayTicks();
        if (this.level.getGameTime() % delay != 0 || this.level.hasNeighborSignal(this.worldPosition)) return;
        int amount = amountPerOperation();

        Direction pullSide = getOutputSide();
        Container source = CraneTransfer.containerAt(this.level, this.worldPosition, pullSide);
        if (source != null && pull(source, pullSide, amount)) return;
        ejectBuffered(amount);
    }

    public int delayTicks() {
        int tier = CraneUpgradeItem.tierOf(this.items.get(SLOT_EJECTOR).getItem(), CraneUpgradeItem.Kind.EJECTOR);
        return switch (tier) { case 0 -> 10; case 1 -> 5; case 2 -> 2; default -> DEFAULT_DELAY; };
    }

    public int amountPerOperation() {
        int tier = CraneUpgradeItem.tierOf(this.items.get(SLOT_STACK).getItem(), CraneUpgradeItem.Kind.STACK);
        return switch (tier) { case 0 -> 4; case 1 -> 16; case 2 -> 64; default -> 1; };
    }

    /**
     * The original extraction loop; returns whether anything was sent (the original
     * {@code hasSent}). With a belt on the input face the stack is sent onto it directly,
     * otherwise it is buffered into slots 9..17 and only the buffered part leaves the source.
     */
    public boolean pull(Container source, Direction pullSide, int amount) {
        Direction pushSide = getInputSide();
        IConveyorBelt belt = this.level == null ? null
                : CraneTransfer.beltAt(this.level, this.worldPosition, pushSide);
        int[] access = CraneTransfer.masquerade(source, pullSide.getOpposite());
        for (int index : access) {
            ItemStack stack = source.getItem(index);
            if (stack.isEmpty() || !CraneTransfer.canTake(source, index, stack, pullSide.getOpposite())) continue;
            int maxTarget = Math.min(amount, stack.getMaxStackSize());
            if (this.maxEject && stack.getCount() < maxTarget) continue;
            boolean match = matchesFilter(stack);
            if (this.isWhitelist != match) continue;

            ItemStack moving = stack.copy();
            int toSend = Math.min(amount, stack.getCount());
            moving.setCount(toSend);
            if (belt != null) {
                source.removeItem(index, toSend);
                CraneTransfer.sendItemOnBelt(this.level, this.worldPosition, pushSide, belt, moving);
            } else {
                ItemStack remainder = CraneTransfer.insert(this, null, moving);
                int moved = toSend - remainder.getCount();
                if (moved > 0) source.removeItem(index, moved);
            }
            setChanged();
            return true;
        }
        return false;
    }

    /** The original buffered-stack ejection onto the belt on the input face; false without a belt. */
    public boolean ejectBuffered(int amount) {
        if (this.level == null) return false;
        Direction pushSide = getInputSide();
        IConveyorBelt belt = CraneTransfer.beltAt(this.level, this.worldPosition, pushSide);
        if (belt == null) return false;

        for (int i = BUFFER_START; i < BUFFER_END; i++) {
            ItemStack stack = this.items.get(i);
            if (stack.isEmpty()) continue;
            int maxTarget = Math.min(amount, stack.getMaxStackSize());
            if (this.maxEject && stack.getCount() < maxTarget) continue;
            int toSend = Math.min(amount, stack.getCount());
            ItemStack moving = stack.copy();
            moving.setCount(toSend);
            stack.shrink(toSend);
            if (stack.isEmpty()) this.items.set(i, ItemStack.EMPTY);
            CraneTransfer.sendItemOnBelt(this.level, this.worldPosition, pushSide, belt, moving);
            setChanged();
            return true;
        }
        return false;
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
        if (slot >= BUFFER_START && slot < BUFFER_END) {
            boolean match = matchesFilter(stack);
            return this.isWhitelist == match;
        }
        if (slot == SLOT_STACK) return CraneUpgradeItem.tierOf(stack.getItem(), CraneUpgradeItem.Kind.STACK) >= 0;
        if (slot == SLOT_EJECTOR) return CraneUpgradeItem.tierOf(stack.getItem(), CraneUpgradeItem.Kind.EJECTOR) >= 0;
        return false;
    }

    @Override public int[] getSlotsForFace(Direction side) {
        int[] buffer = new int[BUFFER_END - BUFFER_START];
        for (int i = 0; i < buffer.length; i++) buffer[i] = BUFFER_START + i;
        return buffer;
    }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot >= BUFFER_START && slot < BUFFER_END;
    }

    @Override public void dropOnBreak() { dropRange(BUFFER_START, INVENTORY_SIZE); }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.isWhitelist = tag.getBoolean("isWhitelist");
        this.maxEject = tag.getBoolean("maxEject");
        this.matcher.readFromNBT(tag);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("isWhitelist", this.isWhitelist);
        tag.putBoolean("maxEject", this.maxEject);
        this.matcher.writeToNBT(tag);
    }
}
