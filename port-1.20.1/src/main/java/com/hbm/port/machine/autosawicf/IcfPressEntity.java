package com.hbm.port.machine.autosawicf;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.material.missing2.MissingItems2Registration;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityICFPress}: eight slots, the two 16,000 mB
 * deuterium/tritium tanks, the sixteen-charge muon buffer and the instantaneous {@code press()}.
 *
 * <p>One operation needs an empty pellet in slot 0, an empty slot 1 and two different fuels, either
 * 1,000 mB of a mapped fluid in the matching tank or one item of a mapped material in slot 4/5. The
 * operation fills slot 1 with a pellet carrying the original {@code type1}/{@code type2}/{@code muon}
 * NBT, spends one muon when the buffer is charged, consumes one empty pellet and either 1,000 mB of
 * the tank or one item. Every number is the original one; the machine has no energy buffer and no
 * processing time in 1.7.10 (see the class comment of {@code merge/autosawicf/NOTES.md}).</p>
 *
 * <p>Not ported: {@code TilePort} item/fluid ports (replaced by the ordinary sided inventory and
 * typed fluid receiver), the item container tracking of {@code TileEntityMachineBase} (the port
 * recomputes the tooltip/GUI state directly) and the {@code networkPackNT} packet (replaced by
 * {@link ContainerData}).</p>
 */
public class IcfPressEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardReceiver, IFluidCopiable{
    public static final int INVENTORY_SIZE = 8;
    public static final int SLOT_PELLET_IN = 0;
    public static final int SLOT_PELLET_OUT = 1;
    public static final int SLOT_MUON_IN = 2;
    public static final int SLOT_MUON_OUT = 3;
    public static final int SLOT_FUEL_LEFT = 4;
    public static final int SLOT_FUEL_RIGHT = 5;
    public static final int SLOT_ID_LEFT = 6;
    public static final int SLOT_ID_RIGHT = 7;
    public static final int TANK_CAPACITY = 16_000;
    public static final int FUEL_PER_OPERATION = 1_000;
    public static final int MAX_MUON = 16;
    /** {@code getAccessibleSlotsFromSide}: both caps, and the four sides plus the right fuel slot. */
    public static final int[] TOP_BOTTOM = {0, 1, 2, 3, 4};
    public static final int[] SIDES = {0, 1, 2, 3, 5};

    public static final int DATA_MUON = 0;
    public static final int DATA_TANK_FILL = 1;
    public static final int DATA_TANK_TYPE = 3;
    public static final int DATA_LEFT_FUEL = 5;
    public static final int DATA_RIGHT_FUEL = 6;
    public static final int DATA_COUNT = 7;

