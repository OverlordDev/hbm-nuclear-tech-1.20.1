package com.hbm.port.missile.assembly;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerRegistry;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.missile.Designator;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.FuelType;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.PartSize;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.Nameable;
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

/**
 * Port of {@code com.hbm.tileentity.bomb.TileEntityLaunchTable} (673 lines), the large custom
 * missile launch table.
 *
 * <p>Everything that decides a launch is transferred exactly:</p>
 * <ul>
 *   <li>eight slots: 0 missile, 1 designator, 2/3 fuel and oxidizer input, 4 solid fuel,
 *       5 battery, 6/7 fuel and oxidizer output;</li>
 *   <li>{@link #MAX_POWER} 100,000 HE and the original launch cost
 *       {@code maxPower * 0.75} = 75,000 HE;</li>
 *   <li>two 100,000 mB tanks and the original 250 mB per {@code rocket_fuel} item into the
 *       100,000 mB solid buffer;</li>
 *   <li>the original fuel mapping (kerosene/peroxide, hydrogen/oxygen, xenon, balefire/peroxide)
 *       and the three fuel gauge states of {@code solidState/liquidState/oxidizerState};</li>
 *   <li>the 9 x 9 footprint redstone scan of {@code updateEntity} and the designator launch;</li>
 *   <li>the accuracy scattering of {@code launchTo} and the 8 NBT keys.</li>
 * </ul>
 *
 * <p>Deviations, all listed in {@code merge/launchtable/NOTES.md}: {@code IBatteryItem} and
 * therefore {@code Library.chargeTEFromItems} are not ported, so slot 5 stays inert; the capacity
 * of the launch table is not synced by a mod packet but through {@link ContainerData}; the client
 * smoke puff and the take-off sound are not ported. Energy and fluid arrive through the ported
 * UNINOS networks, which scan the core itself, so the original dummy-part proxy connection flags
 * have no equivalent.</p>
 */
