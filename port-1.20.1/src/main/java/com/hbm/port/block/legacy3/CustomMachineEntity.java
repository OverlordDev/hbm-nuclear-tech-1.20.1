package com.hbm.port.block.legacy3;

import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.api.tile.IHeatSource;
import com.hbm.port.block.cm.CmPortEntity;
import com.hbm.port.block.cm.CustomMachineRegistration;
import com.hbm.port.block.legacy3.Legacy3CustomMachineRecipes.CMRecipe;
import com.hbm.port.block.legacy3.Legacy3CustomMachines.ComponentDefinition;
import com.hbm.port.block.legacy3.Legacy3CustomMachines.MachineConfiguration;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.battery.BatteryEntity;
import com.hbm.port.machine.reactorlegacy.ReactorLegacyLayout;
import com.hbm.port.machine.reactorlegacy.ReactorLegacyPartBlock;
import com.hbm.port.machine.reactorlegacy.ReactorLegacyRegistration;
import com.hbm.port.machine.reactorlegacy.ResearchReactorEntity;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.pollution.PollutionHandler;
import com.hbm.port.pollution.TileEntityMachinePolluting;
import com.hbm.port.radiation.RadiationData;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code TileEntityCustomMachine}: 22 slots, data-driven config, fixed-order recipe
 * matching, generator and consumer processing, capped pollution smoke tanks, heat and flux
 * neighbours, structure check/build, port linking and the original NBT keys.
 */
