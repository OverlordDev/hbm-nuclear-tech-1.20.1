package com.hbm.port.client.tesr;

import com.hbm.port.block.legacy3.Lpw2Entity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderLPW2}: the whole sway/bell/piston/rotor/turbine choreography is
 * transcribed from the original (it reads no tile entity fields, only world time), including
 * the shroud flaps, suspensions, servers and the scrolling error screen. The GL texture
 * matrix scroll on Screen becomes a UV offset. The original's commented-out terminal screen
 * stays commented out.
 */
final class Lpw2Renderer extends TesrRenderer<Lpw2Entity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/lpw2.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/lpw2.png");
    private static final ResourceLocation TEX_ERROR = tex("textures/models/machines/lpw2_term_error.png");

    @Override
    public void render(Lpw2Entity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        faceY(pose, facing(tile.getBlockState()), 90, 270, 180, 0);

        double time = tile.getLevel() == null ? partial : tile.getLevel().getGameTime() % 1000000;

        double swayTimer = ((time + partial) / 3D) % (Math.PI * 4);
        double sway = (Math.sin(swayTimer) + Math.sin(swayTimer * 2) + Math.sin(swayTimer * 4) + 2.23255D) * 0.5;

        double bellTimer = ((time + partial) / 5D) % (Math.PI * 4);
        double h = (Math.sin(bellTimer + Math.PI) + Math.sin(bellTimer * 1.5D)) / 1.90596D;
        double v = (Math.sin(bellTimer) + Math.sin(bellTimer * 1.5D)) / 1.90596D;

        double pistonTimer = ((time + partial) / 5D) % (Math.PI * 2);
        double piston = sps(pistonTimer);
        double rotorTimer = ((time + partial) / 5D) % (Math.PI * 16);
        double rotor = (sps(rotorTimer) + rotorTimer / 2D - 1) / 25.1327412287D;
        double turbine = ((time + partial) % 100) / 100D;

        part(MESH, "Frame", pose, buffers, TEX, light, overlay);
        mainAssembly(pose, buffers, light, overlay, sway, h, v, piston, rotor, turbine);

        pose.pushPose();
        pose.translate(-2.9375, 0, 2.375);
        rotY(pose, sway * 10);
        pose.translate(2.9375, 0, -2.375);
        part(MESH, "WireLeft", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.pushPose();
        pose.translate(2.9375, 0, 2.375);
        rotY(pose, sway * -10);
        pose.translate(-2.9375, 0, -2.375);
        part(MESH, "WireRight", pose, buffers, TEX, light, overlay);
        pose.popPose();

        double coverTimer = ((time + partial) / 5D) % (Math.PI * 4);
        double cover = (Math.sin(coverTimer) + Math.sin(coverTimer * 2) + Math.sin(coverTimer * 4)) * 0.5;

        pose.pushPose();
        pose.translate(0, 0, -cover * 0.125);
        part(MESH, "Cover", pose, buffers, TEX, light, overlay);
        pose.popPose();

        scaled(pose, buffers, light, overlay, "SuspensionCoverFront", 0, 0, 3.5, 1, 1, (3 + cover * 0.125) / 3);
        scaled(pose, buffers, light, overlay, "SuspensionCoverBack", 0, 0, -5.5, 1, 1, (1.5 - cover * 0.125) / 1.5);
        scaled(pose, buffers, light, overlay, "SuspensionBackOuter", 0, 0, -9, 1, 1, (1.25 - sway * 0.125) / 1.25);
        scaled(pose, buffers, light, overlay, "SuspensionBackCenter", 0, 0, -9.5, 1, 1, (1.75 - sway * 0.125) / 1.75);

        double serverTimer = ((time + partial) / 2D) % (Math.PI * 4);
        double sx = (Math.sin(serverTimer + Math.PI) + Math.sin(serverTimer * 1.5D)) / 1.90596D;
        double sy = (Math.sin(serverTimer) + Math.sin(serverTimer * 1.5D)) / 1.90596D;
        double serverSway = 0.0625D * 0.25D;

        server(pose, buffers, light, overlay, "Server1", sx * serverSway, sy * serverSway);
        server(pose, buffers, light, overlay, "Server2", -sy * serverSway, sx * serverSway);
        server(pose, buffers, light, overlay, "Server3", sy * serverSway, -sx * serverSway);
        server(pose, buffers, light, overlay, "Server4", -sx * serverSway, -sy * serverSway);

        double errorTimer = (time + partial) / 3D;
        pose.pushPose();
        pose.translate(sy * serverSway, 0, sx * serverSway);
        part(MESH, "Monitor", pose, buffers, TEX, light, overlay);
        float scroll = (float) ((sps(errorTimer) + errorTimer / 2D) % 1);
        MESH.draw("Screen", pose.last(), buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(TEX_ERROR)), light, overlay, -1, 0F, scroll);
        pose.popPose();

        pose.popPose();
    }

    private void server(PoseStack pose, MultiBufferSource buffers, int light, int overlay, String name, double x, double z) {
        pose.pushPose();
        pose.translate(x, 0, z);
        part(MESH, name, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }

    private void scaled(PoseStack pose, MultiBufferSource buffers, int light, int overlay, String name,
                        double px, double py, double pz, double sx, double sy, double sz) {
        pose.pushPose();
        pose.translate(px, py, pz);
        pose.scale((float) sx, (float) sy, (float) sz);
        pose.translate(-px, -py, -pz);
        part(MESH, name, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }

    private void mainAssembly(PoseStack pose, MultiBufferSource buffers, int light, int overlay,
                              double sway, double h, double v, double piston, double rotor, double turbine) {
        pose.pushPose();
        pose.translate(0, 0, -sway * 0.125);
        part(MESH, "Center", pose, buffers, TEX, light, overlay);

        pose.pushPose();
        pose.translate(0, 3.5, 0);

        pose.pushPose();
        rotZ(pose, -rotor * 360);
        pose.translate(0, -3.5, 0);
        part(MESH, "Rotor", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.pushPose();
        rotZ(pose, turbine * 360);
        pose.translate(0, -3.5, 0);
        part(MESH, "TurbineFront", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.pushPose();
        rotZ(pose, -turbine * 360);
        pose.translate(0, -3.5, 0);
        part(MESH, "TurbineBack", pose, buffers, TEX, light, overlay);
        pose.popPose();

        pose.popPose();

        pose.pushPose();
        pose.translate(0, 0, piston * 0.375D + 0.375D);
        part(MESH, "Piston", pose, buffers, TEX, light, overlay);
        pose.popPose();

        bell(pose, buffers, light, overlay, h, v);
        pose.popPose();

        shroud(pose, buffers, light, overlay, h, v);
    }

    private void bell(PoseStack pose, MultiBufferSource buffers, int light, int overlay, double h, double v) {
        pose.pushPose();
        pose.translate(0, 3.5, 2.75);
        rotY(pose, v * 2);
        rotX(pose, h * 2);
        pose.translate(0, -3.5, -2.75);
        part(MESH, "Engine", pose, buffers, TEX, light, overlay);
        pose.popPose();
    }

    private void shroud(PoseStack pose, MultiBufferSource buffers, int light, int overlay, double h, double v) {
        double magnitude = 0.125D;
        double rotation = 5D;
        double offset = 10D;

        pose.pushPose();
        pose.translate(0, -h * magnitude, 0);
        part(MESH, "ShroudH", pose, buffers, TEX, light, overlay);
        flap(pose, buffers, light, overlay, 90 + 22.5D, rotation * v + offset);
        flap(pose, buffers, light, overlay, 90 - 22.5D, rotation * v + offset);
        flap(pose, buffers, light, overlay, 270 + 22.5D, rotation * -v + offset);
        flap(pose, buffers, light, overlay, 270 - 22.5D, rotation * -v + offset);
        pose.popPose();

        pose.pushPose();
        pose.translate(v * magnitude, 0, 0);
        part(MESH, "ShroudV", pose, buffers, TEX, light, overlay);
        flap(pose, buffers, light, overlay, 22.5D, rotation * h + offset);
        flap(pose, buffers, light, overlay, -22.5D, rotation * h + offset);
        flap(pose, buffers, light, overlay, 180 + 22.5D, rotation * -h + offset);
        flap(pose, buffers, light, overlay, 180 - 22.5D, rotation * -h + offset);
        pose.popPose();

        double length = 0.6875D;
        scaled(pose, buffers, light, overlay, "SuspensionLeft", -2.625, 0, 0, (length + v * magnitude) / length, 1, 1);
        scaled(pose, buffers, light, overlay, "SuspensionRight", 2.625, 0, 0, (length - v * magnitude) / length, 1, 1);
        scaled(pose, buffers, light, overlay, "SuspensionTop", 0, 6.125, 0, 1, (length + h * magnitude) / length, 1);
        scaled(pose, buffers, light, overlay, "SuspensionBottom", 0, 0.875, 0, 1, (length - h * magnitude) / length, 1);
    }

    private void flap(PoseStack pose, MultiBufferSource buffers, int light, int overlay, double position, double rotation) {
        pose.pushPose();
        pose.translate(0, 3.5, 0);
        rotZ(pose, position);
        pose.translate(0, -3.5, 0);
        pose.translate(0, 6.96875, 8.5);
        rotX(pose, rotation);
        pose.translate(0, -6.96875, -8.5);
        part(MESH, "Flap", pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
