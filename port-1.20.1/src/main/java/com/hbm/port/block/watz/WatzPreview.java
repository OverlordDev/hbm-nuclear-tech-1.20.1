package com.hbm.port.block.watz;

import com.hbm.port.HbmPort;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WatzPreview implements BlockEntityRenderer<WatzStructure.Checker> {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(WatzRegistration.CHECKER.get(), context -> new WatzPreview());
    }

    @Override public int getViewDistance() { return 256; }

    @Override public void render(WatzStructure.Checker checker, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var renderer = Minecraft.getInstance().getBlockRenderer();
        for (BlockPos d : WatzBlock.CELLS) {
            if (d.equals(BlockPos.ZERO) || !checker.getLevel().isEmptyBlock(checker.getBlockPos().offset(d))) continue;
            pose.pushPose();
            pose.translate(d.getX() + 11D / 32, d.getY() + 11D / 32, d.getZ() + 11D / 32);
            pose.scale(5F / 16, 5F / 16, 5F / 16);
            renderer.renderSingleBlock(WatzStructure.component(d), pose, buffers, light, overlay);
            pose.popPose();
        }
    }
}
