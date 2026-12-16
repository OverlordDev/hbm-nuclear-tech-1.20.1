package com.hbm.port.machine.oreproc;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.sound.HbmSounds;
import com.hbm.port.sound.LoopAudio;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.List;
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
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineCrystallizer}.
 *
 * <p>The original values are unchanged: eight slots, a 1,000,000 HE buffer, 1,000 HE per tick plus
 * the upgrade surcharges, a 600-tick default duration, an 8,000 mB peroxide tank and the three
 * upgrade types speed/effect/overdrive with a maximum level of three each. The original saves only
 * the energy buffer, the tank and the inventory; progress is deliberately not persisted, exactly
 * like 1.7.10.</p>
 *
 * <p>Not ported, documented in {@code merge/oreproc/NOTES.md}: battery charging
 * ({@code Library.chargeTEFromItems}, no {@code IBatteryItem} in the port), the audio loop, the
 * eight {@code TileEntityProxyCombo} port cells (the core carries the networks), the ladder flag
 * for players standing in the column and {@code IFluidCopiable}.</p>
 */
public class CrystallizerEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardReceiver, IEnergyReceiver, IFluidCopiable, IUpgradeInfoProvider {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_BATTERY = 1;
    public static final int SLOT_OUTPUT = 2;
    public static final int SLOT_FLUID_IN = 3;
    public static final int SLOT_FLUID_OUT = 4;
    public static final int SLOT_UPGRADE_A = 5;
    public static final int SLOT_UPGRADE_B = 6;
    public static final int SLOT_FLUID_ID = 7;
    public static final int INVENTORY_SIZE = 8;

    /** {@code maxPower}. */
    public static final long MAX_POWER = 1_000_000L;
    /** {@code demand}. */
    public static final int DEMAND = 1_000;
    /** The {@code duration} field's initial value and the no-recipe fallback. */
    public static final int BASE_DURATION = 600;
    /** {@code new FluidTank(Fluids.PEROXIDE, 8000)}. */
    public static final int TANK_CAPACITY = 8_000;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_PROGRESS = 2;
    public static final int DATA_DURATION = 3;
    public static final int DATA_TANK_FILL = 4;
    public static final int DATA_TANK_TYPE = 5;
    public static final int DATA_ON = 6;
    public static final int DATA_COUNT = 7;

    private static final int[] SLOTS_IO = {SLOT_INPUT, SLOT_OUTPUT};

