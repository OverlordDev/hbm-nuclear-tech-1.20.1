package com.hbm.port.block.machines3;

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
import net.minecraft.util.Mth;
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
        void draw(PoseStack.Pose pose, VertexConsumer out, int color, int light, int overlay, float limit) {
            out.vertex(pose.pose(), pos.x, pos.y, Math.min(limit, pos.z)).color(color | 0xff000000)
                    .uv(uv.x, 1 - uv.y).overlayCoords(overlay).uv2(light)
                    .normal(pose.normal(), normal.x, normal.y, normal.z).endVertex();
        }
    }
    private final Map<String, Map<String, List<Vertex>>> models = new HashMap<>();

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Machines3Registration.ENTITY.get(), context -> new MachineRenderer());
    }

    static IClientItemExtensions itemExtensions() {
        return new IClientItemExtensions() {
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { return ItemRenderer.INSTANCE; }
        };
    }

    static void loop(MachineEntity m) {
        Minecraft.getInstance().getSoundManager().play(new AbstractTickableSoundInstance(
                HbmSounds.get(m.intake ? "block.motor" : "block.engine"), SoundSource.BLOCKS, SoundInstance.createUnseededRandom()) {
            {
                looping = true;
                volume = m.intake ? .25F : 1;
                pitch = m.intake ? 1 : 1 + random.nextFloat() * .1F;
                x = m.core.getX();
                y = m.core.getY();
                z = m.core.getZ();
            }
            @Override public void tick() {
                if (m.isRemoved() || !m.running || m.getLevel() != Minecraft.getInstance().level) stop();
            }
        });
    }

    private static final class ItemRenderer extends BlockEntityWithoutLevelRenderer {
        static final ItemRenderer INSTANCE = new ItemRenderer();
        private final MachineRenderer renderer = new MachineRenderer();

        ItemRenderer() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        }

        @Override public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            var block = ((BlockItem) stack.getItem()).getBlock();
            boolean mill = block == Machines3Registration.MILL.get(), caster = block == Machines3Registration.CASTER.get();
            boolean thresher = block == Machines3Registration.THRESHER.get(), intake = block == Machines3Registration.INTAKE.get();
            String name = mill ? "rockmill" : caster ? "strand_caster" : thresher ? "thresher" : intake ? "intake" : "vending_machine";
            var tag = stack.getTagElement("BlockStateTag");
            boolean snacks = tag != null && tag.getString("snacks").equals("true");
            pose.pushPose();
            pose.translate(.5, .5, .5);
            if (context == ItemDisplayContext.GUI) {
                pose.translate(0, -2D / 16, 0);
                pose.mulPose(Axis.XP.rotationDegrees(30));
                pose.mulPose(Axis.YP.rotationDegrees(45));
                if (mill) pose.translate(0, -1.5 / 16, 0);
                else if (caster) pose.translate(2D / 16, 0, 2D / 16);
                else if (thresher) pose.translate(0, 4D / 16, -8D / 16);
                else if (!intake) pose.translate(0, -4D / 16, 0);
                float scale = (mill ? 3 : caster ? 2 : thresher ? 4.5F : intake ? 5 : 6.25F) / 16;
                pose.scale(scale, scale, scale);
            } else {
                float scale = context == ItemDisplayContext.GROUND ? .375F : .25F;
                pose.scale(scale, scale, scale);
                if (context.firstPerson() || context == ItemDisplayContext.GROUND) pose.mulPose(Axis.YP.rotationDegrees(90));
            }
            if (mill) pose.scale(.75F, .75F, .75F);
            if (thresher) {
                pose.scale(.5F, .5F, .5F);
                pose.mulPose(Axis.YP.rotationDegrees(-90));
            }
            var texture = new ResourceLocation("hbm", "textures/models/machines/" + name + ".png");
            var out = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
            renderer.models.computeIfAbsent(name, MachineRenderer::read).forEach((part, vertices) -> {
                if (part.equals("Soda") && snacks || part.equals("Obamna") && !snacks) return;
                pose.pushPose();
                if (thresher) moveArm(pose, part, 80, System.currentTimeMillis() % 3600 * .25F, 0);
                for (Vertex v : vertices) v.draw(pose.last(), out, -1, light, overlay, Float.POSITIVE_INFINITY);
                pose.popPose();
            });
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

    @Override public boolean shouldRenderOffScreen(MachineEntity m) { return !m.getBlockState().getValue(MachineBlock.PART); }

    @Override public void render(MachineEntity m, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var state = m.getBlockState();
        if (state.getValue(MachineBlock.PART)) return;
        String name = m.mill ? "rockmill" : m.caster ? "strand_caster" : m.thresher ? "thresher" : m.intake ? "intake" : "vending_machine";
        var parts = models.computeIfAbsent(name, MachineRenderer::read);
        var texture = new ResourceLocation("hbm", "textures/models/machines/" + name + ".png");
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        pose.pushPose();
        pose.translate(.5, 0, .5);
        float yaw = state.getValue(MachineBlock.FACING).toYRot();
        pose.mulPose(Axis.YP.rotationDegrees((m.mill ? 270 : m.caster || m.thresher ? 180 : -90) - yaw));
        if (m.intake) pose.translate(-.5, 0, .5);
        if (m.caster) {
            pose.translate(.5, 0, .5);
            pose.mulPose(Axis.YP.rotationDegrees(180));
        }
        float spin = m.rotation + (partial - 1) * m.speed;
        for (var entry : parts.entrySet()) {
            String part = entry.getKey();
            if (part.equals("Soda") && state.getValue(MachineBlock.SNACKS) || part.equals("Obamna") && !state.getValue(MachineBlock.SNACKS)) continue;
            if (part.equals("Frame") && m.getLevel().isEmptyBlock(m.core.above(3))) continue;
            boolean plate = part.equals("plate");
            if (plate && (m.amount == 0 || m.renderCost == 0)) continue;
            pose.pushPose();
            float limit = Float.POSITIVE_INFINITY;
            if (plate) {
                float offset = Math.max(3.4F - .375F * m.amount / m.renderCost, 0);
                pose.translate(0, 0, offset);
                limit = .5F - offset;
            } else if (m.thresher) moveArm(pose, part, 82.5F - Mth.lerp(partial, m.previousAngle, m.angle), spin,
                    m.running ? Math.sin(m.getLevel().getGameTime() * 2 + partial) : 0);
            else if (part.equals("Fan") || part.equals("Wheel")) pose.mulPose(Axis.YP.rotationDegrees(-spin));
            for (Vertex vertex : entry.getValue()) vertex.draw(pose.last(), out, plate ? m.renderColor : -1,
                    plate ? LightTexture.FULL_BRIGHT : light, overlay, limit);
            pose.popPose();
        }
        if (m.caster && m.amount > 0 && m.renderCost > 0) {
            float y = 2.3F + .675F * m.amount / (10 * m.renderCost);
            var lava = buffers.getBuffer(RenderType.entityCutoutNoCull(new ResourceLocation("minecraft", "textures/block/lava_still.png")));
            for (int i = 0; i < 4; i++) {
                int u = i < 2 ? 0 : 1, v = i == 1 || i == 2 ? 1 : 0;
                lava.vertex(pose.last().pose(), u == 0 ? -.9F : .9F, y, v == 0 ? -.999F : .999F)
                        .color(m.renderColor | 0xff000000).uv(u, v / 20F).overlayCoords(overlay).uv2(LightTexture.FULL_BRIGHT)
                        .normal(pose.last().normal(), 0, 1, 0).endVertex();
            }
        }
        pose.popPose();
    }

    private static void moveArm(PoseStack pose, String part, float angle, float spin, double engine) {
        if (part.equals("Base")) return;
        if (part.equals("Engine")) {
            pose.translate(0, .01 * engine, 0);
            return;
        }
        pivot(pose, -1, angle);
        if (part.equals("ArmUpper")) return;
        pivot(pose, -5, -2 * angle);
        if (part.equals("ArmLower")) {
            pose.translate(-.01, 0, 0);
            return;
        }
        pivot(pose, -9, angle);
        pose.translate(.01, 0, 0);
        if (part.equals("Wheel")) pivot(pose, -11, -spin);
    }

    private static void pivot(PoseStack pose, int z, float angle) {
        pose.translate(0, .5, z);
        pose.mulPose(Axis.XP.rotationDegrees(angle));
        pose.translate(0, -.5, -z);
    }
}
