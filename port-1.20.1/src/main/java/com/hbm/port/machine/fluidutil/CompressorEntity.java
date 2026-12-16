package com.hbm.port.machine.fluidutil;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.fluidutil.CompressorRecipes.CompressorRecipe;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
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
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineCompressorBase}.
 *
 * <p>Values are the original ones: two 16,000 mB tanks (input pressure 0, output pressure 1), a
 * 100,000 HE buffer, {@code processTimeBase = 100} and
 * {@code powerRequirementBase = 2_500}. Every server tick the input tank is retyped from the fluid
 * identifier, the output type and pressure are derived from the recipe for the exact input
 * (type, pressure) pair, the original upgrade formulas are applied, and then the process runs if
 * the input amount and output room are available and {@code power > powerRequirement}.</p>
 *
 * <p>Recipes are keyed on the exact input pressure. Without a matching recipe the machine still
 * runs: 1,000 mB in become 1,000 mB of the same fluid at one pressure level higher, taking 100
 * ticks (or the original speed-upgrade times of 60/20/10). This is the original fallback.</p>
 *
 * <p>Deviations, documented in {@code merge/fluidutil/NOTES.md}: the battery slot is inert because
 * {@code IBatteryItem} and {@code Library.chargeTEFromItems} are not ported; the original
 * {@code IControlReceiver} NBT packet is replaced by the menu button channel; the upgrade info
 * provider, {@code IFluidCopiable} and the TESRs are not ported.</p>
 */
