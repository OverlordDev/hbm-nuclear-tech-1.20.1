package com.hbm.port.block.machines7;

import com.hbm.port.block.machines7.Machines7Registration.Kind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = "hbm", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MachineRenderer implements BlockEntityRenderer<MachineEntity> {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Machines7Registration.ENTITY.get(), c -> new MachineRenderer());
    }
    @SubscribeEvent public static void colors(RegisterColorHandlersEvent.Item event) {
        for (Track t : Track.values()) event.register((s, layer) -> layer == 1 ? t.color : -1, t.item.get());
    }
    static IClientItemExtensions extensions() {
        return new IClientItemExtensions() {
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { return ItemRenderer.INSTANCE; }
        };
    }
    private static final class ItemRenderer extends BlockEntityWithoutLevelRenderer {
        static final ItemRenderer INSTANCE = new ItemRenderer();
        private final MachineRenderer renderer = new MachineRenderer();
        ItemRenderer() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()); }
        @Override public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            Kind k = ((MachineBlock) ((BlockItem) stack.getItem()).getBlock()).kind;
            pose.pushPose();
            pose.translate(.5, .5, .5);
            if (context == ItemDisplayContext.GUI) {
                pose.mulPose(Axis.XP.rotationDegrees(30));
                pose.mulPose(Axis.YP.rotationDegrees(45));
            }
            float scale = switch (k) {
                case COMPUTER -> 2.5F * .5F / 16;
                case PRESS -> 4.5F / 16;
                default -> 5F * 2 / 16;
            };
            pose.scale(scale, scale, scale);
            pose.translate(0, k == Kind.PRESS ? -1.5 : k == Kind.COMPUTER ? -4 : -.5, k == Kind.COMPUTER ? -2.5 : 0);
            renderer.draw(k, null, 0, pose, buffers, light, overlay);
            pose.popPose();
        }
    }
    private record Vertex(Vector3f point, Vector3f uv, Vector3f normal) {}
    private final Map<String, Map<String, List<Vertex>>> models = new HashMap<>();
    private static Map<String, List<Vertex>> read(String model) {
        var parts = new HashMap<String, List<Vertex>>();
        var attributes = Map.of("v", new ArrayList<Vector3f>(), "vt", new ArrayList<Vector3f>(), "vn", new ArrayList<Vector3f>());
        List<Vertex> part = null;
        var file = new ResourceLocation("hbm", "models/machines/" + model + ".obj");
        try (var reader = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
            for (String line; (line = reader.readLine()) != null;) {
                String[] f = line.trim().split("\\s+");
                switch (f[0]) {
                    case "o" -> part = parts.computeIfAbsent(f[1], key -> new ArrayList<>());
                    case "v", "vt", "vn" -> attributes.get(f[0]).add(new Vector3f(Float.parseFloat(f[1]), Float.parseFloat(f[2]),
                            f.length > 3 ? Float.parseFloat(f[3]) : 0));
                    case "f" -> {
                        for (int i = 1; i <= 3; i++) {
                            String[] index = f[i].split("/");
                            part.add(new Vertex(attributes.get("v").get(Integer.parseInt(index[0]) - 1),
                                    attributes.get("vt").get(Integer.parseInt(index[1]) - 1), attributes.get("vn").get(Integer.parseInt(index[2]) - 1)));
                        }
                        part.add(part.get(part.size() - 1));
                    }
                }
            }
        } catch (IOException e) { throw new UncheckedIOException(e); }
        return parts;
    }
    private record Model(PoseStack pose, MultiBufferSource buffers, int light, int overlay, String name, Map<String, List<Vertex>> parts) {
        void part(String group) { part(group, name, light, -1, 0, 0); }
        void part(String group, String texture, int brightness, int color, float u, float v) {
            var out = buffers.getBuffer(RenderType.entityCutoutNoCull(new ResourceLocation("hbm", "textures/models/machines/" + texture + ".png")));
            for (Vertex a : parts.get(group)) {
                out.vertex(pose.last().pose(), a.point.x, a.point.y, a.point.z).color(color).uv(a.uv.x + u, 1 - a.uv.y + v)
                        .overlayCoords(overlay).uv2(brightness).normal(pose.last().normal(), a.normal.x, a.normal.y, a.normal.z).endVertex();
            }
        }
    }
    @Override public boolean shouldRenderOffScreen(MachineEntity m) { return m.kind == Kind.COMPUTER || m.kind == Kind.PRESS; }
    @Override public int getViewDistance() { return 256; }
    @Override public void render(MachineEntity m, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (m.kind == Kind.SIREN) return;
        Direction face = m.getBlockState().getValue(MachineBlock.FACE);
        pose.pushPose();
        pose.translate(.5, 0, .5);
        if (m.kind == Kind.INSERTER) {
            pose.translate(0, .5, 0);
            pose.mulPose(face.getRotation());
            pose.translate(0, -.5, 0);
        } else if (m.kind != Kind.DRUM) pose.mulPose(Axis.YP.rotationDegrees((m.kind == Kind.COMPUTER ? 0 : -90) - face.toYRot()));
        draw(m.kind, m, partial, pose, buffers, light, overlay);
        pose.popPose();
    }
    private void draw(Kind k, MachineEntity m, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        String id = k == Kind.DRUM ? "drum" : k.id.replace("machine_", "");
        Model model = new Model(pose, buffers, light, overlay, id, models.computeIfAbsent(id, MachineRenderer::read));
        long ticks = m == null ? 0 : m.getLevel().getGameTime();
        switch (k) {
            case DRUM -> model.part("Cube_Cube.001", "drum_gray", light, -1, 0, 0);
            case PRESS -> {
                model.part("Press");
                model.part("Belt", "conveyor_press_belt", light, -1, 0, (ticks % 16 + partial) / 16);
                if (m != null) pose.translate(0, -m.press * .75, 0);
                model.part("Piston");
            }
            case COMPUTER -> {
                model.part("Computer");
                model.part("Lights", "supercomputer_scan", LightTexture.FULL_BRIGHT, m == null || m.processing ? -1 : 0xff000000,
                        -(ticks % 20 + partial) / 20, 0);
            }
            case INSERTER -> {
                model.part("Frame");
                if (m != null) pose.translate(0, m.extend * .9375 / 25, 0);
                model.part("Piston");
            }
            case TAPE -> {
                model.part("Frame");
                if (m == null) return;
                for (int i = 0; i < 12; i++) {
                    int type = Media.indicator(m.getItem(i));
                    if (type == 0) continue;
                    pose.pushPose();
                    pose.translate(0, .25 - .5 * (i / 6), .3125 - (i % 6) * .125);
                    model.part("Drive");
                    model.part("Light", id, LightTexture.FULL_BRIGHT, type == 1 ? 0xffff0000 : type == 2 ? 0xffffbf00 : 0xff00ff00, 0, 0);
                    pose.popPose();
                }
            }
            default -> { }
        }
    }
}
