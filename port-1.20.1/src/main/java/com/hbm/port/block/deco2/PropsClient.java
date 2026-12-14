package com.hbm.port.block.deco2;

import com.hbm.port.HbmPort;
import com.hbm.port.sound.HbmSounds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PropsClient {
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(Deco2PropsRegistration.MENU.get(), CabinetScreen::new));
    }

    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Deco2PropsRegistration.DISPLAY.get(), context -> PropsClient::render);
    }

    private static void render(DisplayEntity display, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        var stack = display.item();
        if (stack.isEmpty() || mc.player == null) return;
        var renderer = mc.getItemRenderer();
        boolean block = stack.getItem() instanceof BlockItem && renderer.getModel(stack, display.getLevel(), null, 0).isGui3d();
        pose.pushPose();
        if (display.getBlockState().getBlock() instanceof DisplayBlock.Skeleton) {
            pose.translate(.5, 0, .5);
            pose.mulPose(Axis.YP.rotationDegrees(90 - display.getBlockState().getValue(DisplayBlock.Skeleton.FACING).toYRot()));
            if (!block) pose.scale(1.5F, 1.5F, 1.5F);
            pose.translate(0, .125, 0);
        } else {
            pose.translate(.5, 1, .5);
            pose.scale(1.5F, 1.5F, 1.5F);
            pose.translate(0, Math.sin((mc.player.tickCount + partial) * .1) * .0625 + (block ? .0625 : .125), 0);
            if (!block) pose.mulPose(Axis.YN.rotationDegrees(mc.player.getViewYRot(partial) + 180));
        }
        pose.translate(0, .125, 0);
        renderer.renderStatic(stack, ItemDisplayContext.GROUND, light, overlay, pose, buffers, display.getLevel(), 0);
        pose.popPose();
    }

    private static final class CabinetScreen extends AbstractContainerScreen<CabinetMenu> {
        private static final ResourceLocation GUI = ResourceLocation.fromNamespaceAndPath("hbm", "textures/gui/storage/gui_file_cabinet.png");

        CabinetScreen(CabinetMenu menu, Inventory inv, Component title) {
            super(menu, inv, title);
            imageWidth = 176;
            imageHeight = 170;
            inventoryLabelY = 76;
        }

        @Override protected void init() {
            super.init();
            titleLabelX = imageWidth / 2 - font.width(title) / 2;
        }

        @Override protected void renderBg(GuiGraphics graphics, float partial, int x, int y) {
            graphics.blit(GUI, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        }

        @Override public void render(GuiGraphics graphics, int x, int y, float partial) {
            renderBackground(graphics);
            super.render(graphics, x, y, partial);
            renderTooltip(graphics, x, y);
        }
    }

    static void inspect(SnowglobeBlock.Type type) {
        Minecraft.getInstance().setScreen(new Screen(Component.literal("Nuclear Tech Commemorative Snowglobe")) {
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
                graphics.drawCenteredString(font, type.label, cx, top + 20, 0x009900);
                if (type.inscription == null) return;
                graphics.drawCenteredString(font, "On the bottom is the following inscription:", cx, top + 40, 0x00ff00);
                int line = top + 50;
                for (var text : font.split(Component.literal(type.inscription), 280)) {
                    graphics.drawCenteredString(font, text, cx, line, 0x009900);
                    line += 10;
                }
            }
        });
    }
}
