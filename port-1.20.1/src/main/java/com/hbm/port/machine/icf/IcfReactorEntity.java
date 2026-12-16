package com.hbm.port.machine.icf;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FT_Heatable;
import com.hbm.port.api.fluid.trait.FT_Heatable.HeatingStep;
import com.hbm.port.api.fluid.trait.FT_Heatable.HeatingType;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.autosawicf.AutosawIcfRegistration;
import com.hbm.port.machine.autosawicf.IcfPelletItem;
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
 * Port of {@code com.hbm.tileentity.machine.TileEntityICF}.
 *
 * <p>Values are the original ones: {@code maxHeat = 1,000,000,000,000 TU}, a 512,000 mB SODIUM
 * input tank, a 512,000 mB SODIUM_HOT output tank, a 24,000 mB STELLAR_FLUX tank, twelve slots
 * (0-4 pellet input, 5 active pellet, 6-10 depleted output, 11 fluid identifier) and the exact
 * {@code PORT_Y}/{@code NEG_Y}/four lateral fluid ports.</p>
 *
 * <p>The reaction is the original one: a pellet in slot 5 fuses only when
 * {@code ItemICFPellet.getFusingDifficulty(pellet) <= laser}; the laser is added to the pellet's
 * depletion counter and the released heat is {@code laser * reactionMult(type1) *
 * reactionMult(type2)}. A pellet whose depletion reaches its maximum becomes
 * {@code icf_pellet_depleted}. Without a fusion the core gains {@code laser * 0.25} heat instead.
 * Each tick the sodium first step (400 TU per 1 mB, ICF efficiency 3) converts heat into hot
 * sodium at 25% of the heat per tick, then the heat decays by 0.999 and is capped at
 * {@code maxHeat}.</p>
 *
 * <p>The original satellite ray report, the aux particle packet and the client reddust particles
 * are not ported. {@code laser} and {@code maxLaser} are transient, exactly like the original,
 * which saves only {@code heat}, the three tanks and the items.</p>
 */
