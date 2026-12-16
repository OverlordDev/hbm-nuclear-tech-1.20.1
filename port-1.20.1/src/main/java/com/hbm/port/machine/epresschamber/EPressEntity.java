package com.hbm.port.machine.epresschamber;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import java.util.List;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.item.ItemStamp;
import com.hbm.port.item.battery.ItemBatteryCreative;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.press.PressRecipes;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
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
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code TileEntityMachineEPress}.
 *
 * <p>Values are the original ones: {@code maxPower = 50,000}, {@code maxPress = 200}, 100 HE per
 * active tick, {@code press += 45 * (1 + speed / 4)} while pressing and
 * {@code press -= 20 * (1 + speed / 4)} while retracting, with {@code delay = 5 - speed + 1} after
 * each stroke. {@code speed} is {@code 1 + UpgradeManagerNT.getLevel(SPEED)} counted from the single
 * upgrade slot, exactly the {@code upgradeManager.checkSlots(this, slots, 4, 4)} call. The four
 * slots are battery, stamp, input, output and upgrade, and the recipes are the original
 * {@link PressRecipes} table the burner press already uses.</p>
 *
 * <p>Deviations, all documented in {@code merge/epresschamber/NOTES.md}: the pressing sound
 * {@code hbm:block.pressOperate} and the TESR press head are not ported, the original
 * {@code networkPackNT(50)} becomes a block update when the synced values change, and the original
 * {@code readFromNBT} quirk of reading the long {@code power} with {@code getInteger} is kept
 * verbatim (it is lossless below the 50,000 buffer).</p>
 */
public class EPressEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IEnergyReceiver, IUpgradeInfoProvider {
    /** {@code maxPower}. */
    public static final long MAX_POWER = 50_000L;
    /** {@code maxPress}. */
    public static final int MAX_PRESS = 200;
    /** The original subtracts a flat 100 HE per active tick. */
    public static final int POWER_PER_TICK = 100;

    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_STAMP = 1;
    public static final int SLOT_INPUT = 2;
    public static final int SLOT_OUTPUT = 3;
    public static final int SLOT_UPGRADE = 4;
    /** {@code super(5)}. */
    public static final int INVENTORY_SIZE = 5;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_PRESS = 2;
    public static final int DATA_COUNT = 3;