    public long power;
    public short progress;
    public short duration = BASE_DURATION;
    public boolean isOn;
    /** Original client animation angle and its previous tick value. */
    public float angle;
    public float prevAngle;
    /** Synced original {@code getCycleCount()} (1 + overdrive * 2, capped at 7). */
    public int cycleCount = 1;
    /** Server loop state for the original {@code CHEMPLANT_LOOP} client loop. */
    public final LoopAudio loopAudio = new LoopAudio();
    public final HbmFluidTank tank = new HbmFluidTank(HbmFluids.PEROXIDE, TANK_CAPACITY);

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private boolean loaded = true;
    private int syncTimer;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            int stored = (int) Math.max(0L, Math.min(power, MAX_POWER));
            return switch (index) {
                case DATA_POWER_LOW -> ShortSync.low(stored);
                case DATA_POWER_HIGH -> ShortSync.high(stored);
                case DATA_PROGRESS -> progress;
                case DATA_DURATION -> duration;
                case DATA_TANK_FILL -> tank.getFill();
                case DATA_TANK_TYPE -> tank.getTankType().getId();
                case DATA_ON -> isOn ? 1 : 0;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public CrystallizerEntity(BlockPos pos, BlockState state) {
        super(OreProcRegistration.MACHINE_CRYSTALLIZER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CrystallizerEntity crystallizer) {
        crystallizer.tick();
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, CrystallizerEntity crystallizer) {
        crystallizer.tickClientAnimation();
    }

    /** Original client branch of {@code updateEntity}: {@code angle += 5F * getCycleCount()} while on. */
    public void tickClientAnimation() {
        this.prevAngle = this.angle;
        if (this.isOn) {
            this.angle += 5F * this.cycleCount;
            if (this.angle >= 360F) {
                this.angle -= 360F;
                this.prevAngle -= 360F;
            }
        }
    }

    /** {@code TileEntityMachineCrystallizer.updateEntity}, server side. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        // Library.chargeTEFromItems(slots, 1, power, maxPower), after the port pass.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());
        boolean changed = this.power != powerBeforeBattery;
        changed |= this.applyIdentifier();
        changed |= FluidContainerSlots.drainInto(this.tank, this.items, SLOT_FLUID_IN, SLOT_FLUID_OUT);

        int speed = this.upgradeLevel(UpgradeType.SPEED);
        int effect = this.upgradeLevel(UpgradeType.EFFECT);
        int overdrive = this.upgradeLevel(UpgradeType.OVERDRIVE);
        this.duration = this.getDuration(speed);
        this.cycleCount = getCycleCount(overdrive);

        this.isOn = false;
        for (int cycle = 0; cycle < getCycleCount(overdrive); cycle++) {
            if (this.canProcess(speed, effect)) {
                this.progress++;
                this.power -= this.getPowerRequired(speed, effect);
                this.isOn = true;
                changed = true;

                if (this.progress > this.duration) {
                    this.progress = 0;
                    this.processItem(effect);
                }
            } else {
                if (this.progress != 0) {
                    this.progress = 0;
                    changed = true;
                }
            }
        }

        if (changed) this.setChanged();
        this.loopAudio.tick(this.level, this.worldPosition, this.isOn, LoopAudio.PUREX);
        if (++this.syncTimer >= 25) {
            this.syncTimer = 0;
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    /** {@code tank.setType(7, slots)}: a fluid identifier in slot 7 retypes the tank. */
    private boolean applyIdentifier() {
        ItemStack identifier = this.items.get(SLOT_FLUID_ID);
        if (identifier.isEmpty() || !(identifier.getItem() instanceof ItemFluidIdentifier)) return false;
        HbmFluid type = ItemFluidIdentifier.getPrimary(identifier);
        if (type.isNone() || this.tank.getTankType() == type) return false;
        this.tank.setTankType(type);
        return true;
    }

    /** {@code canProcess}: recipe, input count, energy, acid and output fit. */
    public boolean canProcess(int speed, int effect) {
        ItemStack input = this.items.get(SLOT_INPUT);
        if (input.isEmpty()) return false;
        if (this.power < this.getPowerRequired(speed, effect)) return false;

        CrystallizerRecipe recipe = CrystallizerRecipes.getOutput(this.level, input, this.tank.getTankType());
        if (recipe == null) return false;
        if (input.getCount() < recipe.itemAmount()) return false;
        if (this.tank.getFill() < recipe.acidAmount()) return false;

        ItemStack output = recipe.output();
        ItemStack existing = this.items.get(SLOT_OUTPUT);
        if (!existing.isEmpty()) {
            if (existing.getItem() != output.getItem() || existing.getDamageValue() != output.getDamageValue()) return false;
            if (existing.getCount() + output.getCount() > existing.getMaxStackSize()) return false;
        }
        return true;
    }

    /** {@code processItem}: output first, then acid, then the input unless the free chance fired. */
    private void processItem(int effect) {
        CrystallizerRecipe recipe = CrystallizerRecipes.getOutput(this.level, this.items.get(SLOT_INPUT), this.tank.getTankType());
        if (recipe == null) return;

        ItemStack output = recipe.output();
        ItemStack existing = this.items.get(SLOT_OUTPUT);
        if (existing.isEmpty()) this.items.set(SLOT_OUTPUT, output);
        else if (existing.getCount() + output.getCount() <= existing.getMaxStackSize()) existing.grow(output.getCount());

        this.tank.setFill(this.tank.getFill() - recipe.acidAmount());

        float freeChance = this.getFreeChance(effect, recipe);
        if (freeChance == 0F || freeChance < this.level.random.nextFloat()) {
            ItemStack input = this.items.get(SLOT_INPUT);
            input.shrink(recipe.itemAmount());
            if (input.isEmpty()) this.items.set(SLOT_INPUT, ItemStack.EMPTY);
        }
    }

    /** {@code getFreeChance}: {@code min(effect * productivity, 0.99)}. */
    public float getFreeChance(int effect, CrystallizerRecipe recipe) {
        return effect > 0 ? Math.min(effect * recipe.productivity(), 0.99F) : 0F;
    }

    /** {@code getDuration}: {@code ceil(base * max(1 - 0.25 * speed, 0.25))}. */
    public short getDuration(int speed) {
        CrystallizerRecipe result = CrystallizerRecipes.getOutput(this.level, this.items.get(SLOT_INPUT), this.tank.getTankType());
        int base = result != null ? result.duration() : BASE_DURATION;
        if (speed > 0) return (short) Math.ceil(base * Math.max(1F - 0.25F * speed, 0.25F));
        return (short) base;
    }

    /** {@code getPowerRequired}: {@code demand + speed * demand + effect * demand * 2}. */
    public int getPowerRequired(int speed, int effect) {
        return DEMAND + speed * DEMAND + effect * DEMAND * 2;
    }

    /** {@code getCycleCount}: {@code min(1 + overdrive * 2, 7)}. */
    public static int getCycleCount(int overdrive) {
        return Math.min(1 + overdrive * 2, 7);
    }

    public int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE_A, SLOT_UPGRADE_B);
        return this.upgradeManager.getLevel(type);
    }

