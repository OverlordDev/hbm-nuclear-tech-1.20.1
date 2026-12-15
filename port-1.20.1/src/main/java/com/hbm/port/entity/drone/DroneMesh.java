package com.hbm.port.entity.drone;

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
 * Wavefront loader for the original {@code models/machines/drone.obj} groups (Drone, Crate,
 * Barrel), following the port's other OBJ entity meshes: the original loader flips V
 * ({@code 1 - v}) and the triangles are emitted as degenerate quads for the 1.20.1 entity
 * vertex consumers.
 */
final class DroneMesh {
    private static DroneMesh cache;

    private record Vertex(float[] point, float[] uv, float[] normal) { }

    private final Map<String, List<Vertex>> parts = new HashMap<>();

    static DroneMesh get() {
        if (cache == null) cache = new DroneMesh();
        return cache;
    }

    private DroneMesh() {
        var resource = ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "models/machines/drone.obj");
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
                        for (int i = 1; i <= 3; i++) {
                            String[] index = fields[i].split("/");
                            part.add(new Vertex(points.get(Integer.parseInt(index[0]) - 1),
                                    uvs.get(Integer.parseInt(index[1]) - 1),
                                    normals.get(Integer.parseInt(index[2]) - 1)));
                        }
                        part.add(part.get(part.size() - 1));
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

    void draw(String name, PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay) {
        List<Vertex> vertices = this.parts.get(name);
        if (vertices == null) return;
        for (Vertex v : vertices) {
            buffer.vertex(pose.pose(), v.point[0], v.point[1], v.point[2]).color(-1)
                    .uv(v.uv[0], v.uv[1]).overlayCoords(overlay).uv2(light)
                    .normal(pose.normal(), v.normal[0], v.normal[1], v.normal[2]).endVertex();
        }
    }
}
