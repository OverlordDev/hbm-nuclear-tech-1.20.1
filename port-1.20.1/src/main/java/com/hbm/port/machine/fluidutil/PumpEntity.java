package com.hbm.port.machine.fluidutil;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachinePumpBase}.
 *
 * <p>Values are the original ones: {@code groundHeight = 70}, {@code groundDepth = 4},
 * {@code steamSpeed = 1_000}, {@code electricSpeed = 10_000}, a water tank of
 * {@code speed * 100} mB (1,000,000 electric / 100,000 steam), and the original ground scan: the
 * 3 x 3 x 4 column under the core is counted, the first layer must be fully solid, and valid soil
 * blocks must be at least half of all 36 cells. Soil blocks whose {@code ModBlocks} variant is not
 * ported yet are listed in the merge notes; the four vanilla ones are checked here.</p>
 *
 * <p>The 1.7.10 base has no NBT override, so its water and power were lost on reload. The port
 * persists them under {@code water} / {@code steam} / {@code lps} / {@code power}; the original
 * packet fields (running, ground state and the tanks) are kept for the update tag.</p>
 */
public abstract class PumpEntity extends BlockEntity implements IFluidStandardTransceiver, IFluidCopiable{
    /** {@code TileEntityMachinePumpBase.groundHeight}. */
    public static int groundHeight = 70;
    /** {@code TileEntityMachinePumpBase.groundDepth}. */
    public static int groundDepth = 4;
    /** {@code TileEntityMachinePumpBase.steamSpeed}: mB of water per steam operation. */
    public static int steamSpeed = 1_000;
    /** {@code TileEntityMachinePumpBase.electricSpeed}: mB of water per electric operation. */
    public static int electricSpeed = 10_000;

    /**
     * {@code validBlocks}: the ported entries of the original set. Vanilla grass, dirt, sand and
     * mycelium are registered; {@code waste_earth}, {@code dirt_dead}, {@code dirt_oily},
     * {@code sand_dirty}, {@code sand_dirty_red} and {@code ModBlocks.dirt} do not exist in this
     * slice and are documented for the merge.
     */
    public static final Set<Block> VALID_BLOCKS = Set.of(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.SAND, Blocks.MYCELIUM);

    public final HbmFluidTank water;
    public boolean isOn;
    public boolean onGround;
    public float rotor;
    public float lastRotor;
    public int groundCheckDelay;

    protected boolean loaded = true;
    private boolean operated;

    protected PumpEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int waterCapacity) {
        super(type, pos, state);
        this.water = new HbmFluidTank(HbmFluids.WATER, waterCapacity);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, PumpEntity pump) {
        pump.tick();
    }

    /** {@code TileEntityMachinePumpBase.updateEntity}, including the client rotor animation. */
    public void tick() {
        if (this.level == null) return;
        if (this.level.isClientSide) {
            this.lastRotor = this.rotor;
            if (this.isOn) this.rotor += 10.0F;
            if (this.rotor >= 360.0F) {
                this.rotor -= 360.0F;
                this.lastRotor -= 360.0F;
            }
            return;
        }

        this.loaded = true;
        boolean wasOn = this.isOn;
        boolean wasOnGround = this.onGround;

        if (this.groundCheckDelay > 0) this.groundCheckDelay--;
        else this.onGround = this.checkGround();

        this.operated = false;
        this.isOn = false;
        if (this.canOperate() && this.worldPosition.getY() <= groundHeight && this.onGround) {
            this.isOn = true;
            this.operated = true;
            this.operate();
        }

        if (this.operated || wasOn != this.isOn || wasOnGround != this.onGround) {
            this.setChanged();
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    /** {@code TileEntityMachinePumpBase.checkGround}, unchanged apart from the 1.20 block reads. */
    public boolean checkGround() {
        if (this.level == null) return false;
        if (!this.level.dimensionType().hasSkyLight()) return false;

        int valid = 0;
        int invalid = 0;
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y >= -groundDepth; y--) {
                for (int z = -1; z <= 1; z++) {
                    BlockPos pos = this.worldPosition.offset(x, y, z);
                    BlockState state = this.level.getBlockState(pos);
                    // The first layer has to be full solid.
                    if (y == -1 && !state.isSolidRender(this.level, pos)) return false;
                    if (VALID_BLOCKS.contains(state.getBlock())) valid++;
                    else invalid++;
                }
            }
        }
        // Valid block count has to be at least 50%.
        return valid >= invalid;
    }

    protected abstract boolean canOperate();

    protected abstract void operate();

    /** {@code getPorts()}: the four bottom-layer neighbours, used for documentation and tests. */
    public List<PumpLayout.Port> getPorts() {
        Direction facing = this.getBlockState().hasProperty(PumpBlock.FACING)
                ? this.getBlockState().getValue(PumpBlock.FACING) : Direction.NORTH;
        return PumpLayout.ports(this.worldPosition, facing);
    }

    @Override public boolean canConnect(HbmFluid type, Direction side) {
        return side != null && (type == HbmFluids.WATER || type == HbmFluids.STEAM || type == HbmFluids.SPENTSTEAM);
    }

    public boolean isLoaded() {
        return this.loaded && !this.isRemoved() && this.level != null;
    }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        this.loaded = false;
        super.setRemoved();
    }

    /// NBT AND NETWORK ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.isOn = tag.getBoolean("isOn");
        this.onGround = tag.getBoolean("onGround");
        this.water.readFromNBT(tag, "water");
        this.readExtra(tag);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("isOn", this.isOn);
        tag.putBoolean("onGround", this.onGround);
        this.water.writeToNBT(tag, "water");
        this.writeExtra(tag);
    }

    protected void readExtra(CompoundTag tag) { }

    protected void writeExtra(CompoundTag tag) { }

    /** Original {@code serialize}: running, ground state and the water tank. */
    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("isOn", this.isOn);
        tag.putBoolean("onGround", this.onGround);
        this.water.writeToNBT(tag, "water");
        this.writeExtra(tag);
        return tag;
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        this.isOn = tag.getBoolean("isOn");
        this.onGround = tag.getBoolean("onGround");
        this.water.readFromNBT(tag, "water");
        this.readExtra(tag);
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.handleUpdateTag(packet.getTag());
    }

    @Override public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition.getX() - 1, this.worldPosition.getY(), this.worldPosition.getZ() - 1,
                this.worldPosition.getX() + 2, this.worldPosition.getY() + 5, this.worldPosition.getZ() + 2);
    }
}
