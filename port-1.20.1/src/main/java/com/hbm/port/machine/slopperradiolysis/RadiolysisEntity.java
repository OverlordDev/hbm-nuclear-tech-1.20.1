package com.hbm.port.machine.slopperradiolysis;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.tile.IInfoProviderEC;
import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.item.battery.ItemBatteryCreative;
import com.hbm.port.machine.ShortSync;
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
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineRadiolysis}.
 *
 * <p>Every value is the original one: a 1,000,000 HE buffer, three 2,000 mB tanks, fifteen slots
 * (ten RTG pellets, the fluid identifier pair, the sterilization pair and the battery), the RTG heat
 * sum feeding {@code power += heat * 10} per tick, the cracking interval
 * {@code max(-0.1 * (heat - 100) + 30, 5)} above 100 heat, the 100 mB input per operation and the
 * sterilization pass above 200 heat every 100 ticks. The original {@code crack()},
 * {@code setupTanks()}, {@code hasSpace()}, {@code sterilize()} and {@code checkIfValid()} are
 * ported line for line; {@code ntmContagion} stays a plain stack tag because the contagion system
 * itself is not part of this slice.</p>
 *
 * <p>The original registers one generic port group with {@code TilePortShapes.flare} and the block
 * upgrades the same four cells to {@code TileEntityProxyCombo(true, true, true)}; the port keeps the
 * four cells as part proxies. {@code networkPackNT} is replaced by {@link ContainerData}, the GUI
 * info panels and the {@code IInfoProviderEC} adapter are not ported, and the battery slot charges
 * battery items from the internal buffer exactly like {@code Library.chargeItemsFromTE}.</p>
 */
