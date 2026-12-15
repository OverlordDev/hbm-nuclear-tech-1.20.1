package com.hbm.port.block.collect;

import com.hbm.port.HbmPort;
import com.hbm.port.sound.HbmSounds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Comparator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CollectClient {
    @SubscribeEvent public static void reload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) resources -> CollectMesh.reload());
    }

    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CollectRegistration.DISPLAY.get(), context -> CollectClient::render);
    }

    private static void render(CollectBlock.Display display, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var state = display.getBlockState();
        var type = ((CollectBlock) state.getBlock()).type;
        pose.pushPose();
        pose.translate(.5, 0, .5);
        pose.mulPose(Axis.YN.rotationDegrees(state.getValue(CollectBlock.ROTATION) * 22.5F + 90));
        if (display.squish > 0) {
            double t = display.squish - partial;
            pose.scale(1, (float) (1 - Math.sin(t) * t * .025), 1);
        }
        float scale = switch (type) {
            case YOMI -> .5F;
            case NUMBERNINE -> .75F;
            default -> type.plushie() ? 1 : .25F;
        };
        pose.scale(scale, scale, scale);
        new CollectRenderer(type, pose, buffers, light, overlay).draw(display.squish > 0);
        pose.popPose();
    }

    private static final IClientItemExtensions ITEMS = new IClientItemExtensions() {
        private BlockEntityWithoutLevelRenderer renderer;

        @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            var client = Minecraft.getInstance();
            if (renderer == null) renderer = new BlockEntityWithoutLevelRenderer(client.getBlockEntityRenderDispatcher(), client.getEntityModels()) {
                @Override public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                        MultiBufferSource buffers, int light, int overlay) {
                    var type = ((CollectBlock) ((BlockItem) stack.getItem()).getBlock()).type;
                    pose.pushPose();
                    pose.translate(.5, .5, .5);
                    if (context == ItemDisplayContext.GUI) {
                        pose.translate(0, -.125, 0);
                        pose.mulPose(Axis.XP.rotationDegrees(30));
                        pose.mulPose(Axis.YP.rotationDegrees(135));
                        pose.translate(0, (type.plushie() ? -6 : -3.5) / 16, 0);
                        float size = (type.plushie() ? 6F : 10F) / 16;
                        pose.scale(size, size, size);
                    } else {
                        float size = context == ItemDisplayContext.GROUND ? .375F : .25F;
                        pose.scale(size, size, size);
                        if (context.firstPerson() || context == ItemDisplayContext.GROUND) pose.mulPose(Axis.YP.rotationDegrees(90));
                    }
                    if (type.plushie()) pose.translate(0, .25, 0);
                    if (type == CollectType.NUMBERNINE) pose.translate(0, .25, .25);
                    if (type == CollectType.HUNDUN) pose.translate(.5, .5, 0);
                    float size = type == CollectType.DERG ? 1.5F : type.plushie() ? 1.25F : .5F;
                    pose.scale(size, size, size);
                    new CollectRenderer(type, pose, buffers, light, overlay).draw(false);
                    pose.popPose();
                }
            };
            return renderer;
        }
    };

    static IClientItemExtensions items() { return ITEMS; }

    static void inspect(CollectType type) {
        Minecraft.getInstance().setScreen(new Screen(Component.literal("Nuclear Tech Commemorative Bobblehead")) {
            @Override protected void init() {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(HbmSounds.get("block.bobble"), 1));
            }

            @Override public boolean isPauseScreen() { return false; }
            @Override public boolean keyPressed(int key, int scan, int mods) {
                if (!minecraft.options.keyInventory.matches(key, scan)) return super.keyPressed(key, scan, mods);
                onClose();
                return true;
            }

            @Override public void render(GuiGraphics graphics, int x, int y, float partial) {
                renderBackground(graphics);
                int cx = width / 2, top = height / 2 - 75;
                graphics.fill(cx - 150, top, cx + 150, top + 150, 0xCC003300);
                graphics.drawCenteredString(font, title, cx, top + 10, 0x00ff00);
                String name = type == CollectType.MELLOW ? anagram(type.title) : type.title;
                graphics.drawCenteredString(font, name, cx, top + 20, 0x009900);
                int line = section(graphics, top + 40, "Has contributed", type.contribution);
                section(graphics, line, "On the bottom is the following inscription:", type.inscription);
            }

            private int section(GuiGraphics graphics, int y, String heading, String text) {
                if (text == null) return y;
                graphics.drawCenteredString(font, heading, width / 2, y, 0x00ff00);
                for (String line : text.split("\\$")) graphics.drawCenteredString(font, line, width / 2, y += 10, 0x009900);
                return y + 20;
            }
        });
    }

    private static String anagram(String from) {
        record Letter(char value, double position) { }
        double t = Math.max(0, Math.min(1, Math.sin(System.currentTimeMillis() / 1500D) * .75 + .5));
        var target = new StringBuilder("GEORGEWILLIAMPATON");
        var letters = new ArrayList<Letter>();
        for (int i = 0; i < from.length(); i++) {
            int j = target.indexOf(String.valueOf(from.charAt(i)));
            if (j < 0) continue;
            target.setCharAt(j, ' ');
            letters.add(new Letter(from.charAt(i), i * (1 - t) + j * t));
        }
        letters.sort(Comparator.comparingDouble(Letter::position));
        var result = new StringBuilder();
        for (Letter letter : letters) result.append(letter.value());
        return result.toString();
    }
}
