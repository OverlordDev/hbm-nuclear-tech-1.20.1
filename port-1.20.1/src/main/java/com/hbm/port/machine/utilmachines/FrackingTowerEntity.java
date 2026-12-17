package com.hbm.port.machine.utilmachines;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import java.util.List;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.tileport.TilePortShapes;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.persist.IPersistentNBT;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.oil.OilRegistration;
import com.hbm.port.material.oreworld.OreWorldRegistration;
import java.util.HashSet;
import java.util.Set;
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
 * Port of {@code com.hbm.tileentity.machine.oil.TileEntityMachineFrackingTower} on top of the
 * {@code TileEntityOilDrillBase} logic.
 *
 * <p>Values are the original ones: a 5,000,000 HE buffer, 5,000 HE per active tick, a 20 tick
 * drill interval, 10 mB of FRACKSOL per deposit, 1,000 mB OIL and 100..500 mB GAS per oil deposit,
 * a 2% chance to drain the deposit, the 64-layer flood fill through empty deposits, three 64,000 mB
 * tanks (OIL, GAS, FRACKSOL) and the original 75-block, ten-spot oil contamination of
 * {@code OilSpot.generateOilSpot}. The four upgrade levels are counted from slots 5..7 and enter the
 * original {@code getPowerReqEff}/{@code getDelayEff} formulas.</p>
 *
 * <p>The original has no direct {@code pollute()} call; its environmental effect is the oil spot
 * that {@code onSuck} spawns around the tower, which {@link OilSpot} reproduces. Both deposit
 * branches are ported: {@code ore_oil} yields 1,000 mB OIL and 100..500 mB GAS with the 2%
 * replacement by {@code ore_oil_empty}, while {@code ore_bedrock_oil} yields 100 mB OIL and
 * 10..50 mB GAS and never drains; both consume 10 mB FRACKSOL and generate the 75-block oil
 * spot. The battery slot is inert because the port has no battery item API.</p>
 */
