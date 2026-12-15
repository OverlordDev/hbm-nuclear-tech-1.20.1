package com.hbm.port.block.deco6;

import com.hbm.port.HbmPort;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.awt.Color;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EmitterClient implements BlockEntityRenderer<EmitterEntity> {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Deco6Registration.LIGHT_TYPE.get(), context -> new EmitterClient());
    }

    static int color(EmitterEntity e) {
        return e.color != 0 ? e.color : Color.HSBtoRGB(e.getLevel().getGameTime() / 50F, .5F, .25F) & 0xffffff;
    }

    static void particle(EmitterEntity e) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = (ClientLevel) e.getLevel();
        Vec3 pos = Vec3.atCenterOf(e.getBlockPos());
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        if (e.getBlockState().getBlock() instanceof BlockEmitter) {
            long time = level.getGameTime();
            if (e.effect != 4 || e.beam <= 0 || time % 5 != 0) return;
            Direction dir = e.getBlockState().getValue(BlockEmitter.FACING);
            pos = pos.relative(dir, time / 5 % e.beam);
            if (eye.distanceToSqr(pos) < 100 * 100) mc.particleEngine.add(new EmitterParticle.Plasma(level, pos, dir, color(e), e.girth * 5));
            return;
        }
        if (e.effect == 1) {
            pos = pos.add(level.random.nextDouble() - .5, 4 + level.random.nextDouble(), level.random.nextDouble() - .5);
            if (eye.distanceToSqr(pos) < 150 * 150) mc.particleEngine.add(new EmitterParticle.Flame(level, pos));
            return;
        }
        if (eye.distanceToSqr(Vec3.atLowerCornerOf(e.getBlockPos())) >= 150 * 150) return;
        ParticleStatus setting = mc.options.particles().get();
        if (setting == ParticleStatus.MINIMAL || setting == ParticleStatus.DECREASED && !level.random.nextBoolean()) return;
        if (e.effect == 3) pos = pos.add(level.random.nextDouble() * 3 - 1.5, .5, level.random.nextDouble() * 3 - 1.5);
        mc.particleEngine.add(new EmitterParticle(level, pos, e.effect == 3, setting == ParticleStatus.DECREASED));
    }

    @Override public boolean shouldRenderOffScreen(EmitterEntity e) { return true; }
    @Override public int getViewDistance() { return 256; }

    @Override public void render(EmitterEntity e, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        int range = e.beam - 1;
        if (range <= 0 || !(e.girth >= .125F) || !Float.isFinite(e.girth)) return;
        Direction dir = e.getBlockState().getValue(BlockEmitter.FACING);
        stack.pushPose();
        stack.translate(.5, .5, .5);
        stack.mulPose(dir.getRotation());
        stack.translate(0, .5, 0);
        Matrix4f pose = stack.last().pose();
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        float width = e.girth;
        int rgb = color(e);
        beam(out, pose, rgb, range, width, (int) Math.max(Math.sqrt(width * 50), 2), 1, 0, 0, false);
        int time = (int) e.getLevel().getGameTime();
        if (e.effect >= 1 && e.effect <= 3) {
            int count = e.effect == 3 ? 3 : 2;
            for (int i = 0; i < count; i++) {
                boolean random = e.effect == 1;
                int start = random ? time / 2 + 15 * i : time * -10 % 360 + 360 / count * i;
                int segments = (int) Math.max(range / width / (random && i == 1 ? 4 : 2), 1);
                beam(out, pose, rgb, range, width * .1F, 4, segments, width * 2, start, random);
            }
        }
        stack.popPose();
    }

    // BeamPronter solid mode, with each layer drawn as four additive quads.
    private static void beam(VertexConsumer out, Matrix4f pose, int rgb, int length, float width, int layers,
            int segments, float offset, int start, boolean jitter) {
        Random random = new Random(start);
        float x = 0, y = 0, z = 0;
        for (int i = 0; i <= segments; i++) {
            double angle = jitter ? 2 * Math.PI * (random.nextFloat() + random.nextFloat()) : Math.toRadians(start + i * 45);
            float nx = offset * (float) Math.cos(angle), nz = -offset * (float) Math.sin(angle), ny = (float) length * i / segments;
            if (i > 0) {
                for (int j = 1; j <= layers; j++) {
                    float t = (j - 1F) / (layers - 1), r = width / layers * j;
                    int color = 0xff000000 | channel(rgb >> 16, t) << 16 | channel(rgb >> 8, t) << 8 | channel(rgb, t);
                    for (int k = 0; k < 4; k++) {
                        float dx = k < 2 ? r : -r, dz = k == 0 || k == 3 ? r : -r;
                        out.vertex(pose, x + dx, y, z + dz).color(color).endVertex();
                        out.vertex(pose, x + dz, y, z - dx).color(color).endVertex();
                        out.vertex(pose, nx + dz, ny, nz - dx).color(color).endVertex();
                        out.vertex(pose, nx + dx, ny, nz + dz).color(color).endVertex();
                    }
                }
            }
            x = nx;
            y = ny;
            z = nz;
        }
    }

    private static int channel(int c, float t) {
        int outer = (int) ((c & 255) * .1F), inner = (int) ((c & 255) * .85F);
        return (int) (outer + (inner - outer) * t);
    }
}
