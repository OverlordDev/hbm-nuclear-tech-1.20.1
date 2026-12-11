package com.hbm.port.machine.centrifuge;

import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.machine.ShortSync;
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
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code TileEntityMachineCentrifuge}. Slots: 0 input, 1 battery (inert until
 * IBatteryItem exists), 2-5 outputs, 6-7 upgrades (inert until the upgrade system exists).
 * The processing values, the canProcess output-fit rule, the power consumption order and the
 * sided automation rules are unchanged from the original.
 */
public class CentrifugeEntity extends BlockEntity implements IEnergyReceiver, WorldlyContainer, MenuProvider {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_BATTERY = 1;
    public static final int SLOT_OUTPUT = 2;
    public static final int SLOT_UPGRADE = 6;
    public static final long MAX_POWER = 100_000L;
    public static final int PROCESS_TIME = 200;
    public static final int MAX_PROGRESS = PROCESS_TIME;
    /** TileEntityMachineCentrifuge.baseConsumption, unchanged by the inert upgrade slots. */
    public static final int BASE_CONSUMPTION = 200;
    /** Original slot_io = {0, 2, 3, 4, 5}; the battery and upgrade slots are not automation-accessible. */
    private static final int[] SLOTS_IO = {SLOT_INPUT, 2, 3, 4, 5};
    public static final int DATA_COUNT = 4;

    private final NonNullList<ItemStack> items = NonNullList.withSize(8, ItemStack.EMPTY);
    public long power;
    public int progress;
    public boolean isProgressing;
    /** Client-only spin-up counter of the original; audio is driven from it. */
    public int audioDuration;
    private boolean loaded = true;
    private int syncTimer;
    private ItemStack lastInput = ItemStack.EMPTY;
    private boolean hasLastInput;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            int stored = (int) Math.max(0L, Math.min(power, MAX_POWER));
            return switch (index) {
                case 0 -> ShortSync.low(stored);
                case 1 -> ShortSync.high(stored);
                case 2 -> progress;
                case 3 -> PROCESS_TIME;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public CentrifugeEntity(BlockPos pos, BlockState state) { super(CentrifugeRegistration.CENTRIFUGE_ENTITY.get(), pos, state); }

    public static void tick(Level level, BlockPos pos, BlockState state, CentrifugeEntity centrifuge) {
        if (level.isClientSide) CentrifugeClient.tickAudio(centrifuge);
        else centrifuge.serverTick();
    }

    /** TileEntityMachineCentrifuge.updateEntity, server side. */
    public void serverTick() {
        long oldPower = power;
        int oldProgress = progress;
        boolean oldProgressing = isProgressing;

        this.detectRecipeChange();

        if (hasPower() && isProcessing()) {
            this.power -= BASE_CONSUMPTION;
            if (this.power < 0) this.power = 0;
        }

        this.isProgressing = hasPower() && canProcess();

        if (isProgressing) {
            progress += 1;
            if (progress >= PROCESS_TIME) {
                progress = 0;
                processItem();
            }
        } else {
            progress = 0;
        }

        if (oldPower != power || oldProgress != progress || oldProgressing != isProgressing) setChanged();

        // networkPackNT(50): enough for the client-side spin-up/audio loop and the GUI.
        if (++syncTimer >= 50) {
            syncTimer = 0;
            if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    /** The original resets progress as soon as canProcess fails; a direct recipe swap also resets it. */
    private void detectRecipeChange() {
        ItemStack input = items.get(SLOT_INPUT);
        if (!hasLastInput) {
            hasLastInput = true;
        } else if (!ItemStack.isSameItemSameTags(input, lastInput)) {
            progress = 0;
        }
        lastInput = input.copy();
    }

    /** TileEntityMachineCentrifuge.canProcess, including the 64-item stack fit check per output. */
    public boolean canProcess() {
        ItemStack input = items.get(SLOT_INPUT);
        if (input.isEmpty()) return false;
        ItemStack[] out = CentrifugeRecipes.getOutput(level, input);
        if (out == null) return false;

        for (int i = 0; i < 4; i++) {
            ItemStack existing = items.get(SLOT_OUTPUT + i);
            ItemStack expected = out[i];
            if (existing.isEmpty() || expected.isEmpty()) continue;
            if (ItemStack.isSameItemSameTags(existing, expected)
                    && existing.getCount() + expected.getCount() <= expected.getMaxStackSize()) continue;
            return false;
        }
        return true;
    }

    /** TileEntityMachineCentrifuge.processItem: outputs copied with their counts. */
    private void processItem() {
        ItemStack[] out = CentrifugeRecipes.getOutput(level, items.get(SLOT_INPUT));
        if (out == null) return;

        for (int i = 0; i < 4; i++) {
            if (out[i].isEmpty()) continue;
            ItemStack existing = items.get(SLOT_OUTPUT + i);
            if (existing.isEmpty()) items.set(SLOT_OUTPUT + i, out[i].copy());
            else existing.grow(out[i].getCount());
        }

        ItemStack input = items.get(SLOT_INPUT);
        input.shrink(1);
        if (input.isEmpty()) items.set(SLOT_INPUT, ItemStack.EMPTY);
        setChanged();
    }

    public boolean hasPower() { return power > 0; }
    public boolean isProcessing() { return progress > 0; }
    public int getCentrifugeProgressScaled(int scale) { return progress * scale / PROCESS_TIME; }
    public long getPowerRemainingScaled(int scale) { return power * scale / MAX_POWER; }
    public ContainerData data() { return data; }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.centrifuge"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new CentrifugeMenu(id, inventory, this, data); }

    @Override public long getPower() { return power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return MAX_POWER; }

    @Override public boolean isLoaded() { return loaded && !isRemoved() && level != null; }

    @Override public void onChunkUnloaded() {
        loaded = false;
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        loaded = false;
        if (level != null && level.isClientSide) CentrifugeClient.stopAudio(worldPosition);
        super.setRemoved();
    }

    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) { ItemStack result = ContainerHelper.removeItem(items, slot, count); if (!result.isEmpty()) setChanged(); return result; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize()); setChanged(); }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { items.clear(); setChanged(); }

    /** Original isItemValidForSlot: slot 0 needs a centrifuge recipe; slot 1 needs IBatteryItem (not ported). */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == SLOT_INPUT && CentrifugeRecipes.find(level, stack) != null;
    }

    @Override public int[] getSlotsForFace(Direction side) { return SLOTS_IO; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }
    /** Original canExtractItem: every slot above the battery slot. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot > 1; }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, items);
        power = tag.getLong("power");
        progress = tag.getShort("progress");
        lastInput = items.get(SLOT_INPUT).copy();
        hasLastInput = true;
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putLong("power", power);
        tag.putShort("progress", (short) progress);
    }

    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("power", power);
        tag.putInt("progress", progress);
        tag.putBoolean("progressing", isProgressing);
        return tag;
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        power = tag.getLong("power");
        progress = tag.getInt("progress");
        isProgressing = tag.getBoolean("progressing");
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) handleUpdateTag(packet.getTag());
    }

    @Override public AABB getRenderBoundingBox() {
        return new AABB(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                worldPosition.getX() + 1, worldPosition.getY() + 4, worldPosition.getZ() + 1);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) return handlers[side.ordinal()].cast();
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() { super.reviveCaps(); loaded = true; handlers = SidedInvWrapper.create(this, Direction.values()); }
    @Override public void invalidateCaps() { super.invalidateCaps(); for (LazyOptional<IItemHandlerModifiable> handler : handlers) handler.invalidate(); }
}
