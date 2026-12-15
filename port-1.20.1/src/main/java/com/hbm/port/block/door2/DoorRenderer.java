package com.hbm.port.block.door2;

import com.hbm.port.HbmPort;
import com.hbm.port.block.door3.CargoElevator;
import com.hbm.port.block.door3.ElevatorEntity;
import com.hbm.port.sound.HbmSounds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class DoorRenderer implements BlockEntityRenderer<GenericDoorEntity> {
    private final Map<DoorType, Map<String, List<Vertex>>> meshes = new EnumMap<>(DoorType.class);

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Door2Registration.ENTITY.get(), context -> new DoorRenderer());
        event.registerBlockEntityRenderer(ElevatorEntity.type(), context -> new LiftRenderer());
    }

    static IClientItemExtensions itemExtensions() {
        return new IClientItemExtensions() {
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { return ItemRenderer.INSTANCE; }
        };
    }

    private static final class ItemRenderer extends BlockEntityWithoutLevelRenderer {
        private static final ItemRenderer INSTANCE = new ItemRenderer();
        private final DoorRenderer renderer = new DoorRenderer();

        private ItemRenderer() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        }

        @Override public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            var block = ((DoorItem) stack.getItem()).getBlock();
            if (block instanceof CargoElevator) {
                pose.pushPose();
                pose.translate(.5, .5, .5);
                if (context == ItemDisplayContext.GUI) {
                    pose.translate(0, -2D / 16, 0);
                    pose.mulPose(Axis.XP.rotationDegrees(30));
                    pose.mulPose(Axis.YP.rotationDegrees(45));
                }
                pose.translate(0, -2.75 / 16, 0);
                pose.scale(3.25F / 16, 3.25F / 16, 3.25F / 16);
                LiftRenderer.parts(2, 1, true, pose, buffers, light, overlay);
                pose.popPose();
                return;
            }
            DoorType type = ((GenericDoorBlock) block).type;
            if (type == DoorType.TRANSITION_SEAL) return;
            int skin = (int) (System.currentTimeMillis() / 1000 % Math.max(1, type.skins.length));
            float scale = switch (type) {
                case CARGO_DOOR -> 4;
                case FIRE_DOOR -> 3.5F;
                case LARGE_VEHICLE_DOOR -> 1.8F;
                case QE_CONTAINMENT -> 3.8F;
                case QE_SLIDING -> 5;
                case ROUND_AIRLOCK_DOOR -> 3;
                case SECURE_ACCESS_DOOR -> 2.4F;
                case SILO_HATCH -> 2;
                case SILO_HATCH_LARGE -> 1.5F;
                case VAULT_DOOR -> 3.5F;
                case SLIDING_BLAST_DOOR -> 2.5F;
                case SLIDING_SEAL_DOOR -> 7;
                case WATER_DOOR -> 4;
                case TRANSITION_SEAL -> throw new IllegalStateException();
            };
            double down = switch (type) {
                case CARGO_DOOR, LARGE_VEHICLE_DOOR -> 4;
                case FIRE_DOOR, QE_SLIDING -> 3;
                case QE_CONTAINMENT -> 3.5;
                case ROUND_AIRLOCK_DOOR, SECURE_ACCESS_DOOR -> 3.75;
                case SILO_HATCH, SILO_HATCH_LARGE -> 2;
                case VAULT_DOOR -> 3;
                case SLIDING_BLAST_DOOR -> 2.75;
                case SLIDING_SEAL_DOOR -> 5;
                case WATER_DOOR -> 4;
                case TRANSITION_SEAL -> throw new IllegalStateException();
            };
            pose.pushPose();
            pose.translate(.5, .5, .5);
            if (context == ItemDisplayContext.GUI) {
                pose.translate(0, -2D / 16, 0);
                pose.mulPose(Axis.XP.rotationDegrees(30));
                pose.mulPose(Axis.YP.rotationDegrees(45));
            }
            pose.translate(0, -down / 16, 0);
            pose.scale(scale / 16, scale / 16, scale / 16);
            if (type == DoorType.SILO_HATCH_LARGE) pose.translate(1, 0, 0);
            if (type.offset > 0 || type == DoorType.FIRE_DOOR || type == DoorType.LARGE_VEHICLE_DOOR) pose.mulPose(Axis.YP.rotationDegrees(90));
            if (type == DoorType.SECURE_ACCESS_DOOR) pose.translate(0, 1, 0);
            if (type == DoorType.CARGO_DOOR) {
                pose.scale(.9F, .9F, .9F);
                pose.translate(0, .3, 0);
            }
            if (type == DoorType.VAULT_DOOR) pose.translate(0, -1, 0);
            renderer.renderParts(type, skin, type.offset > 0 ? 1 : 0, false, true, pose, buffers, light, overlay);
            pose.popPose();
        }
    }

    static void sound(GenericDoorEntity door, byte previous) {
        String end = null;
        if (door.state >= GenericDoorEntity.CLOSING) {
            if (door.type.loop != null) loop(door, door.type.loop);
            if (door.type == DoorType.SLIDING_BLAST_DOOR) loop(door, door.type.loop);
            if (door.type == DoorType.FIRE_DOOR) loop(door, "alarm6");
            end = switch (door.type) {
                case TRANSITION_SEAL -> "TransitionSealOpen";
                case SLIDING_SEAL_DOOR -> "sliding_seal_open";
                case WATER_DOOR -> door.state == GenericDoorEntity.OPENING ? "lever" : null;
                default -> null;
            };
        } else if (previous >= GenericDoorEntity.CLOSING) {
            end = door.state != GenericDoorEntity.CLOSED ? door.type.stop : switch (door.type) {
                case QE_SLIDING -> "qe_sliding_shut";
                case SLIDING_BLAST_DOOR -> "sliding_door_shut";
                case WATER_DOOR -> "lever";
                default -> door.type.stop;
            };
        }
        if (end != null) {
            var pos = door.getBlockPos();
            door.getLevel().playLocalSound(pos.getX(), pos.getY(), pos.getZ(), HbmSounds.get("door." + end), SoundSource.BLOCKS,
                    door.type == DoorType.TRANSITION_SEAL ? 6 : 2, 1, false);
        }
    }

    private static void loop(GenericDoorEntity door, String key) {
        byte motion = door.state;
        Minecraft.getInstance().getSoundManager().play(new AbstractTickableSoundInstance(HbmSounds.get("door." + key),
                SoundSource.BLOCKS, SoundInstance.createUnseededRandom()) {
            {
                looping = true;
                volume = 2;
                x = door.getBlockPos().getX();
                y = door.getBlockPos().getY();
                z = door.getBlockPos().getZ();
            }
            @Override public void tick() {
                if (door.isRemoved() || door.state != motion) stop();
            }
        });
    }

    record Vertex(Vector3f position, Vector3f uv, Vector3f normal) {
        Vertex interpolate(Vertex other, float t) {
            return new Vertex(position.lerp(other.position, t, new Vector3f()), uv.lerp(other.uv, t, new Vector3f()),
                    normal.lerp(other.normal, t, new Vector3f()));
        }

        void emit(PoseStack.Pose pose, VertexConsumer out, int light, int overlay) {
            out.vertex(pose.pose(), position.x, position.y, position.z).color(255, 255, 255, 255)
                    .uv(uv.x, 1 - uv.y).overlayCoords(overlay).uv2(light)
                    .normal(pose.normal(), normal.x, normal.y, normal.z).endVertex();
        }
    }

    // The old GL clip planes are fixed in frame space. Each moving leaf crosses only its outer plane.
    private record Plane(int axis, int sign, float limit) {
        float distance(Vertex vertex) { return limit - sign * vertex.position.get(axis); }

        static Plane forPart(DoorType type, String name, float p) {
            if (name.equals("Frame")) return null;
            int sign = name.equals("Left") ? 1 : -1;
            return switch (type) {
                case ROUND_AIRLOCK_DOOR -> new Plane(2, sign, 1.999F - p * 1.5F);
                case LARGE_VEHICLE_DOOR -> new Plane(0, -sign, 3.4375F - p * 3);
                case QE_CONTAINMENT -> new Plane(1, 1, 3 - p * 2.25F);
                default -> null;
            };
        }
    }

    static void draw(List<Vertex> vertices, Plane plane, PoseStack.Pose pose, VertexConsumer out, int light, int overlay) {
        Vertex[] polygon = new Vertex[4];
        for (int i = 0; i < vertices.size(); i += 3) {
            int count = 0;
            Vertex previous = vertices.get(i + 2);
            float before = plane == null ? 1 : plane.distance(previous);
            for (int j = 0; j < 3; j++) {
                Vertex next = vertices.get(i + j);
                float after = plane == null ? 1 : plane.distance(next);
                if ((before < 0) != (after < 0)) polygon[count++] = previous.interpolate(next, before / (before - after));
                if (after >= 0) polygon[count++] = next;
                previous = next;
                before = after;
            }
            if (count < 3) continue;
            for (int j = 0; j < 4; j++) polygon[Math.min(j, count - 1)].emit(pose, out, light, overlay);
        }
    }

    private static final class LiftRenderer implements BlockEntityRenderer<ElevatorEntity> {
        private static final Map<String, List<Vertex>> MODEL = read("machines/elevator");
        @Override public int getViewDistance() { return 256; }
        @Override public boolean shouldRenderOffScreen(ElevatorEntity entity) { return true; }
        @Override public void render(ElevatorEntity lift, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            pose.pushPose();
            pose.translate(.5, 0, .5);
            parts(lift.height(), lift.extension(partial), lift.visible(), pose, buffers, light, overlay);
            pose.popPose();
        }

        static void parts(int height, double extension, boolean visible, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            var out = buffers.getBuffer(RenderType.entitySolid(new ResourceLocation("hbm", "textures/models/machines/elevator.png")));
            if (visible) {
                draw(MODEL.get("Base"), null, pose.last(), out, light, overlay);
                pose.pushPose();
                pose.translate(0, extension, 0);
                draw(MODEL.get("Platform"), null, pose.last(), out, light, overlay);
                for (int i = 0; i < extension + 1; i++) {
                    draw(MODEL.get("Piston"), null, pose.last(), out, light, overlay);
                    pose.translate(0, -1, 0);
                }
                pose.popPose();
            }
            for (int i = 0; i <= height; i++) {
                draw(MODEL.get("Guides"), null, pose.last(), out, light, overlay);
                pose.translate(0, 1, 0);
            }
        }
    }

    private static Map<String, List<Vertex>> read(String model) {
        var parts = new LinkedHashMap<String, List<Vertex>>();
        var attributes = Map.of("v", new ArrayList<Vector3f>(), "vt", new ArrayList<Vector3f>(), "vn", new ArrayList<Vector3f>());
        List<Vertex> part = null;
        var file = new ResourceLocation("hbm", "models/" + model + ".obj");
        try (var reader = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
            for (String line; (line = reader.readLine()) != null;) {
                String[] fields = line.trim().split("\\s+");
                switch (fields[0]) {
                    case "o" -> part = parts.computeIfAbsent(fields[1], key -> new ArrayList<>());
                    case "v", "vn", "vt" -> attributes.get(fields[0]).add(new Vector3f(Float.parseFloat(fields[1]),
                            Float.parseFloat(fields[2]), fields.length > 3 ? Float.parseFloat(fields[3]) : 0));
                    case "f" -> {
                        for (int i = 1; i <= 3; i++) {
                            String[] indices = fields[i].split("/");
                            part.add(new Vertex(attributes.get("v").get(Integer.parseInt(indices[0]) - 1),
                                    attributes.get("vt").get(Integer.parseInt(indices[1]) - 1),
                                    attributes.get("vn").get(Integer.parseInt(indices[2]) - 1)));
                        }
                    }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return parts;
    }

    @Override public int getViewDistance() { return 256; }
    @Override public boolean shouldRenderOffScreen(GenericDoorEntity door) { return true; }

    @Override public void render(GenericDoorEntity door, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        DoorType type = door.type;
        float delta = door.state == GenericDoorEntity.OPENING ? partial : door.state == GenericDoorEntity.CLOSING ? -partial : 0;
        float progress = Mth.clamp((door.ticks + delta) / type.ticks, 0, 1);
        pose.pushPose();
        pose.translate(.5, 0, .5);
        pose.mulPose(Axis.YP.rotationDegrees(-90 - door.getBlockState().getValue(GenericDoorBlock.FACING).toYRot()));
        switch (type) {
            case SLIDING_SEAL_DOOR -> pose.translate(.5, 0, 0);
            case TRANSITION_SEAL -> pose.translate(0, 0, .5);
            case WATER_DOOR -> {
                pose.translate(.375, 0, 0);
                pose.mulPose(Axis.YP.rotationDegrees(90));
            }
            case FIRE_DOOR, LARGE_VEHICLE_DOOR -> {
                pose.mulPose(Axis.YP.rotationDegrees(90));
                if (type == DoorType.FIRE_DOOR) pose.translate(-.5, 0, 0);
            }
            case ROUND_AIRLOCK_DOOR -> pose.translate(0, 0, .5);
            case QE_SLIDING -> pose.translate(.53125, .001, .5);
            case QE_CONTAINMENT -> pose.translate(.25, 0, 0);
            case SECURE_ACCESS_DOOR -> pose.translate(0, 1, 0);
        }
        renderParts(type, door.skin, progress, door.state == GenericDoorEntity.CLOSING, false, pose, buffers, light, overlay);
        pose.popPose();
    }

    private void renderParts(DoorType type, int skin, float progress, boolean closing, boolean item, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        if (type == DoorType.TRANSITION_SEAL) {
            TransitionModel.render(progress, pose, buffers, light, overlay);
            return;
        }
        String suffix = skin == 0 ? "" : "_" + type.skins[skin];
        meshes.computeIfAbsent(type, t -> read(t.model)).forEach((name, vertices) -> {
            String path = type.model + suffix;
            if (type == DoorType.VAULT_DOOR) {
                if (item && name.equals("Frame")) return;
                path = "pheodoors/vault/" + (name.equals("Label") ? "label_" + type.skins[skin]
                        : "vault_door_" + (skin < 3 ? "3" : skin < 5 ? "4" : "s"));
            }
            var texture = new ResourceLocation("hbm", "textures/models/" + path + ".png");
            VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(texture));
            pose.pushPose();
            Plane plane = Plane.forPart(type, name, progress);
            if (!name.equals("Frame") && (!item || type.offset > 0)) {
                float ticks = progress * type.ticks;
                if (type == DoorType.SLIDING_BLAST_DOOR) {
                    float distance = 2.125F * blastTravel(ticks, closing);
                    int sign = name.equals("LeftDoor") || name.equals("RightLock") ? 1 : -1;
                    pose.translate(0, 0, sign * distance);
                    if (name.endsWith("Lock")) {
                        pose.translate(0, 1.8125, 0);
                        pose.mulPose(Axis.XP.rotationDegrees(90 + 90 * Mth.clamp(ticks / 4, 0, 1)));
                        pose.translate(0, -1.8125, 0);
                    } else plane = new Plane(2, sign, 2.5F - distance);
                } else if (type == DoorType.SLIDING_SEAL_DOOR) {
                    float distance = .9F * smooth(progress);
                    pose.translate(0, 0, distance);
                    plane = new Plane(2, 1, .5001F - distance);
                } else move(pose, type, name, progress, closing);
            }
            draw(vertices, plane, pose.last(), out, light, overlay);
            pose.popPose();
        });
    }

    private static float blastTravel(float ticks, boolean closing) {
        if (ticks <= 11) return .05F * Mth.clamp((ticks - 7) / 4, 0, 1);
        float angle = (ticks - 11) / 13 * Mth.HALF_PI;
        return .05F + .95F * (closing ? Mth.sin(angle) : 1 - Mth.cos(angle));
    }

    private static float sine(float t) { return .5F - .5F * Mth.cos(Mth.PI * Mth.clamp(t, 0, 1)); }

    private static void move(PoseStack pose, DoorType type, String name, float p, boolean closing) {
        float slide = name.equals("Left") ? p : -p;
        switch (type) {
            case VAULT_DOOR -> {
                float distance = 5 * Mth.clamp((120 * p - 40) / 80, 0, 1);
                pose.translate(-sine(3 * p), 2.5, distance);
                pose.mulPose(Axis.XP.rotationDegrees(360 * distance / (4.25F * Mth.PI)));
                pose.translate(0, -2.5, 0);
            }
            case WATER_DOOR -> {
                float bolt = sine((p * 60 - (closing ? 6 : 0)) / 30);
                pose.translate(-1.1875, 0, 0);
                pose.mulPose(Axis.YP.rotationDegrees(-120 * sine(2 * p - 1)));
                pose.translate(1.1875, 0, 0);
                if (name.equals("Bolts")) pose.translate(-.4 * bolt, 0, 0);
                if (name.equals("Top") || name.equals("Bottom")) {
                    double y = name.equals("Top") ? 2.28125 : .71875;
                    pose.translate(.40625, y, 0);
                    pose.mulPose(Axis.ZP.rotationDegrees(360 * bolt));
                    pose.translate(-.40625, -y, 0);
                }
            }
            case CARGO_DOOR -> pose.translate(0, name.equals("DoorBot") ? 2 * p : closing ? Math.min(1, 2 * p) : Math.max(0, 2 * p - 1), 0);
            case FIRE_DOOR -> pose.translate(0, 2.75 * p, 0);
            case LARGE_VEHICLE_DOOR -> pose.translate(-3 * slide, 0, 0);
            case QE_CONTAINMENT -> pose.translate(0, 2.25 * p, 0);
            case QE_SLIDING -> pose.translate(0, 0, .95 * slide);
            case ROUND_AIRLOCK_DOOR -> pose.translate(0, 0, 1.5 * slide);
            case SECURE_ACCESS_DOOR -> pose.translate(0, 3.5 * p, 0);
            case SILO_HATCH, SILO_HATCH_LARGE -> {
                double pivot = type == DoorType.SILO_HATCH ? -1.875 : -2.875;
                float ticks = p * type.ticks;
                pose.translate(0, .875, pivot);
                pose.mulPose(Axis.XP.rotationDegrees(-240 * smooth((ticks - 20) / 80)));
                pose.translate(0, -.875 + .25 * smooth(ticks / 10), -pivot);
            }
        }
    }

    private static float smooth(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
