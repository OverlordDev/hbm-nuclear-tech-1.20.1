package com.hbm.port.client.tesr;

import com.hbm.port.machine.powergen.CombustionEngineEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderCombustionEngine}: Engine, the fluid-tinted Canister and the Hatch.
 * The original tints the canister with its {@code CD_Canister} trait color and swings the
 * hatch by {@code doorAngle} (135 degrees toward open while players use the engine). The
 * port fluid system has no canister trait, so the tank fluid color is used, and the hatch
 * snaps between 0 and 135 degrees on {@code isOn} instead of easing with player use.
 */
final class CombustionEngineRenderer extends TesrRenderer<CombustionEngineEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/combustion_engine.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/combustion_engine.png");

    @Override
    public void render(CombustionEngineEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        faceY(pose, facing(tile.getBlockState()), 90, 270, 180, 0);
        pose.translate(-0.5, 0, 3);

        part(MESH, "Engine", pose, buffers, TEX, light, overlay);
        int tint = tile.tank.getTankType().getColor() | 0xFF000000;
        part(MESH, "Canister", pose, buffers, TEX, light, overlay, tint);

        pose.pushPose();
        pose.translate(1, 0, -2.6875);
        rotY(pose, -(tile.isOn ? 135 : 0));
        pose.translate(-1, 0, 2.6875);
        part(MESH, "Hatch", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.popPose();
    }
}
