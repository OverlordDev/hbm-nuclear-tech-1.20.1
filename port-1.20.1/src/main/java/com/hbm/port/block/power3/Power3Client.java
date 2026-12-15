package com.hbm.port.block.power3;

import com.hbm.port.HbmPort;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import java.util.Random;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class Power3Client {
    @Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, value = Dist.CLIENT)
    public static final class Tooltip {
        @SubscribeEvent public static void tooltip(ItemTooltipEvent event) {
            if (!event.getItemStack().is(Power3Registration.BUS.get().asItem())) return;
            var lines = event.getToolTip();
            if (GLFW.glfwGetKey(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS) {
                for (int i = 0; i < 2; i++) lines.add(Component.translatable("block.hbm.capacitor_bus.desc." + i).withStyle(ChatFormatting.YELLOW));
            } else {
                lines.add(Component.literal("Hold <").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC)
                        .append(Component.literal("LSHIFT").withStyle(ChatFormatting.YELLOW)).append("> to display more info"));
            }
        }
    }

    private static ResourceLocation part(String name) {
        return ResourceLocation.fromNamespaceAndPath("hbm", "block/power3/charger_" + name);
    }

    @SubscribeEvent public static void models(ModelEvent.RegisterAdditional event) {
        for (String name : List.of("left", "right", "slide", "light")) event.register(part(name));
    }

    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Power3Registration.STATION.get(), ctx -> Power3Client::station);
        event.registerBlockEntityRenderer(Power3Registration.COIL.get(), ctx -> Power3Client::arcs);
    }

    private static void draw(Charger.Station station, PoseStack pose, MultiBufferSource buffers, int light, int overlay, String name) {
        var client = Minecraft.getInstance();
        client.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.cutout()),
                station.getBlockState(), client.getModelManager().getModel(part(name)), 1, 1, 1, light, overlay);
    }

    private static void station(Charger.Station station, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float time = Mth.lerp(partial, station.previousTicks, station.usingTicks) / Charger.Station.DELAY;
        float swivel = Math.max(0, time * 2 - 1) * 30;
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - station.getBlockState().getValue(Charger.FACING).toYRot()));
        pose.translate(-0.5, 0, -0.5);
        draw(station, pose, buffers, LightTexture.FULL_BRIGHT, overlay, "light");
        // Original +90 degree Y rotation is baked into the mesh, mapping Z to X and X to -Z.
        pose.translate(0.5, 0.25, 0.84375);
        pose.mulPose(Axis.XP.rotationDegrees(10));
        pose.translate(-0.5, -0.25 - 0.25 * Math.min(1, time * 2), -0.84375);
        draw(station, pose, buffers, LightTexture.FULL_BRIGHT, overlay, "slide");
        for (String name : List.of("left", "right")) {
            pose.pushPose();
            pose.translate(0.5, 0.28, 0);
            pose.mulPose(Axis.ZN.rotationDegrees(name.equals("left") ? swivel : -swivel));
            pose.translate(-0.5, -0.28, 0);
            draw(station, pose, buffers, light, overlay, name);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void arcs(Tesla.Coil coil, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (coil.targets.isEmpty()) return;
        var out = buffers.getBuffer(RenderType.lightning());
        var origin = Vec3.atBottomCenterOf(coil.getBlockPos()).add(0, 1.75, 0);
        for (Vec3 target : coil.targets) {
            Vec3 delta = target.subtract(origin);
            int segments = (int) (delta.length() * 5);
            if (segments == 0) continue;
            var random = new Random((int) coil.getLevel().getGameTime() % 1000 + 1);
            pose.pushPose();
            pose.translate(0.5, 1.75, 0.5);
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(-delta.x, -delta.z)));
            pose.mulPose(Axis.XP.rotation((float) (Math.atan2(delta.y, delta.horizontalDistance()) - Math.PI / 2)));
            float step = (float) delta.length() / segments;
            float lastX = 0, lastZ = 0;
            for (int i = 0; i <= segments; i++) {
                float angle = Mth.TWO_PI * (random.nextFloat() + random.nextFloat());
                float x = Mth.cos(angle) * 0.125F, z = -Mth.sin(angle) * 0.125F;
                if (i > 0) {
                    for (int layer = 1; layer <= 2; layer++) {
                        float r = layer * 0.015625F;
                        for (int side = 0; side < 4; side++) {
                            corner(out, pose.last().pose(), lastX, (i - 1) * step, lastZ, side, r);
                            corner(out, pose.last().pose(), lastX, (i - 1) * step, lastZ, side + 1, r);
                            corner(out, pose.last().pose(), x, i * step, z, side + 1, r);
                            corner(out, pose.last().pose(), x, i * step, z, side, r);
                        }
                    }
                }
                lastX = x;
                lastZ = z;
            }
            pose.popPose();
        }
    }

    private static void corner(VertexConsumer out, Matrix4f matrix, float x, float y, float z, int index, float radius) {
        float dx = (index & 2) == 0 ? radius : -radius;
        float dz = index == 1 || index == 2 ? -radius : radius;
        out.vertex(matrix, x + dx, y, z + dz).color(64, 64, 64, 255).endVertex();
    }
}
