package com.hbm.port.machine.utilmachines;

import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.tileport.TilePortShapes;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.pollution.PollutionSources;
import com.hbm.port.pollution.TileEntityMachinePolluting;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardSender;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.api.tile.IHeatSource;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.Entity;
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
 * Port of {@code com.hbm.tileentity.machine.TileEntityFurnaceCombination}.
 *
 * <p>Values are the original ones: {@code processTime = 20,000} TU, {@code maxHeat = 100,000},
 * {@code diffusion = 0.25}, a 24,000 mB output tank, four slots (input, output, fluid container in,
 * fluid container out) and the 50 mB smoke buffer of {@code TileEntityMachinePolluting(4, 50)}.
 * Every tick pulls heat from an {@link IHeatSource} directly below and burns {@code heat / 100} TU
 * into progress; a completed operation copies the recipe's item output into slot 1, retypes the tank
 * to the recipe fluid and adds it, then shrinks the input by one.</p>
 *
 * <p>While running it sets every entity in the original 2 x 2 x 2 box above the machine on fire for
 * five seconds and calls {@code pollute(SOOT, SOOT_PER_SECOND * 3)} every twenty ticks. With a 50 mB
 * buffer that is {@code ceil(0.12 * 100) = 12} mB per call, so the fifth call in a hundred ticks
 * vents the 10 mB overflow as 0.1 SOOT; the smoke buffer itself is a sendable tank and is what the
 * smokestacks consume.</p>
 *
 * <p>Deviations, all documented in {@code merge/utilmachines/NOTES.md}: the audio and lava
 * particles are not ported, {@code networkPackNT} is replaced by {@link ContainerData}, the battery
 * slot does not exist in the original and is not invented, and {@code IFluidCopiable} has no port
 * equivalent.</p>
 */
