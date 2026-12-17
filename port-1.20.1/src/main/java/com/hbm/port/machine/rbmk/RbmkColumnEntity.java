package com.hbm.port.machine.rbmk;

import com.hbm.port.radiation.RadiationData;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.rbmk.TileEntityRBMKBase}: column heat, horizontal
 * heat equalization and passive cooling, plus the ReaSim water/steam buffers of the original.
 *
 * <p>The original column is a four-block dummyable multiblock whose core tile sits at the
 * bottom. Stage 1 collapses the column to a single block entity; the original column height
 * dial still drives the neutron blocking check and the meltdown arithmetic, but there are no
 * dummy blocks, lids or covers. Heat only moves between the four horizontal neighbours, exactly
 * like the original.</p>
 *
 * <p>Stage 3 adds the original meltdown sequence: gather every connected column, melt each one
 * with the original distance-to-border reduction, write the {@code pribris} shell over the
 * column volume, throw the original debris entities and convert the shells around a melted DRX
 * column to digamma. Chunk radiation is the original stream/rod contribution; see
 * {@link RbmkNeutronStream} and {@link RbmkRodEntity}.</p>
 */
public abstract class RbmkColumnEntity extends BlockEntity {
    public static final int MAX_WATER = 16_000;
    public static final int MAX_STEAM = 16_000;
    public static final double MIN_HEAT = 20D;
    public static final double MAX_HEAT = 1_500D;

    public double heat;
    public int reasimWater;
    public int reasimSteam;
    /** {@code TileEntityRBMKBase.craneIndicator}: ticks left on the crane's column marker. */
    public int craneIndicator;

    /** {@code RBMKBase.LID_NONE}, {@code LID_STANDARD} and {@code LID_GLASS}: the cover panel on top of the column. */
    public static final int LID_NONE = 0;
    public static final int LID_STANDARD = 1;
    public static final int LID_GLASS = 2;

    /**
     * {@code RBMKBase.dropLids}: the original switches this off for the whole meltdown, so the cover panels of melted
     * columns are not dropped as items (the standard panel is thrown as debris instead).
     */
    public static boolean dropLids = true;

    /** The cover panel, one of {@link #LID_NONE}, {@link #LID_STANDARD} and {@link #LID_GLASS}. */
    public int lid;

    private boolean melting;

    protected RbmkColumnEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** The original {@code TileEntityRBMKBase.updateEntity} minus the network packet. */
    public void tickColumn() {
        if (this.craneIndicator > 0) this.craneIndicator--;
        this.moveHeat();
        if (RBMKDials.getReasimBoilers(this.level)) this.boilWater();
    }

    /**
     * {@code TileEntityRBMKBase.hasLid}: a column whose lid cannot be removed (the control rods) always counts as
     * covered, any other one only while a cover panel sits on it. Uncovered columns leak flux as chunk radiation.
     */
    public boolean hasLid() {
        return !this.isLidRemovable() || this.lid != LID_NONE;
    }

    /** {@code TileEntityRBMKBase.isLidRemovable}; the control columns have their own fixed lid. */
    public boolean isLidRemovable() {
        return true;
    }

    /** Puts a panel on the column or takes it off and sends the change to the clients. */
    public void setLid(int lid) {
        if (this.lid == lid) return;
        this.lid = lid;
        this.setChanged();
        if (this.level != null) this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
    }

    /** The item a panel of this kind turns back into, or null for none. */
    public static net.minecraft.world.item.ItemStack lidStack(int lid) {
        if (lid == LID_STANDARD) return new net.minecraft.world.item.ItemStack(RbmkItems.RBMK_LID.get());
        if (lid == LID_GLASS) return new net.minecraft.world.item.ItemStack(RbmkItems.RBMK_LID_GLASS.get());
        return net.minecraft.world.item.ItemStack.EMPTY;
    }

    /** Approximate melting point of steel, the original base value. */
    public double maxHeat() {
        return MAX_HEAT;
    }

