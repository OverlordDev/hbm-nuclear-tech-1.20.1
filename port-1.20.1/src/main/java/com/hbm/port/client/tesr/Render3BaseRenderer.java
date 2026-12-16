package com.hbm.port.client.tesr;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Shared helpers of the render3 machine TESR batch. The port's horizontal machine blocks
 * carry {@code BlockStateProperties.HORIZONTAL_FACING}; {@link #horizontalFacing(BlockState)}
 * reads that property explicitly (with a full six-way {@code FACING} fallback) so the original
 * dummyable metadata table (2=NORTH, 3=SOUTH, 4=WEST, 5=EAST) transposes exactly.
 */
abstract class Render3BaseRenderer<T extends BlockEntity> extends TesrRenderer<T> {
    protected static final ResourceLocation WHITE =
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");

    protected static Direction horizontalFacing(BlockState state) {
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        }
        if (state.hasProperty(BlockStateProperties.FACING)) {
            return state.getValue(BlockStateProperties.FACING);
        }
        return Direction.NORTH;
    }

    /** Translates to the block centre and applies the original facing switch (N/S/W/E). */
    protected static void beginFacing(com.mojang.blaze3d.vertex.PoseStack pose, BlockState state,
            int north, int south, int west, int east) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        faceY(pose, horizontalFacing(state), north, south, west, east);
    }

    protected static int argb(float r, float g, float b, int alpha) {
        int ri = Math.max(0, Math.min(255, Math.round(r * 255F)));
        int gi = Math.max(0, Math.min(255, Math.round(g * 255F)));
        int bi = Math.max(0, Math.min(255, Math.round(b * 255F)));
        return ((alpha & 0xFF) << 24) | (ri << 16) | (gi << 8) | bi;
    }

    protected static int opaque(int rgb) {
        return 0xFF000000 | (rgb & 0xFFFFFF);
    }

    protected static int withAlpha(int rgb, int alpha) {
        return ((alpha & 0xFF) << 24) | (rgb & 0xFFFFFF);
    }
}
