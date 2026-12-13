package com.hbm.port.pollution;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FT_Polluting;
import com.hbm.port.api.fluid.trait.FluidTrait;
import com.hbm.port.api.fluid.trait.FluidTrait.FluidReleaseType;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.fluid.HbmFluidTank;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.TileEntityMachinePolluting}: the three smoke tanks and the
 * two {@code pollute} methods shared by the machines that emit pollution.
 *
 * <p>A pollutant amount is turned into smoke fluid at a fixed 100 mB per unit
 * ({@code ceil(amount * 100)}), buffered in the matching tank, and only the part that does not
 * fit is pushed into the world grid at {@code overflow / 100}. That is the original conversion,
 * including the rounding direction. The original {@code vent()} hiss is the 1.20.1
 * {@code FIRE_EXTINGUISH} sound, because NTM's own sound registry is not ported.</p>
 *
 * <p>The base is a {@link BlockEntity} so the ported machines can keep their existing types and
 * interfaces; the original superclass chain (machine slots, ports, audio) lives in the individual
 * ported machines. {@code getSmokeTanks()} exposes the three tanks for the pipe layer; the port
 * has no chimney consumer yet.</p>
 */
public abstract class TileEntityMachinePolluting extends BlockEntity {
    public final HbmFluidTank smoke;
    public final HbmFluidTank smoke_leaded;
    public final HbmFluidTank smoke_poison;

    protected TileEntityMachinePolluting(BlockEntityType<?> type, BlockPos pos, BlockState state, int buffer) {
        super(type, pos, state);
        this.smoke = new HbmFluidTank(HbmFluids.SMOKE, buffer);
        this.smoke_leaded = new HbmFluidTank(HbmFluids.SMOKE_LEADED, buffer);
        this.smoke_poison = new HbmFluidTank(HbmFluids.SMOKE_POISON, buffer);
    }

    public void pollute(PollutionType type, float amount) {
        HbmFluidTank tank = type == PollutionType.SOOT ? this.smoke
                : type == PollutionType.HEAVYMETAL ? this.smoke_leaded : this.smoke_poison;
        int fluidAmount = (int) Math.ceil(amount * 100);
        int requested = tank.getFill() + fluidAmount;
        int overflow = requested - tank.getMaxFill();
        tank.setFill(requested);

        if (overflow > 0) {
            if (this.level != null) {
                PollutionHandler.incrementPollution(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                        this.worldPosition.getZ(), type, overflow / 100F);
            }
            this.vent();
        }
    }

    public void pollute(HbmFluid type, FluidReleaseType release, float amount) {
        if (type == null || release == FluidReleaseType.VOID) return;
        FT_Polluting trait = type.getTrait(FT_Polluting.class);
        if (trait == null) return;
        Map<PollutionType, Float> map = release == FluidReleaseType.BURN ? trait.burnMap : trait.releaseMap;
        for (Map.Entry<PollutionType, Float> entry : map.entrySet()) {
            this.pollute(entry.getKey(), entry.getValue() * amount);
        }
    }

    protected void vent() {
        if (this.level != null && this.level.random.nextInt(3) == 0) {
            this.level.playSound(null, this.worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.1F, 1.5F);
        }
    }

    public HbmFluidTank[] getSmokeTanks() {
        return new HbmFluidTank[]{this.smoke, this.smoke_leaded, this.smoke_poison};
    }

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        this.smoke.readFromNBT(nbt, "smoke0");
        this.smoke_leaded.readFromNBT(nbt, "smoke1");
        this.smoke_poison.readFromNBT(nbt, "smoke2");
    }

    @Override
    protected void saveAdditional(CompoundTag nbt) {
        super.saveAdditional(nbt);
        this.smoke.writeToNBT(nbt, "smoke0");
        this.smoke_leaded.writeToNBT(nbt, "smoke1");
        this.smoke_poison.writeToNBT(nbt, "smoke2");
    }
}
