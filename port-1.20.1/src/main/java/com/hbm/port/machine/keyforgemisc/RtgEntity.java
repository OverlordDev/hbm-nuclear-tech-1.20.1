package com.hbm.port.machine.keyforgemisc;

import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.config.HbmConfig;
import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.tileport.TilePortShapes;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.slopperradiolysis.RtgPelletItem;
import com.hbm.port.machine.slopperradiolysis.RtgPellets;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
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
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineRTG}.
 *
 * <p>Fifteen pellet slots, no inputs or outputs. Every tick {@code RTGUtil.updateRTGs} sums the
 * heat of the pellets in the slots and decays each of them by one tick, the heat is clamped to
 * {@code heatMax} and {@code heat * 5} HE is added to the 100,000 HE buffer. The original
 * {@code heatMax} is {@code VersatileConfig.rtgDecay() ? 600 : 200}, now read from
 * {@code HbmConfig.rtgDecay()} each tick; {@link #HEAT_MAX} keeps the decay-mode value (600)
 * for the GUI scale.</p>
 *
 * <p>Automation cannot insert or extract anything: the original inherits
 * {@code isItemValidForSlot == false} and overrides {@code canExtractItem == false}, so pellets are
 * a manual GUI-only affair. NBT keeps {@code power} and {@code heat} plus the {@code items} list;
 * the original does not persist anything else. The GUI title is {@code container.rtg}.</p>
 */
public class RtgEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IEnergyProvider, IPortManaged {
    public static final int SLOT_COUNT = 15;
    public static final int[] SLOT_IO = { 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14 };
    /** Decay-mode {@code heatMax}; with RTG decay off the tick clamp is 200 (see {@link #heatMax()}). */
    public static final int HEAT_MAX = 600;
    public static final long POWER_MAX = 100_000L;

    /** {@code TileEntityMachineRTG.heatMax}: {@code VersatileConfig.rtgDecay() ? 600 : 200}. */
    public static int heatMax() { return HbmConfig.rtgDecay() ? 600 : 200; }

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_HEAT = 2;
    public static final int DATA_COUNT = 3;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    public int heat;
    private long power;
    private boolean unloaded;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_POWER_LOW -> ShortSync.low((int) RtgEntity.this.power);
                case DATA_POWER_HIGH -> ShortSync.high((int) RtgEntity.this.power);
                case DATA_HEAT -> RtgEntity.this.heat;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public RtgEntity(BlockPos pos, BlockState state) {
        super(KeyForgeMiscRegistration.MACHINE_RTG_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RtgEntity entity) {
        entity.tick();
    }

    /** {@code setupPowerPorts(getPorts())} group; {@code getPorts()} is {@code TilePortShapes.around}. */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] cachedPorts;

    public PortDef[] getPorts() {
        if (this.cachedPorts == null) this.cachedPorts = TilePortShapes.around(this.worldPosition);
        return this.cachedPorts;
    }

    /** {@code TileEntityMachineRTG.updateEntity}, server branch, in the original order. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;

        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            this.ports.setupPowerPorts(getPorts());
            this.ports.updateAllPorts(serverLevel);
            this.ports.providePower(serverLevel);
        }

        this.heat = RtgPellets.updateRtgs(this.items, SLOT_IO);
        int heatMax = heatMax();
        if (this.heat > heatMax) this.heat = heatMax;

        this.power += this.heat * 5L;
        if (this.power > POWER_MAX) this.power = POWER_MAX;
        this.setChanged();
    }

    /** {@code RTGUtil.hasHeat}: at least one slot holds an undepleted RTG pellet. */
    public boolean hasHeat() {
        for (int slot : SLOT_IO) if (this.items.get(slot).getItem() instanceof RtgPelletItem) return true;
        return false;
    }

    public boolean hasPower() { return this.power > 0; }

    public long getPowerScaled(long scale) { return this.power * scale / POWER_MAX; }
    public int getHeatScaled(int scale) { return this.heat * scale / HEAT_MAX; }

    public ContainerData data() { return this.data; }

    @Override public long getPower() { return this.power; }

    @Override public void setPower(long power) {
        this.power = power;
        this.setChanged();
    }

    @Override public long getMaxPower() { return POWER_MAX; }
    @Override public boolean canConnect(Direction side) { return true; }

    @Override public boolean isLoaded() {
        return !this.unloaded && !this.isRemoved() && this.level != null;
    }

    @Override public void onChunkUnloaded() {
        super.onChunkUnloaded();
        this.unloaded = true;
    }

    @Override public void setRemoved() {
        destroyPorts();
        super.setRemoved();
        this.unloaded = true;
    }

    private void destroyPorts() {
        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) this.ports.destroyAllPorts(serverLevel);
    }

    @Override public void clearRemoved() {
        super.clearRemoved();
        this.unloaded = false;
    }

    @Override public Component getDisplayName() { return Component.translatable("container.rtg"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RtgMenu(id, inventory, this, this.data);
    }

    @Override public int getContainerSize() { return SLOT_COUNT; }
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

    /** {@code TileEntityMachineBase.isItemValidForSlot} returns false for every slot. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }

    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    @Override public int[] getSlotsForFace(Direction side) { return SLOT_IO; }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.items.clear();
        ListTag list = tag.getList("items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("slot") & 0xFF;
            if (slot < SLOT_COUNT) this.items.set(slot, ItemStack.of(entry));
        }
        this.power = tag.getLong("power");
        this.heat = tag.getInt("heat");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag list = new ListTag();
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (this.items.get(i).isEmpty()) continue;
            CompoundTag entry = new CompoundTag();
            entry.putByte("slot", (byte) i);
            this.items.get(i).save(entry);
            list.add(entry);
        }
        tag.put("items", list);
        tag.putLong("power", this.power);
        tag.putInt("heat", this.heat);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!this.remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) return this.handlers[side.ordinal()].cast();
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        this.handlers = SidedInvWrapper.create(this, Direction.values());
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<IItemHandlerModifiable> handler : this.handlers) handler.invalidate();
    }
}
