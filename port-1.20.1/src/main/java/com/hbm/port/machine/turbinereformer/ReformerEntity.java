package com.hbm.port.machine.turbinereformer;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.persist.IPersistentNBT;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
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
 * Port of {@code com.hbm.tileentity.machine.oil.TileEntityMachineCatalyticReformer}.
 *
 * <p>Values are the original ones: a 1,000,000 HE buffer, eleven slots, a 64,000 mB NAPHTHA input
 * tank and three 24,000 mB output tanks (REFORMATE, PETROLEUM, HYDROGEN). One operation consumes
 * 100 mB of the input and 20,000 HE, needs a catalytic converter in slot 10 and adds the recipe's
 * three outputs; the output tanks are retyped from the recipe every tick, which also voids them
 * exactly like the original {@code setTankType} does.</p>
 *
 * <p>Deviations, all documented in {@code merge/turbinereformer/NOTES.md}:
 * {@code Library.chargeTEFromItems} is omitted because the port has no {@code IBatteryItem} API, so
 * the battery slot is inert; {@code TilePort}/{@code setupAllPorts} are replaced by the six
 * passive port proxies; the GUI sync uses {@link ContainerData} instead of {@code networkPackNT};
 * {@code IPersistentNBT} (tank contents kept in the dropped item), {@code IFluidCopiable}, the
 * {@code getRenderBoundingBox} override and the TESR are not ported.</p>
 */
public class ReformerEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IEnergyReceiver, IFluidCopiable, IPersistentNBT {
    /** {@code TileEntityMachineCatalyticReformer.maxPower}. */
    public static final long MAX_POWER = 1_000_000L;
    /** {@code new FluidTank(Fluids.NAPHTHA, 64_000)}. */
    public static final int INPUT_CAPACITY = 64_000;
    /** The three {@code new FluidTank(..., 24_000)} output tanks. */
    public static final int OUTPUT_CAPACITY = 24_000;
    /** {@code tanks[0].getFill() < 100} in {@code reform()}. */
    public static final int INPUT_PER_OPERATION = 100;
    /** {@code if(power < 20_000)} in {@code reform()}. */
    public static final int POWER_PER_OPERATION = 20_000;
    /** {@code super(11)}. */
    public static final int INVENTORY_SIZE = 11;

    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_INPUT_CAN_IN = 1;
    public static final int SLOT_INPUT_CAN_OUT = 2;
    public static final int SLOT_REFORMATE_IN = 3;
    public static final int SLOT_REFORMATE_OUT = 4;
    public static final int SLOT_GAS_IN = 5;
    public static final int SLOT_GAS_OUT = 6;
    public static final int SLOT_HYDROGEN_IN = 7;
    public static final int SLOT_HYDROGEN_OUT = 8;
    public static final int SLOT_FLUID_ID = 9;
    public static final int SLOT_CATALYST = 10;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_TANK_FILL = 2;
    public static final int DATA_TANK_TYPE = 10;
    public static final int DATA_ACTIVE = 14;
    public static final int DATA_COUNT = 15;