    public long getPowerScaled(int scale) { return this.power * scale / MAX_POWER; }
    public int getProgressScaled(int scale) { return this.duration == 0 ? 0 : this.progress * scale / this.duration; }
    public ContainerData data() { return this.data; }

    @Override public Component getDisplayName() { return Component.translatable("container.crystallizer"); }
    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CrystallizerMenu(id, inventory, this, this.data);
    }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = Math.max(0L, Math.min(power, MAX_POWER)); }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public HbmFluidTank[] getAllTanks() { return new HbmFluidTank[]{this.tank}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tank}; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        this.loaded = false;
        super.setRemoved();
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
        if ((slot == SLOT_UPGRADE_A || slot == SLOT_UPGRADE_B) && stack.getItem() instanceof MachineUpgradeItem
                && this.level != null && !this.level.isClientSide) {
            HbmSounds.play(this.level, this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D,
                    this.worldPosition.getZ() + 0.5D, "item.upgradePlug", 1.0F, 1.0F);
        }
        this.setChanged();
    }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    /** {@code isItemValidForSlot}: slot 0 needs a crystallizer recipe, slot 1 a battery (inert). */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_BATTERY) return BatterySlots.isBatteryItem(stack);
        return slot == SLOT_INPUT && CrystallizerRecipes.getOutput(this.level, stack, this.tank.getTankType()) != null;
    }

    @Override public int[] getSlotsForFace(Direction side) { return SLOTS_IO; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return this.canPlaceItem(slot, stack); }
    /** {@code canExtractItem}: only the output slot. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == SLOT_OUTPUT; }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.power = tag.getLong("power");
        this.tank.readFromNBT(tag, "tank");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("power", this.power);
        this.tank.writeToNBT(tag, "tank");
    }

    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("power", this.power);
        tag.putShort("progress", this.progress);
        tag.putShort("duration", this.duration);
        tag.putBoolean("on", this.isOn);
        tag.putInt("tankFill", this.tank.getFill());
        tag.putInt("tankType", this.tank.getTankType().getId());
        tag.putInt("cycles", this.cycleCount);
        return tag;
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        this.power = tag.getLong("power");
        this.progress = tag.getShort("progress");
        this.duration = tag.getShort("duration");
        this.isOn = tag.getBoolean("on");
        this.tank.setTankType(HbmFluids.fromId(tag.getInt("tankType")));
        this.tank.setFill(tag.getInt("tankFill"));
        this.cycleCount = Math.max(1, tag.getInt("cycles"));
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.handleUpdateTag(packet.getTag());
    }

    @Override public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition.getX() - 1, this.worldPosition.getY(), this.worldPosition.getZ() - 1,
                this.worldPosition.getX() + 2, this.worldPosition.getY() + 10, this.worldPosition.getZ() + 2);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!this.remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) return this.handlers[side.ordinal()].cast();
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        this.loaded = true;
        this.handlers = SidedInvWrapper.create(this, Direction.values());
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<IItemHandlerModifiable> handler : this.handlers) handler.invalidate();
    }

    /** Read-only view used by the game tests. */
    public List<ItemStack> inventory() { return java.util.Collections.unmodifiableList(this.items); }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.EFFECT || type == UpgradeType.OVERDRIVE;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_crystallizer"));
        if (type == UpgradeType.SPEED) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "-" + (level * 25) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "+" + (level * 100) + "%"));
        }
        if (type == UpgradeType.EFFECT) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_EFFICIENCY, "x" + level));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "+" + (level * 200) + "%"));
        }
        if (type == UpgradeType.OVERDRIVE) {
            info.add(IUpgradeInfoProvider.blinkYes());
        }
    }

    @Override public HashMap<UpgradeType, Integer> getValidUpgrades() {
        HashMap<UpgradeType, Integer> upgrades = new HashMap<>();
        upgrades.put(UpgradeType.SPEED, 3);
        upgrades.put(UpgradeType.EFFECT, 3);
        upgrades.put(UpgradeType.OVERDRIVE, 3);
        return upgrades;
    }

}
