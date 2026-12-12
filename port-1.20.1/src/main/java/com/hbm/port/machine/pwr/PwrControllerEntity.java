package com.hbm.port.machine.pwr;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.fluid.trait.FT_Heatable;
import com.hbm.port.api.fluid.trait.FT_Heatable.HeatingStep;
import com.hbm.port.api.fluid.trait.FT_Heatable.HeatingType;
import com.hbm.port.api.fluid.trait.FT_PWRModerator;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.material.pwr.PwrFuel;
import com.hbm.port.material.pwr.PwrFuelItem;
import com.hbm.port.material.pwr.PwrFuelRegistration;
import com.hbm.port.material.pwr.PwrFuels;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityPWRController}.
 *
 * <p>The reactor is assembled by {@link PwrAssembly}; its shell blocks remember the original
 * parts and delegate the fluid and item networks here. The simulation is the original one:
 * a fresh fuel rod is pulled from slot 0 into the loaded-rod count, the neutron sources add 20
 * flux each, the fuel functions turn flux into output, output becomes core heat, heat flows into
 * the hull through the heat exchangers and leaves it through the coolant channels, and exceeding
 * the core heat capacity melts the reactor down.</p>
 *
 * <p>All constants are the original ones: 128,000 mB cold and hot coolant tanks, 10,000,000 TU
 * base core and hull capacity, +500,000 TU per heatsink (capped at 80 heatsinks), the 300 TU /
 * 1 mB COOLANT to COOLANT_HOT step, the 0.999 heat decay, the 15 power meltdown explosion and
 * the 4096 part assembly limit. The fuel table is the port's {@link PwrFuels}; the original
 * metadata ordinal is the fuel's index in that table.</p>
 *
 * <p>Deviations are listed in {@code merge/pwr/NOTES.md}: the OpenComputers, redstone-over-radio,
 * satellite scan, audio-loop, PWR printer and fluid-identifier GUI hooks are omitted; the
 * original COOLANT and COOLANT_HOT types are added to the port's fluid table so the original
 * coolant loop is usable; corium placement on meltdown is omitted because the corium block is not
 * ported. Those do not change the reactor arithmetic.</p>
 */
public class PwrControllerEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver {
    public static final long CORE_HEAT_CAPACITY_BASE = 10_000_000L;
    public static final long HULL_HEAT_CAPACITY_BASE = 10_000_000L;
    public static final int TANK_CAPACITY = 128_000;
    public static final int INVENTORY_SIZE = 3;
    public static final int SLOT_FUEL = 0;
    public static final int SLOT_OUTPUT = 1;
    public static final int SLOT_IDENTIFIER = 2;
    public static final int MAX_HEATSINKS = 80;
    public static final int HEATSINK_CAPACITY_BONUS = (int) (CORE_HEAT_CAPACITY_BASE / 20L);

    public final HbmFluidTank[] tanks = new HbmFluidTank[2];
    public long coreHeat;
    public long coreHeatCapacity = CORE_HEAT_CAPACITY_BASE;
    public long hullHeat;
    public double flux;
    public double rodLevel = 100;
    public double rodTarget = 100;
    public int typeLoaded;
    public int amountLoaded;
    public double progress;
    public double processTime;
    public int rodCount;
    public int connections;
    public int connectionsControlled;
    public int heatexCount;
    public int heatsinkCount;
    public int channelCount;
    public int sourceCount;
    public int unloadDelay;
    public boolean assembled;

