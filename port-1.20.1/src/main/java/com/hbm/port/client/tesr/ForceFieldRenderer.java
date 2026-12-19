package com.hbm.port.client.tesr;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.annihilator.ForceFieldEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Port of {@code com.hbm.render.tileentity.RenderMachineForceField}: the emitter base
 * ({@code models/radar_base.obj}), the coloured wireframe sphere while the field is active and
 * the top piece ({@code models/forcefield_top.obj}).
 *
 * <p>The original bound {@code textures/models/radar_base.png}, which does not exist in its own
 * assets; the port uses the shipped {@code textures/models/machines/radar_base.png}. The 1.7.10
 * {@code Tessellator} line loops become {@code RenderType.lines()} vertices, and the rotation
 * state is kept with {@link Vec3} operations exactly like {@code Vec3NT}.</p>
 */
public final class ForceFieldRenderer implements BlockEntityRenderer<ForceFieldEntity> {
    private static final ResourceLocation BASE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "textures/models/machines/radar_base.png");
    private static final ResourceLocation TOP_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "textures/models/forcefield_top.png");
    private static TesrObjMesh baseMesh;
    private static TesrObjMesh topMesh;

    public ForceFieldRenderer(BlockEntityRendererProvider.Context context) { }

    @Override
    public void render(ForceFieldEntity forceField, float partial, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5D, 0D, 0.5D);
        pose.mulPose(Axis.YP.rotationDegrees(180F));

        if (baseMesh == null) baseMesh = TesrObjMesh.get("models/radar_base.obj");
        baseMesh.drawAll(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(BASE_TEXTURE)),
                light, overlay, -1);

        pose.translate(0D, 0.5D, 0D);
        if (forceField.isOn && forceField.health > 0 && forceField.power > 0 && forceField.cooldown == 0) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees((float) -((System.currentTimeMillis() / 10D) % 360D)));
            int segments = (int) (16 + forceField.radius * 0.125F);
            sphere(pose, buffers, segments, forceField.radius, forceField.color);
            pose.popPose();
        }

        pose.translate(0D, 0.5D, 0D);
        if (topMesh == null) topMesh = TesrObjMesh.get("models/forcefield_top.obj");
        topMesh.drawAll(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(TOP_TEXTURE)),
                light, overlay, -1);
        pose.popPose();
    }

    /** The two line families of the original {@code generateSphere}/{@code generateSphere2}. */
    private static void sphere(PoseStack pose, MultiBufferSource buffers, int l, float radius, int hex) {
        if (l <= 0) return;
        int s = l * 2;
        VertexConsumer out = buffers.getBuffer(RenderType.lines());
        Matrix4f matrix = pose.last().pose();
        float red = ((hex >> 16) & 255) / 255F;
        float green = ((hex >> 8) & 255) / 255F;
        float blue = (hex & 255) / 255F;

        float sRot = 360F / s;
        float lRot = (float) Math.PI / l;
        Vec3 vec = new Vec3(0, radius, 0);
        for (int k = 0; k < s; k++) {
            vec = vec.yRot((float) Math.toRadians(sRot));
            for (int i = 0; i < l; i++) {
                Vec3 next = vec.xRot(lRot);
                line(out, matrix, vec, next, red, green, blue);
                vec = next;
            }
        }

        Vec3 vec2 = new Vec3(0, radius, 0);
        float sRot2 = (float) Math.PI * 2F / s;
        for (int k = 0; k < l; k++) {
            vec2 = vec2.zRot(lRot);
            for (int i = 0; i < s; i++) {
                Vec3 next = vec2.yRot(sRot2);
                line(out, matrix, vec2, next, red, green, blue);
                vec2 = next;
            }
        }
    }

    private static void line(VertexConsumer out, Matrix4f matrix, Vec3 from, Vec3 to,
            float red, float green, float blue) {
        Vec3 normal = to.subtract(from).normalize();
        out.vertex(matrix, (float) from.x, (float) from.y, (float) from.z)
                .color(red, green, blue, 1F)
                .normal((float) normal.x, (float) normal.y, (float) normal.z).endVertex();
        out.vertex(matrix, (float) to.x, (float) to.y, (float) to.z)
                .color(red, green, blue, 1F)
                .normal((float) normal.x, (float) normal.y, (float) normal.z).endVertex();
    }
}
