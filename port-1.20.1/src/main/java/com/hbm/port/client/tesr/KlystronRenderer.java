package com.hbm.port.client.tesr;

import com.hbm.port.machine.fusion.FusionKlystronCreativeEntity;
import com.hbm.port.machine.fusion.FusionKlystronEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of {@code RenderFusionKlystron} and {@code RenderFusionKlystronCreative}: facing
 * table, the original -1 X shift, the Klystron body and the Rotor spun about X at pivot
 * (0, 2.5, 0) by the client-ticked {@code prevFan -> fan}. The creative variant swaps only
 * the texture ({@code klystron_creative.png}). The model's {@code Pipes} group is not drawn
 * by the original renderer.
 */
final class KlystronRenderer extends Render3BaseRenderer<BlockEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/fusion/klystron.obj");
    private static final ResourceLocation TEX = tex("textures/models/fusion/klystron.png");
    private static final ResourceLocation CREATIVE_TEX = tex("textures/models/fusion/klystron_creative.png");

    @Override
    public void render(BlockEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        ResourceLocation texture;
        float fan;
        if (tile instanceof FusionKlystronCreativeEntity creative) {
            texture = CREATIVE_TEX;
            fan = (float) lerp(creative.prevFan, creative.fan, partial);
        } else if (tile instanceof FusionKlystronEntity klystron) {
            texture = TEX;
            fan = (float) lerp(klystron.prevFan, klystron.fan, partial);
        } else {
            return;
        }
        beginFacing(pose, tile.getBlockState(), 90, 270, 180, 0);
        pose.translate(-1D, 0D, 0D);
        part(MESH, "Klystron", pose, buffers, texture, light, overlay);

        pose.pushPose();
        pose.translate(0D, 2.5D, 0D);
        rotX(pose, fan);
        pose.translate(0D, -2.5D, 0D);
        part(MESH, "Rotor", pose, buffers, texture, light, overlay);
        pose.popPose();
        pose.popPose();
    }
}
