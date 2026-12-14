package com.hbm.port.block.drone;

import com.hbm.port.HbmPort;
import com.hbm.port.block.crane.CranePatternMatcher;
import com.hbm.port.block.drone.DroneRegistration.Role;
import java.util.List;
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

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class DroneScreen extends AbstractContainerScreen<DroneMenu> {
    private final ResourceLocation texture;

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (Role role : Role.values()) if (role.menu != null) MenuScreens.register(role.menu.get(), DroneScreen::new);
        });
    }

    private DroneScreen(DroneMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        texture = new ResourceLocation("hbm", "textures/gui/storage/gui_drone_" + menu.role.name().toLowerCase(Locale.ROOT) + ".png");
        imageWidth = 176;
        imageHeight = menu.role == Role.DOCK ? 185 : 186;
        inventoryLabelY = imageHeight - 94;
    }

    @Override protected void renderBg(GuiGraphics g, float partial, int x, int y) {
        g.blit(texture, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override protected void renderLabels(GuiGraphics g, int x, int y) {
        g.drawString(font, title, imageWidth / 2 - font.width(title) / 2, 6, 0x404040, false);
        g.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 0x404040, false);
    }

    @Override public void render(GuiGraphics g, int x, int y, float partial) {
        renderBackground(g);
        super.render(g, x, y, partial);
        renderTooltip(g, x, y);
        if (menu.role == Role.REQUESTER && menu.getCarried().isEmpty() && hoveredSlot != null && hoveredSlot.index < 9) {
            String mode = menu.mode(hoveredSlot.index);
            if (mode != null) g.renderComponentTooltip(font, List.of(
                    Component.literal("Right click to change").withStyle(ChatFormatting.RED),
                    Component.literal(CranePatternMatcher.label(mode)).withStyle(ChatFormatting.YELLOW)), x, y - 30);
        }
    }
}
