package com.hbm.port.client.tesr;

import com.hbm.port.machine.gascent.GasCentEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of {@code RenderCentrifuge}: {@code machine_centrifuge} draws centrifuge.obj and
 * {@code machine_gascent} rotates 180 degrees and draws the Centrifuge and Flag groups of
 * gascent.obj, exactly like the original entity-class branch.
 */
final class CentrifugeRenderer extends Render3BaseRenderer<BlockEntity> {
    private static final TesrObjMesh CENTRIFUGE = TesrObjMesh.get("models/machines/centrifuge.obj");
    private static final TesrObjMesh GASCENT = TesrObjMesh.get("models/machines/gascent.obj");
    private static final ResourceLocation CENTRIFUGE_TEX = tex("textures/models/machines/centrifuge.png");
    private static final ResourceLocation GASCENT_TEX = tex("textures/models/machines/gascent.png");

    @Override
    public void render(BlockEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 90, 270, 180, 0);
        if (tile instanceof GasCentEntity) {
            rotY(pose, 180);
            part(GASCENT, "Centrifuge", pose, buffers, GASCENT_TEX, light, overlay);
            part(GASCENT, "Flag", pose, buffers, GASCENT_TEX, light, overlay);
        } else {
            all(CENTRIFUGE, pose, buffers, CENTRIFUGE_TEX, light, overlay);
        }
        pose.popPose();
    }
}