public class FrackingTowerEntity extends BlockEntity
        implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IEnergyReceiver, IFluidCopiable, IPortManaged, IPersistentNBT, IUpgradeInfoProvider {
    /** The model reaches outside the core cell. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    /** {@code maxPower}. */
    public static final long MAX_POWER = 5_000_000L;
    /** {@code consumption}. */
    public static final int CONSUMPTION = 5_000;
    /** {@code solutionRequired}. */
    public static final int SOLUTION_REQUIRED = 10;
    /** {@code delay}. */
    public static final int DELAY = 20;
    /** {@code oilPerDepsoit}. */
    public static final int OIL_PER_DEPOSIT = 1_000;
    /** {@code gasPerDepositMin}. */
    public static final int GAS_PER_DEPOSIT_MIN = 100;
    /** {@code gasPerDepositMax}. */
    public static final int GAS_PER_DEPOSIT_MAX = 500;
    /** {@code drainChance}. */
    public static final double DRAIN_CHANCE = 0.02D;
    /** {@code oilPerBedrockDepsoit}: kept for the documented dead branch. */
    public static final int OIL_PER_BEDROCK_DEPOSIT = 100;
    public static final int GAS_PER_BEDROCK_DEPOSIT_MIN = 10;
    public static final int GAS_PER_BEDROCK_DEPOSIT_MAX = 50;
    /** {@code destructionRange}. */
    public static final int DESTRUCTION_RANGE = 75;
    /** {@code new FluidTank(Fluids.OIL, 64_000)} for each of the three tanks. */
    public static final int TANK_CAPACITY = 64_000;
    /** {@code super(8)}. */
    public static final int INVENTORY_SIZE = 8;
    /** {@code getValidUpgrades()}: SPEED, POWER, AFTERBURN and OVERDRIVE cap at level 3. */
    public static final int MAX_UPGRADE_LEVEL = 3;
    /** {@code getDrillDepth()}: the original scans down to absolute Y 0. */
    public static final int DRILL_DEPTH = 0;
    /** {@code suckRec}: the flood fill never looks deeper than 64 empty deposit layers. */
    public static final int MAX_SUCK_LAYER = 64;

    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_OIL_IN = 1;
    public static final int SLOT_OIL_OUT = 2;
    public static final int SLOT_GAS_IN = 3;
    public static final int SLOT_GAS_OUT = 4;
    public static final int SLOT_UPGRADE_A = 5;
    public static final int SLOT_UPGRADE_B = 7;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_OIL_LOW = 2;
    public static final int DATA_OIL_HIGH = 3;
    public static final int DATA_GAS_LOW = 4;
    public static final int DATA_GAS_HIGH = 5;
    public static final int DATA_SOLUTION_LOW = 6;
    public static final int DATA_SOLUTION_HIGH = 7;
    public static final int DATA_INDICATOR = 8;
    public static final int DATA_COUNT = 9;

    /** {@code tanks[0]} OIL, {@code tanks[1]} GAS, {@code tanks[2]} FRACKSOL. */
    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.OIL, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.GAS, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.FRACKSOL, TANK_CAPACITY)
    };

    public long power;
    public int indicator;
    public int speedLevel;
    public int energyLevel;
    public int overLevel = 1;
    public int afterburnLevel;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private final Set<BlockPos> trace = new HashSet<>();
    private int drillTimer = DELAY;
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_POWER_LOW -> ShortSync.low((int) Math.min(power, Integer.MAX_VALUE));
                case DATA_POWER_HIGH -> ShortSync.high((int) Math.min(power, Integer.MAX_VALUE));
                case DATA_OIL_LOW -> ShortSync.low(tanks[0].getFill());
                case DATA_OIL_HIGH -> ShortSync.high(tanks[0].getFill());
                case DATA_GAS_LOW -> ShortSync.low(tanks[1].getFill());
                case DATA_GAS_HIGH -> ShortSync.high(tanks[1].getFill());
                case DATA_SOLUTION_LOW -> ShortSync.low(tanks[2].getFill());
                case DATA_SOLUTION_HIGH -> ShortSync.high(tanks[2].getFill());
                case DATA_INDICATOR -> indicator;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public FrackingTowerEntity(BlockPos pos, BlockState state) {
        super(UtilMachinesRegistration.MACHINE_FRACKING_TOWER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FrackingTowerEntity tower) {
        tower.tick();
    }
    /** {@code setupAllPorts}/{@code updatePortPIFIFO.} group. */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] portDefs;

    /** Layout ports as {@code TilePort} definitions, cached like the original {@code cachedPorts}. */
    public PortDef[] getTilePorts() {
        if (this.portDefs == null) {
            this.portDefs = TilePortShapes.horizontal(this.worldPosition);
        }
        return this.portDefs;
    }


    /** {@code TileEntityOilDrillBase.updateEntity} plus the fracking values, server side. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            this.ports.setupAllPorts(getTilePorts());
            this.ports.updatePortPIFIFO(serverLevel);
        }

        boolean changed = FluidContainerSlots.fillFrom(this.tanks[0], this.items, SLOT_OIL_IN, SLOT_OIL_OUT);
        if (FluidContainerSlots.fillFrom(this.tanks[1], this.items, SLOT_GAS_IN, SLOT_GAS_OUT)) changed = true;

        this.speedLevel = this.upgradeLevel(UpgradeType.SPEED);
        this.energyLevel = this.upgradeLevel(UpgradeType.POWER);
        this.overLevel = this.upgradeLevel(UpgradeType.OVERDRIVE) + 1;
        this.afterburnLevel = this.upgradeLevel(UpgradeType.AFTERBURN);

        int toBurn = Math.min(this.tanks[1].getFill(), this.afterburnLevel * 10);
        if (toBurn > 0) {
            this.tanks[1].setFill(this.tanks[1].getFill() - toBurn);
            this.power += (long) toBurn * 5L;
            if (this.power > MAX_POWER) this.power = MAX_POWER;
            changed = true;
        }

        // Library.chargeTEFromItems(slots, 0, power, getMaxPower()) from TileEntityOilDrillBase, after the afterburner burn.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());
        if (this.power != powerBeforeBattery) changed = true;

        if (this.power >= this.getPowerReqEff()
                && this.tanks[0].getFill() < this.tanks[0].getMaxFill()
                && this.tanks[1].getFill() < this.tanks[1].getMaxFill()) {
            this.power -= this.getPowerReqEff();
            changed = true;
            if (--this.drillTimer <= 0) {
                this.drillTimer = this.getDelayEff();
                this.indicator = 0;
                this.drill();
            }
        } else {
            this.indicator = 2;
        }

        if (changed) this.setChanged();
    }

    /** {@code getPowerReqEff}: {@code (req + req/4*speed - req/4*power) * overdrive}. */
    public int getPowerReqEff() {
        int req = CONSUMPTION;
        return (req + (req / 4 * this.speedLevel) - (req / 4 * this.energyLevel)) * this.overLevel;
    }

    /** {@code getDelayEff}: {@code max((delay - delay/4*speed + delay/10*power) / overdrive, 1)}. */
    public int getDelayEff() {
        return Math.max((DELAY - (DELAY / 4 * this.speedLevel) + (DELAY / 10 * this.energyLevel)) / this.overLevel, 1);
    }

    /** {@code UpgradeManagerNT.checkSlots(5, 7)} + {@code getLevel}: the tiers are summed, capped at 3. */
    public int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE_A, SLOT_UPGRADE_B);
        return this.upgradeManager.getLevel(type);
    }

    /** The original drill pass: one block per operation, pipes skipped, deposits sucked. */
    private void drill() {
        int depth = this.level.getMinBuildHeight() + DRILL_DEPTH;
        int x = this.worldPosition.getX();
        int z = this.worldPosition.getZ();

        for (int y = this.worldPosition.getY() - 1; y >= depth; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!this.level.getBlockState(pos).is(OilRegistration.OIL_PIPE.get())) {
                if (this.trySuck(pos)) break;
                this.tryDrill(pos);
                break;
            }
            if (y == depth) this.indicator = 1;
        }
    }

    /** {@code tryDrill}: only blocks below 1000 blast resistance can be drilled through. */
    private void tryDrill(BlockPos pos) {
        if (this.level.getBlockState(pos).getBlock().getExplosionResistance() < 1000.0F) {
            this.level.setBlock(pos, OilRegistration.OIL_PIPE.get().defaultBlockState(), 3);
        } else {
            this.indicator = 2;
        }
    }

    /** {@code canPump}: at least 10 mB of fracking solution. */
    public boolean canPump() {
        boolean solution = this.tanks[2].getFill() >= SOLUTION_REQUIRED;
        if (!solution) this.indicator = 3;
        return solution;
    }

    /** {@code trySuck}: deposit blocks and the flood fill through empty deposits. */
    private boolean trySuck(BlockPos pos) {
        if (!this.canSuckBlock(this.level.getBlockState(pos))) return false;
        if (!this.canPump()) return true;

        this.trace.clear();
        return this.suckRec(pos, 0);
    }

    /** {@code canSuckBlock}: the two oil deposit blocks plus {@code ore_bedrock_oil}. */
    private boolean canSuckBlock(BlockState state) {
        return state.is(OilRegistration.ORE_OIL.get()) || state.is(OilRegistration.ORE_OIL_EMPTY.get())
                || state.is(OreWorldRegistration.ORE_BEDROCK_OIL.get());
    }

    /** {@code suckRec}: depth-first search through adjacent empty deposits until a deposit is found. */
    private boolean suckRec(BlockPos pos, int layer) {
        if (!this.trace.add(pos)) return false;
        if (layer > MAX_SUCK_LAYER) return false;

        BlockState state = this.level.getBlockState(pos);
        if (state.is(OilRegistration.ORE_OIL.get()) || state.is(OreWorldRegistration.ORE_BEDROCK_OIL.get())) {
            this.onSuck(pos);
            return true;
        }

        if (state.is(OilRegistration.ORE_OIL_EMPTY.get())) {
            Direction[] dirs = Direction.values().clone();
            for (int i = dirs.length - 1; i > 0; i--) {
                int j = this.level.random.nextInt(i + 1);
                Direction tmp = dirs[i];
                dirs[i] = dirs[j];
                dirs[j] = tmp;
            }
            for (Direction dir : dirs) {
                if (this.suckRec(pos.relative(dir), layer + 1)) return true;
            }
        }

        return false;
    }

    /**
     * {@code TileEntityMachineFrackingTower.onSuck}: 1,000 OIL + 100..500 GAS + 2% drain for
     * {@code ore_oil}; 100 OIL + 10..50 GAS with no drain for {@code ore_bedrock_oil}; both spend
     * 10 mB FRACKSOL and spawn the oil spot.
     */
    public void onSuck(BlockPos pos) {
        BlockState state = this.level.getBlockState(pos);
        int oil = 0;
        int gas = 0;
        if (state.is(OilRegistration.ORE_OIL.get())) {
            oil = OIL_PER_DEPOSIT;
            gas = GAS_PER_DEPOSIT_MIN + this.level.random.nextInt(GAS_PER_DEPOSIT_MAX - GAS_PER_DEPOSIT_MIN + 1);
            if (this.level.random.nextDouble() < DRAIN_CHANCE) {
                this.level.setBlock(pos, OilRegistration.ORE_OIL_EMPTY.get().defaultBlockState(), 3);
            }
        }
        if (state.is(OreWorldRegistration.ORE_BEDROCK_OIL.get())) {
            oil = OIL_PER_BEDROCK_DEPOSIT;
            gas = GAS_PER_BEDROCK_DEPOSIT_MIN
                    + this.level.random.nextInt(GAS_PER_BEDROCK_DEPOSIT_MAX - GAS_PER_BEDROCK_DEPOSIT_MIN + 1);
        }
        this.tanks[0].setFill(this.tanks[0].getFill() + oil);
        if (this.tanks[0].getFill() > this.tanks[0].getMaxFill()) this.tanks[0].setFill(this.tanks[0].getMaxFill());
        this.tanks[1].setFill(this.tanks[1].getFill() + gas);
        if (this.tanks[1].getFill() > this.tanks[1].getMaxFill()) this.tanks[1].setFill(this.tanks[1].getMaxFill());
        this.tanks[2].setFill(this.tanks[2].getFill() - SOLUTION_REQUIRED);
        this.setChanged();

        OilSpot.generateOilSpot(this.level, this.worldPosition.getX(), this.worldPosition.getZ(), DESTRUCTION_RANGE, 10, false);
    }

    public ContainerData data() { return this.data; }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.frackingTower"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new FrackingTowerMenu(id, inventory, this, this.data);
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

    @Override public int[] getSlotsForFace(Direction side) { return new int[]{0, 1, 2, 3, 4, 5, 6, 7}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return slot != SLOT_OIL_OUT && slot != SLOT_GAS_OUT; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == SLOT_OIL_OUT || slot == SLOT_GAS_OUT; }

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[0], this.tanks[1]}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[2]}; }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = Math.max(0L, Math.min(power, MAX_POWER)); }
    @Override public long getMaxPower() { return MAX_POWER; }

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

    /// PERSISTENT ITEM NBT ///

    /**
     * {@code TileEntityOilDrillBase.writeNBT} with the fracking tower's three tanks: power and t0/t1/t2 flat at the tag root, only when non-empty.
     */
    @Override public void writePersistentNBT(CompoundTag nbt) {
        boolean empty = this.power == 0 && this.tanks[0].getFill() == 0 && this.tanks[1].getFill() == 0 && this.tanks[2].getFill() == 0;
        if (!empty) {
            nbt.putLong("power", this.power);
            this.tanks[0].writeToNBT(nbt, "t0");
            this.tanks[1].writeToNBT(nbt, "t1");
            this.tanks[2].writeToNBT(nbt, "t2");
        }
    }

    @Override public void readPersistentNBT(CompoundTag nbt) {
        this.power = nbt.getLong("power");
        this.tanks[0].readFromNBT(nbt, "t0");
        this.tanks[1].readFromNBT(nbt, "t1");
        this.tanks[2].readFromNBT(nbt, "t2");
        if (this.level != null) this.setChanged();
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.power = tag.getLong("power");
        this.tanks[0].readFromNBT(tag, "t0");
        this.tanks[1].readFromNBT(tag, "t1");
        this.tanks[2].readFromNBT(tag, "t2");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("power", this.power);
        this.tanks[0].writeToNBT(tag, "t0");
        this.tanks[1].writeToNBT(tag, "t1");
        this.tanks[2].writeToNBT(tag, "t2");
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.POWER || type == UpgradeType.OVERDRIVE || type == UpgradeType.AFTERBURN;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_fracking_tower"));
        if (type == UpgradeType.SPEED) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "-" + (level * 25) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "+" + (level * 25) + "%"));
        }
        if (type == UpgradeType.POWER) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "-" + (level * 25) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "+" + (level * 10) + "%"));
        }
        if (type == UpgradeType.AFTERBURN) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_BURN, level * 10, level * 50));
        }
        if (type == UpgradeType.OVERDRIVE) {
            info.add(IUpgradeInfoProvider.blinkYes());
        }
    }

    @Override public HashMap<UpgradeType, Integer> getValidUpgrades() {
        HashMap<UpgradeType, Integer> upgrades = new HashMap<>();
        upgrades.put(UpgradeType.SPEED, 3);
        upgrades.put(UpgradeType.POWER, 3);
        upgrades.put(UpgradeType.AFTERBURN, 3);
        upgrades.put(UpgradeType.OVERDRIVE, 3);
        return upgrades;
    }

}
