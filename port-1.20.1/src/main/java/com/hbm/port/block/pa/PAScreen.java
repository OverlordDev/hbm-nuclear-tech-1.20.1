package com.hbm.port.block.pa;

import com.hbm.port.block.pa.PARegistration.Kind;
import com.hbm.port.client.gui.FluidGuiRenderer;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.ArrayList;
import java.util.Locale;
import net.minecraft.ChatFormatting;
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

@Mod.EventBusSubscriber(modid = "hbm", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class PAScreen extends AbstractContainerScreen<PAMenu> {
    private final PAEntity tile;
    private final ResourceLocation texture;
    private boolean editing;

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(PARegistration.MENU.get(), PAScreen::new));
    }

    PAScreen(PAMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        tile = menu.tile;
        texture = new ResourceLocation("hbm", "textures/gui/particleaccelerator/gui_" + tile.kind.name().toLowerCase(Locale.ROOT) + ".png");
        imageWidth = 176;
        imageHeight = 204;
    }

    @Override protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        if (tile.kind != Kind.RFC) g.drawString(font, title, (tile.kind == Kind.DETECTOR ? 80 : 79) - font.width(title) / 2,
                tile.kind == Kind.SOURCE ? 4 : tile.kind == Kind.DETECTOR ? 5 : 6, 0xffffff, false);
        g.drawString(font, playerInventoryTitle, 8, 110, 4210752, false);
        String temp = (int) Math.ceil(tile.temperature) + "K";
        g.drawString(font, temp, menu.tankX + 32 - font.width(temp), 12, tile.isCool() ? 0x55ffff : 0xff5555, false);
        g.drawString(font, "/123K", menu.tankX + 2, 22, 0x55ffff, false);
        if (tile.kind == Kind.SOURCE) {
            Component state = Component.translatable("pa." + tile.state.name().toLowerCase(Locale.ROOT));
            g.drawString(font, state, 79 - font.width(state) / 2, 76, tile.state.color, false);
        } else if (tile.kind == Kind.DIPOLE) {
            int[] dirs = {tile.dirLower, tile.dirUpper, tile.dirRedstone};
            for (int i = 0; i < 3; i++) g.drawString(font, "NESW".substring(dirs[i], dirs[i] + 1), 65, 31 + i * 14, 0xffffff, false);
            g.drawString(font, tile.threshold + (editing ? "_" : ""), 47, 77, 0xffffff, false);
        }
    }

    private void led(GuiGraphics g, int x, int y, boolean on) {
        if (on) g.blit(texture, leftPos + x, topPos + y, 176, 8, 8, 8);
    }

    @Override protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        g.blit(texture, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int energy = (int) (52 * tile.power / tile.getMaxPower());
        g.blit(texture, leftPos + menu.energyX, topPos + 70 - energy, 184, 52 - energy, 16, energy);
        for (int i = 0; i < 2; i++) {
            int x = leftPos + menu.tankX + 18 * i;
            FluidGuiRenderer.drawVerticalTank(g, i == 0 ? HbmFluids.PERFLUOROMETHYL_COLD : HbmFluids.PERFLUOROMETHYL,
                    tile.coolantTanks[i].getFill(), 4000, x, topPos + 36, 16, 52);
        }
        if (tile.kind.slots == 5) {
            boolean source = tile.kind == Kind.SOURCE;
            led(g, source ? 44 : 43, source ? 16 : 18, tile.isCool());
            led(g, source ? 44 : 43, source ? 41 : 43, tile.power >= tile.kind.usage);
            if (source) g.blit(texture, leftPos + 45, topPos + 73, 176, 52, 68, 14);
        } else if (tile.kind.slots == 2) {
            boolean dipole = tile.kind == Kind.DIPOLE;
            int x = dipole ? 83 : 65, y = dipole ? 54 : 64;
            led(g, x, y, tile.power >= tile.kind.usage);
            led(g, x + 10, y, tile.isCool());
            led(g, x + 20, y, tile.coil() != null);
            if (tile.coil() != null) {
                int coil = tile.coil().ordinal();
                g.blit(texture, leftPos + x, topPos + y - 34, 200 + coil % 2 * 28, (dipole ? 96 : 0) + coil / 2 * 28, 28, 28);
            }
        }
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        super.render(g, mx, my, partial);
        renderTooltip(g, mx, my);
        String text = null;
        if (isHovering(menu.energyX, 18, 16, 52, mx, my)) text = tile.power + " / " + tile.getMaxPower() + " HE";
        for (int i = 0; i < 2; i++) if (isHovering(menu.tankX + 18 * i, 36, 16, 52, mx, my))
            text = (i == 0 ? "PERFLUOROMETHYL_COLD " : "PERFLUOROMETHYL ") + tile.coolantTanks[i].getFill() + " / 4000 mB";
        if (tile.kind == Kind.SOURCE && isHovering(105, 16, 10, 10, mx, my)) {
            var info = new ArrayList<Component>();
            info.add(Component.literal("Last momentum: ").withStyle(ChatFormatting.BLUE)
                    .append(Component.literal(String.format(Locale.US, "%,d", tile.lastSpeed)).withStyle(ChatFormatting.RESET)));
            String key = "pa." + tile.state.name().toLowerCase(Locale.ROOT) + ".desc";
            for (String line : Component.translatable(key).getString().split("\\$")) info.add(Component.literal(line).withStyle(ChatFormatting.YELLOW));
            g.renderComponentTooltip(font, info, mx, my);
        }
        if (tile.kind == Kind.SOURCE && isHovering(105, 28, 10, 10, mx, my)) text = "Cancel operation";
        if (text != null) g.renderTooltip(font, Component.literal(text), mx, my);
    }

    private boolean press(int id) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        return true;
    }
    @Override public boolean mouseClicked(double x, double y, int button) {
        if (tile.kind == Kind.SOURCE && isHovering(105, 28, 10, 10, x, y)) return press(0);
        if (tile.kind == Kind.DIPOLE) {
            editing = isHovering(47, 77, 66, 8, x, y);
            if (editing) return true;
            for (int i = 0; i < 3; i++) if (isHovering(62, 29 + i * 14, 12, 12, x, y)) return press(i);
        }
        return super.mouseClicked(x, y, button);
    }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (editing && key == 259) return press(3);
        if (editing && key == 257) { editing = false; return true; }
        return super.keyPressed(key, scan, mods);
    }
    @Override public boolean charTyped(char c, int mods) {
        if (editing && c >= '0' && c <= '9') return press(4 + c - '0');
        return super.charTyped(c, mods);
    }
}
