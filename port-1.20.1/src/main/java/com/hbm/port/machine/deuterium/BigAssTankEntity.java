package com.hbm.port.machine.deuterium;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.persist.IPersistentNBT;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.List;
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
 * Port of {@code TileEntityMachineBigAssTank}: a 16,000,000 mB {@code TileEntityBarrel} subclass.
 *
 * <p>Everything the barrel does is kept: six slots (identifier, identifier output, filled container
 * in/empty out, empty container in/filled out), the four modes, the short {@code mode} and the
 * {@code tank} NBT prefix, the colour comparator, the fluid identifier in slot 0 and the
 * {@code 1,000,000,000}-style container transfer of the original
 * {@code FluidContainerRegistry} handlers. Only two values are overridden by the big tank:
 * {@code getReceiverSpeed = max(50_000, (maxFill - fill) / 100)} in modes 0/1 and
 * {@code getProviderSpeed = max(50_000, fill / 100)} in modes 1/2.</p>
 *
 * <p>The original {@code checkTilt} and the antimatter explosion are not ported; the port has no
 * tilt system and no explosion helpers on block entities (see {@code merge/deuterium/NOTES.md}).</p>
 */
public class BigAssTankEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IFluidCopiable, IPersistentNBT {
    /** {@code TileEntityMachineBigAssTank}: super(16_000_000). */
    public static final int CAPACITY = 16_000_000;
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

    public final HbmFluidTank tank = new HbmFluidTank(HbmFluids.NONE, CAPACITY);
    private final HbmFluidTank[] tanks = {this.tank};
    private final NonNullList<ItemStack> items = NonNullList.withSize(6, ItemStack.EMPTY);
    private short mode = MODE_RECEIVE;
    private byte lastRedstone;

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

    public BigAssTankEntity(BlockPos pos, BlockState state) {
        super(DeuteriumRegistration.BIGASSTANK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BigAssTankEntity tank) {
        tank.tick();
    }

    /** {@code TileEntityBarrel.updateEntity} plus the big tank speed overrides. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.applyIdentifierSlot();
        if (FluidContainerSlots.drainInto(this.tank, this.items, 2, 3)) this.setChanged();
        if (FluidContainerSlots.fillFrom(this.tank, this.items, 4, 5)) this.setChanged();
        byte comparator = this.getComparatorPower();
        if (comparator != this.lastRedstone) {
            this.lastRedstone = comparator;
            this.setChanged();
        }
        this.setChanged();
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

    /** {@code TileEntityMachineBigAssTank.getPorts()}, core relative. */
    public List<BigAssTankLayout.Port> getPorts() {
        return BigAssTankLayout.ports(this.worldPosition, this.getFacing());
    }

    public Direction getFacing() {
        return this.getBlockState().getValue(BigAssTankBlock.FACING);
    }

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

    /** {@code TileEntityMachineBigAssTank.getReceiverSpeed}. */
    @Override public long getReceiverSpeed(HbmFluid type, int pressure) {
        if (this.mode != MODE_RECEIVE && this.mode != MODE_BOTH) return 0;
        return Math.max(50_000L, (this.tank.getMaxFill() - this.tank.getFill()) / 100L);
    }

    /** {@code TileEntityMachineBigAssTank.getProviderSpeed}. */
    @Override public long getProviderSpeed(HbmFluid type, int pressure) {
        if (this.mode != MODE_BOTH && this.mode != MODE_SEND) return 0;
        return Math.max(50_000L, this.tank.getFill() / 100L);
    }

    @Override public ConnectionPriority getFluidPriority() {
        return this.mode == MODE_BOTH ? ConnectionPriority.LOW : ConnectionPriority.NORMAL;
    }

    @Override public boolean canConnect(HbmFluid type, Direction side) { return type == this.tank.getTankType(); }
    @Override public boolean isLoaded() { return !this.isRemoved() && this.level != null; }

    /// MENU AND INVENTORY ///
    @Override public Component getDisplayName() { return Component.translatable("container.hbm.bigass_tank"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new BigAssTankMenu(id, inventory, this, this.data);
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
