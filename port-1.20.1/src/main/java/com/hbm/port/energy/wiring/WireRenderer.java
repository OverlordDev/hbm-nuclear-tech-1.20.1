package com.hbm.port.energy.wiring;

import com.hbm.port.HbmPort;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WireRenderer implements BlockEntityRenderer<WiringEntity> {
    private static final ResourceLocation WIRE = new ResourceLocation(HbmPort.MOD_ID, "textures/models/network/wire.png");
    private static final ResourceLocation GREY = new ResourceLocation(HbmPort.MOD_ID, "textures/models/network/wire_greyscale.png");
    private static final double[] MOUNTS = {0.5, 1.5, -0.5, -1.5};

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(WiringRegistration.WIRE.get(), ctx -> new WireRenderer());
    }

    @Override public boolean shouldRenderOffScreen(WiringEntity entity) { return !entity.links.isEmpty(); }
    @Override public int getViewDistance() { return 256; }

    private static Vec3 mount(WiringEntity e, int index) {
        if (e.range != 20) return e.point();
        Direction axis = e.facing().getAxis() == Direction.Axis.X ? Direction.NORTH : Direction.EAST;
        return e.point().relative(axis, MOUNTS[index]);
    }

    @Override public void render(WiringEntity e, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        if (e.links.isEmpty()) return;
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(e.color == 0 ? WIRE : GREY));
        Vec3 origin = Vec3.atLowerCornerOf(e.getBlockPos());
        for (BlockPos pos : e.links) {
            if (!(e.getLevel().getBlockEntity(pos) instanceof WiringEntity other) || !other.links.contains(e.getBlockPos())) continue;
            boolean swap = e.facing() == Direction.EAST && other.facing() == Direction.NORTH
                    || e.facing() == Direction.NORTH && other.facing() == Direction.EAST;
            int count = e.range == 20 && other.range == 20 ? 4 : 1;
            for (int i = 0; i < count; i++) {
                Vec3 a = mount(e, i).subtract(origin);
                Vec3 b = mount(other, swap ? (i + 2) % count : i).subtract(origin);
                half(e, stack.last(), out, origin, a, a.lerp(b, 0.5));
            }
        }
    }

    private static void half(WiringEntity e, PoseStack.Pose pose, VertexConsumer out, Vec3 origin, Vec3 a, Vec3 b) {
        Vec3 delta = a.subtract(b);
        double hang = Math.min(delta.length() / 15, 2.5);
        double yaw = Math.atan2(delta.x, delta.z);
        Vec3 side = new Vec3(Math.cos(yaw), 0, -Math.sin(yaw)).scale(0.03125);
        Vec3 up = delta.normalize().cross(side);
        int color = e.color == 0 ? 0xffffff : e.color;
        Vec3 prev = a;
        for (int j = 1; j <= 10; j++) {
            Vec3 next = a.lerp(b, j / 10.0).add(0, -Math.sin(j * Math.PI / 20) * hang, 0);
            int light = LevelRenderer.getLightColor(e.getLevel(), BlockPos.containing(origin.add(prev.lerp(next, 0.5))));
            int wrap = (int) Math.ceil(prev.distanceTo(next) * 8);
            boolean reverse = delta.x + delta.z > 0;
            if (reverse) wrap = -wrap;
            strip(pose, out, prev, next, up, color, light, wrap);
            strip(pose, out, prev, next, reverse ? side.reverse() : side, color, light, wrap);
            prev = next;
        }
    }

    private static void strip(PoseStack.Pose pose, VertexConsumer out, Vec3 a, Vec3 b, Vec3 d, int color, int light, int wrap) {
        vertex(pose, out, a.add(d), color, light, 0, 0);
        vertex(pose, out, a.subtract(d), color, light, 0, 1);
        vertex(pose, out, b.subtract(d), color, light, wrap, 1);
        vertex(pose, out, b.add(d), color, light, wrap, 0);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, Vec3 p, int color, int light, int u, int v) {
        out.vertex(pose.pose(), (float) p.x, (float) p.y, (float) p.z).color(color | 0xff000000).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.normal(), 0, 1, 0).endVertex();
    }
}
