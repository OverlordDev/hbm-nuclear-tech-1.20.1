package com.hbm.port.client.anim;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hbm.port.client.anim.BusAnimationKeyframe.EType;
import com.hbm.port.client.anim.BusAnimationKeyframe.HType;
import com.hbm.port.client.anim.BusAnimationKeyframe.IType;
import com.hbm.port.client.anim.BusAnimationSequence.Dimension;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Port of {@code com.hbm.render.anim.AnimationLoader}: turns the Blender-exported JSON
 * ({@code ntm-animator.blend}) into named {@link BusAnimation}s.
 *
 * <p>The original read through the Minecraft resource manager; the port reads the same files from
 * the mod classpath, so it also works in the dedicated test server. The original's {@code rotmode}
 * block never stores its parsed modes into the map it later queries, so rotation modes stay at
 * their XYZ default; that behaviour is kept verbatim.</p>
 */
public final class AnimationLoader {
    public static final Gson GSON = new Gson();

    /** Loads one animation file, or an empty map when it does not exist. */
    public static HashMap<String, BusAnimation> load(String namespace, String path) {
        HashMap<String, BusAnimation> animations = new HashMap<>();
        InputStream in = AnimationLoader.class.getResourceAsStream(
                "/assets/" + namespace + "/" + path);
        if (in == null) return animations;

        JsonObject json;
        try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            json = GSON.fromJson(reader, JsonObject.class);
        } catch (IOException e) {
            return animations;
        }

        HashMap<String, double[]> offsets = new HashMap<>();
        if (json.has("offset")) {
            for (Map.Entry<String, JsonElement> root : json.getAsJsonObject("offset").entrySet()) {
                JsonArray array = root.getValue().getAsJsonArray();
                double[] offset = new double[3];
                for (int i = 0; i < 3; i++) offset[i] = array.get(i).getAsDouble();
                offsets.put(root.getKey(), offset);
            }
        }

        HashMap<String, double[]> rotModes = new HashMap<>();
        if (json.has("rotmode")) {
            for (Map.Entry<String, JsonElement> root : json.getAsJsonObject("rotmode").entrySet()) {
                String mode = root.getValue().getAsString();
                // Kept verbatim from the original: the parsed mode is never stored in rotModes.
                double[] rotMode = new double[3];
                rotMode[0] = getRot(mode.charAt(2));
                rotMode[1] = getRot(mode.charAt(0));
                rotMode[2] = getRot(mode.charAt(1));
            }
        }

        if (json.has("anim")) {
            for (Map.Entry<String, JsonElement> root : json.getAsJsonObject("anim").entrySet()) {
                BusAnimation animation = new BusAnimation();
                JsonObject entryObject = root.getValue().getAsJsonObject();
                for (Map.Entry<String, JsonElement> model : entryObject.entrySet()) {
                    String modelName = model.getKey();
                    double[] offset = offsets.getOrDefault(modelName, new double[3]);
                    double[] rotMode = rotModes.getOrDefault(modelName, new double[]{0, 1, 2});
                    animation.addBus(modelName, loadSequence(model.getValue().getAsJsonObject(), offset, rotMode));
                }
                animations.put(root.getKey(), animation);
            }
        }
        return animations;
    }

    private static double getRot(char value) {
        return switch (value) {
            case 'X' -> 0;
            case 'Y' -> 1;
            case 'Z' -> 2;
            default -> 0;
        };
    }

    private static BusAnimationSequence loadSequence(JsonObject json, double[] offset, double[] rotMode) {
        BusAnimationSequence sequence = new BusAnimationSequence();
        if (json.has("location")) {
            JsonObject location = json.getAsJsonObject("location");
            if (location.has("x")) addToSequence(sequence, Dimension.TX, location.getAsJsonArray("x"));
            if (location.has("y")) addToSequence(sequence, Dimension.TY, location.getAsJsonArray("y"));
            if (location.has("z")) addToSequence(sequence, Dimension.TZ, location.getAsJsonArray("z"));
        }
        if (json.has("rotation_euler")) {
            JsonObject rotation = json.getAsJsonObject("rotation_euler");
            if (rotation.has("x")) addToSequence(sequence, Dimension.RX, rotation.getAsJsonArray("x"));
            if (rotation.has("y")) addToSequence(sequence, Dimension.RY, rotation.getAsJsonArray("y"));
            if (rotation.has("z")) addToSequence(sequence, Dimension.RZ, rotation.getAsJsonArray("z"));
        }
        if (json.has("scale")) {
            JsonObject scale = json.getAsJsonObject("scale");
            if (scale.has("x")) addToSequence(sequence, Dimension.SX, scale.getAsJsonArray("x"));
            if (scale.has("y")) addToSequence(sequence, Dimension.SY, scale.getAsJsonArray("y"));
            if (scale.has("z")) addToSequence(sequence, Dimension.SZ, scale.getAsJsonArray("z"));
        }
        sequence.offset = offset;
        sequence.rotMode = rotMode;
        return sequence;
    }

    private static void addToSequence(BusAnimationSequence sequence, Dimension dimension, JsonArray array) {
        IType prevInterp = null;
        for (JsonElement element : array) {
            BusAnimationKeyframe keyframe = loadKeyframe(element, prevInterp);
            prevInterp = keyframe.interpolationType;
            sequence.addKeyframe(dimension, keyframe);
        }
    }

    private static BusAnimationKeyframe loadKeyframe(JsonElement element, IType prevInterp) {
        JsonArray array = element.getAsJsonArray();
        double value = array.get(0).getAsDouble();
        int duration = array.get(1).getAsInt();
        IType interpolation = array.size() >= 3 ? IType.valueOf(array.get(2).getAsString()) : IType.LINEAR;
        EType easing = array.size() >= 4 ? EType.valueOf(array.get(3).getAsString()) : EType.AUTO;
        BusAnimationKeyframe keyframe = new BusAnimationKeyframe(value, duration, interpolation, easing);
        int i = 4;
        if (prevInterp == IType.BEZIER) {
            keyframe.leftX = array.get(i++).getAsDouble();
            keyframe.leftY = array.get(i++).getAsDouble();
            keyframe.leftType = HType.valueOf(array.get(i++).getAsString());
        }
        if (interpolation == IType.LINEAR || interpolation == IType.CONSTANT) return keyframe;
        if (interpolation == IType.BEZIER) {
            keyframe.rightX = array.get(i++).getAsDouble();
            keyframe.rightY = array.get(i++).getAsDouble();
            keyframe.rightType = HType.valueOf(array.get(i++).getAsString());
        }
        if (interpolation == IType.ELASTIC) {
            keyframe.amplitude = array.get(i++).getAsDouble();
            keyframe.period = array.get(i++).getAsDouble();
        } else if (interpolation == IType.BACK) {
            keyframe.back = array.get(i++).getAsDouble();
        }
        return keyframe;
    }

    private AnimationLoader() { }
}
