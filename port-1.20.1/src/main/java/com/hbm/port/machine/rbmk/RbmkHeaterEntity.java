package com.hbm.port.machine.rbmk;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.fluid.trait.FT_Heatable;
import com.hbm.port.api.fluid.trait.FT_Heatable.HeatingStep;
import com.hbm.port.api.fluid.trait.FT_Heatable.HeatingType;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import net.minecraft.core.BlockPos;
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
 * Port of {@code com.hbm.tileentity.machine.rbmk.TileEntityRBMKHeater}: one fluid-identifier slot,
 * a 16,000 mB COOLANT feed tank and a 16,000 mB COOLANT_HOT output tank. Column heat is spent at
 * {@code 2,000 * heat-exchanger efficiency} TU per degree above the produced fluid's temperature,
 * exactly like the original heat-exchanger arithmetic.
 */
public class RbmkHeaterEntity extends RbmkSlottedEntity implements IFluidStandardTransceiver, MenuProvider, ContainerData {
    public static final int FEED_CAPACITY = 16_000;
    public static final int STEAM_CAPACITY = 16_000;
    public static final int DATA_COUNT = 6;

    public final HbmFluidTank feed = new HbmFluidTank(HbmFluids.COOLANT, FEED_CAPACITY);
    public final HbmFluidTank steam = new HbmFluidTank(HbmFluids.COOLANT_HOT, STEAM_CAPACITY);

    public RbmkHeaterEntity(BlockPos pos, BlockState state) {
        super(RbmkAuxRegistration.RBMK_HEATER_ENTITY.get(), pos, state, 1);
    }

    @Override
    public void tickColumn() {
        if (this.level instanceof ServerLevel server) this.heat(server);
        super.tickColumn();
    }

    protected void heat(ServerLevel level) {
        if (this.heat <= 50D || this.feed.getFill() <= 0) this.applyIdentifier();

        if (!this.feed.getTankType().hasTrait(FT_Heatable.class)) {
            this.feed.setTankType(HbmFluids.NONE);
            this.steam.setTankType(HbmFluids.NONE);
            return;
        }

        FT_Heatable trait = this.feed.getTankType().getTrait(FT_Heatable.class);
        HeatingStep step = trait.getFirstStep();
        if (step == null) return;

        this.steam.setTankType(step.typeProduced);
        double tempRange = this.heat - this.steam.getTankType().getTemperature();
        double efficiency = trait.getEfficiency(HeatingType.HEATEXCHANGER);

        if (tempRange > 0D && efficiency > 0D) {
            double tuPerDegree = 2_000D * efficiency;
            int inputOps = this.feed.getFill() / step.amountReq;
            int outputOps = (this.steam.getMaxFill() - this.steam.getFill()) / step.amountProduced;
            int tempOps = (int) Math.floor((tempRange * tuPerDegree) / step.heatReq);
            int ops = Math.min(inputOps, Math.min(outputOps, tempOps));

            this.feed.setFill(this.feed.getFill() - step.amountReq * ops);
            this.steam.setFill(this.steam.getFill() + step.amountProduced * ops);
            this.heat -= (step.heatReq * ops / tuPerDegree) * efficiency;
        }

        if (efficiency <= 0D) {
            this.feed.setTankType(HbmFluids.NONE);
            this.steam.setTankType(HbmFluids.NONE);
        }

        this.setChanged();
    }

    /** {@code FluidTank.setType(0, slots)}: only a fluid identifier in slot 0 can retype the feed. */
    protected void applyIdentifier() {
        ItemStack stack = this.items.get(0);
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemFluidIdentifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(stack);
        if (this.feed.getTankType() != type) {
            this.feed.setTankType(type);
            this.feed.setFill(0);
        }
    }

    @Override public RbmkColumnType getConsoleType() { return RbmkColumnType.HEATEX; }

    @Override
    public CompoundTag getNBTForConsole() {
        CompoundTag data = new CompoundTag();
        data.putInt("water", this.feed.getFill());
        data.putInt("maxWater", this.feed.getMaxFill());
        data.putInt("steam", this.steam.getFill());
        data.putInt("maxSteam", this.steam.getMaxFill());
        data.putShort("type", (short) this.feed.getTankType().getId());
        data.putShort("hottype", (short) this.steam.getTankType().getId());
        return data;
    }

    @Override public HbmFluidTank[] getAllTanks() { return new HbmFluidTank[] { this.feed, this.steam }; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[] { this.steam }; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[] { this.feed }; }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        this.feed.writeToNBT(tag, "feed");
        this.steam.writeToNBT(tag, "steam");
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.feed.readFromNBT(tag, "feed");
        this.steam.readFromNBT(tag, "steam");
    }

    @Override public Component getDisplayName() { return Component.translatable("container.rbmkHeater"); }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RbmkHeaterMenu(id, inventory, this, this);
    }

    @Override public int getCount() { return DATA_COUNT; }

    @Override
    public int get(int index) {
        return switch (index) {
            case 0 -> this.feed.getFill();
            case 1 -> this.feed.getMaxFill();
            case 2 -> this.steam.getFill();
            case 3 -> this.steam.getMaxFill();
            case 4 -> this.feed.getTankType().getId();
            case 5 -> this.steam.getTankType().getId();
            default -> 0;
        };
    }

    @Override public void set(int index, int value) { }
}
