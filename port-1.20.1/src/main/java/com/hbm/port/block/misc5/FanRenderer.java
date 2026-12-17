package com.hbm.port.block.misc5;

import com.hbm.port.HbmPort;
import com.hbm.port.client.items1.ClientItemObjMesh;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** {@code RenderFan}: the static frame comes from the block model, the blades are drawn here and spin. */
public final class FanRenderer implements BlockEntityRenderer<FanEntity> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(HbmPort.MOD_ID, "textures/block/fan.png");

    @Override
    public void render(FanEntity fan, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = fan.getBlockState();
        if (!state.hasProperty(FanBlock.FACING)) return;
        ClientItemObjMesh mesh = ClientItemObjMesh.load("models/blocks/fan.obj");
        if (mesh.isEmpty()) return;
        pose.pushPose();
        pose.translate(0.5D, 0.5D, 0.5D);
        applyFacing(pose, state.getValue(FanBlock.FACING));
        pose.translate(-0.5D, -0.5D, -0.5D);
        float rot = fan.prevSpin + (fan.spin - fan.prevSpin) * partial;
        pose.translate(0.5D, 0D, 0.5D);
        pose.mulPose(Axis.YP.rotationDegrees(-rot));
        pose.translate(-0.5D, 0D, -0.5D);
        mesh.draw("Blades", pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light,
                OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        pose.popPose();
    }

    /** The rotations of the original {@code RenderFan} switch (metadata 0 down, 1 up, 2 north, 3 south, 4 west, 5 east). */
    static void applyFacing(PoseStack pose, Direction facing) {
        switch (facing) {
            case DOWN -> pose.mulPose(Axis.XP.rotationDegrees(180F));
            case NORTH -> pose.mulPose(Axis.XP.rotationDegrees(-90F));
            case SOUTH -> pose.mulPose(Axis.XP.rotationDegrees(90F));
            case WEST -> pose.mulPose(Axis.ZP.rotationDegrees(90F));
            case EAST -> pose.mulPose(Axis.ZP.rotationDegrees(-90F));
            default -> { }
        }
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Setup {
        private Setup() { }

        @SubscribeEvent
        public static void register(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(Misc5Registration.FAN_ENTITY.get(), context -> new FanRenderer());
        }
    }
}
