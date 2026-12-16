package com.hbm.port.client.tesr;

import com.hbm.port.machine.flare.FlareEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderGasFlare}: fixed 180 Y turn (the original ignores metadata) and
 * flare_stack.obj with flare_stack.png, culling disabled. The original {@code tilted}
 * foundation wobble has no port entity counterpart ({@code TileEntityLoadedBase.tilted}) and
 * is omitted, as in the render3 refinery.
 */
final class FlareRenderer extends Render3BaseRenderer<FlareEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/flare_stack.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/flare_stack.png");

    @Override
    public void render(FlareEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5D, 0D, 0.5D);
        rotY(pose, 180);
        all(MESH, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
