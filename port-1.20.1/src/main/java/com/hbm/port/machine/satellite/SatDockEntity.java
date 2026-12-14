package com.hbm.port.machine.satellite;

import com.hbm.port.machine.ShortSync;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineSatDock}, the cargo landing pad.
 *
 * <p>Sixteen slots: 0..14 are the cargo storage (take-only in the GUI, exactly like
 * {@code SlotTakeOnly}) and slot 15 only accepts the satellite ID chip. Twenty times per second
 * the dock looks the chip's frequency up in the orbit registry and lets the satellite request its
 * items, with the original phase offset {@code totalWorldTime + BlockPos.getIdentity(x, y, z)}.
 * {@link #launchSatellite(ItemStack)} is the port's stand-in for the Soyuz rocket's satellite mode
 * (the rocket is not in this slice): it orbits a satellite stack under its own frequency at the
 * dock position through {@link SatelliteRegistry#orbit}.</p>
 *
 * <p>The cargo delivery pod of {@code SatelliteBase.tryRequestItems} is ported as
 * {@link SatelliteCargoPodEntity}: a miner that has filled its requestable slots spawns the pod,
 * the pod descends from y 300, brakes, waits the original 100 ticks and unloads into slots 0..14
 * of this dock. {@link #sendCommand(String...)} and
 * {@link #coordinateAction(Player, int, int, int)} are the ported satellite terminal: the original
 * input was the unported {@code TileEntityMachineSatLink} RoR functions, so the dock forwards the
 * original command strings and coordinate clicks through {@link SatelliteControl}.</p>
 */
public class SatDockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    public static final int SLOT_COUNT = 16;
    public static final int STORAGE_SLOTS = 15;
    public static final int SLOT_CHIP = 15;
    /** {@code access}, the slots a hopper may use. */
    public static final int[] ACCESSIBLE_SLOTS = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14};

    public static final int DATA_FREQ_LOW = 0;
    public static final int DATA_FREQ_HIGH = 1;
    public static final int DATA_LINKED = 2;
    public static final int DATA_COUNT = 3;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            int freq = SatChip.frequency(items.get(SLOT_CHIP));
            return switch (index) {
                case DATA_FREQ_LOW -> ShortSync.low(freq);
                case DATA_FREQ_HIGH -> ShortSync.high(freq);
                case DATA_LINKED -> linkedSatellite() != null ? 1 : 0;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public SatDockEntity(BlockPos pos, BlockState state) {
        super(SatelliteRegistration.SAT_DOCK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SatDockEntity dock) {
        dock.tick();
    }

    /** {@code TileEntityMachineSatDock.updateEntity}. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        long time = this.level.getGameTime() + this.worldPosition.asLong();
        ItemStack chip = this.items.get(SLOT_CHIP);
        if (time % 20L != 0L || !chip.is(SatelliteRegistration.SAT_CHIP.get())) return;

        SatelliteBase satellite = this.linkedSatellite();
        if (satellite != null) satellite.tryRequestItems(this.level, this.worldPosition);
    }

    /** The satellite the chip in slot 15 points at, or null. */
    @Nullable
    public SatelliteBase linkedSatellite() {
        if (this.level == null) return null;
        ItemStack chip = this.items.get(SLOT_CHIP);
        if (!chip.is(SatelliteRegistration.SAT_CHIP.get())) return null;
        return SatelliteSavedData.get(this.level).getSatFromFreq(SatChip.frequency(chip));
    }

    /** Chip frequency of slot 15, 0 without a chip. */
    public int frequency() {
        return this.items.get(SLOT_CHIP).is(SatelliteRegistration.SAT_CHIP.get())
                ? SatChip.frequency(this.items.get(SLOT_CHIP)) : 0;
    }

    /**
     * Orbits a satellite stack at this dock. Returns the satellite, or null when the stack launches
     * nothing; an occupied frequency receives the stack as a part instead.
     */
    @Nullable
    public SatelliteBase launchSatellite(ItemStack stack) {
        if (this.level == null || this.level.isClientSide || stack.isEmpty()) return null;
        return SatelliteRegistry.orbit(this.level, stack, SatChip.frequency(stack),
                this.worldPosition.getX(), this.worldPosition.getY(), this.worldPosition.getZ());
    }

    /**
     * Server-authoritative satellite command over this dock's chip frequency. The original input was
     * the unported {@code TileEntityMachineSatLink} RoR {@code tx}/{@code txrx} function and its
     * OpenComputers callbacks; this dock is the ported terminal and forwards the original command
     * strings ({@code fire}, {@code canfire}, {@code survey}, ...) through
     * {@link SatelliteControl#command(net.minecraft.world.level.Level, SatelliteBase, String...)}.
     */
    public boolean sendCommand(String... command) {
        return SatelliteControl.command(this.level, this.linkedSatellite(), command);
    }

    /** Server-authoritative coordinate click for the linked satellite, the designator path. */
    public boolean coordinateAction(Player player, int x, int y, int z) {
        return SatelliteControl.coordinateAction(this.level, this.linkedSatellite(), player, x, y, z);
    }

    public ContainerData data() { return this.data; }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.sat_dock"); }

    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new SatDockMenu(id, inventory, this, this.data);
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

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == SLOT_CHIP && stack.is(SatelliteRegistration.SAT_CHIP.get());
    }

    @Override public int[] getSlotsForFace(Direction side) { return ACCESSIBLE_SLOTS; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return true; }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
    }

    @Override public void onChunkUnloaded() { this.loaded = false; super.onChunkUnloaded(); }
    @Override public void setRemoved() { this.loaded = false; super.setRemoved(); }
    @Override public void reviveCaps() { super.reviveCaps(); this.loaded = true; }

    public List<ItemStack> cargo() {
        return this.items.subList(0, STORAGE_SLOTS);
    }
}
