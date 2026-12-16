package com.hbm.port.machine.welder;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.fluid.HbmFluidTank;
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
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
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
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineArcWelder}.
 *
 * <p>Values are the original ones: eight slots (three inputs, one output, battery, fluid
 * identifier, two upgrades), a 24,000 mB {@code NONE} tank used for the recipe fluid, the original
 * 2,000 HE base buffer and the per-tick {@code progress += 1 + overdrive} step. Speed, power and
 * overdrive upgrades use the exact original formulas
 * {@code processTime = duration - duration * speed / 6 + duration * power / 3},
 * {@code consumption = (consumption + consumption * speed - consumption * power / 6) * 2^overdrive}
 * and {@code maxPower = max(consumption * 20, power)}. A missing recipe resets the progress and
 * reports the original 100 HE / 2,000 HE idle values.</p>
 *
 * <p>Not ported, documented in {@code merge/welder/NOTES.md}:
 * {@code Library.chargeTEFromItems} because the port has no {@code IBatteryItem} API, the
 * {@code TilePort}/{@code setupAllPorts} system (replaced by the five passive ground proxies),
 * upgrade-slot sound and {@code UpgradeManagerNT.checkSlots} (slots are simply read),
 * the client particle packet, the TESR/animation, the upgrade info provider and
 * {@code IFluidCopiable}.</p>
 */