public class RadiolysisEntity extends BlockEntity implements WorldlyContainer, MenuProvider,
        IFluidStandardTransceiver, IEnergyProvider, IFluidCopiable, IPortManaged, IInfoProviderEC {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 1, worldPosition.getY(), worldPosition.getZ() - 1,
                worldPosition.getX() + 2, worldPosition.getY() + 3, worldPosition.getZ() + 2);
    }

    /** {@code CompatEnergyControl.D_OUTPUT_HE}. */
    public static final String INFO_OUTPUT_HE = "output";
    /** {@code maxPower = 1_000_000}. */
    public static final int MAX_POWER = 1_000_000;
    /** {@code power += heat * 10}. */
    public static final int POWER_PER_HEAT = 10;
    /** {@code new FluidTank(Fluids.NONE, 2_000)}. */
    public static final int TANK_CAPACITY = 2_000;
    /** {@code super(15)}. */
    public static final int INVENTORY_SIZE = 15;
    /** {@code if(heat > 100)}. */
    public static final int HEAT_CRACK_THRESHOLD = 100;
    /** {@code if(heat >= 200 && ... % 100 == 0)}. */
    public static final int HEAT_STERILIZE_THRESHOLD = 200;
    /** {@code RTGUtil.updateRTGs(slots, slot_rtg)}. */
    public static final int RTG_SLOTS = 10;

    public static final int SLOT_FLUID_ID_IN = 10;
    public static final int SLOT_FLUID_ID_OUT = 11;
    public static final int SLOT_STERILIZE_IN = 12;
    public static final int SLOT_STERILIZE_OUT = 13;
    public static final int SLOT_BATTERY = 14;

    /** {@code slot_io = {0..9, 12, 13}}. */
    private static final int[] SLOTS_IO = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 12, 13};
    private static final int[] SLOTS_RTG = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9};

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_HEAT = 2;
    public static final int DATA_TANK_FILL = 3;
    public static final int DATA_TANK_TYPE = 6;
    public static final int DATA_COUNT = 9;

    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY)
    };
    public long power;
    public int heat;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            int stored = (int) Math.max(0L, Math.min(power, MAX_POWER));
            if (index == DATA_POWER_LOW) return ShortSync.low(stored);
            if (index == DATA_POWER_HIGH) return ShortSync.high(stored);
            if (index == DATA_HEAT) return heat;
            if (index >= DATA_TANK_FILL && index < DATA_TANK_FILL + 3) return tanks[index - DATA_TANK_FILL].getFill();
            if (index >= DATA_TANK_TYPE && index < DATA_TANK_TYPE + 3) return tanks[index - DATA_TANK_TYPE].getTankType().getId();
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public RadiolysisEntity(BlockPos pos, BlockState state) {
        super(SlopperRadiolysisRegistration.RADIOLYSIS_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RadiolysisEntity radiolysis) {
        radiolysis.tick();
    }

    /** {@code setupAllPorts}/{@code updatePortPOFIFO} group (flare shape). */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] portDefs;

    /** The layout's flare connections grouped into {@code TilePort} definitions. */
    public PortDef[] getTilePorts() {
        if (this.portDefs == null) {
            java.util.Map<BlockPos, java.util.List<Direction>> byCell = new java.util.LinkedHashMap<>();
            for (RadiolysisLayout.Port port : getPorts()) {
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

    /** {@code TileEntityMachineRadiolysis.updateEntity}, server side, minus packets and EC info. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            this.ports.setupAllPorts(getTilePorts());
            this.ports.updatePortPOFIFO(serverLevel);
        }
        boolean changed = false;

        long oldPower = this.power;
        int oldHeat = this.heat;

        this.power = this.chargeItemsFromTE();
        this.heat = RtgPellets.updateRtgs(this.items, SLOTS_RTG);
        this.power += (long) this.heat * POWER_PER_HEAT;
        if (this.power > MAX_POWER) this.power = MAX_POWER;
        changed |= this.power != oldPower || this.heat != oldHeat;

        changed |= this.applyFluidIdentifier();
        changed |= this.setupTanks();

        if (this.heat > HEAT_CRACK_THRESHOLD) {
            int crackTime = (int) Math.max(-0.1D * (this.heat - HEAT_CRACK_THRESHOLD) + 30D, 5D);
            if (this.level.getGameTime() % crackTime == 0) changed |= this.crack();
            if (this.heat >= HEAT_STERILIZE_THRESHOLD && this.level.getGameTime() % 100 == 0) {
                changed |= this.sterilize();
            }
        }

        if (changed) this.setChanged();
    }

    /** {@code Library.chargeItemsFromTE(slots, 14, power, maxPower)}: the machine charges the battery. */
    private long chargeItemsFromTE() {
        ItemStack stack = this.items.get(SLOT_BATTERY);
        if (stack.getItem() instanceof ItemBatteryCreative) return 0;
        if (!(stack.getItem() instanceof IBatteryItem battery)) return this.power;
        long batMax = battery.getMaxCharge(stack);
        long batCharge = battery.getCharge(stack);
        long batRate = battery.getChargeRate(stack);
        long toCharge = Math.min(Math.min(this.power, batRate), batMax - batCharge);
        if (toCharge <= 0L) return this.power;
        battery.chargeBattery(stack, toCharge);
        this.setChanged();
        return this.power - toCharge;
    }

    /** {@code tanks[0].setType(10, 11, slots)}: the identifier retypes the input and moves to slot 11. */
    private boolean applyFluidIdentifier() {
        ItemStack identifier = this.items.get(SLOT_FLUID_ID_IN);
        if (!(identifier.getItem() instanceof ItemFluidIdentifier) || !this.items.get(SLOT_FLUID_ID_OUT).isEmpty()) {
            return false;
        }
        HbmFluid type = ItemFluidIdentifier.getPrimary(identifier);
        if (this.tanks[0].getTankType() == type) return false;
        this.tanks[0].setTankType(type);
        this.items.set(SLOT_FLUID_ID_OUT, identifier.copy());
        this.items.set(SLOT_FLUID_ID_IN, ItemStack.EMPTY);
        return true;
    }

    /** {@code setupTanks}: output tank types follow the selected recipe, otherwise every tank resets. */
    boolean setupTanks() {
        RadiolysisRecipes.Pair quart = RadiolysisRecipes.get(this.tanks[0].getTankType());
        boolean changed = false;
        if (quart != null) {
            changed |= retype(this.tanks[1], quart.left().fluid());
            changed |= retype(this.tanks[2], quart.right().fluid());
        } else {
            changed |= retype(this.tanks[0], HbmFluids.NONE);
            changed |= retype(this.tanks[1], HbmFluids.NONE);
            changed |= retype(this.tanks[2], HbmFluids.NONE);
        }
        return changed;
    }

    private static boolean retype(HbmFluidTank tank, HbmFluid type) {
        if (tank.getTankType() == type) return false;
        tank.setTankType(type);
        return true;
    }

    /** {@code crack()}: 100 mB in, the recipe amounts out. */
    boolean crack() {
        RadiolysisRecipes.Pair quart = RadiolysisRecipes.get(this.tanks[0].getTankType());
        if (quart == null) return false;
        int left = quart.left().amount();
        int right = quart.right().amount();
        if (this.tanks[0].getFill() < RadiolysisRecipes.INPUT_AMOUNT || !this.hasSpace(left, right)) return false;
        this.tanks[0].setFill(this.tanks[0].getFill() - RadiolysisRecipes.INPUT_AMOUNT);
        this.tanks[1].setFill(this.tanks[1].getFill() + left);
        this.tanks[2].setFill(this.tanks[2].getFill() + right);
        return true;
    }

    /** {@code hasSpace}. */
    private boolean hasSpace(int left, int right) {
        return this.tanks[1].getFill() + left <= this.tanks[1].getMaxFill()
                && this.tanks[2].getFill() + right <= this.tanks[2].getMaxFill();
    }

    /** {@code sterilize()}: removes {@code ntmContagion} from a food item, one at a time. */
    boolean sterilize() {
        ItemStack input = this.items.get(SLOT_STERILIZE_IN);
        if (input.isEmpty()) return false;
        boolean changed = false;
        if (input.getItem().isEdible()) {
            this.shrink(SLOT_STERILIZE_IN, 1);
            changed = true;
            input = this.items.get(SLOT_STERILIZE_IN);
        }
        if (!checkIfValid(input)) return changed;

        ItemStack output = input.copy();
        output.setCount(1);
        ItemStack existing = this.items.get(SLOT_STERILIZE_OUT);
        if (existing.isEmpty()) {
            this.shrink(SLOT_STERILIZE_IN, 1);
            removeContagion(output);
            this.items.set(SLOT_STERILIZE_OUT, output);
            return true;
        }
        if (ItemStack.isSameItem(existing, output)
                && existing.getCount() + output.getCount() <= existing.getMaxStackSize()) {
            this.shrink(SLOT_STERILIZE_IN, 1);
            existing.grow(1);
            removeContagion(existing);
            return true;
        }
        return changed;
    }

    private static void removeContagion(ItemStack stack) {
        if (!stack.hasTag()) return;
        stack.getTag().remove("ntmContagion");
        if (stack.getTag().isEmpty()) stack.setTag(null);
    }

    /** {@code checkIfValid}. */
    private static boolean checkIfValid(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTag()) return false;
        return stack.getTag().getBoolean("ntmContagion");
    }

    private void shrink(int slot, int amount) {
        ItemStack stack = this.items.get(slot);
        stack.shrink(amount);
        if (stack.isEmpty()) this.items.set(slot, ItemStack.EMPTY);
    }

    /// PORTS ///

    /** {@code getPorts()}: the four {@code TilePortShapes.flare} definitions. */
    public List<RadiolysisLayout.Port> getPorts() {
        return RadiolysisLayout.ports(this.worldPosition);
    }

    /// INFO (GUI PANELS + ENERGY CONTROL) ///

    /** Original {@code provideExtraInfo}: {@code data.setDouble(D_OUTPUT_HE, heat * 10)}. */
    @Override
    public void provideExtraInfo(CompoundTag data) {
        data.putDouble(INFO_OUTPUT_HE, this.heat * POWER_PER_HEAT);
    }

    /**
     * The GUIRadiolysis pellet list: the {@code desc.gui.rtg.pellets} header followed by one
     * {@code desc.gui.rtg.pelletPower} line per pellet in {@code ItemRTGPellet.pelletList} order,
     * with {@code heat * 10} (the radiolysis chamber's own multiplier).
     */
    public static List<Component> pelletInfoLines() {
        List<Component> lines = new java.util.ArrayList<>();
        lines.add(Component.translatable("desc.gui.rtg.pellets"));
        for (RtgPellets.Pellet pellet : RtgPellets.Pellet.values()) {
            ItemStack stack = new ItemStack(SlopperRadiolysisRegistration.pellet(pellet));
            lines.add(Component.translatable("desc.gui.rtg.pelletPower", stack.getHoverName(), pellet.heat * POWER_PER_HEAT));
        }
        return lines;
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() {
        return Component.translatable("container.radiolysis");
    }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RadiolysisMenu(id, inventory, this, this.data);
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

    /** {@code isItemValidForSlot}: the sterilization input or an RTG pellet. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == SLOT_STERILIZE_IN || (slot < RTG_SLOTS && stack.getItem() instanceof RtgPelletItem);
    }

    @Override public int[] getSlotsForFace(Direction side) { return SLOTS_IO; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return this.canPlaceItem(slot, stack);
    }

    /** {@code canExtractItem}: depleted pellets and the sterilization output. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return (slot < RTG_SLOTS && stack.getItem() instanceof RtgPelletDepletedItem) || slot == SLOT_STERILIZE_OUT;
    }

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[1], this.tanks[2]}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0]}; }

    /** {@code canConnect}: everything except the bottom face. */
    @Override public boolean canConnect(HbmFluid type, Direction side) {
        return side != null && side != Direction.DOWN;
    }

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

    /** Original keys: {@code power}, {@code heat}, {@code input}, {@code output1}, {@code output2}. */
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.power = tag.getLong("power");
        this.heat = tag.getInt("heat");
        this.tanks[0].readFromNBT(tag, "input");
        this.tanks[1].readFromNBT(tag, "output1");
        this.tanks[2].readFromNBT(tag, "output2");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("power", this.power);
        tag.putInt("heat", this.heat);
        this.tanks[0].writeToNBT(tag, "input");
        this.tanks[1].writeToNBT(tag, "output1");
        this.tanks[2].writeToNBT(tag, "output2");
    }
}
