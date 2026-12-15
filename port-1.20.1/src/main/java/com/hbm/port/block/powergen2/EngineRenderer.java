package com.hbm.port.block.powergen2;

import com.hbm.port.HbmPort;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EngineRenderer implements BlockEntityRenderer<Engine> {
    private static final List<Machine> STIRLINGS = List.of(Machine.STIRLING, Machine.STEEL, Machine.CREATIVE);

    private static ResourceLocation model(Machine kind, String part) {
        return ResourceLocation.fromNamespaceAndPath("hbm", "block/powergen2/" + kind.id + "_" + part);
    }

    @SubscribeEvent public static void models(ModelEvent.RegisterAdditional event) {
        for (String part : List.of("flywheel", "shaft", "transmission", "piston")) event.register(model(Machine.STEAM, part));
        for (Machine kind : STIRLINGS) for (String part : List.of("cog", "cogsmall", "piston")) event.register(model(kind, part));
    }

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (Machine kind : STIRLINGS) ItemProperties.register(kind.block().asItem(), ResourceLocation.fromNamespaceAndPath("hbm", "missing_cog"),
                    (stack, world, living, seed) -> Engine.missing(stack) ? 1 : 0);
        });
    }

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Powergen2Registration.ENGINE.get(), ctx -> new EngineRenderer());
    }

    @Override public void render(Engine engine, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float angle = Mth.lerp(partial, engine.previousRotor, engine.rotor);
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-engine.getBlockState().getValue(MachineBlock.FACING).toYRot()));
        pose.translate(-0.5, 0, -0.5);
        if (engine.kind == Machine.STEAM) {
            // The SOUTH OBJ already includes the original 90 degree yaw and two-block offset.
            draw(engine, pose, buffers, light, overlay, "flywheel", 0.5, -3.5, Axis.XN, angle);
            draw(engine, pose, buffers, light, overlay, "shaft", 0, -1.5, Axis.ZN, 2 * angle);
            double sin = Math.sin(Math.toRadians(angle)) * 0.25 - 0.25;
            double cos = Math.cos(Math.toRadians(angle)) * 0.25;
            pose.pushPose();
            pose.translate(0, cos, -sin);
            draw(engine, pose, buffers, light, overlay, "transmission", 0.5, -3.75, Axis.XN, (float) Math.toDegrees(Math.acos(cos / 1.875)) - 90);
            pose.popPose();
            pose.translate(0, 0, Math.sqrt(3.515625 - cos * cos / 2) - 1.875 - sin);
        } else {
            if (engine.hasCog) draw(engine, pose, buffers, light, overlay, "cog", 0.5, 0.5, Axis.ZN, angle);
            draw(engine, pose, buffers, light, overlay, "cogsmall", 0.5, 0.75, Axis.XP, 2 * angle + 3);
            pose.translate(Math.sin(Math.toRadians(2 * angle)) * 0.25 + 0.125, 0, 0);
        }
        draw(engine, pose, buffers, light, overlay, "piston", 0, 0, Axis.XP, 0);
        pose.popPose();
    }

    private static void draw(Engine engine, PoseStack pose, MultiBufferSource buffers, int light, int overlay,
            String part, double x, double z, Axis axis, float angle) {
        Minecraft client = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(x, 1.375, z);
        pose.mulPose(axis.rotationDegrees(angle));
        pose.translate(-x, -1.375, -z);
        client.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.cutout()),
                engine.getBlockState(), client.getModelManager().getModel(model(engine.kind, part)), 1, 1, 1, light, overlay);
        pose.popPose();
    }
}
