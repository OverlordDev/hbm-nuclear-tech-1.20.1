package com.hbm.port.machine.zirnox;

import com.hbm.port.block.reactorleft.ReactorLeftRegistration;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.material.zirnox.ZirnoxFuel;
import com.hbm.port.material.zirnox.ZirnoxFuels;
import com.hbm.port.material.zirnox.ZirnoxRodItem;
import com.hbm.port.material.zirnox.ZirnoxRodRegistration;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityReactorZirnox}.
 *
 * <p>Values are the original ones: {@code maxHeat = 100,000}, {@code maxPressure = 100,000}, a
 * 8,000 mB SUPERHOTSTEAM tank, a 16,000 mB CARBONDIOXIDE tank, a 32,000 mB WATER tank, 28 slots
 * (0-23 fuel rods, 24 filled CO2 container in, 25 emptied container out) and the original
 * neighbouring-slot table. A burning rod adds its heat and one life point per
 * {@code neighbourCount + 1} iteration; a breeding rod uses only the neighbour count and adds no
 * heat. Once {@code life > maxLife} the rod is replaced by its {@code ZirnoxFuels} output.</p>
 *
 * <p>Each tick the pressure is recomputed as {@code CO2 * 2 + heat * CO2 / 16,000}. While
 * {@code 0 < heat < 100,000} and water, CO2 and steam space are available, the original steam
 * formula produces mB of SUPERHOTSTEAM from the same amount of water and cools the core by
 * {@code heat * pressure / 1,000,000}; otherwise the core loses 10 heat. CO2 is not consumed by
 * this process in the original (it is the heat-transfer medium and the pressure source); the vent
 * control removes 1,000 mB at a time.</p>
 *
 * <p>The original has no control rods or control-rod slider in this revision: the GUI's control
 * button is an on/off switch ({@code isOn}), and redstone forces the reactor on and prevents the
 * manual switch from turning it off. This class transfers that exact behaviour.</p>
 *
 * <p>Deviations, all documented in {@code merge/zirnox/NOTES.md}: the tilt check, the satellite
 * scan report, redstone-over-radio, OpenComputers and EnergyControl hooks, the debris entity, the
 * waste placement, the
 * sound file and the achievement/radMark handling are omitted. Meltdown still clears the rods,
 * removes the multiblock and creates the original power-12 explosion.</p>
 */
public class ZirnoxEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver {
    /** The model reaches outside the core cell. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    /** {@code TileEntityReactorZirnox.maxHeat}. */
    public static final int MAX_HEAT = 100_000;
    /** {@code TileEntityReactorZirnox.maxPressure}. */
    public static final int MAX_PRESSURE = 100_000;
    /** {@code new FluidTank(Fluids.SUPERHOTSTEAM, 8000)}. */
    public static final int STEAM_CAPACITY = 8_000;
    /** {@code new FluidTank(Fluids.CARBONDIOXIDE, 16000)}. */
    public static final int CARBON_DIOXIDE_CAPACITY = 16_000;
    /** {@code new FluidTank(Fluids.WATER, 32000)}. */
    public static final int WATER_CAPACITY = 32_000;
    /** {@code super(28)}. */
    public static final int INVENTORY_SIZE = 28;
    /** The 24 rod slots; {@code slots_io} exposes exactly these. */
    public static final int ROD_SLOTS = 24;
    public static final int SLOT_FLUID_IN = 24;
    public static final int SLOT_FLUID_OUT = 25;

    public static final int DATA_HEAT_LOW = 0;
    public static final int DATA_HEAT_HIGH = 1;
    public static final int DATA_PRESSURE_LOW = 2;
    public static final int DATA_PRESSURE_HIGH = 3;
    public static final int DATA_STEAM_LOW = 4;
    public static final int DATA_STEAM_HIGH = 5;
    public static final int DATA_WATER_LOW = 6;
    public static final int DATA_WATER_HIGH = 7;
    public static final int DATA_CARBON_DIOXIDE_LOW = 8;
    public static final int DATA_CARBON_DIOXIDE_HIGH = 9;
    public static final int DATA_IS_ON = 10;
    public static final int DATA_REDSTONE_POWERED = 11;
    public static final int DATA_STEAM_TYPE = 12;
    public static final int DATA_WATER_TYPE = 13;
    public static final int DATA_CARBON_DIOXIDE_TYPE = 14;
    public static final int DATA_COUNT = 15;

