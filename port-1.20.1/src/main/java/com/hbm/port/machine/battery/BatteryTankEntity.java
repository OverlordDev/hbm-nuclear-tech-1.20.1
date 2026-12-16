package com.hbm.port.machine.battery;

import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.persist.IPersistentNBT;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
 * Port of {@code com.hbm.tileentity.machine.storage.TileEntityMachineBAT9000}: the "Big-Ass Tank
 * 9000", a {@code TileEntityBarrel} with the original 2,048,000 mB single tank.
 *
 * <p>The barrel contract is unchanged: modes 0 receive, 1 send and receive at LOW, 2 send, 3 off,
 * speeds of 1,000,000,000 mB/t, type and pressure gated demand, the six slots (identifier in,
 * empty identifier out, container in/out twice) and the {@code tank}/{@code tank_max}/
 * {@code tank_type}/{@code tank_p} NBT keys. The GUI is the original 176 x 166 barrel screen with
 * the mode button; because 2,048,000 does not fit a synced short, fill and capacity travel as two
 * 16-bit words each.</p>
 *
 * <p>The original {@code checkFluidInteraction} destroys the tank when it holds antimatter; the
 * port has no antimatter fluid or fluid traits yet, so that check is not ported (documented).</p>
 */
public class BatteryTankEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IPersistentNBT {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 2, worldPosition.getY(), worldPosition.getZ() - 2,
                worldPosition.getX() + 3, worldPosition.getY() + 5, worldPosition.getZ() + 3);
    }

    /** {@code new TileEntityMachineBAT9000()}: super(2_048_000). */
    public static final int CAPACITY = 2_048_000;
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
                case DATA_FILL_HIGH -> (tank.getFill() >>> 16) & 0xFFFF;
                case DATA_CAPACITY_LOW -> tank.getMaxFill() & 0xFFFF;
                case DATA_CAPACITY_HIGH -> (tank.getMaxFill() >>> 16) & 0xFFFF;
                case DATA_TYPE -> tank.getTankType().getId();
                case DATA_COLOR -> tank.getTankType().getColor();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public BatteryTankEntity(BlockPos pos, BlockState state) {
        super(BatteryRegistration.BATTERY_TANK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BatteryTankEntity tank) {
        tank.tick();
    }

    /** {@code TileEntityBarrel.updateEntity}, server side. */
    public void tick() {
        this.applyIdentifierSlot();
        if (FluidContainerSlots.drainInto(this.tank, this.items, 2, 3)) this.setChanged();
        if (FluidContainerSlots.fillFrom(this.tank, this.items, 4, 5)) this.setChanged();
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

    /** Shared by the core block and every shell cell. */
    public InteractionResult use(Player player, ItemStack held) {
        if (this.level == null || this.level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) {
            if (held.getItem() instanceof ItemFluidIdentifier) {
                HbmFluid type = ItemFluidIdentifier.getPrimary(held);
                this.setTankType(type);
                player.displayClientMessage(Component.literal("Changed type to " + type.getName() + "!")
                        .withStyle(ChatFormatting.YELLOW), false);
            }
            return InteractionResult.CONSUME;
        }
        player.openMenu(this);
        return InteractionResult.CONSUME;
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
        return this.mode == MODE_BOTH || this.mode == MODE_SEND ? 1_000_000_000L : 0L;
    }

    @Override public long getReceiverSpeed(HbmFluid type, int pressure) {
        return this.mode == MODE_RECEIVE || this.mode == MODE_BOTH ? 1_000_000_000L : 0L;
    }

    @Override public ConnectionPriority getFluidPriority() {
        return this.mode == MODE_BOTH ? ConnectionPriority.LOW : ConnectionPriority.NORMAL;
    }

    @Override public boolean canConnect(HbmFluid type, Direction side) { return type == this.tank.getTankType(); }
    @Override public boolean isLoaded() { return !this.isRemoved() && this.level != null; }

    /// INVENTORY ///
    @Override public Component getDisplayName() { return Component.translatable("container.hbm.bat9000"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new BatteryTankMenu(id, inventory, this, this.data);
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
