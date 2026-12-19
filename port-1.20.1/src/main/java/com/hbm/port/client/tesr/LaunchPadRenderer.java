package com.hbm.port.client.tesr;

import com.hbm.port.HbmPort;
import com.hbm.port.missile.LaunchPadEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Port of {@code com.hbm.render.tileentity.RenderLaunchPad}: the silo model of the compact
 * launch pad and the missile preview above it, oriented like the original (north 90, south 270,
 * west 180, east 0).
 */
public final class LaunchPadRenderer implements BlockEntityRenderer<LaunchPadEntity> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "textures/models/launchpad/silo.png");
    private static TesrObjMesh mesh;

    public LaunchPadRenderer(BlockEntityRendererProvider.Context context) { }

    @Override
    public void render(LaunchPadEntity pad, float partial, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        if (mesh == null) mesh = TesrObjMesh.get("models/weapons/launch_pad_silo.obj");
        BlockState state = pad.getBlockState();

        pose.pushPose();
        pose.translate(0.5D, 0D, 0.5D);
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            int degrees = switch (state.getValue(BlockStateProperties.HORIZONTAL_FACING)) {
                case NORTH -> 90;
                case SOUTH -> 270;
                case WEST -> 180;
                default -> 0;
            };
            pose.mulPose(Axis.YP.rotationDegrees(degrees));
        }

        mesh.drawAll(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),
                light, overlay, -1);

        ItemStack missile = pad.getItem(LaunchPadEntity.SLOT_MISSILE);
        if (!missile.isEmpty()) {
            pose.pushPose();
            pose.translate(0D, 1D, 0D);
            Minecraft.getInstance().getItemRenderer().renderStatic(missile,
                    ItemDisplayContext.FIXED, light, overlay, pose, buffers, pad.getLevel(), 0);
            pose.popPose();
        }
        pose.popPose();
    }
}
