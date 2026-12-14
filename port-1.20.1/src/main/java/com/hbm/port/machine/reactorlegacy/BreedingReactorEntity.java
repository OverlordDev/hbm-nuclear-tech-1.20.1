package com.hbm.port.machine.reactorlegacy;

import com.hbm.port.machine.ShortSync;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineReactorBreeding}.
 *
 * <p>Two slots, {@code flux} summed from every adjacent research reactor within four horizontal
 * directions, and the original progress rate {@code 0.0025F * (flux / recipe.flux)} where the
 * division is the original int division: only a flux of at least the recipe threshold starts the
 * process, and the rate is quantised to whole multiples of that threshold. At exactly one
 * threshold the process takes 400 ticks and produces one output item.</p>
 */
public class BreedingReactorEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    /** {@code super(2)}. */
    public static final int INVENTORY_SIZE = 2;
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_OUTPUT = 1;

    public static final int DATA_FLUX_LOW = 0;
    public static final int DATA_FLUX_HIGH = 1;
    public static final int DATA_PROGRESS = 2;
    public static final int DATA_COUNT = 3;

    /** {@code TileEntityMachineReactorBreeding.flux}. */
    public int flux;
    /** {@code TileEntityMachineReactorBreeding.progress}. */
    public float progress;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_FLUX_LOW -> ShortSync.low(flux);
                case DATA_FLUX_HIGH -> ShortSync.high(flux);
                case DATA_PROGRESS -> Math.round(progress * 10000F);
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public BreedingReactorEntity(BlockPos pos, BlockState state) {
        super(ReactorLegacyRegistration.MACHINE_REACTOR_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BreedingReactorEntity breeder) {
        breeder.tick();
    }

    /** {@code updateEntity} server branch; the 20-tick network push becomes {@link #data}. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.flux = 0;
        this.getInteractions();

        if (this.canProcess()) {
            BreederRecipes.Recipe recipe = BreederRecipes.getOutput(this.items.get(SLOT_INPUT));
            // Original: progress += 0.0025F * (this.flux / recipe.flux), int division.
            this.progress += 0.0025F * (this.flux / recipe.flux());

            if (this.progress >= 1.0F) {
                this.progress = 0F;
                this.processItem();
            }
            this.setChanged();
        } else {
            this.progress = 0.0F;
        }
    }

    /** {@code getInteractions}: the four horizontal neighbours, at the core's own y. */
    public void getInteractions() {
        if (this.level == null) return;
        for (Direction dir : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            BlockPos pos = this.worldPosition.relative(dir);
            BlockState state = this.level.getBlockState(pos);
            if (!state.is(ReactorLegacyRegistration.MACHINE_REACTOR_SMALL.get())
                    && !state.is(ReactorLegacyRegistration.MACHINE_REACTOR_SMALL_PART.get())) continue;
            BlockPos core = ReactorLegacyLayout.coreOf(pos, state);
            if (this.level.getBlockEntity(core) instanceof ResearchReactorEntity reactor) this.flux += reactor.totalFlux;
        }
    }

    /** {@code canProcess}, including the original output-stack rules. */
    public boolean canProcess() {
        ItemStack input = this.items.get(SLOT_INPUT);
        if (input.isEmpty()) return false;
        BreederRecipes.Recipe recipe = BreederRecipes.getOutput(input);
        if (recipe == null) return false;
        if (this.flux < recipe.flux()) return false;

        ItemStack output = this.items.get(SLOT_OUTPUT);
        if (output.isEmpty()) return true;
        if (!output.is(recipe.output())) return false;
        return output.getCount() < output.getMaxStackSize();
    }

    /** {@code processItem}: one output item, one input item consumed. */
    private void processItem() {
        if (!this.canProcess()) return;
        BreederRecipes.Recipe recipe = BreederRecipes.getOutput(this.items.get(SLOT_INPUT));
        if (recipe == null) return;

        ItemStack output = this.items.get(SLOT_OUTPUT);
        if (output.isEmpty()) {
            this.items.set(SLOT_OUTPUT, new ItemStack(recipe.output()));
        } else if (output.is(recipe.output())) {
            output.grow(1);
        }

        ItemStack input = this.items.get(SLOT_INPUT);
        input.shrink(1);
        if (input.isEmpty()) this.items.set(SLOT_INPUT, ItemStack.EMPTY);
        this.setChanged();
    }

    /** {@code getProgressScaled}. */
    public int getProgressScaled(int scale) {
        return (int) (this.progress * scale);
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() {
        return Component.translatable("container.hbm.reactorBreeding");
    }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new BreedingReactorMenu(id, inventory, this, this.data);
    }

    public ContainerData data() { return this.data; }

    @Override public int getContainerSize() { return this.items.size(); }
    @Override public boolean isEmpty() { return this.items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return this.items.get(slot); }

    @Override public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(this.items, slot, count);
        if (!result.isEmpty()) this.setChanged();
        return result;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(this.items, slot); }

    @Override public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) stack.setCount(this.getMaxStackSize());
        this.setChanged();
    }

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    /** {@code getAccessibleSlotsFromSide}: {@code {0, 1}} on every side. */
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_INPUT, SLOT_OUTPUT}; }

    /** {@code isItemValidForSlot(i) == i == 0}; the item itself is not filtered, as in the original. */
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return slot == SLOT_INPUT;
    }

    /** {@code canExtractItem(i) == i == 1}. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == SLOT_OUTPUT;
    }

    /// NBT ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.flux = tag.getInt("flux");
        this.progress = tag.getFloat("progress");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putInt("flux", this.flux);
        tag.putFloat("progress", this.progress);
    }
}
