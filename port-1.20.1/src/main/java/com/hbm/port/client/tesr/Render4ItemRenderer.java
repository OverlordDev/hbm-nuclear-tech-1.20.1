package com.hbm.port.client.tesr;

import com.hbm.port.client.items1.ClientItemObjMesh;
import com.hbm.port.client.items1.ItemObjRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Generic BEWLR for the original {@code ItemRenderBase} machine item renderers, driven by
 * {@link Render4ItemSpecs}. Base transforms match {@code Render3ItemRenderer}: GUI gets
 * translate(0.5, 0.5, 0.5), rotX -30, rotY 45, scale(-1, -1, -1) and the inventory ops
 * converted from pixels (/16); held/ground contexts get the original 0.25 scale family
 * (ENTITY additionally 1.5 and the rotY 90 that EQUIPPED lacks). Missing OBJ meshes fall
 * back to the sprite quad.
 */
final class Render4ItemRenderer extends ItemObjRenderer {
    private final Render4ItemSpecs.Spec spec;

    Render4ItemRenderer(Render4ItemSpecs.Spec spec) {
        this.spec = spec;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        switch (context) {
            case GUI -> {
                // The original ran in 1.7.10 GUI space: origin (8, 10) px from the top left, Y down.
                pose.translate(0.5, 0.375, 0.5);
                pose.scale(1F, -1F, 1F);
                pose.mulPose(Axis.XP.rotationDegrees(-30F));
                pose.mulPose(Axis.YP.rotationDegrees(45F));
                pose.scale(-1F, -1F, -1F);
                for (Object step : this.spec.inv()) applyOp(pose, (Render4ItemSpecs.Op) step, true);
            }
            case FIRST_PERSON_RIGHT_HAND, FIRST_PERSON_LEFT_HAND, HEAD -> {
                if (context != ItemDisplayContext.HEAD) legacyFirstPersonSpace(pose);
                pose.translate(0.5, 0.25, 0);
                pose.scale(0.25F, 0.25F, 0.25F);
                pose.mulPose(Axis.YP.rotationDegrees(90F));
            }
            case THIRD_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND -> {
                legacyThirdPersonSpace(pose, context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND);
                pose.translate(0.5, 0.25, 0);
                pose.scale(0.25F, 0.25F, 0.25F);
            }
            default -> {
                pose.scale(1.5F, 1.5F, 1.5F);
                pose.scale(0.25F, 0.25F, 0.25F);
                pose.mulPose(Axis.YP.rotationDegrees(90F));
            }
        }
        for (Object step : this.spec.common()) {
            if (step instanceof Render4ItemSpecs.Op op) applyOp(pose, op, false);
            else drawPart(pose, buffers, light, overlay, (Render4ItemSpecs.Part) step);
        }
        pose.popPose();
    }

    private static void applyOp(PoseStack pose, Render4ItemSpecs.Op op, boolean guiPixels) {
        float f = guiPixels ? 1F / 16F : 1F;
        switch (op.kind()) {
            case 0 -> pose.translate(op.a() * f, op.b() * f, op.c() * f);
            case 1 -> pose.scale(op.a() * f, op.b() * f, op.c() * f);
            case 2 -> pose.mulPose(Axis.XP.rotationDegrees(op.a()));
            case 3 -> pose.mulPose(Axis.YP.rotationDegrees(op.a()));
            case 4 -> pose.mulPose(Axis.ZP.rotationDegrees(op.a()));
            default -> { }
        }
    }

    private static void drawPart(PoseStack pose, MultiBufferSource buffers, int light, int overlay,
            Render4ItemSpecs.Part part) {
        ClientItemObjMesh mesh = ClientItemObjMesh.load(part.mesh());
        ResourceLocation texture = ResourceLocation.fromNamespaceAndPath("hbm", part.tex());
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        if (mesh.isEmpty()) {
            drawSprite(pose, buffers, texture, light, overlay);
            return;
        }
        if (part.part() == null) mesh.drawAll(pose.last(), out, light, overlay, -1);
        else mesh.draw(part.part(), pose.last(), out, light, overlay, -1);
    }
}
