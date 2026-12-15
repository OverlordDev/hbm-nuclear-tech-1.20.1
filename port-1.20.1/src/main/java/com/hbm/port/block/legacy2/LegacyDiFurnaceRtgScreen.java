package com.hbm.port.block.legacy2;

import com.hbm.port.machine.slopperradiolysis.RtgPellets;
import com.hbm.port.machine.slopperradiolysis.SlopperRadiolysisRegistration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineDiFurnaceRTG}: the original 176 x 166
 * {@code textures/gui/processing/gui_rtg_difurnace.png}. Power icon (176, 31) 18 x 16 at (58, 36)
 * when heat is at least 15; progress (176, 14), size (progress * 24 / 1200 + 1, 17) at (101, 35).
 * The two 16 x 16 info icons left of the panel use {@code gui_utility.png} regions (8, 0) and
 * (24, 0); hovering the heat icon, either info icon or input slots shows the original texts.
 */
public class LegacyDiFurnaceRtgScreen extends AbstractContainerScreen<LegacyDiFurnaceRtgMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_rtg_difurnace.png");
    private static final ResourceLocation UTILITY = new ResourceLocation("hbm", "textures/gui/gui_utility.png");
    private static final int[][] INPUT_POS = {{80, 18}, {80, 54}};

    public LegacyDiFurnaceRtgScreen(LegacyDiFurnaceRtgMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.imageHeight - 96 + 2, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        if (this.menu.power() >= LegacyDiFurnaceRtgEntity.MIN_HEAT) {
            graphics.blit(TEXTURE, this.leftPos + 58, this.topPos + 36, 176, 31, 18, 16);
        }
        int progress = this.menu.progress() * 24 / LegacyDiFurnaceRtgEntity.TIME_REQUIRED;
        graphics.blit(TEXTURE, this.leftPos + 101, this.topPos + 35, 176, 14, progress + 1, 17);
        graphics.blit(UTILITY, this.leftPos - 15, this.topPos + 36, 8, 0, 16, 16);
        graphics.blit(UTILITY, this.leftPos - 15, this.topPos + 52, 24, 0, 16, 16);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (this.isHovering(58, 36, 18, 16, mouseX, mouseY)) {
            graphics.renderTooltip(this.font, Component.translatable("desc.gui.rtg.heat", this.menu.power()), mouseX, mouseY);
            return;
        }
        if (this.isHovering(-15, 36, 16, 16, mouseX, mouseY)) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("desc.gui.rtg.pellets"));
            for (RtgPellets.Pellet pellet : RtgPellets.Pellet.values()) {
                ItemStack stack = new ItemStack(SlopperRadiolysisRegistration.pellet(pellet));
                lines.add(Component.translatable("desc.gui.rtg.pelletHeat", stack.getHoverName(), pellet.heat));
            }
            graphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            return;
        }
        if (this.isHovering(-15, 52, 16, 16, mouseX, mouseY)) {
            List<Component> lines = new ArrayList<>();
            for (String line : Component.translatable("desc.gui.rtgBFurnace.desc").getString().split("\\$")) lines.add(Component.literal(line));
            graphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            return;
        }
        if (this.menu.getCarried().isEmpty()) {
            for (int i = 0; i < 2; i++) {
                if (this.isHovering(INPUT_POS[i][0], INPUT_POS[i][1], 16, 16, mouseX, mouseY)) {
                    String name = Direction.from3DDataValue(i == 0 ? this.menu.sideUpper() : this.menu.sideLower()).name().toUpperCase(Locale.ROOT);
                    graphics.renderTooltip(this.font, Component.literal(ChatFormatting.YELLOW + "Accepts items from: " + name), mouseX, mouseY);
                    return;
                }
            }
        }
    }
}
