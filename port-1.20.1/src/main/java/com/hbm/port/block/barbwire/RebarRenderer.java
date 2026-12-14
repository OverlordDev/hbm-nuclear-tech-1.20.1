package com.hbm.port.block.barbwire;

import com.hbm.port.HbmPort;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RebarRenderer implements BlockEntityRenderer<RebarEntity> {
    private static final ResourceLocation FILL = ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "block/rebar_fill");

    @SubscribeEvent
    public static void models(ModelEvent.RegisterAdditional event) {
        event.register(FILL);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(BarbwireRegistration.REBAR_ENTITY.get(), context -> new RebarRenderer());
    }

    @Override
    public void render(RebarEntity entity, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (entity.fillHeight() <= 0) return;
        Minecraft client = Minecraft.getInstance();
        pose.pushPose();
        pose.scale(1, entity.fillHeight(), 1);
        client.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.solid()),
                Blocks.AIR.defaultBlockState(), client.getModelManager().getModel(FILL), 1, 1, 1, light, overlay);
        pose.popPose();
    }
}