    public long power;
    public int press;
    public double renderPress;
    public double lastPress;
    private int syncPress;
    private int turnProgress;
    public boolean isRetracting;
    private int delay;
    private CompoundTag lastSync;
    private int syncTimer;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private LazyOptional<IItemHandlerModifiable>[] handlers =
            SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_POWER_LOW -> ShortSync.low((int) Math.min(power, Integer.MAX_VALUE));
                case DATA_POWER_HIGH -> ShortSync.high((int) Math.min(power, Integer.MAX_VALUE));
                case DATA_PRESS -> press;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public EPressEntity(BlockPos pos, BlockState state) {
        super(EPressChamberRegistration.EPRESS_ENTITY.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, EPressEntity press) {
        if (level.isClientSide) press.clientTick();
        else press.serverTick();
    }

    /** {@code updateEntity}, server side, minus the port and sound code. */
    public void serverTick() {
        int oldPress = this.press;
        boolean oldRetracting = this.isRetracting;
        long oldPower = this.power;

        this.power = this.chargeFromItems();
        boolean canProcess = this.canProcess();

        if ((canProcess || this.isRetracting || this.delay > 0) && this.power >= POWER_PER_TICK) {
            this.power -= POWER_PER_TICK;

            if (this.delay <= 0) {
                int speed = 1 + this.upgradeLevel(UpgradeType.SPEED);
                int stampSpeed = this.isRetracting ? 20 : 45;
                stampSpeed *= 1D + (double) speed / 4D;

                if (this.isRetracting) {
                    this.press -= stampSpeed;
                    if (this.press <= 0) {
                        this.isRetracting = false;
                        this.delay = 5 - speed + 1;
                    }
                } else if (canProcess) {
                    this.press += stampSpeed;
                    if (this.press >= MAX_PRESS) this.completeOperation(speed);
                } else if (this.press > 0) {
                    this.isRetracting = true;
                }
            } else {
                this.delay--;
            }
        }

        if (oldPress != this.press || oldRetracting != this.isRetracting || oldPower != this.power) this.setChanged();
        this.sendSync();
    }

    /** The stroke that reached {@code maxPress}: output, input consumption and stamp wear. */
    private void completeOperation(int speed) {
        ItemStack output = PressRecipes.getOutput(this.items.get(SLOT_INPUT), this.items.get(SLOT_STAMP));
        if (!output.isEmpty()) {
            ItemStack outputSlot = this.items.get(SLOT_OUTPUT);
            if (outputSlot.isEmpty()) this.items.set(SLOT_OUTPUT, output.copy());
            else outputSlot.grow(output.getCount());

            ItemStack input = this.items.get(SLOT_INPUT);
            input.shrink(1);
            if (input.isEmpty()) this.items.set(SLOT_INPUT, ItemStack.EMPTY);

            ItemStack stamp = this.items.get(SLOT_STAMP);
            if (stamp.getMaxDamage() != 0) {
                stamp.setDamageValue(stamp.getDamageValue() + 1);
                if (stamp.getDamageValue() >= stamp.getMaxDamage()) this.items.set(SLOT_STAMP, ItemStack.EMPTY);
            }
        }

        this.isRetracting = true;
        this.delay = 5 - speed + 1;
        this.setChanged();
    }

    /** Approach-based interpolation of the original client branch. */
    private void clientTick() {
        this.lastPress = this.renderPress;

        if (this.turnProgress > 0) {
            this.renderPress = this.renderPress + (this.syncPress - this.renderPress) / (double) this.turnProgress;
            --this.turnProgress;
        } else {
            this.renderPress = this.syncPress;
        }
    }

    /** {@code canProcess}. */
    public boolean canProcess() {
        if (this.power < POWER_PER_TICK) return false;
        if (this.items.get(SLOT_STAMP).isEmpty() || this.items.get(SLOT_INPUT).isEmpty()) return false;

        ItemStack output = PressRecipes.getOutput(this.items.get(SLOT_INPUT), this.items.get(SLOT_STAMP));
        if (output.isEmpty()) return false;

        ItemStack outputSlot = this.items.get(SLOT_OUTPUT);
        if (outputSlot.isEmpty()) return true;
        return outputSlot.getCount() + output.getCount() <= outputSlot.getMaxStackSize()
                && outputSlot.getItem() == output.getItem()
                && outputSlot.getDamageValue() == output.getDamageValue();
    }

    /** {@code UpgradeManagerNT.checkSlots(this, slots, 4, 4)} + {@code getLevel}: capped at 3. */
    public int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE, SLOT_UPGRADE);
        return this.upgradeManager.getLevel(type);
    }

    /** {@code Library.chargeTEFromItems(slots, 0, power, maxPower)}. */
    private long chargeFromItems() {
        ItemStack stack = this.items.get(SLOT_BATTERY);
        if (stack.isEmpty()) return this.power;
        if (stack.getItem() instanceof ItemBatteryCreative) return MAX_POWER;
        if (stack.getItem() instanceof IBatteryItem battery) {
            long batCharge = battery.getCharge(stack);
            long batRate = battery.getDischargeRate(stack);
            long toDischarge = Math.min(Math.min(MAX_POWER - this.power, batRate), batCharge);
            battery.dischargeBattery(stack, toDischarge);
            return this.power + toDischarge;
        }
        return this.power;
    }

    private void sendSync() {
        this.syncTimer++;
        CompoundTag tag = this.makeSyncTag();
        if (!tag.equals(this.lastSync) || this.syncTimer >= 20) {
            this.lastSync = tag;
            this.syncTimer = 0;
            if (this.level != null) {
                this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
            }
        }
    }

    private CompoundTag makeSyncTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("press", this.press);
        tag.putLong("power", this.power);
        return tag;
    }

    private void applySync(CompoundTag tag) {
        this.press = tag.getInt("press");
        this.syncPress = tag.getInt("press");
        this.turnProgress = 2;
    }

    public ContainerData data() { return this.data; }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.epress"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new EPressMenu(id, inventory, this, this.data);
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

    @Override public boolean stillValid(Player player) { return net.minecraft.world.Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    /** {@code isItemValidForSlot}: stamps only in slot 1, everything else only in slot 2. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (stack.getItem() instanceof ItemStamp) return slot == SLOT_STAMP;
        return slot == SLOT_INPUT;
    }

    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_STAMP, SLOT_INPUT, SLOT_OUTPUT}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return this.canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == SLOT_OUTPUT; }

    /// ENERGY ///

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = Math.max(0L, Math.min(power, MAX_POWER)); }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public boolean isLoaded() { return !this.isRemoved() && this.level != null; }

    /// NBT AND SYNC ///

    /** Original keys: {@code press}, {@code power} and {@code ret}. */
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.press = tag.getInt("press");
        this.power = tag.getInt("power");
        this.isRetracting = tag.getBoolean("ret");
        if (this.level != null && this.level.isClientSide) {
            this.syncPress = this.press;
            this.turnProgress = 2;
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putInt("press", this.press);
        tag.putLong("power", this.power);
        tag.putBoolean("ret", this.isRetracting);
    }

    @Override public CompoundTag getUpdateTag() { return this.makeSyncTag(); }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        CompoundTag tag = packet.getTag();
        if (tag != null) this.applySync(tag);
    }

    @Override public void handleUpdateTag(CompoundTag tag) { this.applySync(tag); }

    @Override public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition.getX(), this.worldPosition.getY(), this.worldPosition.getZ(),
                this.worldPosition.getX() + 1, this.worldPosition.getY() + 3, this.worldPosition.getZ() + 1);
    }

    /// CAPABILITIES ///

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!this.remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) {
            return this.handlers[side == Direction.UP ? 0 : side == Direction.DOWN ? 1 : 2].cast();
        }
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        this.handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<IItemHandlerModifiable> handler : this.handlers) handler.invalidate();
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_epress"));
        if (type == UpgradeType.SPEED) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "-" + (50 * level / 3) + "%"));
        }
    }

    @Override public HashMap<UpgradeType, Integer> getValidUpgrades() {
        HashMap<UpgradeType, Integer> upgrades = new HashMap<>();
        upgrades.put(UpgradeType.SPEED, 3);
        return upgrades;
    }

}
