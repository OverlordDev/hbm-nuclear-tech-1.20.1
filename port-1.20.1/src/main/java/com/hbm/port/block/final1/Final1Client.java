package com.hbm.port.block.final1;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Client registration for the event tester screen (original {@code gui_test_storage.png},
 * 176x222, scrollbar at x 154, thumb travel 91px over scroll 0..43) and the slab item
 * variant predicates, mirroring the jungle variant-brick client setup.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class Final1Client {
    private Final1Client() { }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(Final1Registration.EVENT_MENU.get(), EventTesterScreen::new);
            ResourceLocation predicate = new ResourceLocation(HbmPort.MOD_ID, "variant");
            for (int i = 0; i < Final1Registration.FAMILIES.length; i++) {
                int max = Final1Registration.FAMILIES[i].bases().length - 1;
                ItemProperties.register(Final1Registration.SINGLE_SLABS.get(i).get().asItem(),
                        predicate, (stack, level, entity, seed) -> MultiSlab.variantOf(stack, max) / (float) max);
                ItemProperties.register(Final1Registration.DOUBLE_SLABS.get(i).get().asItem(),
                        predicate, (stack, level, entity, seed) -> MultiSlab.variantOf(stack, max) / (float) max);
            }
        });
    }

    private static final class EventTesterScreen extends AbstractContainerScreen<EventTesterMenu> {
        private static final ResourceLocation GUI = new ResourceLocation(HbmPort.MOD_ID, "textures/gui/gui_test_storage.png");
        private boolean dragging;

        EventTesterScreen(EventTesterMenu menu, Inventory inventory, Component title) {
            super(menu, inventory, title);
            imageWidth = 176;
            imageHeight = 222;
            inventoryLabelY = 128;
        }

        private int scrollBarX() {
            return 154;
        }

        private int scrollBarY() {
            int range = 106 - 15;
            double progress = menu.scrollIndex / (double) EventTesterMenu.SCROLL_BOUNDS;
            return 18 + (int) (progress * range);
        }

        private void setScroll(int scroll) {
            int clamped = Mth.clamp(scroll, 0, EventTesterMenu.SCROLL_BOUNDS);
            if (clamped == menu.scrollIndex) return;
            menu.clicked(EventTesterMenu.SLOT_CLICK_ID_REFRESH, clamped, ClickType.PICKUP, minecraft.player);
        }

        @Override
        public boolean mouseClicked(double x, double y, int button) {
            if (button == 0 && leftPos + scrollBarX() <= x && x < leftPos + scrollBarX() + 14
                    && topPos + 17 < y && y < topPos + 17 + 108) {
                dragging = true;
                int scrollY = Mth.clamp((int) (y - topPos - 25), 0, 92);
                setScroll((int) (scrollY / 92.0 * EventTesterMenu.SCROLL_BOUNDS));
                return true;
            }
            return super.mouseClicked(x, y, button);
        }

        @Override
        public boolean mouseDragged(double x, double y, int button, double dragX, double dragY) {
            if (dragging) {
                int scrollY = Mth.clamp((int) (y - topPos - 25), 0, 92);
                setScroll((int) (scrollY / 92.0 * EventTesterMenu.SCROLL_BOUNDS));
                return true;
            }
            return super.mouseDragged(x, y, button, dragX, dragY);
        }

        @Override
        public boolean mouseReleased(double x, double y, int button) {
            dragging = false;
            return super.mouseReleased(x, y, button);
        }

        @Override
        public boolean mouseScrolled(double x, double y, double delta) {
            int dir = delta > 0 ? -1 : delta < 0 ? 1 : 0;
            if (dir != 0) setScroll(menu.scrollIndex + dir);
            return true;
        }

        @Override
        protected void renderBg(GuiGraphics graphics, float partial, int x, int y) {
            graphics.blit(GUI, leftPos, topPos, 0, 0, imageWidth, imageHeight);
            graphics.blit(GUI, leftPos + scrollBarX(), topPos + scrollBarY(), dragging ? 188 : 176, 0, 12, 15);
        }

        @Override
        public void render(GuiGraphics graphics, int x, int y, float partial) {
            renderBackground(graphics);
            super.render(graphics, x, y, partial);
            renderTooltip(graphics, x, y);
        }
    }
}
