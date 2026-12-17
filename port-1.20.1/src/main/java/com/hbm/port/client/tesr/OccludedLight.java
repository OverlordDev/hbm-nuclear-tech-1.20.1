package com.hbm.port.client.tesr;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Light for block entity renderers that draw the faces of an occluding full cube. */
public final class OccludedLight {
    private OccludedLight() { }

    /** The dispatcher samples light inside the block, which is 0 here; take the brightest neighbour instead. */
    public static int around(BlockEntity entity, int light) {
        var level = entity.getLevel();
        if (level == null) return light;
        int block = LightTexture.block(light), sky = LightTexture.sky(light);
        for (Direction side : Direction.values()) {
            int near = LevelRenderer.getLightColor(level, entity.getBlockPos().relative(side));
            block = Math.max(block, LightTexture.block(near));
            sky = Math.max(sky, LightTexture.sky(near));
        }
        return LightTexture.pack(block, sky);
    }
}
