package com.hbm.port.machine.oil;

import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.tileport.PortDefs;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.oil.TileEntityMachineFractionTower}.
 *
 * <p>Values are the original ones: three 4,000 mB tanks (HEAVYOIL, BITUMEN, SMEAR), no power and
 * no item slots. A tower with another fractioning tower exactly three blocks above syncs its tank
 * types from the lower one, pumps tank 0 upwards and pulls the two fraction tanks downwards every
 * tick. Each tower then derives its output types from the input recipe and, every ten ticks,
 * converts 100 mB of the input into the recipe's two fractions if both output tanks have room.</p>
 *
 * <p>The original checks {@code world.getTotalWorldTime() % 10 == 0}; the port uses a per-tile
 * tick counter with the same ten-tick period so the cadence is deterministic when ticks are driven
 * directly. NBT uses the original {@code tank0}, {@code tank1} and {@code tank2} prefixes with the
 * usual {@code _max}, {@code _type} and {@code _p} sub-keys. The original {@code networkPackNT}
 * sync and {@code IFluidCopiable} are not ported; the port has no look-overlay or fluid-copy
 * system.</p>
 */
public class FractionTowerEntity extends BlockEntity implements IFluidStandardTransceiver, IFluidCopiable, IPortManaged {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 1, worldPosition.getY(), worldPosition.getZ() - 1,
                worldPosition.getX() + 2, worldPosition.getY() + 3, worldPosition.getZ() + 2);
    }

    /** {@code new FluidTank(Fluids.HEAVYOIL, 4000)} and the two product tanks. */
    public static final int TANK_CAPACITY = 4_000;
    /** {@code tanks[0].getFill() >= 100} in {@code fractionate()}. */
    public static final int INPUT_PER_OPERATION = 100;
    /** {@code worldObj.getTotalWorldTime() % 10 == 0}: one operation attempt every ten ticks. */
    public static final int OPERATION_INTERVAL = 10;

    /** {@code tanks}: index 0 HEAVYOIL input, 1 BITUMEN, 2 SMEAR. */
    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.HEAVYOIL, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.BITUMEN, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.SMEAR, TANK_CAPACITY)
    };

    private int fractionTicks;
    private boolean loaded = true;

    public FractionTowerEntity(BlockPos pos, BlockState state) {
        super(FractionRegistration.MACHINE_FRACTION_TOWER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FractionTowerEntity tower) {
        tower.tick();
    }
    /** {@code setupFluidPorts}/{@code updatePortFIFO.} group. */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] portDefs;

    /** Layout ports as {@code TilePort} definitions, cached like the original {@code cachedPorts}. */
    public PortDef[] getTilePorts() {
        if (this.portDefs == null) {
            this.portDefs = PortDefs.groupByCell(getPorts(), FractionLayout.Port::pos, FractionLayout.Port::side);
        }
        return this.portDefs;
    }


    /** {@code TileEntityMachineFractionTower.updateEntity}, server side, minus ports/packets. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            this.ports.setupFluidPorts(getTilePorts());
            this.ports.updatePortFIFO(serverLevel);
        }

        boolean changed = this.transferToStackedTower();
        changed |= this.setupTanks();

        if (++this.fractionTicks >= OPERATION_INTERVAL) {
            this.fractionTicks = 0;
            changed |= this.fractionate();
        }

        if (changed) this.setChanged();
    }

    /**
     * The two-tower interaction: the tile three blocks above (if it is a fractioning tower) copies
     * this tile's tank types, receives this tile's input and returns its two fraction tanks.
     */
    private boolean transferToStackedTower() {
        if (this.level == null) return false;
        BlockEntity above = this.level.getBlockEntity(this.worldPosition.above(3));
        if (!(above instanceof FractionTowerEntity upper)) return false;

        boolean changed = false;
        for (int i = 0; i < 3; i++) changed |= retype(upper.tanks[i], this.tanks[i].getTankType());

        int oil = Math.min(this.tanks[0].getFill(), upper.tanks[0].getMaxFill() - upper.tanks[0].getFill());
        int left = Math.min(upper.tanks[1].getFill(), this.tanks[1].getMaxFill() - this.tanks[1].getFill());
        int right = Math.min(upper.tanks[2].getFill(), this.tanks[2].getMaxFill() - this.tanks[2].getFill());

        if (oil > 0) {
            this.tanks[0].setFill(this.tanks[0].getFill() - oil);
            upper.tanks[0].setFill(upper.tanks[0].getFill() + oil);
            changed = true;
        }
        if (left > 0) {
            this.tanks[1].setFill(this.tanks[1].getFill() + left);
            upper.tanks[1].setFill(upper.tanks[1].getFill() - left);
            changed = true;
        }
        if (right > 0) {
            this.tanks[2].setFill(this.tanks[2].getFill() + right);
            upper.tanks[2].setFill(upper.tanks[2].getFill() - right);
            changed = true;
        }
        if (changed) upper.setChanged();
        return changed;
    }

    /** {@code setupTanks}: derive the two product types from the input's fraction recipe. */
    private boolean setupTanks() {
        FractionRecipe recipe = FractionRecipes.find(this.level, this.tanks[0].getTankType());
        if (recipe != null) {
            boolean changed = retype(this.tanks[1], recipe.output1().fluid());
            changed |= retype(this.tanks[2], recipe.output2().fluid());
            return changed;
        }

        boolean changed = retype(this.tanks[0], HbmFluids.NONE);
        changed |= retype(this.tanks[1], HbmFluids.NONE);
        changed |= retype(this.tanks[2], HbmFluids.NONE);
        return changed;
    }

    /** {@code fractionate}: one 100 mB operation when the two product tanks have room. */
    private boolean fractionate() {
        FractionRecipe recipe = FractionRecipes.find(this.level, this.tanks[0].getTankType());
        if (recipe == null) return false;

        int left = recipe.output1().amount();
        int right = recipe.output2().amount();
        if (this.tanks[0].getFill() < INPUT_PER_OPERATION || !this.hasSpace(left, right)) return false;

        this.tanks[0].setFill(this.tanks[0].getFill() - INPUT_PER_OPERATION);
        this.tanks[1].setFill(this.tanks[1].getFill() + left);
        this.tanks[2].setFill(this.tanks[2].getFill() + right);
        return true;
    }

    private boolean hasSpace(int left, int right) {
        return this.tanks[1].getFill() + left <= this.tanks[1].getMaxFill()
                && this.tanks[2].getFill() + right <= this.tanks[2].getMaxFill();
    }

    /** {@code setTankType}; reports whether the type actually changed (and the tank was voided). */
    private static boolean retype(HbmFluidTank tank, HbmFluid type) {
        HbmFluid resolved = type == null ? HbmFluids.NONE : type;
        if (tank.getTankType() == resolved) return false;
        tank.setTankType(resolved);
        return true;
    }

    /** {@code getPorts()}: the four {@code TilePortShapes.flare} cells around the core. */
    public List<FractionLayout.Port> getPorts() {
        return FractionLayout.ports(this.worldPosition);
    }

    /// FLUID NETWORK ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[1], this.tanks[2]}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0]}; }

    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        destroyPorts();
        super.onChunkUnloaded();
    }

    private void destroyPorts() {
        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) this.ports.destroyAllPorts(serverLevel);
    }

    @Override public void setRemoved() {
        this.loaded = false;
        destroyPorts();
        super.setRemoved();
    }

    /// NBT ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < 3; i++) this.tanks[i].readFromNBT(tag, "tank" + i);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < 3; i++) this.tanks[i].writeToNBT(tag, "tank" + i);
    }
}
