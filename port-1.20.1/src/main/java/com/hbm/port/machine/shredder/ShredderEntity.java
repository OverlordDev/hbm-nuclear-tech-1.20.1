package com.hbm.port.machine.shredder;

import com.hbm.port.api.energy.BatterySlots;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
 * Port of {@code TileEntityMachineShredder}. Slot layout, power capacity, processing speed, the
 * five HE per tick, the blade wear rule and the sided automation rules are copied unchanged from
 * the original. IBatteryItem is not ported, so slot 29 is inert (it rejects everything and the
 * {@code library.chargeTEFromItems} call is omitted). The original also did not persist progress;
 * the port spec requires it, so it is stored under {@code progress} in addition to the original
 * {@code powerTime}, {@code items} and {@code name} keys.
 */
public class ShredderEntity extends BlockEntity implements IEnergyReceiver, WorldlyContainer, MenuProvider {
    public static final int INPUT_SLOTS = 9;
    public static final int OUTPUT_SLOTS = ShredderRecipe.MAX_OUTPUTS;
    public static final int SLOT_OUTPUT = 9;
    public static final int SLOT_BLADE_LEFT = 27;
    public static final int SLOT_BLADE_RIGHT = 28;
    public static final int SLOT_BATTERY = 29;
    public static final int SLOT_COUNT = 30;
    public static final long MAX_POWER = 10_000L;
    public static final int PROCESSING_SPEED = 60;
    public static final int POWER_PER_TICK = 5;
    public static final int SOUND_CYCLE = 50;
    public static final int DATA_COUNT = 4;
    /** Original slots_io: every slot, in slot order. */
    private static final int[] SLOTS_IO = new int[SLOT_COUNT];

