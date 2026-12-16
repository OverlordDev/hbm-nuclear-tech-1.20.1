package com.hbm.port.machine.pyrocoker;

import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.tileport.PortDefs;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.api.tile.IHeatSource;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.pollution.PollutionHandler;
import com.hbm.port.pollution.PollutionSources;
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
 * Port of {@code com.hbm.tileentity.machine.oil.TileEntityMachineCoker}.
 *
 * <p>Values are the original ones: {@code processTime = 20,000}, {@code maxHeat = 100,000},
 * {@code diffusion = 0.25}, a 16,000 mB HEAVYOIL input tank, an 8,000 mB byproduct tank, two slots
 * and the {@code heat / 100} TU per tick burn. The coker needs no power: it pulls heat from an
 * {@link IHeatSource} directly below, converts it into progress and decays when no source is
 * present, exactly like {@code tryPullHeat}.</p>
 *
 * <p>Deviations, all documented in {@code merge/pyrocoker/NOTES.md}: the pollution gate uses a
 * per-tile five-tick counter instead of {@code world.getTotalWorldTime() % 5} so tests are
 * deterministic (the same substitution the ported catalytic cracker uses); the OpenComputers
 * component, the {@code networkPackNT} sync, the tower particle effect and {@code IFluidCopiable}
 * are not ported; the GUI sync uses {@link ContainerData}.</p>
 */
