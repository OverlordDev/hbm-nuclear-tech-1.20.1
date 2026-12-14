package com.hbm.port.block.dfc;

import com.hbm.port.block.dfc.DfcRegistration.Role;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = "hbm", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class DfcRenderer implements BlockEntityRenderer<DfcEntity> {
    private final List<Vector3f> standby = sphere("uv"), active = sphere("ruv");

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        for (Role role : Role.values()) if (role != Role.RECEIVER)
            event.registerBlockEntityRenderer(role.type.get(), context -> new DfcRenderer());
    }

    private static List<Vector3f> sphere(String name) {
        List<Vector3f> vertices = new ArrayList<>(), quads = new ArrayList<>();
        var file = new ResourceLocation("hbm", "models/blocks/dfc_sphere_" + name + ".obj");
        try (var reader = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                String[] fields = line.split("\\s+");
                if (fields[0].equals("v")) vertices.add(new Vector3f(Float.parseFloat(fields[1]), Float.parseFloat(fields[2]), Float.parseFloat(fields[3])));
                if (fields[0].equals("f")) for (int i : new int[]{1, 2, 3, 3})
                    quads.add(vertices.get(Integer.parseInt(fields[i].split("/")[0]) - 1));
            }
        } catch (IOException e) { throw new UncheckedIOException(e); }
        return quads;
    }

    @Override public int getViewDistance() { return 256; }

    @Override public void render(DfcEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(.5, .5, .5);
        long time = tile.getLevel().getGameTime();
        if (tile instanceof DfcCore core) {
            boolean hot = core.lastHeat > 0;
            float scale = hot ? 4.5F * (core.tanks[0].getFill() + core.tanks[1].getFill()) / 256000 + .5F : 1;
            int color = hot ? core.color : 0x808080;
            float mod = hot ? .4F : 1;
            VertexConsumer out = buffers.getBuffer(RenderType.debugQuads());
            for (Vector3f v : hot ? active : standby) {
                out.vertex(pose.last().pose(), v.x * scale * .25F, v.y * scale * .25F, v.z * scale * .25F)
                        .color((color >> 16 & 255) * mod / 256, (color >> 8 & 255) * mod / 256, (color & 255) * mod / 256, 1).endVertex();
            }
        } else if (tile.beam > 0) {
            pose.mulPose(tile.facing().getRotation());
            VertexConsumer out = buffers.getBuffer(RenderType.lines());
            Matrix4f matrix = pose.last().pose();
            int length = tile.beam, seed = (int) (time % 1000);
            if (tile.role == Role.STABILIZER) {
                for (int speed : new int[]{-25, -15, -5})
                    beam(out, matrix, length, length * 3, .125F, (int) (time * speed % 360) + (speed == -25 ? 0 : 180), true, 0xffa200);
            } else if (tile.role == Role.EMITTER) {
                beam(out, matrix, length, 1, 0, 0, true, 0x404000);
                for (int i = 0; i < 2; i++) beam(out, matrix, length, length * 2, .125F, seed + i, false, 0x401500);
            } else {
                for (int i = 0; i < 2; i++) if (tile.tanks[i].getFill() > 0)
                    beam(out, matrix, length, length, .0625F, seed + i, false, tile.tanks[i].getTankType().getColor());
            }
        }
        pose.popPose();
    }

    private static void beam(VertexConsumer out, Matrix4f matrix, int length, int segments, float radius, int seed, boolean spiral, int color) {
        Random random = new Random(seed);
        Vector3f prev = null;
        for (int i = 0; i <= segments; i++) {
            double angle = spiral ? Math.toRadians(seed + 45 * i) : Math.PI * 2 * (random.nextFloat() + random.nextFloat());
            Vector3f point = matrix.transformPosition(new Vector3f((float) Math.cos(angle) * radius,
                    (float) i * length / segments, (float) -Math.sin(angle) * radius));
            if (prev != null) {
                Vector3f normal = point.sub(prev, new Vector3f()).normalize();
                out.vertex(prev.x, prev.y, prev.z).color(0xFF000000 | color).normal(normal.x, normal.y, normal.z).endVertex();
                out.vertex(point.x, point.y, point.z).color(0xFF000000 | color).normal(normal.x, normal.y, normal.z).endVertex();
            }
            prev = point;
        }
    }
}
