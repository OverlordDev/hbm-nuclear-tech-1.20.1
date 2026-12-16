package com.hbm.port.client.tesr;

import com.hbm.port.block.bomb.nuke.NukeCloud;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Ports of {@code RenderCloudFleija}, {@code RenderCloudSolinium} and
 * {@code RenderCloudRainbow} over the port's combined {@link NukeCloud} entity.
 * {@code sphere_new.obj} (Fleija/Solinium) and {@code Sphere.obj} (rainbow) are the original
 * meshes. The originals disabled lighting/texturing and drew solid GL colours; the port
 * draws the meshes through a white-textured emissive bucket at full brightness, with the
 * additive SRC_ALPHA/ONE layers using the same lightning-transparency bucket as
 * {@link TesrBeam} (colour alpha stands in for the original {@code glColor4f} alpha).
 * The original frustum check was ignored ({@code ignoreFrustumCheck}); {@link #shouldRender}
 * keeps that behaviour. Smooth/flat shading toggles have no 1.20.1 equivalent.
 */
public final class NukeCloudRenderer extends EntityRenderer<NukeCloud> {
    private static final ResourceLocation WHITE =
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");
    private static final TesrObjMesh SPHERE_NEW = TesrObjMesh.get("models/sphere_new.obj");
    private static final TesrObjMesh SPHERE = TesrObjMesh.get("models/sphere.obj");

    public NukeCloudRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0F;
    }

    @Override
    public void render(NukeCloud entity, float entityYaw, float partial, PoseStack pose,
            MultiBufferSource buffers, int light) {
        switch (entity.getCloudType()) {
            case FLEIJA -> renderFleija(entity, partial, pose, buffers);
            case SOLINIUM -> renderSolinium(entity, partial, pose, buffers);
            case RAINBOW -> renderRainbow(entity, pose, buffers);
        }
    }

    /** {@code RenderCloudFleija}. */
    private static void renderFleija(NukeCloud cloud, float partial, PoseStack pose, MultiBufferSource buffers) {
        double baseScale = (cloud.getAge() + partial) * 2D;
        int maxAge = cloud.getMaxAge();
        double ageScale = maxAge == 0 ? 0D : baseScale / maxAge;

        pose.pushPose();
        double scale = ageScale * 1.2D;
        if (scale > 1D) scale = Math.max(1D - (scale - 1D) * 5D, 0D);
        scale *= 2D * baseScale;
        pose.scale((float) scale, (float) scale, (float) scale);
        draw(SPHERE_NEW, pose, buffers, false, 0xFF00FFFF);
        int outerColor = 0xFF002020;
        float outerScale = 1.05F;
        for (int i = 0; i < 3; i++) {
            pose.scale(outerScale, outerScale, outerScale);
            draw(SPHERE_NEW, pose, buffers, true, outerColor);
        }
        pose.popPose();

        pose.pushPose();
        double shockwave = 5D * baseScale;
        pose.scale((float) shockwave, (float) shockwave, (float) shockwave);
        float shockTint = (float) ((1F - ageScale) * 0.75F);
        int t = Mth.clamp(Math.round(shockTint * 255F), 0, 255);
        draw(SPHERE_NEW, pose, buffers, false, 0xFF000000 | (t << 16) | (t << 8) | t);
        pose.popPose();
    }

    /** {@code RenderCloudSolinium}. */
    private static void renderSolinium(NukeCloud cloud, float partial, PoseStack pose, MultiBufferSource buffers) {
        pose.pushPose();
        float scale = cloud.getAge() + partial;
        pose.scale(scale, scale, scale);
        draw(SPHERE_NEW, pose, buffers, false, 0xFF27FFDA);
        float outerScale = 1.025F;
        for (int i = 0; i < 3; i++) {
            pose.scale(outerScale, outerScale, outerScale);
            draw(SPHERE_NEW, pose, buffers, true, 0x2027FFDA);
        }
        pose.popPose();
    }

    /** {@code RenderCloudRainbow}: age-scaled Sphere.obj with a random base colour and five additive layers. */
    private static void renderRainbow(NukeCloud cloud, PoseStack pose, MultiBufferSource buffers) {
        RandomSource rand = cloud.level() != null ? cloud.level().random : RandomSource.create();
        pose.pushPose();
        float age = cloud.getAge();
        pose.scale(age, age, age);
        int color = nextColor(rand);
        draw(SPHERE, pose, buffers, false, color);
        pose.scale(0.5F, 0.5F, 0.5F);
        draw(SPHERE, pose, buffers, false, color);
        pose.scale(1F / 0.5F, 1F / 0.5F, 1F / 0.5F);
        for (float i = 0.6F; i <= 1F; i += 0.1F) {
            int layer = nextColor(rand);
            pose.scale(i, i, i);
            draw(SPHERE, pose, buffers, true, layer);
            pose.scale(1F / i, 1F / i, 1F / i);
        }
        pose.popPose();
    }

    private static int nextColor(RandomSource rand) {
        return 0xFF000000 | (rand.nextInt(256) << 16) | (rand.nextInt(256) << 8) | rand.nextInt(256);
    }

    private static void draw(TesrObjMesh mesh, PoseStack pose, MultiBufferSource buffers,
            boolean additive, int color) {
        var type = additive ? TesrBeam.SOLID_TYPE : RenderType.entityTranslucent(WHITE);
        var out = buffers.getBuffer(type);
        mesh.drawAll(pose.last(), out, 0xF000F0, OverlayTexture.NO_OVERLAY, color);
    }

    @Override
    public boolean shouldRender(NukeCloud entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(NukeCloud entity) {
        return WHITE;
    }
}
