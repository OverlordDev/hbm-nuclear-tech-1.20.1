package com.hbm.port.block.dfc;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.dfc.DfcRegistration.Role;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class DfcScreen extends AbstractContainerScreen<DfcMenu> {
    private final ResourceLocation texture;
    private EditBox input;

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(DfcRegistration.MENU.get(), DfcScreen::new));
    }

    private DfcScreen(DfcMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        texture = new ResourceLocation("hbm", "textures/gui/dfc/gui_" + menu.role.name + ".png");
    }

    @Override protected void init() {
        super.init();
        titleLabelX = (imageWidth - font.width(title)) / 2;
        if (menu.role == Role.EMITTER || menu.role == Role.STABILIZER) {
            input = new EditBox(font, leftPos + (menu.role == Role.EMITTER ? 57 : 75), topPos + 57, 29, 12, Component.literal("%"));
            input.setBordered(false);
            input.setMaxLength(3);
            input.setFilter(s -> s.matches("[0-9]*"));
            addRenderableWidget(input);
        }
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (input != null && isHovering(menu.role == Role.EMITTER ? 97 : 124, 52, 18, 18, x, y)) {
            if (!input.getValue().isEmpty()) minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    Mth.clamp(Integer.parseInt(input.getValue()), 1, 100));
            input.setFocused(false);
            return true;
        }
        if (menu.role == Role.EMITTER && isHovering(133, 52, 18, 18, x, y)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        g.blit(texture, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (input != null) {
            if (!input.isFocused()) input.setValue(Long.toString(menu.value(2)));
            boolean emitter = menu.role == Role.EMITTER;
            int height = (int) (menu.value(0) * 52 / (emitter ? 1000000000L : 2500000000L));
            bar(g, emitter ? 26 : 35, height, 176);
            g.blit(texture, leftPos + (emitter ? 53 : 71), topPos + 45, emitter ? 210 : 192, 0, (int) menu.value(2) * 34 / 100, 4);
            if (emitter && menu.value(3) != 0) g.blit(texture, leftPos + 133, topPos + 52, 192, 0, 18, 18);
        }
        if (menu.role == Role.CORE) {
            bar(g, 8, (int) menu.value(4) * 52 / 100, 176);
            bar(g, 152, (int) menu.value(5) * 52 / 100, 192);
        }
        if (menu.role == Role.RECEIVER || menu.role == Role.EMITTER) {
            g.drawString(font, menu.value(1) + " Spk", leftPos + 50, topPos + 30, 0xFF7F7F, false);
            if (menu.role == Role.RECEIVER) g.drawString(font, menu.value(1) * 5000 + " HE", leftPos + 50, topPos + 50, 0xFF7F7F, false);
        }
        for (int i = 0; i < tankXs().length; i++) {
            int x = leftPos + tankXs()[i];
            int height = (int) menu.value(6 + i * 2) * 52 / capacity();
            int color = HbmFluids.fromId((int) menu.value(7 + i * 2)).getColor();
            g.fill(x, topPos + 69 - height, x + 16, topPos + 69, 0xFF000000 | color);
        }
    }

    private int capacity() { return menu.role == Role.CORE || menu.role == Role.INJECTOR ? 128000 : 64000; }
    private int[] tankXs() {
        return switch (menu.role) {
            case CORE -> new int[]{26, 134};
            case INJECTOR -> new int[]{44, 116};
            case STABILIZER -> new int[0];
            default -> new int[]{8};
        };
    }

    private void bar(GuiGraphics g, int x, int height, int u) {
        height = Mth.clamp(height, 0, 52);
        g.blit(texture, leftPos + x, topPos + 69 - height, u, 52 - height, 16, height);
    }

    @Override public void render(GuiGraphics g, int x, int y, float partial) {
        renderBackground(g);
        super.render(g, x, y, partial);
        renderTooltip(g, x, y);
        for (int i = 0; i < tankXs().length; i++) {
            if (isHovering(tankXs()[i], 17, 16, 52, x, y)) g.renderTooltip(font, Component.literal(
                    HbmFluids.fromId((int) menu.value(7 + i * 2)).getName() + " " + menu.value(6 + i * 2) + " / " + capacity() + " mB"), x, y);
        }
        if (input != null && isHovering(menu.role == Role.EMITTER ? 26 : 35, 17, 16, 52, x, y))
            g.renderTooltip(font, Component.literal(menu.value(0) + " HE"), x, y);
    }
}
