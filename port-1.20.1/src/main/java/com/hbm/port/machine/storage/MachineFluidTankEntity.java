package com.hbm.port.machine.storage;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.persist.IPersistentNBT;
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
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityMachineFluidTank}: a 256,000 mB fluid store with the four barrel
 * modes, but with the machine tank's fill-dependent transfer speeds.
 *
 * <p>Modes are unchanged: 0 receives, 1 sends and receives at {@link ConnectionPriority#LOW},
 * 2 sends, 3 is disabled. Unlike the barrel, the machine tank overrides the speeds with
 * {@code max(500, (maxFill - fill) / 100)} for receiving in modes 0/1 and
 * {@code max(500, fill / 100)} for sending in modes 1/2, and returns 0 while the original
 * {@code hasExploded} flag is set. The flag is kept as saved data, but the explosion, leak,
 * overpressure and fire behaviour that would set it are not ported (see the package notes).</p>
 *
 * <p>The type is changed by the fluid identifier, either by sneak right-clicking the block or by
 * putting the identifier into slot 0, exactly like {@code FluidTank.setType(0, 1, slots)}. The
 * original {@code FluidContainerRegistry} handlers for slots 2..5 are ported in
 * {@link com.hbm.port.fluid.container.FluidContainerSlots}: filled containers in slot 2 are
 * drained into the tank and leave their empty container in slot 3, empty containers in slot 4 are
 * filled and leave the full container in slot 5.</p>
 *
 * <p>The {@code ContainerData} only carries shorts on 1.20.1, so the 256,000 mB values are split
 * into low/high 16-bit words instead of being truncated.</p>
 */
public class MachineFluidTankEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IFluidCopiable, IPersistentNBT, com.hbm.port.api.tile.IOverpressurable {
    /** {@code new TileEntityMachineFluidTank()}: super(256_000). */
    public static final int CAPACITY = 256_000;
    public static final short MODE_RECEIVE = 0;
    public static final short MODE_BOTH = 1;
    public static final short MODE_SEND = 2;
    public static final short MODE_DISABLED = 3;
    public static final short MODES = 4;

    public static final int DATA_MODE = 0;
    public static final int DATA_FILL_LOW = 1;
    public static final int DATA_FILL_HIGH = 2;
    public static final int DATA_CAPACITY_LOW = 3;
    public static final int DATA_CAPACITY_HIGH = 4;
    public static final int DATA_TYPE = 5;
    public static final int DATA_COLOR = 6;
    public static final int DATA_COUNT = 7;

    public static final String NBT_MODE = "mode";
    public static final String NBT_EXPLODED = "exploded";

    private final HbmFluidTank tank = new HbmFluidTank(HbmFluids.NONE, CAPACITY);
    private final HbmFluidTank[] tanks = {this.tank};
    private final NonNullList<ItemStack> items = NonNullList.withSize(6, ItemStack.EMPTY);
    private short mode = MODE_RECEIVE;
    private boolean hasExploded;
    /** {@code TileEntityMachineFluidTank.onFire}: set when a flammable tank explodes. */
    private boolean onFire;
    private boolean loaded = true;
    private byte lastRedstone;
    private int lastFill = -1;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_MODE -> mode;
                case DATA_FILL_LOW -> tank.getFill() & 0xFFFF;
                case DATA_FILL_HIGH -> tank.getFill() >>> 16;
                case DATA_CAPACITY_LOW -> tank.getMaxFill() & 0xFFFF;
                case DATA_CAPACITY_HIGH -> tank.getMaxFill() >>> 16;
                case DATA_TYPE -> tank.getTankType().getId();
                case DATA_COLOR -> tank.getTankType().getColor();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public MachineFluidTankEntity(BlockPos pos, BlockState state) {
        super(TankRegistration.MACHINE_FLUIDTANK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MachineFluidTankEntity tank) {
        tank.tick();
    }

    /** {@code TileEntityBarrel.updateEntity}, server side. */
    public void tick() {
        this.loaded = true;
        this.applyIdentifierSlot();
        if (FluidContainerSlots.drainInto(this.tank, this.items, 2, 3)) this.setChanged();
        if (FluidContainerSlots.fillFrom(this.tank, this.items, 4, 5)) this.setChanged();
        if (this.tank.getFill() != this.lastFill) {
            this.lastFill = this.tank.getFill();
            this.setChanged();
        }
        byte comparator = this.getComparatorPower();
        if (comparator != this.lastRedstone) {
            this.lastRedstone = comparator;
            this.setChanged();
        }
    }

    /** {@code FluidTank.setType(0, 1, slots)}: consume the identifier into the take-only slot. */
    private void applyIdentifierSlot() {
        ItemStack identifierStack = this.items.get(0);
        if (identifierStack.isEmpty() || !(identifierStack.getItem() instanceof ItemFluidIdentifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(identifierStack);
        if (this.tank.getTankType() == type || !this.items.get(1).isEmpty()) return;
        this.tank.setTankType(type);
        this.items.set(1, identifierStack.copy());
        this.items.set(0, ItemStack.EMPTY);
        this.setChanged();
    }

    public HbmFluidTank tank() { return this.tank; }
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

    public boolean hasExploded() { return this.hasExploded; }

    /** Data-only stand-in for the original explosion flag; no damage or leak is performed. */
    public void setExploded(boolean exploded) {
        this.hasExploded = exploded;
        this.setChanged();
    }

    public boolean onFire() { return this.onFire; }

    /** {@code TileEntityMachineFluidTank.explode()}: flag the tank and remember flammable contents. */
    public void explode() {
        if (this.hasExploded) return;
        this.onFire = this.tank.getTankType().hasTrait(com.hbm.port.api.fluid.trait.FT_Flammable.class);
        this.hasExploded = true;
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    /** {@code TileEntityMachineFluidTank.explode(World, int, int, int)}: the IOverpressurable entry. */
    @Override
    public void explode(Level world, BlockPos pos) {
        this.explode();
    }

    /** {@code TileEntityMachineFluidTank.getComparatorPower}. */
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

    /** {@code TileEntityMachineFluidTank.getReceiverSpeed}. */
    @Override public long getReceiverSpeed(HbmFluid type, int pressure) {
        if (this.hasExploded) return 0;
        if (this.mode != MODE_RECEIVE && this.mode != MODE_BOTH) return 0;
        return Math.max(500L, (this.tank.getMaxFill() - this.tank.getFill()) / 100L);
    }

    /** {@code TileEntityMachineFluidTank.getProviderSpeed}. */
    @Override public long getProviderSpeed(HbmFluid type, int pressure) {
        if (this.hasExploded) return 0;
        if (this.mode != MODE_BOTH && this.mode != MODE_SEND) return 0;
        return Math.max(500L, this.tank.getFill() / 100L);
    }

    @Override public ConnectionPriority getFluidPriority() {
        return this.mode == MODE_BOTH ? ConnectionPriority.LOW : ConnectionPriority.NORMAL;
    }

    /** {@code TileEntityMachineFluidTank.canConnect}: all six sides, regardless of the type. */
    @Override public boolean canConnect(HbmFluid type, Direction side) { return side != null; }

    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        this.loaded = false;
        super.setRemoved();
    }

    /// MENU AND INVENTORY ///
    @Override public Component getDisplayName() { return Component.translatable("container.hbm.fluidtank"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineFluidTankMenu(id, inventory, this, this.data);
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
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot != 0 || stack.getItem() instanceof ItemFluidIdentifier; }
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{2, 3, 4, 5}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return slot == 2 || slot == 4; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == 3 || slot == 5; }

    /// PERSISTENT ITEM NBT ///

    /**
     * {@code TileEntityMachineFluidTank.writeNBT}: tank, mode, hasExploded and onFire;
     * nothing is carried while the tank is empty and unexploded. The overpressure callback sets
     * {@code hasExploded} and {@code onFire} (flammable tank contents) exactly like the original;
     * the leak/fire tick and extinguishing rules remain unported.
     */
    @Override public void writePersistentNBT(CompoundTag nbt) {
        if (this.tank.getFill() == 0 && !this.hasExploded) return;
        CompoundTag data = new CompoundTag();
        this.tank.writeToNBT(data, "tank");
        data.putShort("mode", this.mode);
        data.putBoolean("hasExploded", this.hasExploded);
        data.putBoolean("onFire", this.onFire);
        nbt.put(NBT_PERSISTENT_KEY, data);
    }

    /** {@code TileEntityMachineFluidTank.readNBT} (the mode key is read correctly here, unlike the barrel). */
    @Override public void readPersistentNBT(CompoundTag nbt) {
        CompoundTag data = nbt.getCompound(NBT_PERSISTENT_KEY);
        this.tank.readFromNBT(data, "tank");
        this.setMode(data.getShort("mode"));
        this.hasExploded = data.getBoolean("hasExploded");
        this.onFire = data.getBoolean("onFire");
        if (this.level != null) this.setChanged();
    }

    /// NBT ///
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.mode = (short) Mth.clamp(tag.getShort(NBT_MODE), 0, MODES - 1);
        this.hasExploded = tag.getBoolean(NBT_EXPLODED);
        this.tank.readFromNBT(tag);
        this.lastFill = this.tank.getFill();
        ContainerHelper.loadAllItems(tag, this.items);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putShort(NBT_MODE, this.mode);
        tag.putBoolean(NBT_EXPLODED, this.hasExploded);
        this.tank.writeToNBT(tag);
        ContainerHelper.saveAllItems(tag, this.items);
    }
}
