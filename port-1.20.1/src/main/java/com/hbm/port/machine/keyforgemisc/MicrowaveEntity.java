package com.hbm.port.machine.keyforgemisc;

import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.rtty.ComputerPeripheral;
import com.hbm.port.explosion.EntityProcessorCrossSmooth;
import com.hbm.port.explosion.ExplosionEffectWeapon;
import com.hbm.port.explosion.ExplosionVNT;
import com.hbm.port.explosion.PlayerProcessorStandard;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.battery.BatteryEntity;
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
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMicrowave}.
 *
 * <p>The machine is an electric furnace restricted to food. The constants are the original ones:
 * a 50,000 HE buffer, 50 HE consumed per working tick, 300 progress units per item and a speed
 * range of 0..5 selected in the GUI. Every working tick adds {@code speed * 2} progress, so speed 1
 * cooks in 150 ticks, speed 4 in 39; a speed of 5 is over the original {@code speed >= maxSpeed}
 * limit and destroys the machine in a radius-5 explosion, exactly like the original. Speed starts
 * at 0, so a fresh microwave does nothing until the plus button is pressed.</p>
 *
 * <p>Only recipes whose input or output is edible are accepted, the output slot must be empty or
 * hold the same smelted stack with room, slot 2 charges the buffer from a battery
 * ({@code Library.chargeTEFromItems}) and the original side map is kept: down is the output, every
 * other side is the input. NBT keeps exactly {@code power} and {@code speed}; {@code time} is
 * transient in the original and stays transient here. The GUI provides the original plus and minus
 * buttons through {@link #handleButtonPacket}.</p>
 */
public class MicrowaveEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IEnergyReceiver, ComputerPeripheral {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    public static final long MAX_POWER = 50_000L;
    public static final int CONSUMPTION = 50;
    public static final int MAX_TIME = 300;
    public static final int MAX_SPEED = 5;
    public static final int SLOT_COUNT = 3;
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_OUTPUT = 1;
    public static final int SLOT_BATTERY = 2;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_TIME = 2;
    public static final int DATA_SPEED = 3;
    public static final int DATA_COUNT = 4;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private long power;
    public int time;
    public int speed;
    private boolean unloaded;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_POWER_LOW -> ShortSync.low((int) MicrowaveEntity.this.power);
                case DATA_POWER_HIGH -> ShortSync.high((int) MicrowaveEntity.this.power);
                case DATA_TIME -> MicrowaveEntity.this.time;
                case DATA_SPEED -> MicrowaveEntity.this.speed;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public MicrowaveEntity(BlockPos pos, BlockState state) {
        super(KeyForgeMiscRegistration.MACHINE_MICROWAVE_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MicrowaveEntity entity) {
        entity.tick();
    }

    /** {@code TileEntityMicrowave.updateEntity}, server branch, in the original order. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;

        this.power = BatteryEntity.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, MAX_POWER);

        if (this.canProcess()) {
            if (this.speed >= MAX_SPEED) {
                BlockPos pos = this.worldPosition;
                this.level.removeBlock(pos, false);
                // Original TicketEntityMicrowave: ExplosionVNT(5) with cross-smooth entity
                // damage (50), player processor and weapon SFX; no block allocator.
                ExplosionVNT vnt = new ExplosionVNT(this.level, pos.getX() + 0.5D, pos.getY() + 0.5D,
                        pos.getZ() + 0.5D, 5);
                vnt.setEntityProcessor(new EntityProcessorCrossSmooth(1, 50));
                vnt.setPlayerProcessor(new PlayerProcessorStandard());
                vnt.setSFX(new ExplosionEffectWeapon(10, 2.5F, 1F));
                vnt.explode();
                return;
            }

            if (this.time >= MAX_TIME) {
                this.process();
                this.time = 0;
            }

            if (this.canProcess()) {
                this.power -= CONSUMPTION;
                this.time += this.speed * 2;
            }
        }
    }

    /** {@code TileEntityMicrowave.process}: one smelted item into slot 1. */
    private void process() {
        ItemStack result = this.smeltingResult(this.items.get(SLOT_INPUT)).copy();
        if (result.isEmpty()) return;

        if (this.items.get(SLOT_OUTPUT).isEmpty()) this.items.set(SLOT_OUTPUT, result);
        else this.items.get(SLOT_OUTPUT).grow(result.getCount());

        ItemStack input = this.items.get(SLOT_INPUT);
        input.shrink(1);
        if (input.isEmpty()) this.items.set(SLOT_INPUT, ItemStack.EMPTY);
        this.setChanged();
    }

    /** {@code TileEntityMicrowave.canProcess}, including the food-only rule. */
    public boolean canProcess() {
        if (this.speed == 0) return false;
        if (this.power < CONSUMPTION) return false;
        if (this.level == null) return false;

        ItemStack input = this.items.get(SLOT_INPUT);
        if (input.isEmpty()) return false;
        ItemStack result = this.smeltingResult(input);
        if (result.isEmpty()) return false;
        if (!input.isEdible() && !result.isEdible()) return false;

        ItemStack output = this.items.get(SLOT_OUTPUT);
        if (output.isEmpty()) return true;
        if (!ItemStack.isSameItemSameTags(result, output)) return false;
        return result.getCount() + output.getCount() <= result.getMaxStackSize();
    }

    /** {@code FurnaceRecipes.smelting().getSmeltingResult(stack)}. */
    private ItemStack smeltingResult(ItemStack stack) {
        if (this.level == null || stack.isEmpty()) return ItemStack.EMPTY;
        return this.level.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SimpleContainer(stack), this.level)
                .map(recipe -> recipe.getResultItem(this.level.registryAccess()))
                .orElse(ItemStack.EMPTY);
    }

    /** {@code TileEntityMicrowave.handleButtonPacket}: 0 increments speed, 1 decrements, clamp 0..5. */
    public void handleButtonPacket(int value, int meta) {
        if (value == 0) this.speed++;
        if (value == 1) this.speed--;
        if (this.speed < 0) this.speed = 0;
        if (this.speed > MAX_SPEED) this.speed = MAX_SPEED;
        this.setChanged();
    }

    /* ComputerPeripheral: the original OC test callbacks of TileEntityMicrowave. */

    @Override public String componentName() { return "ntm_microwave"; }

    @Override public String[] methods() { return new String[]{"test", "variableget", "variableset"}; }

    @Override
    public Object[] invoke(String method, Arguments args) throws Exception {
        return switch (method) {
            case "test" -> new Object[]{"This is a testing device for everything OC."};
            case "variableget" -> new Object[]{this.speed, "test of the `getter` callback function"};
            case "variableset" -> {
                int value = args.checkInteger(0);
                this.speed = Math.max(0, Math.min(MAX_SPEED, value));
                this.setChanged();
                yield new Object[]{"test of the `setter` callback function"};
            }
            default -> throw new NoSuchMethodException(method);
        };
    }

    public ContainerData data() { return this.data; }

    public long getPowerScaled(int scale) { return this.power * scale / MAX_POWER; }
    public int getProgressScaled(int scale) { return this.time * scale / MAX_TIME; }
    public int getSpeedScaled(int scale) { return this.speed * scale / MAX_SPEED; }

    @Override public long getPower() { return this.power; }

    @Override public void setPower(long power) {
        this.power = power;
        this.setChanged();
    }

    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public boolean canConnect(Direction side) { return true; }

    @Override public boolean isLoaded() {
        return !this.unloaded && !this.isRemoved() && this.level != null;
    }

    @Override public void onChunkUnloaded() {
        super.onChunkUnloaded();
        this.unloaded = true;
    }

    @Override public void setRemoved() {
        super.setRemoved();
        this.unloaded = true;
    }

    @Override public void clearRemoved() {
        super.clearRemoved();
        this.unloaded = false;
    }

    @Override public Component getDisplayName() { return Component.translatable("container.microwave"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MicrowaveMenu(id, inventory, this, this.data);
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

    /** {@code isItemValidForSlot}: only slot 0, and only with a smelting result. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == SLOT_INPUT && !this.smeltingResult(stack).isEmpty();
    }

    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    /** {@code getAccessibleSlotsFromSide}: down is the output, everything else the input. */
    @Override public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? new int[] { SLOT_OUTPUT } : new int[] { SLOT_INPUT };
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return this.canPlaceItem(slot, stack);
    }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == SLOT_OUTPUT;
    }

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
        this.speed = tag.getInt("speed");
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
        tag.putInt("speed", this.speed);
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