    /** {@code TileEntityRBMKBase.passiveCooling}. */
    public double passiveCooling(int neighbors) {
        double min = RBMKDials.getPassiveCoolingInner(this.level);
        double max = RBMKDials.getPassiveCooling(this.level);
        return min + (max - min) * ((4D - Mth.clamp(neighbors, 0, 4)) / 4D);
    }

    /** {@code TileEntityRBMKBase.moveHeat}: fair, step-wise horizontal equalization. */
    void moveHeat() {
        if (this.level == null) return;

        boolean reasim = RBMKDials.getReasimBoilers(this.level);
        RbmkColumnEntity[] neighbors = new RbmkColumnEntity[4];
        Direction[] dirs = { Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST };
        double heatTot = this.heat;
        int waterTot = this.reasimWater;
        int steamTot = this.reasimSteam;
        int members = 1;

        for (int i = 0; i < dirs.length; i++) {
            BlockEntity be = this.level.getBlockEntity(this.worldPosition.relative(dirs[i]));
            if (be instanceof RbmkColumnEntity column) {
                neighbors[i] = column;
                heatTot += column.heat;
                members++;
                if (reasim) {
                    waterTot += column.reasimWater;
                    steamTot += column.reasimSteam;
                }
            }
        }

        double stepSize = RBMKDials.getColumnHeatFlow(this.level);

        if (members > 1) {
            double targetHeat = heatTot / members;
            int tWater = waterTot / members;
            int rWater = waterTot % members;
            int tSteam = steamTot / members;
            int rSteam = steamTot % members;

            for (RbmkColumnEntity column : neighbors) {
                if (column == null) continue;
                column.heat += (targetHeat - column.heat) * stepSize;
                if (reasim) {
                    column.reasimWater = tWater;
                    column.reasimSteam = tSteam;
                }
            }
            this.heat += (targetHeat - this.heat) * stepSize;

            if (reasim) {
                this.reasimWater += rWater;
                this.reasimSteam += rSteam;
            }
            this.setChanged();
        }

        this.coolPassively(members - 1);
    }

    protected void coolPassively(int neighbors) {
        this.heat -= this.passiveCooling(neighbors);
        if (this.heat < MIN_HEAT) this.heat = MIN_HEAT;
    }

    /** {@code TileEntityRBMKBase.boilWater} (the ReaSim dial behavior). */
    private void boilWater() {
        if (this.heat < 100D) return;

        double heatConsumption = RBMKDials.getBoilerHeatConsumption(this.level);
        double availableHeat = (this.heat - 100D) / heatConsumption;
        double availableWater = this.reasimWater;
        double availableSpace = MAX_STEAM - this.reasimSteam;
        int processedWater = (int) Math.floor(Math.min(availableHeat, Math.min(availableWater, availableSpace))
                * Mth.clamp(RBMKDials.getReaSimBoilerSpeed(this.level), 0D, 1D));

        if (processedWater <= 0) return;
        this.reasimWater -= processedWater;
        this.reasimSteam += processedWater;
        this.heat -= processedWater * heatConsumption;
    }

    /**
     * Adds the original {@code flux * 0.05} to the chunk radiation at this column. The 1.7.10
     * rod and neutron stream both do this for every lid-less column; stage 1 columns are always
     * lid-less, so the contribution is always active.
     */
    public void radiateFromFlux(ServerLevel level, double flux) {
        RadiationData.increment(level, this.worldPosition.getX(), this.worldPosition.getY(), this.worldPosition.getZ(),
                (float) (flux * 0.05F));
    }

    /**
     * {@code TileEntityRBMKBase.onMelt}: replace the column volume with the pribris shell and throw the standard
     * cover panel as debris (a glass one is lost).
     */
    public void onMelt(int reduce) {
        this.standardMelt(reduce);
        if (this.lid == LID_STANDARD) this.spawnDebris(RbmkDebrisType.LID);
    }

