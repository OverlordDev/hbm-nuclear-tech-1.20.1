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
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.oil.TileEntityMachineCatalyticCracker}.
 *
 * <p>Values are the original ones: five tanks (BITUMEN 4,000 mB, STEAM 8,000 mB, OIL 4,000 mB,
 * PETROLEUM 4,000 mB, SPENTSTEAM 800 mB), no power and no item slots. Every tick the lower tank
 * types are derived from the input's cracking recipe, and every five ticks the tile runs the
 * original cracking loop: up to two operations of 100 mB input + 200 mB steam into the recipe's
 * two outputs + 2 mB spent steam, each operation gated by the input, the steam and the free space
 * of all three output tanks.</p>
 *
 * <p>The original checks {@code world.getTotalWorldTime() % 5 == 0}; the port uses a per-tile tick
 * counter with the same five-tick period so the cadence is deterministic when ticks are driven
 * directly. NBT uses the original {@code tank0} .. {@code tank4} prefixes with the usual
 * {@code _max}, {@code _type} and {@code _p} sub-keys. The original {@code networkPackNT} sync and
 * {@code IFluidCopiable} are not ported; the port has no look-overlay or fluid-copy system.</p>
 */
public class CrackerEntity extends BlockEntity implements IFluidStandardTransceiver, IFluidCopiable, IPortManaged {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 3, worldPosition.getY(), worldPosition.getZ() - 3,
                worldPosition.getX() + 4, worldPosition.getY() + 16, worldPosition.getZ() + 4);
    }

    /** {@code new FluidTank(Fluids.BITUMEN, 4000)}. */
    public static final int BITUMEN_CAPACITY = 4_000;
    /** {@code new FluidTank(Fluids.STEAM, 8000)}. */
    public static final int STEAM_CAPACITY = 8_000;
    /** {@code new FluidTank(Fluids.OIL, 4000)}. */
    public static final int OIL_CAPACITY = 4_000;
    /** {@code new FluidTank(Fluids.PETROLEUM, 4000)}. */
    public static final int PETROLEUM_CAPACITY = 4_000;
    /** {@code new FluidTank(Fluids.SPENTSTEAM, 800)}. */
    public static final int SPENTSTEAM_CAPACITY = 800;
    /** {@code tanks[0].getFill() >= 100} in {@code crack()}. */
    public static final int INPUT_PER_OPERATION = 100;
    /** {@code tanks[1].getFill() >= 200} in {@code crack()}. */
    public static final int STEAM_PER_OPERATION = 200;
    /** {@code tanks[4].setFill(tanks[4].getFill() + 2)}: LPS has the density of WATER, not STEAM. */
    public static final int SPENTSTEAM_PER_OPERATION = 2;
    /** {@code for(int i = 0; i < 2; i++)} in {@code crack()}. */
    public static final int OPERATIONS_PER_CALL = 2;
    /** {@code worldObj.getTotalWorldTime() % 5 == 0}: one cracking call every five ticks. */
    public static final int OPERATION_INTERVAL = 5;

    /** {@code tanks}: 0 BITUMEN input, 1 STEAM, 2 first output, 3 second output, 4 SPENTSTEAM. */
    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.BITUMEN, BITUMEN_CAPACITY),
            new HbmFluidTank(HbmFluids.STEAM, STEAM_CAPACITY),
            new HbmFluidTank(HbmFluids.OIL, OIL_CAPACITY),
            new HbmFluidTank(HbmFluids.PETROLEUM, PETROLEUM_CAPACITY),
            new HbmFluidTank(HbmFluids.SPENTSTEAM, SPENTSTEAM_CAPACITY)
    };

    private int operationTicks;
    private boolean loaded = true;

    public CrackerEntity(BlockPos pos, BlockState state) {
        super(CrackerRegistration.MACHINE_CRACKER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CrackerEntity cracker) {
        cracker.tick();
    }
    /** {@code setupFluidPorts}/{@code updatePortFIFO.} group. */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] portDefs;

    /** Layout ports as {@code TilePort} definitions, cached like the original {@code cachedPorts}. */
    public PortDef[] getTilePorts() {
        if (this.portDefs == null) {
            this.portDefs = PortDefs.groupByCell(getPorts(), CrackerLayout.Port::pos, CrackerLayout.Port::side);
        }
        return this.portDefs;
    }


    /** {@code TileEntityMachineCatalyticCracker.updateEntity}, server side, minus ports/packets. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            this.ports.setupFluidPorts(getTilePorts());
            this.ports.updatePortFIFO(serverLevel);
        }

        boolean changed = this.setupTanks();
        if (++this.operationTicks >= OPERATION_INTERVAL) {
            this.operationTicks = 0;
            changed |= this.crack();
        }

        if (changed) this.setChanged();
    }

    /** {@code setupTanks}: derive the steam and output types from the input's cracking recipe. */
    private boolean setupTanks() {
        CrackingRecipe recipe = CrackingRecipes.find(this.level, this.tanks[0].getTankType());
        if (recipe != null) {
            boolean changed = retype(this.tanks[1], HbmFluids.STEAM);
            changed |= retype(this.tanks[2], recipe.output1().fluid());
            changed |= retype(this.tanks[3], recipe.output2().fluid());
            changed |= retype(this.tanks[4], HbmFluids.SPENTSTEAM);
            return changed;
        }

        boolean changed = retype(this.tanks[2], HbmFluids.NONE);
        changed |= retype(this.tanks[3], HbmFluids.NONE);
        changed |= retype(this.tanks[4], HbmFluids.NONE);
        return changed;
    }

    /** {@code crack}: the original two-attempt loop, one 100 mB + 200 mB operation each. */
    private boolean crack() {
        CrackingRecipe recipe = CrackingRecipes.find(this.level, this.tanks[0].getTankType());
        if (recipe == null) return false;

        int left = recipe.output1().amount();
        int right = recipe.output2().amount();
        boolean changed = false;

        for (int i = 0; i < OPERATIONS_PER_CALL; i++) {
            if (this.tanks[0].getFill() >= INPUT_PER_OPERATION
                    && this.tanks[1].getFill() >= STEAM_PER_OPERATION
                    && this.hasSpace(left, right)) {
                this.tanks[0].setFill(this.tanks[0].getFill() - INPUT_PER_OPERATION);
                this.tanks[1].setFill(this.tanks[1].getFill() - STEAM_PER_OPERATION);
                this.tanks[2].setFill(this.tanks[2].getFill() + left);
                this.tanks[3].setFill(this.tanks[3].getFill() + right);
                this.tanks[4].setFill(this.tanks[4].getFill() + SPENTSTEAM_PER_OPERATION);
                changed = true;
            }
        }
        return changed;
    }

    /** {@code hasSpace}: both product tanks and the spent steam tank need room. */
    private boolean hasSpace(int left, int right) {
        return this.tanks[2].getFill() + left <= this.tanks[2].getMaxFill()
                && this.tanks[3].getFill() + right <= this.tanks[3].getMaxFill()
                && this.tanks[4].getFill() + SPENTSTEAM_PER_OPERATION <= this.tanks[4].getMaxFill();
    }

    /** {@code setTankType}; reports whether the type actually changed (and the tank was voided). */
    private static boolean retype(HbmFluidTank tank, HbmFluid type) {
        HbmFluid resolved = type == null ? HbmFluids.NONE : type;
        if (tank.getTankType() == resolved) return false;
        tank.setTankType(resolved);
        return true;
    }

    /** {@code getPorts()}: the eight port cells of the catalytic cracking tower. */
    public List<CrackerLayout.Port> getPorts() {
        BlockState state = this.getBlockState();
        Direction facing = state.hasProperty(CrackerBlock.FACING) ? state.getValue(CrackerBlock.FACING) : Direction.NORTH;
        return CrackerLayout.ports(this.worldPosition, facing);
    }

    /// FLUID NETWORK ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[2], this.tanks[3], this.tanks[4]}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0], this.tanks[1]}; }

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
        for (int i = 0; i < this.tanks.length; i++) this.tanks[i].readFromNBT(tag, "tank" + i);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < this.tanks.length; i++) this.tanks[i].writeToNBT(tag, "tank" + i);
    }
}
