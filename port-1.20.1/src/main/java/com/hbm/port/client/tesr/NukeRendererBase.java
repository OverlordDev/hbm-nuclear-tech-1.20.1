package com.hbm.port.client.tesr;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Shared facing helper of the ported {@code RenderNuke*} family. Each concrete renderer passes
 * its original metadata switch transposed under case 2=NORTH, 3=SOUTH, 4=WEST, 5=EAST (the same
 * identification as the clienttesr1 tables); {@code preRot} is the unconditional {@code rotY}
 * some originals apply before the switch (N2, Solinium).
 */
abstract class NukeRendererBase<T extends BlockEntity> extends TesrRenderer<T> {
    protected void begin(PoseStack pose, T tile, int preRot, int north, int south, int west, int east) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        if (preRot != 0) rotY(pose, preRot);
        faceY(pose, facing(tile.getBlockState()), north, south, west, east);
    }

    protected static ResourceLocation bombTex(String path) {
        return tex(path);
    }
}