    /**
     * {@code TileEntityRBMKBase.standardMelt}: clamp the reduction to the column height, add the
     * original one-in-three extra block, then write pribris from the column bottom up. The top of
     * the reduced segment becomes {@code pribris_burning}; everything above is cleared.
     */
    protected void standardMelt(int reduce) {
        if (!(this.level instanceof ServerLevel level)) return;
        int h = RBMKDials.getColumnHeight(level);
        reduce = Mth.clamp(reduce, 1, h);
        if (level.random.nextInt(3) == 0) reduce++;

        for (int i = h; i >= 0; i--) {
            BlockPos pos = this.worldPosition.above(i);
            if (i <= h + 1 - reduce) {
                if (reduce > 1 && i == h + 1 - reduce) {
                    level.setBlock(pos, RbmkStage3Registration.PRIBRIS_BURNING.get().defaultBlockState(), 3);
                } else {
                    level.setBlock(pos, RbmkStage3Registration.PRIBRIS.get().defaultBlockState(), 3);
                }
            } else {
                level.removeBlock(pos, false);
            }
        }
    }

    /** {@code TileEntityRBMKBase.spawnDebris}: the original spawn point, velocity and lid damping. */
    protected void spawnDebris(RbmkDebrisType type) {
        if (!(this.level instanceof ServerLevel level)) return;
        RbmkDebrisEntity debris = new RbmkDebrisEntity(level, this.worldPosition.getX() + 0.5D,
                this.worldPosition.getY() + 4D, this.worldPosition.getZ() + 0.5D, type);
        debris.setDeltaMovement(level.random.nextGaussian() * 0.25D,
                0.25D + level.random.nextDouble() * 1.25D, level.random.nextGaussian() * 0.25D);
        if (type == RbmkDebrisType.LID) {
            debris.setDeltaMovement(debris.getDeltaMovement().x * 0.5D,
                    debris.getDeltaMovement().y + 0.5D, debris.getDeltaMovement().z * 0.5D);
        }
        level.addFreshEntity(debris);
    }

    /**
     * {@code TileEntityRBMKBase.meltdown}: flood-fill the connected columns, melt each with its
     * distance to the reactor border plus one, convert the shells around melted DRX columns to
     * digamma at the original one-in-three chance, then run the fluid-pipe overpressure event
     * through {@link RbmkOverpressure} (boiler nets are collected during {@code onMelt}).
     *
     * <p>The 1.7.10 corium corner conversion, the custom mushroom particle, the reactor boom
     * achievement and the digamma spear are still not ported: the corium block, particle type,
     * achievement and spear entity do not exist in this stage. The shell, debris and overpressure
     * sequence is unchanged.</p>
     */
    public void meltdown() {
        if (!(this.level instanceof ServerLevel level) || this.melting) return;
        this.melting = true;
        dropLids = false;
        try {
            this.meltdownNow(level);
        } finally {
            dropLids = true;
        }
    }

