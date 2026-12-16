package com.hbm.port.block.soyuz;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.client.gui.FluidGuiRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = "hbm", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SoyuzScreen extends AbstractContainerScreen<SoyuzMenu> {
    private final ResourceLocation texture;
    private final boolean lambda;

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(SoyuzRegistration.MENU.get(), SoyuzScreen::new));
    }

    private SoyuzScreen(SoyuzMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        lambda = menu.layout == Layout.LAMBDA;
        boolean capsule = menu.layout == Layout.CAPSULE;
        imageWidth = lambda || capsule ? 176 : 194;
        imageHeight = lambda ? 226 : capsule ? 186 : 244;
        inventoryLabelX = lambda || capsule ? 8 : 17;
        inventoryLabelY = imageHeight - 94;
        String name = switch (menu.layout) {
            case CAPSULE -> "storage/gui_soyuz_capsule";
            case LAMBDA -> "machine/gui_launchpad_lambda";
            case SOYUZ -> "machine/gui_launchpad_soyuz";
            default -> "machine/gui_soyuz";
        };
        texture = new ResourceLocation("hbm", "textures/gui/" + name + ".png");
    }

    private boolean ready() {
        return menu.layout == Layout.LEGACY || menu.values[2].get() == (lambda ? 1 : SoyuzPadEntity.SoyuzStatus.READY.ordinal());
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (menu.layout != Layout.CAPSULE) {
            int id = -1;
            if (isHovering(lambda ? 34 : 97, lambda ? 43 : 52, 18, 18, x, y)) id = 1;
            if (isHovering(lambda ? 52 : 79, lambda ? 43 : 52, 18, 18, x, y)) id = 2;
            if (isHovering(lambda ? 43 : 88, lambda ? 70 : 97, 18, 18, x, y) && ready()) id = 0;
            if (id >= 0) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    private int amount(int i) {
        return (menu.values[3 + i*2].get() & 65535) | (menu.values[4 + i*2].get() << 16);
    }

    /** Fixed tank fluids per layout, exactly as constructed in {@code PadEntity}. */
    private HbmFluid tankFluid(int i) {
        if (lambda) return i == 1 ? HbmFluids.GASOLINE_LEADED : HbmFluids.PEROXIDE;
        return i == 1 ? (menu.layout == Layout.LEGACY ? HbmFluids.KEROSENE : HbmFluids.KEROSENE_REFORM) : HbmFluids.OXYGEN;
    }

    @Override protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        g.blit(texture, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (menu.layout == Layout.CAPSULE) return;
        int shift = (lambda ? menu.values[1].get() : 1 - menu.values[1].get()) * 18;
        g.blit(texture, leftPos + (lambda ? 34 : 79) + shift, topPos + (lambda ? 43 : 52), 210 + shift, 26, 18, 18);
        if (ready()) g.blit(texture, leftPos + (lambda ? 43 : 88), topPos + (lambda ? 70 : 97), 210, 44, 18, 18);
        for (int i = 0; i < 3; i++) {
            int x = leftPos + (lambda ? 89 : 134) + i * 18;
            int bottom = topPos + (lambda ? 78 : 96);
            int height = amount(i) * 52 / (i == 0 ? 1_000_000 : lambda ? 64_000 : 128_000);
            if (i == 0) g.blit(texture, x, bottom - height, 194, 52 - height, 16, height);
            else FluidGuiRenderer.drawVerticalTank(g, tankFluid(i), amount(i), lambda ? 64_000 : 128_000, x, bottom - 52, 16, 52);
            g.blit(texture, x + 5, bottom - 65, menu.values[9+i].get() == 1 ? 210 : 216, 0, 6, 8);
        }
        int ticks = menu.values[0].get();
        if (ticks > 0) g.drawCenteredString(font, "%02d:%02d".formatted(ticks / 20, ticks % 20 * 5),
                leftPos + (lambda ? 52 : 97), topPos + (lambda ? 103 : 121), 0xff0000);
    }

    @Override public void render(GuiGraphics g, int x, int y, float partial) {
        renderBackground(g);
        super.render(g, x, y, partial);
        renderTooltip(g, x, y);
        if (menu.layout != Layout.CAPSULE) for (int i = 0; i < 3; i++) {
            if (isHovering((lambda ? 89 : 134) + i*18, lambda ? 26 : 44, 16, 52, x, y)) {
                g.renderTooltip(font, Component.literal(amount(i) + (i == 0 ? " HE" : " mB")), x, y);
            }
        }
    }
}
