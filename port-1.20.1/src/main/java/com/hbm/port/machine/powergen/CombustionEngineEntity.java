package com.hbm.port.machine.powergen;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.fluid.trait.FT_Combustible;
import com.hbm.port.api.fluid.trait.FT_Combustible.FuelGrade;
import com.hbm.port.api.fluid.trait.FluidTrait.FluidReleaseType;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.pollution.TileEntityMachinePolluting;
import com.hbm.port.sound.LoopAudio;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineCombustionEngine}.
 *
 * <p>Values are the original ones: a 24,000 mB tank initialised to DIESEL, a 2,500,000 HE buffer
 * ({@code maxPower}), five slots (0 filled container in, 1 emptied container out, 2 piston set,
 * 3 battery, 4 fluid identifier) and the three 50 mB smoke tanks of the original
 * {@code super(5, 50)}. There is no air intake, no RPM and no heat in the original machine: the
 * only inputs are the fuel in the tank, the piston set's grade efficiency and the 0..30 throttle
 * ({@code setting}).</p>
 *
 * <p>Each tick builds {@code fill = tankFill * 10 + tenth}, burns {@code min(fill, setting * 2)}
 * tenths of a millibucket and adds {@code toBurn * combustionEnergy / 10,000 * efficiency} HE. In
 * whole units that is {@code setting * 0.2 mB/t} and {@code setting * 0.2 * energy / 1,000 *
 * efficiency} HE/t, exactly the formula the original GUI prints. DIESEL carries
 * {@code FT_Combustible(HIGH, 500,000)} and the STEEL piston set has efficiency 1.00 for HIGH, so
 * the default combination produces 100 HE/t per throttle step and 3,000 HE/t at full throttle.</p>
 *
 * <p>Pollution keeps the original shape: every fifth world tick, {@code toBurn * 0.5F} units are
 * passed to {@code pollute(type, BURN, amount)} of the {@link TileEntityMachinePolluting} base,
 * which turns the {@code FT_Polluting} map of the fuel into smoke buffer and world grid
 * pollution.</p>
 *
 * <p>Deviations, documented in {@code merge/powergen/NOTES.md}: the battery slot is inert because
 * {@code IBatteryItem} is not ported; the audio loop, the door animation, the OpenComputers and
 * redstone-over-radio hooks and the TESR are omitted; the legacy {@code getBlockMetadata() < 12}
 * migration does not exist in the port.</p>
 */
