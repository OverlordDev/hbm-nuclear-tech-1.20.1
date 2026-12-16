package com.hbm.port.machine.electrolyser;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.machine.foundry.FoundryUtil;
import com.hbm.port.machine.foundry.MoltenMaterial;
import com.hbm.port.machine.foundry.MoltenMaterials;
import com.hbm.port.machine.foundry.MoltenShapes;
import com.hbm.port.machine.foundry.MoltenStack;
import java.util.ArrayList;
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
 * Port of {@code com.hbm.tileentity.machine.TileEntityElectrolyser}, restricted to the fluid half
 * that the port can actually feed: four 16,000 mB tanks (WATER, HYDROGEN, OXYGEN, NITRIC_ACID),
 * the 20,000,000 HE buffer and the 10,000 HE per-tick operation cost.
 *
 * <p>The process values are the original ones: 2,000 mB of water become 200 mB of hydrogen and
 * 200 mB of oxygen over ten ticks, so one water operation costs 100,000 HE. Speed, power and
 * overdrive upgrades keep {@code usage = 10,000 - 10,000 * power / 4 + 10,000 * speed},
 * {@code duration = ceil(base * max(1 - 0.25 * speed, 0.2))} and
 * {@code cycles = min(1 + overdrive * 2, 7)}. {@code canProcessFluid} retypes the two output
 * tanks even when a later check fails, exactly like the original.</p>
 *
 * <p>The metal branch (bedrock2 slice) is live: slot 14 takes any {@code hbm:electrolyser_metal}
 * input (the 18 crystal and 18 bedrock-ore entries), each operation costs 10,000 HE and 100 mB of
 * nitric acid, the two molten outputs accumulate in the left/right material buffers
 * ({@code maxMaterial = BLOCK.q(16)}) and pour into foundry acceptors 5.875 blocks to either side
 * at {@code NUGGET.q(3) * max(cycles * speed, 1)} quanta per tick, exactly like
 * {@code TileEntityElectrolyser}. Item by-products land in slots 15..20.</p>
 *
 * <p>Not ported, all documented in {@code merge/electrolyser/NOTES.md} and
 * {@code merge/bedrock2/NOTES.md}: battery charging ({@code Library.chargeTEFromItems}) because
 * the port has no {@code IBatteryItem} API, {@code TilePort}/{@code ModulePortMan*} (replaced by
 * the eleven passive port proxies), the foundry pour particles, {@code IMetalCopiable} (the
 * {@code IFluidCopiable} half exists), the upgrade info provider GUI text and the second (metal)
 * GUI screen; the metal buffers are synced through {@code ContainerData} instead.</p>
 */