    /** {@code tanks}: index 0 NAPHTHA, 1 REFORMATE, 2 PETROLEUM, 3 HYDROGEN. */
    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.NAPHTHA, INPUT_CAPACITY),
            new HbmFluidTank(HbmFluids.REFORMATE, OUTPUT_CAPACITY),
            new HbmFluidTank(HbmFluids.PETROLEUM, OUTPUT_CAPACITY),
            new HbmFluidTank(HbmFluids.HYDROGEN, OUTPUT_CAPACITY)
    };

    public long power;
    public boolean active;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            if (index == DATA_POWER_LOW) return (int) (power & 0xFFFFL);
            if (index == DATA_POWER_HIGH) return (int) (power >>> 16);
            if (index == DATA_ACTIVE) return active ? 1 : 0;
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

    public ReformerEntity(BlockPos pos, BlockState state) {
        super(TurbineReformerRegistration.MACHINE_CATALYTIC_REFORMER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ReformerEntity reformer) {
        reformer.tick();
    }

    /** {@code TileEntityMachineCatalyticReformer.updateEntity}, server side, minus battery/ports/packets. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;
        this.active = false;

        // Library.chargeTEFromItems(slots, 0, power, maxPower), after the port pass.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());
        this.applyIdentifierSlot();
        boolean changed = this.power != powerBeforeBattery;
        changed |= FluidContainerSlots.drainInto(this.tanks[0], this.items, SLOT_INPUT_CAN_IN, SLOT_INPUT_CAN_OUT);
        changed |= this.reform();

        changed |= FluidContainerSlots.fillFrom(this.tanks[1], this.items, SLOT_REFORMATE_IN, SLOT_REFORMATE_OUT);
        changed |= FluidContainerSlots.fillFrom(this.tanks[2], this.items, SLOT_GAS_IN, SLOT_GAS_OUT);
        changed |= FluidContainerSlots.fillFrom(this.tanks[3], this.items, SLOT_HYDROGEN_IN, SLOT_HYDROGEN_OUT);

        if (changed) this.setChanged();
    }

    /** {@code tanks[0].setType(9, slots)}: a fluid identifier in slot 9 retypes the input tank. */
    private void applyIdentifierSlot() {
        ItemStack stack = this.items.get(SLOT_FLUID_ID);
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemFluidIdentifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(stack);
        if (this.tanks[0].getTankType() != type) this.tanks[0].setTankType(type);
    }

    /**
     * {@code reform()}: look up the recipe for the input tank type, retype the three output tanks,
     * then run one 100 mB / 20,000 HE operation if the catalyst is present and the outputs fit.
     */
    private boolean reform() {
        ReformingRecipe recipe = ReformingRecipes.find(this.level, this.tanks[0].getTankType());
        if (recipe == null) {
            boolean changed = false;
            for (int i = 1; i < this.tanks.length; i++) {
                changed |= this.tanks[i].getTankType() != HbmFluids.NONE;
                this.tanks[i].setTankType(HbmFluids.NONE);
            }
            return changed;
        }

        boolean changed = retype(this.tanks[1], recipe.output1().fluid());
        changed |= retype(this.tanks[2], recipe.output2().fluid());
        changed |= retype(this.tanks[3], recipe.output3().fluid());

        if (this.power < POWER_PER_OPERATION) return changed;
        if (this.tanks[0].getFill() < INPUT_PER_OPERATION) return changed;
        ItemStack catalyst = this.items.get(SLOT_CATALYST);
        if (catalyst.isEmpty() || catalyst.getItem() != TurbineReformerRegistration.catalyticConverter()) return changed;
        if (this.tanks[1].getFill() + recipe.output1().amount() > this.tanks[1].getMaxFill()) return changed;
        if (this.tanks[2].getFill() + recipe.output2().amount() > this.tanks[2].getMaxFill()) return changed;
        if (this.tanks[3].getFill() + recipe.output3().amount() > this.tanks[3].getMaxFill()) return changed;

        this.tanks[0].setFill(this.tanks[0].getFill() - INPUT_PER_OPERATION);
        this.tanks[1].setFill(this.tanks[1].getFill() + recipe.output1().amount());
        this.tanks[2].setFill(this.tanks[2].getFill() + recipe.output2().amount());
        this.tanks[3].setFill(this.tanks[3].getFill() + recipe.output3().amount());
        this.power -= POWER_PER_OPERATION;
        this.active = true;
        return true;
    }

    private static boolean retype(HbmFluidTank tank, HbmFluid type) {
        if (tank.getTankType() == type) return false;
        tank.setTankType(type);
        return true;
    }

    public ContainerData data() {
        return this.data;
    }

    /** {@code TileEntityMachineCatalyticReformer.getPorts()}: six core-relative port cells. */
    public List<ReformerLayout.Port> getPorts() {
        BlockState state = this.getBlockState();
        Direction facing = state.hasProperty(ReformerBlock.FACING) ? state.getValue(ReformerBlock.FACING) : Direction.NORTH;
        return ReformerLayout.ports(this.worldPosition, facing);
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() {
        return Component.translatable("container.hbm.catalyticReformer");
    }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ReformerMenu(id, inventory, this, this.data);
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
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[1], this.tanks[2], this.tanks[3]}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0]}; }

    /** {@code canConnect(type, dir)}: every side except the bottom one. */
    @Override public boolean canConnect(HbmFluid type, Direction side) { return side != null && side != Direction.DOWN; }
    /** {@code canConnect(dir)}: every side except the bottom one. */
    @Override public boolean canConnect(Direction side) { return side != null && side != Direction.DOWN; }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = Math.max(0L, Math.min(power, MAX_POWER)); }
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

    /// NBT ///

    /// PERSISTENT ITEM NBT ///

    /** {@code TileEntityMachineCatalyticReformer.writeNBT}: the four tanks under numeric keys. */
    @Override public void writePersistentNBT(CompoundTag nbt) {
        if (this.tanks[0].getFill() == 0 && this.tanks[1].getFill() == 0 && this.tanks[2].getFill() == 0 && this.tanks[3].getFill() == 0) return;
        CompoundTag data = new CompoundTag();
        this.tanks[0].writeToNBT(data, "0");
        this.tanks[1].writeToNBT(data, "1");
        this.tanks[2].writeToNBT(data, "2");
        this.tanks[3].writeToNBT(data, "3");
        nbt.put(NBT_PERSISTENT_KEY, data);
    }

    @Override public void readPersistentNBT(CompoundTag nbt) {
        CompoundTag data = nbt.getCompound(NBT_PERSISTENT_KEY);
        this.tanks[0].readFromNBT(data, "0");
        this.tanks[1].readFromNBT(data, "1");
        this.tanks[2].readFromNBT(data, "2");
        this.tanks[3].readFromNBT(data, "3");
        if (this.level != null) this.setChanged();
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.power = tag.getLong("power");
        this.tanks[0].readFromNBT(tag, "input");
        this.tanks[1].readFromNBT(tag, "o1");
        this.tanks[2].readFromNBT(tag, "o2");
        this.tanks[3].readFromNBT(tag, "o3");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("power", this.power);
        this.tanks[0].writeToNBT(tag, "input");
        this.tanks[1].writeToNBT(tag, "o1");
        this.tanks[2].writeToNBT(tag, "o2");
        this.tanks[3].writeToNBT(tag, "o3");
    }
}
