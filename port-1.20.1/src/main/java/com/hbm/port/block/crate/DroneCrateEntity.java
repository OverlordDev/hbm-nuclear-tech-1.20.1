package com.hbm.port.block.crate;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.block.drone.DroneLinkable;
import com.hbm.port.entity.drone.EntityDeliveryDrone;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.sound.HbmSounds;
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
import net.minecraft.world.phys.AABB;

/**
 * Port of {@code TileEntityDroneCrate}: 18 item slots, one fluid identifier slot, a 64,000 mB tank,
 * a link target ({@code pos} int array, default -1/-1/-1) and the original item/fluid mode flags.
 * The tank takes its type from slot 18 every tick, exactly like {@code FluidTank.setType(18, slots)}.
 * Implements the transport link endpoint contract for the drone linker, and drives delivery
 * drones hovering over the crate (load/unload by mode), exactly like the original update loop.
 */
public final class DroneCrateEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, DroneLinkable, IFluidCopiable{
    /** {@code new TileEntityDroneCrate(): super(19)}. */
    public static final int SLOTS = 19;
    /** {@code new FluidTank(Fluids.NONE, 64_000)}. */
    public static final int CAPACITY = 64_000;
    public static final int DATA_COUNT = 6;
    public static final int DATA_TYPE = 0;
    public static final int DATA_MODE = 1;
    public static final int DATA_FILL_LOW = 2;
    public static final int DATA_FILL_HIGH = 3;
    public static final int DATA_FLUID = 4;
    public static final int DATA_COLOR = 5;
    private static final int[] FACE_SLOTS = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17};

    public final HbmFluidTank tank = new HbmFluidTank(HbmFluids.NONE, CAPACITY);
    private final HbmFluidTank[] tanks = {tank};
    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    public int nextX = -1;
    public int nextY = -1;
    public int nextZ = -1;
    public boolean sendingMode = false;
    public boolean itemType = true;
    private String customName;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_TYPE -> itemType ? 1 : 0;
                case DATA_MODE -> sendingMode ? 1 : 0;
                case DATA_FILL_LOW -> tank.getFill() & 0xFFFF;
                case DATA_FILL_HIGH -> tank.getFill() >>> 16;
                case DATA_FLUID -> tank.getTankType().getId();
                case DATA_COLOR -> tank.getTankType().getColor();
                default -> 0;
            };
        }

        @Override public void set(int index, int value) { }

        @Override public int getCount() {
            return DATA_COUNT;
        }
    };

    DroneCrateEntity(BlockPos pos, BlockState state) {
        super(Crate2Registration.DRONE_ENTITY.get(), pos, state);
    }

    ContainerData data() {
        return data;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, DroneCrateEntity crate) {
        crate.tick();
    }

    /** Server-side {@code TileEntityDroneCrate.updateEntity}, including the drone drive loop. */
    void tick() {
        ItemStack identifier = items.get(18);
        if (identifier.getItem() instanceof ItemFluidIdentifier) {
            HbmFluid type = ItemFluidIdentifier.getPrimary(identifier);
            if (tank.getTankType() != type) {
                tank.setTankType(type);
                setChanged();
            }
        }
        if (nextY != -1 && level != null) {
            for (EntityDeliveryDrone drone : level.getEntitiesOfClass(EntityDeliveryDrone.class, new AABB(getPoint()))) {
                if (drone.getDeltaMovement().length() < 0.05D) {
                    drone.setTarget(nextX + 0.5D, nextY, nextZ + 0.5D);
                    if (sendingMode && itemType) loadItems(drone);
                    if (!sendingMode && itemType) unloadItems(drone);
                    if (sendingMode && !itemType) loadFluid(drone);
                    if (!sendingMode && !itemType) unloadFluid(drone);
                }
            }
        }
    }

    private void sound() {
        HbmSounds.play(level, worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D,
                worldPosition.getZ() + 0.5D, "item.unpack", 0.5F, 0.75F);
    }

    /** Original {@code loadItems}: copies slots 0..17 into an empty drone, no merging. */
    private void loadItems(EntityDeliveryDrone drone) {
        if (drone.getAppearance() != 0) return;
        boolean loaded = false;
        for (int i = 0; i < 18; i++) {
            if (!items.get(i).isEmpty()) {
                loaded = true;
                drone.setItem(i, items.get(i).copy());
                items.set(i, ItemStack.EMPTY);
            }
        }
        if (loaded) {
            setChanged();
            drone.setAppearance(1);
            sound();
        }
    }

    /** Original {@code unloadItems}: per-slot copies into empty crate slots, no merging. */
    private void unloadItems(EntityDeliveryDrone drone) {
        if (drone.getAppearance() != 1) return;
        boolean emptied = true;
        for (int i = 0; i < 18; i++) {
            ItemStack droneSlot = drone.getItem(i);
            if (items.get(i).isEmpty() && !droneSlot.isEmpty()) {
                items.set(i, droneSlot.copy());
                drone.setItem(i, ItemStack.EMPTY);
            } else if (!items.get(i).isEmpty() && !droneSlot.isEmpty()) {
                emptied = false;
            }
        }
        setChanged();
        if (emptied) {
            drone.setAppearance(0);
            sound();
        }
    }

    /** Original {@code loadFluid}: the whole tank fill rides on an empty drone. */
    private void loadFluid(EntityDeliveryDrone drone) {
        if (drone.getAppearance() != 0) return;
        if (tank.getFill() > 0) {
            drone.fluidType = tank.getTankType();
            drone.fluidAmount = tank.getFill();
            tank.setFill(0);
            drone.setAppearance(2);
            sound();
            setChanged();
        }
    }

    /** Original {@code unloadFluid}: same-type unload, excess stays on the drone. */
    private void unloadFluid(EntityDeliveryDrone drone) {
        if (drone.getAppearance() != 2) return;
        if (drone.fluidAmount > 0 && drone.fluidType == tank.getTankType()) {
            if (drone.fluidAmount + tank.getFill() <= tank.getMaxFill()) {
                tank.setFill(tank.getFill() + drone.fluidAmount);
                drone.fluidAmount = 0;
                drone.fluidType = HbmFluids.NONE;
                drone.setAppearance(0);
            } else {
                int overshoot = drone.fluidAmount + tank.getFill() - tank.getMaxFill();
                tank.setFill(tank.getMaxFill());
                drone.fluidAmount = overshoot;
            }
            sound();
            setChanged();
        }
    }

    boolean hasCustomName() {
        return customName != null && !customName.isEmpty();
    }

    void setCustomName(String name) {
        customName = name;
        setChanged();
    }

    /// DRONE LINK ENDPOINT ///

    /** {@code TileEntityDroneCrate.getPoint()}: the block above the crate. */
    @Override public BlockPos getPoint() {
        return new BlockPos(worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ());
    }

    /** {@code TileEntityDroneCrate.setNextTarget}: stores the waypoint the drones fly to. */
    @Override public void setNextTarget(int x, int y, int z) {
        nextX = x;
        nextY = y;
        nextZ = z;
        setChanged();
    }

    public void toggleType() {
        itemType = !itemType;
        setChanged();
    }

    public void toggleMode() {
        sendingMode = !sendingMode;
        setChanged();
    }

    /// FLUID NETWORK ///

    @Override public HbmFluidTank[] getAllTanks() { return tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return tanks; }

    @Override
    public boolean canConnect(HbmFluid type, Direction side) {
        return side != null && type == tank.getTankType();
    }

    @Override
    public long getDemand(HbmFluid type, int pressure) {
        if (sendingMode || tank.getTankType() != type || tank.getPressure() != pressure) return 0;
        return tank.getMaxFill() - tank.getFill();
    }

    @Override
    public long getFluidAvailable(HbmFluid type, int pressure) {
        if (!sendingMode || tank.getTankType() != type || tank.getPressure() != pressure) return 0;
        return tank.getFill();
    }

    @Override public long getProviderSpeed(HbmFluid type, int pressure) { return sendingMode ? 1_000_000_000L : 0; }
    @Override public long getReceiverSpeed(HbmFluid type, int pressure) { return sendingMode ? 0 : 1_000_000_000L; }
    @Override public boolean isLoaded() { return !isRemoved() && level != null; }

    /// INVENTORY ///

    @Override
    public Component getDisplayName() {
        return hasCustomName() ? Component.literal(customName) : Component.translatable("container.hbm.droneCrate");
    }

    @Override
    @Nullable
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new DroneCrateMenu(id, inventory, this, data);
    }

    @Override public int getContainerSize() { return SLOTS; }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(items, slot, count);
        if (!result.isEmpty()) setChanged();
        return result;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        setChanged();
    }

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }

    @Override
    public void clearContent() {
        for (int i = 0; i < SLOTS; i++) items.set(i, ItemStack.EMPTY);
        setChanged();
    }

    @Override public int[] getSlotsForFace(Direction side) { return FACE_SLOTS; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return true; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return true; }

    /// NBT ///

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag list = new ListTag();
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if (stack.isEmpty()) continue;
            CompoundTag entry = stack.save(new CompoundTag());
            entry.putByte("slot", (byte) i);
            list.add(entry);
        }
        tag.put("items", list);
        if (customName != null) tag.putString("name", customName);
        tag.putIntArray("pos", new int[] {nextX, nextY, nextZ});
        tag.putBoolean("mode", sendingMode);
        tag.putBoolean("type", itemType);
        tank.writeToNBT(tag, "t");
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < SLOTS; i++) items.set(i, ItemStack.EMPTY);
        ListTag list = tag.getList("items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("slot");
            if (slot >= 0 && slot < SLOTS) items.set(slot, ItemStack.of(entry));
        }
        customName = tag.contains("name") ? tag.getString("name") : null;
        int[] pos = tag.getIntArray("pos");
        if (pos.length >= 3) {
            nextX = pos[0];
            nextY = pos[1];
            nextZ = pos[2];
        }
        sendingMode = tag.getBoolean("mode");
        itemType = tag.getBoolean("type");
        tank.readFromNBT(tag, "t");
    }
}