public class ElectrolyserEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IEnergyReceiver, IFluidCopiable, IUpgradeInfoProvider {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 5, worldPosition.getY(), worldPosition.getZ() - 5,
                worldPosition.getX() + 6, worldPosition.getY() + 4, worldPosition.getZ() + 6);
    }

    /** {@code maxPower}. */
    public static final long MAX_POWER = 20_000_000L;
    /** {@code usageOreBase} and {@code usageFluidBase}. */
    public static final int USAGE_ORE_BASE = 10_000;
    public static final int USAGE_FLUID_BASE = 10_000;
    /** {@code new FluidTank(Fluids.WATER, 16000)} and the three other tanks. */
    public static final int TANK_CAPACITY = 16_000;
    /** {@code super(21)}. */
    public static final int INVENTORY_SIZE = 21;
    /** {@code tanks[3].getFill() < 100} in {@code canProcessMetal}. */
    public static final int NITRIC_ACID_PER_OPERATION = 100;
    /** The metal branch is functional (bedrock2 slice); see the class comment. */
    public static final boolean METAL_BRANCH_PORTED = true;
    /** {@code maxMaterial = MaterialShapes.BLOCK.q(16)}. */
    public static final int MAX_MATERIAL = MoltenShapes.BLOCK.q(16);

    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_UPGRADE_SPEED = 1;
    public static final int SLOT_UPGRADE_POWER = 2;
    public static final int SLOT_FLUID_ID_IN = 3;
    public static final int SLOT_FLUID_ID_OUT = 4;
    public static final int SLOT_WATER_IN = 5;
    public static final int SLOT_WATER_OUT = 6;
    public static final int SLOT_HYDROGEN_IN = 7;
    public static final int SLOT_HYDROGEN_OUT = 8;
    public static final int SLOT_OXYGEN_IN = 9;
    public static final int SLOT_OXYGEN_OUT = 10;
    public static final int SLOT_BYPRODUCT_1 = 11;
    public static final int SLOT_BYPRODUCT_2 = 12;
    public static final int SLOT_BYPRODUCT_3 = 13;
    public static final int SLOT_METAL_INPUT = 14;
    public static final int SLOT_METAL_OUTPUT_1 = 15;
    public static final int SLOT_METAL_OUTPUT_6 = 20;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_TANK_FILL = 2;
    public static final int DATA_TANK_TYPE = 6;
    public static final int DATA_PROGRESS_FLUID = 10;
    public static final int DATA_DURATION_FLUID = 11;
    public static final int DATA_USAGE_LOW = 12;
    public static final int DATA_USAGE_HIGH = 13;
    public static final int DATA_POWER_OK = 14;
    /** Metal buffer sync (bedrock2): left/right material ids and amounts. */
    public static final int DATA_LEFT_ID = 15;
    public static final int DATA_LEFT_AMOUNT = 16;
    public static final int DATA_RIGHT_ID = 17;
    public static final int DATA_RIGHT_AMOUNT = 18;
    public static final int DATA_COUNT = 19;

    /** {@code tanks}: index 0 WATER, 1 HYDROGEN, 2 OXYGEN, 3 NITRIC_ACID. */
    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.WATER, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.HYDROGEN, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.OXYGEN, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.NITRIC_ACID, TANK_CAPACITY)
    };

    public long power;
    /** {@code leftStack} / {@code rightStack}: the two molten material buffers. */
    @Nullable public MoltenStack leftStack;
    @Nullable public MoltenStack rightStack;
    public int usageOre;
    public int usageFluid;
    public int progressFluid;
    public int processFluidTime = 100;
    public int progressOre;
    public int processOreTime = 600;
    public int lastSelectedGUI;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            if (index == DATA_POWER_LOW) return ShortSync.low((int) power);
            if (index == DATA_POWER_HIGH) return ShortSync.high((int) power);
            if (index >= DATA_TANK_FILL && index < DATA_TANK_FILL + tanks.length) return tanks[index - DATA_TANK_FILL].getFill();
            if (index >= DATA_TANK_TYPE && index < DATA_TANK_TYPE + tanks.length) return tanks[index - DATA_TANK_TYPE].getTankType().getId();
            if (index == DATA_PROGRESS_FLUID) return progressFluid;
            if (index == DATA_DURATION_FLUID) return getDurationFluid();
            if (index == DATA_USAGE_LOW) return ShortSync.low(usageFluid);
            if (index == DATA_USAGE_HIGH) return ShortSync.high(usageFluid);
            if (index == DATA_POWER_OK) return power >= usageFluid ? 1 : 0;
            if (index == DATA_LEFT_ID) return leftStack == null ? 0 : leftStack.material.id();
            if (index == DATA_LEFT_AMOUNT) return leftStack == null ? 0 : leftStack.amount;
            if (index == DATA_RIGHT_ID) return rightStack == null ? 0 : rightStack.material.id();
            if (index == DATA_RIGHT_AMOUNT) return rightStack == null ? 0 : rightStack.amount;
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public ElectrolyserEntity(BlockPos pos, BlockState state) {
        super(ElectrolyserRegistration.MACHINE_ELECTROLYSER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ElectrolyserEntity electrolyser) {
        electrolyser.tick();
    }

    /** {@code TileEntityElectrolyser.updateEntity}, server side, minus battery/ports/packets. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        // Library.chargeTEFromItems(slots, 0, power, maxPower).
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());
        boolean changed = this.power != powerBeforeBattery;
        changed |= this.applyIdentifierSlot();
        changed |= FluidContainerSlots.drainInto(this.tanks[0], this.items, SLOT_WATER_IN, SLOT_WATER_OUT);
        changed |= FluidContainerSlots.fillFrom(this.tanks[1], this.items, SLOT_HYDROGEN_IN, SLOT_HYDROGEN_OUT);
        changed |= FluidContainerSlots.fillFrom(this.tanks[2], this.items, SLOT_OXYGEN_IN, SLOT_OXYGEN_OUT);

        int speedLevel = this.upgradeLevel(UpgradeType.SPEED);
        int powerLevel = this.upgradeLevel(UpgradeType.POWER);
        int overdriveLevel = this.upgradeLevel(UpgradeType.OVERDRIVE);

        this.usageOre = USAGE_ORE_BASE - USAGE_ORE_BASE * powerLevel / 4 + USAGE_ORE_BASE * speedLevel;
        this.usageFluid = USAGE_FLUID_BASE - USAGE_FLUID_BASE * powerLevel / 4 + USAGE_FLUID_BASE * speedLevel;

        for (int i = 0; i < getCycleCount(overdriveLevel); i++) {
            if (this.canProcessFluid()) {
                this.progressFluid++;
                this.power -= this.usageFluid;
                if (this.progressFluid >= this.getDurationFluid(speedLevel, powerLevel)) {
                    this.processFluids();
                    this.progressFluid = 0;
                }
                changed = true;
            }
            if (this.canProcessMetal()) {
                this.progressOre++;
                this.power -= this.usageOre;
                if (this.progressOre >= this.getDurationMetal(speedLevel, powerLevel)) {
                    this.processMetal();
                    this.progressOre = 0;
                }
                changed = true;
            }
        }

        changed |= this.pourBuffers(speedLevel, overdriveLevel);

        if (changed) this.setChanged();
    }

    /**
     * The two {@code CrucibleUtil.pourFullStack} calls of {@code updateEntity}: the left buffer
     * pours opposite the facing, the right buffer along it, both 5.875 blocks out at core Y + 2
     * with {@code NUGGET.q(3) * max(cycles * speed, 1)} quanta. The original foundry particle
     * packet is not ported.
     */
    private boolean pourBuffers(int speedLevel, int overdriveLevel) {
        boolean changed = false;
        int quanta = MoltenShapes.NUGGET.q(3) * Math.max(getCycleCount(overdriveLevel) * speedLevel, 1);
        Direction facing = ElectrolyserLayout.facingOf(this.level, this.worldPosition);
        if (this.leftStack != null) {
            Direction dir = facing.getOpposite();
            List<MoltenStack> toCast = new ArrayList<>();
            toCast.add(this.leftStack);
            MoltenStack poured = FoundryUtil.pourFullStack(this.level,
                    this.worldPosition.getX() + 0.5D + dir.getStepX() * 5.875D,
                    this.worldPosition.getY() + 2D,
                    this.worldPosition.getZ() + 0.5D + dir.getStepZ() * 5.875D, 6, true, toCast, quanta);
            if (poured != null) {
                changed = true;
                if (this.leftStack.amount <= 0) this.leftStack = null;
            }
        }
        if (this.rightStack != null) {
            List<MoltenStack> toCast = new ArrayList<>();
            toCast.add(this.rightStack);
            MoltenStack poured = FoundryUtil.pourFullStack(this.level,
                    this.worldPosition.getX() + 0.5D + facing.getStepX() * 5.875D,
                    this.worldPosition.getY() + 2D,
                    this.worldPosition.getZ() + 0.5D + facing.getStepZ() * 5.875D, 6, true, toCast, quanta);
            if (poured != null) {
                changed = true;
                if (this.rightStack.amount <= 0) this.rightStack = null;
            }
        }
        return changed;
    }

    /** {@code tanks[0].setType(3, 4, slots)}: a fluid identifier in slot 3 retypes the input tank. */
    private boolean applyIdentifierSlot() {
        ItemStack identifier = this.items.get(SLOT_FLUID_ID_IN);
        if (identifier.isEmpty() || !(identifier.getItem() instanceof ItemFluidIdentifier)) return false;
        if (!this.items.get(SLOT_FLUID_ID_OUT).isEmpty()) return false;
        HbmFluid type = ItemFluidIdentifier.getPrimary(identifier);
        if (this.tanks[0].getTankType() == type) return false;
        this.tanks[0].setTankType(type);
        this.items.set(SLOT_FLUID_ID_OUT, identifier.copy());
        this.items.set(SLOT_FLUID_ID_IN, ItemStack.EMPTY);
        return true;
    }

    /** {@code canProcessFluid}, including the original output-tank retyping side effect. */
    public boolean canProcessFluid() {
        if (this.power < this.usageFluid) return false;

        ElectrolyserFluidRecipe recipe = ElectrolyserFluidRecipe.find(this.level, this.tanks[0].getTankType());
        if (recipe == null) return false;

        this.tanks[1].setTankType(recipe.output1().fluid());
        this.tanks[2].setTankType(recipe.output2().fluid());
        if (recipe.inputAmount() > this.tanks[0].getFill()) return false;
        if (recipe.output1().amount() + this.tanks[1].getFill() > this.tanks[1].getMaxFill()) return false;
        if (recipe.output2().amount() + this.tanks[2].getFill() > this.tanks[2].getMaxFill()) return false;

        for (int i = 0; i < recipe.byproducts().size(); i++) {
            ItemStack slot = this.items.get(SLOT_BYPRODUCT_1 + i);
            ItemStack byproduct = recipe.byproducts().get(i);
            if (slot.isEmpty()) continue;
            if (!ItemStack.isSameItem(slot, byproduct)) return false;
            if (slot.getCount() + byproduct.getCount() > slot.getMaxStackSize()) return false;
        }
        return true;
    }

    /** {@code processFluids}: consume the input, add both outputs and the item by-products. */
    public void processFluids() {
        ElectrolyserFluidRecipe recipe = ElectrolyserFluidRecipe.find(this.level, this.tanks[0].getTankType());
        if (recipe == null) return;

        this.tanks[0].setFill(this.tanks[0].getFill() - recipe.inputAmount());
        this.tanks[1].setTankType(recipe.output1().fluid());
        this.tanks[2].setTankType(recipe.output2().fluid());
        this.tanks[1].setFill(this.tanks[1].getFill() + recipe.output1().amount());
        this.tanks[2].setFill(this.tanks[2].getFill() + recipe.output2().amount());

        for (int i = 0; i < recipe.byproducts().size(); i++) {
            ItemStack slot = this.items.get(SLOT_BYPRODUCT_1 + i);
            ItemStack byproduct = recipe.byproducts().get(i);
            if (slot.isEmpty()) this.items.set(SLOT_BYPRODUCT_1 + i, byproduct.copy());
            else slot.grow(byproduct.getCount());
        }
    }

    /**
     * {@code canProcessMetal}: a recipe input in slot 14, 10,000 HE, 100 mB of nitric acid, room
     * in both material buffers (same material, at most {@code MAX_MATERIAL}) and room for every
     * item by-product in slots 15....
     */
    public boolean canProcessMetal() {
        if (this.items.get(SLOT_METAL_INPUT).isEmpty()) return false;
        if (this.power < this.usageOre) return false;
        if (this.tanks[3].getFill() < NITRIC_ACID_PER_OPERATION) return false;
        ElectrolyserMetalRecipe recipe = ElectrolyserMetalRecipe.find(this.level, this.items.get(SLOT_METAL_INPUT));
        if (recipe == null) return false;
        MoltenMaterial output1 = materialOf(recipe.output1());
        MoltenMaterial output2 = materialOf(recipe.output2());
        if (recipe.output1() != null && output1 == null) return false;
        if (recipe.output2() != null && output2 == null) return false;
        if (this.leftStack != null && output1 != null) {
            if (output1 != this.leftStack.material) return false;
            if (recipe.output1().amount() + this.leftStack.amount > MAX_MATERIAL) return false;
        }
        if (this.rightStack != null && output2 != null) {
            if (output2 != this.rightStack.material) return false;
            if (recipe.output2().amount() + this.rightStack.amount > MAX_MATERIAL) return false;
        }
        for (int i = 0; i < recipe.byproducts().size(); i++) {
            ItemStack slot = this.items.get(SLOT_METAL_OUTPUT_1 + i);
            ItemStack byproduct = recipe.byproducts().get(i);
            if (slot.isEmpty()) continue;
            if (!ItemStack.isSameItem(slot, byproduct)) return false;
            if (slot.getCount() + byproduct.getCount() > slot.getMaxStackSize()) return false;
        }
        return true;
    }

    /** {@code processMetal}: buffers gain both outputs, by-products fill slots 15..., acid and input are spent. */
    public void processMetal() {
        ElectrolyserMetalRecipe recipe = ElectrolyserMetalRecipe.find(this.level, this.items.get(SLOT_METAL_INPUT));
        if (recipe == null) return;
        MoltenMaterial output1 = materialOf(recipe.output1());
        MoltenMaterial output2 = materialOf(recipe.output2());
        if (output1 != null) {
            if (this.leftStack == null) this.leftStack = new MoltenStack(output1, recipe.output1().amount());
            else this.leftStack.amount += recipe.output1().amount();
        }
        if (output2 != null) {
            if (this.rightStack == null) this.rightStack = new MoltenStack(output2, recipe.output2().amount());
            else this.rightStack.amount += recipe.output2().amount();
        }
        for (int i = 0; i < recipe.byproducts().size(); i++) {
            ItemStack slot = this.items.get(SLOT_METAL_OUTPUT_1 + i);
            ItemStack byproduct = recipe.byproducts().get(i);
            if (slot.isEmpty()) this.items.set(SLOT_METAL_OUTPUT_1 + i, byproduct.copy());
            else slot.grow(byproduct.getCount());
        }
        this.tanks[3].setFill(this.tanks[3].getFill() - NITRIC_ACID_PER_OPERATION);
        ItemStack input = this.items.get(SLOT_METAL_INPUT);
        input.shrink(1);
        if (input.isEmpty()) this.items.set(SLOT_METAL_INPUT, ItemStack.EMPTY);
    }

    private static MoltenMaterial materialOf(ElectrolyserMetalRecipe.MaterialOutput output) {
        return output == null ? null : MoltenMaterials.byName(output.material());
    }

    public int getDurationMetal() {
        return this.getDurationMetal(this.upgradeLevel(UpgradeType.SPEED), this.upgradeLevel(UpgradeType.POWER));
    }

    private int getDurationMetal(int speedLevel, int powerLevel) {
        ElectrolyserMetalRecipe result = ElectrolyserMetalRecipe.find(this.level, this.items.get(SLOT_METAL_INPUT));
        int base = result != null ? result.duration() : 600;
        return duration(base, speedLevel, powerLevel);
    }

    public int getDurationFluid() {
        return this.getDurationFluid(this.upgradeLevel(UpgradeType.SPEED), this.upgradeLevel(UpgradeType.POWER));
    }

    private int getDurationFluid(int speedLevel, int powerLevel) {
        ElectrolyserFluidRecipe result = ElectrolyserFluidRecipe.find(this.level, this.tanks[0].getTankType());
        int base = result != null ? result.duration() : 100;
        return duration(base, speedLevel, powerLevel);
    }

    /** {@code duration = ceil(base * max(1 - 0.25 * speed, 0.2))}, with {@code speed - min(power, 1)}. */
    private static int duration(int base, int speedLevel, int powerLevel) {
        int speed = speedLevel - Math.min(powerLevel, 1);
        return (int) Math.ceil(base * Math.max(1F - 0.25F * speed, 0.2F));
    }

    public int getCycleCount() {
        return getCycleCount(this.upgradeLevel(UpgradeType.OVERDRIVE));
    }

    private static int getCycleCount(int overdriveLevel) {
        return Math.min(1 + overdriveLevel * 2, 7);
    }

    private int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE_SPEED, SLOT_UPGRADE_POWER);
        return this.upgradeManager.getLevel(type);
    }

    public ContainerData data() { return this.data; }

    /// PORTS ///

    /** {@code getPorts()}: the sixteen {@code TileEntityElectrolyser} definitions. */
    public List<ElectrolyserLayout.Port> getPorts() {
        return ElectrolyserLayout.ports(this.worldPosition, ElectrolyserLayout.facingOf(this.level, this.worldPosition));
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machineElectrolyser"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ElectrolyserMenu(id, inventory, this, this.data);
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

    /** {@code slot_access}: pipes are limited to the by-product and metal-output slots 11..20. */
    @Override public int[] getSlotsForFace(Direction side) {
        return new int[]{SLOT_BYPRODUCT_1, SLOT_BYPRODUCT_2, SLOT_BYPRODUCT_3, SLOT_METAL_INPUT,
                SLOT_METAL_OUTPUT_1, SLOT_METAL_OUTPUT_1 + 1, SLOT_METAL_OUTPUT_1 + 2,
                SLOT_METAL_OUTPUT_1 + 3, SLOT_METAL_OUTPUT_1 + 4, SLOT_METAL_OUTPUT_6};
    }

    /** {@code isItemValidForSlot}: only slot 14, and only with a metal recipe. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot != SLOT_METAL_INPUT) return false;
        return ElectrolyserMetalRecipe.find(this.level, stack) != null;
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return this.canPlaceItem(slot, stack);
    }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot != SLOT_METAL_INPUT;
    }

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[1], this.tanks[2]}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0], this.tanks[3]}; }

    /** Original {@code getTankToPaste}: the water input tank, not the first receiving tank. */
    @Override public HbmFluidTank getTankToPaste() { return this.tanks[0]; }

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
        this.power = tag.getLong("power");
        this.progressFluid = tag.getInt("progressFluid");
        this.progressOre = tag.getInt("progressOre");
        this.processFluidTime = tag.getInt("processFluidTime");
        this.processOreTime = tag.getInt("processOreTime");
        this.leftStack = readBuffer(tag, "leftType", "leftAmount");
        this.rightStack = readBuffer(tag, "rightType", "rightAmount");
        for (int i = 0; i < this.tanks.length; i++) this.tanks[i].readFromNBT(tag, "t" + i);
        this.lastSelectedGUI = tag.getInt("lastSelectedGUI");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("power", this.power);
        tag.putInt("progressFluid", this.progressFluid);
        tag.putInt("progressOre", this.progressOre);
        tag.putInt("processFluidTime", this.getDurationFluid());
        tag.putInt("processOreTime", this.getDurationMetal());
        writeBuffer(tag, "leftType", "leftAmount", this.leftStack);
        writeBuffer(tag, "rightType", "rightAmount", this.rightStack);
        for (int i = 0; i < this.tanks.length; i++) this.tanks[i].writeToNBT(tag, "t" + i);
        tag.putInt("lastSelectedGUI", this.lastSelectedGUI);
    }
    private static MoltenStack readBuffer(CompoundTag tag, String typeKey, String amountKey) {
        if (!tag.contains(typeKey)) return null;
        MoltenMaterial material = MoltenMaterials.byId(tag.getInt(typeKey));
        return material == null ? null : new MoltenStack(material, tag.getInt(amountKey));
    }

    private static void writeBuffer(CompoundTag tag, String typeKey, String amountKey, @Nullable MoltenStack stack) {
        if (stack == null) return;
        tag.putInt(typeKey, stack.material.id());
        tag.putInt(amountKey, stack.amount);
    }

    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.POWER || type == UpgradeType.OVERDRIVE;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_electrolyser"));
        if (type == UpgradeType.SPEED) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "-" + (level * 25) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "+" + (level * 100) + "%"));
        }
        if (type == UpgradeType.POWER) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "-" + (level * 25) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "+" + (25) + "%"));
        }
        if (type == UpgradeType.OVERDRIVE) {
            info.add(IUpgradeInfoProvider.blinkYes());
        }
    }

    @Override public HashMap<UpgradeType, Integer> getValidUpgrades() {
        HashMap<UpgradeType, Integer> upgrades = new HashMap<>();
        upgrades.put(UpgradeType.SPEED, 3);
        upgrades.put(UpgradeType.POWER, 3);
        upgrades.put(UpgradeType.OVERDRIVE, 3);
        return upgrades;
    }

}
