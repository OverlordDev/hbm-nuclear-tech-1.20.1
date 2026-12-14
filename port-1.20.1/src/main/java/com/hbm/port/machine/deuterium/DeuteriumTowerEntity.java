package com.hbm.port.machine.deuterium;

import java.util.List;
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
 * <p>The four bottom port cells are represented by {@link DeuteriumTowerLayout#ports}; they carry
 * the combined power/fluid proxy, and the original proxy forwards the core's all-face
 * {@code canConnect} rule, so no extra side gate is added. Power is accepted through the same four
 * port cells.</p>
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

    public Direction getFacing() {
        return this.getBlockState().getValue(DeuteriumTowerBlock.FACING);
    }
}
