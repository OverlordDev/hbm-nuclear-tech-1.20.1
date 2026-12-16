package com.hbm.port.machine.cyclotron;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.tile.IConditionalItemAccess;
import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.tileport.TilePortShapes;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineCyclotron}.
 *
 * <p>Values are the original ones: 12 slots (three particles, three targets, three outputs, one
 * battery, two upgrades), a 100,000,000 HE buffer, 1,000,000 HE per tick, a 690-tick operation,
 * the water/spent-steam coolant loop at {@code 500 / (effectiveness + 1) * speed} and the
 * 32,000 / 32,000 / 8,000 mB WATER / SPENTSTEAM / AMAT tanks. The operation consumes one particle
 * and one target per completed cycle and adds the recipe's antimatter value to the AMAT tank.</p>
 *
 * <p>Ports run through the faithful {@link com.hbm.port.tileport.TilePort} layer:
 * {@code setupAllPorts(getPorts())} with the twelve original definitions and
 * {@code updatePortPIFIFO()} every tick, so power and fluids connect only on the twelve ring
 * cells. The per-cell item slots of the original conditional access are answered by
 * {@link #getAccessibleSlotsFromSide(BlockPos, Direction)}.</p>
 *
 * <p>Deviations, all documented in {@code merge/cyclotron/NOTES.md}: {@code chargeTEFromItems} is
 * omitted because the port has no {@code IBatteryItem} API, so the battery slot is inert;
 * {@code networkPackNT} is replaced by {@link ContainerData}; the TESR, the redstone-over-radio and
 * the upgrade-info provider are not ported.</p>
 */
public class CyclotronEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IEnergyReceiver, IFluidCopiable, IPortManaged, IConditionalItemAccess, IUpgradeInfoProvider {
    /** {@code TileEntityMachineCyclotron.maxPower}. */
    public static final long MAX_POWER = 100_000_000L;
    /** {@code TileEntityMachineCyclotron.consumption}. */
    public static final int CONSUMPTION = 1_000_000;
    /** {@code TileEntityMachineCyclotron.duration}. */
    public static final int DURATION = 690;
    /** {@code super(12)}. */
    public static final int INVENTORY_SIZE = 12;

    public static final int SLOT_PARTICLE = 0;
    public static final int SLOT_TARGET = 3;
    public static final int SLOT_OUTPUT = 6;
    public static final int SLOT_BATTERY = 9;
    public static final int SLOT_UPGRADE = 10;
    public static final int SLOT_UPGRADE_END = 11;
    /** The four original {@code getItemForPlug} entries. */
    public static final int PLUG_COUNT = 4;

    /** {@code tanks[0] = new FluidTank(Fluids.WATER, 32000)}. */
    public static final int WATER_CAPACITY = 32_000;
    /** {@code tanks[1] = new FluidTank(Fluids.SPENTSTEAM, 32000)}. */
    public static final int SPENTSTEAM_CAPACITY = 32_000;
    /** {@code tanks[2] = new FluidTank(Fluids.AMAT, 8000)}. */
    public static final int AMAT_CAPACITY = 8_000;
    public static final int TANK_COUNT = 3;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_PROGRESS = 2;
    public static final int DATA_TANK_FILL = 3;
    public static final int DATA_TANK_TYPE = 6;
    public static final int DATA_COUNT = 9;

    /** {@code tanks}: WATER in, SPENTSTEAM and AMAT out. */
    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.WATER, WATER_CAPACITY),
            new HbmFluidTank(HbmFluids.SPENTSTEAM, SPENTSTEAM_CAPACITY),
            new HbmFluidTank(HbmFluids.AMAT, AMAT_CAPACITY)
    };

    public long power;
    public int progress;
    /** {@code setupAllPorts}/{@code updatePortPIFIFO} group. */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] portDefs;
    /** {@code private byte plugs}. */
    private byte plugs;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            if (index == DATA_POWER_LOW) return ShortSync.low((int) Math.min(power, Integer.MAX_VALUE));
            if (index == DATA_POWER_HIGH) return ShortSync.high((int) Math.min(power, Integer.MAX_VALUE));
            if (index == DATA_PROGRESS) return progressPermille();
            if (index >= DATA_TANK_FILL && index < DATA_TANK_FILL + TANK_COUNT) return tanks[index - DATA_TANK_FILL].getFill();
            if (index >= DATA_TANK_TYPE && index < DATA_TANK_TYPE + TANK_COUNT) return tanks[index - DATA_TANK_TYPE].getTankType().getId();
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public CyclotronEntity(BlockPos pos, BlockState state) {
        super(CyclotronRegistration.MACHINE_CYCLOTRON_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CyclotronEntity cyclotron) {
        cyclotron.tick();
    }

    /** {@code TileEntityMachineCyclotron.updateEntity}, server side, minus battery/packets. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.level instanceof ServerLevel serverLevel) {
            this.ports.setupAllPorts(getPortDefs());
            this.ports.updatePortPIFIFO(serverLevel);
        }

        long previousPower = this.power;
        int previousProgress = this.progress;

        // Library.chargeTEFromItems(slots, 9, power, maxPower), after the port pass.
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());

        if (canProcess()) {
            this.progress += getSpeed();
            this.power -= getConsumption();

            int convert = getCoolantConsumption();
            this.tanks[0].setFill(this.tanks[0].getFill() - convert);
            this.tanks[1].setFill(this.tanks[1].getFill() + convert);

            if (this.progress >= DURATION) {
                process();
                this.progress = 0;
                setChanged();
            }
        } else {
            this.progress = 0;
        }

        if (this.power != previousPower || this.progress != previousProgress) setChanged();
    }

    /** {@code canProcess}: power, coolant headroom and, per row, an output that can take one item. */
    public boolean canProcess() {
        if (this.power < getConsumption()) return false;
        int convert = getCoolantConsumption();
        if (this.tanks[0].getFill() < convert) return false;
        if (this.tanks[1].getFill() + convert > this.tanks[1].getMaxFill()) return false;

        for (int i = 0; i < 3; i++) {
            CyclotronRecipes.Result result = CyclotronRecipes.getOutput(items.get(SLOT_TARGET + i), items.get(SLOT_PARTICLE + i));
            if (result == null) continue;
            ItemStack out = result.output();
            ItemStack existing = items.get(SLOT_OUTPUT + i);
            if (existing.isEmpty()) return true;
            if (ItemStack.isSameItemSameTags(existing, out) && existing.getCount() < out.getMaxStackSize()) return true;
        }
        return false;
    }

    /** {@code process}: each matching row consumes one particle and one target. */
    public void process() {
        for (int i = 0; i < 3; i++) {
            CyclotronRecipes.Result result = CyclotronRecipes.getOutput(items.get(SLOT_TARGET + i), items.get(SLOT_PARTICLE + i));
            if (result == null) continue;

            ItemStack existing = items.get(SLOT_OUTPUT + i);
            if (!existing.isEmpty() && !(ItemStack.isSameItemSameTags(existing, result.output())
                    && existing.getCount() < result.output().getMaxStackSize())) continue;

            ItemStack particle = items.get(SLOT_PARTICLE + i);
            ItemStack target = items.get(SLOT_TARGET + i);
            particle.shrink(1);
            target.shrink(1);
            if (particle.isEmpty()) items.set(SLOT_PARTICLE + i, ItemStack.EMPTY);
            if (target.isEmpty()) items.set(SLOT_TARGET + i, ItemStack.EMPTY);

            if (existing.isEmpty()) items.set(SLOT_OUTPUT + i, result.output().copy());
            else existing.grow(1);

            this.tanks[2].setFill(this.tanks[2].getFill() + result.antimatter());
        }

        if (this.tanks[2].getFill() > this.tanks[2].getMaxFill()) this.tanks[2].setFill(this.tanks[2].getMaxFill());
        setChanged();
    }

    /** {@code getSpeed}: {@code upgradeManager.getLevel(SPEED) + 1}. */
    public int getSpeed() { return upgradeLevel(UpgradeType.SPEED) + 1; }

    /** {@code getConsumption}: {@code 1_000_000 - 100_000 * power level}. */
    public int getConsumption() { return CONSUMPTION - 100_000 * upgradeLevel(UpgradeType.POWER); }

    /** {@code getCoolantConsumption}: {@code 500 / (effectiveness + 1) * speed}. */
    public int getCoolantConsumption() { return 500 / (upgradeLevel(UpgradeType.EFFECT) + 1) * getSpeed(); }

    /** {@code UpgradeManagerNT}: tiers of the matching type, capped at the original maximum of 3. */
    public int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE, SLOT_UPGRADE_END);
        return this.upgradeManager.getLevel(type);
    }

    public long getPowerScaled(long scale) { return this.power * scale / MAX_POWER; }
    public int getProgressScaled(int scale) { return this.progress * scale / DURATION; }

    /// PLUGS ///

    public void setPlug(int index) {
        this.plugs |= (byte) (1 << index);
        setChanged();
    }

    public boolean getPlug(int index) { return (this.plugs & (1 << index)) > 0; }

    public byte plugs() { return this.plugs; }

    /** {@code getItemForPlug}: two of the four original items are not ported and return {@code null}. */
    @Nullable public static Item plugItem(int index) {
        String id = switch (index) {
            case 0 -> "powder_balefire";
            case 1 -> "book_of_";
            case 2 -> "diamond_gavel";
            case 3 -> "coin_maskman";
            default -> null;
        };
        if (id == null) return null;
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", id));
        return item == net.minecraft.world.item.Items.AIR ? null : item;
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.cyclotron"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CyclotronMenu(id, inventory, this, this.data);
    }

    @Override public int getContainerSize() { return this.items.size(); }
    @Override public boolean isEmpty() { return this.items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return this.items.get(slot); }

    @Override public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(this.items, slot, count);
        if (!result.isEmpty()) setChanged();
        return result;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(this.items, slot); }

    @Override public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        if ((slot == SLOT_UPGRADE || slot == SLOT_UPGRADE_END)
                && stack.getItem() instanceof com.hbm.port.machine.assembly.MachineUpgradeItem
                && this.level != null && !this.level.isClientSide) {
            this.level.playSound(null, this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 1.5D,
                    this.worldPosition.getZ() + 0.5D, CyclotronRegistration.UPGRADE_PLUG.get(),
                    net.minecraft.sounds.SoundSource.BLOCKS, 1.5F, 1.0F);
            com.hbm.port.sound.HbmSounds.note("item.upgradePlug", this.worldPosition.getX() + 0.5D,
                    this.worldPosition.getY() + 1.5D, this.worldPosition.getZ() + 0.5D, 1.5F, 1.0F);
        }
        setChanged();
    }

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.items.clear(); setChanged(); }

    /**
     * {@code getSlotsForFace}: the union of the original per-port slot lists ({@code {0,3,6,7,8}},
     * {@code {1,4,6,7,8}} and {@code {2,5,6,7,8}}) for vanilla face-based access; the faithful
     * per-cell split is {@link #getAccessibleSlotsFromSide(BlockPos, Direction)}.
     */
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8}; }

    /** {@code getAccessibleSlotsFromSide(x, y, z, side)}: the cell decides particle/target team. */
    @Override public int[] getAccessibleSlotsFromSide(BlockPos from, Direction side) {
        int x = this.worldPosition.getX();
        int z = this.worldPosition.getZ();
        for (int i = 2; i < 6; i++) {
            Direction dir = Direction.from3DDataValue(i);
            Direction rot = TilePortShapes.rotation(dir);
            if (from.getX() == x + dir.getStepX() * 2 + rot.getStepX() && from.getZ() == z + dir.getStepZ() * 2 + rot.getStepZ()) return new int[] {0, 3, 6, 7, 8};
            if (from.getX() == x + dir.getStepX() * 2 && from.getZ() == z + dir.getStepZ() * 2) return new int[] {1, 4, 6, 7, 8};
            if (from.getX() == x + dir.getStepX() * 2 - rot.getStepX() && from.getZ() == z + dir.getStepZ() * 2 - rot.getStepZ()) return new int[] {2, 5, 6, 7, 8};
        }
        return new int[] {6, 7, 8};
    }

    /** {@code canExtractItem(x, y, z, ...)}: the three output slots, from any cell. */
    @Override public boolean canExtractItem(BlockPos from, int slot, ItemStack stack, Direction side) {
        return slot >= 6 && slot <= 8;
    }

    /** {@code isItemValidForSlot}: particles in 0-2, recipe inputs in 3-5, nothing else. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot < 3) return CyclotronRecipes.isParticle(stack);
        if (slot < 6) return CyclotronRecipes.isTarget(stack);
        return false;
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }

    /** {@code canExtractItem}: only the three output slots. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot >= SLOT_OUTPUT && slot < SLOT_OUTPUT + 3;
    }

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0]}; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[1], this.tanks[2]}; }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = Math.max(0L, Math.min(power, MAX_POWER)); }
    @Override public long getMaxPower() { return MAX_POWER; }

    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        destroyPorts();
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        this.loaded = false;
        destroyPorts();
        super.setRemoved();
    }

    private void destroyPorts() {
        if (this.level instanceof ServerLevel serverLevel) this.ports.destroyAllPorts(serverLevel);
    }

    /// PORTS ///

    /** {@code getPorts()}: the twelve {@code TileEntityMachineCyclotron} definitions. */
    public List<CyclotronLayout.Port> getPorts() { return CyclotronLayout.ports(this.worldPosition); }

    /** The layout ports as {@code TilePort} definitions, cached like the original {@code cachedPorts}. */
    public PortDef[] getPortDefs() {
        if (this.portDefs == null) {
            List<CyclotronLayout.Port> layout = getPorts();
            this.portDefs = new PortDef[layout.size()];
            for (int i = 0; i < layout.size(); i++) {
                CyclotronLayout.Port port = layout.get(i);
                this.portDefs[i] = PortDef.make(port.pos(), port.directions().toArray(new Direction[0]));
            }
        }
        return this.portDefs;
    }

    /// MENU DATA AND NBT ///

    public ContainerData data() { return this.data; }

    public int progressPermille() { return this.progress * 1000 / DURATION; }

    /** Tank by GUI index, matching {@code tanks[0..2]}. */
    public HbmFluidTank tank(int index) { return this.tanks[index]; }

    public static int tankCapacity(int index) {
        return switch (index) {
            case 0 -> WATER_CAPACITY;
            case 1 -> SPENTSTEAM_CAPACITY;
            default -> AMAT_CAPACITY;
        };
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        for (int i = 0; i < TANK_COUNT; i++) this.tanks[i].readFromNBT(tag, "t" + i);
        this.progress = tag.getInt("progress");
        this.power = tag.getLong("power");
        this.plugs = tag.getByte("plugs");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        for (int i = 0; i < TANK_COUNT; i++) this.tanks[i].writeToNBT(tag, "t" + i);
        tag.putInt("progress", this.progress);
        tag.putLong("power", this.power);
        tag.putByte("plugs", this.plugs);
    }

    /** {@code getRenderBoundingBox}: the 5 x 4 x 5 volume around the core. */
    @Override public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition.getX() - 2, this.worldPosition.getY(), this.worldPosition.getZ() - 2,
                this.worldPosition.getX() + 3, this.worldPosition.getY() + 4, this.worldPosition.getZ() + 3);
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.POWER || type == UpgradeType.EFFECT;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_cyclotron"));
        if (type == UpgradeType.SPEED) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "-" + (100 - 100 / (level + 1)) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_COOLANT_CONSUMPTION, "+" + (level * 100) + "%"));
        }
        if (type == UpgradeType.POWER) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "-" + (level * 10) + "%"));
        }
        if (type == UpgradeType.EFFECT) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_COOLANT_CONSUMPTION, "-" + (100 - 100 / (level + 1)) + "%"));
        }
    }

    @Override public HashMap<UpgradeType, Integer> getValidUpgrades() {
        HashMap<UpgradeType, Integer> upgrades = new HashMap<>();
        upgrades.put(UpgradeType.SPEED, 3);
        upgrades.put(UpgradeType.POWER, 3);
        upgrades.put(UpgradeType.EFFECT, 3);
        return upgrades;
    }

}