    /** {@code TileEntityReactorZirnox.steam}. */
    public final HbmFluidTank steam = new HbmFluidTank(HbmFluids.SUPERHOTSTEAM, STEAM_CAPACITY);
    /** {@code TileEntityReactorZirnox.carbonDioxide}. */
    public final HbmFluidTank carbonDioxide = new HbmFluidTank(HbmFluids.CARBONDIOXIDE, CARBON_DIOXIDE_CAPACITY);
    /** {@code TileEntityReactorZirnox.water}. */
    public final HbmFluidTank water = new HbmFluidTank(HbmFluids.WATER, WATER_CAPACITY);

    /** {@code getTanks()}: steam, CO2, water. */
    private final HbmFluidTank[] tanks = {this.steam, this.carbonDioxide, this.water};
    /** {@code getAllTanks()}: water, steam, CO2. */
    private final HbmFluidTank[] allTanks = {this.water, this.steam, this.carbonDioxide};
    private final HbmFluidTank[] sendingTanks = {this.steam};
    private final HbmFluidTank[] receivingTanks = {this.water, this.carbonDioxide};

    public int heat;
    public int pressure;
    public boolean isOn;
    public boolean redstonePowered;
    /** {@code TileEntityReactorZirnox.output}: mB produced in the current tick. */
    public int output;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private boolean loaded = true;

