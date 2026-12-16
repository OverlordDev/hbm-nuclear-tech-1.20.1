package com.hbm.port.machine.gascent;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.gascent.GasCentrifugeRecipes.PseudoFluidType;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.sound.LoopAudio;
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
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineGasCent}.
 *
 * <p>Values are the original ones: {@code maxPower = 100,000}, {@code processingSpeed = 150}
 * ({@code 80} with the gas centrifuge upgrade), {@code 200} HE per tick ({@code 300} with the
 * upgrade), a 2,000 mB UF6 {@link HbmFluidTank}, an 8,000 mB {@link PseudoFluidTank} input and an
 * 8,000 mB pseudo output tank, and seven slots (0-3 output, 4 battery, 5 fluid identifier, 6
 * upgrade). A batch consumes the current pseudo type's {@code fluidConsumed}, produces
 * {@code fluidProduced} and inserts the type's item outputs after
 * {@link #getProcessingSpeed()} ticks.</p>
 *
 * <p>The UF6 tank is converted into the pseudo input every tick while
 * {@code fluidConversions.containsValue(inputTank.getTankType())}, i.e. only for the first stage
 * of a chain. Every ten ticks the machine tries to cascade: the tile on the side opposite the
 * facing direction (the original {@code x - dir.offsetX}) must be another gas centrifuge with the
 * same UF6 tank type; its input is retyped to this machine's output type, its output to that
 * type's {@code outputFluid}, and the output tank is poured over. A machine whose input is LEUF6
 * and that cannot cascade converts 600 mB of its output into six uranium fuel nuggets and one
 * fluorite.</p>
 *
 * <p>Deviations are documented in {@code merge/gascent/NOTES.md}: the battery slot is inert
 * because {@code IBatteryItem} is not ported; the original {@code getTotalWorldTime() % 10} gate is
 * a ten-tick counter so game tests can drive ticks directly; the audio loop, EnergyControl and
 * the item-inventory hazards of 1.7.10 are out of scope.</p>
 */
public class GasCentEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardReceiver, IEnergyReceiver {
    /** {@code TileEntityMachineGasCent.maxPower}. */
    public static final long MAX_POWER = 100_000L;
    /** {@code TileEntityMachineGasCent.processingSpeed}. */
    public static final int PROCESSING_SPEED = 150;
    /** {@code getProcessingSpeed()} with {@code upgrade_gc_speed}: {@code processingSpeed - 70}. */
    public static final int PROCESSING_SPEED_UPGRADED = PROCESSING_SPEED - 70;
    /** Power consumed per tick. */
    public static final int POWER_DRAIN = 200;
    /** Power consumed per tick with {@code upgrade_gc_speed}. */
    public static final int POWER_DRAIN_UPGRADED = 300;
    /** {@code new FluidTank(Fluids.UF6, 2000)}. */
    public static final int TANK_CAPACITY = 2_000;
    /** {@code new PseudoFluidTank(PseudoFluidType.NUF6, 8000)} and the LEUF6 output tank. */
    public static final int PSEUDO_TANK_CAPACITY = 8_000;
    /** The LEUF6 terminal conversion: 600 mB of output per 6 uranium fuel nuggets and 1 fluorite. */
    public static final int LEUF6_CONVERSION_AMOUNT = 600;
    /** {@code worldObj.getTotalWorldTime() % 10 == 0} cascade period. */
    public static final int CASCADE_INTERVAL = 10;

    public static final int SLOT_OUTPUT = 0;
    public static final int OUTPUT_SLOTS = 4;
    public static final int SLOT_BATTERY = 4;
    public static final int SLOT_FLUID = 5;
    public static final int SLOT_UPGRADE = 6;
    public static final int INVENTORY_SIZE = 7;
    /** Original {@code slots_io = {0, 1, 2, 3}}. */
    private static final int[] SLOTS_IO = {0, 1, 2, 3};

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_PROGRESS = 2;
    public static final int DATA_INPUT_FILL = 3;
    public static final int DATA_OUTPUT_FILL = 4;
    public static final int DATA_INPUT_TYPE = 5;
    public static final int DATA_OUTPUT_TYPE = 6;
    public static final int DATA_PROGRESSING = 7;
    public static final int DATA_PROCESSING_SPEED = 8;
    public static final int DATA_TANK_TYPE = 9;
    public static final int DATA_COUNT = 10;

    /** {@code tank}: the only real fluid of the machine, pressure 0. */
    public final HbmFluidTank tank = new HbmFluidTank(HbmFluids.UF6, TANK_CAPACITY);
    /** {@code inputTank}. */
    public final PseudoFluidTank inputTank = new PseudoFluidTank(PseudoFluidType.NUF6, PSEUDO_TANK_CAPACITY);
    /** {@code outputTank}. */
    public final PseudoFluidTank outputTank = new PseudoFluidTank(PseudoFluidType.LEUF6, PSEUDO_TANK_CAPACITY);

    public long power;
    public int progress;
    public boolean isProgressing;
    /** Original {@code audioDuration} spin-up counter; drives the loop pitch ramp. */
    public int audioDuration;
    /** Server loop state for the original {@code block.centrifugeOperate} client loop. */
    public final LoopAudio loopAudio = new LoopAudio();

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private final HbmFluidTank[] tanks = {this.tank};
    private final HbmFluidTank[] receivingTanks = {this.tank};
    private boolean loaded = true;
    private int cascadeTimer;
    private int syncTimer;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            int stored = (int) Math.max(0L, Math.min(power, MAX_POWER));
            return switch (index) {
                case DATA_POWER_LOW -> ShortSync.low(stored);
                case DATA_POWER_HIGH -> ShortSync.high(stored);
                case DATA_PROGRESS -> progress;
                case DATA_INPUT_FILL -> inputTank.getFill();
                case DATA_OUTPUT_FILL -> outputTank.getFill();
                case DATA_INPUT_TYPE -> inputTank.getTankType().getId();
                case DATA_OUTPUT_TYPE -> outputTank.getTankType().getId();
                case DATA_PROGRESSING -> isProgressing ? 1 : 0;
                case DATA_PROCESSING_SPEED -> getProcessingSpeed();
                case DATA_TANK_TYPE -> tank.getTankType().getId();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public GasCentEntity(BlockPos pos, BlockState state) {
        super(GasCentRegistration.MACHINE_GAS_CENT_ENTITY.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, GasCentEntity gasCent) {
        gasCent.tick();
    }

    /** {@code TileEntityMachineGasCent.updateEntity}, server side, minus ports/networkPackNT/audio. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        long oldPower = this.power;
        int oldProgress = this.progress;
        boolean oldProgressing = this.isProgressing;

        // Library.chargeTEFromItems(slots, 4, power, maxPower).
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());
        this.setTankType(SLOT_FLUID);

        if (GasCentrifugeRecipes.fluidConversions.containsValue(this.inputTank.getTankType())) this.attemptConversion();

        if (this.canEnrich()) {
            this.isProgressing = true;
            this.progress++;

            this.power -= this.hasSpeedUpgrade() ? POWER_DRAIN_UPGRADED : POWER_DRAIN;
            if (this.power < 0) {
                this.power = 0;
                this.progress = 0;
            }

            if (this.progress >= this.getProcessingSpeed()) this.enrich();
        } else {
            this.isProgressing = false;
            this.progress = 0;
        }

        if (++this.cascadeTimer >= CASCADE_INTERVAL) {
            this.cascadeTimer = 0;
            this.attemptCascade();
        }

        if (oldPower != this.power || oldProgress != this.progress || oldProgressing != this.isProgressing) this.setChanged();

        this.audioDuration = net.minecraft.util.Mth.clamp(this.audioDuration + (this.isProgressing ? 2 : -3), 0, 60);
        float pitch = (this.audioDuration - 10) / 100F + 0.5F;
        this.loopAudio.tick(this.level, this.worldPosition, this.audioDuration > 10, "block.centrifugeOperate",
                1.0F, pitch, Math.max(20, Math.round(200F / pitch)));

        if (++this.syncTimer >= 50) {
            this.syncTimer = 0;
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    /** {@code canEnrich}. */
    public boolean canEnrich() {
        PseudoFluidType type = this.inputTank.getTankType();
        if (this.power > 0 && this.inputTank.getFill() >= type.getFluidConsumed()
                && this.outputTank.getFill() + type.getFluidProduced() <= this.outputTank.getMaxFill()) {

            ItemStack[] output = type.getOutput();
            if (type.getIfHighSpeed() && !this.hasSpeedUpgrade()) return false;
            if (output == null || output.length < 1) return false;
            return this.canFit(output);
        }
        return false;
    }

    /** {@code enrich}: reset progress, move the pseudo fluid and insert the item outputs. */
    private void enrich() {
        ItemStack[] output = this.inputTank.getTankType().getOutput();
        this.progress = 0;
        this.inputTank.setFill(this.inputTank.getFill() - this.inputTank.getTankType().getFluidConsumed());
        this.outputTank.setFill(this.outputTank.getFill() + this.inputTank.getTankType().getFluidProduced());

        for (ItemStack stack : output) this.addToInventory(stack);
        this.setChanged();
    }

    /** {@code attemptConversion}: UF6 into the pseudo input while it is the first chain stage. */
    private void attemptConversion() {
        if (this.inputTank.getFill() < this.inputTank.getMaxFill() && this.tank.getFill() > 0) {
            int fill = Math.min(this.inputTank.getMaxFill() - this.inputTank.getFill(), this.tank.getFill());
            this.tank.setFill(this.tank.getFill() - fill);
            this.inputTank.setFill(this.inputTank.getFill() + fill);
        }
    }

    /** {@code setTankType(int)}: a fluid identifier in the slot re-types the real and pseudo tanks. */
    public void setTankType(int slot) {
        ItemStack stack = this.items.get(slot);
        if (stack.getItem() instanceof ItemFluidIdentifier) {
            HbmFluid newType = ItemFluidIdentifier.getPrimary(stack);
            if (this.tank.getTankType() != newType) {
                PseudoFluidType pseudo = GasCentrifugeRecipes.fluidConversions.get(newType);
                if (pseudo != null) {
                    this.inputTank.setTankType(pseudo);
                    this.outputTank.setTankType(pseudo.getOutputType());
                    this.tank.setTankType(newType);
                }
            }
        }
    }

    /** The ten-tick block of {@code updateEntity}: cascade first, otherwise the LEUF6 terminal step. */
    public void attemptCascade() {
        if (this.level == null) return;
        Direction dir = this.getFacing();
        BlockEntity neighbour = this.level.getBlockEntity(this.worldPosition.relative(dir.getOpposite()));

        if (!this.attemptTransfer(neighbour) && this.inputTank.getTankType() == PseudoFluidType.LEUF6) {
            ItemStack[] converted = {
                    GasCentrifugeRecipes.stack("nugget_uranium_fuel", 6),
                    GasCentrifugeRecipes.stack("fluorite", 1)
            };

            if (this.outputTank.getFill() >= LEUF6_CONVERSION_AMOUNT && this.canFit(converted)) {
                this.outputTank.setFill(this.outputTank.getFill() - LEUF6_CONVERSION_AMOUNT);
                for (ItemStack stack : converted) this.addToInventory(stack);
                this.setChanged();
            }
        }
    }

    /** {@code attemptTransfer}: the original direction, tank-type and fill rules, unchanged. */
    public boolean attemptTransfer(@Nullable BlockEntity be) {
        if (be instanceof GasCentEntity cent) {
            if (cent.tank.getTankType() == this.tank.getTankType()) {
                if (cent.inputTank.getTankType() != this.outputTank.getTankType()
                        && this.outputTank.getTankType() != PseudoFluidType.NONE) {
                    cent.inputTank.setTankType(this.outputTank.getTankType());
                    cent.outputTank.setTankType(this.outputTank.getTankType().getOutputType());
                }

                if (cent.inputTank.getFill() < cent.inputTank.getMaxFill() && this.outputTank.getFill() > 0) {
                    int fill = Math.min(cent.inputTank.getMaxFill() - cent.inputTank.getFill(), this.outputTank.getFill());
                    this.outputTank.setFill(this.outputTank.getFill() - fill);
                    cent.inputTank.setFill(cent.inputTank.getFill() + fill);
                }
                return true;
            }
        }
        return false;
    }

    public Direction getFacing() {
        return this.getBlockState().getValue(GasCentBlock.FACING);
    }

    public boolean hasSpeedUpgrade() {
        return this.items.get(SLOT_UPGRADE).is(GasCentRegistration.UPGRADE_GC_SPEED.get());
    }

    /** {@code getProcessingSpeed()}. */
    public int getProcessingSpeed() {
        return this.hasSpeedUpgrade() ? PROCESSING_SPEED_UPGRADED : PROCESSING_SPEED;
    }

    /** {@code getCentrifugeProgressScaled}. */
    public int getCentrifugeProgressScaled(int scale) {
        return this.progress * scale / this.getProcessingSpeed();
    }

    /** {@code getPowerRemainingScaled}. */
    public long getPowerRemainingScaled(int scale) {
        return this.power * scale / MAX_POWER;
    }

    /// ITEM SPACE HELPERS, the port of InventoryUtil.doesArrayHaveSpace/tryAddItemToInventory ///

    private boolean canFit(ItemStack[] stacks) {
        ItemStack[] copy = new ItemStack[OUTPUT_SLOTS];
        for (int i = 0; i < OUTPUT_SLOTS; i++) copy[i] = this.items.get(SLOT_OUTPUT + i).copy();
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) continue;
            if (!addToArray(copy, stack.copy())) return false;
        }
        return true;
    }

    private static boolean addToArray(ItemStack[] slots, ItemStack stack) {
        if (stack.isEmpty()) return true;
        for (ItemStack existing : slots) {
            if (existing.isEmpty() || !ItemStack.isSameItemSameTags(existing, stack)) continue;
            int transfer = Math.min(stack.getCount(), existing.getMaxStackSize() - existing.getCount());
            if (transfer > 0) {
                existing.grow(transfer);
                stack.shrink(transfer);
                if (stack.isEmpty()) return true;
            }
        }
        for (int i = 0; i < slots.length; i++) {
            if (slots[i].isEmpty()) {
                slots[i] = stack;
                return true;
            }
        }
        return false;
    }

    private void addToInventory(ItemStack stack) {
        if (stack.isEmpty()) return;
        for (int i = SLOT_OUTPUT; i < SLOT_OUTPUT + OUTPUT_SLOTS; i++) {
            ItemStack existing = this.items.get(i);
            if (existing.isEmpty() || !ItemStack.isSameItemSameTags(existing, stack)) continue;
            int transfer = Math.min(stack.getCount(), existing.getMaxStackSize() - existing.getCount());
            if (transfer > 0) {
                existing.grow(transfer);
                stack.shrink(transfer);
                if (stack.isEmpty()) return;
            }
        }
        for (int i = SLOT_OUTPUT; i < SLOT_OUTPUT + OUTPUT_SLOTS; i++) {
            if (this.items.get(i).isEmpty()) {
                this.items.set(i, stack);
                return;
            }
        }
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() {
        return Component.translatable("container.hbm.machineGasCent");
    }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new GasCentMenu(id, inventory, this, this.data);
    }

    public ContainerData data() {
        return this.data;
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

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    /**
     * Original {@code isItemValidForSlot} is the base {@code false}; the identifier and upgrade
     * slots are made usable here because the port's menu slots consult this method, while the
     * original container only inserted them through its own transfer rules.
     */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_FLUID) return stack.getItem() instanceof ItemFluidIdentifier;
        if (slot == SLOT_UPGRADE) return stack.is(GasCentRegistration.UPGRADE_GC_SPEED.get());
        return false;
    }

    @Override public int[] getSlotsForFace(Direction side) { return SLOTS_IO; }
    /** Original automation could not insert anything ({@code isItemValidForSlot} is false). */
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }
    /** Original {@code canExtractItem}: {@code i < 4}. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot < OUTPUT_SLOTS; }

    /// FLUID AND ENERGY NETWORK ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return this.receivingTanks; }
    /** {@code TileEntityMachineGasCent.getPorts()}: the core with all six faces. */
    public List<GasCentLayout.Port> getPorts() {
        return GasCentLayout.ports(this.worldPosition);
    }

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
        this.progress = tag.getShort("progress");
        this.tank.readFromNBT(tag, "tank");
        this.inputTank.readFromNBT(tag, "inputTank");
        this.outputTank.readFromNBT(tag, "outputTank");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("power", this.power);
        tag.putShort("progress", (short) this.progress);
        this.tank.writeToNBT(tag, "tank");
        this.inputTank.writeToNBT(tag, "inputTank");
        this.outputTank.writeToNBT(tag, "outputTank");
    }

    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("power", this.power);
        tag.putInt("progress", this.progress);
        tag.putBoolean("isProgressing", this.isProgressing);
        tag.putInt("inputFill", this.inputTank.getFill());
        tag.putInt("outputFill", this.outputTank.getFill());
        tag.putString("inputType", this.inputTank.getTankType().name);
        tag.putString("outputType", this.outputTank.getTankType().name);
        this.tank.writeToNBT(tag, "tank");
        return tag;
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        this.power = tag.getLong("power");
        this.progress = tag.getInt("progress");
        this.isProgressing = tag.getBoolean("isProgressing");
        this.inputTank.setFill(tag.getInt("inputFill"));
        this.outputTank.setFill(tag.getInt("outputFill"));
        this.inputTank.setTankType(PseudoFluidType.byName(tag.getString("inputType")));
        this.outputTank.setTankType(PseudoFluidType.byName(tag.getString("outputType")));
        this.tank.readFromNBT(tag, "tank");
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.handleUpdateTag(packet.getTag());
    }

    @Override public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition.getX(), this.worldPosition.getY(), this.worldPosition.getZ(),
                this.worldPosition.getX() + 1, this.worldPosition.getY() + 4, this.worldPosition.getZ() + 1);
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
}
