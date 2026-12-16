package com.hbm.port.machine.converters;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.api.fluid.trait.FT_Flammable;
import com.hbm.port.api.fluid.trait.FluidTrait;
import com.hbm.port.api.fluid.trait.FluidTrait.FluidReleaseType;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Amat;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Liquid;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Viscous;
import com.hbm.port.fluid.HbmFluidTank;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineDrain} (150): a 2,000 mB drainage pipe
 * that receives one fluid type and spills it into the world.
 *
 * <p>Values are the original ones: {@code new FluidTank(Fluids.NONE, 2_000)} and
 * {@code getFluidPriority() == LOW}. Every server tick with a non-empty tank spills
 * {@code max(fill / 2, 1)} mB through {@code FluidTrait.onRelease(..., SPILL, ...)}. A tank holding
 * an {@link FT_Amat} fluid explodes with strength 10 (flaming) instead, before any spilling. For
 * viscous, flammable liquids, a spill of at least 100 mB has a 1-in-20 chance of placing a layer of
 * {@code oil_spill} where a ray from three blocks behind the pipe hits the ground; the original
 * uses the drain's block metadata as that direction, the port uses its {@code FACING} state.</p>
 *
 * <p>The original {@code getPorts()} builds one {@code PortDef} at the core with the facing side and
 * its two horizontal rotations as connections; {@link #canConnect} therefore accepts exactly those
 * three horizontals and only the fluid the tank is currently set to, which is the same condition as
 * the original port type {@code tank.getTankType().getNetworkProvider()}. The tank starts as
 * {@link HbmFluids#NONE} and is set with a fluid identifier, exactly like the original.</p>
 *
 * <p>Deviations, documented in {@code merge/converters/NOTES.md}: the client particle packet
 * ({@code tower}/{@code splash}) and the {@code ILookOverlay} fluid line are not ported because the
 * port has no packet overlay layer; the block is a single cell instead of the original three-cell
 * {@code BlockDummyable} pipe, whose two dummy cells carry no ports in the original anyway.</p>
 */
public class MachineDrainEntity extends BlockEntity implements IFluidStandardReceiver, IFluidCopiable{
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 2, worldPosition.getY(), worldPosition.getZ() - 2,
                worldPosition.getX() + 3, worldPosition.getY() + 1, worldPosition.getZ() + 3);
    }

    /** {@code new FluidTank(Fluids.NONE, 2_000)}. */
    public static final int TANK_CAPACITY = 2_000;
    /** {@code worldObj.newExplosion(..., 10F, true, true)}. */
    public static final float AMAT_EXPLOSION_STRENGTH = 10.0F;
    /** {@code toSpill >= 100}. */
    public static final int OIL_SPILL_MINIMUM = 100;
    /** {@code worldObj.rand.nextInt(20) == 0}. */
    public static final int OIL_SPILL_CHANCE = 20;
    /** {@code dir.offsetX * 3} / {@code -25} in the original ray. */
    public static final double OIL_RAY_BACK_OFFSET = 3.0D;
    public static final double OIL_RAY_DROP = 25.0D;

    public final HbmFluidTank tank = new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY);

    private boolean loaded = true;

    public MachineDrainEntity(BlockPos pos, BlockState state) {
        super(ConverterRegistration.MACHINE_DRAIN_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MachineDrainEntity drain) {
        drain.tick();
    }

    /** {@code TileEntityMachineDrain.updateEntity}, server side, minus the port and packet work. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;
        if (this.tank.getFill() <= 0) return;

        HbmFluid type = this.tank.getTankType();

        if (type.hasTrait(FT_Amat.class)) {
            this.level.explode(null, this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D,
                    this.worldPosition.getZ() + 0.5D, AMAT_EXPLOSION_STRENGTH, true, Level.ExplosionInteraction.TNT);
            return;
        }

        int toSpill = Math.max(this.tank.getFill() / 2, 1);
        this.tank.setFill(this.tank.getFill() - toSpill);
        FluidTrait.onRelease(this.level, this.worldPosition, type, FluidReleaseType.SPILL, toSpill);
        this.setChanged();

        if (toSpill >= OIL_SPILL_MINIMUM && this.level.random.nextInt(OIL_SPILL_CHANCE) == 0
                && type.hasTrait(FT_Liquid.class) && type.hasTrait(FT_Viscous.class)
                && type.hasTrait(FT_Flammable.class)) {
            this.spillOil(type);
        }
    }

    /** The original random ground ray; places one {@code oil_spill} layer on the hit block. */
    private void spillOil(HbmFluid type) {
        if (this.level == null) return;
        Direction dir = this.getBlockState().getValue(MachineDrainBlock.FACING);
        Vec3 start = new Vec3(this.worldPosition.getX() + 0.5D - dir.getStepX() * OIL_RAY_BACK_OFFSET,
                this.worldPosition.getY() + 0.5D,
                this.worldPosition.getZ() + 0.5D - dir.getStepZ() * OIL_RAY_BACK_OFFSET);
        Vec3 end = start.add(this.level.random.nextGaussian() * 5.0D, -OIL_RAY_DROP,
                this.level.random.nextGaussian() * 5.0D);
        BlockHitResult hit = this.level.clip(new ClipContext(start, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null));
        if (hit == null || hit.getDirection() != Direction.UP) return;

        BlockPos target = hit.getBlockPos().above();
        BlockState targetState = this.level.getBlockState(target);
        if (targetState.liquid() || !targetState.canBeReplaced()) return;
        if (!OilSpillBlock.canSurviveAt(this.level, target)) return;
        this.level.setBlockAndUpdate(target, ConverterRegistration.OIL_SPILL.get().defaultBlockState());
    }

    /// FLUID NETWORK ///

    @Override public HbmFluidTank[] getAllTanks() { return new HbmFluidTank[]{this.tank}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tank}; }
    /** {@code getFluidPriority()}: {@code ConnectionPriority.LOW}. */
    @Override public ConnectionPriority getFluidPriority() { return ConnectionPriority.LOW; }

    /**
     * {@code canConnect}: the original port only offers the facing side and its two horizontal
     * rotations, and its port type is the tank fluid (a NONE tank never connects).
     */
    @Override public boolean canConnect(HbmFluid type, @Nullable Direction side) {
        if (side == null || side.getAxis().isVertical()) return false;
        Direction facing = this.getBlockState().getValue(MachineDrainBlock.FACING);
        if (side == facing.getOpposite()) return false;
        return this.tank.getTankType() == type;
    }

    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        this.loaded = false;
        super.setRemoved();
    }

    /// NBT ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.tank.readFromNBT(tag, "t");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        this.tank.writeToNBT(tag, "t");
    }
}