public abstract class CompressorEntity extends BlockEntity implements WorldlyContainer, MenuProvider,
        IFluidStandardTransceiver, IEnergyReceiver, IFluidCopiable, IUpgradeInfoProvider {
    /** {@code maxPower = 100_000}. */
    public static final long MAX_POWER = 100_000L;
    /** Both {@code new FluidTank(Fluids.NONE, 16_000)} tanks. */
    public static final int TANK_CAPACITY = 16_000;
    /** {@code super(4)}. */
    public static final int INVENTORY_SIZE = 4;
    /** {@code processTimeBase}. */
    public static final int PROCESS_TIME_BASE = 100;
    /** {@code powerRequirementBase}. */
    public static final int POWER_REQUIREMENT_BASE = 2_500;
    /** {@code getValidUpgrades()}: SPEED 3, POWER 3, OVERDRIVE 9. */
    public static final int MAX_SPEED_LEVEL = 3;
    public static final int MAX_POWER_LEVEL = 3;
    public static final int MAX_OVERDRIVE_LEVEL = 9;

    public static final int SLOT_FLUID_ID = 0;
    public static final int SLOT_BATTERY = 1;
    public static final int SLOT_UPGRADE_A = 2;
    public static final int SLOT_UPGRADE_B = 3;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_PROCESS_TIME = 1;
    public static final int DATA_POWER_REQUIREMENT = 2;
    public static final int DATA_POWER_LOW = 3;
    public static final int DATA_POWER_HIGH = 4;
    public static final int DATA_TANK_0_FILL = 5;
    public static final int DATA_TANK_1_FILL = 6;
    public static final int DATA_TANK_0_TYPE = 7;
    public static final int DATA_TANK_1_TYPE = 8;
    public static final int DATA_TANK_0_PRESSURE = 9;
    public static final int DATA_TANK_1_PRESSURE = 10;
    public static final int DATA_IS_ON = 11;
    public static final int DATA_COUNT = 12;

    /** {@code tanks[0]} input and {@code tanks[1]} output. */
    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY).withPressure(1)
    };

    public long power;
    public int progress;
    public int processTime = PROCESS_TIME_BASE;
    public int powerRequirement;
    public boolean isOn;

    protected final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    protected boolean loaded = true;
    private int syncTimer;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            int stored = (int) Math.max(0L, Math.min(power, MAX_POWER));
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_PROCESS_TIME -> processTime;
                case DATA_POWER_REQUIREMENT -> powerRequirement;
                case DATA_POWER_LOW -> ShortSync.low(stored);
                case DATA_POWER_HIGH -> ShortSync.high(stored);
                case DATA_TANK_0_FILL -> tanks[0].getFill();
                case DATA_TANK_1_FILL -> tanks[1].getFill();
                case DATA_TANK_0_TYPE -> tanks[0].getTankType().getId();
                case DATA_TANK_1_TYPE -> tanks[1].getTankType().getId();
                case DATA_TANK_0_PRESSURE -> tanks[0].getPressure();
                case DATA_TANK_1_PRESSURE -> tanks[1].getPressure();
                case DATA_IS_ON -> isOn ? 1 : 0;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    protected CompressorEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, CompressorEntity compressor) {
        compressor.tick();
    }

    /** {@code TileEntityMachineCompressorBase.updateEntity}, including the client animation hook. */
    public void tick() {
        if (this.level == null) return;
        if (this.level.isClientSide) {
            this.clientTick();
            return;
        }
        this.loaded = true;

        // Library.chargeTEFromItems(slots, 1, power, maxPower).
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());
        this.applyFluidIdentifier();
        this.setupTanks();

        int speedLevel = Math.min(this.upgradeLevel(UpgradeType.SPEED), MAX_SPEED_LEVEL);
        int powerLevel = Math.min(this.upgradeLevel(UpgradeType.POWER), MAX_POWER_LEVEL);
        int overLevel = Math.min(this.upgradeLevel(UpgradeType.OVERDRIVE), MAX_OVERDRIVE_LEVEL);

        CompressorRecipe recipe = this.recipe();
        int timeBase = PROCESS_TIME_BASE;
        if (recipe != null) timeBase = recipe.duration();

        if (recipe == null) {
            this.processTime = speedLevel == 3 ? 10 : speedLevel == 2 ? 20 : speedLevel == 1 ? 60 : timeBase;
        } else {
            this.processTime = timeBase / (speedLevel + 1);
        }
        this.powerRequirement = POWER_REQUIREMENT_BASE / (powerLevel + 1);
        this.processTime = this.processTime / (overLevel + 1);
        this.powerRequirement = this.powerRequirement * ((overLevel * 2) + 1);
        if (this.processTime <= 0) this.processTime = 1;

        boolean wasOn = this.isOn;
        if (this.canProcess()) {
            this.progress++;
            this.isOn = true;
            this.power -= this.powerRequirement;

            if (this.progress >= this.processTime) {
                this.progress = 0;
                this.process();
            }
        } else {
            this.progress = 0;
            this.isOn = false;
        }

        // The fluid network can drain the output without passing through tick(); keep the chunk
        // dirty every tick like the other ported fluid machines so that change is persisted.
        this.setChanged();
        if (wasOn != this.isOn || ++this.syncTimer >= 20) {
            this.syncTimer = 0;
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    /** Client animation hook; only the normal compressor has a spinning fan and piston. */
    protected void clientTick() { }

    /** {@code tanks[0].setType(0, slots)}: the identifier retypes the input tank. */
    protected void applyFluidIdentifier() {
        ItemStack stack = this.items.get(SLOT_FLUID_ID);
        if (!(stack.getItem() instanceof ItemFluidIdentifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(stack);
        if (type != this.tanks[0].getTankType()) this.tanks[0].setTankType(type);
    }

    public CompressorRecipe recipe() {
        return CompressorRecipes.get(this.tanks[0].getTankType(), this.tanks[0].getPressure());
    }

    /** {@code setupTanks}: the output type and pressure follow the recipe or the +1 fallback. */
    protected void setupTanks() {
        CompressorRecipe recipe = this.recipe();
        if (recipe == null) {
            this.tanks[1].withPressure(this.tanks[0].getPressure() + 1).setTankType(this.tanks[0].getTankType());
        } else {
            this.tanks[1].withPressure(recipe.outputPressure()).setTankType(recipe.outputType());
        }
    }

    /** {@code canProcess}, including the strict {@code power > powerRequirement} check. */
    public boolean canProcess() {
        if (this.power <= this.powerRequirement) return false;

        CompressorRecipe recipe = this.recipe();
        if (recipe == null) {
            return this.tanks[0].getFill() >= 1_000 && this.tanks[1].getFill() + 1_000 <= this.tanks[1].getMaxFill();
        }
        return this.tanks[0].getFill() >= recipe.inputAmount()
                && this.tanks[1].getFill() + recipe.outputAmount() <= this.tanks[1].getMaxFill();
    }

    /** {@code process}: the original 1,000 mB fallback or the recipe's exact amounts. */
    public void process() {
        CompressorRecipe recipe = this.recipe();
        if (recipe == null) {
            this.tanks[0].setFill(this.tanks[0].getFill() - 1_000);
            this.tanks[1].setFill(this.tanks[1].getFill() + 1_000);
        } else {
            this.tanks[0].setFill(this.tanks[0].getFill() - recipe.inputAmount());
            this.tanks[1].setFill(this.tanks[1].getFill() + recipe.outputAmount());
        }
    }

    /** {@code receiveControl} / the GUI pressure selector. */
    public boolean setCompression(int compression) {
        if (compression < 0 || compression > 4) return false;
        if (this.level == null || this.level.isClientSide) return false;
        if (compression == this.tanks[0].getPressure()) return true;

        this.tanks[0].withPressure(compression);
        CompressorRecipe recipe = CompressorRecipes.get(this.tanks[0].getTankType(), compression);
        if (recipe == null) {
            this.tanks[1].withPressure(compression + 1);
        } else {
            this.tanks[1].withPressure(recipe.outputPressure()).setTankType(recipe.outputType());
        }
        this.setChanged();
        this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        return true;
    }

    /** {@code UpgradeManagerNT.checkSlots(slots, 1, 3)}: sums the two upgrade slots, capped. */
    protected int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE_A, SLOT_UPGRADE_B);
        return this.upgradeManager.getLevel(type);
    }

    /// PORTS ///

    public abstract List<CompressorLayout.Port> getPorts();

    /** The proxy groups carried both tanks, so any fluid type may connect to a port. */
    @Override public boolean canConnect(HbmFluid type, Direction side) {
        return side != null;
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() {
        return Component.translatable("container.hbm.machineCompressor");
    }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CompressorMenu(id, inventory, this, this.data);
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

    /** The original {@code isItemValidForSlot} is the base {@code false}; see the menu note. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_FLUID_ID) return stack.getItem() instanceof ItemFluidIdentifier;
        if (slot == SLOT_UPGRADE_A || slot == SLOT_UPGRADE_B) return stack.getItem() instanceof MachineUpgradeItem;
        return false;
    }

    /** Original {@code getAccessibleSlotsFromSide} is empty: no automation. */
    @Override public int[] getSlotsForFace(Direction side) { return new int[0]; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    /// FLUID AND ENERGY NETWORK ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[1]}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0]}; }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return MAX_POWER; }

    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        this.loaded = false;
        super.setRemoved();
    }

    /// NBT AND NETWORK ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.power = tag.getLong("power");
        this.progress = tag.getInt("progress");
        this.tanks[0].readFromNBT(tag, "0");
        this.tanks[1].readFromNBT(tag, "1");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("power", this.power);
        tag.putInt("progress", this.progress);
        this.tanks[0].writeToNBT(tag, "0");
        this.tanks[1].writeToNBT(tag, "1");
    }

    /** Original {@code serialize}: progress, timing, power, both tanks and the running flag. */
    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("progress", this.progress);
        tag.putInt("processTime", this.processTime);
        tag.putInt("powerRequirement", this.powerRequirement);
        tag.putLong("power", this.power);
        this.tanks[0].writeToNBT(tag, "0");
        this.tanks[1].writeToNBT(tag, "1");
        tag.putBoolean("isOn", this.isOn);
        return tag;
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        this.progress = tag.getInt("progress");
        this.processTime = tag.getInt("processTime");
        this.powerRequirement = tag.getInt("powerRequirement");
        this.power = tag.getLong("power");
        this.tanks[0].readFromNBT(tag, "0");
        this.tanks[1].readFromNBT(tag, "1");
        this.isOn = tag.getBoolean("isOn");
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.handleUpdateTag(packet.getTag());
    }

    /// COPY TOOL ///

    /** Original {@code getSettings}: fluid ids plus the input tank pressure. */
    @Override public CompoundTag getSettings(net.minecraft.world.level.Level level, BlockPos pos) {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("fluidID", getFluidIDToCopy());
        tag.putInt("compression", this.tanks[0].getPressure());
        return tag;
    }

    /** Original {@code pasteSettings}: re-derive the output tank from the compression, then the fluid paste. */
    @Override public void pasteSettings(CompoundTag nbt, int index, net.minecraft.world.level.Level level,
            @Nullable Player player, BlockPos pos) {
        if (nbt.contains("compression")) {
            int compression = nbt.getInt("compression");
            if (compression != this.tanks[0].getPressure()) {
                this.tanks[0].withPressure(compression);
                CompressorRecipe recipe = CompressorRecipes.get(this.tanks[0].getTankType(), compression);
                if (recipe == null) {
                    this.tanks[1].withPressure(compression + 1);
                } else {
                    this.tanks[1].withPressure(recipe.outputPressure()).setTankType(recipe.outputType());
                }
                this.setChanged();
            }
        }
        IFluidCopiable.super.pasteSettings(nbt, index, level, player, pos);
    }

    /** The original base render box; both subclasses override it with their own dimensions. */
    @Override public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition.getX() - 2, this.worldPosition.getY(), this.worldPosition.getZ() - 2,
                this.worldPosition.getX() + 3, this.worldPosition.getY() + 9, this.worldPosition.getZ() + 3);
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.POWER || type == UpgradeType.OVERDRIVE;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_compressor"));
        if (type == UpgradeType.SPEED) {
            info.add(ChatFormatting.GREEN + "Generic compression: " + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "-" + (level == 3 ? 90 : level == 2 ? 80 : level == 1 ? 40 : 0) + "%"));
            info.add(ChatFormatting.GREEN + "Recipe: " + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "-" + (100 - 100 / (level + 1)) + "%"));
        }
        if (type == UpgradeType.POWER) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "-" + (100 - 100 / (level + 1)) + "%"));
        }
        if (type == UpgradeType.OVERDRIVE) {
            info.add(IUpgradeInfoProvider.blinkYes());
        }
    }

    @Override public HashMap<UpgradeType, Integer> getValidUpgrades() {
        HashMap<UpgradeType, Integer> upgrades = new HashMap<>();
        upgrades.put(UpgradeType.SPEED, 3);
        upgrades.put(UpgradeType.POWER, 3);
        upgrades.put(UpgradeType.OVERDRIVE, 9);
        return upgrades;
    }

}
