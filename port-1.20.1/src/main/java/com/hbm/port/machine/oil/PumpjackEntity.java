package com.hbm.port.machine.oil;

import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.material.oreworld.OreWorldRegistration;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.tileport.PortDefs;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.persist.IPersistentNBT;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
 * Port of {@code TileEntityMachinePumpjack} on top of the shared
 * {@code TileEntityOilDrillBase} logic.
 *
 * <p>Values are the original ones: 250,000 HE buffer, 200 HE consumed per active tick, a 25 tick
 * drill interval, 750 mB OIL and 50..250 mB GAS per deposit, a 2.5% chance to replace the drained
 * {@code ore_oil} with {@code ore_oil_empty}, one 64,000 mB tank per fluid, a scan from
 * {@code y - 1} down to y 5 and the 64-layer flood fill through empty deposits
 * ({@code suckRec}, which also treats {@code ore_bedrock_oil} as a deposit hit like the original
 * base class; the pumpjack never overrides {@code canSuckBlock} or {@code doSuck}, so the hit
 * yields nothing).</p>
 *
 * <p>Deviations, all documented in {@code merge/oil/NOTES.md}: radiation/asbestos venting in
 * {@code onDrill} is omitted because neither gas block exists in the port; the three upgrade
 * slots (5-7) are read through the UpgradeManagerNT exactly like
 * {@code TileEntityOilDrillBase} (speed/power/overdrive/afterburn, 200 HE and 25 ticks at
 * level 0); the world-time modulo is replaced by an internal
 * 25-tick counter so the interval can be driven deterministically by the game tests (same cadence,
 * same cost); the client rotor animation is omitted together with {@code RenderPumpjack}; the
 * battery slot has no item API to charge from yet.</p>
 */
