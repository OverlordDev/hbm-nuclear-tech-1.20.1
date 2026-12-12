package com.hbm.port.machine.rbmk;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.rbmk.TileEntityRBMKAutoloader}: 9 input and 9 output
 * slots, a piston travelling at 0.005 per tick, 40 ticks of end delay, a 20-tick start scan and the
 * original 5..95 percent enrichment cycle. A cycle takes about 200 ticks of travel.
 *
 * <p>The original looks for an {@code RBMKBase} directly below and resolves its core; stage 2b has
 * no dummy shell, so the block below is the rod column itself. If there is no rod column below,
 * the four horizontal neighbours are tried as the single-block-layout adaptation. The transfer
 * itself goes through {@link IRbmkLoadable}, like the original autoloader's direct slot access did
 * for {@code TileEntityRBMKRod}.</p>
 *
 * <p>The client piston interpolation, the looped sound and the particle effects of the original
 * are not ported; only the server piston state is kept.</p>
 */
public class RbmkAutoloaderEntity extends BlockEntity implements WorldlyContainer, MenuProvider, ContainerData {
    public static final int SLOT_COUNT = 18;
    public static final double SPEED = 0.005D;
    public static final int DELAY = 40;
    public static final int DEFAULT_CYCLE = 50;
    public static final int DATA_COUNT = 1;

    private static final Direction[] HORIZONTALS = { Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST };

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    public double piston;
    public boolean isRetracting = true;
    public int delay;
    public int cycle = DEFAULT_CYCLE;

    public RbmkAutoloaderEntity(BlockPos pos, BlockState state) {
        super(RbmkAuxRegistration.RBMK_AUTOLOADER_ENTITY.get(), pos, state);
    }

    /** Called by the block ticker with the level game time, which keeps the 20-tick scan phase. */
    public void tickLoader(long gameTime) {
        if (this.level == null || this.level.isClientSide) return;
        if (this.delay > 0) this.delay--;

        if (this.delay <= 0 && this.isRetracting && this.piston > 0D) {
            this.piston -= SPEED;
            if (this.piston <= 0D) {
                this.piston = 0D;
                this.delay = DELAY;
            }
        }

        if (this.isRetracting && gameTime % 20L == 0L && this.hasFuel() && this.hasSpace()) {
            RbmkRodEntity rod = this.targetRod();
            if (rod != null && rod.coldEnoughForAutoloader()) {
                ItemStack current = rod.provideNext();
                if (!rod.canUnload() || (current.getItem() instanceof RbmkFuelRodItem
                        && RbmkFuelRodItem.getEnrichment(current) * 100D < this.cycle)) {
                    this.isRetracting = false;
                }
            }
        }

        if (this.delay <= 0 && !this.isRetracting && this.piston < 1D) {
            this.piston += SPEED;
            if (this.piston >= 1D) {
                this.piston = 1D;
                this.delay = DELAY;
            }
        }

        if (!this.isRetracting && this.piston >= 1D) {
            this.piston = 1D;
            RbmkRodEntity rod = this.targetRod();
            if (rod != null) {
                if (rod.canUnload() && this.hasSpace()) {
                    ItemStack old = rod.provideNext().copy();
                    for (int i = 9; i < 18; i++) {
                        if (this.items.get(i).isEmpty()) {
                            this.items.set(i, old);
                            rod.unload();
                            break;
                        }
                    }
                }
                if (!rod.canUnload()) {
                    for (int i = 0; i < 9; i++) {
                        ItemStack stack = this.items.get(i);
                        if (stack.getItem() instanceof RbmkFuelRodItem && RbmkFuelRodItem.getEnrichment(stack) * 100D >= this.cycle
                                && rod.canLoad(stack)) {
                            rod.load(stack.copy());
                            this.items.set(i, ItemStack.EMPTY);
                            break;
                        }
                    }
                }
                this.isRetracting = true;
                this.delay = DELAY;
                this.setChanged();
            }
        }
    }

    @Nullable
    protected RbmkRodEntity targetRod() {
        if (this.level == null) return null;
        if (this.level.getBlockEntity(this.worldPosition.below()) instanceof RbmkRodEntity rod) return rod;
        for (Direction direction : HORIZONTALS) {
            if (this.level.getBlockEntity(this.worldPosition.relative(direction)) instanceof RbmkRodEntity rod) return rod;
        }
        return null;
    }

    public boolean hasFuel() {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = this.items.get(i);
            if (stack.getItem() instanceof RbmkFuelRodItem && RbmkFuelRodItem.getEnrichment(stack) * 100D >= this.cycle) return true;
        }
        return false;
    }

    public boolean hasSpace() {
        for (int i = 9; i < 18; i++) if (this.items.get(i).isEmpty()) return true;
        return false;
    }

    public void adjustCycle(int delta) {
        this.cycle = Mth.clamp(this.cycle + delta, 5, 95);
        this.setChanged();
    }

    @Override public int getContainerSize() { return SLOT_COUNT; }
    @Override public boolean isEmpty() { return this.items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return this.items.get(slot); }
    @Override public int getMaxStackSize() { return 64; }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack result = ContainerHelper.removeItem(this.items, slot, amount);
        if (!result.isEmpty()) this.setChanged();
        return result;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(this.items, slot); }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) stack.setCount(this.getMaxStackSize());
        this.setChanged();
    }

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.items.clear(); }

    /** {@code TileEntityRBMKAutoloader.isItemValidForSlot}. */
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return slot < 9 && stack.getItem() instanceof RbmkFuelRodItem
                && RbmkFuelRodItem.getEnrichment(stack) * 100D >= this.cycle;
    }

    /** {@code TileEntityRBMKAutoloader.canExtractItem}. */
    public boolean canExtractItem(int slot, ItemStack stack) { return slot >= 9; }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return this.piston <= 0D && this.isItemValidForSlot(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return this.piston <= 0D && this.canExtractItem(slot, stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        if (this.piston > 0D) return new int[0];
        int[] slots = new int[SLOT_COUNT];
        for (int i = 0; i < slots.length; i++) slots[i] = i;
        return slots;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putDouble("piston", this.piston);
        tag.putBoolean("ret", this.isRetracting);
        tag.putInt("delay", this.delay);
        tag.putInt("cycle", this.cycle);
        ContainerHelper.saveAllItems(tag, this.items);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.piston = tag.getDouble("piston");
        this.isRetracting = tag.getBoolean("ret");
        this.delay = tag.getInt("delay");
        this.cycle = tag.getInt("cycle");
        this.items.clear();
        ContainerHelper.loadAllItems(tag, this.items);
    }

    @Override public Component getDisplayName() { return Component.translatable("container.rbmkAutoloader"); }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RbmkAutoloaderMenu(id, inventory, this, this, this);
    }

    @Override public int getCount() { return DATA_COUNT; }
    @Override public int get(int index) { return index == 0 ? this.cycle : 0; }
    @Override public void set(int index, int value) { }
}
