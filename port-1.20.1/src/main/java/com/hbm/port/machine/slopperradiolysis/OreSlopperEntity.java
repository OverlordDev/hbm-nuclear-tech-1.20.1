package com.hbm.port.machine.slopperradiolysis;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.item.battery.ItemBatteryCreative;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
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

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineOreSlopper}.
 *
 * <p>Every value is the original one: a 100,000 HE buffer, a 16,000 mB water tank and a 16,000 mB
 * slop tank, 1,000 mB of water converted into 1,000 mB of slop per operation, 200 HE base
 * consumption, the speed/effect upgrade formulas, the {@code 600 - speed * 150} tick operation and
 * the per-type bedrock ore accounting. {@code canSlop} checks the fluid conversion, both tank fills,
 * the power and the input item in the original order. Ore output keeps the original
 * {@code ItemBedrockOreNew.make(BedrockOreGrade.BASE, type)} stack per unit, first merging into
 * slots 3..8 and then filling empty ones.</p>
 *
 * <p>Omitted, all documented in {@code merge/slopperradiolysis/NOTES.md}: the {@code TilePort}
 * bookkeeping (replaced by the eight part proxies), {@code networkPackNT} (replaced by
 * {@link ContainerData}), the client animation state machine and TESR, the giblet particles and the
 * {@code ModDamageSource.turbofan} damage type. Entities in front of the machine are still killed
 * with the original 1000 damage through the vanilla {@code genericKill} source, the same
 * substitution the turbofan port uses. The accumulated {@code ores} fractions are not saved, exactly
 * like the original, whose {@code readFromNBT} only stores power, progress and both tanks.</p>
 */
