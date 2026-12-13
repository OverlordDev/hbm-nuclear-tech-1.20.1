package com.hbm.port.machine.rbmk;

import net.minecraft.world.level.block.Block;

/**
 * Port of {@code RBMKDebris}: the block shell left behind by a melted RBMK column. The original
 * is a non-opaque {@code Material.iron} block with hardness 50 and resistance 600 and a custom
 * debris renderer; stage 3 uses a static cube model with the original texture instead.
 *
 * <p>{@code pribris}, {@code pribris_burning}, {@code pribris_radiating} and
 * {@code pribris_digamma} are the four original ids.</p>
 */
public class RbmkDebrisBlock extends Block {
    public RbmkDebrisBlock(Properties properties) {
        super(properties);
    }
}