public class CokerEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IFluidCopiable, IPortManaged {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 2, worldPosition.getY(), worldPosition.getZ() - 2,
                worldPosition.getX() + 3, worldPosition.getY() + 23, worldPosition.getZ() + 3);
    }

    /** {@code processTime}: TU needed for one operation. */
    public static final int PROCESS_TIME = 20_000;
    /** {@code maxHeat}. */
    public static final int MAX_HEAT = 100_000;
    /** {@code diffusion}. */
    public static final double DIFFUSION = 0.25D;
    /** {@code new FluidTank(Fluids.HEAVYOIL, 16_000)}. */
    public static final int INPUT_TANK_CAPACITY = 16_000;
    /** {@code new FluidTank(Fluids.OIL_COKER, 8_000)}. */
    public static final int OUTPUT_TANK_CAPACITY = 8_000;
    /** {@code super(2)}. */
    public static final int INVENTORY_SIZE = 2;
    /** {@code if(wasOn && worldObj.getTotalWorldTime() % 5 == 0)}. */
    public static final int POLLUTION_INTERVAL = 5;

    public static final int SLOT_INPUT = 0;
    public static final int SLOT_OUTPUT = 1;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_HEAT_LOW = 1;
    public static final int DATA_HEAT_HIGH = 2;
    public static final int DATA_ACTIVE = 3;
    public static final int DATA_IN_FILL_LOW = 4;
    public static final int DATA_IN_FILL_HIGH = 5;
    public static final int DATA_IN_TYPE = 6;
    public static final int DATA_OUT_FILL_LOW = 7;
    public static final int DATA_OUT_FILL_HIGH = 8;
    public static final int DATA_OUT_TYPE = 9;
    public static final int DATA_COUNT = 10;

    /** {@code tanks[0]} receives oil, {@code tanks[1]} sends the byproduct. */
    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.HEAVYOIL, INPUT_TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.OIL_COKER, OUTPUT_TANK_CAPACITY)
    };

    public boolean wasOn;
    public int progress;
    public int heat;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private boolean loaded = true;
    private int pollutionTicks;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_HEAT_LOW -> ShortSync.low(heat);
                case DATA_HEAT_HIGH -> ShortSync.high(heat);
                case DATA_ACTIVE -> wasOn ? 1 : 0;
                case DATA_IN_FILL_LOW -> ShortSync.low(tanks[0].getFill());
                case DATA_IN_FILL_HIGH -> ShortSync.high(tanks[0].getFill());
                case DATA_IN_TYPE -> tanks[0].getTankType().getId();
                case DATA_OUT_FILL_LOW -> ShortSync.low(tanks[1].getFill());
                case DATA_OUT_FILL_HIGH -> ShortSync.high(tanks[1].getFill());
                case DATA_OUT_TYPE -> tanks[1].getTankType().getId();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public CokerEntity(BlockPos pos, BlockState state) {
        super(PyroCokerRegistration.MACHINE_COKER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CokerEntity coker) {
        coker.tick();
    }
    /** {@code setupFluidPorts}/{@code updatePortFIFO.} group. */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] portDefs;

    /** Layout ports as {@code TilePort} definitions, cached like the original {@code cachedPorts}. */
    public PortDef[] getTilePorts() {
        if (this.portDefs == null) {
            this.portDefs = PortDefs.groupByCell(getPorts(), CokerLayout.Port::pos, CokerLayout.Port::side);
        }
        return this.portDefs;
    }


    /** {@code TileEntityMachineCoker.updateEntity}, server side, minus ports/packets/OC. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            this.ports.setupFluidPorts(getTilePorts());
            this.ports.updatePortFIFO(serverLevel);
        }

        this.applyIdentifierSlot();
        this.tryPullHeat();

        this.wasOn = false;
        boolean changed = false;

        if (this.canProcess()) {
            int burn = this.heat / 100;

            if (burn > 0) {
                this.wasOn = true;
                this.progress += burn;
                this.heat -= burn;
                changed = true;

                if (this.progress >= PROCESS_TIME) {
                    this.progress -= PROCESS_TIME;
                    this.finishOperation();
                }

                if (++this.pollutionTicks >= POLLUTION_INTERVAL) {
                    this.pollutionTicks = 0;
                    PollutionHandler.pollute(this.level, this.worldPosition, PollutionType.SOOT,
                            PollutionSources.COKER_SOOT);
                }
            }
        }

        if (changed) this.setChanged();
    }

    /** {@code tanks[0].setType(0, slots)}: the input slot doubles as the fluid identifier slot. */
    private void applyIdentifierSlot() {
        ItemStack stack = this.items.get(SLOT_INPUT);
        if (!(stack.getItem() instanceof ItemFluidIdentifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(stack);
        if (this.tanks[0].getTankType() != type) this.tanks[0].setTankType(type);
    }

    /** {@code CokerRecipes.getOutput(tanks[0].getTankType())}. */
    @Nullable public CokerRecipe getRecipe() {
        if (this.level == null) return null;
        return CokerRecipes.find(this.level, this.tanks[0].getTankType());
    }

    /** {@code canProcess}: recipe, input amount, byproduct room and output stack. */
    public boolean canProcess() {
        CokerRecipe recipe = this.getRecipe();
        if (recipe == null) return false;

        if (recipe.hasByproduct()) this.tanks[1].setTankType(recipe.byproduct().fluid());

        if (this.tanks[0].getFill() < recipe.inputAmount()) return false;
        if (recipe.hasByproduct() && recipe.byproduct().amount() + this.tanks[1].getFill() > this.tanks[1].getMaxFill()) return false;

        ItemStack output = this.items.get(SLOT_OUTPUT);
        if (recipe.hasOutput() && !output.isEmpty()) {
            ItemStack expected = recipe.output();
            if (expected.getItem() != output.getItem() || expected.getDamageValue() != output.getDamageValue()) return false;
            if (expected.getCount() + output.getCount() > expected.getMaxStackSize()) return false;
        }

        return true;
    }

    /** The body of the original {@code progress >= processTime} branch. */
    private void finishOperation() {
        CokerRecipe recipe = this.getRecipe();
        if (recipe == null) return;

        if (recipe.hasOutput()) {
            ItemStack output = this.items.get(SLOT_OUTPUT);
            if (output.isEmpty()) {
                this.items.set(SLOT_OUTPUT, recipe.output());
            } else {
                output.grow(recipe.output().getCount());
            }
        }

        if (recipe.hasByproduct()) this.tanks[1].setFill(this.tanks[1].getFill() + recipe.byproduct().amount());

        this.tanks[0].setFill(this.tanks[0].getFill() - recipe.inputAmount());
    }

    /** {@code tryPullHeat}: {@code ceil(diff * 0.25)} from below, else the 0.1% decay. */
    protected void tryPullHeat() {
        if (this.level == null) return;
        if (this.heat >= MAX_HEAT) return;

        BlockEntity below = this.level.getBlockEntity(this.worldPosition.below());
        if (below instanceof IHeatSource source) {
            int diff = source.getHeatStored() - this.heat;

            if (diff == 0) return;

            if (diff > 0) {
                diff = (int) Math.ceil(diff * DIFFUSION);
                source.useUpHeat(diff);
                this.heat += diff;
                if (this.heat > MAX_HEAT) this.heat = MAX_HEAT;
                return;
            }
        }

        this.heat = Math.max(this.heat - Math.max(this.heat / 1000, 1), 0);
    }

    /** {@code getPorts()}: {@code TilePortShapes.refinery}, the four base corners. */
    public List<CokerLayout.Port> getPorts() {
        return CokerLayout.ports(this.worldPosition);
    }

    public ContainerData data() { return this.data; }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machineCoker"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CokerMenu(id, inventory, this, this.data);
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

    /** {@code getAccessibleSlotsFromSide}: only the coke output slot is exposed. */
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_OUTPUT}; }
    /** The original never accepts items into the exposed slot, so nothing may be inserted. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }
    /** {@code canExtractItem} is always true. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == SLOT_OUTPUT; }

    /// FLUID NETWORK ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[1]}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0]}; }

    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        destroyPorts();
        super.onChunkUnloaded();
    }

    private void destroyPorts() {
        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) this.ports.destroyAllPorts(serverLevel);
    }

    @Override public void setRemoved() {
        this.loaded = false;
        destroyPorts();
        super.setRemoved();
    }

    /// NBT ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.tanks[0].readFromNBT(tag, "t0");
        this.tanks[1].readFromNBT(tag, "t1");
        this.progress = tag.getInt("prog");
        this.heat = tag.getInt("heat");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        this.tanks[0].writeToNBT(tag, "t0");
        this.tanks[1].writeToNBT(tag, "t1");
        tag.putInt("prog", this.progress);
        tag.putInt("heat", this.heat);
    }
}