    private void meltdownNow(ServerLevel level) {
        RbmkOverpressure.clear();

        Set<RbmkColumnEntity> columns = new LinkedHashSet<>();
        gatherColumns(level, this, columns);

        int minX = this.worldPosition.getX();
        int maxX = this.worldPosition.getX();
        int minZ = this.worldPosition.getZ();
        int maxZ = this.worldPosition.getZ();

        for (RbmkColumnEntity column : columns) {
            minX = Math.min(minX, column.worldPosition.getX());
            maxX = Math.max(maxX, column.worldPosition.getX());
            minZ = Math.min(minZ, column.worldPosition.getZ());
            maxZ = Math.max(maxZ, column.worldPosition.getZ());
        }

        List<RbmkColumnEntity> melted = new ArrayList<>(columns);
        for (RbmkColumnEntity column : melted) {
            int distFromMinX = column.worldPosition.getX() - minX;
            int distFromMaxX = maxX - column.worldPosition.getX();
            int distFromMinZ = column.worldPosition.getZ() - minZ;
            int distFromMaxZ = maxZ - column.worldPosition.getZ();
            int minDist = Math.min(distFromMinX, Math.min(distFromMaxX, Math.min(distFromMinZ, distFromMaxZ)));
            column.onMelt(minDist + 1);
        }

        for (RbmkColumnEntity column : melted) {
            if (column instanceof RbmkRodEntity rod && rod.digammaMelt) {
                this.spreadDigamma(level, rod.worldPosition);
            }
        }

        /* Handle overpressure event, as in TileEntityRBMKBase.meltdown. */
        RbmkOverpressure.apply(level);
        RbmkOverpressure.clear();

        int smallDim = Math.min(maxX - minX, maxZ - minZ);
        int avgX = minX + (maxX - minX) / 2;
        int avgZ = minZ + (maxZ - minZ) / 2;
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, avgX + 0.5D, this.worldPosition.getY() + 1D,
                avgZ + 0.5D, Math.max(1, smallDim), 0D, 0D, 0D, 0D);

        for (RbmkColumnEntity column : melted) column.melting = false;
        this.melting = false;
    }

    /** The original 3x3x3 digamma corner pass, without the unported corium precondition. */
    private void spreadDigamma(ServerLevel level, BlockPos center) {
        for (int x = center.getX() - 1; x <= center.getX() + 1; x++) {
            for (int y = center.getY() - 1; y <= center.getY() + 1; y++) {
                for (int z = center.getZ() - 1; z <= center.getZ() + 1; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    boolean shell = state.is(RbmkStage3Registration.PRIBRIS.get())
                            || state.is(RbmkStage3Registration.PRIBRIS_BURNING.get());
                    if (level.random.nextInt(3) == 0 && shell) {
                        level.setBlock(pos, RbmkStage3Registration.PRIBRIS_DIGAMMA.get().defaultBlockState(), 3);
                    }
                }
            }
        }
    }

    /** {@code TileEntityRBMKBase.getFF}: four-way flood fill over RBMK column block entities. */
    private static void gatherColumns(ServerLevel level, RbmkColumnEntity column, Set<RbmkColumnEntity> out) {
        if (!out.add(column)) return;
        BlockPos pos = column.worldPosition;
        for (Direction dir : new Direction[] { Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST }) {
            BlockEntity be = level.getBlockEntity(pos.relative(dir));
            if (be instanceof RbmkColumnEntity neighbour) gatherColumns(level, neighbour, out);
        }
    }

    public RbmkType getRbmkType() {
        return RbmkType.OTHER;
    }

    /** {@code TileEntityRBMKBase.getConsoleType}; passive columns default to the blank type. */
    public RbmkColumnType getConsoleType() {
        return RbmkColumnType.BLANK;
    }

    /** {@code TileEntityRBMKBase.getNBTForConsole}; overridden by the typed columns. */
    public CompoundTag getNBTForConsole() {
        return new CompoundTag();
    }

    public boolean isModerated() {
        return false;
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level instanceof ServerLevel server) RbmkSimulation.get(server).add(this);
    }

    @Override
    public void setRemoved() {
        if (this.level instanceof ServerLevel server) RbmkSimulation.get(server).remove(this);
        super.setRemoved();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level instanceof ServerLevel server) RbmkSimulation.get(server).add(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putDouble("heat", this.heat);
        tag.putInt("reasimWater", this.reasimWater);
        tag.putInt("reasimSteam", this.reasimSteam);
        tag.putByte("lid", (byte) this.lid);
    }

    @Override
    public net.minecraft.nbt.CompoundTag getUpdateTag() {
        return this.saveWithoutMetadata();
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.heat = tag.getDouble("heat");
        this.reasimWater = tag.getInt("reasimWater");
        this.reasimSteam = tag.getInt("reasimSteam");
        this.lid = this.isLidRemovable() ? tag.getByte("lid") : LID_NONE;
    }
}
