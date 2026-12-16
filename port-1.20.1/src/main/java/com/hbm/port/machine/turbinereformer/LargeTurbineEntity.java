package com.hbm.port.machine.turbinereformer;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.fluid.trait.FT_Coolable;
import com.hbm.port.api.fluid.trait.FT_Coolable.CoolingType;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineLargeTurbine}.
 *
 * <p>Values are the original ones: a 100,000,000 HE buffer, a 512,000 mB STEAM input tank, a
 * 10,240,000 mB SPENTSTEAM output tank, {@code efficiency = 1.0}, seven slots and the original
 * operation maths. Every tick the buffer loses 5% ({@code power *= 0.95}), then the STEAM
 * {@link FT_Coolable} step is applied in whole 100 mB operations: the cap is
 * {@code ceil(input / 100 / 5F)} (at least 20% of the current fill, rounded up), limited by the
 * whole input and by the free space of the output tank. Each operation consumes 100 mB, produces
 * 1 mB of spent steam and 200 HE, exactly the {@code FT_Coolable(SPENTSTEAM, 100, 1, 200)} values
 * registered on STEAM.</p>
 *
 * <p>The rotor animation is the original client arithmetic ({@code fanAcceleration} moves by
 * {@code 0.075F + audioDesync} up to 15 and by {@code -0.1F} down to 0, the rotor advances by the
 * acceleration and wraps at 360). The audio loop and its volume/pitch shaping are not ported; the
 * random {@code audioDesync} offset is kept because it is part of the acceleration. There is no
 * TESR, so the rotor only exists as state for a future renderer.</p>
 *
 * <p>Deviations, all documented in {@code merge/turbinereformer/NOTES.md}:
 * {@code Library.chargeItemsFromTE} is omitted because the port has no {@code IBatteryItem} API, so
 * the battery slot is inert; {@code TilePort}/{@code setupAllPorts} are replaced by the three
 * passive port proxies; the GUI sync uses {@link ContainerData} plus a 50-tick block update
 * instead of {@code networkPackNT}; the audio loop, {@code IFluidCopiable}, OpenComputers,
 * {@code IInfoProviderEC} and the {@code getRenderBoundingBox} override are not ported.</p>
 */
public class LargeTurbineEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IEnergyProvider, IFluidCopiable{
    /** {@code TileEntityMachineLargeTurbine.maxPower}. */
    public static final long MAX_POWER = 100_000_000L;
    /** {@code TileEntityMachineLargeTurbine.inputTankSize}. */
    public static final int INPUT_CAPACITY = 512_000;
    /** {@code TileEntityMachineLargeTurbine.outputTankSize}. */
    public static final int OUTPUT_CAPACITY = 10_240_000;
    /** {@code TileEntityMachineLargeTurbine.efficiency}. */
    public static final double EFFICIENCY = 1.0D;
    /** {@code super(7)}. */
    public static final int INVENTORY_SIZE = 7;

    public static final int SLOT_FLUID_ID = 0;
    public static final int SLOT_INPUT_CAN_OUT = 1;
    public static final int SLOT_INPUT_CAN_IN = 2;
    public static final int SLOT_INPUT_CAN_EMPTY = 3;
    public static final int SLOT_BATTERY = 4;
    public static final int SLOT_OUTPUT_CAN_IN = 5;
    public static final int SLOT_OUTPUT_CAN_OUT = 6;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_TANK_FILL = 2;
    public static final int DATA_TANK_TYPE = 6;
    public static final int DATA_OPERATIONAL = 8;
    public static final int DATA_COUNT = 9;