public class PumpjackEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IEnergyReceiver, IFluidCopiable, IPortManaged, IPersistentNBT, IUpgradeInfoProvider {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 7, worldPosition.getY(), worldPosition.getZ() - 7,
                worldPosition.getX() + 8, worldPosition.getY() + 6, worldPosition.getZ() + 8);
    }

    public static final long MAX_POWER = 250_000L;
    public static final int POWER_CONSUMPTION = 200;
    public static final int DELAY = 25;
    public static final int OIL_PER_DEPOSIT = 750;
    public static final int GAS_PER_DEPOSIT_MIN = 50;
    public static final int GAS_PER_DEPOSIT_MAX = 250;
    public static final double DRAIN_CHANCE = 0.025D;
    public static final int TANK_CAPACITY = 64_000;
    public static final int INVENTORY_SIZE = 8;
    /** {@code TileEntityOilDrillBase.getDrillDepth()}: five layers above the build floor (Y 5). */
    public static final int DRILL_DEPTH = 5;
    /** {@code suckRec}: the flood fill never looks deeper than 64 empty deposit layers. */
    public static final int MAX_SUCK_LAYER = 64;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_OIL_LOW = 2;
    public static final int DATA_OIL_HIGH = 3;
    public static final int DATA_GAS_LOW = 4;
    public static final int DATA_GAS_HIGH = 5;
    public static final int DATA_INDICATOR = 6;
    public static final int DATA_COUNT = 7;

    /** {@code TileEntityOilDrillBase.tanks}: index 0 OIL, index 1 GAS, both 64,000 mB. */
    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.OIL, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.GAS, TANK_CAPACITY)
    };

    public long power;
    public int indicator;
    /** Original client animation state: {@code rot/prevRot} and the synced per-tick {@code speed}. */
    public float rot;
    public float prevRot;
    public float speed;
    private int syncTimer;
    private int lastSyncedIndicator = -1;
    /** {@code TileEntityOilDrillBase} upgrade levels, refreshed every tick (overLevel is OVERDRIVE + 1). */
    public int speedLevel;
    public int energyLevel;
    public int overLevel = 1;
    public static final int SLOT_UPGRADE_START = 5;
    public static final int SLOT_UPGRADE_END = 7;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private final Set<BlockPos> trace = new HashSet<>();
    private int drillTimer = DELAY;
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_POWER_LOW -> (int) (power & 0xFFFFL);
                case DATA_POWER_HIGH -> (int) (power >>> 16);
                case DATA_OIL_LOW -> tanks[0].getFill() & 0xFFFF;
                case DATA_OIL_HIGH -> tanks[0].getFill() >>> 16;
                case DATA_GAS_LOW -> tanks[1].getFill() & 0xFFFF;
                case DATA_GAS_HIGH -> tanks[1].getFill() >>> 16;
                case DATA_INDICATOR -> indicator;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public PumpjackEntity(BlockPos pos, BlockState state) {
        super(OilRegistration.MACHINE_PUMPJACK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PumpjackEntity pumpjack) {
        pumpjack.tick();
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, PumpjackEntity pumpjack) {
        pumpjack.tickClientAnimation();
    }

    /** Original client branch: {@code prevRot = rot; if (indicator == 0) rot += speed; wrap 360}. */
    public void tickClientAnimation() {
        this.prevRot = this.rot;
        if (this.indicator == 0) this.rot += this.speed;
        if (this.rot >= 360F) {
            this.prevRot -= 360F;
            this.rot -= 360F;
        }
    }
    /** {@code setupAllPorts}/{@code updatePortPIFIFO.} group. */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] portDefs;

    /** Layout ports as {@code TilePort} definitions, cached like the original {@code cachedPorts}. */
    public PortDef[] getTilePorts() {
        if (this.portDefs == null) {
            this.portDefs = PortDefs.groupByCell(getPorts(), PumpjackLayout.Port::pos, PumpjackLayout.Port::side);
        }
        return this.portDefs;
    }


    /** {@code TileEntityOilDrillBase.updateEntity} plus the pumpjack values, server side. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            this.ports.setupAllPorts(getTilePorts());
            this.ports.updatePortPIFIFO(serverLevel);
        }

        // FluidTank.unloadTank(1, 2, slots) / (3, 4, slots): fill empty containers from the tanks.
        boolean changed = false;
        if (FluidContainerSlots.fillFrom(this.tanks[0], this.items, 1, 2)) changed = true;
        if (FluidContainerSlots.fillFrom(this.tanks[1], this.items, 3, 4)) changed = true;

        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE_START, SLOT_UPGRADE_END);
        this.speedLevel = this.upgradeManager.getLevel(UpgradeType.SPEED);
        this.energyLevel = this.upgradeManager.getLevel(UpgradeType.POWER);
        this.overLevel = this.upgradeManager.getLevel(UpgradeType.OVERDRIVE) + 1;
        int abLevel = this.upgradeManager.getLevel(UpgradeType.AFTERBURN);

        int toBurn = Math.min(this.tanks[1].getFill(), abLevel * 10);
        if (toBurn > 0) {
            this.tanks[1].setFill(this.tanks[1].getFill() - toBurn);
            this.power += toBurn * 5L;
            if (this.power > MAX_POWER) this.power = MAX_POWER;
            changed = true;
        }

        // Library.chargeTEFromItems(slots, 0, power, getMaxPower()) from TileEntityOilDrillBase, after the afterburner burn.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeTEFromItems(this.items, 0, this.power, this.getMaxPower());
        if (this.power != powerBeforeBattery) changed = true;

        boolean canRun = this.power >= getPowerReqEff()
                && this.tanks[0].getFill() < this.tanks[0].getMaxFill()
                && this.tanks[1].getFill() < this.tanks[1].getMaxFill();

        if (canRun) {
            this.power -= getPowerReqEff();
            changed = true;
            if (--this.drillTimer <= 0) {
                this.drillTimer = getDelayEff();
                this.drill();
            }
        } else {
            this.indicator = 2;
        }

        this.speed = this.indicator == 0
                ? (5F + 2F * this.speedLevel) + (this.overLevel - 1F) * 10F : 0F;
        if (++this.syncTimer >= 25 || this.lastSyncedIndicator != this.indicator) {
            this.syncTimer = 0;
            this.lastSyncedIndicator = this.indicator;
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
        if (changed) this.setChanged();
    }

    /** The original drill pass: one block per operation, pipes skipped, deposits sucked. */
    private void drill() {
        this.indicator = 0;
        int x = this.worldPosition.getX();
        int z = this.worldPosition.getZ();
        // The original stops at the absolute Y 5, the first layer above the five bedrock layers of
        // a 1.7.10 world. 1.20 worlds can start far below zero, so the same offset is applied to
        // the current dimension's build floor.
        int depth = this.level.getMinBuildHeight() + DRILL_DEPTH;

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
            this.onDrill(pos);
            this.level.setBlock(pos, OilRegistration.OIL_PIPE.get().defaultBlockState(), 3);
        } else {
            this.indicator = 2;
        }
    }

    /**
     * {@code TileEntityMachinePumpjack.onDrill}. The original vents radon/asbestos gas blocks when
     * a uranium or asbestos ore is drilled; neither gas block exists in this port, so the hook is
     * intentionally empty instead of inventing a replacement block.
     */
    protected void onDrill(BlockPos pos) { }

    /** {@code trySuck}: deposit blocks and the flood fill through empty deposits. */
    private boolean trySuck(BlockPos pos) {
        if (!this.canSuckBlock(this.level.getBlockState(pos))) return false;
        if (!this.canPump()) return true;

        this.trace.clear();
        return this.suckRec(pos, 0);
    }

    /** {@code canSuckBlock}: only the two oil deposit blocks are candidates. */
    private boolean canSuckBlock(BlockState state) {
        return state.is(OilRegistration.ORE_OIL.get()) || state.is(OilRegistration.ORE_OIL_EMPTY.get());
    }

    /** {@code TileEntityMachinePumpjack.getPowerReq()}. */
    public int getPowerReq() { return POWER_CONSUMPTION; }

    /** {@code TileEntityMachinePumpjack.getDelay()}. */
    public int getDelay() { return DELAY; }

    /** {@code TileEntityOilDrillBase.getPowerReqEff()}. */
    public int getPowerReqEff() {
        int req = getPowerReq();
        return (req + (req / 4 * this.speedLevel) - (req / 4 * this.energyLevel)) * this.overLevel;
    }

    /** {@code TileEntityOilDrillBase.getDelayEff()}. */
    public int getDelayEff() {
        int delay = getDelay();
        return Math.max((delay - (delay / 4 * this.speedLevel) + (delay / 10 * this.energyLevel)) / this.overLevel, 1);
    }

    /** {@code canPump()}; the pumpjack has no additional gate. */
    public boolean canPump() {
        return true;
    }

    /**
     * {@code suckRec}: depth-first search through adjacent empty deposits until a real deposit is
     * found. Like the original base {@code TileEntityOilDrillBase}, it treats both {@code ore_oil}
     * and {@code ore_bedrock_oil} as deposit hits; {@link #doSuck} still yields only for
     * {@code ore_oil}, exactly like the original base {@code doSuck} (the pumpjack does not
     * override it, so a bedrock deposit terminates the flood fill with no product).
     */
    private boolean suckRec(BlockPos pos, int layer) {
        if (!this.trace.add(pos)) return false;
        if (layer > MAX_SUCK_LAYER) return false;

        BlockState state = this.level.getBlockState(pos);
        if (state.is(OilRegistration.ORE_OIL.get()) || state.is(OreWorldRegistration.ORE_BEDROCK_OIL.get())) {
            this.doSuck(pos);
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

    /** {@code doSuck}: one deposit is drained, the flood fill never drains a second one. */
    private void doSuck(BlockPos pos) {
        if (this.level.getBlockState(pos).is(OilRegistration.ORE_OIL.get())) this.onSuck(pos);
    }

    /** {@code TileEntityMachinePumpjack.onSuck}: 750 OIL, 50..250 GAS, 2.5% drain chance. */
    public void onSuck(BlockPos pos) {
        this.tanks[0].setFill(this.tanks[0].getFill() + OIL_PER_DEPOSIT);
        this.tanks[1].setFill(this.tanks[1].getFill()
                + GAS_PER_DEPOSIT_MIN + this.level.random.nextInt(GAS_PER_DEPOSIT_MAX - GAS_PER_DEPOSIT_MIN + 1));

        if (this.level.random.nextDouble() < DRAIN_CHANCE) {
            this.level.setBlock(pos, OilRegistration.ORE_OIL_EMPTY.get().defaultBlockState(), 3);
        }
        this.setChanged();
    }

    public ContainerData data() { return this.data; }

    /** {@code TileEntityMachinePumpjack.getPorts()}: the four proxy cells in absolute coordinates. */
    public List<PumpjackLayout.Port> getPorts() {
        Direction facing = this.getBlockState().getValue(PumpjackBlock.FACING);
        return PumpjackLayout.ports(this.worldPosition, facing);
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.pumpjack"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new PumpjackMenu(id, inventory, this, this.data);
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
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return slot != 2 && slot != 4; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == 2 || slot == 4; }

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return HbmFluidTank.EMPTY_ARRAY; }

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
     * {@code TileEntityOilDrillBase.writeNBT}: power and the t0/t1 tanks flat at the tag root, only when non-empty. No {@code persistent} sub-compound is written, exactly like the original.
     */
    @Override public void writePersistentNBT(CompoundTag nbt) {
        boolean empty = this.power == 0 && this.tanks[0].getFill() == 0 && this.tanks[1].getFill() == 0;
        if (!empty) {
            nbt.putLong("power", this.power);
            this.tanks[0].writeToNBT(nbt, "t0");
            this.tanks[1].writeToNBT(nbt, "t1");
        }
    }

    @Override public void readPersistentNBT(CompoundTag nbt) {
        this.power = nbt.getLong("power");
        this.tanks[0].readFromNBT(nbt, "t0");
        this.tanks[1].readFromNBT(nbt, "t1");
        if (this.level != null) this.setChanged();
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.power = tag.getLong("power");
        this.tanks[0].readFromNBT(tag, "t0");
        this.tanks[1].readFromNBT(tag, "t1");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("power", this.power);
        this.tanks[0].writeToNBT(tag, "t0");
        this.tanks[1].writeToNBT(tag, "t1");
    }

    /** Original {@code serialize}: the pumpjack's {@code indicator} and computed rotor {@code speed}. */
    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("indicator", this.indicator);
        tag.putFloat("speed", this.speed);
        return tag;
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        this.indicator = tag.getInt("indicator");
        this.speed = tag.getFloat("speed");
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.handleUpdateTag(packet.getTag());
    }
    /** UpgradeManagerNT.getLevel over slots 5..7. */
    public int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, 5, 7);
        return this.upgradeManager.getLevel(type);
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.POWER || type == UpgradeType.OVERDRIVE || type == UpgradeType.AFTERBURN;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_pumpjack"));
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
