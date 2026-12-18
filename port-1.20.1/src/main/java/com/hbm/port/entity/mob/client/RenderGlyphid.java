package com.hbm.port.entity.mob.client;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.glyphid.EntityGlyphid;
import com.hbm.port.entity.glyphid.EntityGlyphidBehemoth;
import com.hbm.port.entity.glyphid.EntityGlyphidBlaster;
import com.hbm.port.entity.glyphid.EntityGlyphidBombardier;
import com.hbm.port.entity.glyphid.EntityGlyphidBrawler;
import com.hbm.port.entity.glyphid.EntityGlyphidBrenda;
import com.hbm.port.entity.glyphid.EntityGlyphidDigger;
import com.hbm.port.entity.glyphid.EntityGlyphidNuclear;
import com.hbm.port.entity.glyphid.EntityGlyphidScout;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Port of {@code com.hbm.render.entity.mob.RenderGlyphid} (stage 1 and 2 glyphids share it; only
 * the nuclear glyphid has its own renderer in the original).
 *
 * <p>The articulated {@code glyphid.obj} pose is reproduced transform for transform from the
 * original {@code ModelGlyphid.renderModel}: body scale, conditional armour plates from the
 * armour bits, the two arms with their walk-cycle swings, the tilting three-part jaw driven by
 * the attack swing, and the three leg pairs. The GL calls become {@code PoseStack} transforms;
 * lighting enable and cull disable become the no-cull entity cutout render type and the infected
 * subtype's second translucent pass with {@code glyphid_infestation.png} replaces the original
 * render pass. Skin selection follows the original per-subclass {@code getSkin()} textures.</p>
 */
public class RenderGlyphid extends EntityRenderer<EntityGlyphid> {
    protected static final ResourceLocation INFESTED_TEX =
            new ResourceLocation(HbmPort.MOD_ID, "textures/entity/glyphid_infestation.png");
    private static MobObjMesh mesh;

    public RenderGlyphid(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0F;
    }

    protected static MobObjMesh mesh() {
        if (mesh == null) mesh = MobObjMesh.load("models/mobs/glyphid.obj");
        return mesh;
    }