public class IcfReactorEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IFluidCopiable{
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 7.5, worldPosition.getY(), worldPosition.getZ() - 7.5,
                worldPosition.getX() + 9.5, worldPosition.getY() + 5.5, worldPosition.getZ() + 9.5);
    }

    /** {@code TileEntityICF.maxHeat}. */
    public static final long MAX_HEAT = 1_000_000_000_000L;
    public static final int SODIUM_CAPACITY = 512_000;
    public static final int HOT_SODIUM_CAPACITY = 512_000;
    public static final int STELLAR_FLUX_CAPACITY = 24_000;
    public static final int INVENTORY_SIZE = 12;
    public static final int SLOT_PELLET_FIRST = 0;
    public static final int SLOT_PELLET_LAST = 4;
    public static final int SLOT_ACTIVE = 5;
    public static final int SLOT_OUTPUT_FIRST = 6;
    public static final int SLOT_OUTPUT_LAST = 10;
    public static final int SLOT_FLUID_ID = 11;
    public static final int[] IO_SLOTS = {0, 1, 2, 3, 4, 6, 7, 8, 9, 10};

    public static final int DATA_LASER_0 = 0;
    public static final int DATA_LASER_1 = 1;
    public static final int DATA_LASER_2 = 2;
    public static final int DATA_MAX_LASER_0 = 3;
    public static final int DATA_MAX_LASER_1 = 4;
    public static final int DATA_MAX_LASER_2 = 5;
    public static final int DATA_HEAT_0 = 6;
    public static final int DATA_HEAT_1 = 7;
    public static final int DATA_HEAT_2 = 8;
    public static final int DATA_TANK0_FILL_0 = 9;
    public static final int DATA_TANK0_FILL_1 = 10;
    public static final int DATA_TANK0_TYPE = 11;
    public static final int DATA_TANK1_FILL_0 = 12;
    public static final int DATA_TANK1_FILL_1 = 13;
    public static final int DATA_TANK1_TYPE = 14;
    public static final int DATA_TANK2_FILL_0 = 15;
    public static final int DATA_TANK2_FILL_1 = 16;
    public static final int DATA_TANK2_TYPE = 17;
    public static final int DATA_HEATUP_0 = 18;
    public static final int DATA_HEATUP_1 = 19;
    public static final int DATA_HEATUP_2 = 20;
    public static final int DATA_CONSUMPTION = 21;
    public static final int DATA_OUTPUT = 22;
    public static final int DATA_COUNT = 23;

    /** {@code TileEntityICF.laser}: heat delivered by the laser controller this tick. */
    public long laser;
    /** {@code TileEntityICF.maxLaser}: the controller's capacity while firing. */
    public long maxLaser;
    /** {@code TileEntityICF.heat}. */
    public long heat;
    /** {@code TileEntityICF.heatup}: heat released by the pellet in the current tick. */
    public long heatup;
    /** mB of sodium consumed in the current tick. */
    public int consumption;
    /** mB of hot sodium produced in the current tick. */
    public int output;

    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.SODIUM, SODIUM_CAPACITY),
            new HbmFluidTank(HbmFluids.SODIUM_HOT, HOT_SODIUM_CAPACITY),
            new HbmFluidTank(HbmFluids.STELLAR_FLUX, STELLAR_FLUX_CAPACITY)
    };
    private final HbmFluidTank[] sendingTanks = {this.tanks[1], this.tanks[2]};
    private final HbmFluidTank[] receivingTanks = {this.tanks[0]};

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_LASER_0 -> word(laser, 0);
                case DATA_LASER_1 -> word(laser, 1);
                case DATA_LASER_2 -> word(laser, 2);
                case DATA_MAX_LASER_0 -> word(maxLaser, 0);
                case DATA_MAX_LASER_1 -> word(maxLaser, 1);
                case DATA_MAX_LASER_2 -> word(maxLaser, 2);
                case DATA_HEAT_0 -> word(heat, 0);
                case DATA_HEAT_1 -> word(heat, 1);
                case DATA_HEAT_2 -> word(heat, 2);
                case DATA_TANK0_FILL_0 -> tanks[0].getFill() & 0xFFFF;
                case DATA_TANK0_FILL_1 -> (tanks[0].getFill() >>> 16) & 0xFFFF;
                case DATA_TANK0_TYPE -> tanks[0].getTankType().getId();
                case DATA_TANK1_FILL_0 -> tanks[1].getFill() & 0xFFFF;
                case DATA_TANK1_FILL_1 -> (tanks[1].getFill() >>> 16) & 0xFFFF;
                case DATA_TANK1_TYPE -> tanks[1].getTankType().getId();
                case DATA_TANK2_FILL_0 -> tanks[2].getFill() & 0xFFFF;
                case DATA_TANK2_FILL_1 -> (tanks[2].getFill() >>> 16) & 0xFFFF;
                case DATA_TANK2_TYPE -> tanks[2].getTankType().getId();
                case DATA_HEATUP_0 -> word(heatup, 0);
                case DATA_HEATUP_1 -> word(heatup, 1);
                case DATA_HEATUP_2 -> word(heatup, 2);
                case DATA_CONSUMPTION -> consumption;
                case DATA_OUTPUT -> output;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public IcfReactorEntity(BlockPos pos, BlockState state) {
        super(IcfRegistration.ICF_ENTITY.get(), pos, state);
    }

    private static int word(long value, int index) {
        return (int) ((value >>> (16 * index)) & 0xFFFF);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, IcfReactorEntity reactor) {
        reactor.tick();
    }

    /** {@code TileEntityICF.updateEntity}, server side, without the satellite/particle hooks. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        long heatBefore = this.heat;
        int fill0 = this.tanks[0].getFill();
        int fill1 = this.tanks[1].getFill();
        int fill2 = this.tanks[2].getFill();
        int type0 = this.tanks[0].getTankType().getId();
        int type1 = this.tanks[1].getTankType().getId();

        this.applyIdentifierSlot();

        boolean markDirty = false;
        Item depleted = depletedPellet();
        ItemStack active = this.items.get(SLOT_ACTIVE);

        // Eject a depleted pellet into the first free output slot.
        if (!active.isEmpty() && depleted != null && active.is(depleted)) {
            for (int i = SLOT_OUTPUT_FIRST; i <= SLOT_OUTPUT_LAST; i++) {
                if (this.items.get(i).isEmpty()) {
                    this.items.set(i, active.copy());
                    this.items.set(SLOT_ACTIVE, ItemStack.EMPTY);
                    markDirty = true;
                    active = ItemStack.EMPTY;
                    break;
                }
            }
        }

        // Insert a fresh pellet from one of the five input slots.
        if (active.isEmpty()) {
            for (int i = SLOT_PELLET_FIRST; i <= SLOT_PELLET_LAST; i++) {
                ItemStack stack = this.items.get(i);
                if (!stack.isEmpty() && stack.is(AutosawIcfRegistration.ICF_PELLET.get())) {
                    this.items.set(SLOT_ACTIVE, stack.copy());
                    this.items.set(i, ItemStack.EMPTY);
                    markDirty = true;
                    active = this.items.get(SLOT_ACTIVE);
                    break;
                }
            }
        }

        this.heatup = 0L;
        if (!active.isEmpty() && active.is(AutosawIcfRegistration.ICF_PELLET.get())) {
            if (IcfPelletItem.getFusingDifficulty(active) <= this.laser) {
                this.heatup = IcfPelletItem.react(active, this.laser);
                this.heat += this.heatup;

                if (IcfPelletItem.getDepletion(active) >= IcfPelletItem.getMaxDepletion(active)) {
                    this.items.set(SLOT_ACTIVE, depleted == null ? ItemStack.EMPTY : new ItemStack(depleted));
                    markDirty = true;
                }

                int stellarFlux = (int) Math.ceil(this.heat * 10D / (double) MAX_HEAT);
                this.tanks[2].setFill(this.tanks[2].getFill() + stellarFlux);
            }
        }

        if (this.heatup == 0L) {
            this.heat = (long) (this.heat + this.laser * 0.25D);
        }

        this.consumption = 0;
        this.output = 0;

        FT_Heatable trait = this.tanks[0].getTankType().getTrait(FT_Heatable.class);
        HeatingStep step = trait == null ? null : trait.getFirstStep();
        if (step != null && step.amountReq > 0 && step.amountProduced > 0 && step.heatReq > 0) {
            this.tanks[1].setTankType(step.typeProduced);

            int coolingCycles = this.tanks[0].getFill() / step.amountReq;
            int heatingCycles = (this.tanks[1].getMaxFill() - this.tanks[1].getFill()) / step.amountProduced;
            int heatCycles = (int) Math.min(this.heat / 4D / step.heatReq * trait.getEfficiency(HeatingType.ICF),
                    this.heat / (double) step.heatReq);
            int cycles = Math.min(coolingCycles, Math.min(heatingCycles, heatCycles));

            if (cycles > 0) {
                this.tanks[0].setFill(this.tanks[0].getFill() - step.amountReq * cycles);
                this.tanks[1].setFill(this.tanks[1].getFill() + step.amountProduced * cycles);
                this.heat -= (long) step.heatReq * cycles;
                this.consumption = step.amountReq * cycles;
                this.output = step.amountProduced * cycles;
            }
        }

        this.heat = (long) (this.heat * 0.999D);
        if (this.heat > MAX_HEAT) this.heat = MAX_HEAT;

        if (markDirty || this.heat != heatBefore || this.tanks[0].getFill() != fill0
                || this.tanks[1].getFill() != fill1 || this.tanks[2].getFill() != fill2
                || this.tanks[0].getTankType().getId() != type0 || this.tanks[1].getTankType().getId() != type1) {
            this.setChanged();
        }

        this.laser = 0L;
        this.maxLaser = 0L;
    }

    /** {@code tanks[0].setType(11, slots)}: a fluid identifier retypes the sodium input tank. */
    private void applyIdentifierSlot() {
        ItemStack identifier = this.items.get(SLOT_FLUID_ID);
        if (identifier.isEmpty() || !(identifier.getItem() instanceof ItemFluidIdentifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(identifier);
        if (this.tanks[0].getTankType() != type) this.tanks[0].setTankType(type);
    }

    @Nullable
    private static Item depletedPellet() {
        return MissingItems2Registration.item("icf_pellet_depleted");
    }

    /// MENU, INVENTORY AND SIDED ACCESS ///

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm.machineICF");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new IcfMenu(id, inventory, this, this.data);
    }

    public ContainerData data() {
        return this.data;
    }

    @Override
    public int getContainerSize() {
        return this.items.size();
    }

    @Override
    public boolean isEmpty() {
        return this.items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return this.items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(this.items, slot, count);
        if (!result.isEmpty()) this.setChanged();
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(this.items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) stack.setCount(this.getMaxStackSize());
        this.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        this.items.clear();
        this.setChanged();
    }

    /** {@code getAccessibleSlotsFromSide}: the five inputs and the five outputs. */
    @Override
    public int[] getSlotsForFace(Direction side) {
        return IO_SLOTS.clone();
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return slot < SLOT_ACTIVE && stack.is(AutosawIcfRegistration.ICF_PELLET.get());
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot > SLOT_ACTIVE;
    }

    /// FLUID NETWORK ///

    @Override
    public HbmFluidTank[] getAllTanks() {
        return this.tanks;
    }

    @Override
    public HbmFluidTank[] getSendingTanks() {
        return this.sendingTanks;
    }

    @Override
    public HbmFluidTank[] getReceivingTanks() {
        return this.receivingTanks;
    }

    @Override
    public boolean isLoaded() {
        return this.loaded && !this.isRemoved() && this.level != null;
    }

    @Override
    public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    @Override
    public void setRemoved() {
        this.loaded = false;
        super.setRemoved();
    }

    /// NBT ///

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.heat = tag.getLong("heat");
        for (int i = 0; i < 3; i++) this.tanks[i].readFromNBT(tag, "t" + i);
        this.loaded = true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("heat", this.heat);
        for (int i = 0; i < 3; i++) this.tanks[i].writeToNBT(tag, "t" + i);
    }
}
