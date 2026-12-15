package com.hbm.port.block.pile;

import com.hbm.port.HbmPort;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PileRenderer implements BlockEntityRenderer<DeviceEntity> {
    private static final List<ResourceLocation> PARTS = List.of("loader_loader", "loader_lever", "loader_slider", "loader_rod",
            "vent_pipe", "vent_fan", "control_base", "control_rod").stream()
            .map(name -> ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "block/pile_" + name)).toList();

    @SubscribeEvent public static void models(ModelEvent.RegisterAdditional event) { PARTS.forEach(event::register); }
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(PileRegistration.MACHINE.get(), context -> new PileRenderer());
    }

    private void draw(int part, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft client = Minecraft.getInstance();
        client.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.cutout()),
                Blocks.AIR.defaultBlockState(), client.getModelManager().getModel(PARTS.get(part)), 1, 1, 1, light, overlay);
    }

    @Override public void render(DeviceEntity e, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(switch (e.facing()) {
            case NORTH -> 90;
            case SOUTH -> 270;
            case WEST -> 180;
            default -> 0;
        }));
        pose.translate(-0.5, 0, -0.5);
        double position = Mth.lerp(partial, e.previous, e.travel);
        if (e.type() == 0) {
            draw(0, pose, buffers, light, overlay);
            pose.pushPose();
            pose.translate(0.3125, 0.5, 0);
            pose.mulPose(Axis.ZP.rotationDegrees((float) position * 90));
            pose.translate(-0.3125, -0.5, 0);
            draw(1, pose, buffers, light, overlay);
            pose.popPose();
            pose.translate(position * -0.5, 0, 0);
            draw(2, pose, buffers, light, overlay);
            if (!e.stack.isEmpty()) draw(3, pose, buffers, light, overlay);
        } else if (e.type() == 1) {
            draw(4, pose, buffers, light, overlay);
            pose.translate(0.5, 0, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partial, e.lastFan, e.fan)));
            pose.translate(-0.5, 0, -0.5);
            draw(5, pose, buffers, light, overlay);
        } else {
            draw(6, pose, buffers, light, overlay);
            pose.translate(0, position * 0.75, 0);
            draw(7, pose, buffers, light, overlay);
        }
        pose.popPose();
    }
}