    /** Per-subclass {@code getSkin()} texture of the original glyphid classes. */
    protected ResourceLocation skin(EntityGlyphid glyphid) {
        String name;
        if (glyphid instanceof EntityGlyphidNuclear) name = "glyphid_nuclear";
        else if (glyphid instanceof EntityGlyphidBlaster) name = "glyphid_blaster";
        else if (glyphid instanceof EntityGlyphidBehemoth) name = "glyphid_behemoth";
        else if (glyphid instanceof EntityGlyphidBrenda) name = "glyphid_brenda";
        else if (glyphid instanceof EntityGlyphidBrawler) name = "glyphid_brawler";
        else if (glyphid instanceof EntityGlyphidDigger) name = "glyphid_digger";
        else if (glyphid instanceof EntityGlyphidScout) name = "glyphid_scout";
        else if (glyphid instanceof EntityGlyphidBombardier) name = "glyphid_bombardier";
        else name = "glyphid";
        return new ResourceLocation(HbmPort.MOD_ID, "textures/entity/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(EntityGlyphid glyphid) {
        return skin(glyphid);
    }

    /** Death-swell flash colour of the nuclear renderer; opaque white for the plain renderer. */
    protected int vertexColor(EntityGlyphid glyphid, float partial) {
        return -1;
    }

    /** Extra model-space scale applied before the pose; identity here, nuclear swell below. */
    protected void applyExtraScale(EntityGlyphid glyphid, PoseStack poses, float partial) { }

    /** Extra parts drawn after the body (the nuclear mini-nuke); none here. */
    protected void drawExtra(EntityGlyphid glyphid, PoseStack poses, MultiBufferSource buffers,
                             int light, int overlay, float partial) { }

    @Override
    public void render(EntityGlyphid glyphid, float yaw, float partial, PoseStack poses,
                       MultiBufferSource buffers, int light) {
        poses.pushPose();
        // The 1.7.10 RenderLiving wrapped ModelBase.render in body yaw, scale(-1, -1, 1) and the
        // 1.5078125 drop; the model's own 180 degree flip below is only correct inside that frame.
        float bodyYaw = Mth.rotLerp(partial, glyphid.yBodyRotO, glyphid.yBodyRot);
        poses.mulPose(Axis.YP.rotationDegrees(180F - bodyYaw));
        poses.scale(-1F, -1F, 1F);
        applyExtraScale(glyphid, poses, partial);
        poses.translate(0, -1.5078125F, 0);
        poses.mulPose(Axis.XP.rotationDegrees(180F));
        poses.translate(0, -1.5F, 0);
        int color = vertexColor(glyphid, partial);
        // Vanilla passes getWhiteOverlayProgress, which no glyphid overrides, so the progress is 0.
        // This keeps the hurt flash (the v coordinate) without an unintended tint from partial.
        int overlay = LivingEntityRenderer.getOverlayCoords(glyphid, 0F);
        var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(glyphid)));
        drawBody(glyphid, poses, buffer, light, overlay, color);
        drawExtra(glyphid, poses, buffers, light, overlay, partial);
        if (glyphid.getSubtype() == EntityGlyphid.TYPE_INFECTED) {
            var infestation = buffers.getBuffer(RenderType.entityTranslucent(INFESTED_TEX));
            // The infected pass re-renders the same model with blending, like the original pass.
            poses.pushPose();
            poses.scale(1.0F, 1.0F, 1.0F);
            drawBody(glyphid, poses, infestation, light, overlay, color);
            poses.popPose();
        }
        poses.popPose();
        super.render(glyphid, yaw, partial, poses, buffers, light);
    }

    /** {@code ModelGlyphid.renderModel} transform for transform. */
    protected void drawBody(EntityGlyphid glyphid, PoseStack poses, VertexConsumer buffer,
                            int light, int overlay, int color) {
        MobObjMesh mesh = mesh();
        poses.pushPose();
        double s = glyphid.getGlyphidScale();
        poses.scale((float) s, (float) s, (float) s);
        int armor = glyphid.getArmorBits();
        double walkCycle = glyphid.walkAnimation.position();
        double cy0 = Math.sin(walkCycle % (Math.PI * 2));
        double cy1 = Math.sin(walkCycle % (Math.PI * 2) - Math.PI * 0.5);
        double cy2 = Math.sin(walkCycle % (Math.PI * 2) - Math.PI);
        double cy3 = Math.sin(walkCycle % (Math.PI * 2) - Math.PI * 0.75);
        double bite = Mth.clamp(Math.sin(glyphid.attackAnim * Math.PI * 2 - Math.PI * 0.5), 0, 1) * 20;
        double headTilt = Math.sin(glyphid.attackAnim * Math.PI) * 30;
        PoseStack.Pose pose = poses.last();
        mesh.draw("Body", pose, buffer, light, overlay, color);
        if ((armor & (1 << 0)) > 0) mesh.draw("ArmorFront", pose, buffer, light, overlay, color);
        if ((armor & (1 << 1)) > 0) mesh.draw("ArmorLeft", pose, buffer, light, overlay, color);
        if ((armor & (1 << 2)) > 0) mesh.draw("ArmorRight", pose, buffer, light, overlay, color);

        // LEFT ARM
        poses.pushPose();
        poses.translate(0.25, 0.625, 0.0625);
        poses.mulPose(Axis.YP.rotationDegrees(10F));
        poses.mulPose(Axis.XP.rotationDegrees((float) (35 + cy1 * 20)));
        poses.translate(-0.25, -0.625, -0.0625);
        mesh.draw("ArmLeftUpper", poses.last(), buffer, light, overlay, color);
        poses.translate(0.25, 0.625, 0.4375);
        poses.mulPose(Axis.XP.rotationDegrees((float) (-75 - cy1 * 20 + cy0 * 20)));
        poses.translate(-0.25, -0.625, -0.4375);
        mesh.draw("ArmLeftMid", poses.last(), buffer, light, overlay, color);
        poses.translate(0.25, 0.625, 0.9375);
        poses.mulPose(Axis.XP.rotationDegrees((float) (90 - cy0 * 45)));
        poses.translate(-0.25, -0.625, -0.9375);
        mesh.draw("ArmLeftLower", poses.last(), buffer, light, overlay, color);
        if ((armor & (1 << 3)) > 0) mesh.draw("ArmLeftArmor", poses.last(), buffer, light, overlay, color);
        poses.popPose();

        // RIGHT ARM
        poses.pushPose();
        poses.translate(-0.25, 0.625, 0.0625);
        poses.mulPose(Axis.YN.rotationDegrees(10F));
        poses.mulPose(Axis.XP.rotationDegrees((float) (35 + cy2 * 20)));
        poses.translate(0.25, -0.625, -0.0625);
        mesh.draw("ArmRightUpper", poses.last(), buffer, light, overlay, color);
        poses.translate(-0.25, 0.625, 0.4375);
        poses.mulPose(Axis.XP.rotationDegrees((float) (-75 - cy2 * 20 + cy3 * 20)));
        poses.translate(0.25, -0.625, -0.4375);
        mesh.draw("ArmRightMid", poses.last(), buffer, light, overlay, color);
        poses.translate(-0.25, 0.625, 0.9375);
        poses.mulPose(Axis.XP.rotationDegrees((float) (90 - cy3 * 45)));
        poses.translate(0.25, -0.625, -0.9375);
        mesh.draw("ArmRightLower", poses.last(), buffer, light, overlay, color);
        if ((armor & (1 << 4)) > 0) mesh.draw("ArmRightArmor", poses.last(), buffer, light, overlay, color);
        poses.popPose();

        // JAW
        poses.pushPose();
        poses.translate(0, 0.5, 0.25);
        poses.mulPose(Axis.ZP.rotationDegrees((float) headTilt));
        poses.translate(0, -0.5, -0.25);
        poses.pushPose();
        poses.translate(0, 0.5, 0.25);
        poses.mulPose(Axis.XN.rotationDegrees((float) bite));
        poses.translate(0, -0.5, -0.25);
        mesh.draw("JawTop", poses.last(), buffer, light, overlay, color);
        poses.popPose();
        poses.pushPose();
        poses.translate(0, 0.5, 0.25);
        poses.mulPose(Axis.YP.rotationDegrees((float) bite));
        poses.mulPose(Axis.XP.rotationDegrees((float) bite));
        poses.translate(0, -0.5, -0.25);
        mesh.draw("JawLeft", poses.last(), buffer, light, overlay, color);
        poses.popPose();
        poses.pushPose();
        poses.translate(0, 0.5, 0.25);
        poses.mulPose(Axis.YN.rotationDegrees((float) bite));
        poses.mulPose(Axis.XP.rotationDegrees((float) bite));
        poses.translate(0, -0.5, -0.25);
        mesh.draw("JawRight", poses.last(), buffer, light, overlay, color);
        poses.popPose();
        poses.popPose();

        // LEGS
        double steppy = 15;
        double bend = 60;
        for (int i = 0; i < 3; i++) {
            double c0 = cy0 * (i == 1 ? -1 : 1);
            double c1 = cy1 * (i == 1 ? -1 : 1);
            poses.pushPose();
            poses.translate(0, 0.25, 0);
            poses.mulPose(Axis.YP.rotationDegrees((float) (i * 30 - 15 + c0 * 7.5)));
            poses.mulPose(Axis.ZP.rotationDegrees((float) (steppy + c1 * steppy)));
            poses.translate(0, -0.25, 0);
            mesh.draw("LegLeftUpper", poses.last(), buffer, light, overlay, color);
            poses.translate(0.5625, 0.25, 0);
            poses.mulPose(Axis.ZN.rotationDegrees((float) (bend + c1 * steppy)));
            poses.translate(-0.5625, -0.25, 0);
            mesh.draw("LegLeftLower", poses.last(), buffer, light, overlay, color);
            poses.popPose();

            poses.pushPose();
            poses.translate(0, 0.25, 0);
            poses.mulPose(Axis.YP.rotationDegrees((float) (i * 30 - 45 + c0 * 7.5)));
            poses.mulPose(Axis.ZN.rotationDegrees((float) (steppy - c1 * steppy)));
            poses.translate(0, -0.25, 0);
            mesh.draw("LegRightUpper", poses.last(), buffer, light, overlay, color);
            poses.translate(-0.5625, 0.25, 0);
            poses.mulPose(Axis.ZP.rotationDegrees((float) (bend - c1 * steppy)));
            poses.translate(0.5625, -0.25, 0);
            mesh.draw("LegRightLower", poses.last(), buffer, light, overlay, color);
            poses.popPose();
        }
        poses.popPose();
    }
}
