package com.hbm.port.machine.battery;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.item.battery.ItemBatterySc;
import com.hbm.port.weapon.grenade.GrenadeExplosion;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.tileentity.machine.storage.TileEntityBatterySocket}: a single battery item
 * acts as the buffer, so capacity and both transfer rates come from the item's
 * {@link IBatteryItem} values, exactly like the original.
 *
 * <p>The value contract: {@code getPower()} is the item charge, multiplied by the fluctuating
 * {@code scPowerMult} while a self-charging battery is loaded; {@code getMaxPower()} is the item's
 * {@code getMaxCharge}. Provider speed is the item discharge rate in modes 2/1, receiver speed its
 * charge rate in modes 0/1, and the modes/priority are the shared {@code TileEntityBatteryBase}
 * values ({@code redLow = 0}, {@code redHigh = 2}, LOW).</p>
 *
 * <p>A loaded self-charging battery reproduces the original discharge timer: 1200..3600 ticks,
 * a 15-block target scan and a 5-block electric explosion. The original fired an
 * {@code EntityBulletBeamBase} per target for 50 damage; the port applies that damage directly and
 * then runs the same {@code ExplosionVNT(5F)} entity processor through
 * {@link GrenadeExplosion} (no block destruction, exactly like the original without a block
 * allocator).</p>
 */
