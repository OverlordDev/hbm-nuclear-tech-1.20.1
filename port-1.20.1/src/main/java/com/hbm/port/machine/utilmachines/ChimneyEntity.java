package com.hbm.port.machine.utilmachines;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.ashpit.AshpitEntity;
import com.hbm.port.pollution.PollutionHandler;
import com.hbm.port.pollution.PollutionSources;
import com.hbm.port.api.fluid.trait.PollutionType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityChimneyBase}: the three 1,000,000 mB smoke
 * tanks, the smoke-to-pollution conversion and the ash/soot hand-over to an ash pit below.
 *
 * <p>A received smoke batch is accepted in full ({@code transferFluid} returns 0, the demand is the
 * original {@code 1_000_000}) and converted at the original rates: the amount is scaled by the
 * stack's pollution modifier with the original long truncation, then {@code amount / 100} is added
 * as SOOT for {@code SMOKE}, HEAVYMETAL for {@code SMOKE_LEADED} and POISON for
 * {@code SMOKE_POISON}. Every batch also sets the twenty-tick "on" timer and adds to the ash and
 * soot counters, which the next tick hands to a {@link AshpitEntity} directly below.</p>
 *
 * <p>The client particle tower and the {@code networkPackNT} sync are not ported, so {@code onTicks}
 * is only kept as the original's activity counter. The brick stack keeps ash but not soot; the
 * industrial stack captures both, exactly {@code capturesAsh()}/{@code capturesSoot()}.</p>
 */
public abstract class ChimneyEntity extends BlockEntity implements IFluidStandardReceiver {
    /** {@code new FluidTank(Fluids.SMOKE, 1_000_000)} for each of the three tanks. */
    public static final int TANK_CAPACITY = 1_000_000;

    /** {@code tanks[0]}. */
    public final HbmFluidTank smoke = new HbmFluidTank(HbmFluids.SMOKE, TANK_CAPACITY);
    /** {@code tanks[1]}. */
    public final HbmFluidTank smokeLeaded = new HbmFluidTank(HbmFluids.SMOKE_LEADED, TANK_CAPACITY);
    /** {@code tanks[2]}. */
    public final HbmFluidTank smokePoison = new HbmFluidTank(HbmFluids.SMOKE_POISON, TANK_CAPACITY);
    public final HbmFluidTank[] tanks = {this.smoke, this.smokeLeaded, this.smokePoison};

    public long ashTick;
    public long sootTick;
    public int onTicks;

    private boolean loaded = true;

    protected ChimneyEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ChimneyEntity chimney) {
        chimney.tick();
    }

    /** {@code TileEntityChimneyBase.updateEntity}, server side, minus the packet sync. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.ashTick > 0 || this.sootTick > 0) {
            BlockEntity below = this.level.getBlockEntity(this.worldPosition.below());
            if (below instanceof AshpitEntity ashpit) {
                ashpit.ashLevelFly += (int) this.ashTick;
                ashpit.ashLevelSoot += (int) this.sootTick;
                ashpit.setChanged();
            }
            this.ashTick = 0;
            this.sootTick = 0;
        }

        if (this.onTicks > 0) this.onTicks--;
    }

    public boolean capturesAsh() { return true; }
    public boolean capturesSoot() { return false; }

    /** {@code getPollutionMod()}: 0.25 for the brick stack and 0.1 for the industrial one. */
    public abstract double getPollutionMod();

    @Override public long transferFluid(HbmFluid type, int pressure, long amount) {
        if (type != HbmFluids.SMOKE && type != HbmFluids.SMOKE_LEADED && type != HbmFluids.SMOKE_POISON) return amount;

        this.onTicks = 20;
        if (this.capturesAsh()) this.ashTick += amount;
        if (this.capturesSoot()) this.sootTick += amount;

        long converted = (long) (amount * this.getPollutionMod());

        if (type == HbmFluids.SMOKE) {
            PollutionHandler.incrementPollution(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                    this.worldPosition.getZ(), PollutionType.SOOT, converted / 100F);
        }
        if (type == HbmFluids.SMOKE_LEADED) {
            PollutionHandler.incrementPollution(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                    this.worldPosition.getZ(), PollutionType.HEAVYMETAL, converted / 100F);
        }
        if (type == HbmFluids.SMOKE_POISON) {
            PollutionHandler.incrementPollution(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                    this.worldPosition.getZ(), PollutionType.POISON, converted / 100F);
        }

        return 0;
    }

    /** {@code getDemand}: one full tank per connection, independent of the current contents. */
    @Override public long getDemand(HbmFluid type, int pressure) { return TANK_CAPACITY; }

    /** {@code canConnect}: only the four horizontals and only the three smoke types. */
    @Override public boolean canConnect(HbmFluid type, Direction side) {
        return side != null && side.getAxis().isHorizontal()
                && (type == HbmFluids.SMOKE || type == HbmFluids.SMOKE_LEADED || type == HbmFluids.SMOKE_POISON);
    }

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return this.tanks; }

    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        this.loaded = false;
        super.setRemoved();
    }

    /** The original does not persist the three transient counters. */
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.smoke.readFromNBT(tag, "t0");
        this.smokeLeaded.readFromNBT(tag, "t1");
        this.smokePoison.readFromNBT(tag, "t2");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        this.smoke.writeToNBT(tag, "t0");
        this.smokeLeaded.writeToNBT(tag, "t1");
        this.smokePoison.writeToNBT(tag, "t2");
    }

    /** The two original pollution modifiers, exposed for the docs and the tests. */
    public static double brickPollutionMod() { return PollutionSources.CHIMNEY_BRICK_POLLUTION_MOD; }
    public static double industrialPollutionMod() { return PollutionSources.CHIMNEY_INDUSTRIAL_POLLUTION_MOD; }
}
