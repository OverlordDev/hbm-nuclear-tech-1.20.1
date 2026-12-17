package com.hbm.port.machine.annihilator;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.api.fluid.trait.FluidTrait;
import com.hbm.port.api.fluid.trait.FluidTrait.FluidReleaseType;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.radiation.RadiationData;
import com.hbm.port.radiation.source.HazardRegistry;
import java.math.BigInteger;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineAnnihilator}.
 *
 * <p>The original machine has no energy buffer: it is an inventory/fluid sink. Slot 0 is voided
 * every tick, the 2,500,000 mB tank is emptied every tick, and both feed a named pool of
 * {@link BigInteger} counters. Slot 8 selects what the monitor shows, slot 9 consumes one item as a
 * payout request and slot 10 receives a milestone payout; slots 2..7 receive the automatic
 * payouts. Those payouts come from the 528 milestone table, which the port keeps empty, so normal
 * play only fills the pool and the monitor, exactly like a non-528 1.7.10 game.</p>
 *
 * <p>The original {@code ParticleUtil.spawnGasFlame} and {@code hbm:weapon.flamethrowerShoot} on a
 * successful burn are cosmetic and are not reproduced.</p>
 */
public class AnnihilatorEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardReceiver {
    /** The model reaches outside the core cell. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    public static final int INVENTORY_SIZE = 11;
    public static final int SLOT_TRASH = 0;
    public static final int SLOT_FLUID_ID = 1;
    public static final int SLOT_OUTPUT = 2;
    public static final int SLOT_OUTPUT_END = 7;
    public static final int SLOT_MONITOR = 8;
    public static final int SLOT_REQUEST = 9;
    public static final int SLOT_PAYOUT = 10;
    public static final int TANK_CAPACITY = 2_500_000;
    private static final int[] ACCESS = {0, 2, 3, 4, 5, 6, 7};

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    /** {@code FluidTank(Fluids.NONE, 2_500_000)}; the prefix in NBT is {@code t}. */
    public final HbmFluidTank tank = new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY);
    /** {@code TileEntityMachineAnnihilator.pool}, {@code "Recycling"} by default. */
    public String pool = "Recycling";
    public BigInteger monitorBigInt = BigInteger.ZERO;

    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);

    public AnnihilatorEntity(BlockPos pos, BlockState state) {
        super(AnnihilatorRegistration.MACHINE_ANNIHILATOR_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AnnihilatorEntity annihilator) {
        annihilator.tick();
    }

    /** {@code TileEntityMachineAnnihilator.updateEntity}, server side, minus particles and sound. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;

        this.setTankType();

        if (this.pool != null && !this.pool.isEmpty()) {
            AnnihilatorSavedData data = AnnihilatorSavedData.get(this.level);
            boolean didSomething = false;

            ItemStack trash = this.items.get(SLOT_TRASH);
            if (!trash.isEmpty()) {
                this.onDestroy(trash);
                this.tryAddPayout(data.pushToPool(this.pool, trash, false));
                this.items.set(SLOT_TRASH, ItemStack.EMPTY);
                this.setChanged();
                didSomething = true;
            }

            if (this.tank.getFill() > 0) {
                Direction facing = this.facing();
                FluidTrait.onRelease(this.level, this.chimney(facing), this.tank.getTankType(), FluidReleaseType.BURN,
                        this.tank.getFill() * 2);
                this.tryAddPayout(data.pushToPool(this.pool, this.tank.getTankType(), this.tank.getFill(), false));
                this.tank.setFill(0);
                this.setChanged();
                didSomething = true;
            }

            if (didSomething) this.setChanged();

            ItemStack monitorSlot = this.items.get(SLOT_MONITOR);
            if (!monitorSlot.isEmpty()) {
                if (monitorSlot.getItem() instanceof ItemFluidIdentifier) {
                    this.monitor(data, ItemFluidIdentifier.getPrimary(monitorSlot));
                } else {
                    this.monitor(data, new AnnihilatorSavedData.StackKey(monitorSlot.getItem(), monitorSlot.getDamageValue()));
                }
            }

            ItemStack request = this.items.get(SLOT_REQUEST);
            if (!request.isEmpty()) {
                ItemStack single = request.copy();
                single.setCount(1);
                this.onDestroy(single);
                ItemStack payout = data.pushToPool(this.pool, single, true);
                this.removeItem(SLOT_REQUEST, 1);
                if (!payout.isEmpty()) {
                    ItemStack output = this.items.get(SLOT_PAYOUT);
                    if (output.isEmpty()) {
                        this.items.set(SLOT_PAYOUT, payout);
                    } else if (output.is(payout.getItem()) && output.getDamageValue() == payout.getDamageValue()
                            && ItemStack.isSameItemSameTags(output, payout)
                            && output.getMaxStackSize() >= output.getCount() + payout.getCount()) {
                        output.grow(payout.getCount());
                    }
                }
            }
        }

        // networkPackNT(25): the pool name and the monitor value are what the GUI needs.
        if (this.level.getGameTime() % 25L == 0L) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** {@code tank.setType(1, slots)}. */
    private void setTankType() {
        ItemStack identifier = this.items.get(SLOT_FLUID_ID);
        if (identifier.isEmpty() || !(identifier.getItem() instanceof ItemFluidIdentifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(identifier);
        if (this.tank.getTankType() == type) return;
        this.tank.setTankType(type);
        this.tank.setFill(0);
    }

    /** {@code onDestroy}: radioactive input adds up to 1,000 RAD to the chimney's chunk. */
    public void onDestroy(ItemStack stack) {
        float radiation = HazardRegistry.getRadiation(stack);
        if (radiation > 0F && this.level != null) {
            BlockPos chimney = this.chimney(this.facing());
            RadiationData.increment(this.level, chimney.getX(), chimney.getY(), chimney.getZ(),
                    Math.min(radiation * 5F, 1_000F));
        }
    }

    /** {@code monitor}: the pool's counter for the selected item/fluid/shape. */
    public void monitor(AnnihilatorSavedData data, Object type) {
        AnnihilatorSavedData.Pool instance = data.pools.get(this.pool);
        if (instance != null) {
            this.monitorBigInt = instance.count(type);
        } else {
            this.monitorBigInt = BigInteger.ZERO;
        }
    }

    /** {@code tryAddPayout}: merge into slots 2..7, first matching stacks then empty slots. */
    public void tryAddPayout(ItemStack payout) {
        if (payout == null || payout.isEmpty()) return;

        for (int slot = SLOT_OUTPUT; slot <= SLOT_OUTPUT_END; slot++) {
            ItemStack existing = this.items.get(slot);
            if (!existing.isEmpty() && existing.is(payout.getItem()) && existing.getDamageValue() == payout.getDamageValue()
                    && ItemStack.isSameItemSameTags(existing, payout)
                    && existing.getMaxStackSize() >= existing.getCount() + payout.getCount()) {
                existing.grow(payout.getCount());
                this.setChanged();
                return;
            }
        }

        for (int slot = SLOT_OUTPUT; slot <= SLOT_OUTPUT_END; slot++) {
            if (this.items.get(slot).isEmpty()) {
                this.items.set(slot, payout);
                this.setChanged();
                return;
            }
        }
    }

    private Direction facing() {
        BlockState state = this.getBlockState();
        return state.hasProperty(AnnihilatorBlock.FACING) ? state.getValue(AnnihilatorBlock.FACING) : Direction.NORTH;
    }

    /** {@code getPorts()}: the three original {@code TilePort} cells of the placed facing. */
    public List<AnnihilatorLayout.Port> getPorts() {
        return AnnihilatorLayout.ports(this.worldPosition, this.facing());
    }

    /** {@code xCoord - dir.offsetX * 3, yCoord + 9, zCoord - dir.offsetZ * 3} (the chimney mouth). */
    public BlockPos chimney(Direction facing) {
        return this.worldPosition.relative(facing.getOpposite(), 3).offset(0, 9, 0);
    }

    /** {@code receiveControl}: the GUI text box writes the pool name. */
    public void receiveControl(String pool) {
        if (pool != null && !pool.isEmpty()) {
            this.pool = pool;
            this.setChanged();
        }
    }

    /// INVENTORY ///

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

    /** {@code isItemValidForSlot}: trash, fluid identifier, monitor and payout request only. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_TRASH) return true;
        if (slot == SLOT_FLUID_ID && stack.getItem() instanceof ItemFluidIdentifier) return true;
        if (slot == SLOT_MONITOR) return true;
        if (slot == SLOT_REQUEST) return true;
        return false;
    }

    @Override public boolean stillValid(Player player) {
        return this.level != null && this.level.getBlockEntity(this.worldPosition) == this
                && player.distanceToSqr(this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D,
                this.worldPosition.getZ() + 0.5D) <= 144D;
    }

    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    /** {@code getAccessibleSlotsFromSide}: the trash slot and the six output slots, on every side. */
    @Override public int[] getSlotsForFace(Direction side) { return ACCESS; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return this.canPlaceItem(slot, stack); }
    /** {@code canExtractItem}: slots 2..7. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot >= SLOT_OUTPUT && slot <= SLOT_OUTPUT_END; }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.annihilator"); }
    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new AnnihilatorMenu(id, inventory, this);
    }

    /// FLUID ///

    @Override public HbmFluidTank[] getAllTanks() { return new HbmFluidTank[]{this.tank}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tank}; }
    @Override public boolean isLoaded() { return !this.isRemoved() && this.level != null; }

    /// NBT ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        OriginalItemNbt.read(tag, this.items);
        this.tank.readFromNBT(tag, "t");
        this.pool = tag.getString("pool");
        if (tag.contains("monitor")) this.monitorBigInt = new BigInteger(tag.getByteArray("monitor"));
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        OriginalItemNbt.write(tag, this.items);
        this.tank.writeToNBT(tag, "t");
        tag.putString("pool", this.pool == null ? "" : this.pool);
        tag.putByteArray("monitor", this.monitorBigInt.toByteArray());
    }

    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        tag.putByteArray("monitor", this.monitorBigInt.toByteArray());
        return tag;
    }

    /// CAPABILITIES ///

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!this.remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) {
            return this.handlers[side == Direction.UP ? 0 : side == Direction.DOWN ? 1 : 2].cast();
        }
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        this.handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<IItemHandlerModifiable> handler : this.handlers) handler.invalidate();
    }
}
