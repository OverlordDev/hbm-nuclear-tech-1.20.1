package com.hbm.port.machine.storage;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.persist.IPersistentNBT;
import com.hbm.port.block.tanks.FluidBarrelBlock;
import com.hbm.port.fluid.container.FluidContainerRegistry;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityBarrel} for the steel barrel: a 16,000 mB single-tank storage block.
 *
 * <p>Modes 0..3 are unchanged: 0 receives only (default), 1 sends and receives at
 * {@link ConnectionPriority#LOW}, 2 sends only, 3 is disabled. Speeds are the original
 * 1,000,000,000 mB/t, the type and pressure gates of {@code getDemand}/{@code getFluidAvailable}
 * are identical, and the tank NBT uses the original {@code tank}/{@code tank_max}/
 * {@code tank_type}/{@code tank_p} keys next to the short {@code mode}.</p>
 *
 * <p>{@code FluidContainerRegistry} loading handlers are ported in
 * {@link com.hbm.port.fluid.container.FluidContainerSlots}, so slots 2..5 drain filled
 * containers into the tank (2 -&gt; 3) and fill empty containers from it (4 -&gt; 5) with the
 * original one-item-per-tick, capacity and fluid-type rules. The type is set by the fluid
 * identifier either directly (sneak right click on the block) or by placing the identifier in
 * slot 0, which is still consumed into slot 1 exactly like {@code FluidTank.setType(0, 1, ...)}.
 * Fluid interactions are shared with the other barrel materials.</p>
 */
public class BarrelEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IFluidCopiable, IPersistentNBT {
    /** {@code ModBlocks.barrel_steel}: new BlockFluidBarrel(Material.iron, 16_000). */
    public static final int CAPACITY = 16_000;
    public static final short MODE_RECEIVE = 0;
    public static final short MODE_BOTH = 1;
    public static final short MODE_SEND = 2;
    public static final short MODE_DISABLED = 3;
    public static final short MODES = 4;

    public final HbmFluidTank tank = new HbmFluidTank(HbmFluids.NONE, CAPACITY);
    private final HbmFluidTank[] tanks = {tank};
    private final NonNullList<ItemStack> items = NonNullList.withSize(6, ItemStack.EMPTY);
    private short mode = MODE_RECEIVE;
    private byte lastRedstone = 0;
    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> mode;
                case 1 -> tank.getFill();
                case 2 -> tank.getMaxFill();
                case 3 -> tank.getTankType().getColor();
                case 4 -> tank.getTankType().getId();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return 5; }
    };

    public BarrelEntity(BlockPos pos, BlockState state) { this(BarrelRegistration.BARREL_ENTITY.get(), pos, state); }

    public BarrelEntity(BlockEntityType<BarrelEntity> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        if (state.getBlock() instanceof FluidBarrelBlock block) tank.changeTankSize(block.capacity);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BarrelEntity barrel) { barrel.tick(); }

    /** {@code TileEntityBarrel.updateEntity}, server side. */
    public void tick() {
        this.applyIdentifierSlot();
        if (FluidContainerSlots.drainInto(this.tank, this.items, 2, 3)) this.setChanged();
        if (FluidContainerSlots.fillFrom(this.tank, this.items, 4, 5)) this.setChanged();
        if (level != null && tank.getFill() > 0) FluidBarrelBlock.react(this, level.random);
        if (isRemoved()) return;
        byte comparator = this.getComparatorPower();
        if (comparator != this.lastRedstone) {
            this.lastRedstone = comparator;
            this.setChanged();
        }
    }

    /** {@code FluidTank.setType(0, 1, slots)}: consume the identifier into the take-only slot. */
    private void applyIdentifierSlot() {
        ItemStack identifierStack = this.items.get(0);
        if (identifierStack.isEmpty() || !(identifierStack.getItem() instanceof ItemFluidIdentifier identifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(identifierStack);
        if (this.tank.getTankType() == type || !this.items.get(1).isEmpty()) return;
        this.tank.setTankType(type);
        this.items.set(1, identifierStack.copy());
        this.items.set(0, ItemStack.EMPTY);
        this.setChanged();
    }

    public short getMode() { return this.mode; }

    public void setMode(short mode) {
        this.mode = (short) Mth.clamp(mode, 0, MODES - 1);
        this.setChanged();
    }

    public void cycleMode() { this.setMode((short) ((this.mode + 1) % MODES)); }

    public void setTankType(HbmFluid type) {
        this.tank.setTankType(type);
        this.setChanged();
    }

    /** {@code TileEntityBarrel.getComparatorPower}. */
    public byte getComparatorPower() {
        if (this.tank.getFill() == 0) return 0;
        double fraction = (double) this.tank.getFill() / (double) this.tank.getMaxFill() * 15D;
        return (byte) Mth.clamp((int) fraction + 1, 0, 15);
    }

    public ContainerData data() { return this.data; }

    /// FLUID NETWORK ///
    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return this.tanks; }

    @Override public long getDemand(HbmFluid type, int pressure) {
        if (this.mode == MODE_SEND || this.mode == MODE_DISABLED) return 0;
        if (this.tank.getPressure() != pressure) return 0;
        return type == this.tank.getTankType() ? this.tank.getMaxFill() - this.tank.getFill() : 0;
    }

    @Override public long getFluidAvailable(HbmFluid type, int pressure) {
        if (this.mode == MODE_RECEIVE || this.mode == MODE_DISABLED) return 0;
        if (this.tank.getPressure() != pressure) return 0;
        return type == this.tank.getTankType() ? this.tank.getFill() : 0;
    }

    @Override public long getProviderSpeed(HbmFluid type, int pressure) {
        return this.mode == MODE_BOTH || this.mode == MODE_SEND ? 1_000_000_000L : 0;
    }

    @Override public long getReceiverSpeed(HbmFluid type, int pressure) {
        return this.mode == MODE_RECEIVE || this.mode == MODE_BOTH ? 1_000_000_000L : 0;
    }

    @Override public ConnectionPriority getFluidPriority() {
        return this.mode == MODE_BOTH ? ConnectionPriority.LOW : ConnectionPriority.NORMAL;
    }

    @Override public boolean canConnect(HbmFluid type, Direction side) { return type == this.tank.getTankType(); }
    @Override public boolean isLoaded() { return !this.isRemoved() && this.level != null; }

    /// INVENTORY ///
    @Override public Component getDisplayName() { return Component.translatable("container.hbm.barrel"); }
    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new BarrelMenu(id, inventory, this, this.data); }
    @Override public int getContainerSize() { return this.items.size(); }
    @Override public boolean isEmpty() { return this.items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return this.items.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) { ItemStack result = ContainerHelper.removeItem(this.items, slot, count); if (!result.isEmpty()) this.setChanged(); return result; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(this.items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { this.items.set(slot, stack); if (stack.getCount() > this.getMaxStackSize()) stack.setCount(this.getMaxStackSize()); this.setChanged(); }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot != 0 || stack.getItem() instanceof ItemFluidIdentifier; }
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{2, 3, 4, 5}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        HbmFluid type = tank.getTankType();
        if (stack.getItem() instanceof com.hbm.port.api.fluid.IFillableItem fillable) {
            if (slot == 4) return fillable.acceptsFluid(type, stack);
            return slot == 2 && fillable.providesFluid(type, stack);
        }
        if (slot == 4) {
            ItemStack full = FluidContainerRegistry.getFullContainer(stack, type);
            return full != null && FluidContainerRegistry.getFluidContent(full, type) <= tank.getMaxFill();
        }
        int content = FluidContainerRegistry.getFluidContent(stack, type);
        return slot == 2 && content > 0 && content <= tank.getMaxFill();
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == 3 || slot == 5; }

    /// PERSISTENT ITEM NBT ///

    /** {@code TileEntityBarrel.writeNBT}: tank contents and mode; nothing is carried while the tank is empty. */
    @Override public void writePersistentNBT(CompoundTag nbt) {
        if (this.tank.getFill() == 0) return;
        CompoundTag data = new CompoundTag();
        this.tank.writeToNBT(data, "tank");
        data.putShort("mode", this.mode);
        nbt.put(NBT_PERSISTENT_KEY, data);
    }

    /**
     * {@code TileEntityBarrel.readNBT}. The original reads the mode from the {@code "nbt"}
     * key it never writes, so a restored barrel always falls back to mode 0; kept faithfully.
     */
    @Override public void readPersistentNBT(CompoundTag nbt) {
        CompoundTag data = nbt.getCompound(NBT_PERSISTENT_KEY);
        this.tank.readFromNBT(data, "tank");
        this.setMode(data.getShort("nbt"));
    }

    /// NBT ///
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.mode = (short) Mth.clamp(tag.getShort("mode"), 0, MODES - 1);
        this.tank.readFromNBT(tag, "tank");
        ContainerHelper.loadAllItems(tag, this.items);
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putShort("mode", this.mode);
        this.tank.writeToNBT(tag, "tank");
        ContainerHelper.saveAllItems(tag, this.items);
    }
}