public class BatterySocketEntity extends BlockEntity implements IEnergyProvider, IEnergyReceiver, WorldlyContainer, MenuProvider {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 1, worldPosition.getY(), worldPosition.getZ() - 1,
                worldPosition.getX() + 2, worldPosition.getY() + 2, worldPosition.getZ() + 2);
    }

    public static final int MODE_INPUT = 0;
    public static final int MODE_BUFFER = 1;
    public static final int MODE_OUTPUT = 2;
    public static final int MODE_NONE = 3;
    public static final int SLOT_BATTERY = 0;

    public static final int DATA_POWER = 0;
    public static final int DATA_MAX = 4;
    public static final int DATA_DELTA = 8;
    public static final int DATA_RED_LOW = 12;
    public static final int DATA_RED_HIGH = 13;
    public static final int DATA_PRIORITY = 14;
    public static final int DATA_BATTERY = 15;
    public static final int DATA_COUNT = 16;

    private static final double DISCHARGE_RANGE = 15D;

    private final NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
    public final long[] log = new long[20];
    public long delta;
    public long syncPower;
    public long syncMaxPower;
    public int damageTimer;
    public int damageTarget;
    public double scPowerMult = 1D;
    public short redLow = 0;
    public short redHigh = 2;
    public ConnectionPriority priority = ConnectionPriority.LOW;
    public byte lastRedstone = 0;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            if (index >= DATA_POWER && index < DATA_POWER + 4) return BatterySync.word(getPower(), index - DATA_POWER);
            if (index >= DATA_MAX && index < DATA_MAX + 4) return BatterySync.word(getMaxPower(), index - DATA_MAX);
            if (index >= DATA_DELTA && index < DATA_DELTA + 4) return BatterySync.word(delta, index - DATA_DELTA);
            return switch (index) {
                case DATA_RED_LOW -> redLow;
                case DATA_RED_HIGH -> redHigh;
                case DATA_PRIORITY -> priority.ordinal();
                case DATA_BATTERY -> items.get(SLOT_BATTERY).isEmpty() ? 0 : 1;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public BatterySocketEntity(BlockPos pos, BlockState state) {
        super(BatteryRegistration.BATTERY_SOCKET_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BatterySocketEntity socket) {
        socket.tick();
    }

    /** {@code TileEntityBatterySocket.updateEntity}, server side. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        if (this.priority == null || this.priority.ordinal() == 0 || this.priority.ordinal() == 4) {
            this.priority = ConnectionPriority.LOW;
        }
        long prevPower = this.getPower();

        if (this.hasSCLoaded()) {
            if (this.damageTarget == 0) this.pickNewSCTarget();
            this.damageTimer++;
            if (this.damageTimer >= this.damageTarget) this.discharge();
            this.fluctuate();
        }

        long avg = (this.getPower() + prevPower) / 2L;
        this.delta = avg - this.log[0];
        for (int i = 1; i < this.log.length; i++) this.log[i - 1] = this.log[i];
        this.log[19] = avg;

        byte comp = this.getComparatorPower();
        if (comp != this.lastRedstone) this.setChanged();
        this.lastRedstone = comp;
    }

    public boolean hasSCLoaded() {
        ItemStack stack = this.items.get(SLOT_BATTERY);
        return !stack.isEmpty() && stack.getItem() instanceof ItemBatterySc battery && !battery.empty();
    }

    protected void pickNewSCTarget() {
        this.damageTimer = 0;
        this.damageTarget = 1200 + this.level.random.nextInt(2400);
        this.setChanged();
    }

    /** {@code TileEntityBatterySocket.discharge}: electric blast plus the 50-damage beam hit. */
    protected void discharge() {
        this.pickNewSCTarget();
        double x = this.worldPosition.getX() + 0.5D;
        double y = this.worldPosition.getY() + 1D;
        double z = this.worldPosition.getZ() + 0.5D;

        AABB box = new AABB(x - DISCHARGE_RANGE, y - DISCHARGE_RANGE, z - DISCHARGE_RANGE,
                x + DISCHARGE_RANGE, y + DISCHARGE_RANGE, z + DISCHARGE_RANGE);
        List<LivingEntity> targets = new java.util.ArrayList<>(this.level.getEntitiesOfClass(LivingEntity.class, box));
        for (int i = targets.size() - 1; i > 0; i--) {
            int j = this.level.random.nextInt(i + 1);
            LivingEntity swap = targets.get(i);
            targets.set(i, targets.get(j));
            targets.set(j, swap);
        }
        for (LivingEntity target : targets) {
            if (target.position().distanceTo(new Vec3(x, y, z)) > DISCHARGE_RANGE) continue;
            target.hurt(this.level.damageSources().lightningBolt(), 50F);
        }

        GrenadeExplosion.explode(this.level, null,
                x + this.level.random.nextGaussian() * 0.5D,
                y + this.level.random.nextGaussian() * 0.5D,
                z + this.level.random.nextGaussian() * 0.5D, 5F, 20F);
    }

    protected void fluctuate() {
        double steppy = 1D / 100D;
        this.scPowerMult += steppy * (this.level.random.nextDouble() * 2D - 1D);
        this.scPowerMult = Mth.clamp(this.scPowerMult, 0.1D, 1D);
    }

    /// ENERGY ///
    @Override public long getPower() {
        long power = powerFromStack(this.items.get(SLOT_BATTERY));
        if (this.hasSCLoaded()) power = (long) (power * this.scPowerMult);
        return power;
    }

    @Override public long getMaxPower() { return maxPowerFromStack(this.items.get(SLOT_BATTERY)); }

    @Override public void setPower(long power) {
        ItemStack stack = this.items.get(SLOT_BATTERY);
        if (!stack.isEmpty() && stack.getItem() instanceof IBatteryItem battery) battery.setCharge(stack, power);
    }

    public static long powerFromStack(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof IBatteryItem battery ? battery.getCharge(stack) : 0L;
    }

    public static long maxPowerFromStack(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof IBatteryItem battery ? battery.getMaxCharge(stack) : 0L;
    }

    @Override public long getProviderSpeed() {
        ItemStack stack = this.items.get(SLOT_BATTERY);
        if (stack.isEmpty() || !(stack.getItem() instanceof IBatteryItem battery)) return 0L;
        short mode = this.getRelevantMode();
        return mode == MODE_OUTPUT || mode == MODE_BUFFER ? battery.getDischargeRate(stack) : 0L;
    }

    @Override public long getReceiverSpeed() {
        ItemStack stack = this.items.get(SLOT_BATTERY);
        if (stack.isEmpty() || !(stack.getItem() instanceof IBatteryItem battery)) return 0L;
        short mode = this.getRelevantMode();
        return mode == MODE_INPUT || mode == MODE_BUFFER ? battery.getChargeRate(stack) : 0L;
    }

    /** {@code TileEntityBatteryBase.getComparatorPower}: rounded, not the battery's +1 version. */
    public byte getComparatorPower() {
        double frac = (double) this.getPower() / (double) Math.max(this.getMaxPower(), 1L) * 15D;
        return (byte) Mth.clamp((int) Math.round(frac), 0, 15);
    }

    /** {@code getRelevantMode}: any of the original port cells powered selects {@code redHigh}. */
    public short getRelevantMode() {
        if (this.level == null) return this.redLow;
        Direction facing = this.getBlockState().getValue(BatteryMultiblockBlock.FACING);
        for (BlockPos pos : BatteryLayout.ports(BatteryLayout.Kind.SOCKET, this.worldPosition, facing)) {
            if (this.level.hasNeighborSignal(pos)) return this.redHigh;
        }
        return this.redLow;
    }

    @Override public ConnectionPriority getPriority() { return this.priority; }
    @Override public boolean canConnect(Direction side) { return true; }
    @Override public boolean isLoaded() { return !this.isRemoved() && this.level != null; }

    /// INVENTORY ///
    @Override public Component getDisplayName() { return Component.translatable("container.hbm.batterySocket"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new BatterySocketMenu(id, inventory, this, this.data);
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
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_BATTERY}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return this.canPlaceItem(slot, stack); }

    /** {@code canExtractItem}: mode 2 removes empty batteries, mode 0 removes full ones. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        if (stack.getItem() instanceof IBatteryItem battery) {
            short mode = this.getRelevantMode();
            if (mode == MODE_OUTPUT && battery.getCharge(stack) == 0) return true;
            if (mode == MODE_INPUT && battery.getCharge(stack) == battery.getMaxCharge(stack)) return true;
        }
        return false;
    }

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
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.redLow = tag.getShort("redLow");
        this.redHigh = tag.getShort("redHigh");
        this.lastRedstone = tag.getByte("lastRedstone");
        int ordinal = tag.getByte("priority");
        this.priority = ordinal >= 0 && ordinal < ConnectionPriority.values().length
                ? ConnectionPriority.values()[ordinal] : ConnectionPriority.LOW;
        this.damageTimer = tag.getInt("damageTimer");
        this.damageTarget = tag.getInt("damageTarget");
        this.scPowerMult = tag.contains("scPowerMult") ? tag.getDouble("scPowerMult") : 1D;
        ContainerHelper.loadAllItems(tag, this.items);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putShort("redLow", this.redLow);
        tag.putShort("redHigh", this.redHigh);
        tag.putByte("lastRedstone", this.lastRedstone);
        tag.putByte("priority", (byte) this.priority.ordinal());
        tag.putInt("damageTimer", this.damageTimer);
        tag.putInt("damageTarget", this.damageTarget);
        tag.putDouble("scPowerMult", this.scPowerMult);
        ContainerHelper.saveAllItems(tag, this.items);
    }
}
