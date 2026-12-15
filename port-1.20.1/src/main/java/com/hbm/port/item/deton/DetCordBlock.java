package com.hbm.port.item.deton;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.blocks.bomb.DetCord} ({@code det_cord}): hardness 0.1F / resistance 0,
 * redstone-triggered vanilla explosion with the original strength 1.5F and fire flag. The
 * original did not implement {@code IBomb}, so the detonator cannot link it.
 *
 * <p>Deviation: the original {@code RenderDetCord} OBJ renderer drew a cord core with arms toward
 * neighbouring {@link IDetConnectible} blocks; the port uses a static cube model with the original
 * texture and keeps the {@link IDetConnectible} marker.</p>
 */
public class DetCordBlock extends DetExplosiveBlock implements IDetConnectible {
    /** {@code world.createExplosion(null, x + 0.5, y + 0.5, z + 0.5, 1.5F, true)}. */
    public static final float EXPLOSION_STRENGTH = 1.5F;

    public DetCordBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level instanceof ServerLevel server) {
            server.removeBlock(pos, false);
            server.explode(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                    EXPLOSION_STRENGTH, true, Level.ExplosionInteraction.BLOCK);
        }
        return BombReturnCode.DETONATED;
    }

    /** {@code DetCord} had no {@code IBomb}, so no detonator link. */
    @Override
    public boolean detonatorTriggerable() {
        return false;
    }
}
