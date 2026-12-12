package com.hbm.port.machine.rbmk;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardSender;
import com.hbm.port.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.rbmk.TileEntityRBMKOutgasser}: two slots (input,
 * output), a 64,000 mB TRITIUM tank and 10,000 units of irradiation progress. Incoming flux is
 * multiplied by {@code min(1 - fluxRatio * 0.8, 1)} and by the outgasser dial; the accumulated
 * progress is consumed when it passes 10,000.
 */
public class RbmkOutgasserEntity extends RbmkSlottedEntity implements IRbmkFluxReceiver, IFluidStandardSender, MenuProvider, ContainerData {
    public static final int GAS_CAPACITY = 64_000;
    public static final int DURATION = 10_000;
    public static final int DATA_COUNT = 4;
    private static final int GAS_SCALE = 1_000;

    public final HbmFluidTank gas = new HbmFluidTank(HbmFluids.TRITIUM, GAS_CAPACITY);
    public double progress;

    public RbmkOutgasserEntity(BlockPos pos, BlockState state) {
        super(RbmkAuxRegistration.RBMK_OUTGASSER_ENTITY.get(), pos, state, 2);
    }

    @Override
    public void tickColumn() {
        if (this.level instanceof ServerLevel && !this.canProcess()) this.progress = 0D;
        super.tickColumn();
    }

    /** {@code TileEntityRBMKOutgasser.receiveFlux}. */
    @Override
    public void receiveFlux(RbmkNeutronStream stream) {
        if (!this.canProcess()) return;

        double efficiency = Math.min(1D - stream.fluxRatio * 0.8D, 1D);
        this.progress += stream.fluxQuantity * efficiency * RBMKDials.getOutgasserMod(this.level);

        if (this.progress > DURATION) {
            this.process();
            this.setChanged();
        }
    }

    /** {@code TileEntityRBMKOutgasser.canProcess}. */
    public boolean canProcess() {
        ItemStack input = this.items.get(0);
        RbmkOutgasserRecipes.Recipe recipe = RbmkOutgasserRecipes.getOutput(input);
        if (recipe == null) return false;

        HbmFluid fluid = recipe.fluidOutput();
        if (fluid != null) {
            if (this.gas.getTankType() != fluid && this.gas.getFill() > 0) return false;
            this.gas.setTankType(fluid);
            if (this.gas.getFill() + recipe.fluidAmount() > this.gas.getMaxFill()) return false;
        }

        ItemStack out = recipe.solidOutput();
        if (out.isEmpty() || this.items.get(1).isEmpty()) return true;
        ItemStack current = this.items.get(1);
        return ItemStack.isSameItemSameTags(current, out)
                && current.getCount() + out.getCount() <= current.getMaxStackSize();
    }

    private void process() {
        RbmkOutgasserRecipes.Recipe recipe = RbmkOutgasserRecipes.getOutput(this.items.get(0));
        if (recipe == null) return;

        this.removeItem(0, 1);
        this.progress = 0D;

        if (recipe.fluidOutput() != null) {
            this.gas.setFill(this.gas.getFill() + recipe.fluidAmount());
        }

        ItemStack out = recipe.solidOutput().copy();
        if (!out.isEmpty()) {
            ItemStack current = this.items.get(1);
            if (current.isEmpty()) {
                this.items.set(1, out);
            } else {
                current.grow(out.getCount());
            }
        }
    }

    @Override public RbmkType getRbmkType() { return RbmkType.OUTGASSER; }
    @Override public RbmkColumnType getConsoleType() { return RbmkColumnType.OUTGASSER; }

    @Override
    public CompoundTag getNBTForConsole() {
        CompoundTag data = new CompoundTag();
        data.putInt("gas", this.gas.getFill());
        data.putInt("maxGas", this.gas.getMaxFill());
        data.putShort("type", (short) this.gas.getTankType().getId());
        data.putDouble("progress", this.progress);
        return data;
    }

    @Override public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return slot == 0 && RbmkOutgasserRecipes.getOutput(stack) != null;
    }

    @Override public boolean canExtractItem(int slot, ItemStack stack) { return slot == 1; }
    @Override public int[] getSlotsForFace(Direction side) { return new int[] { 0, 1 }; }
    @Override public HbmFluidTank[] getAllTanks() { return new HbmFluidTank[] { this.gas }; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[] { this.gas }; }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putDouble("progress", this.progress);
        this.gas.writeToNBT(tag, "gas");
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.progress = tag.getDouble("progress");
        this.gas.readFromNBT(tag, "gas");
    }

    @Override public Component getDisplayName() { return Component.translatable("container.rbmkOutgasser"); }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RbmkOutgasserMenu(id, inventory, this, this);
    }

    @Override public int getCount() { return DATA_COUNT; }

    @Override
    public int get(int index) {
        return switch (index) {
            case 0 -> (int) ((long) this.gas.getFill() * GAS_SCALE / this.gas.getMaxFill());
            case 1 -> GAS_SCALE;
            case 2 -> this.gas.getTankType().getId();
            case 3 -> (int) this.progress;
            default -> 0;
        };
    }

    @Override public void set(int index, int value) { }

    public static int gasFromScale(int scaled) {
        return (int) ((long) scaled * GAS_CAPACITY / GAS_SCALE);
    }
}
