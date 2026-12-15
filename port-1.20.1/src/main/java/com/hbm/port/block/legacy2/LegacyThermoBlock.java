package com.hbm.port.block.legacy2;

import com.hbm.port.block.bomb.BombBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.blocks.bomb.BombThermo}: the endothermic and exothermic bombs. Both
 * implement the port's {@link BombBlock} (the original {@code IBomb}) so detonators trigger
 * them, and both detonate on receiving redstone power in {@code neighborChanged}. Detonation
 * clears the block, applies the original thermo pass (endo: {@code freeze(15)} and
 * {@code freezer(20)}; exo: {@code scorch(15)} and {@code setEntitiesOnFire(20)}) and then a
 * vanilla explosion of strength 5.0 with fire, matching {@code createExplosion(null, x, y, z,
 * 5.0F, true)}. Each block drops itself.
 */
public class LegacyThermoBlock extends Block implements BombBlock {
    public enum Kind { ENDO, EXO }

    private final Kind kind;

    public LegacyThermoBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() { return kind; }

    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean moving) {
        if (!level.isClientSide && level.hasNeighborSignal(pos)) explode(level, pos);
    }

    @Override public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        if (kind == Kind.ENDO) {
            LegacyThermoExplosion.freeze(level, x, y, z, 15);
            LegacyThermoExplosion.freezer(level, x, y, z, 20);
        } else {
            LegacyThermoExplosion.scorch(level, x, y, z, 15);
            LegacyThermoExplosion.setEntitiesOnFire(level, x, y, z, 20);
        }
        level.explode(null, x, y, z, 5.0F, true, Level.ExplosionInteraction.TNT);
        return BombReturnCode.DETONATED;
    }
}
