package com.hbm.port.client.tesr;

import com.hbm.port.HbmPort;
import com.hbm.port.client.items1.ClientItemObjMesh;
import com.hbm.port.client.items1.ItemObjRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Generic BEWLR for the original {@code ItemRenderBase} machine/turret/nuke item renderers,
 * driven by {@link Render2ItemSpecs}. The base transforms reproduce
 * {@code ItemRenderBase.renderItem}: GUI gets translate(8,10) scaled to the slot centre with
 * rotX -30 / rotY 45 / scale(-1,-1,-1) and the inventory ops converted from pixels (/16);
 * held/ground contexts get the original 0.25 scale family (ENTITY additionally 1.5 and the
 * rotY 90 that EQUIPPED lacks). Common steps then run in model units, exactly as the original
 * GL calls did after the base. A missing OBJ falls back to the sprite quad, as in clientitems1.
 */
final class Render2ItemRenderer extends ItemObjRenderer {
    private final Render2ItemSpecs.Spec spec;

    Render2ItemRenderer(Render2ItemSpecs.Spec spec) {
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
                for (Object step : this.spec.inv()) applyOp(pose, (Render2ItemSpecs.Op) step, true);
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
        for (Object step : this.spec.common()) applyStep(pose, buffers, light, overlay, step);
        if (this.spec.id().equals("machine_autosaw")) drawAutosaw(pose, buffers, light, overlay);
        pose.popPose();
    }

    private void applyOp(PoseStack pose, Render2ItemSpecs.Op op, boolean guiPixels) {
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

    private void applyStep(PoseStack pose, MultiBufferSource buffers, int light, int overlay, Object step) {
        if (step instanceof Render2ItemSpecs.Op op) {
            if (op.kind() == 5) drawPrecAssArms(pose, buffers, light, overlay, op);
            else applyOp(pose, op, false);
            return;
        }
        var part = (Render2ItemSpecs.Part) step;
        if (this.spec.id().equals("nuke_gadget") && "Wires".equals(part.part())
                && Minecraft.getInstance().options.graphicsMode().get() == GraphicsStatus.FAST) {
            return;
        }
        var mesh = ClientItemObjMesh.load(part.mesh());
        var buffer = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(
                ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, part.tex())));
        if (mesh.isEmpty()) {
            drawSprite(pose, buffers, ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, part.tex()), light, overlay);
            return;
        }
        if (part.part() == null) mesh.drawAll(pose.last(), buffer, light, overlay, -1);
        else mesh.draw(part.part(), pose.last(), buffer, light, overlay, -1);
    }

    /** The four precass arms at the fixed item pose (45, -30, 45), rotY 90 between arms. */
    private void drawPrecAssArms(PoseStack pose, MultiBufferSource buffers, int light, int overlay, Render2ItemSpecs.Op op) {
        var mesh = ClientItemObjMesh.load("models/machines/assembly_machine.obj");
        var buffer = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(
                tex("textures/models/machines/precass.png")));
        double[] arm = {op.a(), op.b(), op.c()};
        for (int i = 0; i < 4; i++) {
            pose.pushPose();
            pose.translate(0, 1.625, 0.9375);
            pose.mulPose(Axis.XP.rotationDegrees((float) arm[0]));
            pose.translate(0, -1.625, -0.9375);
            mesh.draw("ArmLower1", pose.last(), buffer, light, overlay, -1);
            pose.translate(0, 2.375, 0.9375);
            pose.mulPose(Axis.XP.rotationDegrees((float) arm[1]));
            pose.translate(0, -2.375, -0.9375);
            mesh.draw("ArmUpper1", pose.last(), buffer, light, overlay, -1);
            pose.translate(0, 2.375, 0.4375);
            pose.mulPose(Axis.XP.rotationDegrees((float) arm[2]));
            pose.translate(0, -2.375, -0.4375);
            mesh.draw("Head1", pose.last(), buffer, light, overlay, -1);
            mesh.draw("Spike1", pose.last(), buffer, light, overlay, -1);
            pose.popPose();
            pose.mulPose(Axis.YP.rotationDegrees(90F));
        }
    }

    /** The autosaw item arm chain: turn 0, pitch 80, wall-clock spin, no engine jitter. */
    private void drawAutosaw(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var mesh = ClientItemObjMesh.load("models/machines/autosaw.obj");
        var buffer = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(
                tex("textures/models/machines/autosaw.png")));
        if (mesh.isEmpty()) return;
        double angle = 80D;
        float spin = (float) (System.currentTimeMillis() % 3600 * 0.1D);
        mesh.draw("Base", pose.last(), buffer, light, overlay, -1);
        mesh.draw("Main", pose.last(), buffer, light, overlay, -1);
        mesh.draw("Engine", pose.last(), buffer, light, overlay, -1);
        pose.translate(0, 1.75, 0);
        pose.mulPose(Axis.XP.rotationDegrees((float) angle));
        pose.translate(0, -1.75, 0);
        mesh.draw("ArmUpper", pose.last(), buffer, light, overlay, -1);
        pose.translate(0, 1.75, -4);
        pose.mulPose(Axis.XP.rotationDegrees((float) -angle * 2));
        pose.translate(0, -1.75, 4);
        pose.translate(-0.01, 0, 0);
        mesh.draw("ArmLower", pose.last(), buffer, light, overlay, -1);
        pose.translate(0.01, 0, 0);
        pose.translate(0, 1.75, -8);
        pose.mulPose(Axis.XP.rotationDegrees((float) angle));
        pose.translate(0, -1.75, 8);
        mesh.draw("ArmTip", pose.last(), buffer, light, overlay, -1);
        pose.translate(0, 1.75, -10);
        pose.mulPose(Axis.YP.rotationDegrees(-spin));
        pose.translate(0, -1.75, 10);
        mesh.draw("Sawblade", pose.last(), buffer, light, overlay, -1);
    }
}