    static {
        for (int i = 0; i < SLOT_COUNT; i++) SLOTS_IO[i] = i;
    }

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private long power;
    private int progress;
    /** Runtime-only sound cycle, like the original; not saved. */
    private int soundCycle;
    private int syncTimer;
    private String customName;
    private boolean loaded = true;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            int stored = (int) Math.max(0L, Math.min(power, MAX_POWER));
            return switch (index) {
                case 0 -> ShortSync.low(stored);
                case 1 -> ShortSync.high(stored);
                case 2 -> progress;
                case 3 -> PROCESSING_SPEED;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public ShredderEntity(BlockPos pos, BlockState state) { super(ShredderRegistration.SHREDDER_ENTITY.get(), pos, state); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ShredderEntity shredder) { shredder.tick(); }

    /** TileEntityMachineShredder.updateEntity, server side. */
    public void tick() {
        if (level == null || level.isClientSide) return;
        long oldPower = power;
        int oldProgress = progress;

        // Library.chargeTEFromItems(slots, 29, power, maxPower), after the port pass.
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());

        // The power-port setup/receive pass of the original is handled by the port's PowerNet
        // adjacency scan; the block entity itself only implements IEnergyReceiver.

        if (progress == 0) soundCycle = 0;

        if (hasPower() && canProcess()) {
            progress++;
            power -= POWER_PER_TICK;

            if (progress == PROCESSING_SPEED) {
                for (int i = SLOT_BLADE_LEFT; i <= SLOT_BLADE_RIGHT; i++) {
                    ItemStack blade = items.get(i);
                    if (!blade.isEmpty() && blade.getMaxDamage() > 0) blade.setDamageValue(blade.getDamageValue() + 1);
                }

                progress = 0;
                processItem();
            }
            if (soundCycle == 0) level.playSound(null, worldPosition, SoundEvents.MINECART_RIDING, SoundSource.BLOCKS, 1.0F, 0.75F);
            soundCycle++;
            if (soundCycle >= SOUND_CYCLE) soundCycle = 0;
        } else {
            progress = 0;
        }

        if (oldPower != power || oldProgress != progress) setChanged();

        // networkPackNT(50) of the original: a light block update every 50 ticks.
        if (++syncTimer >= 50) {
            syncTimer = 0;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    /**
     * Original processItem: one item from every input slot whose outputs fit. The original had a
     * single output per recipe; the port applies the same merge/empty slot rule to every declared
     * output.
     */
    public void processItem() {
        for (int inputSlot = 0; inputSlot < INPUT_SLOTS; inputSlot++) {
            ItemStack input = items.get(inputSlot);
            if (input.isEmpty() || !hasSpace(input)) continue;

            ItemStack[] results = ShredderRecipes.getOutputs(level, input);
            if (results == null) continue;

            boolean placed = true;
            for (ItemStack result : results) {
                if (result.isEmpty()) continue;
                if (!insertOutput(result)) {
                    placed = false;
                    break;
                }
            }

            if (placed) {
                input.shrink(1);
                if (input.isEmpty()) items.set(inputSlot, ItemStack.EMPTY);
            }
        }
        setChanged();
    }

    /** Original output loop: first matching non-full stack, else the first empty output slot. */
    private boolean insertOutput(ItemStack result) {
        for (int slot = SLOT_OUTPUT; slot < SLOT_OUTPUT + OUTPUT_SLOTS; slot++) {
            ItemStack existing = items.get(slot);
            if (!existing.isEmpty() && existing.getItem() == result.getItem()
                    && existing.getDamageValue() == result.getDamageValue()
                    && existing.getCount() + result.getCount() <= result.getMaxStackSize()) {
                existing.grow(result.getCount());
                return true;
            }
        }
        for (int slot = SLOT_OUTPUT; slot < SLOT_OUTPUT + OUTPUT_SLOTS; slot++) {
            if (items.get(slot).isEmpty()) {
                items.set(slot, result.copy());
                return true;
            }
        }
        return false;
    }

    /** Original canProcess: both blades present and usable, and at least one input has space. */
    public boolean canProcess() {
        if (!items.get(SLOT_BLADE_LEFT).isEmpty() && !items.get(SLOT_BLADE_RIGHT).isEmpty()
                && getGearLeft() > 0 && getGearLeft() < 3 && getGearRight() > 0 && getGearRight() < 3) {
            for (int i = 0; i < INPUT_SLOTS; i++) {
                ItemStack input = items.get(i);
                if (!input.isEmpty() && input.getCount() > 0 && hasSpace(input)) return true;
            }
        }
        return false;
    }

    /**
     * Original hasSpace per output stack. For multiple outputs the same output slot cannot be
     * reused by two different results in one operation, so reservations are tracked; for the
     * original single-output data this reduces to the original check.
     */
    public boolean hasSpace(ItemStack stack) {
        ItemStack[] results = ShredderRecipes.getOutputs(level, stack);
        if (results == null) return false;
        int[] added = new int[OUTPUT_SLOTS];
        for (ItemStack result : results) {
            if (result.isEmpty()) continue;
            if (!hasSpaceFor(result, added)) return false;
        }
        return true;
    }

    private boolean hasSpaceFor(ItemStack result, int[] added) {
        for (int slot = SLOT_OUTPUT; slot < SLOT_OUTPUT + OUTPUT_SLOTS; slot++) {
            ItemStack existing = items.get(slot);
            int index = slot - SLOT_OUTPUT;
            if (existing.isEmpty()) {
                if (added[index] == 0) {
                    added[index] = result.getCount();
                    return true;
                }
            } else if (existing.getItem() == result.getItem()
                    && existing.getDamageValue() == result.getDamageValue()
                    && existing.getCount() + added[index] + result.getCount() <= result.getMaxStackSize()) {
                added[index] += result.getCount();
                return true;
            }
        }
        return false;
    }

    public boolean hasPower() { return power > 0; }
    public boolean isProcessing() { return progress > 0; }
    public int getDiFurnaceProgressScaled(int scale) { return progress * scale / PROCESSING_SPEED; }
    public long getPowerScaled(long scale) { return power * scale / MAX_POWER; }

    public int getGearLeft() { return gearOf(items.get(SLOT_BLADE_LEFT)); }
    public int getGearRight() { return gearOf(items.get(SLOT_BLADE_RIGHT)); }

    /** Original getGearLeft/getGearRight: 0 no blade, 1 fresh, 2 worn past half, 3 broken. */
    public static int gearOf(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemBlades)) return 0;
        if (stack.getMaxDamage() == 0) return 1;
        int damage = stack.getDamageValue();
        int maxDamage = stack.getMaxDamage();
        if (damage < maxDamage / 2) return 1;
        if (damage != maxDamage) return 2;
        return 3;
    }

