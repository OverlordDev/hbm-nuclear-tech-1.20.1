package com.hbm.port.client.tesr;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.oreproc.CrystallizerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Locale;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderCrystallizer}: Body, the client-ticked Spinner and the fluid overlay
 * while the spinner turns. The port's 1.7.10 {@code tank.getTankType().getTexture()} is the
 * {@code textures/gui/fluids/<name>.png} table of {@code FluidType}.
 */
final class CrystallizerRenderer extends Render3BaseRenderer<CrystallizerEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/acidizer.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/acidizer.png");

    private static ResourceLocation fluidTexture(String name) {
        return ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID,
                "textures/gui/fluids/" + name.toLowerCase(Locale.ROOT) + ".png");
    }

    @Override
    public void render(CrystallizerEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        beginFacing(pose, tile.getBlockState(), 90, 270, 180, 0);
        part(MESH, "Body", pose, buffers, TEX, light, overlay);

        pose.pushPose();
        rotY(pose, lerp(tile.prevAngle, tile.angle, partial));
        part(MESH, "Spinner", pose, buffers, TEX, light, overlay);
        pose.popPose();

        if (tile.prevAngle != tile.angle && tile.tank.getTankType() != HbmFluids.NONE) {
            ResourceLocation fluid = fluidTexture(tile.tank.getTankType().getName());
            var out = buffers.getBuffer(RenderType.entityTranslucent(fluid));
            MESH.draw("Fluid", pose.last(), out, light, overlay, -1);
        }
        pose.popPose();
    }
}
