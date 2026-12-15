package com.hbm.port.api.copy;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.fluid.IFluidUser;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_NoID;
import com.hbm.port.fluid.HbmFluidTank;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.tileentity.IFluidCopiable}: the fluid settings of a machine, copied as
 * the {@code fluidID} int array on the settings tool.
 *
 * <p>Every default mirrors the original method for method, with port fluid ids
 * ({@link com.hbm.port.api.fluid.HbmFluid#getId()} and {@link HbmFluids#fromId(int)}) in place of
 * {@code Fluids.fromID}: {@link #getFluidIDToCopy()} lists every non-noID tank type in tank
 * order, {@link #getTankToPaste()} is the first receiving tank of a transceiver and {@code null}
 * otherwise (the original receiver/sender-only quirk is kept), the copy snapshot is the
 * {@code fluidID} int array, paste applies entry {@code index} through
 * {@link HbmFluidTank#setTankType}, and display info is the unlocalized name of every copied
 * fluid. The one port-side guard: an empty receiving array yields {@code null}, where the
 * original indexed element 0.</p>
 */
public interface IFluidCopiable extends ICopiable {

    /**
     * {@code getFluidIDToCopy}: first id for the normal paste, second for the alt paste, none
     * when the machine has no copiable tank.
     */
    default int[] getFluidIDToCopy() {
        IFluidUser tile = (IFluidUser) this;
        List<Integer> types = new ArrayList<>();
        for (HbmFluidTank tank : tile.getAllTanks()) {
            if (!tank.getTankType().hasTrait(FT_NoID.class)) types.add(tank.getTankType().getId());
        }
        return types.stream().mapToInt(Integer::intValue).toArray();
    }

    /** {@code getTankToPaste}: the first receiving tank, only for transceivers. */
    @Nullable
    default HbmFluidTank getTankToPaste() {
        if (this instanceof IFluidStandardTransceiver) {
            HbmFluidTank[] tanks = ((IFluidStandardTransceiver) this).getReceivingTanks();
            return tanks != null && tanks.length > 0 ? tanks[0] : null;
        }
        return null;
    }

    @Override
    default CompoundTag getSettings(Level level, BlockPos pos) {
        CompoundTag tag = new CompoundTag();
        if (getFluidIDToCopy().length > 0) tag.putIntArray("fluidID", getFluidIDToCopy());
        return tag;
    }

    @Override
    default void pasteSettings(CompoundTag nbt, int index, Level level, @Nullable Player player, BlockPos pos) {
        if (getTankToPaste() != null) {
            int[] ids = nbt.getIntArray("fluidID");
            if (ids.length > 0 && index < ids.length) {
                getTankToPaste().setTankType(HbmFluids.fromId(ids[index]));
            }
        }
    }

    @Override
    default String[] infoForDisplay(Level level, BlockPos pos) {
        int[] ids = getFluidIDToCopy();
        String[] names = new String[ids.length];
        for (int i = 0; i < ids.length; i++) {
            names[i] = HbmFluids.fromId(ids[i]).getUnlocalizedName();
        }
        return names;
    }
}
