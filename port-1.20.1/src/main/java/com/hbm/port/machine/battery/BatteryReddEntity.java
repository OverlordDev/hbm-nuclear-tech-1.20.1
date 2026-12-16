package com.hbm.port.machine.battery;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.persist.IPersistentNBT;
import com.hbm.port.api.energy.IEnergyReceiver;
import java.math.BigInteger;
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
 * Port of {@code com.hbm.tileentity.machine.storage.TileEntityBatteryREDD}: the FEnSU, a
 * {@link BigInteger} buffer with no practical capacity.
 *
 * <p>Value contract kept exactly: {@code getMaxPower() = Long.MAX_VALUE / 100} (the connection
 * speed), {@code getPower()} is the stored amount clamped to half of that for provision,
 * {@code transferPower} accepts everything and {@code usePower} subtracts without clamping.
 * The provider/receiver speeds are the interface defaults (the max power), gated by the shared
 * mode: 1/2 for output, 0/1 for input, 3 disables both.</p>
 *
 * <p>The original rotated the FEnSU model and played a looping hum on the client; neither the
 * TESR nor the audio loop is ported. The rotating {@code power}/{@code delta} values are kept in
 * NBT as the original {@code power} byte array.</p>
 */
public class BatteryReddEntity extends BlockEntity implements IEnergyProvider, IEnergyReceiver, WorldlyContainer, MenuProvider, IPersistentNBT {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 4, worldPosition.getY(), worldPosition.getZ() - 4,
                worldPosition.getX() + 5, worldPosition.getY() + 10, worldPosition.getZ() + 5);
    }

    public static final int MODE_INPUT = 0;
    public static final int MODE_BUFFER = 1;
    public static final int MODE_OUTPUT = 2;
    public static final int MODE_NONE = 3;
    public static final int SLOT_DISCHARGE = 0;
    public static final int SLOT_CHARGE = 1;
    public static final int SLOT_COUNT = 2;

    public static final int DATA_POWER = 0;
    public static final int DATA_DELTA = 4;
    public static final int DATA_RED_LOW = 8;
    public static final int DATA_RED_HIGH = 9;
    public static final int DATA_PRIORITY = 10;
    public static final int DATA_COUNT = 11;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    public final BigInteger[] log = new BigInteger[20];
    public BigInteger delta = BigInteger.ZERO;
    public BigInteger power = BigInteger.ZERO;
    public short redLow = 0;
    public short redHigh = 2;
    public ConnectionPriority priority = ConnectionPriority.LOW;
    public byte lastRedstone = 0;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            if (index >= DATA_POWER && index < DATA_POWER + 4) return BatterySync.word(power.longValue(), index - DATA_POWER);
            if (index >= DATA_DELTA && index < DATA_DELTA + 4) return BatterySync.word(delta.longValue(), index - DATA_DELTA);
            return switch (index) {
                case DATA_RED_LOW -> redLow;
                case DATA_RED_HIGH -> redHigh;
                case DATA_PRIORITY -> priority.ordinal();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public BatteryReddEntity(BlockPos pos, BlockState state) {
        super(BatteryRegistration.BATTERY_REDD_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BatteryReddEntity redd) {
        redd.tick();
    }

    /** {@code TileEntityBatteryREDD.updateEntity}, server side, minus the client rotation/audio. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        if (this.priority == null || this.priority.ordinal() == 0 || this.priority.ordinal() == 4) {
            this.priority = ConnectionPriority.LOW;
        }
        BigInteger prevPower = new BigInteger(this.power.toByteArray());

        long toAdd = BatteryEntity.chargeTEFromItems(this.items, SLOT_DISCHARGE, 0L, this.getMaxPower());
        if (toAdd > 0L) this.power = this.power.add(BigInteger.valueOf(toAdd));

        long toRemove = this.getPower() - BatteryEntity.chargeItemsFromTE(this.items, SLOT_CHARGE, this.getPower(), this.getMaxPower());
        if (toRemove > 0L) this.power = this.power.subtract(BigInteger.valueOf(toRemove));

        BigInteger avg = this.power.add(prevPower).divide(BigInteger.TWO);
        this.delta = avg.subtract(this.log[0] == null ? BigInteger.ZERO : this.log[0]);
        for (int i = 1; i < this.log.length; i++) this.log[i - 1] = this.log[i];
        this.log[19] = avg;

        byte comp = this.getComparatorPower();
        if (comp != this.lastRedstone) this.setChanged();
        this.lastRedstone = comp;
    }

    /** {@code TileEntityBatteryREDD.getSpeed}: the rotation speed of the TESR, kept for reference. */
    public float getSpeed() {
        return (float) Math.min(Math.pow(Math.log(this.power.doubleValue() * 0.05D + 1D) * 0.05F, 5D), 15F);
    }

    /// ENERGY ///
    @Override public long getPower() { return this.power.min(BigInteger.valueOf(this.getMaxPower() / 2L)).longValue(); }
    @Override public void setPower(long power) { }
    @Override public long getMaxPower() { return Long.MAX_VALUE / 100L; }

    @Override public void usePower(long power) { this.power = this.power.subtract(BigInteger.valueOf(power)); }

    @Override public long transferPower(long power) {
        this.power = this.power.add(BigInteger.valueOf(power));
        return 0L;
    }

    @Override public long getProviderSpeed() {
        short mode = this.getRelevantMode();
        return mode == MODE_OUTPUT || mode == MODE_BUFFER ? this.getMaxPower() : 0L;
    }

    @Override public long getReceiverSpeed() {
        short mode = this.getRelevantMode();
        return mode == MODE_INPUT || mode == MODE_BUFFER ? this.getMaxPower() : 0L;
    }

    /** {@code TileEntityBatteryBase.getComparatorPower}: rounded fraction, not the +1 battery version. */
    public byte getComparatorPower() {
        double frac = (double) this.getPower() / (double) Math.max(this.getMaxPower(), 1L) * 15D;
        return (byte) Mth.clamp((int) Math.round(frac), 0, 15);
    }

    public short getRelevantMode() {
        if (this.level == null) return this.redLow;
        Direction facing = this.getBlockState().getValue(BatteryMultiblockBlock.FACING);
        for (BlockPos pos : BatteryLayout.ports(BatteryLayout.Kind.REDD, this.worldPosition, facing)) {
            if (this.level.hasNeighborSignal(pos)) return this.redHigh;
        }
        return this.redLow;
    }

    @Override public ConnectionPriority getPriority() { return this.priority; }
    @Override public boolean canConnect(Direction side) { return true; }
    @Override public boolean isLoaded() { return !this.isRemoved() && this.level != null; }

    /// INVENTORY ///
    @Override public Component getDisplayName() { return Component.translatable("container.hbm.batteryREDD"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new BatteryReddMenu(id, inventory, this, this.data);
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
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return stack.getItem() instanceof IBatteryItem; }
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_DISCHARGE, SLOT_CHARGE}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return stack.getItem() instanceof IBatteryItem; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    /// GUI ACTIONS ///
    public void cycleLow() { this.redLow = (short) ((this.redLow + 1) % 4); this.setChanged(); }
    public void cycleHigh() { this.redHigh = (short) ((this.redHigh + 1) % 4); this.setChanged(); }

    public void cyclePriority() {
        int ordinal = this.priority.ordinal() + 1;
        if (ordinal > ConnectionPriority.HIGH.ordinal()) ordinal = ConnectionPriority.LOW.ordinal();
        this.priority = ConnectionPriority.values()[ordinal];
        this.setChanged();
    }

    public void setRedLow(short redLow) { this.redLow = (short) Mth.clamp(redLow, 0, 3); this.setChanged(); }
    public void setRedHigh(short redHigh) { this.redHigh = (short) Mth.clamp(redHigh, 0, 3); this.setChanged(); }
    public void setPriority(ConnectionPriority priority) { this.priority = priority; this.setChanged(); }

    /// NBT ///
    /// PERSISTENT ITEM NBT ///

    /**
     * {@code TileEntityBatteryREDD.writeNBT}: only the BigInteger power (byte array) and the
     * muffled flag are carried; redLow/redHigh/priority are not. The port has no muffler/audio
     * state for this machine, so {@code muffled} is written false and ignored on read.
     */
    @Override public void writePersistentNBT(CompoundTag nbt) {
        CompoundTag data = new CompoundTag();
        data.putByteArray("power", this.power.toByteArray());
        data.putBoolean("muffled", false);
        nbt.put(NBT_PERSISTENT_KEY, data);
    }

    /** {@code TileEntityBatteryREDD.readNBT}; a missing power key keeps the current charge. */
    @Override public void readPersistentNBT(CompoundTag nbt) {
        CompoundTag data = nbt.getCompound(NBT_PERSISTENT_KEY);
        if (data.contains("power")) this.power = new java.math.BigInteger(data.getByteArray("power"));
        if (this.level != null) this.setChanged();
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.power = tag.contains("power") ? new BigInteger(tag.getByteArray("power")) : BigInteger.ZERO;
        this.redLow = tag.getShort("redLow");
        this.redHigh = tag.getShort("redHigh");
        this.lastRedstone = tag.getByte("lastRedstone");
        int ordinal = tag.getByte("priority");
        this.priority = ordinal >= 0 && ordinal < ConnectionPriority.values().length
                ? ConnectionPriority.values()[ordinal] : ConnectionPriority.LOW;
        ContainerHelper.loadAllItems(tag, this.items);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putByteArray("power", this.power.toByteArray());
        tag.putShort("redLow", this.redLow);
        tag.putShort("redHigh", this.redHigh);
        tag.putByte("lastRedstone", this.lastRedstone);
        tag.putByte("priority", (byte) this.priority.ordinal());
        ContainerHelper.saveAllItems(tag, this.items);
    }
}
