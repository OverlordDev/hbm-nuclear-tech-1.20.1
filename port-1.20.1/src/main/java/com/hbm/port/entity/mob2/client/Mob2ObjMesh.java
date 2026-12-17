package com.hbm.port.entity.mob2.client;

import com.hbm.port.HbmPort;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/**
 * Client-only Wavefront loader for the mobs2 original OBJ assets. Supports named groups ({@code o}
 * / {@code g}) and arbitrary polygon faces (fan triangulated); V is flipped like the port's
 * {@code MobObjMesh}. Faces outside a group go to {@code default}.
 */
final class Mob2ObjMesh {
    private record Vertex(float[] p, float[] uv, float[] n) { }

    private final Map<String, List<Vertex>> parts = new HashMap<>();
    private final List<Vertex> all = new ArrayList<>();

    private Mob2ObjMesh(String path) {
        ResourceLocation resource = ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, path);
        List<float[]> points = new ArrayList<>();
        List<float[]> uvs = new ArrayList<>();
        List<float[]> normals = new ArrayList<>();
        List<Vertex> part = this.parts.computeIfAbsent("default", key -> new ArrayList<>());
        try (var reader = Minecraft.getInstance().getResourceManager().openAsReader(resource)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] fields = line.split("\\s+");
                switch (fields[0]) {
                    case "o", "g" -> {
                        String name = fields.length > 1 ? fields[1] : "default";
                        part = this.parts.computeIfAbsent(name, key -> new ArrayList<>());
                    }
                    case "v" -> points.add(new float[]{Float.parseFloat(fields[1]), Float.parseFloat(fields[2]),
                            Float.parseFloat(fields[3])});
                    case "vt" -> uvs.add(new float[]{Float.parseFloat(fields[1]),
                            fields.length > 2 ? 1F - Float.parseFloat(fields[2]) : 0F});
                    case "vn" -> normals.add(new float[]{Float.parseFloat(fields[1]), Float.parseFloat(fields[2]),
                            Float.parseFloat(fields[3])});
                    case "f" -> {
                        List<Vertex> face = new ArrayList<>();
                        for (int i = 1; i < fields.length; i++) {
                            String token = fields[i];
                            int slash = token.indexOf('/');
                            String vs = slash < 0 ? token : token.substring(0, slash);
                            String rest = slash < 0 ? "" : token.substring(slash + 1);
                            String vts = rest;
                            String vns = "";
                            int slash2 = rest.indexOf('/');
                            if (slash2 >= 0) {
                                vts = rest.substring(0, slash2);
                                vns = rest.substring(slash2 + 1);
                            }
                            float[] p = points.get(Integer.parseInt(vs) - 1);
                            float[] uv = vts.isEmpty() || "0".equals(vts) ? new float[]{0F, 0F}
                                    : uvs.get(Integer.parseInt(vts) - 1);
                            float[] n = vns.isEmpty() ? new float[]{0F, 1F, 0F}
                                    : normals.get(Integer.parseInt(vns) - 1);
                            face.add(new Vertex(p, uv, n));
                        }
                        // RenderType buffers are QUADS in 1.20.1: each triangle goes out as a degenerate quad
                        // (last vertex repeated), otherwise vertices regroup in fours and the mesh shreds.
                        for (int i = 1; i + 1 < face.size(); i++) {
                            add(part, face.get(0));
                            add(part, face.get(i));
                            add(part, face.get(i + 1));
                            add(part, face.get(i + 1));
                        }
                    }
                    default -> { }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void add(List<Vertex> part, Vertex v) {
        part.add(v);
        this.all.add(v);
    }

    static Mob2ObjMesh load(String path) {
        return new Mob2ObjMesh(path);
    }

    private static void emit(VertexConsumer buffer, PoseStack.Pose pose, int light, int overlay, int color, Vertex v) {
        buffer.vertex(pose.pose(), v.p[0], v.p[1], v.p[2]).color(color).uv(v.uv[0], v.uv[1])
                .overlayCoords(overlay).uv2(light).normal(pose.normal(), v.n[0], v.n[1], v.n[2]).endVertex();
    }

    void draw(String partName, PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int color) {
        List<Vertex> vertices = this.parts.get(partName);
        if (vertices == null) return;
        for (Vertex v : vertices) emit(buffer, pose, light, overlay, color, v);
    }

    void drawAll(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int color) {
        for (Vertex v : this.all) emit(buffer, pose, light, overlay, color, v);
    }
}