    /** {@code tanks}: index 0 receives STEAM, index 1 sends SPENTSTEAM. */
    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.STEAM, INPUT_CAPACITY),
            new HbmFluidTank(HbmFluids.SPENTSTEAM, OUTPUT_CAPACITY)
    };

    public long power;
    /** The original {@code info} triple: consumed mB, produced mB and generated HE of the tick. */
    public double[] info = new double[3];
    /** Original {@code operational}; only assigned while the input has a coolable trait. */
    public boolean operational;
    /** The original client-side animation state. */
    public float rotor;
    public float lastRotor;
    public float fanAcceleration;
    /** {@code Random#nextFloat() * 0.05F} in the constructor. */
    public final float audioDesync;
    /** Client-side: {@code shouldTurn} from the last sync. */
    public boolean shouldTurn;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            if (index == DATA_POWER_LOW) return (int) (power & 0xFFFFL);
            if (index == DATA_POWER_HIGH) return (int) (power >>> 16);
            if (index == DATA_OPERATIONAL) return operational ? 1 : 0;
            if (index >= DATA_TANK_FILL && index < DATA_TANK_FILL + tanks.length * 2) {
                int tank = (index - DATA_TANK_FILL) / 2;
                return (index - DATA_TANK_FILL) % 2 == 0 ? tanks[tank].getFill() & 0xFFFF : tanks[tank].getFill() >>> 16;
            }
            if (index >= DATA_TANK_TYPE && index < DATA_TANK_TYPE + tanks.length) {
                return tanks[index - DATA_TANK_TYPE].getTankType().getId();
            }
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public LargeTurbineEntity(BlockPos pos, BlockState state) {
        super(TurbineReformerRegistration.MACHINE_LARGE_TURBINE_ENTITY.get(), pos, state);
        this.audioDesync = new Random().nextFloat() * 0.05F;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LargeTurbineEntity turbine) {
        turbine.tick();
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, LargeTurbineEntity turbine) {
        turbine.tickClientAnimation();
    }

    /** {@code TileEntityMachineLargeTurbine.updateEntity}, server side, minus battery/ports/packets. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        this.info = new double[3];
        this.applyIdentifierSlot();
        boolean changed = FluidContainerSlots.drainInto(this.tanks[0], this.items, SLOT_INPUT_CAN_IN, SLOT_INPUT_CAN_EMPTY);
        // Library.chargeItemsFromTE(slots, 4, power, maxPower), before the 0.95 drain.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeItemsFromTE(this.items, SLOT_BATTERY, this.power, this.getMaxPower());
        changed |= this.power != powerBeforeBattery;
        this.power = (long) (this.power * 0.95D);

        HbmFluid in = this.tanks[0].getTankType();
        boolean valid = false;
        FT_Coolable trait = in.getTrait(FT_Coolable.class);
        if (trait != null) {
            double eff = trait.getEfficiency(CoolingType.TURBINE) * EFFICIENCY;
            if (eff > 0 && trait.coolsTo != null) {
                this.tanks[1].setTankType(trait.coolsTo);
                int inputOps = this.tanks[0].getFill() / trait.amountReq;
                int outputOps = (this.tanks[1].getMaxFill() - this.tanks[1].getFill()) / trait.amountProduced;
                int cap = (int) Math.ceil(this.tanks[0].getFill() / trait.amountReq / 5F);
                int ops = Math.min(inputOps, Math.min(outputOps, cap));
                this.tanks[0].setFill(this.tanks[0].getFill() - ops * trait.amountReq);
                this.tanks[1].setFill(this.tanks[1].getFill() + ops * trait.amountProduced);
                this.power += (long) (ops * trait.heatEnergy * eff);
                this.info[0] = ops * trait.amountReq;
                this.info[1] = ops * trait.amountProduced;
                this.info[2] = ops * trait.heatEnergy * eff;
                valid = true;
                this.operational = ops > 0;
                changed = true;
            }
        }
        if (!valid) {
            changed |= this.tanks[1].getTankType() != HbmFluids.NONE;
            this.tanks[1].setTankType(HbmFluids.NONE);
        }
        if (this.power > MAX_POWER) this.power = MAX_POWER;

        changed |= FluidContainerSlots.fillFrom(this.tanks[1], this.items, SLOT_OUTPUT_CAN_IN, SLOT_OUTPUT_CAN_OUT);
        if (changed) this.setChanged();

        if (this.level.getGameTime() % 50L == 0L) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    /** {@code tanks[0].setType(0, 1, slots)}: a fluid identifier in slot 0 retypes the input tank. */
    private void applyIdentifierSlot() {
        ItemStack stack = this.items.get(SLOT_FLUID_ID);
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemFluidIdentifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(stack);
        if (this.tanks[0].getTankType() != type) this.tanks[0].setTankType(type);
    }

    /** The original client branch of {@code updateEntity}: rotor and fan acceleration only. */
    public void tickClientAnimation() {
        this.lastRotor = this.rotor;
        this.rotor += this.fanAcceleration;
        if (this.rotor >= 360F) {
            this.rotor -= 360F;
            this.lastRotor -= 360F;
        }
        if (this.shouldTurn) {
            this.fanAcceleration = Math.max(0F, Math.min(15F, this.fanAcceleration += 0.075F + this.audioDesync));
        } else {
            this.fanAcceleration = Math.max(0F, Math.min(15F, this.fanAcceleration -= 0.1F));
        }
    }

    /** The original local {@code turbineSpeed = fanAcceleration / 15F}. */
    public float getTurbineSpeed() {
        return this.fanAcceleration / 15F;
    }

    public long getPowerScaled(long scale) {
        return (this.power * scale) / MAX_POWER;
    }

    public ContainerData data() {
        return this.data;
    }

    /** {@code TileEntityMachineLargeTurbine.getPorts()}: three core-relative port cells. */
    public List<LargeTurbineLayout.Port> getPorts() {
        BlockState state = this.getBlockState();
        Direction facing = state.hasProperty(LargeTurbineBlock.FACING) ? state.getValue(LargeTurbineBlock.FACING) : Direction.NORTH;
        return LargeTurbineLayout.ports(this.worldPosition, facing);
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() {
        return Component.translatable("container.hbm.machineLargeTurbine");
    }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new LargeTurbineMenu(id, inventory, this, this.data);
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
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{}; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[1]}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0]}; }

    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        this.loaded = false;
        super.setRemoved();
    }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = Math.max(0L, Math.min(power, MAX_POWER)); }
    @Override public long getMaxPower() { return MAX_POWER; }

    /// NBT AND SYNC ///

    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        tag.putBoolean("operational", this.operational);
        return tag;
    }

    @Override @Nullable public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.tanks[0].readFromNBT(tag, "water");
        this.tanks[1].readFromNBT(tag, "steam");
        this.power = tag.getLong("power");
        if (tag.contains("operational")) this.shouldTurn = tag.getBoolean("operational");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        this.tanks[0].writeToNBT(tag, "water");
        this.tanks[1].writeToNBT(tag, "steam");
        tag.putLong("power", this.power);
    }
}
