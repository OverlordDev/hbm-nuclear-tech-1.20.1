package com.hbm.port.client.tesr;

import com.hbm.port.machine.oreproc.ArcFurnaceEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderArcFurnace}: Furnace, hot/cold contents, the lifting Lid (bob while
 * progressing), the three electrode rings and the fresh/used/depleted electrode parts and
 * the three swaying cables. All named parts use the original part names. The port entity
 * syncs {@code lid}, {@code electrodes}, {@code hasMaterial} and {@code liquids} directly;
 * the original client lid easing ({@code syncLid}/approachNum) is not replayed, the synced
 * lid is used as-is.
 */
final class ArcFurnaceRenderer extends Render3BaseRenderer<ArcFurnaceEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/arc_furnace.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/arc_furnace.png");

    @Override
    public void render(ArcFurnaceEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 90, 270, 180, 0);
        part(MESH, "Furnace", pose, buffers, TEX, light, overlay);

        if (!tile.liquids.isEmpty()) {
            double amount = ArcFurnaceEntity.getStackAmount(tile.liquids);
            pose.pushPose();
            pose.translate(0, -1.75D + amount * 1.75D / (double) ArcFurnaceEntity.MAX_LIQUID, 0);
            part(MESH, "ContentsHot", pose, buffers, TEX, FULL, overlay);
            pose.popPose();
        } else if (tile.hasMaterial) {
            part(MESH, "ContentsCold", pose, buffers, TEX, light, overlay);
        }

        pose.pushPose();
        pose.translate(0, 2D * tile.lid, 0);
        double t = time(tile, partial);
        if (tile.isProgressing) pose.translate(0, 0, Math.sin(t) * 0.005D);
        part(MESH, "Lid", pose, buffers, TEX, light, overlay);

        byte[] electrodes = tile.electrodes;
        for (int i = 0; i < 3; i++) {
            if (electrodes[i] != ArcFurnaceEntity.ELECTRODE_NONE) {
                part(MESH, "Ring" + (i + 1), pose, buffers, TEX, light, overlay);
            }
        }
        for (int i = 0; i < 3; i++) {
            if (electrodes[i] == ArcFurnaceEntity.ELECTRODE_FRESH) {
                part(MESH, "Electrode" + (i + 1), pose, buffers, TEX, light, overlay);
            }
        }
        for (int i = 0; i < 3; i++) {
            if (electrodes[i] == ArcFurnaceEntity.ELECTRODE_USED) {
                part(MESH, "Electrode" + (i + 1) + "Hot", pose, buffers, TEX, FULL, overlay);
            }
        }
        for (int i = 0; i < 3; i++) {
            if (electrodes[i] == ArcFurnaceEntity.ELECTRODE_DEPLETED) {
                part(MESH, "Electrode" + (i + 1) + "Short", pose, buffers, TEX, FULL, overlay);
            }
        }
        double sway = tile.isProgressing ? Math.sin(t / 2D) * 30D : 0D;
        double[] zOff = {0.5D, 0D, -0.5D};
        for (int i = 0; i < 3; i++) {
            if (electrodes[i] == ArcFurnaceEntity.ELECTRODE_NONE) continue;
            pose.pushPose();
            pose.translate(0, 5.5, zOff[i]);
            if (tile.isProgressing) rotX(pose, sway);
            pose.translate(0, -5.5, -zOff[i]);
            part(MESH, "Cable" + (i + 1), pose, buffers, TEX, light, overlay);
            pose.popPose();
        }
        pose.popPose();
        pose.popPose();
    }
}