    public ContainerData data() { return data; }
    public int progress() { return progress; }
    public long power() { return power; }
    public int soundCycle() { return soundCycle; }

    public boolean hasCustomName() { return customName != null && !customName.isEmpty(); }
    public void setCustomName(String name) { this.customName = name; setChanged(); }

    @Override public Component getDisplayName() {
        return hasCustomName() ? Component.literal(customName) : Component.translatable("container.hbm.machine_shredder");
    }

    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new ShredderMenu(id, inventory, this, data); }

    @Override public long getPower() { return power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return MAX_POWER; }

    @Override public boolean isLoaded() { return loaded && !isRemoved() && level != null; }
    @Override public void onChunkUnloaded() { loaded = false; super.onChunkUnloaded(); }
    @Override public void setRemoved() { loaded = false; super.setRemoved(); }

    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) { ItemStack result = ContainerHelper.removeItem(items, slot, count); if (!result.isEmpty()) setChanged(); return result; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize()); setChanged(); }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { items.clear(); setChanged(); }

    /**
     * Original isItemValidForSlot. Slots 0..8 need a shredder recipe (the original accepted any
     * non-blade item because unmatched stacks became scrap, which is not ported); 27/28 need
     * ItemBlades; 29 needs IBatteryItem, which does not exist in the port, so it rejects all.
     */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot < INPUT_SLOTS) return !(stack.getItem() instanceof ItemBlades) && ShredderRecipes.find(level, stack) != null;
        if (slot == SLOT_BATTERY) return BatterySlots.isBatteryItem(stack);
        if (slot == SLOT_BLADE_LEFT || slot == SLOT_BLADE_RIGHT) return stack.getItem() instanceof ItemBlades;
        return false;
    }

    @Override public int[] getSlotsForFace(Direction side) { return SLOTS_IO; }

    /** Original canInsertItem, including the even-fill rule over the first nine slots. */
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        if ((slot >= SLOT_OUTPUT && slot != SLOT_BLADE_LEFT && slot != SLOT_BLADE_RIGHT) || !canPlaceItem(slot, stack)) return false;
        if (items.get(slot).isEmpty()) return true;

        int size = items.get(slot).getCount();
        for (int k = 0; k < INPUT_SLOTS; k++) {
            ItemStack other = items.get(k);
            if (other.isEmpty()) return false;
            if (other.getItem() == stack.getItem() && other.getDamageValue() == stack.getDamageValue() && other.getCount() < size) return false;
        }
        return true;
    }

    /** Original canExtractItem: outputs always, blades only once fully damaged. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        if (slot >= SLOT_OUTPUT && slot < SLOT_OUTPUT + OUTPUT_SLOTS) return true;
        if (slot == SLOT_BLADE_LEFT || slot == SLOT_BLADE_RIGHT) {
            return stack.getDamageValue() == stack.getMaxDamage() && stack.getMaxDamage() > 0;
        }
        return false;
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, items);
        power = tag.getLong("powerTime");
        progress = tag.getInt("progress");
        customName = tag.contains("name") ? tag.getString("name") : null;
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putLong("powerTime", power);
        tag.putInt("progress", progress);
        if (customName != null) tag.putString("name", customName);
    }

    /** Original networkPackNT(50) only sent power; progress is added for the client-side screen. */
    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("powerTime", power);
        tag.putInt("progress", progress);
        return tag;
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        power = tag.getLong("powerTime");
        progress = tag.getInt("progress");
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) handleUpdateTag(packet.getTag());
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) return handlers[side.ordinal()].cast();
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() { super.reviveCaps(); loaded = true; handlers = SidedInvWrapper.create(this, Direction.values()); }
    @Override public void invalidateCaps() { super.invalidateCaps(); for (LazyOptional<IItemHandlerModifiable> handler : handlers) handler.invalidate(); }
}
