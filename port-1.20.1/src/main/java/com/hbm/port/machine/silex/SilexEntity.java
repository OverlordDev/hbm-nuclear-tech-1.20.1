package com.hbm.port.machine.silex;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerRegistry;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.machine.fel.FelWavelength;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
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
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntitySILEX}.
 *
 * <p>Values are the original ones: a 16,000 mB {@code PEROXIDE} {@link HbmFluidTank}, eleven slots
 * (0 input, 1 fluid identifier, 2/3 fluid containers, 4 output, 5..10 output queue),
 * {@code processTime = 100}, a 16,000 mB internal input buffer, the 50 mB/tick tank transfer, the
 * 21-tick item loading step, the weighted output selector stepping by {@link SilexRecipes#PRIME}
 * and the original {@code progressSpeed = (int) 2^(mode - recipeStrength + 1) / 2}.</p>
 *
 * <p>There is no energy use and no battery slot: the original {@code TileEntitySILEX} implements
 * only {@code IFluidStandardReceiverMK2}, not {@code IEnergyReceiverMK2}. The {@code mode} field is
 * set by a FEL and cleared at the end of every server tick, exactly like the original.</p>
 *
 * <p>Deviations, all documented in {@code merge/silex/NOTES.md}: the original internal input is a
 * {@code ComparableStack} holding either an item or {@code fluid_icon}; the port uses
 * {@link SilexKey}, so NBT stores the item id (string) or the fluid name instead of the numeric ids;
 * the {@code hasLaser} field of the original is never read or written and is omitted; EnergyControl
 * info and the item-inventory hazards of 1.7.10 are out of scope.</p>
 */
public class SilexEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardReceiver {
    /** {@code TileEntitySILEX.maxFill}. */
    public static final int MAX_FILL = 16_000;
    /** {@code new FluidTank(Fluids.PEROXIDE, 16000)}. */
    public static final int TANK_CAPACITY = 16_000;
    /** {@code processTime}. */
    public static final int PROCESS_TIME = SilexRecipes.PROCESS_TIME;
    /** {@code Math.min(50, ...)} of {@code loadFluid}. */
    public static final int TANK_TRANSFER = 50;

    public static final int SLOT_INPUT = 0;
    public static final int SLOT_FLUID = 1;
    public static final int SLOT_CONTAINER_IN = 2;
    public static final int SLOT_CONTAINER_OUT = 3;
    public static final int SLOT_OUTPUT = 4;
    public static final int SLOT_QUEUE = 5;
    public static final int QUEUE_SLOTS = 6;
    public static final int INVENTORY_SIZE = 11;
    private static final int[] SLOTS_IO = {0, 5, 6, 7, 8, 9, 10};

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TANK_FILL = 1;
    public static final int DATA_TANK_TYPE = 2;
    public static final int DATA_CURRENT_FILL = 3;
    public static final int DATA_CURRENT_KIND = 4;
    public static final int DATA_CURRENT_ID = 5;
    public static final int DATA_MODE = 6;
    /** 1 when the tank fluid uses the accepted 54 x 9 frame row (118), else 0 (row 109). */
    public static final int DATA_FRAME_ACCEPTED = 7;
    public static final int DATA_COUNT = 8;

    public FelWavelength mode = FelWavelength.NULL;
    public final HbmFluidTank tank = new HbmFluidTank(HbmFluids.PEROXIDE, TANK_CAPACITY);
    @Nullable public SilexKey current;
    public int currentFill;
    public int progress;
    public int recipeIndex;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private final HbmFluidTank[] tanks = {this.tank};
    private final HbmFluidTank[] receivingTanks = {this.tank};
    private boolean loaded = true;
    private int loadDelay;
    private int syncTimer;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_TANK_FILL -> tank.getFill();
                case DATA_TANK_TYPE -> tank.getTankType().getId();
                case DATA_CURRENT_FILL -> currentFill;
                case DATA_CURRENT_KIND -> current == null ? 0 : (current.isFluid() ? 2 : 1);
                case DATA_CURRENT_ID -> currentId();
                case DATA_MODE -> mode.ordinal();
                case DATA_FRAME_ACCEPTED -> SilexDisplay.usesAcceptedFrame(tank.getTankType()) ? 1 : 0;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public SilexEntity(BlockPos pos, BlockState state) {
        super(SilexRegistration.MACHINE_SILEX_ENTITY.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, SilexEntity silex) {
        silex.tick();
    }

    /** {@code TileEntitySILEX.updateEntity}, server side, minus the ports/networkPackNT/EnergyControl. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        this.applyIdentifierSlot();
        if (FluidContainerSlots.drainInto(this.tank, this.items, SLOT_CONTAINER_IN, SLOT_CONTAINER_OUT)) this.setChanged();

        this.loadFluid();

        if (!this.process()) this.progress = 0;
        this.dequeue();

        if (this.currentFill <= 0) this.current = null;

        if (++this.syncTimer >= 50) {
            this.syncTimer = 0;
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
        this.mode = FelWavelength.NULL;
    }

    /** {@code FluidTank.setType(1, 1, slots)}: an identifier retypes the tank and voids it. */
    private void applyIdentifierSlot() {
        ItemStack stack = this.items.get(SLOT_FLUID);
        if (!(stack.getItem() instanceof ItemFluidIdentifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(stack);
        if (this.tank.getTankType() != type) this.tank.setTankType(type);
    }

    /** {@code loadFluid()}: tank fluid into the input buffer, then items every 21st tick. */
    public void loadFluid() {
        HbmFluid type = this.tank.getTankType();
        if (SilexRecipes.isProcessableFluid(type)) {
            SilexKey key = SilexKey.fluid(type);
            if (this.currentFill == 0) this.current = key;
            if (this.current != null && this.current.sameAs(key)) {
                int toFill = Math.min(TANK_TRANSFER, Math.min(MAX_FILL - this.currentFill, this.tank.getFill()));
                this.currentFill += toFill;
                this.tank.setFill(this.tank.getFill() - toFill);
            }
        }

        this.loadDelay++;
        if (this.loadDelay > 20) this.loadDelay = 0;

        ItemStack input = this.items.get(SLOT_INPUT);
        if (this.loadDelay == 0 && !input.isEmpty() && this.tank.getTankType() == HbmFluids.PEROXIDE
                && (this.current == null || this.current.sameAs(SilexKey.item(input)))) {
            SilexRecipes.SilexRecipe recipe = SilexRecipes.getOutput(input);
            if (recipe == null) return;

            int load = recipe.fluidProduced;
            if (load <= MAX_FILL - this.currentFill && load <= this.tank.getFill()) {
                this.currentFill += load;
                this.current = SilexKey.item(input);
                this.tank.setFill(this.tank.getFill() - load);
                this.removeItem(SLOT_INPUT, 1);
            }
        }
    }

    /** {@code process()}. */
    private boolean process() {
        if (this.current == null || this.currentFill <= 0) return false;

        SilexRecipes.SilexRecipe recipe = this.current.isFluid()
                ? SilexRecipes.getOutputFluid(this.current.fluid())
                : SilexRecipes.getOutput(this.current.stack());
        if (recipe == null) return false;

        if (recipe.laserStrength.ordinal() > this.mode.ordinal()) return false;
        if (this.currentFill < recipe.fluidConsumed) return false;
        if (!this.items.get(SLOT_OUTPUT).isEmpty()) return false;

        this.progress += SilexRecipes.progressSpeed(this.mode, recipe.laserStrength);

        if (this.progress >= PROCESS_TIME) {
            this.currentFill -= recipe.fluidConsumed;
            this.items.set(SLOT_OUTPUT, recipe.pick(this.recipeIndex));
            this.progress = 0;
            this.setChanged();
            this.recipeIndex += SilexRecipes.PRIME;
        }
        return true;
    }

    /** {@code dequeue()}: merge the output into the six queue slots. */
    private void dequeue() {
        ItemStack output = this.items.get(SLOT_OUTPUT);
        if (output.isEmpty()) return;

        for (int i = SLOT_QUEUE; i < SLOT_QUEUE + QUEUE_SLOTS; i++) {
            ItemStack queued = this.items.get(i);
            if (!queued.isEmpty() && queued.getCount() < queued.getMaxStackSize()
                    && ItemStack.isSameItemSameTags(output, queued)) {
                queued.grow(1);
                this.removeItem(SLOT_OUTPUT, 1);
                return;
            }
        }
        for (int i = SLOT_QUEUE; i < SLOT_QUEUE + QUEUE_SLOTS; i++) {
            if (this.items.get(i).isEmpty()) {
                this.items.set(i, output.copy());
                this.items.set(SLOT_OUTPUT, ItemStack.EMPTY);
                this.setChanged();
                return;
            }
        }
    }

    /** {@code handleButtonPacket(value, 0)}: the void button clears the input buffer. */
    public void voidContents() {
        this.currentFill = 0;
        this.current = null;
        this.setChanged();
    }

    private int currentId() {
        if (this.current == null) return 0;
        if (this.current.isFluid()) return this.current.fluid().getId();
        return BuiltInRegistries.ITEM.getId(this.current.stack().getItem());
    }

    public Direction getFacing() {
        return this.getBlockState().getValue(SilexBlock.FACING);
    }

    /** {@code getProgressScaled}. */
    public int getProgressScaled(int scale) {
        return this.progress * scale / PROCESS_TIME;
    }

    /** {@code getFluidScaled}. */
    public int getFluidScaled(int scale) {
        return this.tank.getFill() * scale / this.tank.getMaxFill();
    }

    /** {@code getFillScaled}. */
    public int getFillScaled(int scale) {
        return this.currentFill * scale / MAX_FILL;
    }

    public ContainerData data() {
        return this.data;
    }

    @Override public Component getDisplayName() {
        return Component.translatable("container.hbm.machineSILEX");
    }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new SilexMenu(id, inventory, this, this.data);
    }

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

    /** {@code isItemValidForSlot}: only the input slot has a recipe gate for the GUI/automation. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_INPUT) return SilexRecipes.getOutput(stack) != null;
        if (slot == SLOT_FLUID) return stack.getItem() instanceof ItemFluidIdentifier;
        if (slot == SLOT_CONTAINER_IN) return FluidContainerRegistry.isContainer(stack);
        return false;
    }

    @Override public int[] getSlotsForFace(Direction side) { return SLOTS_IO; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return slot == SLOT_INPUT && SilexRecipes.getOutput(stack) != null;
    }
    /** {@code canExtractItem}: {@code slot >= 5}. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot >= SLOT_QUEUE; }

    /// FLUID NETWORK ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return this.receivingTanks; }
    /** {@code TileEntitySILEX.getPorts()}: only the two lateral middle cells are fluid ports. */
    @Override public boolean canConnect(HbmFluid type, Direction side) {
        if (side == null || !side.getAxis().isHorizontal()) return false;
        return side == this.getFacing().getClockWise() || side == this.getFacing().getCounterClockWise();
    }

    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        this.loaded = false;
        super.setRemoved();
    }

    /// NBT AND NETWORK ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.tank.readFromNBT(tag, "tank");
        this.currentFill = tag.getInt("fill");
        this.recipeIndex = tag.getInt("recipeIndex");
        this.mode = FelWavelength.byName(tag.getString("mode"));
        this.current = SilexKey.load(tag);
        if (this.currentFill <= 0) this.current = null;
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        this.tank.writeToNBT(tag, "tank");
        tag.putInt("fill", this.currentFill);
        tag.putInt("recipeIndex", this.recipeIndex);
        tag.putString("mode", this.mode.name());
        if (this.current != null) this.current.save(tag);
    }

    @Override public CompoundTag getUpdateTag() {
        return this.saveWithoutMetadata();
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.load(packet.getTag());
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!this.remove && side != null && capability == net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER) {
            return this.handlers[side.ordinal()].cast();
        }
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        this.loaded = true;
        this.handlers = SidedInvWrapper.create(this, Direction.values());
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<IItemHandlerModifiable> handler : this.handlers) handler.invalidate();
    }

    @Override public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition.getX() - 1, this.worldPosition.getY(), this.worldPosition.getZ() - 1,
                this.worldPosition.getX() + 2, this.worldPosition.getY() + 3, this.worldPosition.getZ() + 2);
    }
}
