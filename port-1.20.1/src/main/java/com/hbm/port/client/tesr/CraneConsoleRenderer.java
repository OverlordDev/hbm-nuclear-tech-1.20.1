package com.hbm.port.client.tesr;

import com.hbm.port.machine.rbmk.RbmkCraneConsoleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderCraneConsole}: the console with tilting joystick, heat/enrichment
 * meters and status lamps, plus the full reactor crane (girder span, tube stack, carriage
 * and lift) drawn at the linked column when set up. Transforms and lamp colors are
 * transcribed; the OBJ group is {@code Joystick} (the original code asks for {@code JoyStick},
 * which the HFR loader would not match, so the joystick was silently missing in 1.7.10).
 * Lamp parts are drawn unlit and tinted, standing in for the original's unlit glColor pass.
 */
final class CraneConsoleRenderer extends TesrRenderer<RbmkCraneConsoleEntity> {
    private static final TesrObjMesh CONSOLE = TesrObjMesh.get("models/rbmk/crane_console.obj");
    private static final TesrObjMesh CRANE = TesrObjMesh.get("models/rbmk/crane.obj");
    private static final ResourceLocation TEX_CONSOLE = tex("textures/models/machines/crane_console.png");
    private static final ResourceLocation TEX_CRANE = tex("textures/models/machines/rbmk_crane.png");

    @Override
    public void render(RbmkCraneConsoleEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var pos = tile.getBlockPos();
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        int teFacing = switch (facing(tile.getBlockState())) {
            case SOUTH -> 270;
            case WEST -> 180;
            case EAST -> 0;
            default -> 90;
        };
        rotY(pose, teFacing);
        pose.translate(0.5, 0, 0);

        part(CONSOLE, "Console_Coonsole", pose, buffers, TEX_CONSOLE, light, overlay);

        pose.pushPose();
        pose.translate(0.75, 1, 0);
        rotZ(pose, lerp(tile.lastTiltFront, tile.tiltFront, partial));
        rotX(pose, lerp(tile.lastTiltLeft, tile.tiltLeft, partial));
        pose.translate(-0.75, -1.015, 0);
        part(CONSOLE, "Joystick", pose, buffers, TEX_CONSOLE, light, overlay);
        pose.popPose();

        double wobble = Math.sin(System.currentTimeMillis() * 0.01 % 360) * 180 / Math.PI * 0.05;
        pose.pushPose();
        pose.translate(0, 1.25, 0.75);
        rotX(pose, wobble + 135 - 270 * tile.loadedHeat);
        pose.translate(0, -1.25, -0.75);
        part(CONSOLE, "Meter1", pose, buffers, TEX_CONSOLE, light, overlay);
        pose.popPose();

        pose.pushPose();
        pose.translate(0, 1.25, 0.25);
        rotX(pose, wobble + 135 - 270 * tile.loadedEnrichment);
        pose.translate(0, -1.25, -0.25);
        part(CONSOLE, "Meter2", pose, buffers, TEX_CONSOLE, light, overlay);
        pose.popPose();

        int lamp1 = tile.isCraneLoading() ? 0xFFCCCC00 : tile.hasItemLoaded() ? 0xFF00FF00 : 0xFF001A00;
        int lamp2 = tile.isAboveValidTarget() ? 0xFF00FF00 : 0xFFFF0000;
        part(CONSOLE, "Lamp1", pose, buffers, TEX_CONSOLE, FULL, overlay, lamp1);
        part(CONSOLE, "Lamp2", pose, buffers, TEX_CONSOLE, FULL, overlay, lamp2);

        pose.popPose();

        if (tile.setUpCrane) {
            pose.pushPose();
            pose.translate(0.5, -1, 0.5);
            rotY(pose, teFacing);
            pose.translate(-pos.getX() + tile.centerX, -pos.getY() + tile.centerY + 1, -pos.getZ() + tile.centerZ);
            rotY(pose, teFacing);

            double posX = lerp(tile.lastPosFront, tile.posFront, partial);
            double posZ = lerp(tile.lastPosLeft, tile.posLeft, partial);
            pose.translate(-posX, 0, posZ);
            int off = tile.craneRotationOffset;
            rotY(pose, off);

            pose.pushPose();
            rotY(pose, -off);
            int girderSpan;
            switch (off) {
                case 90 -> {
                    girderSpan = tile.spanL + tile.spanR + 1;
                    pose.translate(0, 0, -posZ - tile.spanR);
                }
                case 180 -> {
                    girderSpan = tile.spanF + tile.spanB + 1;
                    pose.translate(posX - tile.spanF, 0, 0);
                }
                case 270 -> {
                    girderSpan = tile.spanL + tile.spanR + 1;
                    pose.translate(0, 0, -posZ + tile.spanL);
                }
                default -> {
                    girderSpan = tile.spanF + tile.spanB + 1;
                    pose.translate(posX + tile.spanB, 0, 0);
                }
            }
            rotY(pose, off);
            for (int i = 0; i < girderSpan; i++) {
                part(CRANE, "Girder", pose, buffers, TEX_CRANE, light, overlay);
                pose.translate(-1, 0, 0);
            }
            pose.popPose();

            part(CRANE, "Main", pose, buffers, TEX_CRANE, light, overlay);

            pose.pushPose();
            for (int i = 0; i < tile.height - 6; i++) {
                part(CRANE, "Tube", pose, buffers, TEX_CRANE, light, overlay);
                pose.translate(0, 1, 0);
            }
            pose.translate(0, -1, 0);
            part(CRANE, "Carriage", pose, buffers, TEX_CRANE, light, overlay);
            pose.popPose();

            pose.translate(0, -3.25 * (1 - lerp(tile.lastProgress, tile.progress, partial)), 0);
            part(CRANE, "Lift", pose, buffers, TEX_CRANE, light, overlay);

            pose.popPose();
        }
    }
}
