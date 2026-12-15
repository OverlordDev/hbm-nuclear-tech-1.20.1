package com.hbm.port.machine.deuterium;

import com.hbm.port.api.tile.PortDef;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityDeuteriumTower}: the extractor subclass with a 50,000 mB WATER tank, a
 * 5,000 mB HEAVYWATER tank and a 100,000 HE buffer.
 *
 * <p>The conversion loop is inherited unchanged, which makes the cost exactly
 * {@code 100,000 / 20 = 5,000} HE per working tick and the maximum output
 * {@code min(5,000, water) / 50 = 100} mB per tick. The original only overrides the tank sizes, the
 * power capacity and {@code getPorts()}; that is what this class does.</p>
 *
 * <p>The four bottom port cells run through the inherited {@code TilePort} group: the extractor's
 * ports come from {@link #getTilePorts()}, which here groups the layout's eight connections into
 * the original four two-direction definitions, like the original {@code getPorts()} override.</p>
 */
public class DeuteriumTowerEntity extends DeuteriumExtractorEntity {
    public static final int WATER_CAPACITY = 50_000;
    public static final int HEAVY_CAPACITY = 5_000;
    public static final long MAX_POWER = 100_000L;

    public DeuteriumTowerEntity(BlockPos pos, BlockState state) {
        super(DeuteriumRegistration.DEUTERIUM_TOWER_ENTITY.get(), pos, state,
                WATER_CAPACITY, HEAVY_CAPACITY, MAX_POWER);
    }

    /** {@code TileEntityDeuteriumTower.getPorts()}, core relative. */
    public List<DeuteriumTowerLayout.Port> getPorts() {
        return DeuteriumTowerLayout.ports(this.worldPosition, this.getFacing());
    }

    private PortDef[] tilePorts;

    /** The layout's eight connections grouped into the original four two-direction defs. */
    @Override public PortDef[] getTilePorts() {
        if (this.tilePorts == null) {
            Map<BlockPos, List<Direction>> byCell = new LinkedHashMap<>();
            for (DeuteriumTowerLayout.Port port : getPorts()) {
                byCell.computeIfAbsent(port.pos(), pos -> new ArrayList<>()).add(port.side());
            }
            this.tilePorts = new PortDef[byCell.size()];
            int i = 0;
            for (Map.Entry<BlockPos, List<Direction>> entry : byCell.entrySet()) {
                this.tilePorts[i++] = PortDef.make(entry.getKey(), entry.getValue().toArray(new Direction[0]));
            }
        }
        return this.tilePorts;
    }

    public Direction getFacing() {
        return this.getBlockState().getValue(DeuteriumTowerBlock.FACING);
    }
}
