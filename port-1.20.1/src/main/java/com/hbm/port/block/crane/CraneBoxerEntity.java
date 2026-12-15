package com.hbm.port.block.crane;

import com.hbm.port.block.conveyor.IConveyorBelt;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.network.TileEntityCraneBoxer} (21 slots, four modes).
 *
 * <p>{@code MODE_4/8/16} pack exactly 4/8/16 <em>full</em> stacks every other game tick once that
 * many full stacks exist; {@code MODE_REDSTONE} packs every non-empty slot on the rising edge of a
 * redstone signal. The original fills the box array from the end, so the package order is the
 * reverse slot order, and it only packs when a belt is present on the output face, spawning an
 * {@code EntityMovingPackage} snapped onto that belt. Incoming items and packages enter through
 * the block ({@link #enterItemStack} / {@link #acceptPackage}).</p>
 */
public class CraneBoxerEntity extends CraneBlockEntity implements MenuProvider {
    public static final byte MODE_4 = 0;
    public static final byte MODE_8 = 1;
    public static final byte MODE_16 = 2;
    public static final byte MODE_REDSTONE = 3;
    public static final int INVENTORY_SIZE = 21;
    public static final int DATA_MODE = 0;
    public static final int DATA_COUNT = 1;

    public byte mode;
    public boolean lastRedstone;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) { return index == DATA_MODE ? mode : 0; }
        @Override public void set(int index, int value) { if (index == DATA_MODE) mode = (byte) value; }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public CraneBoxerEntity(BlockPos pos, BlockState state) {
        super(CraneRegistration.CRANE_BOXER_ENTITY.get(), pos, state, INVENTORY_SIZE);
    }

    public ContainerData data() { return this.data; }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.craneBoxer"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CraneBoxerMenu(id, inventory, this, this.data);
    }

    @Override public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        boolean redstone = this.level.hasNeighborSignal(this.worldPosition);

        if (this.mode == MODE_REDSTONE && redstone && !this.lastRedstone) {
            Direction outputSide = getOutputSide();
            int pack = 0;
            for (ItemStack stack : this.items) if (!stack.isEmpty()) pack++;
            if (pack > 0 && CraneTransfer.beltAt(this.level, this.worldPosition, outputSide) != null) {
                ItemStack[] box = new ItemStack[pack];
                for (int i = 0; i < this.items.size() && pack > 0; i++) {
                    if (!this.items.get(i).isEmpty()) {
                        pack--;
                        box[pack] = this.items.get(i).copy();
                        this.items.set(i, ItemStack.EMPTY);
                    }
                }
                deliver(outputSide, box);
            }
        }
        if (this.lastRedstone != redstone) setChanged();
        this.lastRedstone = redstone;

        if (this.mode != MODE_REDSTONE && this.level.getGameTime() % 2 == 0) packFullStacks();
    }

    /** The {@code MODE_4/8/16} branch: exactly 4/8/16 full stacks, reversed into the package. */
    public boolean packFullStacks() {
        if (this.level == null) return false;
        int required = switch (this.mode) { case MODE_4 -> 4; case MODE_8 -> 8; case MODE_16 -> 16; default -> 1; };
        int fullStacks = 0;
        for (ItemStack stack : this.items) {
            if (!stack.isEmpty() && stack.getCount() == stack.getMaxStackSize()) fullStacks++;
        }
        Direction outputSide = getOutputSide();
        if (fullStacks < required || CraneTransfer.beltAt(this.level, this.worldPosition, outputSide) == null) return false;

        ItemStack[] box = new ItemStack[required];
        for (int i = 0; i < this.items.size() && required > 0; i++) {
            ItemStack stack = this.items.get(i);
            if (!stack.isEmpty() && stack.getCount() == stack.getMaxStackSize()) {
                required--;
                box[required] = stack.copy();
                this.items.set(i, ItemStack.EMPTY);
            }
        }
        deliver(outputSide, box);
        return true;
    }

    private void deliver(Direction outputSide, ItemStack[] box) {
        IConveyorBelt belt = CraneTransfer.beltAt(this.level, this.worldPosition, outputSide);
        if (belt != null) CraneTransfer.spawnPackageOnBelt(this.level, this.worldPosition, outputSide, belt, box);
        setChanged();
    }

    /** {@code CraneBoxer.onItemEnter}: insert the stack into the 21 slots, drop the rest. */
    public void enterItemStack(ItemStack stack) {
        acceptPackage(List.of(stack));
    }

    /** {@code CraneBoxer.onPackageEnter}: insert every stack into the 21 slots, drop the rest. */
    public void acceptPackage(List<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            ItemStack remainder = CraneTransfer.insert(this, null, stack.copy());
            if (this.level != null) CraneTransfer.dropAt(this.level, this.worldPosition, null, remainder);
        }
        setChanged();
    }

    public void cycleMode() { this.mode = (byte) ((this.mode + 1) % 4); setChanged(); }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot >= 0 && slot < INVENTORY_SIZE; }

    @Override public int[] getSlotsForFace(Direction side) {
        int[] all = new int[INVENTORY_SIZE];
        for (int i = 0; i < all.length; i++) all[i] = i;
        return all;
    }

    /** {@code TileEntityCraneBoxer} leaves {@code canExtractItem} at the base default (false). */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.mode = tag.getByte("mode");
        this.lastRedstone = tag.getBoolean("lastRedstone");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putByte("mode", this.mode);
        tag.putBoolean("lastRedstone", this.lastRedstone);
    }
}
