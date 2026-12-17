package com.hbm.port.machine.satellite;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineRadarScreen}: the target list, the
 * reference radar block and its range, cleared every server tick and filled again by a radar whose
 * linker slot points at this block.
 *
 * <p>The original rendered the blips on the screen face with a TESR, which this slice does not
 * ship (documented in {@code merge/satellite/NOTES.md}); the block opens the linked radar's GUI
 * instead, exactly like {@code MachineRadarScreen.onBlockActivated}. The display state is still
 * kept server side and synced to the client block entity, so a renderer can be added without
 * touching the logic.</p>
 */
public class RadarScreenEntity extends BlockEntity {
    /** The model reaches outside the core cell. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    public final List<RadarEntry> entries = new ArrayList<>();
    public int refX;
    public int refY;
    public int refZ;
    public int range;
    public boolean linked;

    public RadarScreenEntity(BlockPos pos, BlockState state) {
        super(SatelliteRegistration.RADAR_SCREEN_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RadarScreenEntity screen) {
        if (level.isClientSide) return;
        screen.entries.clear();
        screen.linked = false;
    }

    /** The radar's push: replace the display with the current target list. */
    public void accept(List<RadarEntry> source, BlockPos radar, int range) {
        this.entries.clear();
        this.entries.addAll(source);
        this.refX = radar.getX();
        this.refY = radar.getY();
        this.refZ = radar.getZ();
        this.range = range;
        this.linked = true;
        this.setChanged();
    }

    /** The radar the screen points at, or null when nothing is linked. */
    public RadarEntity linkedRadar() {
        if (!this.linked || this.level == null) return null;
        BlockPos pos = new BlockPos(this.refX, this.refY, this.refZ);
        if (!this.level.hasChunkAt(pos)) return null;
        return this.level.getBlockEntity(pos) instanceof RadarEntity radar ? radar : null;
    }
}
