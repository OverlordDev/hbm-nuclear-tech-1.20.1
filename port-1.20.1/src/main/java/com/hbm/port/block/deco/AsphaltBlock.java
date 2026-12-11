package com.hbm.port.block.deco;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of com.hbm.blocks.generic.BlockSpeedy. The original multiplied the player's horizontal
 * motion by 1.5 on the client while the player was walking on the block; the 1.20.1 equivalent is
 * {@link Block#stepOn}, which runs every tick the entity stands on the block. The original only
 * changed the client-side motion, so the boost is kept client-side here as well.
 */
public class AsphaltBlock extends Block {
    /** The original BlockSpeedy speed factor for asphalt and glowing asphalt. */
    public static final double SPEED = 1.5D;

    public AsphaltBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide || !(entity instanceof Player player)) return;
        if (player.xxa == 0.0F && player.zza == 0.0F) return;
        applySpeed(player);
    }

    /** The original {@code player.motionX *= speed; player.motionZ *= speed;} step. */
    public static void applySpeed(Entity entity) {
        Vec3 motion = entity.getDeltaMovement();
        entity.setDeltaMovement(motion.x * SPEED, motion.y, motion.z * SPEED);
    }
}