public class CustomMachineEntity extends TileEntityMachinePolluting implements IFluidStandardTransceiver,
        IEnergyProvider, IEnergyReceiver, WorldlyContainer, MenuProvider {
    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_FLUID_INPUT_FIRST = 1;
    public static final int SLOT_INPUT_FIRST = 4;
    public static final int SLOT_TEMPLATE_FIRST = 10;
    public static final int SLOT_OUTPUT_FIRST = 16;
    public static final int SLOT_COUNT = 22;

    public String machineType;
    @Nullable public MachineConfiguration config;
    public long power;
    public int flux;
    public int heat;
    public int maxHeat;
    public int progress;
    public int maxProgress = 1;
    public HbmFluidTank[] inputTanks = new HbmFluidTank[0];
    public HbmFluidTank[] outputTanks = new HbmFluidTank[0];
    public Legacy3PatternMatcher matcher = new Legacy3PatternMatcher(0);
    public int structureCheckDelay;
    public boolean structureOK;
    @Nullable public CMRecipe cachedRecipe;
    public final List<BlockPos> fluxPos = new ArrayList<>();
    public final List<BlockPos> heatPos = new ArrayList<>();

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private final Map<Direction, LazyOptional<IItemHandler>> itemCaps = new EnumMap<>(Direction.class);
    private final LazyOptional<IItemHandler> nullItemCap;
    private final LazyOptional<IEnergyStorage> energyCap;
    private boolean loaded = true;

    public CustomMachineEntity(BlockPos pos, BlockState state) {
        super(Legacy3Registration.CUSTOM_MACHINE_ENTITY.get(), pos, state, 100);
        this.nullItemCap = LazyOptional.of(() -> new InvWrapper(this));
        this.energyCap = LazyOptional.of(MachineEnergy::new);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CustomMachineEntity machine) {
        machine.tick();
    }

    /** {@code init}: builds the tanks, heat cap, matcher and smoke capacity from the configuration. */
    public void init() {
        MachineConfiguration config = Legacy3CustomMachines.get(this.machineType);
        if (config != null) {
            this.config = config;
            this.inputTanks = new HbmFluidTank[Math.max(config.fluidInCount, 0)];
            for (int i = 0; i < this.inputTanks.length; i++) {
                this.inputTanks[i] = new HbmFluidTank(HbmFluids.NONE, config.fluidInCap);
            }
            this.outputTanks = new HbmFluidTank[Math.max(config.fluidOutCount, 0)];
            for (int i = 0; i < this.outputTanks.length; i++) {
                this.outputTanks[i] = new HbmFluidTank(HbmFluids.NONE, config.fluidOutCap);
            }
            this.maxHeat = config.maxHeat;
            this.matcher = new Legacy3PatternMatcher(config.itemInCount);
            this.smoke.changeTankSize(config.maxPollutionCap);
            this.smoke_leaded.changeTankSize(config.maxPollutionCap);
            this.smoke_poison.changeTankSize(config.maxPollutionCap);
        } else if (this.level != null && !this.level.isClientSide) {
            this.level.destroyBlock(this.worldPosition, false);
        }
    }

    @Override public Component getDisplayName() {
        return Component.literal(this.config != null ? this.config.localizedName : "INVALID");
    }

    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (this.config == null) return null;
        return new CustomMachineMenu(id, inventory, this);
    }

    /** {@code updateEntity}, server side. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;
        if (this.config == null) {
            if (this.level != null && !this.level.isClientSide) this.level.destroyBlock(this.worldPosition, false);
            return;
        }
        this.power = BatteryEntity.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.config.maxPower);

        for (int i = 0; i < this.inputTanks.length && i < 3; i++) {
            ItemStack identifier = this.items.get(SLOT_FLUID_INPUT_FIRST + i);
            if (identifier.getItem() instanceof ItemFluidIdentifier) {
                HbmFluid newType = ItemFluidIdentifier.getPrimary(identifier);
                if (this.inputTanks[i].getTankType() != newType) this.inputTanks[i].setTankType(newType);
            }
        }

        this.structureCheckDelay--;
        if (this.structureCheckDelay <= 0) this.checkStructure();

        if (this.level.getGameTime() % 20L == 0L) {
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                for (BlockPos pos : this.fluxPos) {
                    Integer found = researchFluxAt(this.level, pos.relative(dir));
                    if (found != null) this.flux = found;
                }
                if (this.config.maxHeat > 0) {
                    for (BlockPos pos : this.heatPos) {
                        this.tryPullHeat(pos.getX() + dir.getStepX(), pos.getY() - 1, pos.getZ() + dir.getStepZ());
                    }
                }
            }
        }

        if (this.structureOK) {
            if (this.config.generatorMode) {
                if (this.cachedRecipe == null) {
                    CMRecipe recipe = this.getMatchingRecipe();
                    if (recipe != null && this.hasRequiredQuantities(recipe) && this.hasSpace(recipe)) {
                        this.cachedRecipe = recipe;
                        this.useUpInput(recipe);
                    }
                }
                if (this.cachedRecipe != null) {
                    this.maxProgress = (int) Math.max(this.cachedRecipe.duration / this.config.recipeSpeedMult, 1);
                    int powerReq = (int) Math.max(this.cachedRecipe.consumptionPerTick * this.config.recipeConsumptionMult, 1);
                    this.progress++;
                    this.power += powerReq;
                    this.heat -= this.cachedRecipe.heat;
                    if (this.power > this.config.maxPower) this.power = this.config.maxPower;
                    if (this.level.getGameTime() % 20L == 0L) {
                        this.pollution(this.cachedRecipe);
                        this.radiation(this.cachedRecipe);
                    }
                    if (this.progress >= this.maxProgress) {
                        this.progress = 0;
                        this.processRecipe(this.cachedRecipe);
                        this.cachedRecipe = null;
                    }
                }
            } else {
                CMRecipe recipe = this.getMatchingRecipe();
                if (recipe != null) {
                    this.maxProgress = (int) Math.max(recipe.duration / this.config.recipeSpeedMult, 1);
                    int powerReq = (int) Math.max(recipe.consumptionPerTick * this.config.recipeConsumptionMult, 1);
                    if (this.power >= powerReq && this.hasRequiredQuantities(recipe) && this.hasSpace(recipe)) {
                        this.progress++;
                        this.power -= powerReq;
                        this.heat -= recipe.heat;
                        if (this.level.getGameTime() % 20L == 0L) {
                            this.pollution(recipe);
                            this.radiation(recipe);
                        }
                        if (this.progress >= this.maxProgress) {
                            this.progress = 0;
                            this.useUpInput(recipe);
                            this.processRecipe(recipe);
                        }
                    }
                } else {
                    this.progress = 0;
                }
            }
        } else {
            this.progress = 0;
        }
        this.setChanged();
    }

    @Nullable
    private static Integer researchFluxAt(Level level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return null;
        BlockState state = level.getBlockState(pos);
        BlockPos core = pos;
        if (state.getBlock() instanceof ReactorLegacyPartBlock) core = ReactorLegacyLayout.coreOf(pos, state);
        if (!level.hasChunkAt(core)) return null;
        state = level.getBlockState(core);
        if (state.is(ReactorLegacyRegistration.MACHINE_REACTOR_SMALL.get())) {
            BlockEntity be = level.getBlockEntity(core);
            if (be instanceof ResearchReactorEntity reactor) return reactor.totalFlux;
        }
        return null;
    }

    /** {@code getMatchingRecipe}: fixed order, no permutations. */
    @Nullable
    public CMRecipe getMatchingRecipe() {
        if (this.config == null) return null;
        List<CMRecipe> list = Legacy3CustomMachineRecipes.forKey(this.config.recipeKey);
        if (list.isEmpty()) return null;
        outer:
        for (CMRecipe recipe : list) {
            for (int i = 0; i < recipe.inputFluids.length; i++) {
                if (i >= this.inputTanks.length) continue outer;
                if (this.inputTanks[i].getTankType() != recipe.inputFluids[i].type
                        || this.inputTanks[i].getPressure() != recipe.inputFluids[i].pressure) continue outer;
            }
            for (int i = 0; i < recipe.inputItems.length; i++) {
                if (i >= 6) continue outer;
                ItemStack stack = this.items.get(SLOT_INPUT_FIRST + i);
                if (recipe.inputItems[i] != null && stack.isEmpty()) continue outer;
                if (recipe.inputItems[i] == null || !recipe.inputItems[i].matches(stack, true)) continue outer;
            }
            return recipe;
        }
        return null;
    }

    /** {@code pollution(recipe)}. */
    public void pollution(CMRecipe recipe) {
        if (recipe.pollutionAmount > 0F) {
            this.pollute(PollutionType.valueOf(recipe.pollutionType), recipe.pollutionAmount);
        } else if (recipe.pollutionAmount < 0F && this.level != null) {
            PollutionType type = PollutionType.valueOf(recipe.pollutionType);
            if (PollutionHandler.getPollution(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                    this.worldPosition.getZ(), type) >= -recipe.pollutionAmount) {
                PollutionHandler.decrementPollution(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                        this.worldPosition.getZ(), type, -recipe.pollutionAmount);
            }
        }
    }

    /** {@code radiation(recipe)}. */
    public void radiation(CMRecipe recipe) {
        if (this.level == null) return;
        if (recipe.radiationAmount > 0F) {
            RadiationData.increment(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                    this.worldPosition.getZ(), recipe.radiationAmount);
        } else if (recipe.radiationAmount < 0F) {
            RadiationData.decrement(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                    this.worldPosition.getZ(), -recipe.radiationAmount);
        }
    }

    protected void tryPullHeat(int x, int y, int z) {
        if (this.level == null || !this.level.hasChunkAt(new BlockPos(x, y, z))) return;
        if (this.level.getBlockEntity(new BlockPos(x, y, z)) instanceof IHeatSource source) {
            int diff = source.getHeatStored() - this.heat;
            if (diff == 0) return;
            if (diff > 0) {
                source.useUpHeat(diff);
                this.heat += diff;
                if (this.heat > this.maxHeat) this.heat = this.maxHeat;
            }
        }
    }

    public boolean hasRequiredQuantities(CMRecipe recipe) {
        for (int i = 0; i < recipe.inputFluids.length; i++) {
            if (i >= this.inputTanks.length || this.inputTanks[i].getFill() < recipe.inputFluids[i].fill) return false;
        }
        for (int i = 0; i < recipe.inputItems.length; i++) {
            if (i >= 6 || recipe.inputItems[i] == null) continue;
            ItemStack stack = this.items.get(SLOT_INPUT_FIRST + i);
            if (!stack.isEmpty() && stack.getCount() < recipe.inputItems[i].count) return false;
        }
        if (this.config != null && this.config.fluxMode && this.flux < recipe.flux) return false;
        if (this.config != null && this.config.maxHeat > 0 && recipe.heat > 0 && this.heat < recipe.heat) return false;
        return true;
    }

    public boolean hasSpace(CMRecipe recipe) {
        for (int i = 0; i < recipe.outputFluids.length; i++) {
            if (i >= this.outputTanks.length) return false;
            if (this.outputTanks[i].getTankType() == recipe.outputFluids[i].type
                    && this.outputTanks[i].getFill() + recipe.outputFluids[i].fill > this.outputTanks[i].getMaxFill()) return false;
        }
        for (int i = 0; i < recipe.outputItems.length; i++) {
            if (i >= 6) return false;
            ItemStack slot = this.items.get(SLOT_OUTPUT_FIRST + i);
            ItemStack key = recipe.outputItems[i].key;
            if (!slot.isEmpty() && (slot.getItem() != key.getItem() || slot.getDamageValue() != key.getDamageValue())) return false;
            if (!slot.isEmpty() && slot.getCount() + key.getCount() > slot.getMaxStackSize()) return false;
        }
        return true;
    }

    public void useUpInput(CMRecipe recipe) {
        for (int i = 0; i < recipe.inputFluids.length; i++) {
            if (i < this.inputTanks.length) this.inputTanks[i].setFill(this.inputTanks[i].getFill() - recipe.inputFluids[i].fill);
        }
        for (int i = 0; i < recipe.inputItems.length; i++) {
            if (i < 6 && recipe.inputItems[i] != null) this.decrStackSize(SLOT_INPUT_FIRST + i, recipe.inputItems[i].count);
        }
    }

    public void processRecipe(CMRecipe recipe) {
        if (this.level == null) return;
        for (int i = 0; i < recipe.outputFluids.length; i++) {
            if (i >= this.outputTanks.length) break;
            if (this.outputTanks[i].getTankType() != recipe.outputFluids[i].type) this.outputTanks[i].setTankType(recipe.outputFluids[i].type);
            this.outputTanks[i].setFill(this.outputTanks[i].getFill() + recipe.outputFluids[i].fill);
        }
        for (int i = 0; i < recipe.outputItems.length; i++) {
            if (i >= 6) break;
            if (this.level.random.nextFloat() < recipe.outputItems[i].value) {
                ItemStack slot = this.items.get(SLOT_OUTPUT_FIRST + i);
                if (slot.isEmpty()) {
                    this.items.set(SLOT_OUTPUT_FIRST + i, recipe.outputItems[i].key.copy());
                } else {
                    slot.setCount(slot.getCount() + recipe.outputItems[i].key.getCount());
                }
            }
        }
    }

    /** Exact original component coordinate transform, including the east/west special case. */
    public static BlockPos componentPos(BlockPos core, Direction facing, int cx, int cy, int cz) {
        Direction rot = facing.getClockWise();
        int x = core.getX() - facing.getStepX() * cx + rot.getStepX() * cz;
        int y = core.getY() + cy;
        int z = core.getZ() - facing.getStepZ() * cx + rot.getStepZ() * cz;
        if (facing == Direction.EAST || facing == Direction.WEST) {
            x = core.getX() + facing.getStepZ() * cz - rot.getStepZ() * cz;
            z = core.getZ() + facing.getStepX() * cx - rot.getStepX() * cx;
        }
        return new BlockPos(x, y, z);
    }

    /** {@code checkStructure}. */
    public boolean checkStructure() {
        this.structureCheckDelay = 300;
        this.structureOK = false;
        if (this.config == null || this.level == null) return false;
        Direction facing = this.getBlockState().getValue(CustomMachineBlock.FACING);
        for (ComponentDefinition comp : this.config.components) {
            BlockPos pos = componentPos(this.worldPosition, facing, comp.x, comp.y, comp.z);
            if (!this.level.hasChunkAt(pos)) return false;
            BlockState state = this.level.getBlockState(pos);
            if (!comp.allowedBlocks.contains(state.getBlock())) return false;
            BlockEntity be = this.level.getBlockEntity(pos);
            if (be instanceof CmPortEntity proxy) {
                proxy.cachedPosition = this.worldPosition.immutable();
                proxy.setChanged();
            }
            if (state.is(CustomMachineRegistration.CM_FLUX.get())) {
                this.fluxPos.addAll(Legacy3Layout.componentNeighbours(pos));
            } else if (state.is(CustomMachineRegistration.CM_HEAT.get())) {
                this.heatPos.addAll(Legacy3Layout.componentNeighbours(pos));
            }
        }
        this.structureOK = true;
        return true;
    }

    /** {@code buildStructure}: places the first allowed block of every component. */
    public void buildStructure() {
        if (this.config == null || this.level == null) return;
        Direction facing = this.getBlockState().getValue(CustomMachineBlock.FACING);
        for (ComponentDefinition comp : this.config.components) {
            BlockPos pos = componentPos(this.worldPosition, facing, comp.x, comp.y, comp.z);
            Block block = comp.block != null ? comp.block : (comp.allowedBlocks.isEmpty() ? null : comp.allowedBlocks.get(0));
            if (block != null) this.level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    /// SLOT RULES ///

    public int[] getAccessibleSlotsFromSide(Direction side) {
        if (this.config == null) return new int[]{};
        if (this.config.itemInCount > 5) return new int[]{4, 5, 6, 7, 8, 9, 16, 17, 18, 19, 20, 21};
        if (this.config.itemInCount > 4) return new int[]{4, 5, 6, 7, 8, 16, 17, 18, 19, 20, 21};
        if (this.config.itemInCount > 3) return new int[]{4, 5, 6, 7, 16, 17, 18, 19, 20, 21};
        if (this.config.itemInCount > 2) return new int[]{4, 5, 6, 16, 17, 18, 19, 20, 21};
        if (this.config.itemInCount > 1) return new int[]{4, 5, 16, 17, 18, 19, 20, 21};
        if (this.config.itemInCount > 0) return new int[]{4, 16, 17, 18, 19, 20, 21};
        return new int[]{16, 17, 18, 19, 20, 21};
    }

    public boolean canExtractItem(int slot, ItemStack stack, Direction side) {
        return slot >= 16 && slot <= 21;
    }

    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (slot < 4 || slot > 9) return false;
        int index = slot - 4;
        int filterSlot = slot + 6;
        if (filterSlot < 0 || filterSlot >= SLOT_COUNT) return false;
        ItemStack filter = this.items.get(filterSlot);
        if (filter.isEmpty()) return true;
        return this.matcher.isValidForFilter(filter, index, stack);
    }

    /// ENERGY ///

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return this.config != null ? this.config.maxPower : 1; }
    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }
    @Override public boolean canConnect(Direction side) { return side != null && this.structureOK; }

    @Override
    public long transferPower(long power) {
        if (this.config != null && this.config.generatorMode) return power;
        this.setPower(this.getPower() + power);
        if (this.getPower() > this.getMaxPower()) {
            long overshoot = this.getPower() - this.getMaxPower();
            this.setPower(this.getMaxPower());
            return overshoot;
        }
        return 0;
    }

    @Override public long getReceiverSpeed() { return this.config != null && !this.config.generatorMode ? this.getMaxPower() : 0; }
    @Override public long getProviderSpeed() { return this.config != null && this.config.generatorMode ? this.getMaxPower() : 0; }

    private final class MachineEnergy implements IEnergyStorage {
        @Override public int receiveEnergy(int maxReceive, boolean simulate) {
            if (!CustomMachineEntity.this.isEnergyConsumer()) return 0;
            long free = Math.max(CustomMachineEntity.this.getMaxPower() - CustomMachineEntity.this.power, 0L);
            int accepted = (int) Math.min(Math.max(maxReceive, 0), Math.min(free, Integer.MAX_VALUE));
            if (!simulate && accepted > 0) CustomMachineEntity.this.power += accepted;
            return accepted;
        }
        @Override public int extractEnergy(int maxExtract, boolean simulate) {
            if (!CustomMachineEntity.this.isEnergyGenerator()) return 0;
            int taken = (int) Math.min(Math.max(maxExtract, 0), Math.min(Math.max(CustomMachineEntity.this.power, 0L), Integer.MAX_VALUE));
            if (!simulate && taken > 0) CustomMachineEntity.this.power -= taken;
            return taken;
        }
        @Override public int getEnergyStored() { return (int) Math.min(Math.max(CustomMachineEntity.this.power, 0L), Integer.MAX_VALUE); }
        @Override public int getMaxEnergyStored() { return (int) Math.min(Math.max(CustomMachineEntity.this.getMaxPower(), 0L), Integer.MAX_VALUE); }
        @Override public boolean canExtract() { return CustomMachineEntity.this.isEnergyGenerator(); }
        @Override public boolean canReceive() { return CustomMachineEntity.this.isEnergyConsumer(); }
    }

    private boolean isEnergyConsumer() { return this.config != null && !this.config.generatorMode; }
    private boolean isEnergyGenerator() { return this.config != null && this.config.generatorMode; }

    /// FLUID ///

    @Override public HbmFluidTank[] getAllTanks() {
        HbmFluidTank[] all = new HbmFluidTank[this.inputTanks.length + this.outputTanks.length];
        System.arraycopy(this.inputTanks, 0, all, 0, this.inputTanks.length);
        System.arraycopy(this.outputTanks, 0, all, this.inputTanks.length, this.outputTanks.length);
        return all;
    }

    @Override public HbmFluidTank[] getSendingTanks() {
        HbmFluidTank[] smoke = this.getSmokeTanks();
        HbmFluidTank[] all = new HbmFluidTank[this.outputTanks.length + smoke.length];
        System.arraycopy(this.outputTanks, 0, all, 0, this.outputTanks.length);
        System.arraycopy(smoke, 0, all, this.outputTanks.length, smoke.length);
        return all;
    }

    @Override public HbmFluidTank[] getReceivingTanks() { return this.inputTanks; }
    @Override public boolean canConnect(HbmFluid type, Direction side) { return side != null && this.structureOK; }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (this.remove) return super.getCapability(capability, side);
        if (capability == ForgeCapabilities.ITEM_HANDLER) {
            if (side == null) return this.nullItemCap.cast();
            return this.itemCaps.computeIfAbsent(side, s -> LazyOptional.of(() -> new SidedInvWrapper(this, s))).cast();
        }
        if (capability == ForgeCapabilities.ENERGY) return this.energyCap.cast();
        return super.getCapability(capability, side);
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        this.nullItemCap.invalidate();
        this.itemCaps.values().forEach(LazyOptional::invalidate);
        this.energyCap.invalidate();
    }

    /// NBT ///

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        this.machineType = nbt.getString("machineType");
        this.init();
        Legacy3Nbt.loadItems(nbt, this.items);
        if (this.config != null) {
            for (int i = 0; i < this.inputTanks.length; i++) this.inputTanks[i].readFromNBT(nbt, "i" + i);
            for (int i = 0; i < this.outputTanks.length; i++) this.outputTanks[i].readFromNBT(nbt, "o" + i);
            this.matcher.readFromNBT(nbt);
            int index = nbt.getInt("cachedIndex");
            if (index != -1) {
                List<CMRecipe> list = Legacy3CustomMachineRecipes.forKey(this.config.recipeKey);
                if (index >= 0 && index < list.size()) this.cachedRecipe = list.get(index);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag nbt) {
        super.saveAdditional(nbt);
        if (this.machineType == null || this.config == null) return;
        nbt.putString("machineType", this.machineType);
        Legacy3Nbt.saveItems(nbt, this.items);
        for (int i = 0; i < this.inputTanks.length; i++) this.inputTanks[i].writeToNBT(nbt, "i" + i);
        for (int i = 0; i < this.outputTanks.length; i++) this.outputTanks[i].writeToNBT(nbt, "o" + i);
        this.matcher.writeToNBT(nbt);
        if (this.cachedRecipe != null) {
            int index = Legacy3CustomMachineRecipes.forKey(this.config.recipeKey).indexOf(this.cachedRecipe);
            nbt.putInt("cachedIndex", index);
        } else {
            nbt.putInt("cachedIndex", -1);
        }
    }

    /// CONTAINER ///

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
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    public ItemStack decrStackSize(int slot, int amount) {
        ItemStack stack = this.items.get(slot);
        if (stack.isEmpty()) return ItemStack.EMPTY;
        if (stack.getCount() <= amount) {
            this.items.set(slot, ItemStack.EMPTY);
            this.setChanged();
            return stack;
        }
        ItemStack split = stack.split(amount);
        if (stack.isEmpty()) this.items.set(slot, ItemStack.EMPTY);
        this.setChanged();
        return split;
    }

    @Override public int[] getSlotsForFace(Direction side) { return this.getAccessibleSlotsFromSide(side); }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return this.isItemValidForSlot(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return this.canExtractItem(slot, stack, side); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return this.isItemValidForSlot(slot, stack); }

    @Override public void onChunkUnloaded() { this.loaded = false; super.onChunkUnloaded(); }
    @Override public void setRemoved() { this.loaded = false; super.setRemoved(); }
    @Override public void reviveCaps() { super.reviveCaps(); this.loaded = true; }
}
