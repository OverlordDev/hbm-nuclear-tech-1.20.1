package com.hbm.port.block.machines5;

import com.hbm.port.sound.HbmSounds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = "hbm", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MachineRenderer implements BlockEntityRenderer<MachineEntity> {
    private record Vertex(Vector3f pos, Vector3f uv, Vector3f normal) {
        void draw(PoseStack.Pose pose, VertexConsumer out, int color, int light, int overlay, float scroll, boolean core) {
            out.vertex(pose.pose(), pos.x, pos.y, pos.z).color(color | 0xff000000)
                    .uv(core ? uv.x / 2 : uv.x, core ? (1 - uv.y + scroll) / 2 : 1 - uv.y).overlayCoords(overlay).uv2(light)
                    .normal(pose.normal(), normal.x, normal.y, normal.z).endVertex();
        }
    }
    private final Map<String, Map<String, List<Vertex>>> models = new HashMap<>();

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Machines5Registration.ENTITY.get(), context -> new MachineRenderer());
    }

    static IClientItemExtensions itemExtensions() {
        return new IClientItemExtensions() {
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { return ItemRenderer.INSTANCE; }
        };
    }

    private static final class ItemRenderer extends BlockEntityWithoutLevelRenderer {
        static final ItemRenderer INSTANCE = new ItemRenderer();
        private final MachineRenderer renderer = new MachineRenderer();

        ItemRenderer() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        }

        @Override public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            var block = (MachineBlock) ((BlockItem) stack.getItem()).getBlock();
            pose.pushPose();
            pose.translate(.5, .5, .5);
            if (context == ItemDisplayContext.GUI) {
                pose.translate(0, -2D / 16, 0);
                pose.mulPose(Axis.XP.rotationDegrees(30));
                pose.mulPose(Axis.YP.rotationDegrees(45));
                double shift = switch (block.model) {
                    case "tower_large" -> -3;
                    case "fraction_spacer" -> 0;
                    case "hephaestus" -> -4.5;
                    default -> -4;
                };
                pose.translate(0, shift / 16, 0);
                float scale = switch (block.model) {
                    case "tower_large" -> 3.8F;
                    case "fraction_spacer" -> 3.25F;
                    case "hephaestus" -> 2.25F;
                    default -> 3F;
                };
                pose.scale(scale / 16, scale / 16, scale / 16);
            } else {
                float scale = context == ItemDisplayContext.GROUND ? .375F : .25F;
                pose.scale(scale, scale, scale);
                if (context.firstPerson() || context == ItemDisplayContext.GROUND) pose.mulPose(Axis.YP.rotationDegrees(90));
            }
            float common = block.radius > 1 ? .25F : block.height == 1 ? 1F : .5F;
            pose.scale(common, common, common);
            renderer.draw(block.model, pose, buffers, light, overlay, false, 0);
            pose.popPose();
        }
    }

    // The five source OBJs use named objects, absolute v/vt/vn indices and triangles.
    private static Map<String, List<Vertex>> read(String name) {
        Map<String, List<Vertex>> parts = new HashMap<>();
        var attributes = Map.of("v", new ArrayList<Vector3f>(), "vt", new ArrayList<Vector3f>(), "vn", new ArrayList<Vector3f>());
        List<Vertex> part = null;
        var file = new ResourceLocation("hbm", "models/machines/" + name + ".obj");
        try (var reader = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
            for (String line; (line = reader.readLine()) != null;) {
                String[] fields = line.trim().split("\\s+");
                switch (fields[0]) {
                    case "o" -> part = parts.computeIfAbsent(fields[1], key -> new ArrayList<>());
                    case "v", "vt", "vn" -> attributes.get(fields[0]).add(new Vector3f(Float.parseFloat(fields[1]),
                            Float.parseFloat(fields[2]), fields.length > 3 ? Float.parseFloat(fields[3]) : 0));
                    case "f" -> {
                        for (int i = 1; i <= 3; i++) {
                            String[] idx = fields[i].split("/");
                            part.add(new Vertex(attributes.get("v").get(Integer.parseInt(idx[0]) - 1),
                                    attributes.get("vt").get(Integer.parseInt(idx[1]) - 1),
                                    attributes.get("vn").get(Integer.parseInt(idx[2]) - 1)));
                        }
                        part.add(part.get(part.size() - 1));
                    }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return parts;
    }

    @Override public boolean shouldRenderOffScreen(MachineEntity m) { return true; }
    @Override public int getViewDistance() { return 256; }

    @Override public void render(MachineEntity m, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(.5, 0, .5);
        boolean active = m.bufferedHeat > 0;
        draw(m.machine.model, pose, buffers, light, overlay, active, m.rotation + (active ? (partial - 1) * .5F : 0));
        pose.popPose();
    }

    private void draw(String name, PoseStack pose, MultiBufferSource buffers, int light, int overlay, boolean active, float angle) {
        models.computeIfAbsent(name, MachineRenderer::read).forEach((part, vertices) -> {
            boolean core = part.equals("Core"), rotor = part.equals("Rotor");
            var texture = core ? active ? "lava" : "cobblestone" : name;
            var id = new ResourceLocation("hbm", "textures/models/machines/" + texture + ".png");
            var out = buffers.getBuffer(RenderType.entityCutoutNoCull(id));
            pose.pushPose();
            if (rotor) pose.mulPose(Axis.YP.rotationDegrees(angle));
            for (int i = 0; i < (rotor ? 3 : 1); i++) {
                for (var v : vertices) v.draw(pose.last(), out, core && !active ? 0x808080 : -1,
                        core && active ? LightTexture.FULL_BRIGHT : light, overlay, angle / 10, core);
                if (rotor) pose.mulPose(Axis.YP.rotationDegrees(120));
            }
            pose.popPose();
        });
    }

    static void animate(MachineEntity m) {
        var level = m.getLevel();
        var pos = m.getBlockPos();
        var rand = level.random;
        if (m.waterTimer > 0) {
            boolean large = m.machine.radius == 4;
            if (level.getGameTime() % (large ? 4 : 2) == 0) {
                double x = large ? rand.nextDouble() * 3 - 1.5 : 0;
                double z = large ? rand.nextDouble() * 3 - 1.5 : 0;
                Minecraft.getInstance().particleEngine.add(new TowerParticle((net.minecraft.client.multiplayer.ClientLevel) level,
                        pos.getX() + .5 + x, pos.getY() + (large ? 1 : 18), pos.getZ() + .5 + z, large));
            }
            m.waterTimer--;
        }
        if (m.geo && m.bufferedHeat > 0) {
            m.rotation = (m.rotation + .5F) % 360;
            if (rand.nextInt(7) == 0) level.addParticle(net.minecraft.core.particles.ParticleTypes.CLOUD,
                    pos.getX() + .5 + rand.nextGaussian() * 2, pos.getY() + 6 + rand.nextGaussian() * 3,
                    pos.getZ() + .5 + rand.nextGaussian() * 2, 0, 0, 0);
        }
        if (m.running) m.audioTime = 20;
        if (m.audioTime > 0) m.audioTime--;
        if (m.playing || m.audioTime == 0 && m.bufferedHeat == 0) return;
        m.playing = true;
        Minecraft.getInstance().getSoundManager().play(new AbstractTickableSoundInstance(
                HbmSounds.get(m.geo ? "block.hephaestusRunning" : "block.boiler"), SoundSource.BLOCKS, SoundInstance.createUnseededRandom()) {
            {
                looping = true;
                volume = m.geo ? .75F : .25F;
                x = pos.getX();
                y = pos.getY() + (m.geo ? 5 : 0);
                z = pos.getZ();
            }
            @Override public void tick() {
                if (m.isRemoved() || m.getLevel() != Minecraft.getInstance().level || m.audioTime == 0 && m.bufferedHeat == 0) {
                    m.playing = false;
                    stop();
                }
            }
        });
    }
}
