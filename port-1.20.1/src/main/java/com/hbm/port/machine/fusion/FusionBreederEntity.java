package com.hbm.port.machine.fusion;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.rbmk.RbmkOutgasserRecipes;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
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
 * Port of {@code TileEntityFusionBreeder}.
 *
 * <p>All values are the original ones: a capacity of 10,000 flux, two 16,000 mB tanks, three slots
 * (fluid identifier, input, output), the solid {@code OutgasserRecipes} branch and the liquid
 * {@code FluidBreederRecipes} branch, an input and an output tank that take part in the fluid
 * network, and the {@code receivesFusionPower() == false} neutron-only receiver contract. Flux
 * arrives through {@link #receiveFusionPower} and is accumulated in whole ticks; one operation
 * completes when the accumulated flux is strictly greater than the capacity, exactly like the
 * original {@code progress > capacity} check.</p>
 *
 * <p>The original solid branch special-cases {@code meteorite_sword_irradiated}, which the port
 * does not have, so that case is omitted. The outgasser table is the existing port table
 * ({@link RbmkOutgasserRecipes}: the three thorium-232 forms and the vanilla potato); the liquid
 * table ({@link FusionBreederRecipes}) resolves its three original entries because SYNGAS and
 * REFORMGAS are registered fluid types.</p>
 */
public class FusionBreederEntity extends BlockEntity implements WorldlyContainer, IFluidStandardTransceiver,
        IFusionPowerReceiver, net.minecraft.world.MenuProvider {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 2, worldPosition.getY(), worldPosition.getZ() - 2,
                worldPosition.getX() + 3, worldPosition.getY() + 4, worldPosition.getZ() + 3);
    }

    /** {@code TileEntityFusionBreeder.capacity}. */
    public static final double CAPACITY = 10_000D;
    /** {@code new FluidTank(Fluids.NONE, 16_000)}, both tanks. */
    public static final int TANK_CAPACITY = 16_000;
    public static final int INVENTORY_SIZE = 3;
    public static final int SLOT_IDENTIFIER = 0;
    public static final int SLOT_INPUT = 1;
    public static final int SLOT_OUTPUT = 2;
    /** {@code TileEntityMachineBase.getUseRange()}. */
    public static final double USE_RANGE = 12D;

    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY)
    };

    public double neutronEnergy;
    public double neutronEnergySync;
    public double progress;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (index >= Fusion2Data.BR_NEUTRON && index < Fusion2Data.BR_NEUTRON + 5) {
                return FusionData.word(Double.doubleToLongBits(neutronEnergySync), index - Fusion2Data.BR_NEUTRON);
            }
            if (index >= Fusion2Data.BR_PROGRESS && index < Fusion2Data.BR_PROGRESS + 5) {
                return FusionData.word(Double.doubleToLongBits(progress), index - Fusion2Data.BR_PROGRESS);
            }
            return switch (index) {
                case Fusion2Data.BR_TANK0_FILL -> FusionData.word(tanks[0].getFill(), 0);
                case Fusion2Data.BR_TANK0_FILL + 1 -> FusionData.word(tanks[0].getFill(), 1);
                case Fusion2Data.BR_TANK0_TYPE -> tanks[0].getTankType().getId();
                case Fusion2Data.BR_TANK1_FILL -> FusionData.word(tanks[1].getFill(), 0);
                case Fusion2Data.BR_TANK1_FILL + 1 -> FusionData.word(tanks[1].getFill(), 1);
                case Fusion2Data.BR_TANK1_TYPE -> tanks[1].getTankType().getId();
                default -> 0;
            };
        }

        @Override public void set(int index, int value) { }

        @Override public int getCount() { return Fusion2Data.BREEDER_COUNT; }
    };

    public FusionBreederEntity(BlockPos pos, BlockState state) {
        super(FusionStage2Registration.FUSION_BREEDER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FusionBreederEntity breeder) {
        breeder.tick();
    }

    public ContainerData data() { return this.data; }

    /** {@code TileEntityFusionBreeder.updateEntity}, server side, minus ports and sync packets. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        ServerLevel server = (ServerLevel) this.level;
        this.loaded = true;

        this.applyFluidIdentifier();

        if (!this.canProcessSolid() && !this.canProcessLiquid()) this.progress = 0D;

        // because tile updates may happen in any order and the value that needs
        // to be synced needs to persist until the next tick due to the batched packets
        this.neutronEnergySync = this.neutronEnergy;

        BlockPos node = FusionMachineBlock.rearNode(this.worldPosition, this.getBlockState());
        Direction dir = FusionMachineBlock.facing(this.getBlockState()).getOpposite();
        FusionNodes.getOrCreate(server, FusionNodes.Kind.PLASMA, node, dir);
        FusionNodes.addReceiver(server, FusionNodes.Kind.PLASMA, node, this);

        this.neutronEnergy = 0D;
    }

    /** {@code tanks[0].setType(0, slots)}: the identifier in slot 0 retypes the input tank. */
    protected void applyFluidIdentifier() {
        ItemStack identifier = this.items.get(SLOT_IDENTIFIER);
        if (identifier.isEmpty() || !(identifier.getItem() instanceof ItemFluidIdentifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(identifier);
        if (type != HbmFluids.NONE) this.tanks[0].setTankType(type);
    }

    /// PROCESSING ///

    public boolean canProcessSolid() {
        if (this.items.get(SLOT_INPUT).isEmpty()) return false;
        if (this.items.get(SLOT_INPUT).is(
                com.hbm.port.item.miscitems.MiscItemsRegistration.item("meteorite_sword_irradiated"))
                && this.items.get(SLOT_OUTPUT).isEmpty()) return true;
        RbmkOutgasserRecipes.Recipe output = RbmkOutgasserRecipes.getOutput(this.items.get(SLOT_INPUT));
        if (output == null) return false;

        if (output.fluidOutput() != null) {
            if (this.tanks[1].getTankType() != output.fluidOutput() && this.tanks[1].getFill() > 0) return false;
            this.tanks[1].setTankType(output.fluidOutput());
            if (this.tanks[1].getFill() + output.fluidAmount() > this.tanks[1].getMaxFill()) return false;
        }

        ItemStack out = output.solidOutput();
        if (out == null || out.isEmpty()) return true;
        if (this.items.get(SLOT_OUTPUT).isEmpty()) return true;

        ItemStack current = this.items.get(SLOT_OUTPUT);
        return ItemStack.isSameItemSameTags(current, out)
                && current.getCount() + out.getCount() <= current.getMaxStackSize();
    }

    public boolean canProcessLiquid() {
        FusionBreederRecipes.Recipe output = FusionBreederRecipes.getOutput(this.tanks[0].getTankType());
        if (output == null) return false;
        if (this.tanks[0].getFill() < output.inputAmount()) return false;
        if (this.tanks[1].getTankType() != output.output() && this.tanks[1].getFill() > 0) return false;
        this.tanks[1].setTankType(output.output());
        return this.tanks[1].getFill() + output.outputAmount() <= this.tanks[1].getMaxFill();
    }

    private void processSolid() {
        if (this.items.get(SLOT_INPUT).is(
                com.hbm.port.item.miscitems.MiscItemsRegistration.item("meteorite_sword_irradiated"))) {
            this.removeItem(SLOT_INPUT, 1);
            this.items.set(SLOT_OUTPUT, new ItemStack(
                    com.hbm.port.item.miscitems.MiscItemsRegistration.item("meteorite_sword_fused")));
            this.progress = 0D;
            return;
        }
        RbmkOutgasserRecipes.Recipe output = RbmkOutgasserRecipes.getOutput(this.items.get(SLOT_INPUT));
        this.removeItem(SLOT_INPUT, 1);
        this.progress = 0D;
        if (output == null) return;

        if (output.fluidOutput() != null) {
            this.tanks[1].setFill(this.tanks[1].getFill() + output.fluidAmount());
        }

        ItemStack out = output.solidOutput();
        if (out == null || out.isEmpty()) return;
        ItemStack current = this.items.get(SLOT_OUTPUT);
        if (current.isEmpty()) this.items.set(SLOT_OUTPUT, out.copy());
        else current.grow(out.getCount());
    }

    private void processLiquid() {
        FusionBreederRecipes.Recipe output = FusionBreederRecipes.getOutput(this.tanks[0].getTankType());
        if (output == null) return;
        this.tanks[0].setFill(this.tanks[0].getFill() - output.inputAmount());
        this.tanks[1].setFill(this.tanks[1].getFill() + output.outputAmount());
    }

    public void doProgress() {
        if (this.canProcessSolid()) {
            this.progress += this.neutronEnergy;
            if (this.progress > CAPACITY) {
                this.processSolid();
                this.progress = 0D;
                this.setChanged();
            }
        } else if (this.canProcessLiquid()) {
            this.progress += this.neutronEnergy;
            if (this.progress > CAPACITY) {
                this.processLiquid();
                this.progress = 0D;
                this.setChanged();
            }
        } else {
            this.progress = 0D;
        }
    }

    /// FUSION NETWORK ///

    /** {@code receivesFusionPower() == false}: the breeder only uses the neutron flux. */
    @Override public boolean receivesFusionPower() { return false; }

    @Override
    public void receiveFusionPower(long fusionPower, double neutronPower, float r, float g, float b) {
        this.neutronEnergy = neutronPower;
        this.doProgress();
    }

    /// INVENTORY ///

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm.fusion_breeder");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new FusionBreederMenu(id, inventory, this, this.data);
    }

    @Override public int getContainerSize() { return INVENTORY_SIZE; }
    @Override public boolean isEmpty() { return this.items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return this.items.get(slot); }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(this.items, slot, count);
        if (!result.isEmpty()) this.setChanged();
        return result;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(this.items, slot); }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) stack.setCount(this.getMaxStackSize());
        this.setChanged();
    }

    /** {@code isItemValidForSlot}: slot 0 takes identifiers, slot 1 takes outgasser inputs. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_IDENTIFIER) return stack.getItem() instanceof ItemFluidIdentifier;
        if (slot == SLOT_INPUT) return RbmkOutgasserRecipes.getOutput(stack) != null;
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        if (this.level == null || this.level.getBlockEntity(this.worldPosition) != this) return false;
        return player.distanceToSqr(this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D,
                this.worldPosition.getZ() + 0.5D) <= USE_RANGE * USE_RANGE;
    }

    @Override public void clearContent() { this.items.clear(); this.setChanged(); }
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_INPUT, SLOT_OUTPUT}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return slot == SLOT_INPUT && this.canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == SLOT_OUTPUT; }

    /// FLUID NETWORK ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0]}; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[1]}; }
    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() { this.loaded = false; super.onChunkUnloaded(); }
    @Override public void setRemoved() { this.loaded = false; super.setRemoved(); }

    /// NBT AND SYNC ///

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.progress = tag.getDouble("progress");
        this.tanks[0].readFromNBT(tag, "t0");
        this.tanks[1].readFromNBT(tag, "t1");
        this.loaded = true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putDouble("progress", this.progress);
        this.tanks[0].writeToNBT(tag, "t0");
        this.tanks[1].writeToNBT(tag, "t1");
    }

    @Override
    public CompoundTag getUpdateTag() {
        return this.saveWithoutMetadata();
    }

    @Nullable
    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
}
