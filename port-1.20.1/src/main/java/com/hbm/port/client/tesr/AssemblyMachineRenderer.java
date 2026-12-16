package com.hbm.port.client.tesr;

import com.hbm.port.machine.assembly.AssemblyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderAssemblyMachine}: Base, Frame when something is built on top, the ring and
 * both arms. Drawn in the original idle pose (all angles zero); the client-side arm animation
 * and the floating recipe icon are not ported.
 */
final class AssemblyMachineRenderer extends Render3BaseRenderer<AssemblyEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/assembly_machine.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/assembly_machine.png");
    private static final String[] MOVING = {"Ring", "ArmLower1", "ArmUpper1", "Head1", "Spike1",
            "ArmLower2", "ArmUpper2", "Head2", "Spike2"};

    @Override
    public void render(AssemblyEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        rotY(pose, 90);
        faceY(pose, horizontalFacing(tile.getBlockState()), 0, 180, 90, 270);
        part(MESH, "Base", pose, buffers, TEX, light, overlay);
        if (blockAbove(tile, 3)) part(MESH, "Frame", pose, buffers, TEX, light, overlay);
        for (String name : MOVING) part(MESH, name, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }
}