public class LaunchTableEntity extends BlockEntity
        implements IEnergyReceiver, IFluidStandardReceiver, WorldlyContainer, MenuProvider, Nameable {
    public static final int SLOT_MISSILE = 0;
    public static final int SLOT_DESIGNATOR = 1;
    public static final int SLOT_FUEL_IN = 2;
    public static final int SLOT_OXIDIZER_IN = 3;
    public static final int SLOT_SOLID = 4;
    public static final int SLOT_BATTERY = 5;
    public static final int SLOT_FUEL_OUT = 6;
    public static final int SLOT_OXIDIZER_OUT = 7;
    public static final int SLOT_COUNT = 8;

    public static final long MAX_POWER = 100_000L;
    /** {@code maxPower * 0.75}: the original launch cost and the {@code canLaunch} threshold. */
    public static final long LAUNCH_POWER = 75_000L;
    public static final int MAX_SOLID = 100_000;
    public static final int TANK_CAPACITY = 100_000;
    /** Original {@code solid + 250 <= maxSolid} per {@code rocket_fuel} item. */
    public static final int SOLID_PER_ROCKET_FUEL = 250;
    /** Original {@code access = {0}}: automation sees the missile slot only, extraction refused. */
    private static final int[] ACCESS = {SLOT_MISSILE};
    /** {@code PartSize.SIZE_10} at construction time. */
    public static final PartSize DEFAULT_PAD_SIZE = PartSize.SIZE_10;
    public static final int DATA_COUNT = 16;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY)};
    public long power;
    public int solid;
    public PartSize padSize = DEFAULT_PAD_SIZE;
    @Nullable
    private String customName;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            int powerBits = (int) Math.min(power, Integer.MAX_VALUE);
            return switch (index) {
                case 0 -> padSize.ordinal();
                case 1 -> isMissileValid() ? 1 : 0;
                case 2 -> hasDesignator() ? 1 : 0;
                case 3 -> solidState() + 1;
                case 4 -> liquidState() + 1;
                case 5 -> oxidizerState() + 1;
                case 6 -> ShortSync.low(powerBits);
                case 7 -> ShortSync.high(powerBits);
                case 8 -> ShortSync.low(solid);
                case 9 -> ShortSync.high(solid);
                case 10 -> ShortSync.low(tanks[0].getFill());
                case 11 -> ShortSync.high(tanks[0].getFill());
                case 12 -> tanks[0].getTankType().getId();
                case 13 -> ShortSync.low(tanks[1].getFill());
                case 14 -> ShortSync.high(tanks[1].getFill());
                case 15 -> tanks[1].getTankType().getId();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public LaunchTableEntity(BlockPos pos, BlockState state) {
        super(LaunchTableRegistration.LAUNCH_TABLE_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LaunchTableEntity entity) {
        entity.tick();
    }

    /** Original {@code updateEntity} server branch. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;

        this.updateTypes();
        this.loadTank(SLOT_FUEL_IN, SLOT_FUEL_OUT, this.tanks[0]);
        this.loadTank(SLOT_OXIDIZER_IN, SLOT_OXIDIZER_OUT, this.tanks[1]);

        // Library.chargeTEFromItems(slots, 5, power, maxPower).
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());

        if (this.items.get(SLOT_SOLID).is(LaunchTableRegistration.rocketFuel())
                && this.solid + SOLID_PER_ROCKET_FUEL <= MAX_SOLID) {
            this.items.get(SLOT_SOLID).shrink(1);
            if (this.items.get(SLOT_SOLID).isEmpty()) this.items.set(SLOT_SOLID, ItemStack.EMPTY);
            this.solid += SOLID_PER_ROCKET_FUEL;
            this.setChanged();
        }

        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (this.level.hasNeighborSignal(this.worldPosition.offset(dx, 0, dz)) && this.canLaunch()) {
                    this.launchFromDesignator();
                    return;
                }
            }
        }
    }

    /** Original {@code updateTypes}: the fuselage fuel defines both tank types. */
    public void updateTypes() {
        MissileStruct multipart = getStruct(this.items.get(SLOT_MISSILE));
        if (multipart == null || multipart.fuselage == null || multipart.fuselage.attributes == null) return;
        switch ((FuelType) multipart.fuselage.attributes[0]) {
            case KEROSENE -> {
                this.tanks[0].setTankType(HbmFluids.KEROSENE);
                this.tanks[1].setTankType(HbmFluids.PEROXIDE);
            }
            case HYDROGEN -> {
                this.tanks[0].setTankType(HbmFluids.HYDROGEN);
                this.tanks[1].setTankType(HbmFluids.OXYGEN);
            }
            case XENON -> this.tanks[0].setTankType(HbmFluids.XENON);
            case BALEFIRE -> {
                this.tanks[0].setTankType(HbmFluids.BALEFIRE);
                this.tanks[1].setTankType(HbmFluids.PEROXIDE);
            }
            case SOLID -> { }
        }
    }

    /** Original {@code FluidTank.loadTank(in, out, slots)} through the ported container registry. */
    private boolean loadTank(int in, int out, HbmFluidTank tank) {
        ItemStack input = this.items.get(in);
        if (input.isEmpty()) return false;
        int amount = FluidContainerRegistry.getAmount(input);
        if (amount <= 0) return false;
        HbmFluid fluid = FluidContainerRegistry.getFluid(input);
        if (fluid != tank.getTankType()) return false;
        if (tank.getFill() + amount > tank.getMaxFill()) return false;
        ItemStack empty = FluidContainerRegistry.getEmptyContainer(input);
        if (empty == null || empty.isEmpty()) return false;
        ItemStack output = this.items.get(out);
        if (!output.isEmpty() && (!ItemStack.isSameItemSameTags(output, empty)
                || output.getCount() + 1 > output.getMaxStackSize())) return false;

        tank.setFill(tank.getFill() + amount);
        input.shrink(1);
        if (input.isEmpty()) this.items.set(in, ItemStack.EMPTY);
        if (output.isEmpty()) this.items.set(out, empty.copy());
        else output.grow(1);
        this.setChanged();
        return true;
    }

    /** Original {@code canLaunch}: 75,000 HE, a size-matching missile and all three fuel states. */
    public boolean canLaunch() {
        return this.power >= LAUNCH_POWER && this.isMissileValid() && this.hasFuel();
    }

    public boolean hasFuel() {
        return this.solidState() != 0 && this.liquidState() != 0 && this.oxidizerState() != 0;
    }

    /** Original {@code isMissileValid}: the fuselage top must equal the pad size setting. */
    public boolean isMissileValid() {
        MissileStruct multipart = getStruct(this.items.get(SLOT_MISSILE));
        if (multipart == null || multipart.fuselage == null) return false;
        return multipart.fuselage.top == this.padSize;
    }

    /** Original {@code hasDesignator}. */
    public boolean hasDesignator() {
        ItemStack stack = this.items.get(SLOT_DESIGNATOR);
        return stack.getItem() instanceof Designator designator && designator.isReady(stack);
    }

    /** Original {@code solidState}: -1 not applicable, 0 short, 1 sufficient. */
    public int solidState() {
        MissileStruct multipart = getStruct(this.items.get(SLOT_MISSILE));
        if (multipart == null || multipart.fuselage == null) return -1;
        if ((FuelType) multipart.fuselage.attributes[0] != FuelType.SOLID) return -1;
        return this.solid >= (Float) multipart.fuselage.attributes[1] ? 1 : 0;
    }

    /** Original {@code liquidState}. */
    public int liquidState() {
        MissileStruct multipart = getStruct(this.items.get(SLOT_MISSILE));
        if (multipart == null || multipart.fuselage == null) return -1;
        return switch ((FuelType) multipart.fuselage.attributes[0]) {
            case KEROSENE, HYDROGEN, XENON, BALEFIRE ->
                    this.tanks[0].getFill() >= (Float) multipart.fuselage.attributes[1] ? 1 : 0;
            default -> -1;
        };
    }

    /** Original {@code oxidizerState}. */
    public int oxidizerState() {
        MissileStruct multipart = getStruct(this.items.get(SLOT_MISSILE));
        if (multipart == null || multipart.fuselage == null) return -1;
        return switch ((FuelType) multipart.fuselage.attributes[0]) {
            case KEROSENE, HYDROGEN, BALEFIRE ->
                    this.tanks[1].getFill() >= (Float) multipart.fuselage.attributes[1] ? 1 : 0;
            default -> -1;
        };
    }

    /** Original {@code launchFromDesignator}: launches only through a ready designator in slot 1. */
    public boolean launchFromDesignator() {
        ItemStack stack = this.items.get(SLOT_DESIGNATOR);
        if (stack.getItem() instanceof Designator designator && designator.isReady(stack)) {
            this.launchTo(designator.targetX(stack), designator.targetZ(stack));
            return true;
        }
        return false;
    }

    /**
     * Original {@code launchTo}: scatter the target by {@code chipInaccuracy * finMod}, spawn the
     * custom missile at {@code y + 2.5}, then subtract the fuel and clear the missile slot.
     */
    public MissileCustomEntity launchTo(int tX, int tZ) {
        ItemStack stack = this.items.get(SLOT_MISSILE);
        MissileStruct multipart = getStruct(stack);
        ItemCustomMissilePart chip = ItemCustomMissile.getPart(stack, ItemCustomMissile.CHIP);
        if (multipart == null || multipart.fuselage == null || multipart.thruster == null || chip == null) {
            return null;
        }
        float inaccuracy = (Float) chip.attributes[0];
        float finMod = multipart.fins == null ? 1F : (Float) multipart.fins.attributes[0];
        int[] target = scatterTarget(this.worldPosition.getX(), this.worldPosition.getZ(), tX, tZ,
                inaccuracy, finMod, this.level.random.nextFloat() * 360F);

        MissileCustomEntity missile = new MissileCustomEntity(this.level, this.worldPosition.getX() + 0.5F,
                this.worldPosition.getY() + 2.5F, this.worldPosition.getZ() + 0.5F,
                target[0], target[1], multipart);
        this.level.addFreshEntity(missile);

        this.subtractFuel();
        this.items.set(SLOT_MISSILE, ItemStack.EMPTY);
        this.setChanged();
        return missile;
    }

    /**
     * The original {@code launchTo} scattering, exposed so the contract tests can pin exact values:
     * {@code target = (xCoord - tX, 0, zCoord - tZ) * c * f}, rotated around Y by the given angle,
     * truncated to an int and added to the requested target.
     */
    public static int[] scatterTarget(int x, int z, int tX, int tZ, float chipInaccuracy, float finMod, float angleDegrees) {
        double dx = (x - tX) * (double) (chipInaccuracy * finMod);
        double dz = (z - tZ) * (double) (chipInaccuracy * finMod);
        double radians = Math.toRadians(angleDegrees);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        /* Vec3.rotateAroundY: x' = x*cos + z*sin, z' = z*cos - x*sin. */
        double rx = dx * cos + dz * sin;
        double rz = dz * cos - dx * sin;
        return new int[] {tX + (int) rx, tZ + (int) rz};
    }

    /** Original {@code subtractFuel}: the fuselage tank size, then the 75,000 HE launch cost. */
    private void subtractFuel() {
        MissileStruct multipart = getStruct(this.items.get(SLOT_MISSILE));
        if (multipart == null || multipart.fuselage == null) return;
        float amount = (Float) multipart.fuselage.attributes[1];
        int fuel = (int) amount;

        switch ((FuelType) multipart.fuselage.attributes[0]) {
            case KEROSENE, HYDROGEN, BALEFIRE -> {
                this.tanks[0].setFill(this.tanks[0].getFill() - fuel);
                this.tanks[1].setFill(this.tanks[1].getFill() - fuel);
            }
            case XENON -> this.tanks[0].setFill(this.tanks[0].getFill() - fuel);
            case SOLID -> this.solid -= fuel;
        }
        this.power -= LAUNCH_POWER;
    }

    /** Original {@code getStruct}. */
    @Nullable
    public static MissileStruct getStruct(ItemStack stack) {
        return ItemCustomMissile.getStruct(stack);
    }

    /** Original {@code sendCommandPosition}; the radar command path of {@code IRadarCommandReceiver}. */
    public boolean sendCommandPosition(int x, int y, int z) {
        if (!this.canLaunch()) return false;
        this.launchTo(x, z);
        return true;
    }

    /** Original {@code sendCommandEntity}. */
    public boolean sendCommandEntity(Entity target) {
        return this.sendCommandPosition(Mth.floor(target.getX()), this.worldPosition.getY(), Mth.floor(target.getZ()));
    }

    /** Original {@code getPowerScaled}. */
    public long getPowerScaled(long scale) {
        return this.power * scale / MAX_POWER;
    }

    /** Original {@code getSolidScaled}. */
    public int getSolidScaled(int scale) {
        return this.solid * scale / MAX_SOLID;
    }

    public void setPadSize(PartSize padSize) {
        this.padSize = padSize;
        this.setChanged();
    }

    public HbmFluidTank fuelTank() { return this.tanks[0]; }
    public HbmFluidTank oxidizerTank() { return this.tanks[1]; }
    public ContainerData data() { return this.data; }

    @Override public Component getDisplayName() { return this.getName(); }

    @Override public Component getName() {
        return this.customName != null && !this.customName.isEmpty()
                ? Component.literal(this.customName) : Component.translatable("container.launchTable");
    }

    @Override @Nullable public Component getCustomName() {
        return this.customName == null || this.customName.isEmpty() ? null : Component.literal(this.customName);
    }

    /** Original {@code setCustomName(String)}. */
    public void setCustomName(String name) {
        this.customName = name;
        this.setChanged();
    }

    public boolean hasCustomName() {
        return this.customName != null && !this.customName.isEmpty();
    }

    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new LaunchTableMenu(id, inventory, this, this.data);
    }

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

    /** Original {@code isItemValidForSlot}: the original rejected everything. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }

    @Override public int[] getSlotsForFace(Direction side) { return ACCESS; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public boolean isLoaded() { return !this.isRemoved() && this.level != null; }
    @Override public boolean canConnect(Direction side) { return side != Direction.UP && side != Direction.DOWN; }

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return this.tanks; }
    @Override public boolean canConnect(HbmFluid type, Direction side) { return side != Direction.UP && side != Direction.DOWN; }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.items.clear();
        ListTag list = tag.getList("items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("slot");
            if (slot >= 0 && slot < SLOT_COUNT) this.items.set(slot, ItemStack.of(entry));
        }
        this.tanks[0].readFromNBT(tag, "fuel");
        this.tanks[1].readFromNBT(tag, "oxidizer");
        this.solid = tag.getInt("solidfuel");
        this.power = tag.getLong("power");
        int pad = tag.getInt("padSize");
        this.padSize = pad >= 0 && pad < PartSize.values().length
                ? PartSize.values()[pad] : DEFAULT_PAD_SIZE;
        this.customName = tag.contains("name") ? tag.getString("name") : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag list = new ListTag();
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (this.items.get(i).isEmpty()) continue;
            CompoundTag entry = new CompoundTag();
            entry.putByte("slot", (byte) i);
            this.items.get(i).save(entry);
            list.add(entry);
        }
        tag.put("items", list);
        this.tanks[0].writeToNBT(tag, "fuel");
        this.tanks[1].writeToNBT(tag, "oxidizer");
        tag.putInt("solidfuel", this.solid);
        tag.putLong("power", this.power);
        tag.putInt("padSize", this.padSize.ordinal());
        if (this.customName != null) tag.putString("name", this.customName);
    }
}