public class CombinationOvenEntity extends TileEntityMachinePolluting
        implements WorldlyContainer, MenuProvider, IFluidStandardSender, IFluidCopiable, IPortManaged {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 1, worldPosition.getY(), worldPosition.getZ() - 1,
                worldPosition.getX() + 2, worldPosition.getY() + 2.125, worldPosition.getZ() + 2);
    }

    /** {@code TileEntityFurnaceCombination.processTime}. */
    public static final int PROCESS_TIME = 20_000;
    /** {@code maxHeat}. */
    public static final int MAX_HEAT = 100_000;
    /** {@code diffusion}. */
    public static final double DIFFUSION = 0.25D;
    /** {@code new FluidTank(Fluids.NONE, 24_000)}. */
    public static final int TANK_CAPACITY = 24_000;
    /** {@code super(4, 50)}. */
    public static final int INVENTORY_SIZE = 4;
    public static final int SMOKE_CAPACITY = 50;
    /** {@code worldObj.getTotalWorldTime() % 20 == 0}. */
    public static final int POLLUTION_INTERVAL = 20;

    public static final int SLOT_INPUT = 0;
    public static final int SLOT_OUTPUT = 1;
    public static final int SLOT_FLUID_IN = 2;
    public static final int SLOT_FLUID_OUT = 3;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_HEAT_LOW = 1;
    public static final int DATA_HEAT_HIGH = 2;
    public static final int DATA_ACTIVE = 3;
    public static final int DATA_FILL = 4;
    public static final int DATA_TANK_TYPE = 5;
    public static final int DATA_COUNT = 6;

    /** {@code TileEntityFurnaceCombination.tank}: the fluid byproduct tank. */
    public final HbmFluidTank tank = new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY);

    public boolean wasOn;
    public int progress;
    public int heat;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private boolean loaded = true;
    private int pollutionTicks;
    private LazyOptional<IItemHandlerModifiable>[] itemHandlers = SidedInvWrapper.create(this, Direction.values());

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_HEAT_LOW -> ShortSync.low(heat);
                case DATA_HEAT_HIGH -> ShortSync.high(heat);
                case DATA_ACTIVE -> wasOn ? 1 : 0;
                case DATA_FILL -> tank.getFill();
                case DATA_TANK_TYPE -> tank.getTankType().getId();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public CombinationOvenEntity(BlockPos pos, BlockState state) {
        super(UtilMachinesRegistration.FURNACE_COMBINATION_ENTITY.get(), pos, state, SMOKE_CAPACITY);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CombinationOvenEntity oven) {
        oven.tick();
    }
    /** {@code setupFluidPorts}/{@code updatePortFIFO.} group. */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] portDefs;

    /** Layout ports as {@code TilePort} definitions, cached like the original {@code cachedPorts}. */
    public PortDef[] getTilePorts() {
        if (this.portDefs == null) {
            this.portDefs = TilePortShapes.comboven(this.worldPosition);
        }
        return this.portDefs;
    }


    /** {@code TileEntityFurnaceCombination.updateEntity}, server side, minus ports/packets/effects. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            this.ports.setupFluidPorts(getTilePorts());
            this.ports.updatePortFIFO(serverLevel);
        }

        this.tryPullHeat();
        this.wasOn = false;
        boolean changed = FluidContainerSlots.fillFrom(this.tank, this.items, SLOT_FLUID_IN, SLOT_FLUID_OUT);

        if (this.canSmelt()) {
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

                this.burnNearbyEntities();

                if (++this.pollutionTicks >= POLLUTION_INTERVAL) {
                    this.pollutionTicks = 0;
                    this.pollute(PollutionType.SOOT, PollutionSources.COMBINATION_OVEN_SOOT);
                }
            }
        } else {
            if (this.progress != 0) {
                this.progress = 0;
                changed = true;
            }
        }

        if (changed) this.setChanged();
    }

    /** {@code canSmelt}: input, matching recipe, output stack room and tank room/type. */
    public boolean canSmelt() {
        ItemStack input = this.items.get(SLOT_INPUT);
        if (input.isEmpty()) return false;
        CombinationRecipe recipe = CombinationRecipes.find(input);
        if (recipe == null) return false;

        ItemStack output = recipe.output();
        if (!output.isEmpty()) {
            ItemStack existing = this.items.get(SLOT_OUTPUT);
            if (!existing.isEmpty()) {
                if (output.getItem() != existing.getItem()) return false;
                if (output.getDamageValue() != existing.getDamageValue()) return false;
                if (output.getCount() + existing.getCount() > existing.getMaxStackSize()) return false;
            }
        }

        HbmFluid fluid = recipe.fluid();
        if (fluid != null) {
            if (this.tank.getTankType() != fluid && this.tank.getFill() > 0) return false;
            if (this.tank.getTankType() == fluid && this.tank.getFill() + recipe.fluidAmount() > this.tank.getMaxFill()) return false;
        }

        return true;
    }

    /** The body of the original {@code progress >= processTime} branch. */
    private void finishOperation() {
        CombinationRecipe recipe = CombinationRecipes.find(this.items.get(SLOT_INPUT));
        if (recipe == null) return;

        ItemStack output = recipe.output();
        if (!output.isEmpty()) {
            ItemStack existing = this.items.get(SLOT_OUTPUT);
            if (existing.isEmpty()) {
                this.items.set(SLOT_OUTPUT, output.copy());
            } else {
                existing.grow(output.getCount());
            }
        }

        HbmFluid fluid = recipe.fluid();
        if (fluid != null) {
            if (this.tank.getTankType() != fluid) this.tank.setTankType(fluid);
            this.tank.setFill(this.tank.getFill() + recipe.fluidAmount());
        }

        this.items.get(SLOT_INPUT).shrink(1);
        if (this.items.get(SLOT_INPUT).isEmpty()) this.items.set(SLOT_INPUT, ItemStack.EMPTY);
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

    /** {@code for(Entity e : getEntitiesWithinAABB(...)) e.setFire(5)}. */
    private void burnNearbyEntities() {
        if (this.level == null) return;
        AABB box = new AABB(this.worldPosition.getX() - 0.5D, this.worldPosition.getY() + 2D, this.worldPosition.getZ() - 0.5D,
                this.worldPosition.getX() + 1.5D, this.worldPosition.getY() + 4D, this.worldPosition.getZ() + 1.5D);
        for (Entity entity : this.level.getEntitiesOfClass(Entity.class, box)) entity.setSecondsOnFire(5);
    }

    public ContainerData data() { return this.data; }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.furnaceCombination"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CombinationOvenMenu(id, inventory, this, this.data);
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

    /** {@code isItemValidForSlot}: only the input slot accepts recipe inputs. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == SLOT_INPUT && CombinationRecipes.find(stack) != null;
    }

    /** {@code getAccessibleSlotsFromSide}: the input and the item output. */
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_INPUT, SLOT_OUTPUT}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return this.canPlaceItem(slot, stack); }
    /** {@code canExtractItem}: only the output slot. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == SLOT_OUTPUT; }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!this.remove && capability == ForgeCapabilities.ITEM_HANDLER) {
            return this.itemHandlers[side == null ? 0 : side.ordinal()].cast();
        }
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        this.itemHandlers = SidedInvWrapper.create(this, Direction.values());
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<IItemHandlerModifiable> handler : this.itemHandlers) handler.invalidate();
    }

    /// FLUID NETWORK ///

    @Override public HbmFluidTank[] getAllTanks() { return new HbmFluidTank[]{this.tank}; }

    /** {@code getSendingTanks}: the byproduct tank and the three smoke buffers. */
    @Override public HbmFluidTank[] getSendingTanks() {
        return new HbmFluidTank[]{this.tank, this.smoke, this.smoke_leaded, this.smoke_poison};
    }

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
        this.tank.readFromNBT(tag, "tank");
        this.progress = tag.getInt("prog");
        this.heat = tag.getInt("heat");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        this.tank.writeToNBT(tag, "tank");
        tag.putInt("prog", this.progress);
        tag.putInt("heat", this.heat);
    }
}
