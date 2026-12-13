package com.hbm.port.block.bomb;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.interfaces.IBomb} and {@code api.hbm.block.IFuckingExplode}.
 *
 * <p>1.7.10 had two interfaces: {@code IBomb.explode(world, x, y, z)} for the detonator and
 * {@code IFuckingExplode.explodeEntity(world, x, y, z, entity)} called by the primed TNT entity.
 * The port keeps both entry points on one interface, with {@link BlockPos} instead of the three
 * integers and {@link PrimedExplosiveEntity} instead of {@code EntityTNTPrimedBase}.</p>
 */
public interface BombBlock {
    /** {@code IBomb.explode}; server side only. */
    BombReturnCode explode(Level level, BlockPos pos);

    /** {@code IFuckingExplode.explodeEntity}; defaults to the block-position entry point. */
    default void explodeEntity(Level level, double x, double y, double z, PrimedExplosiveEntity entity) {
        explode(level, BlockPos.containing(x, y, z));
    }

    /**
     * Whether the 1.7.10 detonator could link this block. The TNT family implemented
     * {@code IFuckingExplode} but not {@code IBomb}, so it is excluded from detonator links like the
     * original; charges, plastic explosives and mines are included.
     */
    default boolean detonatorTriggerable() { return true; }

    /** {@code IBomb.BombReturnCode}, same constants, messages and success flags. */
    enum BombReturnCode {
        UNDEFINED(false, ""),
        DETONATED(true, "bomb.detonated"),
        TRIGGERED(true, "bomb.triggered"),
        LAUNCHED(true, "bomb.launched"),
        ERROR_MISSING_COMPONENT(false, "bomb.missingComponent"),
        ERROR_INCOMPATIBLE(false, "bomb.incompatible"),
        ERROR_NO_BOMB(false, "bomb.nobomb");

        private final boolean success;
        private final String unlocalizedMessage;

        BombReturnCode(boolean success, String unlocalizedMessage) {
            this.success = success;
            this.unlocalizedMessage = unlocalizedMessage;
        }

        public String getUnlocalizedMessage() { return this.unlocalizedMessage; }
        public boolean wasSuccessful() { return this.success; }
    }
}
