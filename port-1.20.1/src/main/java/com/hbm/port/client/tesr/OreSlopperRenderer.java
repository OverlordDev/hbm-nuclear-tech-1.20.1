package com.hbm.port.client.tesr;

import com.hbm.port.machine.slopperradiolysis.OreSlopperEntity;
import com.hbm.port.machine.slopperradiolysis.SlopperRadiolysisRegistration;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code RenderOreSlopper}: Base, the sliding carriage with hydraulics and bucket,
 * the counter-rotating blades and the fan, plus the bedrock ore held while lifting. The port
 * entity has no client animation state machine, so the original {@code SlopperAnimation}
 * cycle is replayed as a pure function of world time while {@code processing}: LOWERING 40 t
 * (bucket 0 to 1), 20 t pause, LIFTING 40 t (1 to 0), 10 t pause, MOVE_SHREDDER 50 t
 * (slider 0 to 1), 60 t pause, DUMPING instant, MOVE_BUCKET 50 t (1 to 0), 10 t pause;
 * blades turn 15 degrees/tick and the fan 35 degrees/tick exactly as the original. When the
 * machine is idle every moving part rests at zero instead of freezing mid-cycle.
 */
final class OreSlopperRenderer extends TesrRenderer<OreSlopperEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/ore_slopper.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/ore_slopper.png");

    @Override
    public void render(OreSlopperEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        faceY(pose, facing(tile.getBlockState()), 0, 180, 90, 270);

        double slide = 0, bucket = 0, blades = 0, fan = 0;
        boolean lifting = false;
        if (tile.processing) {
            double time = time(tile, partial);
            blades = (time * 15) % 360;
            fan = (time * 35) % 360;
            double t = (time % 280 + 280) % 280;
            if (t < 40) {
                bucket = t / 40;
            } else if (t < 60) {
                bucket = 1;
            } else if (t < 100) {
                bucket = 1 - (t - 60) / 40;
                lifting = true;
            } else if (t < 110) {
                // MOVE_SHREDDER pause
            } else if (t < 160) {
                slide = (t - 110) / 50;
            } else if (t < 220) {
                slide = 1;
            } else if (t < 270) {
                slide = 1 - (t - 220) / 50;
            }
        }

        part(MESH, "Base", pose, buffers, TEX, light, overlay);

        pose.pushPose();
        pose.translate(0, 0, slide * -3);
        part(MESH, "Slider", pose, buffers, TEX, light, overlay);

        pose.pushPose();
        double extend = bucket * 1.5;
        pose.translate(0, -Mth.clamp(extend - 0.25, 0, 1.25), 0);
        part(MESH, "Hydraulics", pose, buffers, TEX, light, overlay);
        pose.translate(0, -Mth.clamp(extend, 0, 1.25), 0);
        part(MESH, "Bucket", pose, buffers, TEX, light, overlay);

        if (lifting) {
            pose.translate(0.0625, 4.3125, 2);
            rotY(pose, 90);
            rotX(pose, -90);
            pose.scale(1.75F, 1.75F, 1.75F);
            var stack = new ItemStack(SlopperRadiolysisRegistration.BEDROCK_ORE.get());
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light,
                    OverlayTexture.NO_OVERLAY, pose, buffers, tile.getLevel(), tile.getBlockPos().hashCode());
        }
        pose.popPose();
        pose.popPose();

        pose.pushPose();
        pose.translate(0.375, 2.75, 0);
        rotZ(pose, blades);
        pose.translate(-0.375, -2.75, 0);
        part(MESH, "BladesLeft", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.pushPose();
        pose.translate(-0.375, 2.75, 0);
        rotZ(pose, -blades);
        pose.translate(0.375, -2.75, 0);
        part(MESH, "BladesRight", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.pushPose();
        pose.translate(0, 1.875, -1);
        rotX(pose, -fan);
        pose.translate(0, -1.875, 1);
        part(MESH, "Fan", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.popPose();
    }
}
