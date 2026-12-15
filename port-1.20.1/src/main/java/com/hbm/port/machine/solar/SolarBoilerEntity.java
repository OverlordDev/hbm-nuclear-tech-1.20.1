package com.hbm.port.machine.solar;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntitySolarBoiler}.
 *
 * <p>Values are the original ones: a 100 mB WATER tank, a 10,000 mB STEAM tank, and conversion of
 * {@code heat / 50} millibuckets of water per tick, each producing 100 mB of steam. The process is
 * limited by the water level and the free steam space ({@code (max - fill) / 100}); the heat buffer
 * is reset to zero every server tick, so mirrors have to add their heat before the boiler ticks.
 * {@code display} is the unlimited {@code heat / 50} value that the original sends to the client
 * for the look overlay.</p>
 *
 * <p>{@code primary} and {@code secondary} are the client-side render queues of the original:
 * every mirror adds its position to the boiler's {@code primary} set, then the boiler's client tick
 * moves that set into {@code secondary} and clears {@code primary} (the delayed queue exists
 * because the boiler is not guaranteed to tick before the mirrors). They drive the heliostat beam
 * renderer, which this port omits; the sets are kept so the semantics and the mirror's client tick
 * stay identical.</p>
 *
 * <p>NBT uses the original {@code water} and {@code steam} tank keys. The heat buffer is not saved
 * by the original (it is drained every tick), so it is not saved here either.</p>
 */
public class SolarBoilerEntity extends BlockEntity implements IFluidStandardTransceiver, IFluidCopiable{
    /** {@code new FluidTank(Fluids.WATER, 100)}. */
    public static final int WATER_CAPACITY = 100;
    /** {@code new FluidTank(Fluids.STEAM, 10_000)}. */
    public static final int STEAM_CAPACITY = 10_000;
    /** {@code heat / 50} millibuckets of water per tick. */
    public static final int HEAT_PER_WATER = 50;
    /** {@code process * 100} steam per operation. */
    public static final int STEAM_PER_WATER = 100;
    /** Port positions as {@code TileEntitySolarBoiler.getPorts()}: core (down) and top-centre (up). */
    public static final int PORT_HEIGHT = 2;

    public final HbmFluidTank waterTank = new HbmFluidTank(HbmFluids.WATER, WATER_CAPACITY);
    public final HbmFluidTank steamTank = new HbmFluidTank(HbmFluids.STEAM, STEAM_CAPACITY);
    private final HbmFluidTank[] tanks = {this.waterTank, this.steamTank};

    public int display;
    public int heat;
    public final Set<BlockPos> primary = new HashSet<>();
    public final Set<BlockPos> secondary = new HashSet<>();

    private boolean loaded = true;
    private int lastDisplay = -1;
    private int lastWater = -1;
    private int lastSteam = -1;

    public SolarBoilerEntity(BlockPos pos, BlockState state) {
        super(SolarRegistration.MACHINE_SOLAR_BOILER_ENTITY.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, SolarBoilerEntity boiler) {
        boiler.tick();
    }

    /** {@code TileEntitySolarBoiler.updateEntity}: server conversion, client render queue. */
    public void tick() {
        if (this.level == null) return;
        this.loaded = true;
        if (this.level.isClientSide) {
            this.clientTick();
            return;
        }

        int process = this.heat / HEAT_PER_WATER;
        this.display = process;
        process = Math.min(process, this.waterTank.getFill());
        process = Math.min(process, (this.steamTank.getMaxFill() - this.steamTank.getFill()) / STEAM_PER_WATER);
        if (process < 0) process = 0;

        this.waterTank.setFill(this.waterTank.getFill() - process);
        this.steamTank.setFill(this.steamTank.getFill() + process * STEAM_PER_WATER);
        this.heat = 0;

        if (this.display != this.lastDisplay || this.waterTank.getFill() != this.lastWater
                || this.steamTank.getFill() != this.lastSteam) {
            this.lastDisplay = this.display;
            this.lastWater = this.waterTank.getFill();
            this.lastSteam = this.steamTank.getFill();
            this.setChanged();
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Client half of the original update: {@code secondary = primary; primary.clear();}. Public and
     * level-independent so the game tests can exercise the queue on a server level.
     */
    public void clientTick() {
        this.secondary.clear();
        this.secondary.addAll(this.primary);
        this.primary.clear();
    }

    public HbmFluidTank waterTank() { return this.waterTank; }
    public HbmFluidTank steamTank() { return this.steamTank; }

    /** {@code TileEntitySolarBoiler.getPorts()}: the core connecting down and the top-centre connecting up. */
    public List<Port> getPorts() {
        return List.of(
                new Port(this.worldPosition, Direction.DOWN),
                new Port(this.worldPosition.above(PORT_HEIGHT), Direction.UP));
    }

    /** Port position plus the direction pointing away from the boiler towards the duct. */
    public record Port(BlockPos pos, Direction side) { }

    @Override public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition.getX() - 1, this.worldPosition.getY(), this.worldPosition.getZ() - 1,
                this.worldPosition.getX() + 2, this.worldPosition.getY() + 3, this.worldPosition.getZ() + 2);
    }

    /// FLUID NETWORK ///
    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.steamTank}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.waterTank}; }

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
        this.waterTank.readFromNBT(tag, "water");
        this.steamTank.readFromNBT(tag, "steam");
        this.lastWater = this.waterTank.getFill();
        this.lastSteam = this.steamTank.getFill();
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        this.waterTank.writeToNBT(tag, "water");
        this.steamTank.writeToNBT(tag, "steam");
    }
}
