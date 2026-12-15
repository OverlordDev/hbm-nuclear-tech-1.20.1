package com.hbm.port.block.powergen2;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FT_Coolable;
import com.hbm.port.api.fluid.trait.FT_Coolable.CoolingType;
import com.hbm.port.api.tile.IHeatSource;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class HeatExchanger extends BlockEntity implements MachineMenu.Owner, IHeatSource {
    final SimpleContainer items = new SimpleContainer(1);
    final HbmFluidTank[] tanks = {new HbmFluidTank(HbmFluids.COOLANT_HOT, 24000), new HbmFluidTank(HbmFluids.COOLANT, 24000)};
    int heat, amount = 24000, delay = 1;

    HeatExchanger(BlockPos pos, BlockState state) {
        super(Powergen2Registration.HEATER.get(), pos, state);
        items.addListener(inv -> setChanged());
    }

    void select(HbmFluid fluid) {
        FT_Coolable trait = fluid.getTrait(FT_Coolable.class);
        boolean valid = trait != null && trait.getEfficiency(CoolingType.HEATEXCHANGER) > 0;
        tanks[0].setTankType(valid ? fluid : HbmFluids.NONE);
        tanks[1].setTankType(valid ? trait.coolsTo : HbmFluids.NONE);
        setChanged();
    }

    static int convert(HbmFluidTank[] tanks, FT_Coolable trait, int cap) {
        int ops = Math.min(cap, Math.min(tanks[0].getFill() / trait.amountReq,
                (tanks[1].getMaxFill() - tanks[1].getFill()) / trait.amountProduced));
        tanks[0].setFill(tanks[0].getFill() - ops * trait.amountReq);
        tanks[1].setFill(tanks[1].getFill() + ops * trait.amountProduced);
        return ops;
    }

    void tick(long time) {
        select(items.getItem(0).getItem() instanceof ItemFluidIdentifier ? ItemFluidIdentifier.getPrimary(items.getItem(0)) : tanks[0].getTankType());
        heat *= 0.999;
        FT_Coolable trait = tanks[0].getTankType().getTrait(FT_Coolable.class);
        if (trait != null && time % delay == 0) heat += trait.heatEnergy * convert(tanks, trait, amount) * trait.getEfficiency(CoolingType.HEATEXCHANGER);
    }

    void configure(int amount, int delay) {
        this.amount = Mth.clamp(amount, 1, 24000);
        this.delay = Math.max(delay, 1);
        setChanged();
    }

    @Override public SimpleContainer items() { return items; }
    @Override public int getHeatStored() { return heat; }
    @Override public void useUpHeat(int value) { heat = Math.max(0, heat - value); setChanged(); }
    @Override public HbmFluidTank[] getAllTanks() { return tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{tanks[0]}; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{tanks[1]}; }
    @Override public boolean canConnect(HbmFluid fluid, Direction side) {
        return side != null && side.getAxis() == getBlockState().getValue(MachineBlock.FACING).getAxis();
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        saveSlots(tag);
        tag.putInt("heatEnergy", heat);
        tag.putInt("toCool", amount);
        tag.putInt("delay", delay);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        loadSlots(tag);
        heat = tag.getInt("heatEnergy");
        configure(tag.getInt("toCool"), tag.getInt("delay"));
    }
}