public class OreSlopperEntity extends BlockEntity implements WorldlyContainer, MenuProvider,
        IFluidStandardTransceiver, IEnergyReceiver, IFluidCopiable, IPortManaged, IUpgradeInfoProvider {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 3, worldPosition.getY(), worldPosition.getZ() - 3,
                worldPosition.getX() + 4, worldPosition.getY() + 7, worldPosition.getZ() + 4);
    }

    /** {@code maxPower = 100_000}. */
    public static final long MAX_POWER = 100_000L;
    /** {@code waterUsedBase = 1_000}. */
    public static final int WATER_USED = 1_000;
    /** {@code consumptionBase = 200}. */
    public static final long CONSUMPTION_BASE = 200L;
    /** {@code new FluidTank(Fluids.WATER, 16_000)} and the slop tank. */
    public static final int TANK_CAPACITY = 16_000;
    /** {@code super(11)}. */
    public static final int INVENTORY_SIZE = 11;
    /** {@code progress += 1F / (600 - speed * 150)}. */
    public static final int PROCESS_TIME = 600;
    /** {@code getValidUpgrades()}: SPEED 3, EFFECT 3. */
    public static final int MAX_SPEED_LEVEL = 3;
    public static final int MAX_EFFECT_LEVEL = 3;
    /** The original damage of the shredder blades. */
    public static final float BLADE_DAMAGE = 1_000.0F;

    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_FLUID_ID = 1;
    public static final int SLOT_INPUT = 2;
    public static final int SLOT_OUTPUT_FIRST = 3;
    public static final int SLOT_OUTPUT_LAST = 8;
    public static final int SLOT_UPGRADE_A = 9;
    public static final int SLOT_UPGRADE_B = 10;

    /** {@code slot_access = {2, 3, 4, 5, 6, 7, 8}}. */
    private static final int[] SLOTS_ACCESS = {2, 3, 4, 5, 6, 7, 8};

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_CONSUMPTION_LOW = 2;
    public static final int DATA_CONSUMPTION_HIGH = 3;
    public static final int DATA_PROGRESS = 4;
    public static final int DATA_PROCESSING = 5;
    public static final int DATA_TANK_FILL = 6;
    public static final int DATA_TANK_TYPE = 8;
    public static final int DATA_COUNT = 10;

    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.WATER, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.SLOP, TANK_CAPACITY)
    };
    /** {@code new double[BedrockOreType.values().length]}, deliberately not saved like the original. */
    public final double[] ores = new double[BedrockOreType.values().length];

    public long power;
    public long consumption = CONSUMPTION_BASE;
    public float progress;
    public boolean processing;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            int stored = (int) Math.max(0L, Math.min(power, MAX_POWER));
            int draw = (int) Math.max(0L, Math.min(consumption, Integer.MAX_VALUE));
            return switch (index) {
                case DATA_POWER_LOW -> ShortSync.low(stored);
                case DATA_POWER_HIGH -> ShortSync.high(stored);
                case DATA_CONSUMPTION_LOW -> ShortSync.low(draw);
                case DATA_CONSUMPTION_HIGH -> ShortSync.high(draw);
                case DATA_PROGRESS -> Math.round(progress * 1_000F);
                case DATA_PROCESSING -> processing ? 1 : 0;
                case DATA_TANK_FILL -> tanks[0].getFill();
                case DATA_TANK_FILL + 1 -> tanks[1].getFill();
                case DATA_TANK_TYPE -> tanks[0].getTankType().getId();
                case DATA_TANK_TYPE + 1 -> tanks[1].getTankType().getId();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public OreSlopperEntity(BlockPos pos, BlockState state) {
        super(SlopperRadiolysisRegistration.ORE_SLOPPER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, OreSlopperEntity slopper) {
        slopper.tick();
    }

    /** {@code setupAllPorts}/{@code updatePortPIFIFO} group (eight facing-based defs). */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] portDefs;

    /** The layout's eight connections grouped into {@code TilePort} definitions. */
    public PortDef[] getTilePorts() {
        if (this.portDefs == null) {
            java.util.Map<BlockPos, java.util.List<Direction>> byCell = new java.util.LinkedHashMap<>();
            for (OreSlopperLayout.Port port : getPorts()) {
                byCell.computeIfAbsent(port.pos(), pos -> new java.util.ArrayList<>()).add(port.side());
            }
            this.portDefs = new PortDef[byCell.size()];
            int i = 0;
            for (java.util.Map.Entry<BlockPos, java.util.List<Direction>> entry : byCell.entrySet()) {
                this.portDefs[i++] = PortDef.make(entry.getKey(), entry.getValue().toArray(new Direction[0]));
            }
        }
        return this.portDefs;
    }

    /** {@code TileEntityMachineOreSlopper.updateEntity}, server side, minus packets. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            this.ports.setupAllPorts(getTilePorts());
            this.ports.updatePortPIFIFO(serverLevel);
        }
        boolean changed = false;

        long oldPower = this.power;
        float oldProgress = this.progress;
        boolean oldProcessing = this.processing;

        this.power = this.chargeFromItems(this.power);
        this.applyFluidIdentifier();
        HbmFluid conversion = getFluidOutput(this.tanks[0].getTankType());
        if (conversion != null && this.tanks[1].getTankType() != conversion) {
            this.tanks[1].setTankType(conversion);
            changed = true;
        }

        int speed = Math.min(this.upgradeLevel(UpgradeType.SPEED), MAX_SPEED_LEVEL);
        int efficiency = Math.min(this.upgradeLevel(UpgradeType.EFFECT), MAX_EFFECT_LEVEL);
        this.consumption = CONSUMPTION_BASE + (CONSUMPTION_BASE * speed) / 2L + CONSUMPTION_BASE * efficiency;

        this.processing = false;
        if (this.canSlop()) {
            this.power -= this.consumption;
            this.progress += 1F / (PROCESS_TIME - speed * 150);
            this.processing = true;
            boolean dirty = false;

            while (this.progress >= 1F && this.canSlop()) {
                this.progress -= 1F;
                for (BedrockOreType type : BedrockOreType.values()) {
                    this.ores[type.ordinal()] += BedrockOreBaseItem.getOreAmount(this.items.get(SLOT_INPUT), type)
                            * (1D + efficiency * 0.1D);
                }
                this.shrink(SLOT_INPUT, 1);
                this.tanks[0].setFill(this.tanks[0].getFill() - WATER_USED);
                this.tanks[1].setFill(this.tanks[1].getFill() + WATER_USED);
                dirty = true;
            }
            changed |= dirty;
        } else {
            this.progress = 0F;
        }

        changed |= this.distributeOres();
        changed |= oldPower != this.power || oldProgress != this.progress || oldProcessing != this.processing;
        if (changed) this.setChanged();
        if (this.processing) this.damageEntities();
    }

    /** {@code Library.chargeTEFromItems(slots, 0, power, maxPower)}. */
    private long chargeFromItems(long power) {
        ItemStack stack = this.items.get(SLOT_BATTERY);
        if (stack.getItem() instanceof ItemBatteryCreative) return MAX_POWER;
        if (!(stack.getItem() instanceof IBatteryItem battery)) return power;
        long batCharge = battery.getCharge(stack);
        long batRate = battery.getDischargeRate(stack);
        long toDischarge = Math.min(Math.min(MAX_POWER - power, batRate), batCharge);
        if (toDischarge <= 0L) return power;
        battery.dischargeBattery(stack, toDischarge);
        return power + toDischarge;
    }

    /** {@code tanks[0].setType(1, slots)}: the identifier retypes the water tank. */
    private void applyFluidIdentifier() {
        ItemStack identifier = this.items.get(SLOT_FLUID_ID);
        if (!(identifier.getItem() instanceof ItemFluidIdentifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(identifier);
        if (type != this.tanks[0].getTankType()) this.tanks[0].setTankType(type);
    }

    /** {@code getFluidOutput}: only water converts, into slop. */
    @Nullable public HbmFluid getFluidOutput(@Nullable HbmFluid input) {
        if (input == HbmFluids.WATER) return HbmFluids.SLOP;
        return null;
    }

    /** {@code canSlop}, in the original order. */
    public boolean canSlop() {
        if (this.getFluidOutput(this.tanks[0].getTankType()) == null) return false;
        if (this.tanks[0].getFill() < WATER_USED) return false;
        if (this.tanks[1].getFill() + WATER_USED > this.tanks[1].getMaxFill()) return false;
        if (this.power < this.consumption) return false;
        return this.items.get(SLOT_INPUT).getItem() == SlopperRadiolysisRegistration.BEDROCK_ORE_BASE.get();
    }

    /** The original output loop: merge into slots 3..8, then fill empty ones, per type. */
    private boolean distributeOres() {
        boolean changed = false;
        for (BedrockOreType type : BedrockOreType.values()) {
            ItemStack output = BedrockOreItem.make(type);
            outer:
            while (this.ores[type.ordinal()] >= 1D) {
                for (int slot = SLOT_OUTPUT_FIRST; slot <= SLOT_OUTPUT_LAST; slot++) {
                    ItemStack existing = this.items.get(slot);
                    if (!existing.isEmpty() && ItemStack.isSameItemSameTags(existing, output)
                            && existing.getCount() < output.getMaxStackSize()) {
                        existing.grow(1);
                        this.ores[type.ordinal()] -= 1D;
                        changed = true;
                        continue outer;
                    }
                }
                for (int slot = SLOT_OUTPUT_FIRST; slot <= SLOT_OUTPUT_LAST; slot++) {
                    if (this.items.get(slot).isEmpty()) {
                        this.items.set(slot, output.copy());
                        this.ores[type.ordinal()] -= 1D;
                        changed = true;
                        continue outer;
                    }
                }
                break;
            }
        }
        return changed;
    }

    /** {@code e.attackEntityFrom(ModDamageSource.turbofan, 1000F)} on the original blade box. */
    private void damageEntities() {
        Direction facing = this.getBlockState().getValue(OreSlopperBlock.FACING);
        AABB box = new AABB(this.worldPosition.getX() - 0.5D, this.worldPosition.getY() + 1, this.worldPosition.getZ() - 0.5D,
                this.worldPosition.getX() + 1.5D, this.worldPosition.getY() + 3, this.worldPosition.getZ() + 1.5D)
                .move(facing.getStepX(), 0, facing.getStepZ());
        for (Entity entity : this.level.getEntitiesOfClass(Entity.class, box)) {
            entity.hurt(this.level.damageSources().genericKill(), BLADE_DAMAGE);
        }
    }

    private void shrink(int slot, int amount) {
        ItemStack stack = this.items.get(slot);
        stack.shrink(amount);
        if (stack.isEmpty()) this.items.set(slot, ItemStack.EMPTY);
    }

    /** {@code UpgradeManagerNT.checkSlots(this, slots, 9, 10)}; each slot contributes its tier. */
    private int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE_A, SLOT_UPGRADE_B);
        return this.upgradeManager.getLevel(type);
    }

    /// PORTS ///

    /** {@code getPorts()}: the eight original port definitions, rotated by the facing. */
    public List<OreSlopperLayout.Port> getPorts() {
        return OreSlopperLayout.ports(this.worldPosition, this.getBlockState().getValue(OreSlopperBlock.FACING));
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() {
        return Component.translatable("container.machineOreSlopper");
    }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new OreSlopperMenu(id, inventory, this, this.data);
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

    /** {@code isItemValidForSlot}: only the bedrock ore input, which is all automation may insert. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == SLOT_INPUT && stack.getItem() == SlopperRadiolysisRegistration.BEDROCK_ORE_BASE.get();
    }

    @Override public int[] getSlotsForFace(Direction side) { return SLOTS_ACCESS; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return this.canPlaceItem(slot, stack);
    }

    /** {@code canExtractItem}: the six output slots. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot >= SLOT_OUTPUT_FIRST && slot <= SLOT_OUTPUT_LAST;
    }

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[1]}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0]}; }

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
        destroyPorts();
        super.setRemoved();
    }

    private void destroyPorts() {
        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) this.ports.destroyAllPorts(serverLevel);
    }

    /// NBT ///

    /** Original keys: {@code power}, {@code progress}, {@code water}, {@code slop}. */
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.power = tag.getLong("power");
        this.progress = tag.getFloat("progress");
        this.tanks[0].readFromNBT(tag, "water");
        this.tanks[1].readFromNBT(tag, "slop");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("power", this.power);
        tag.putFloat("progress", this.progress);
        this.tanks[0].writeToNBT(tag, "water");
        this.tanks[1].writeToNBT(tag, "slop");
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.EFFECT;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_ore_slopper"));
        if (type == UpgradeType.SPEED) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "-" + (level * 25) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "+" + (level * 50) + "%"));
        }
        if (type == UpgradeType.EFFECT) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_EFFICIENCY, "+" + (level * 10) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "+" + (level * 100) + "%"));
        }
    }

    @Override public HashMap<UpgradeType, Integer> getValidUpgrades() {
        HashMap<UpgradeType, Integer> upgrades = new HashMap<>();
        upgrades.put(UpgradeType.SPEED, 3);
        upgrades.put(UpgradeType.EFFECT, 3);
        return upgrades;
    }

}
