package com.hbm.port.machine.orbusprecass;

import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;
import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.persist.IPersistentNBT;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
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
 * Port of {@code TileEntityMachineOrbus}, itself a {@code TileEntityBarrel} with the 512,000 mB
 * tank of the heavy magnetic storage.
 *
 * <p>Everything the original inherits is kept: the six barrel slots (identifier, emptied
 * identifier, drain in/out, fill in/out), the four transfer modes with their {@code LOW} priority
 * for mode 1, the type and pressure gates of {@code getDemand}/{@code getFluidAvailable}, the
 * comparator output and the {@code tank}/{@code mode} NBT keys. The two overridden speeds are the
 * original ones, {@code max(1_000, (max - fill) / 100)} when receiving and
 * {@code max(1_000, fill / 100)} when sending, instead of the barrel's 1,000,000,000.</p>
 *
 * <p>{@code checkFluidInteraction} is overridden with an empty body in the original ("NO!"), so hot,
 * highly corrosive and antimatter fluids are stored without any reaction. The barrel's reaction
 * code is not ported, which makes the empty override a no-op in both directions.</p>
 */
public class OrbusEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IPortManaged, IPersistentNBT {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 2, worldPosition.getY(), worldPosition.getZ() - 2,
                worldPosition.getX() + 3, worldPosition.getY() + 5, worldPosition.getZ() + 3);
    }

    /** {@code new TileEntityMachineOrbus() -> super(512000)}. */
    public static final int CAPACITY = 512_000;
    public static final int SLOT_IDENTIFIER = 0;
    public static final int SLOT_IDENTIFIER_OUT = 1;
    public static final int SLOT_DRAIN_IN = 2;
    public static final int SLOT_DRAIN_OUT = 3;
    public static final int SLOT_FILL_IN = 4;
    public static final int SLOT_FILL_OUT = 5;
    public static final int SLOT_COUNT = 6;
    public static final short MODE_RECEIVE = 0;
    public static final short MODE_BOTH = 1;
    public static final short MODE_SEND = 2;
    public static final short MODE_DISABLED = 3;
    public static final short MODES = 4;
    public static final int DATA_MODE = 0;
    public static final int DATA_FILL_LOW = 1;
    public static final int DATA_FILL_HIGH = 2;
    public static final int DATA_COLOR = 3;
    public static final int DATA_FLUID = 4;
    public static final int DATA_COUNT = 5;

    public final HbmFluidTank tank = new HbmFluidTank(HbmFluids.NONE, CAPACITY);
    private final HbmFluidTank[] tanks = {this.tank};
    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private short mode = MODE_RECEIVE;
    private byte lastRedstone;
    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_MODE -> OrbusEntity.this.mode;
                case DATA_FILL_LOW -> ShortSync.low(OrbusEntity.this.tank.getFill());
                case DATA_FILL_HIGH -> ShortSync.high(OrbusEntity.this.tank.getFill());
                case DATA_COLOR -> OrbusEntity.this.tank.getTankType().getColor();
                case DATA_FLUID -> OrbusEntity.this.tank.getTankType().getId();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public OrbusEntity(BlockPos pos, BlockState state) { super(OrbusPrecassRegistration.ORBUS_ENTITY.get(), pos, state); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, OrbusEntity orbus) { orbus.tick(); }

    /** {@code TileEntityBarrel.updateEntity}, server side, plus the Orbus name and speeds. */
    /** {@code TileEntityBarrel.setupFluidPorts}/{@code updatePortFIFO} group. */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] portDefs;

    /**
     * {@code TileEntityMachineOrbus.getPorts()}: eight defs walked from the core by the reversed
     * facing and its DOWN-rotation, four looking down at the base, four looking up at {@code y + 4}.
     */
    public PortDef[] getTilePorts() {
        if (this.portDefs == null) {
            Direction dir = this.getBlockState().getValue(OrbusBlock.FACING).getOpposite();
            Direction rot = dir.getCounterClockWise();
            int x = this.worldPosition.getX();
            int y = this.worldPosition.getY();
            int z = this.worldPosition.getZ();
            this.portDefs = new PortDef[] {
                    PortDef.make(x, y, z, Direction.DOWN),
                    PortDef.make(x + dir.getStepX(), y, z + dir.getStepZ(), Direction.DOWN),
                    PortDef.make(x + rot.getStepX(), y, z + rot.getStepZ(), Direction.DOWN),
                    PortDef.make(x + dir.getStepX() + rot.getStepX(), y, z + dir.getStepZ() + rot.getStepZ(), Direction.DOWN),
                    PortDef.make(x, y + 4, z, Direction.UP),
                    PortDef.make(x + dir.getStepX(), y + 4, z + dir.getStepZ(), Direction.UP),
                    PortDef.make(x + rot.getStepX(), y + 4, z + rot.getStepZ(), Direction.UP),
                    PortDef.make(x + dir.getStepX() + rot.getStepX(), y + 4, z + dir.getStepZ() + rot.getStepZ(), Direction.UP),
            };
        }
        return this.portDefs;
    }

    public void tick() {
        if (this.level == null || this.level.isClientSide) return;

        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            this.ports.setupFluidPorts(getTilePorts());
            this.ports.updatePortFIFO(serverLevel);
        }

        this.applyIdentifierSlot();
        if (FluidContainerSlots.drainInto(this.tank, this.items, SLOT_DRAIN_IN, SLOT_DRAIN_OUT)) this.setChanged();
        if (FluidContainerSlots.fillFrom(this.tank, this.items, SLOT_FILL_IN, SLOT_FILL_OUT)) this.setChanged();
        byte comparator = this.getComparatorPower();
        if (comparator != this.lastRedstone) {
            this.lastRedstone = comparator;
            this.setChanged();
        }
    }

    /** {@code FluidTank.setType(0, 1, slots)}: consume the identifier into the take-only slot. */
    private void applyIdentifierSlot() {
        ItemStack identifierStack = this.items.get(SLOT_IDENTIFIER);
        if (identifierStack.isEmpty() || !(identifierStack.getItem() instanceof ItemFluidIdentifier identifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(identifierStack);
        if (this.tank.getTankType() == type || !this.items.get(SLOT_IDENTIFIER_OUT).isEmpty()) return;
        this.tank.setTankType(type);
        this.items.set(SLOT_IDENTIFIER_OUT, identifierStack.copy());
        this.items.set(SLOT_IDENTIFIER, ItemStack.EMPTY);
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

    /** Original {@code getReceiverSpeed}: a minimum of 1,000 mB/t, otherwise 1/100 of the free space. */
    @Override public long getReceiverSpeed(HbmFluid type, int pressure) {
        if (this.mode != MODE_RECEIVE && this.mode != MODE_BOTH) return 0;
        return Math.max(1_000L, (this.tank.getMaxFill() - this.tank.getFill()) / 100);
    }

    /** Original {@code getProviderSpeed}: a minimum of 1,000 mB/t, otherwise 1/100 of the contents. */
    @Override public long getProviderSpeed(HbmFluid type, int pressure) {
        if (this.mode != MODE_BOTH && this.mode != MODE_SEND) return 0;
        return Math.max(1_000L, this.tank.getFill() / 100);
    }

    @Override public ConnectionPriority getFluidPriority() {
        return this.mode == MODE_BOTH ? ConnectionPriority.LOW : ConnectionPriority.NORMAL;
    }

    @Override public boolean canConnect(HbmFluid type, Direction side) { return type == this.tank.getTankType(); }
    @Override public boolean isLoaded() { return !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        destroyPorts();
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        destroyPorts();
        super.setRemoved();
    }

    private void destroyPorts() {
        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) this.ports.destroyAllPorts(serverLevel);
    }

    /// INVENTORY ///
    @Override public Component getDisplayName() { return Component.translatable("container.hbm.orbus"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new OrbusMenu(id, inventory, this, this.data);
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
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot != SLOT_IDENTIFIER || stack.getItem() instanceof ItemFluidIdentifier; }
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_DRAIN_IN, SLOT_DRAIN_OUT, SLOT_FILL_IN, SLOT_FILL_OUT}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return slot == SLOT_DRAIN_IN || slot == SLOT_FILL_IN; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == SLOT_DRAIN_OUT || slot == SLOT_FILL_OUT; }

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