public class CombustionEngineEntity extends TileEntityMachinePolluting
        implements Container, MenuProvider, IFluidStandardTransceiver, IEnergyProvider, IFluidCopiable{
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 3, worldPosition.getY(), worldPosition.getZ() - 3,
                worldPosition.getX() + 4, worldPosition.getY() + 2, worldPosition.getZ() + 4);
    }

    /** {@code TileEntityMachineCombustionEngine.maxPower}. */
    public static final long MAX_POWER = 2_500_000L;
    /** {@code new FluidTank(Fluids.DIESEL, 24_000)}. */
    public static final int TANK_CAPACITY = 24_000;
    /** {@code super(5, 50)}. */
    public static final int INVENTORY_SIZE = 5;
    /** {@code super(5, 50)}: 50 mB per smoke tank. */
    public static final int SMOKE_BUFFER = 50;
    /** {@code int speed = setting * 2}: tenths of a millibucket per tick at full throttle. */
    public static final int MAX_THROTTLE = 30;
    /** The original {@code setting * 2}, expressed as tenths of a millibucket. */
    public static final int TENTHS_PER_MB = 10;
    /** {@code worldObj.getTotalWorldTime() % 5 == 0}. */
    public static final int POLLUTION_INTERVAL = 5;
    /** {@code pollute(tank.getTankType(), BURN, toBurn * 0.5F)}. */
    public static final float POLLUTION_PER_TENTH = 0.5F;

    public static final int SLOT_FLUID_IN = 0;
    public static final int SLOT_FLUID_OUT = 1;
    public static final int SLOT_PISTON = 2;
    public static final int SLOT_BATTERY = 3;
    public static final int SLOT_FLUID_ID = 4;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_FILL_LOW = 2;
    public static final int DATA_FILL_HIGH = 3;
    public static final int DATA_IS_ON = 4;
    public static final int DATA_SETTING = 5;
    public static final int DATA_TANK_TYPE = 6;
    public static final int DATA_PISTON = 7;
    public static final int DATA_TENTH = 8;
    public static final int DATA_COUNT = 9;

    public final HbmFluidTank tank;
    private final HbmFluidTank[] tanks;

    public long power;
    public boolean isOn;
    public int setting;
    public int tenth;
    public boolean wasOn;

    /** Server loop state for the original {@code block.igeneratorOperate} client loop. */
    public final LoopAudio loopAudio = new LoopAudio();
    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_POWER_LOW -> (int) (power & 0xFFFFL);
                case DATA_POWER_HIGH -> (int) (power >>> 16);
                case DATA_FILL_LOW -> tank.getFill() & 0xFFFF;
                case DATA_FILL_HIGH -> tank.getFill() >>> 16;
                case DATA_IS_ON -> isOn ? 1 : 0;
                case DATA_SETTING -> setting;
                case DATA_TANK_TYPE -> tank.getTankType().getId();
                case DATA_PISTON -> piston() == null ? -1 : piston().ordinal();
                case DATA_TENTH -> tenth;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public CombustionEngineEntity(BlockPos pos, BlockState state) {
        super(PowerGenRegistration.MACHINE_COMBUSTION_ENGINE_ENTITY.get(), pos, state, SMOKE_BUFFER);
        this.tank = new HbmFluidTank(HbmFluids.DIESEL, TANK_CAPACITY);
        this.tanks = new HbmFluidTank[]{this.tank};
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CombustionEngineEntity engine) {
        engine.tick();
    }

    /** {@code TileEntityMachineCombustionEngine.updateEntity}, server side, minus ports/audio/battery. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        boolean changed = FluidContainerSlots.drainInto(this.tank, this.items, SLOT_FLUID_IN, SLOT_FLUID_OUT);
        if (this.applyIdentifierSlot()) this.tenth = 0;

        this.wasOn = false;
        int fill = this.tank.getFill() * TENTHS_PER_MB + this.tenth;
        ItemPistonSet.PistonType piston = this.piston();
        FT_Combustible trait = this.tank.getTankType().getTrait(FT_Combustible.class);

        if (this.isOn && this.setting > 0 && piston != null && fill > 0 && trait != null) {
            double eff = piston.efficiency(trait.getGrade());
            if (eff > 0) {
                int speed = this.setting * 2;
                int toBurn = Math.min(fill, speed);
                this.power += toBurn * (trait.getCombustionEnergy() / 10_000D) * eff;
                fill -= toBurn;

                if (this.level.getGameTime() % POLLUTION_INTERVAL == 0 && toBurn > 0) {
                    this.pollute(this.tank.getTankType(), FluidReleaseType.BURN, toBurn * POLLUTION_PER_TENTH);
                }
                if (toBurn > 0) this.wasOn = true;

                this.tank.setFill(fill / TENTHS_PER_MB);
                this.tenth = fill % TENTHS_PER_MB;
                changed = true;
            }
        }

        // Library.chargeItemsFromTE(slots, 3, power, power), before the maxPower clamp.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeItemsFromTE(this.items, SLOT_BATTERY, this.power, this.power);
        changed |= this.power != powerBeforeBattery;

        if (this.power > MAX_POWER) this.power = MAX_POWER;
        if (this.wasOn) changed = true;
        if (changed) this.setChanged();
        this.loopAudio.tick(this.level, this.worldPosition, this.wasOn, LoopAudio.COMBUSTION);
    }

    /** {@code tank.setType(4, slots)}: the identifier changes the type and voids the tank. */
    private boolean applyIdentifierSlot() {
        ItemStack stack = this.items.get(SLOT_FLUID_ID);
        if (!(stack.getItem() instanceof ItemFluidIdentifier)) return false;
        HbmFluid type = ItemFluidIdentifier.getPrimary(stack);
        if (this.tank.getTankType() == type) return false;
        this.tank.setTankType(type);
        return true;
    }

    /** {@code EnumUtil.grabEnumSafely(EnumPistonType.class, slots[2].getItemDamage())}. */
    @Nullable
    public ItemPistonSet.PistonType piston() {
        ItemStack stack = this.items.get(SLOT_PISTON);
        return stack.getItem() instanceof ItemPistonSet set ? set.type() : null;
    }

    /**
     * The original GUI tooltip formula:
     * {@code setting * 0.2 * combustionEnergy / 1,000 * efficiency} HE/t of the current fuel and
     * piston, or 0 when one of them is missing.
     */
    public double getHEPerTick() {
        ItemPistonSet.PistonType piston = this.piston();
        FT_Combustible trait = this.tank.getTankType().getTrait(FT_Combustible.class);
        if (piston == null || trait == null) return 0.0D;
        return this.setting * 0.2D * trait.getCombustionEnergy() / 1_000D * piston.efficiency(trait.getGrade());
    }

    /** {@code receiveControl}: id 0 flips {@code turnOn}, ids 1..31 set the throttle to id - 1. */
    public boolean handleButton(int id) {
        if (id == CombustionEngineMenu.BUTTON_TOGGLE) {
            this.isOn = !this.isOn;
            this.setChanged();
            return true;
        }
        if (id >= CombustionEngineMenu.BUTTON_THROTTLE_BASE
                && id <= CombustionEngineMenu.BUTTON_THROTTLE_BASE + MAX_THROTTLE) {
            this.setting = id - CombustionEngineMenu.BUTTON_THROTTLE_BASE;
            this.setChanged();
            return true;
        }
        return false;
    }

    public Direction getFacing() {
        return this.getBlockState().getValue(CombustionEngineBlock.FACING);
    }

    /** {@code TileEntityMachineCombustionEngine.getPorts()}, core-relative. */
    public List<CombustionEngineLayout.Port> getPorts() {
        return CombustionEngineLayout.ports(this.worldPosition, this.getFacing());
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() {
        return Component.translatable("container.hbm.combustionEngine");
    }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CombustionEngineMenu(id, inventory, this, this.data);
    }

    public ContainerData data() { return this.data; }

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

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return this.getSmokeTanks(); }

    /// COPY TOOL ///

    /** Original {@code getSettings}: fuel id, running flag and throttle. */
    @Override public CompoundTag getSettings(net.minecraft.world.level.Level level, BlockPos pos) {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("fluidID", new int[]{this.tank.getTankType().getId()});
        tag.putBoolean("isOn", this.isOn);
        tag.putInt("burnRate", this.setting);
        return tag;
    }

    /** Original {@code pasteSettings}; the index guard only stops hand-crafted tags crashing. */
    @Override public void pasteSettings(CompoundTag nbt, int index, net.minecraft.world.level.Level level,
            @Nullable Player player, BlockPos pos) {
        int[] ids = nbt.getIntArray("fluidID");
        if (index < 0 || index >= ids.length) return;
        this.tank.setTankType(HbmFluids.fromId(ids[index]));
        if (nbt.contains("isOn")) this.isOn = nbt.getBoolean("isOn");
        if (nbt.contains("burnRate")) this.setting = nbt.getInt("burnRate");
    }

    /** {@code canConnect(dir)} / {@code canConnect(type, dir)}: every side except the bottom. */
    @Override public boolean canConnect(Direction side) { return side != null && side != Direction.DOWN; }

    @Override public boolean canConnect(HbmFluid type, Direction side) { return side != null && side != Direction.DOWN; }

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

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.setting = tag.getInt("setting");
        this.power = tag.getLong("power");
        this.isOn = tag.getBoolean("isOn");
        this.tank.readFromNBT(tag, "tank");
        this.tenth = tag.getInt("tenth");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putInt("setting", this.setting);
        tag.putLong("power", this.power);
        tag.putBoolean("isOn", this.isOn);
        this.tank.writeToNBT(tag, "tank");
        tag.putInt("tenth", this.tenth);
    }
}
