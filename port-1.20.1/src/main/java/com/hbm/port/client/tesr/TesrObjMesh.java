package com.hbm.port.client.tesr;

import com.hbm.port.HbmPort;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/**
 * Wavefront loader for the original machine OBJ groups, following the port's other OBJ meshes
 * ({@code DroneMesh}, {@code CollectMesh}): the original HFR loader flips V ({@code 1 - v}),
 * applies no scale (model coordinates are already in block units), and its faces are all
 * triangles, emitted here as degenerate quads for the 1.20.1 entity vertex consumers. Faces
 * without {@code vt} get uv (0, 0) and faces without {@code vn} get their geometric normal, so
 * every original machine file loads verbatim. Loading is lazy and cached per path.
 */
final class TesrObjMesh {
    private static final float[] NO_UV = {0F, 0F};
    private static final Map<String, TesrObjMesh> CACHE = new HashMap<>();

    private record Vertex(float[] point, float[] uv, float[] normal) { }

    private final Map<String, List<Vertex>> parts = new LinkedHashMap<>();
    private final String path;
    private boolean loaded;

    static TesrObjMesh get(String path) {
        return CACHE.computeIfAbsent(path, TesrObjMesh::new);
    }

    private TesrObjMesh(String path) {
        this.path = path;
    }

    /** Parses on first use, so renderer instantiation during client startup stays resource-free. */
    private synchronized void ensureLoaded() {
        if (this.loaded) return;
        this.loaded = true;
        load();
    }

    private void load() {
        var resource = ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, path);
        List<float[]> points = new ArrayList<>(), uvs = new ArrayList<>(), normals = new ArrayList<>();
        List<Vertex> part = new ArrayList<>();
        try (var reader = Minecraft.getInstance().getResourceManager().openAsReader(resource)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.trim().split("\\s+");
                switch (fields[0]) {
                    case "o" -> part = this.parts.computeIfAbsent(fields[1], key -> new ArrayList<>());
                    case "v" -> points.add(vector(fields));
                    case "vn" -> normals.add(vector(fields));
                    case "vt" -> uvs.add(new float[]{Float.parseFloat(fields[1]), 1 - Float.parseFloat(fields[2])});
                    case "f" -> {
                        List<Vertex> tri = new ArrayList<>(3);
                        for (int i = 1; i < fields.length && i <= 3; i++) {
                            String[] index = fields[i].split("/");
                            float[] uv = index.length > 1 && !index[1].isEmpty()
                                    ? uvs.get(Integer.parseInt(index[1]) - 1) : NO_UV;
                            float[] normal = index.length > 2 && !index[2].isEmpty()
                                    ? normals.get(Integer.parseInt(index[2]) - 1) : null;
                            tri.add(new Vertex(points.get(Integer.parseInt(index[0]) - 1), uv, normal));
                        }
                        float[] faceNormal = tri.stream().anyMatch(v -> v.normal() != null) ? null : faceNormal(tri);
                        for (Vertex v : tri) {
                            part.add(v.normal() != null ? v : new Vertex(v.point(), v.uv(), faceNormal));
                        }
                        if (!tri.isEmpty()) part.add(part.get(part.size() - 1));
                    }
                    default -> { }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static float[] vector(String[] fields) {
        return new float[]{Float.parseFloat(fields[1]), Float.parseFloat(fields[2]), Float.parseFloat(fields[3])};
    }

    private static float[] faceNormal(List<Vertex> tri) {
        if (tri.size() < 3) return new float[]{0F, 1F, 0F};
        float[] a = tri.get(0).point(), b = tri.get(1).point(), c = tri.get(2).point();
        float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2];
        float vx = c[0] - a[0], vy = c[1] - a[1], vz = c[2] - a[2];
        float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        return len > 0 ? new float[]{nx / len, ny / len, nz / len} : new float[]{0F, 1F, 0F};
    }

    /** Draws one named OBJ group with optional texel scroll (the original GL texture-matrix offsets). */
    void draw(String name, PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int color,
              float uvShiftU, float uvShiftV) {
        ensureLoaded();
        List<Vertex> vertices = this.parts.get(name);
        if (vertices == null) return;
        for (Vertex v : vertices) {
            buffer.vertex(pose.pose(), v.point()[0], v.point()[1], v.point()[2]).color(color)
                    .uv(v.uv()[0] + uvShiftU, v.uv()[1] + uvShiftV).overlayCoords(overlay).uv2(light)
                    .normal(pose.normal(), v.normal()[0], v.normal()[1], v.normal()[2]).endVertex();
        }
    }

    void draw(String name, PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int color) {
        draw(name, pose, buffer, light, overlay, color, 0F, 0F);
    }

    /** Draws every group in file order, the {@code renderAll()} of the original loader. */
    void drawAll(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int color) {
        ensureLoaded();
        for (String name : this.parts.keySet()) draw(name, pose, buffer, light, overlay, color);
    }

    boolean hasPart(String name) {
        ensureLoaded();
        return this.parts.containsKey(name);
    }
}
