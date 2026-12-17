package com.hbm.port.client.items1;

import com.hbm.port.HbmPort;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/**
 * Wavefront loader for the original item OBJ models, following the port's
 * {@code MobObjMesh}/{@code DroneMesh}: V is flipped ({@code 1 - v}) and triangles are
 * emitted as degenerate quads for the 1.20.1 vertex consumers. Unlike the mob loader this
 * one also accepts quad faces (fan-triangulated), faces without normals or UVs and negative
 * indices, because the original weapon OBJ files mix those forms. A missing or unreadable
 * resource yields an empty mesh instead of an exception, so the owning item renderer can
 * fall back to the baked item model (the original always had its assets; see
 * {@code merge/clientitems1/NOTES.md}).
 */
public final class ClientItemObjMesh {
    private record Vertex(float[] point, float[] uv, float[] normal) { }

    private static final Map<String, ClientItemObjMesh> CACHE = new LinkedHashMap<>();

    private final Map<String, List<Vertex>> parts = new LinkedHashMap<>();
    private final List<Vertex> all = new ArrayList<>();
    private final boolean empty;

    private ClientItemObjMesh(String path) {
        boolean loaded = false;
        var resource = ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, path);
        List<float[]> points = new ArrayList<>(), uvs = new ArrayList<>(), normals = new ArrayList<>();
        List<Vertex> part = this.all;
        try (var reader = Minecraft.getInstance().getResourceManager().openAsReader(resource)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.trim().split("\\s+");
                if (fields.length == 0 || fields[0].isEmpty()) continue;
                switch (fields[0]) {
                    case "o", "g" -> {
                        if (fields.length > 1) {
                            part = this.parts.computeIfAbsent(fields[1], key -> new ArrayList<>());
                        }
                    }
                    case "v" -> points.add(vector(fields));
                    case "vn" -> normals.add(vector(fields));
                    case "vt" -> uvs.add(new float[] {Float.parseFloat(fields[1]), 1 - Float.parseFloat(fields[2])});
                    case "f" -> {
                        List<Vertex> face = new ArrayList<>();
                        for (int i = 1; i < fields.length; i++) {
                            String[] index = fields[i].split("/");
                            float[] uv = index.length > 1 && !index[1].isEmpty()
                                    ? uvs.get(wrap(Integer.parseInt(index[1]), uvs.size()))
                                    : new float[] {0F, 0F};
                            float[] normal = index.length > 2 && !index[2].isEmpty()
                                    ? normals.get(wrap(Integer.parseInt(index[2]), normals.size()))
                                    : new float[] {0F, 1F, 0F};
                            face.add(new Vertex(points.get(wrap(Integer.parseInt(index[0]), points.size())), uv, normal));
                        }
                        for (int i = 1; i + 1 < face.size(); i++) {
                            Vertex[] tri = {face.get(0), face.get(i), face.get(i + 1), face.get(i + 1)};
                            for (Vertex vertex : tri) {
                                emit(part, vertex);
                                if (part != this.all) emit(this.all, vertex);
                            }
                        }
                    }
                    default -> { }
                }
            }
            loaded = true;
        } catch (IOException | RuntimeException e) {
            this.parts.clear();
            this.all.clear();
        }
        this.empty = !loaded;
    }

    private static void emit(List<Vertex> part, Vertex vertex) {
        part.add(vertex);
    }

    private static int wrap(int index, int size) {
        return index < 0 ? size + index : index - 1;
    }

    private static float[] vector(String[] fields) {
        return new float[] {Float.parseFloat(fields[1]), Float.parseFloat(fields[2]), Float.parseFloat(fields[3])};
    }

    /** Loads (and caches) the mesh at {@code path}; missing files cache as empty meshes. */
    public static ClientItemObjMesh load(String path) {
        return CACHE.computeIfAbsent(path, ClientItemObjMesh::new);
    }

    /** Visits the model-space position of every vertex of the named part, or of the whole file for null. */
    void forEachPoint(String name, java.util.function.Consumer<float[]> action) {
        var vertices = name == null ? this.all : this.parts.get(name);
        if (vertices != null) for (Vertex v : vertices) action.accept(v.point);
    }

    public boolean isEmpty() {
        return this.empty || this.all.isEmpty();
    }

    public boolean hasPart(String name) {
        return this.parts.containsKey(name);
    }

    /** Draws one named OBJ group, or nothing when the group is absent. */
    public void draw(String name, PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int color) {
        var vertices = this.parts.get(name);
        if (vertices == null) return;
        drawVertices(vertices, pose, buffer, light, overlay, color);
    }

    /** Draws every vertex loaded from the file, group order included. */
    public void drawAll(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int color) {
        drawVertices(this.all, pose, buffer, light, overlay, color);
    }

    private static void drawVertices(List<Vertex> vertices, PoseStack.Pose pose, VertexConsumer buffer,
            int light, int overlay, int color) {
        for (Vertex v : vertices) {
            buffer.vertex(pose.pose(), v.point[0], v.point[1], v.point[2]).color(color)
                    .uv(v.uv[0], v.uv[1]).overlayCoords(overlay).uv2(light)
                    .normal(pose.normal(), v.normal[0], v.normal[1], v.normal[2]).endVertex();
        }
    }
}
