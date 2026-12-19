package com.hbm.port.client.tesr;

import com.hbm.port.HbmPort;
import com.hbm.port.missile.assembly.MissileAssemblyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Port of {@code com.hbm.render.tileentity.RenderMissileAssembly}'s machine model, with the
 * original orientation (north 180, west 270, south 0, east 90).
 *
 * <p>The assembled-missile preview and the strut rack depend on the missile pronting system
 * and are not ported yet.</p>
 */
public final class MissileAssemblyRenderer implements BlockEntityRenderer<MissileAssemblyEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            HbmPort.MOD_ID, "textures/models/missile_assembly.png");
    private static TesrObjMesh mesh;

    public MissileAssemblyRenderer(BlockEntityRendererProvider.Context context) { }

    @Override
    public void render(MissileAssemblyEntity assembly, float partial, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        if (mesh == null) mesh = TesrObjMesh.get("models/missile_assembly.obj");
        BlockState state = assembly.getBlockState();

        pose.pushPose();
        pose.translate(0.5D, 0D, 0.5D);
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            int degrees = switch (state.getValue(BlockStateProperties.HORIZONTAL_FACING)) {
                case NORTH -> 180;
                case WEST -> 270;
                case EAST -> 90;
                default -> 0;
            };
            pose.mulPose(Axis.YP.rotationDegrees(degrees));
        }
        mesh.drawAll(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),
                light, overlay, -1);
        pose.popPose();
    }
}