    /** {@code tanks[0] = DEUTERIUM}, {@code tanks[1] = TRITIUM}, both 16,000 mB. */
    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.DEUTERIUM, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.TRITIUM, TANK_CAPACITY)
    };

    public int muon;
    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private final boolean[] usedFluid = new boolean[2];
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            if (index == DATA_MUON) return muon;
            if (index >= DATA_TANK_FILL && index < DATA_TANK_FILL + tanks.length) return tanks[index - DATA_TANK_FILL].getFill();
            if (index >= DATA_TANK_TYPE && index < DATA_TANK_TYPE + tanks.length) return tanks[index - DATA_TANK_TYPE].getTankType().getId();
            if (index == DATA_LEFT_FUEL) return fuelId(SLOT_FUEL_LEFT);
            if (index == DATA_RIGHT_FUEL) return fuelId(SLOT_FUEL_RIGHT);
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public IcfPressEntity(BlockPos pos, BlockState state) {
        super(AutosawIcfRegistration.MACHINE_ICF_PRESS_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, IcfPressEntity press) { press.tick(); }

    /** {@code TileEntityICFPress.updateEntity}, server side. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        retypeTank(this.tanks[0], SLOT_ID_LEFT);
        retypeTank(this.tanks[1], SLOT_ID_RIGHT);

        Item muon = muonItem();
        if (this.muon <= 0 && muon != null && !this.items.get(SLOT_MUON_IN).isEmpty()
                && this.items.get(SLOT_MUON_IN).is(muon)) {
            ItemStack container = this.items.get(SLOT_MUON_IN).getCraftingRemainingItem();
            boolean canStore = false;

            if (container.isEmpty()) {
                canStore = true;
            } else if (this.items.get(SLOT_MUON_OUT).isEmpty()) {
                this.items.set(SLOT_MUON_OUT, container.copy());
                canStore = true;
            } else if (this.items.get(SLOT_MUON_OUT).getItem() == container.getItem()
                    && this.items.get(SLOT_MUON_OUT).getDamageValue() == container.getDamageValue()
                    && this.items.get(SLOT_MUON_OUT).getCount() < this.items.get(SLOT_MUON_OUT).getMaxStackSize()) {
                this.items.get(SLOT_MUON_OUT).grow(1);
                canStore = true;
            }

            if (canStore) {
                this.muon = MAX_MUON;
                this.items.get(SLOT_MUON_IN).shrink(1);
                if (this.items.get(SLOT_MUON_IN).isEmpty()) this.items.set(SLOT_MUON_IN, ItemStack.EMPTY);
                this.setChanged();
            }
        }

        this.press();
    }

    /** {@code FluidTank.setType(slot, slots)}: an identifier in the slot retypes the tank in place. */
    private void retypeTank(HbmFluidTank tank, int slot) {
        ItemStack stack = this.items.get(slot);
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemFluidIdentifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(stack);
        if (tank.getTankType() == type) return;
        tank.setTankType(type);
        this.setChanged();
    }

    /** {@code TileEntityICFPress.press}. */
    public void press() {
        Item emptyPellet = emptyPelletItem();
        if (emptyPellet == null || this.items.get(SLOT_PELLET_IN).isEmpty() || !this.items.get(SLOT_PELLET_IN).is(emptyPellet)) return;
        if (!this.items.get(SLOT_PELLET_OUT).isEmpty()) return;

        IcfFuel fuel1 = getFuel(this.tanks[0], this.items.get(SLOT_FUEL_LEFT), 0);
        IcfFuel fuel2 = getFuel(this.tanks[1], this.items.get(SLOT_FUEL_RIGHT), 1);

        if (fuel1 == null || fuel2 == null || fuel1 == fuel2) return;

        this.items.set(SLOT_PELLET_OUT, IcfPelletItem.setup(fuel1, fuel2, this.muon > 0));
        if (this.muon > 0) this.muon--;

        this.items.get(SLOT_PELLET_IN).shrink(1);
        if (this.items.get(SLOT_PELLET_IN).isEmpty()) this.items.set(SLOT_PELLET_IN, ItemStack.EMPTY);
        if (this.usedFluid[0]) this.tanks[0].setFill(this.tanks[0].getFill() - FUEL_PER_OPERATION);
        else this.consumeItem(SLOT_FUEL_LEFT);
        if (this.usedFluid[1]) this.tanks[1].setFill(this.tanks[1].getFill() - FUEL_PER_OPERATION);
        else this.consumeItem(SLOT_FUEL_RIGHT);

        this.setChanged();
    }

    private void consumeItem(int slot) {
        this.items.get(slot).shrink(1);
        if (this.items.get(slot).isEmpty()) this.items.set(slot, ItemStack.EMPTY);
    }

    /**
     * {@code TileEntityICFPress.getFuel}: a tank with at least 1,000 mB of a mapped fluid wins over
     * the item slot; otherwise the slot must hold one mapped material.
     */
    public IcfFuel getFuel(HbmFluidTank tank, ItemStack slot, int index) {
        this.usedFluid[index] = false;
        if (tank.getFill() >= FUEL_PER_OPERATION) {
            IcfFuel fluid = IcfFuel.fromFluid(tank.getTankType());
            if (fluid != null) {
                this.usedFluid[index] = true;
                return fluid;
            }
        }
        return IcfFuel.fromItem(slot);
    }

    /** Whether the tank side of one fuel slot is used up by the last {@link #getFuel} call. */
    public boolean usedFluid(int index) { return this.usedFluid[index]; }

    private int fuelId(int slot) {
        IcfFuel fuel = IcfFuel.fromItem(this.items.get(slot));
        return fuel == null ? -1 : fuel.ordinal();
    }

    public static Item emptyPelletItem() { return MissingItems2Registration.item("icf_pellet_empty"); }

    public static Item muonItem() { return MissingItems2Registration.item("particle_muon"); }

    public ContainerData data() { return this.data; }

    /// INVENTORY AND MENU ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machineICFPress"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new IcfPressMenu(id, inventory, this, this.data, this.worldPosition);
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

    /** {@code isItemValidForSlot}. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        Item emptyPellet = emptyPelletItem();
        Item muon = muonItem();
        if (emptyPellet != null && stack.is(emptyPellet)) return slot == SLOT_PELLET_IN;
        if (muon != null && stack.is(muon)) return slot == SLOT_MUON_IN;
        return slot == SLOT_FUEL_LEFT || slot == SLOT_FUEL_RIGHT;
    }

    @Override public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN || side == Direction.UP ? TOP_BOTTOM : SIDES;
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return this.canPlaceItem(slot, stack);
    }

    /** {@code canExtractItem}: only the filled pellet and the empty muon capsule. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == SLOT_PELLET_OUT || slot == SLOT_MUON_OUT;
    }

    /// FLUID NETWORK ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return this.tanks; }
    @Override public boolean canConnect(HbmFluid type, @Nullable Direction side) {
        for (HbmFluidTank tank : this.tanks) if (tank.getTankType() == type) return true;
        return false;
    }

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
        this.tanks[0].readFromNBT(tag, "t0");
        this.tanks[1].readFromNBT(tag, "t1");
        this.muon = tag.getByte("muon");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        this.tanks[0].writeToNBT(tag, "t0");
        this.tanks[1].writeToNBT(tag, "t1");
        tag.putByte("muon", (byte) this.muon);
    }
}