    public List<BlockPos> ports = new ArrayList<>();
    protected final List<BlockPos> rods = new ArrayList<>();
    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (PwrControllerEntity.inRange(index, PwrData.CORE_HEAT, 5)) return PwrData.word(coreHeat, index - PwrData.CORE_HEAT);
            if (PwrControllerEntity.inRange(index, PwrData.HULL_HEAT, 5)) return PwrData.word(hullHeat, index - PwrData.HULL_HEAT);
            if (PwrControllerEntity.inRange(index, PwrData.CORE_HEAT_CAPACITY, 5)) return PwrData.word(coreHeatCapacity, index - PwrData.CORE_HEAT_CAPACITY);
            if (PwrControllerEntity.inRange(index, PwrData.FLUX, 5)) return PwrData.word(Double.doubleToLongBits(flux), index - PwrData.FLUX);
            if (PwrControllerEntity.inRange(index, PwrData.PROGRESS, 5)) return PwrData.word(Double.doubleToLongBits(progress), index - PwrData.PROGRESS);
            if (PwrControllerEntity.inRange(index, PwrData.PROCESS_TIME, 5)) return PwrData.word(Double.doubleToLongBits(processTime), index - PwrData.PROCESS_TIME);
            if (PwrControllerEntity.inRange(index, PwrData.ROD_LEVEL, 5)) return PwrData.word(Double.doubleToLongBits(rodLevel), index - PwrData.ROD_LEVEL);
            if (PwrControllerEntity.inRange(index, PwrData.ROD_TARGET, 5)) return PwrData.word(Double.doubleToLongBits(rodTarget), index - PwrData.ROD_TARGET);
            return switch (index) {
                case PwrData.TYPE_LOADED -> PwrData.signed(typeLoaded);
                case PwrData.AMOUNT_LOADED -> amountLoaded;
                case PwrData.ROD_COUNT -> rodCount;
                case PwrData.HEATEX_COUNT -> heatexCount;
                case PwrData.CHANNEL_COUNT -> channelCount;
                case PwrData.SOURCE_COUNT -> sourceCount;
                case PwrData.HEATSINK_COUNT -> heatsinkCount;
                case PwrData.CONNECTIONS -> connections;
                case PwrData.CONNECTIONS_CONTROLLED -> connectionsControlled;
                case PwrData.TANK0_FILL -> PwrData.word(tanks[0].getFill(), 0);
                case PwrData.TANK0_FILL + 1 -> PwrData.word(tanks[0].getFill(), 1);
                case PwrData.TANK0_TYPE -> tanks[0].getTankType().getId();
                case PwrData.TANK1_FILL -> PwrData.word(tanks[1].getFill(), 0);
                case PwrData.TANK1_FILL + 1 -> PwrData.word(tanks[1].getFill(), 1);
                case PwrData.TANK1_TYPE -> tanks[1].getTankType().getId();
                case PwrData.ASSEMBLED -> assembled ? 1 : 0;
                default -> 0;
            };
        }

        @Override public void set(int index, int value) { }
        @Override public int getCount() { return PwrData.COUNT; }
    };

    public PwrControllerEntity(BlockPos pos, BlockState state) {
        super(PwrRegistration.PWR_CONTROLLER_ENTITY.get(), pos, state);
        this.tanks[0] = new HbmFluidTank(HbmFluids.COOLANT, TANK_CAPACITY);
        this.tanks[1] = new HbmFluidTank(HbmFluids.COOLANT_HOT, TANK_CAPACITY);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PwrControllerEntity controller) {
        controller.tick();
    }

    public ContainerData data() { return this.data; }

    public Direction getFacing() {
        return PwrControllerBlock.facing(this.getBlockState());
    }

    /// ASSEMBLY ///

    /**
     * {@code MachinePWRController.assemble}: scan, convert every part except the controller into
     * a {@link PwrShellBlock} that remembers the original block, then pre-calculate the reactor.
     * Returns true when the reactor formed.
     */
    public boolean assemble(@Nullable Player player) {
        if (this.level == null || this.level.isClientSide) return false;
        PwrAssembly.Result result = PwrAssembly.scan(this.level, this.worldPosition, this.getFacing());
        if (result.errored()) {
            this.assembled = false;
            this.setChanged();
            if (player != null) player.displayClientMessage(Component.literal(String.join("; ", result.errors())), true);
            return false;
        }

        for (Map.Entry<BlockPos, Block> entry : result.parts().entrySet()) {
            BlockPos pos = entry.getKey();
            Block part = entry.getValue();
            if (pos.equals(this.worldPosition)) continue;
            BlockState shellState = PwrRegistration.PWR_BLOCK.get().defaultBlockState()
                    .setValue(PwrShellBlock.PORT, part == PwrRegistration.PWR_PORT.get());
            this.level.setBlock(pos, shellState, Block.UPDATE_ALL);
            if (this.level.getBlockEntity(pos) instanceof PwrShellEntity shell) {
                shell.setOriginalBlock(part);
                shell.setCorePos(this.worldPosition);
                shell.setChanged();
            }
        }

        this.setup(result.parts(), result.rods());
        this.assembled = true;
        this.setChanged();
        return true;
    }

    /** {@code TileEntityPWRController.setup}: the original pre-calculation. */
    public void setup(Map<BlockPos, Block> partMap, Map<BlockPos, Block> rodMap) {
        this.rodCount = 0;
        this.connections = 0;
        this.connectionsControlled = 0;
        this.heatexCount = 0;
        this.channelCount = 0;
        this.heatsinkCount = 0;
        this.sourceCount = 0;
        this.rods.clear();
        List<BlockPos> portList = new ArrayList<>();

        int connectionsDouble = 0;
        int connectionsControlledDouble = 0;

        for (Map.Entry<BlockPos, Block> entry : partMap.entrySet()) {
            Block block = entry.getValue();
            if (block == PwrRegistration.PWR_FUEL.get()) this.rodCount++;
            if (block == PwrRegistration.PWR_HEATEX.get()) this.heatexCount++;
            if (block == PwrRegistration.PWR_CHANNEL.get()) this.channelCount++;
            if (block == PwrRegistration.PWR_HEATSINK.get()) this.heatsinkCount++;
            if (block == PwrRegistration.PWR_NEUTRON_SOURCE.get()) this.sourceCount++;
            if (block == PwrRegistration.PWR_PORT.get()) portList.add(entry.getKey());
        }

        for (Map.Entry<BlockPos, Block> entry : rodMap.entrySet()) {
            BlockPos fuelPos = entry.getKey();
            this.rods.add(fuelPos);
            for (Direction dir : Direction.values()) {
                boolean controlled = false;
                for (int i = 1; i < 16; i++) {
                    BlockPos checkPos = fuelPos.relative(dir, i);
                    Block atPos = partMap.get(checkPos);
                    if (atPos == null || atPos == PwrRegistration.PWR_CASING.get()) break;
                    if (atPos == PwrRegistration.PWR_CONTROL.get()) controlled = true;
                    if (atPos == PwrRegistration.PWR_FUEL.get()) {
                        if (controlled) connectionsControlledDouble++;
                        else connectionsDouble++;
                        break;
                    }
                    if (atPos == PwrRegistration.PWR_REFLECTOR.get()) {
                        if (controlled) connectionsControlledDouble += 2;
                        else connectionsDouble += 2;
                        break;
                    }
                }
            }
        }

        this.ports = portList;
        this.connections = connectionsDouble / 2;
        this.connectionsControlled = connectionsControlledDouble / 2;
        this.heatsinkCount = Math.min(this.heatsinkCount, MAX_HEATSINKS);
        this.coreHeatCapacity = CORE_HEAT_CAPACITY_BASE + (long) this.heatsinkCount * HEATSINK_CAPACITY_BONUS;
    }

    /// SIMULATION ///

    /** {@code TileEntityPWRController.updateEntity}, server side. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;

        if (this.amountLoaded <= 0) this.updateTankTypeFromSlot();
        this.setupTanks();
        if (this.unloadDelay > 0) this.unloadDelay--;
        if (!this.chunksLoaded()) this.unloadDelay = 60;

        if (!this.assembled) return;
        if (this.unloadDelay > 0) {
            this.hullHeat = 0;
            this.coreHeat = 0;
            return;
        }

        this.simulate();
    }

    /** Test and integration hook: one simulation step without the chunk-loaded guard. */
    void tickSimulation() {
        if (this.level == null || this.level.isClientSide) return;
        this.simulate();
    }

    private void simulate() {
        int fuelIndex = fuelIndex(this.items.get(SLOT_FUEL));

        if ((this.typeLoaded == -1 || this.amountLoaded <= 0) && fuelIndex != -1) {
            this.typeLoaded = fuelIndex;
            this.amountLoaded++;
            this.removeItem(SLOT_FUEL, 1);
            this.setChanged();
        } else if (fuelIndex != -1 && fuelIndex == this.typeLoaded && this.amountLoaded < this.rodCount) {
            this.amountLoaded++;
            this.removeItem(SLOT_FUEL, 1);
            this.setChanged();
        }

        double diff = this.rodLevel - this.rodTarget;
        if (diff < 1 && diff > -1) this.rodLevel = this.rodTarget;
        if (this.rodTarget > this.rodLevel) this.rodLevel++;
        if (this.rodTarget < this.rodLevel) this.rodLevel--;

        double multiplier = 1D;
        if (this.tanks[0].getTankType().hasTrait(FT_PWRModerator.class)) {
            multiplier = this.tanks[0].getTankType().getTrait(FT_PWRModerator.class).getMultiplier();
        }

        int newFlux = this.sourceCount * 20;

        if (this.typeLoaded != -1 && this.amountLoaded > 0) {
            PwrFuel fuel = PwrFuels.byIndex(this.typeLoaded);
            if (fuel != null) {
                double usedRods = this.getTotalProcessMultiplier();
                double fluxPerRod = this.rodCount == 0 ? 0D : this.flux / this.rodCount;
                double outputPerRod = fuel.function().effonix(fluxPerRod);
                double totalOutput = outputPerRod * this.amountLoaded * usedRods;
                double totalHeatOutput = totalOutput * fuel.heatEmission();

                if (this.tanks[0].getFill() > 0) totalHeatOutput *= multiplier;

                this.coreHeat += totalHeatOutput;
                newFlux += totalOutput;

                this.processTime = (int) fuel.yield();
                this.progress += totalOutput;

                if (this.progress >= this.processTime) {
                    this.progress -= this.processTime;
                    this.addHotRod(fuel);
                    this.amountLoaded--;
                    this.setChanged();
                }
            }
        }

        if (this.amountLoaded <= 0) this.typeLoaded = -1;
        if (this.amountLoaded > this.rodCount) this.amountLoaded = this.rodCount;

        /* CORE COOLING */
        double coreCoolingApproachNum = this.getXOverE((double) this.heatexCount * 5D / (double) this.getRodCountForCoolant(), 2D) / 2D;
        long averageCoreHeat = (this.coreHeat + this.hullHeat) / 2;
        this.coreHeat -= (this.coreHeat - averageCoreHeat) * coreCoolingApproachNum;
        this.hullHeat -= (this.hullHeat - averageCoreHeat) * coreCoolingApproachNum;

        this.updateCoolant();

        this.coreHeat *= 0.999D;
        this.hullHeat *= 0.999D;

        this.flux = newFlux;
        if (this.tanks[0].getFill() > 0) this.flux *= multiplier;

        if (this.coreHeat > this.coreHeatCapacity) this.meltDown();
    }

    private void addHotRod(PwrFuel fuel) {
        ItemStack hot = this.items.get(SLOT_OUTPUT);
        if (hot.isEmpty()) {
            this.items.set(SLOT_OUTPUT, new ItemStack(PwrFuelRegistration.hot(fuel)));
        } else if (hot.is(PwrFuelRegistration.hot(fuel)) && hot.getCount() < hot.getMaxStackSize()) {
            hot.grow(1);
        }
    }

    private static int fuelIndex(ItemStack stack) {
        if (!(stack.getItem() instanceof PwrFuelItem item)) return -1;
        return PwrFuels.ALL.indexOf(item.fuel());
    }

    /** {@code TileEntityPWRController.updateCoolant}: 300 TU per 1 mB COOLANT for the original pair. */
    protected void updateCoolant() {
        FT_Heatable trait = this.tanks[0].getTankType().getTrait(FT_Heatable.class);
        if (trait == null || trait.getEfficiency(HeatingType.PWR) <= 0) return;

        double coolingEff = (double) this.channelCount / (double) this.getRodCountForCoolant() * 0.1D;
        if (coolingEff > 1D) coolingEff = 1D;

        int heatToUse = (int) Math.min(Math.min(this.hullHeat,
                (long) (this.hullHeat * coolingEff * trait.getEfficiency(HeatingType.PWR))), 2_000_000_000L);
        HeatingStep step = trait.getFirstStep();
        if (step == null) return;

        int coolCycles = this.tanks[0].getFill() / step.amountReq;
        int hotCycles = (this.tanks[1].getMaxFill() - this.tanks[1].getFill()) / step.amountProduced;
        int heatCycles = heatToUse / step.heatReq;
        int cycles = Math.min(coolCycles, Math.min(hotCycles, heatCycles));

        this.hullHeat -= (long) step.heatReq * cycles;
        this.tanks[0].setFill(this.tanks[0].getFill() - step.amountReq * cycles);
        this.tanks[1].setFill(this.tanks[1].getFill() + step.amountProduced * cycles);
    }

    protected int getRodCountForCoolant() {
        return this.rodCount + (int) Math.ceil(this.heatsinkCount / 4D);
    }

    /** {@code TileEntityPWRController.setupTanks}. */
    protected void setupTanks() {
        FT_Heatable trait = this.tanks[0].getTankType().getTrait(FT_Heatable.class);
        if (trait == null || trait.getEfficiency(HeatingType.PWR) <= 0) {
            this.tanks[0].setTankType(HbmFluids.NONE);
            this.tanks[1].setTankType(HbmFluids.NONE);
            return;
        }
        HeatingStep step = trait.getFirstStep();
        if (step == null) {
            this.tanks[0].setTankType(HbmFluids.NONE);
            this.tanks[1].setTankType(HbmFluids.NONE);
            return;
        }
        this.tanks[1].setTankType(step.typeProduced);
    }

    /** {@code FluidTank.setType(2, slots)}: the identifier sits in slot 2 and is not consumed. */
    private void updateTankTypeFromSlot() {
        ItemStack stack = this.items.get(SLOT_IDENTIFIER);
        if (!(stack.getItem() instanceof ItemFluidIdentifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(stack);
        if (this.tanks[0].getTankType() != type) this.tanks[0].setTankType(type);
    }

    /** The original ±2 chunk loaded check around the controller. */
    private boolean chunksLoaded() {
        if (this.level == null) return false;
        int cx = this.worldPosition.getX() >> 4;
        int cz = this.worldPosition.getZ() >> 4;
        return this.level.getChunkSource().hasChunk(cx + 2, cz + 2)
                && this.level.getChunkSource().hasChunk(cx + 2, cz - 2)
                && this.level.getChunkSource().hasChunk(cx - 2, cz + 2)
                && this.level.getChunkSource().hasChunk(cx - 2, cz - 2);
    }

    public double getTotalProcessMultiplier() {
        double totalConnections = this.connections + this.connectionsControlled * (1D - (this.rodLevel / 100D));
        return this.connectinFunc(totalConnections);
    }

    public double connectinFunc(double connections) {
        return connections / 10D * (1D - this.getXOverE(connections, 300D))
                + connections / 150D * this.getXOverE(connections, 300D);
    }

    public double getXOverE(double x, double d) {
        return 1 - Math.pow(Math.E, -x / d);
    }

    /** The original meltdown threshold: strictly above the core heat capacity. */
    public boolean isOverheated() {
        return this.coreHeat > this.coreHeatCapacity;
    }

    /**
     * {@code TileEntityPWRController.meltDown}: destroy the controller without drops, restore the
     * fuel rod cells (the original breaks them, which restores their stored block), average their
     * positions and create the original power-15 explosion. The original also places a
     * {@code corium_block} with metadata 5 at every rod; that block is not ported here.
     */
    protected void meltDown() {
        Level level = this.level;
        if (level == null) return;
        BlockPos core = this.worldPosition;
        List<BlockPos> rodSnapshot = new ArrayList<>(this.rods);
        level.destroyBlock(core, false);

        if (rodSnapshot.isEmpty()) return;
        double x = 0;
        double y = 0;
        double z = 0;
        for (BlockPos pos : rodSnapshot) {
            if (!level.hasChunkAt(pos)) continue;
            level.destroyBlock(pos, false);
            x += pos.getX() + 0.5D;
            y += pos.getY() + 0.5D;
            z += pos.getZ() + 0.5D;
        }
        x /= rodSnapshot.size();
        y /= rodSnapshot.size();
        z /= rodSnapshot.size();
        level.explode(null, x, y, z, 15F, Level.ExplosionInteraction.TNT);
    }

    public void setRodTarget(double target) {
        this.rodTarget = Mth.clamp(target, 0D, 100D);
        this.setChanged();
    }

    public List<BlockPos> rods() { return Collections.unmodifiableList(this.rods); }
    public List<BlockPos> ports() { return Collections.unmodifiableList(this.ports); }

    /// MENU, INVENTORY AND NETWORK ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.pwr"); }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new PwrMenu(id, inventory, this, this.data);
    }

    @Override public int getContainerSize() { return INVENTORY_SIZE; }
    @Override public boolean isEmpty() { return this.items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return this.items.get(slot); }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(this.items, slot, count);
        if (!result.isEmpty()) this.setChanged();
        return result;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(this.items, slot); }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) stack.setCount(this.getMaxStackSize());
        this.setChanged();
    }

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    /** {@code getAccessibleSlotsFromSide}: slots 0 and 1. */
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_FUEL, SLOT_OUTPUT}; }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return slot == SLOT_FUEL && stack.getItem() instanceof PwrFuelItem;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == SLOT_OUTPUT;
    }

    /**
     * {@code isItemValidForSlot} returns true only for the fuel slot in the original; slot 2 is
     * the fluid identifier slot used by {@code FluidTank.setType(2, slots)}, so it is accepted
     * here as well (the original container routed identifiers there by shift-click).
     */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return (slot == SLOT_FUEL && stack.getItem() instanceof PwrFuelItem)
                || (slot == SLOT_IDENTIFIER && stack.getItem() instanceof ItemFluidIdentifier);
    }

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

    /// NBT ///

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.tanks[0].readFromNBT(tag, "t0");
        this.tanks[1].readFromNBT(tag, "t1");

        this.assembled = tag.getBoolean("assembled");
        this.coreHeat = Math.max(tag.getInt("coreHeat"), tag.getLong("coreHeatL"));
        this.hullHeat = Math.max(tag.getInt("hullHeat"), tag.getLong("hullHeatL"));
        this.flux = tag.getDouble("flux");
        this.rodLevel = tag.getDouble("rodLevel");
        this.rodTarget = tag.getDouble("rodTarget");
        this.typeLoaded = tag.getInt("typeLoaded");
        this.amountLoaded = tag.getInt("amountLoaded");
        this.progress = tag.getDouble("progress");
        this.processTime = tag.getDouble("processTime");
        this.coreHeatCapacity = Math.max(tag.getInt("coreHeatCapacity"), tag.getLong("coreHeatCapacityL"));
        if (this.coreHeatCapacity < CORE_HEAT_CAPACITY_BASE) this.coreHeatCapacity = CORE_HEAT_CAPACITY_BASE;

        this.rodCount = tag.getInt("rodCount");
        this.connections = tag.getInt("connections");
        this.connectionsControlled = tag.getInt("connectionsControlled");
        this.heatexCount = tag.getInt("heatexCount");
        this.channelCount = tag.getInt("channelCount");
        this.sourceCount = tag.getInt("sourceCount");
        this.heatsinkCount = tag.getInt("heatsinkCount");

        this.ports.clear();
        int portCount = tag.getInt("portCount");
        for (int i = 0; i < portCount; i++) {
            int[] port = tag.getIntArray("p" + i);
            if (port.length >= 3) this.ports.add(new BlockPos(port[0], port[1], port[2]));
        }

        this.rods.clear();
        for (int i = 0; i < this.rodCount; i++) {
            if (!tag.contains("r" + i)) continue;
            int[] rod = tag.getIntArray("r" + i);
            if (rod.length >= 3) this.rods.add(new BlockPos(rod[0], rod[1], rod[2]));
        }
        this.loaded = true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        this.tanks[0].writeToNBT(tag, "t0");
        this.tanks[1].writeToNBT(tag, "t1");

        tag.putBoolean("assembled", this.assembled);
        tag.putLong("coreHeatL", this.coreHeat);
        tag.putLong("hullHeatL", this.hullHeat);
        tag.putDouble("flux", this.flux);
        tag.putDouble("rodLevel", this.rodLevel);
        tag.putDouble("rodTarget", this.rodTarget);
        tag.putInt("typeLoaded", this.typeLoaded);
        tag.putInt("amountLoaded", this.amountLoaded);
        tag.putDouble("progress", this.progress);
        tag.putDouble("processTime", this.processTime);
        tag.putLong("coreHeatCapacityL", this.coreHeatCapacity);

        tag.putInt("rodCount", this.rodCount);
        tag.putInt("connections", this.connections);
        tag.putInt("connectionsControlled", this.connectionsControlled);
        tag.putInt("heatexCount", this.heatexCount);
        tag.putInt("channelCount", this.channelCount);
        tag.putInt("sourceCount", this.sourceCount);
        tag.putInt("heatsinkCount", this.heatsinkCount);

        tag.putInt("portCount", this.ports.size());
        for (int i = 0; i < this.ports.size(); i++) {
            BlockPos pos = this.ports.get(i);
            tag.putIntArray("p" + i, new int[]{pos.getX(), pos.getY(), pos.getZ()});
        }

        tag.putInt("rodCount", this.rods.size());
        for (int i = 0; i < this.rods.size(); i++) {
            BlockPos pos = this.rods.get(i);
            tag.putIntArray("r" + i, new int[]{pos.getX(), pos.getY(), pos.getZ()});
        }
    }

    private static boolean inRange(int value, int start, int length) {
        return value >= start && value < start + length;
    }
}
