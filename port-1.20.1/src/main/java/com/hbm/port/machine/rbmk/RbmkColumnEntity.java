package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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

    protected RbmkColumnEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** The original {@code TileEntityRBMKBase.updateEntity} minus the network packet. */
    public void tickColumn() {
        if (this.craneIndicator > 0) this.craneIndicator--;
        this.moveHeat();
        if (RBMKDials.getReasimBoilers(this.level)) this.boilWater();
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
     * Stage 1 meltdown: the fuel item is destroyed and the column block is removed. The
     * original corium/pribris/debris/particle sequence needs blocks and entities that are not
     * ported yet; the reactor state transition is kept, the visuals are deferred.
     */
    public void meltdown() {
        if (!(this.level instanceof ServerLevel server)) return;
        if (this instanceof RbmkRodEntity rod) rod.destroyRod();
        server.removeBlock(this.worldPosition, false);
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
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.heat = tag.getDouble("heat");
        this.reasimWater = tag.getInt("reasimWater");
        this.reasimSteam = tag.getInt("reasimSteam");
    }
}