    /** The original {@code getNeighbouringSlots} table, index for index. */
    private static final int[][] NEIGHBOURS = {
            {1, 7}, {0, 2, 8}, {1, 9},
            {4, 10}, {3, 5, 11}, {4, 6, 12}, {5, 13},
            {0, 8, 14}, {1, 7, 9, 15}, {2, 8, 16},
            {3, 11, 17}, {4, 10, 12, 18}, {5, 11, 13, 19}, {6, 12, 20},
            {7, 15, 21}, {8, 14, 16, 22}, {9, 15, 23},
            {10, 18}, {11, 17, 19}, {12, 18, 20}, {13, 19},
            {14, 22}, {15, 21, 23}, {16, 22}
    };

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_HEAT_LOW -> heat & 0xFFFF;
                case DATA_HEAT_HIGH -> heat >>> 16;
                case DATA_PRESSURE_LOW -> pressure & 0xFFFF;
                case DATA_PRESSURE_HIGH -> pressure >>> 16;
                case DATA_STEAM_LOW -> steam.getFill() & 0xFFFF;
                case DATA_STEAM_HIGH -> steam.getFill() >>> 16;
                case DATA_WATER_LOW -> water.getFill() & 0xFFFF;
                case DATA_WATER_HIGH -> water.getFill() >>> 16;
                case DATA_CARBON_DIOXIDE_LOW -> carbonDioxide.getFill() & 0xFFFF;
                case DATA_CARBON_DIOXIDE_HIGH -> carbonDioxide.getFill() >>> 16;
                case DATA_IS_ON -> isOn ? 1 : 0;
                case DATA_REDSTONE_POWERED -> redstonePowered ? 1 : 0;
                case DATA_STEAM_TYPE -> steam.getTankType().getId();
                case DATA_WATER_TYPE -> water.getTankType().getId();
                case DATA_CARBON_DIOXIDE_TYPE -> carbonDioxide.getTankType().getId();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public ZirnoxEntity(BlockPos pos, BlockState state) {
        super(ZirnoxRegistration.MACHINE_ZIRNOX_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ZirnoxEntity zirnox) {
        zirnox.tick();
    }

    /** {@code TileEntityReactorZirnox.updateEntity}, server side, minus tilt/ports/network push. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.redstonePowered) this.isOn = true;
        this.output = 0;

        boolean changed = FluidContainerSlots.drainInto(this.carbonDioxide, this.items, SLOT_FLUID_IN, SLOT_FLUID_OUT);

        if (this.isOn) {
            for (int i = 0; i < ROD_SLOTS; i++) {
                ItemStack stack = this.items.get(i);
                if (!stack.isEmpty() && stack.getItem() instanceof ZirnoxRodItem) {
                    this.decay(i);
                    changed = true;
                } else if (!stack.isEmpty() && stack.is(
                        com.hbm.port.item.miscitems.MiscItemsRegistration.item("meteorite_sword_bred"))) {
                    this.items.set(i, new ItemStack(
                            com.hbm.port.item.miscitems.MiscItemsRegistration.item("meteorite_sword_irradiated")));
                    changed = true;
                }
            }
        }

        this.pressure = this.carbonDioxide.getFill() * 2
                + (int) ((float) this.heat * ((float) this.carbonDioxide.getFill() / (float) this.carbonDioxide.getMaxFill()));

        if (this.heat > 0 && this.heat < MAX_HEAT) {
            if (this.water.getFill() > 0 && this.carbonDioxide.getFill() > 0 && this.steam.getFill() < this.steam.getMaxFill()) {
                this.generateSteam();
                // (x * pressure) / 1,000,000
                this.heat -= (int) ((float) this.heat * (float) this.pressure / 1_000_000F);
            } else {
                this.heat -= 10;
            }
            changed = true;
        }

        if (this.checkIfMeltdown()) return;
        if (changed) this.setChanged();
    }

    /** {@code generateSteam}: the original float formula, truncated to an int. */
    private void generateSteam() {
        if (this.heat > 10256) {
            int cycle = (int) ((((float) this.heat - 10256F) / (float) MAX_HEAT)
                    * Math.min(((float) this.carbonDioxide.getFill() / 14000F), 1F) * 25F * 7.5F);
            this.output = cycle;

            this.water.setFill(this.water.getFill() - cycle);
            this.steam.setFill(this.steam.getFill() + cycle);
        }
    }

    /** {@code hasFuelRod}: a burning (non-breeding) ZIRNOX rod. */
    private boolean hasFuelRod(int id) {
        ItemStack stack = this.items.get(id);
        if (stack.isEmpty() || !(stack.getItem() instanceof ZirnoxRodItem rod)) return false;
        return !rod.fuel().breeding();
    }

    /** {@code getNeighbourCount}. */
    private int getNeighbourCount(int id) {
        int[] neighbours = NEIGHBOURS[id];
        if (neighbours == null) return 0;
        int count = 0;
        for (int neighbour : neighbours) if (this.hasFuelRod(neighbour)) count++;
        return count;
    }

    /** {@code decay}: itemstack in {@code items[id]} has to contain a {@link ZirnoxRodItem}. */
    private void decay(int id) {
        ZirnoxFuel fuel = ((ZirnoxRodItem) this.items.get(id).getItem()).fuel();
        int decay = this.getNeighbourCount(id);
        if (!fuel.breeding()) decay++;

        for (int i = 0; i < decay; i++) {
            this.heat += fuel.heat();
            ZirnoxRodItem.incrementLifeTime(this.items.get(id));

            if (ZirnoxRodItem.getLifeTime(this.items.get(id)) > fuel.maxLife()) {
                this.items.set(id, depletedStack(fuel));
                break;
            }
        }
    }

    /** {@code fuelMap.get(new ComparableStack(slot)).copy()}: the depletion/breeding product. */
    private static ItemStack depletedStack(ZirnoxFuel fuel) {
        Item item = ZirnoxRodRegistration.item(fuel.depletionTarget());
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    /** {@code checkIfMeltdown}; returns true when the block entity was removed. */
    private boolean checkIfMeltdown() {
        if (this.pressure > MAX_PRESSURE || this.heat > MAX_HEAT) {
            this.meltdown();
            return true;
        }
        return false;
    }

    /**
     * The original meltdown, minus the debris entity, waste
     * placement and the achievement/radMark handling: clear the rods, remove the multiblock and
     * create the original power-12 explosion at the core.
     */
    private void meltdown() {
        for (int i = 0; i < this.items.size(); i++) this.items.set(i, ItemStack.EMPTY);
        BlockPos core = this.worldPosition;
        if (this.level == null) return;

        this.level.playSound(null, core.getX() + 0.5D, core.getY() + 2.5D, core.getZ() + 0.5D,
                SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 10.0F, 1.0F);
        Direction facing = getBlockState().getValue(ZirnoxBlock.FACING);
        ZirnoxBlock.dismantle(this.level, core, false);
        ReactorLeftRegistration.WRECK.get().build(this.level, core, facing);
        this.level.explode(null, core.getX() + 0.5D, core.getY() + 3.5D, core.getZ() + 0.5D, 12.0F,
                Level.ExplosionInteraction.TNT);
        if (this.level instanceof net.minecraft.server.level.ServerLevel server) {
            net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(core.getX() + 0.5D,
                    core.getY() + 0.5D, core.getZ() + 0.5D, core.getX() + 0.5D, core.getY() + 0.5D,
                    core.getZ() + 0.5D).inflate(100.0D);
            for (var player : server.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, box)) {
                com.hbm.port.entity.mob2.Mob2Hooks.markRad(player);
            }
        }
    }

    /** {@code getGaugeScaled}. */
    public int getGaugeScaled(int scale, int type) {
        return switch (type) {
            case 0 -> (this.steam.getFill() * scale) / this.steam.getMaxFill();
            case 1 -> (this.carbonDioxide.getFill() * scale) / this.carbonDioxide.getMaxFill();
            case 2 -> (this.water.getFill() * scale) / this.water.getMaxFill();
            case 3 -> (this.heat * scale) / MAX_HEAT;
            case 4 -> (this.pressure * scale) / MAX_PRESSURE;
            default -> 1;
        };
    }

    /** {@code setRedstonePowered}: a falling edge switches the reactor off. */
    public void setRedstonePowered(boolean powered) {
        if (!powered && this.redstonePowered) this.isOn = false;
        this.redstonePowered = powered;
        this.setChanged();
    }

    /** {@code receiveControl}: id 0 is the on/off control, id 1 the CO2 vent. */
    public boolean handleButton(int id) {
        return switch (id) {
            case ZirnoxMenu.BUTTON_CONTROL -> {
                if (!this.redstonePowered) {
                    this.isOn = !this.isOn;
                    this.setChanged();
                }
                yield true;
            }
            case ZirnoxMenu.BUTTON_VENT -> {
                this.carbonDioxide.setFill(this.carbonDioxide.getFill() - 1000);
                this.setChanged();
                yield true;
            }
            default -> false;
        };
    }

    /** {@code TileEntityReactorZirnox.getPorts()}: four lateral port cells plus the top extra. */
    public List<ZirnoxLayout.Port> getPorts() {
        return ZirnoxLayout.ports(this.worldPosition, this.getFacing());
    }

    public Direction getFacing() {
        return this.getBlockState().getValue(ZirnoxBlock.FACING);
    }

    /**
     * {@code IFluidStandardTransceiverMK2.canConnect}: the four lateral ports accept the three
     * reactor fluids. The top {@code getAllPorts} extra exists as a proxy but is not one of the
     * core's {@code getPorts} entries in the original, so UP is refused.
     */
    @Override public boolean canConnect(HbmFluid type, Direction side) {
        if (side == null || side == Direction.UP) return false;
        return type == HbmFluids.WATER || type == HbmFluids.CARBONDIOXIDE || type == HbmFluids.SUPERHOTSTEAM;
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() {
        return Component.translatable("container.hbm.reactorZirnox");
    }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ZirnoxMenu(id, inventory, this, this.data);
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

    /** {@code getAccessibleSlotsFromSide}: only the 24 rod slots. */
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return slot < ROD_SLOTS && stack.getItem() instanceof ZirnoxRodItem; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot < ROD_SLOTS && !(stack.getItem() instanceof ZirnoxRodItem); }

    /// FLUID NETWORK ///

    @Override public HbmFluidTank[] getAllTanks() { return this.allTanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return this.sendingTanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return this.receivingTanks; }

    /** {@code getTanks()}, in the original steam/CO2/water order. */
    public HbmFluidTank[] getTanks() { return this.tanks; }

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

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.heat = tag.getInt("heat");
        this.pressure = tag.getInt("pressure");
        this.isOn = tag.getBoolean("isOn");
        this.steam.readFromNBT(tag, "steam");
        this.carbonDioxide.readFromNBT(tag, "carbondioxide");
        this.water.readFromNBT(tag, "water");
        this.redstonePowered = tag.getBoolean("redstonePowered");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putInt("heat", this.heat);
        tag.putInt("pressure", this.pressure);
        tag.putBoolean("isOn", this.isOn);
        this.steam.writeToNBT(tag, "steam");
        this.carbonDioxide.writeToNBT(tag, "carbondioxide");
        this.water.writeToNBT(tag, "water");
        tag.putBoolean("redstonePowered", this.redstonePowered);
    }
}