public class ArcWelderEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardReceiver, IEnergyReceiver, IFluidCopiable, IUpgradeInfoProvider {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 1, worldPosition.getY(), worldPosition.getZ() - 1,
                worldPosition.getX() + 2, worldPosition.getY() + 3, worldPosition.getZ() + 2);
    }

    /** {@code new FluidTank(Fluids.NONE, 24_000)}. */
    public static final int TANK_CAPACITY = 24_000;
    /** {@code maxPower = 2_000} before the first tick. */
    public static final long BASE_MAX_POWER = 2_000L;
    /** {@code super(8)}. */
    public static final int INVENTORY_SIZE = 8;

    public static final int SLOT_INPUT_1 = 0;
    public static final int SLOT_INPUT_2 = 1;
    public static final int SLOT_INPUT_3 = 2;
    public static final int SLOT_OUTPUT = 3;
    public static final int SLOT_BATTERY = 4;
    public static final int SLOT_FLUID_ID = 5;
    public static final int SLOT_UPGRADE_SPEED = 6;
    public static final int SLOT_UPGRADE_POWER = 7;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_MAX_POWER_LOW = 2;
    public static final int DATA_MAX_POWER_HIGH = 3;
    public static final int DATA_CONSUMPTION_LOW = 4;
    public static final int DATA_CONSUMPTION_HIGH = 5;
    public static final int DATA_PROGRESS = 6;
    public static final int DATA_PROCESS_TIME = 7;
    public static final int DATA_TANK_FILL = 8;
    public static final int DATA_TANK_TYPE = 9;
    public static final int DATA_UPGRADE_BASE = 10;
    public static final int DATA_COUNT = DATA_UPGRADE_BASE + UpgradeType.values().length;

    public long power;
    public long maxPower = BASE_MAX_POWER;
    public long consumption;
    public int progress;
    public int processTime = 1;
    /** Recipe output shown on the welder (original client-only {@code display} packet field). */
    public ItemStack renderDisplay = ItemStack.EMPTY;
    private int renderSyncTimer;
    public final HbmFluidTank tank = new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY);

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            if (index == DATA_POWER_LOW) return ShortSync.low((int) Math.min(power, Integer.MAX_VALUE));
            if (index == DATA_POWER_HIGH) return ShortSync.high((int) Math.min(power, Integer.MAX_VALUE));
            if (index == DATA_MAX_POWER_LOW) return ShortSync.low((int) Math.min(maxPower, Integer.MAX_VALUE));
            if (index == DATA_MAX_POWER_HIGH) return ShortSync.high((int) Math.min(maxPower, Integer.MAX_VALUE));
            if (index == DATA_CONSUMPTION_LOW) return ShortSync.low((int) Math.min(consumption, Integer.MAX_VALUE));
            if (index == DATA_CONSUMPTION_HIGH) return ShortSync.high((int) Math.min(consumption, Integer.MAX_VALUE));
            if (index == DATA_PROGRESS) return progress;
            if (index == DATA_PROCESS_TIME) return processTime;
            if (index == DATA_TANK_FILL) return tank.getFill();
            if (index == DATA_TANK_TYPE) return tank.getTankType().getId();
            if (index >= DATA_UPGRADE_BASE && index < DATA_COUNT) {
                return IUpgradeInfoProvider.infoLevels(ArcWelderEntity.this)[index - DATA_UPGRADE_BASE];
            }
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public ArcWelderEntity(BlockPos pos, BlockState state) {
        super(WelderRegistration.MACHINE_ARC_WELDER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ArcWelderEntity welder) {
        welder.tick();
    }

    /** {@code TileEntityMachineArcWelder.updateEntity}, server side, minus battery/ports/packets. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        // Library.chargeTEFromItems(slots, 4, this.getPower(), this.getMaxPower()), before the recipe pass.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.getPower(), this.getMaxPower());
        boolean changed = this.power != powerBeforeBattery;
        changed |= this.applyIdentifierSlot();
        ArcWelderRecipe recipe = ArcWelderRecipes.find(this.level, this.items.get(SLOT_INPUT_1),
                this.items.get(SLOT_INPUT_2), this.items.get(SLOT_INPUT_3));
        ItemStack display = recipe != null ? recipe.output() : ItemStack.EMPTY;
        boolean displayChanged = !ItemStack.matches(display, this.renderDisplay);
        this.renderDisplay = display;

        int speedLevel = this.upgradeLevel(UpgradeType.SPEED);
        int powerLevel = this.upgradeLevel(UpgradeType.POWER);
        int overdriveLevel = this.upgradeLevel(UpgradeType.OVERDRIVE);
        long intendedMaxPower;

        if (recipe != null) {
            int newProcessTime = recipe.duration() - recipe.duration() * speedLevel / 6 + recipe.duration() * powerLevel / 3;
            long newConsumption = recipe.consumption() + recipe.consumption() * speedLevel - recipe.consumption() * powerLevel / 6;
            newConsumption *= (long) Math.pow(2, overdriveLevel);
            changed |= newProcessTime != this.processTime || newConsumption != this.consumption;
            this.processTime = newProcessTime;
            this.consumption = newConsumption;
            intendedMaxPower = this.consumption * 20;

            if (this.canProcess(recipe)) {
                this.progress += 1 + overdriveLevel;
                this.power -= this.consumption;
                changed = true;

                if (this.progress >= this.processTime) {
                    this.progress = 0;
                    recipe.consume(this);
                    if (recipe.fluid() != null) this.tank.setFill(this.tank.getFill() - recipe.fluidAmount());

                    ItemStack output = this.items.get(SLOT_OUTPUT);
                    if (output.isEmpty()) {
                        this.items.set(SLOT_OUTPUT, recipe.output());
                    } else {
                        output.grow(recipe.output().getCount());
                    }
                    this.setChanged();
                }
            } else {
                changed |= this.progress != 0;
                this.progress = 0;
            }
        } else {
            changed |= this.progress != 0 || this.consumption != 100L;
            this.progress = 0;
            this.consumption = 100L;
            intendedMaxPower = 2_000L;
        }

        long newMaxPower = Math.max(intendedMaxPower, this.power);
        changed |= newMaxPower != this.maxPower;
        this.maxPower = newMaxPower;
        if (changed) this.setChanged();
        if (displayChanged || ++this.renderSyncTimer >= 25) {
            this.renderSyncTimer = 0;
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    /** {@code tank.setType(5, slots)}: a fluid identifier in slot 5 retypes the tank in place. */
    private boolean applyIdentifierSlot() {
        ItemStack identifier = this.items.get(SLOT_FLUID_ID);
        if (identifier.isEmpty() || !(identifier.getItem() instanceof ItemFluidIdentifier)) return false;
        HbmFluid type = ItemFluidIdentifier.getPrimary(identifier);
        if (this.tank.getTankType() == type) return false;
        this.tank.setTankType(type);
        return true;
    }

    /** {@code canProcess}: power, optional fluid type/amount and output space. */
    public boolean canProcess(ArcWelderRecipe recipe) {
        if (this.power < this.consumption) return false;

        if (recipe.fluid() != null) {
            if (this.tank.getTankType() != recipe.fluid()) return false;
            if (this.tank.getFill() < recipe.fluidAmount()) return false;
        }

        ItemStack output = this.items.get(SLOT_OUTPUT);
        if (!output.isEmpty()) {
            if (!ItemStack.isSameItemSameTags(output, recipe.output())) return false;
            if (output.getCount() + recipe.output().getCount() > output.getMaxStackSize()) return false;
        }

        return true;
    }

    public int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE_SPEED, SLOT_UPGRADE_POWER);
        return this.upgradeManager.getLevel(type);
    }

    @Nullable
    public ArcWelderRecipe getRecipe() {
        return ArcWelderRecipes.find(this.level, this.items.get(SLOT_INPUT_1), this.items.get(SLOT_INPUT_2), this.items.get(SLOT_INPUT_3));
    }

    /**
     * The original per-port inventory routing of
     * {@code TileEntityMachineArcWelder.getAccessibleSlotsFromSide(x, y, z, side)}. The port's part
     * proxies do not forward item handlers, so this table is informational only.
     */
    public int[] getAccessibleSlotsAt(BlockPos pos) {
        Direction facing = ArcWelderLayout.facingOf(this.level, this.worldPosition);
        BlockPos rot = ArcWelderLayout.rotate(new BlockPos(1, 0, 0), facing);
        BlockPos dir = new BlockPos(facing.getStepX(), 0, facing.getStepZ());
        BlockPos core = this.worldPosition;
        BlockPos right = core.offset(rot.getX(), 0, rot.getZ());
        BlockPos left = core.offset(-rot.getX(), 0, -rot.getZ());
        BlockPos back = core.offset(-dir.getX(), 0, -dir.getZ());
        BlockPos backRight = back.offset(rot.getX(), 0, rot.getZ());
        BlockPos backLeft = back.offset(-rot.getX(), 0, -rot.getZ());

        if (pos.equals(right) || pos.equals(backLeft)) return new int[]{0, 3};
        if (pos.equals(back)) return new int[]{1, 3};
        if (pos.equals(left) || pos.equals(backRight)) return new int[]{2, 3};
        return new int[]{};
    }

    public ContainerData data() { return this.data; }

    public HbmFluidTank getTank() { return this.tank; }

    /// PORTS ///

    /** {@code TileEntityMachineArcWelder.getPorts()}: the ten ground-cell definitions. */
    public List<ArcWelderLayout.Port> getPorts() {
        return ArcWelderLayout.ports(this.worldPosition, ArcWelderLayout.facingOf(this.level, this.worldPosition));
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machineArcWelder"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ArcWelderMenu(id, inventory, this, this.data);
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

    /** {@code getAccessibleSlotsFromSide}: input 2 and the output on a generic side. */
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{1, 3}; }

    /** {@code isItemValidForSlot}: only the three recipe inputs. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot < 3; }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return slot < 3;
    }

    /** {@code canExtractItem}: only the output slot. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == 3; }

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() { return new HbmFluidTank[]{this.tank}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tank}; }

    @Override public long getPower() { return Math.max(Math.min(this.power, this.maxPower), 0L); }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return this.maxPower; }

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
        this.maxPower = tag.getLong("maxPower");
        this.progress = tag.getInt("progress");
        this.processTime = tag.getInt("processTime");
        this.tank.readFromNBT(tag, "t");
        if (tag.contains("r3display")) this.renderDisplay = ItemStack.of(tag.getCompound("r3display"));
    }

    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.put("r3display", this.renderDisplay.save(new CompoundTag()));
        return tag;
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        this.renderDisplay = tag.contains("r3display") ? ItemStack.of(tag.getCompound("r3display")) : ItemStack.EMPTY;
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.handleUpdateTag(packet.getTag());
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("power", this.power);
        tag.putLong("maxPower", this.maxPower);
        tag.putInt("progress", this.progress);
        tag.putInt("processTime", this.processTime);
        this.tank.writeToNBT(tag, "t");
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.POWER || type == UpgradeType.OVERDRIVE;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_arc_welder"));
        if (type == UpgradeType.SPEED) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "-" + (level * 100 / 6) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "+" + (level * 100) + "%"));
        }
        if (type == UpgradeType.POWER) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "-" + (level * 100 / 6) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "+" + (level * 100 / 3) + "%"));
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
