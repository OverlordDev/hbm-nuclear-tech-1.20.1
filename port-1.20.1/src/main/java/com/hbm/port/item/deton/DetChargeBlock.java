package com.hbm.port.item.deton;

import com.hbm.port.block.bomb.BombExplosion;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Port of the {@code det_charge} instance of {@code com.hbm.blocks.bomb.ExplosiveCharge}:
 * hardness 0.1F / resistance 0, redstone- and detonator-triggered. The original explosion is
 * {@code new ExplosionNT(world, null, x + 0.5, y + 0.5, z + 0.5, 15).overrideResolution(64)} with
 * no attributes, i.e. entity damage on, block drops at the {@code 1 / size} chance, no fire.
 * {@code ExplosionCreator.composeEffectStandard} is replaced by the port's generic explosion
 * sound/particle, like the conventional explosives slice.
 */
public class DetChargeBlock extends DetExplosiveBlock implements IDetConnectible {
    /** {@code ExplosiveCharge.explode} for {@code det_charge}: strength 15. */
    public static final float BLAST_RADIUS = 15F;
    /** {@code .overrideResolution(64)}. */
    public static final int RESOLUTION = 64;

    public DetChargeBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level instanceof ServerLevel server) {
            server.removeBlock(pos, false);
            BombExplosion.standard(server, null, pos.getX() + 0.5D, pos.getY() + 0.5D,
                    pos.getZ() + 0.5D, BLAST_RADIUS, RESOLUTION, BombExplosion.DropMode.NORMAL,
                    true, false, 0);
        }
        return BombReturnCode.DETONATED;
    }
}
