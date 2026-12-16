package com.hbm.port.machine.oil;

import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.tileport.PortDefs;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.persist.IPersistentNBT;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.pollution.PollutionHandler;
import com.hbm.port.pollution.PollutionSources;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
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
 * Port of {@code com.hbm.tileentity.machine.oil.TileEntityMachineRefinery}.
 *
 * <p>Values are the original ones: a 1,000 HE buffer, 5 HE and 100 mB of the input fluid per
 * operation, one operation per tick, a 64,000 mB HOTOIL input tank, four 24,000 mB fraction tanks
 * (HEAVYOIL, NAPHTHA, LIGHTOIL, PETROLEUM), 13 slots and one sulfur item per ten operations
 * ({@code maxSulfur = 10}). Output tank types are forced to the recipe's four fractions every
 * tick, which also voids them when the input fluid has no recipe, exactly like the original.</p>
 *
 * <p>Deviations, all documented in {@code merge/refinery/NOTES.md}:
 * {@code Library.chargeTEFromItems} is omitted because the port has no {@code IBatteryItem} API, so
 * the battery slot is inert; {@code TilePort}/{@code setupAllPorts} are replaced by the four
 * passive corner proxies; the GUI sync uses {@link ContainerData} instead of
 * {@code networkPackNT}; the tilt check and the boiler audio loop are not ported because the
 * corresponding port systems do not exist yet; the original TESR model is replaced by the
 * {@code machine_refinery} cube.</p>
 *
 * <p>The exploded/on-fire state is ported (pollution2 slice): {@link #explode()} sets both
 * flags (the original {@code IOverpressurable} callback), refining stops, the fluid provider
 * and receiver speeds drop to zero and {@link #tickOnFire()} burns 10 mB per tank per tick,
 * igniting entities in the original box and emitting {@code SOOT_PER_SECOND * 70} soot every
 * 20 ticks; {@link #tryExtinguish(ExtinguishType)} keeps the original foam/CO2/water rules.
 * The overpressure system that calls {@code explode()} in the original is not ported, so the
 * trigger itself stays blocked.</p>
 */
public class RefineryEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IEnergyReceiver, IFluidCopiable, IPortManaged, IPersistentNBT, com.hbm.port.api.tile.IOverpressurable {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    /** {@code maxPower}. */
    public static final long MAX_POWER = 1_000L;
    /** {@code maxSulfur}. */
    public static final int MAX_SULFUR = 10;
    /** {@code new FluidTank(Fluids.HOTOIL, 64_000)}. */
    public static final int INPUT_TANK_CAPACITY = 64_000;
    /** {@code new FluidTank(Fluids.HEAVYOIL, 24_000)} and the three other fraction tanks. */
    public static final int OUTPUT_TANK_CAPACITY = 24_000;
    /** {@code tanks[0].getFill() < 100} in {@code refine()}. */
    public static final int INPUT_PER_OPERATION = 100;
    /** {@code power < 5} in {@code refine()}. */
    public static final int POWER_PER_OPERATION = 5;
    /** {@code super(13)}. */
    public static final int INVENTORY_SIZE = 13;

    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_INPUT_CAN_IN = 1;
    public static final int SLOT_INPUT_CAN_OUT = 2;
    public static final int SLOT_HEAVY_IN = 3;
    public static final int SLOT_HEAVY_OUT = 4;
    public static final int SLOT_NAPHTHA_IN = 5;
    public static final int SLOT_NAPHTHA_OUT = 6;
    public static final int SLOT_LIGHT_IN = 7;
    public static final int SLOT_LIGHT_OUT = 8;
    public static final int SLOT_PETROLEUM_IN = 9;
    public static final int SLOT_PETROLEUM_OUT = 10;
    public static final int SLOT_SULFUR_OUT = 11;
    public static final int SLOT_FLUID_ID = 12;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_TANK_FILL = 2;
    public static final int DATA_TANK_TYPE = 12;
    public static final int DATA_IS_ON = 17;
    public static final int DATA_COUNT = 18;

    /** {@code tanks}: index 0 HOTOIL, 1 HEAVYOIL, 2 NAPHTHA, 3 LIGHTOIL, 4 PETROLEUM. */
    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.HOTOIL, INPUT_TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.HEAVYOIL, OUTPUT_TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.NAPHTHA, OUTPUT_TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.LIGHTOIL, OUTPUT_TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.PETROLEUM, OUTPUT_TANK_CAPACITY)
    };

    public long power;
    public int sulfur;
    public boolean isOn;
    /** {@code TileEntityMachineRefinery.hasExploded}. */
    public boolean hasExploded;
    /** {@code TileEntityMachineRefinery.onFire}. */
    public boolean onFire;

    /** Mirror of the original {@code IRepairable.EnumExtinguishType} (the port has no IRepairable). */
    public enum ExtinguishType { WATER, FOAM, SAND, CO2 }

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            if (index == DATA_POWER_LOW) return (int) (power & 0xFFFFL);
            if (index == DATA_POWER_HIGH) return (int) (power >>> 16);
            if (index == DATA_IS_ON) return isOn ? 1 : 0;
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

    public RefineryEntity(BlockPos pos, BlockState state) {
        super(RefineryRegistration.MACHINE_REFINERY_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RefineryEntity refinery) {
        refinery.tick();
    }
    /** {@code setupAllPorts}/{@code updatePortPIFIFO.} group. */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] portDefs;

    /** Layout ports as {@code TilePort} definitions, cached like the original {@code cachedPorts}. */
    public PortDef[] getTilePorts() {
        if (this.portDefs == null) {
            this.portDefs = PortDefs.groupByCell(getPorts(), RefineryLayout.Port::pos, RefineryLayout.Port::side);
        }
        return this.portDefs;
    }


    /** {@code TileEntityMachineRefinery.updateEntity}, server side, minus battery/ports/packets. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            this.ports.setupAllPorts(getTilePorts());
            this.ports.updatePortPIFIFO(serverLevel);
        }
        this.isOn = false;

        if (this.hasExploded) {
            if (this.onFire) this.tickOnFire();
            return;
        }

        // Library.chargeTEFromItems(slots, 0, power, maxPower), inside the unexploded branch.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());
        this.applyIdentifierSlot();
        boolean changed = this.power != powerBeforeBattery;
        changed |= FluidContainerSlots.drainInto(this.tanks[0], this.items, SLOT_INPUT_CAN_IN, SLOT_INPUT_CAN_OUT);

        changed |= this.refine();

        changed |= FluidContainerSlots.fillFrom(this.tanks[1], this.items, SLOT_HEAVY_IN, SLOT_HEAVY_OUT);
        changed |= FluidContainerSlots.fillFrom(this.tanks[2], this.items, SLOT_NAPHTHA_IN, SLOT_NAPHTHA_OUT);
        changed |= FluidContainerSlots.fillFrom(this.tanks[3], this.items, SLOT_LIGHT_IN, SLOT_LIGHT_OUT);
        changed |= FluidContainerSlots.fillFrom(this.tanks[4], this.items, SLOT_PETROLEUM_IN, SLOT_PETROLEUM_OUT);

        if (changed) this.setChanged();
    }

    /** {@code TileEntityMachineRefinery.explode}: the overpressure callback; sets both flags once. */
    public void explode() {
        if (this.hasExploded) return;
        this.hasExploded = true;
        this.onFire = true;
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    /** {@code TileEntityMachineRefinery.explode(World, int, int, int)}: the IOverpressurable entry. */
    @Override
    public void explode(Level world, BlockPos pos) {
        this.explode();
    }

    /** {@code TileEntityMachineRefinery.isDamaged}: the exploded state. */
    public boolean isDamaged() {
        return this.hasExploded;
    }

    /** {@code TileEntityMachineRefinery.tryExtinguish}: foam/CO2 put the fire out, water on fuel explodes. */
    public void tryExtinguish(ExtinguishType type) {
        if (!this.hasExploded || !this.onFire) return;
        if (type == ExtinguishType.FOAM || type == ExtinguishType.CO2) {
            this.onFire = false;
            this.setChanged();
            return;
        }
        if (type == ExtinguishType.WATER && this.level != null) {
            for (HbmFluidTank tank : this.tanks) {
                if (tank.getFill() > 0) {
                    this.level.explode(null, this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 1.5D,
                            this.worldPosition.getZ() + 0.5D, 5F, true, net.minecraft.world.level.Level.ExplosionInteraction.TNT);
                    return;
                }
            }
        }
    }

    /**
     * The on-fire branch of {@code TileEntityMachineRefinery.updateEntity}: burn 10 mB from
     * every non-empty tank, ignite entities in the original box for 5 seconds, spawn one flame
     * particle, and every 20 ticks emit {@code SOOT_PER_SECOND * 70} soot directly.
     */
    public void tickOnFire() {
        tickOnFire(this.level != null && this.level.getGameTime() % 20 == 0);
    }

    /** {@link #tickOnFire()} with the 20-tick soot gate supplied (the game-time gate split out for tests). */
    public void tickOnFire(boolean emitSoot) {
        if (this.level == null || this.level.isClientSide || !this.hasExploded || !this.onFire) return;
        boolean hasFuel = false;
        for (int i = 0; i < this.tanks.length; i++) {
            if (this.tanks[i].getFill() > 0) {
                this.tanks[i].setFill(Math.max(this.tanks[i].getFill() - 10, 0));
                hasFuel = true;
            }
        }
        if (!hasFuel) return;
        int x = this.worldPosition.getX();
        int y = this.worldPosition.getY();
        int z = this.worldPosition.getZ();
        AABB box = new AABB(x - 1.5D, y, z - 1.5D, x + 2.5D, y + 8D, z + 2.5D);
        for (Entity affected : this.level.getEntitiesOfClass(Entity.class, box)) affected.setSecondsOnFire(5);
        this.level.addParticle(ParticleTypes.FLAME, x + this.level.random.nextDouble(),
                y + 1.5D + this.level.random.nextDouble() * 3D, z + this.level.random.nextDouble(),
                this.level.random.nextGaussian() * 0.05D, 0.1D, this.level.random.nextGaussian() * 0.05D);
        if (emitSoot) {
            PollutionHandler.pollute(this.level, this.worldPosition, PollutionType.SOOT, PollutionSources.REFINERY_ON_FIRE_SOOT);
        }
        this.setChanged();
    }

    /** {@code tanks[0].setType(12, slots)}: a fluid identifier in slot 12 retypes the input tank. */
    private void applyIdentifierSlot() {
        ItemStack stack = this.items.get(SLOT_FLUID_ID);
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemFluidIdentifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(stack);
        if (this.tanks[0].getTankType() != type) this.tanks[0].setTankType(type);
    }

    /**
     * {@code refine()}: look up the recipe for the input tank type, retype the four output tanks,
     * then run one 100 mB / 5 HE operation if the outputs have room.
     */
    private boolean refine() {
        RefineryRecipe recipe = RefineryRecipes.find(this.level, this.tanks[0].getTankType());
        if (recipe == null) {
            boolean changed = false;
            for (int i = 1; i < this.tanks.length; i++) {
                changed |= this.tanks[i].getTankType() != HbmFluids.NONE;
                this.tanks[i].setTankType(HbmFluids.NONE);
            }
            return changed;
        }

        boolean changed = false;
        for (int i = 0; i < RefineryRecipe.OUTPUT_COUNT; i++) {
            HbmFluid type = recipe.output(i).fluid();
            changed |= this.tanks[i + 1].getTankType() != type;
            this.tanks[i + 1].setTankType(type);
        }

        if (this.power < POWER_PER_OPERATION || this.tanks[0].getFill() < INPUT_PER_OPERATION) return changed;

        for (int i = 0; i < RefineryRecipe.OUTPUT_COUNT; i++) {
            if (this.tanks[i + 1].getFill() + recipe.output(i).amount() > this.tanks[i + 1].getMaxFill()) return changed;
        }

        this.isOn = true;
        this.tanks[0].setFill(this.tanks[0].getFill() - INPUT_PER_OPERATION);
        for (int i = 0; i < RefineryRecipe.OUTPUT_COUNT; i++) {
            this.tanks[i + 1].setFill(this.tanks[i + 1].getFill() + recipe.output(i).amount());
        }

        this.sulfur++;
        if (this.sulfur >= MAX_SULFUR) {
            this.sulfur -= MAX_SULFUR;
            this.insertSolid(recipe.solid());
        }

        this.power -= POWER_PER_OPERATION;
        if (this.level.getGameTime() % 20 == 0) {
            PollutionHandler.pollute(this.level, this.worldPosition, PollutionType.SOOT, PollutionSources.REFINERY_SOOT);
        }
        return true;
    }

    /** The {@code slots[11]} insertion half of {@code refine()}. */
    private void insertSolid(ItemStack out) {
        if (out.isEmpty()) return;
        ItemStack existing = this.items.get(SLOT_SULFUR_OUT);
        if (existing.isEmpty()) {
            this.items.set(SLOT_SULFUR_OUT, out.copy());
            return;
        }
        if (ItemStack.isSameItemSameTags(existing, out) && existing.getCount() + out.getCount() <= existing.getMaxStackSize()) {
            existing.grow(out.getCount());
        }
    }

    public long getPowerScaled(long scale) {
        return (this.power * scale) / MAX_POWER;
    }

    public ContainerData data() { return this.data; }

    /// PORTS ///

    /** {@code getPorts()}: the eight {@code TilePortShapes.refinery} definitions. */
    public List<RefineryLayout.Port> getPorts() {
        return RefineryLayout.ports(this.worldPosition);
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machineRefinery"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RefineryMenu(id, inventory, this, this.data);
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

    /** {@code slot_access}: pipes only reach the sulfur output. */
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_SULFUR_OUT}; }
    /** {@code isItemValidForSlot} is always false; the original container's plain Slots still accept manual input. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }
    /** {@code canInsertItem} delegates to {@code isItemValidForSlot}, which is always false. */
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == SLOT_SULFUR_OUT; }

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[1], this.tanks[2], this.tanks[3], this.tanks[4]}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0]}; }

    /** {@code canConnect}: every side except the bottom one. */
    @Override public boolean canConnect(HbmFluid type, Direction side) { return side != null && side != Direction.DOWN; }

    /** {@code getProviderSpeed}: zero once exploded. */
    @Override public long getProviderSpeed(HbmFluid type, int pressure) { return this.hasExploded ? 0L : 1_000_000_000L; }

    /** {@code getReceiverSpeed}: zero once exploded. */
    @Override public long getReceiverSpeed(HbmFluid type, int pressure) { return this.hasExploded ? 0L : 1_000_000_000L; }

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

    /** {@code TileEntityMachineRefinery.writeNBT}: the five tanks under numeric keys plus hasExploded/onFire. */
    @Override public void writePersistentNBT(CompoundTag nbt) {
        if (this.tanks[0].getFill() == 0 && this.tanks[1].getFill() == 0 && this.tanks[2].getFill() == 0 && this.tanks[3].getFill() == 0 && this.tanks[4].getFill() == 0) return;
        CompoundTag data = new CompoundTag();
        this.tanks[0].writeToNBT(data, "0");
        this.tanks[1].writeToNBT(data, "1");
        this.tanks[2].writeToNBT(data, "2");
        this.tanks[3].writeToNBT(data, "3");
        this.tanks[4].writeToNBT(data, "4");
        data.putBoolean("hasExploded", this.hasExploded);
        data.putBoolean("onFire", this.onFire);
        nbt.put(NBT_PERSISTENT_KEY, data);
    }

    @Override public void readPersistentNBT(CompoundTag nbt) {
        CompoundTag data = nbt.getCompound(NBT_PERSISTENT_KEY);
        this.tanks[0].readFromNBT(data, "0");
        this.tanks[1].readFromNBT(data, "1");
        this.tanks[2].readFromNBT(data, "2");
        this.tanks[3].readFromNBT(data, "3");
        this.tanks[4].readFromNBT(data, "4");
        this.hasExploded = data.getBoolean("hasExploded");
        this.onFire = data.getBoolean("onFire");
        if (this.level != null) this.setChanged();
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.power = tag.getLong("power");
        this.tanks[0].readFromNBT(tag, "input");
        this.tanks[1].readFromNBT(tag, "heavy");
        this.tanks[2].readFromNBT(tag, "naphtha");
        this.tanks[3].readFromNBT(tag, "light");
        this.tanks[4].readFromNBT(tag, "petroleum");
        this.sulfur = tag.getInt("sulfur");
        this.hasExploded = tag.getBoolean("exploded");
        this.onFire = tag.getBoolean("onFire");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("power", this.power);
        this.tanks[0].writeToNBT(tag, "input");
        this.tanks[1].writeToNBT(tag, "heavy");
        this.tanks[2].writeToNBT(tag, "naphtha");
        this.tanks[3].writeToNBT(tag, "light");
        this.tanks[4].writeToNBT(tag, "petroleum");
        tag.putInt("sulfur", this.sulfur);
        tag.putBoolean("exploded", this.hasExploded);
        tag.putBoolean("onFire", this.onFire);
    }

    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.load(packet.getTag());
    }
}
