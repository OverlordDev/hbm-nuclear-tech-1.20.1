package com.hbm.port.block.door2;

import com.hbm.port.block.door2.DoorRenderer.Vertex;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.w3c.dom.Element;
import org.xml.sax.SAXException;

/** The original seal.dae has a flat scene and uniformly sampled matrix channels. */
final class TransitionModel {
    private record Part(List<Vertex> vertices, Matrix4f[] frames) { }
    private static final List<Part> PARTS = read();
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/models/doors/transition_seal.png");

    private static Element child(Element parent, String name, int index) {
        return (Element) parent.getElementsByTagName(name).item(index);
    }

    private static float[] values(Element element) {
        String[] tokens = element.getTextContent().trim().split("\\s+");
        float[] result = new float[tokens.length];
        for (int i = 0; i < tokens.length; i++) result[i] = Float.parseFloat(tokens[i]);
        return result;
    }

    private static List<Part> read() {
        var file = new ResourceLocation("hbm", "models/doors/seal.dae");
        try (var stream = Minecraft.getInstance().getResourceManager().open(file)) {
            var factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            Element root = factory.newDocumentBuilder().parse(stream).getDocumentElement();
            var meshes = new HashMap<String, List<Vertex>>();
            for (int i = 0; i < root.getElementsByTagName("geometry").getLength(); i++) {
                Element geom = child(root, "geometry", i);
                Element triangles = child(geom, "triangles", 0);
                if (triangles == null) continue;
                float[] positions = values(child(geom, "float_array", 0));
                float[] normals = values(child(geom, "float_array", 1));
                float[] uv = values(child(geom, "float_array", 2));
                String[] indices = child(triangles, "p", 0).getTextContent().trim().split("\\s+");
                var vertices = new ArrayList<Vertex>();
                for (int j = 0; j < indices.length; j += 3) {
                    int v = Integer.parseInt(indices[j]) * 3, n = Integer.parseInt(indices[j + 1]) * 3;
                    int t = Integer.parseInt(indices[j + 2]) * 2;
                    vertices.add(new Vertex(new Vector3f(positions[v], positions[v+1], positions[v+2]),
                            new Vector3f(uv[t], uv[t+1], 0), new Vector3f(normals[n], normals[n+1], normals[n+2])));
                }
                meshes.put("#" + geom.getAttribute("id"), vertices);
            }
            var animations = new HashMap<String, Matrix4f[]>();
            for (int i = 0; i < root.getElementsByTagName("channel").getLength(); i++) {
                Element channel = child(root, "channel", i);
                float[] data = values(child((Element) channel.getParentNode(), "float_array", 1));
                Matrix4f[] frames = new Matrix4f[data.length / 16];
                for (int j = 0; j < frames.length; j++) frames[j] = new Matrix4f().set(data, j * 16).transpose();
                animations.put(channel.getAttribute("target").split("/")[0], frames);
            }
            List<Part> parts = new ArrayList<>();
            for (int i = 0; i < root.getElementsByTagName("node").getLength(); i++) {
                Element node = child(root, "node", i);
                var vertices = meshes.get(child(node, "instance_geometry", 0).getAttribute("url"));
                if (vertices == null) continue;
                var frames = animations.get(node.getAttribute("id"));
                if (frames == null) frames = new Matrix4f[]{new Matrix4f().set(values(child(node, "matrix", 0))).transpose()};
                parts.add(new Part(vertices, frames));
            }
            return parts;
        } catch (IOException | SAXException | ParserConfigurationException e) {
            throw new IllegalStateException("Failed to load " + file, e);
        }
    }

    static void render(float progress, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var out = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        for (Part part : PARTS) {
            int last = part.frames.length - 1;
            float frame = progress * last;
            int i = (int) frame;
            var matrix = part.frames[i].lerp(part.frames[Math.min(last, i + 1)], frame - i, new Matrix4f());
            pose.pushPose();
            pose.mulPoseMatrix(matrix);
            pose.last().normal().mul(matrix.normal(new org.joml.Matrix3f()));
            DoorRenderer.draw(part.vertices, null, pose.last(), out, light, overlay);
            pose.popPose();
        }
    }
}
