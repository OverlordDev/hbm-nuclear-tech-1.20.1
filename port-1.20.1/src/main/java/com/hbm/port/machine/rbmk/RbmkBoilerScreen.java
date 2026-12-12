package com.hbm.port.machine.rbmk;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code GUIRBMKBoiler}: 176 x 186, feed gauge at (126, 24, 14, 58), steam gauge at
 * (91, 43, 4, 22), steam-type marker at (36, 24, 14, 58) and the compressor button at
 * (33, 21, 20, 64). Tanks are colour fills instead of the 1.7.10 fluid atlas.
 */
public class RbmkBoilerScreen extends AbstractContainerScreen<RbmkBoilerMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/reactors/gui_rbmk_boiler.png");
    private static final int FEED_X = 126;
    private static final int FEED_BOTTOM = 82;
    private static final int FEED_HEIGHT = 58;
    private static final int STEAM_X = 91;
    private static final int STEAM_BOTTOM = 65;
    private static final int STEAM_HEIGHT = 22;

    public RbmkBoilerScreen(RbmkBoilerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        HbmFluid feed = HbmFluids.WATER;
        int feedHeight = (int) Mth.clamp((long) this.menu.feedFill() * FEED_HEIGHT / Math.max(1, this.menu.feedMax()), 0, FEED_HEIGHT);
        if (feedHeight > 0) graphics.fill(this.leftPos + FEED_X, this.topPos + FEED_BOTTOM - feedHeight,
                this.leftPos + FEED_X + 14, this.topPos + FEED_BOTTOM, 0xFF000000 | feed.getColor());

        int steamHeight = Math.round(this.menu.steamScaled() * (float) STEAM_HEIGHT / 1_000F);
        HbmFluid steam = HbmFluids.fromId(this.menu.steamType());
        if (steamHeight > 0) graphics.fill(this.leftPos + STEAM_X, this.topPos + STEAM_BOTTOM - steamHeight,
                this.leftPos + STEAM_X + 4, this.topPos + STEAM_BOTTOM, 0xFF000000 | steam.getColor());

        int type = this.menu.steamType();
        int offset = type == HbmFluids.STEAM.getId() ? 0 : type == HbmFluids.HOTSTEAM.getId() ? 1
                : type == HbmFluids.SUPERHOTSTEAM.getId() ? 2 : type == HbmFluids.ULTRAHOTSTEAM.getId() ? 3 : -1;
        if (offset >= 0) graphics.blit(TEXTURE, this.leftPos + 36, this.topPos + 24, 194 + offset * 14, 0, 14, 58);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(FEED_X, 24, 14, FEED_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, tankTooltip(HbmFluids.WATER, this.menu.feedFill(), this.menu.feedMax()), mouseX, mouseY);
        } else if (this.isHovering(STEAM_X - 1, 43, 6, STEAM_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, tankTooltip(HbmFluids.fromId(this.menu.steamType()),
                    RbmkBoilerEntity.steamFromScale(this.menu.steamScaled()), RbmkBoilerEntity.STEAM_CAPACITY), mouseX, mouseY);
        } else if (this.isHovering(33, 21, 20, 64, mouseX, mouseY)) {
            graphics.renderTooltip(this.font, Component.literal("Compress steam"), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private static List<Component> tankTooltip(HbmFluid fluid, int fill, int max) {
        return List.of(Component.literal(fluid.getName()), Component.literal(fill + "/" + max + " mB"),
                Component.literal("Pressure: 0"));
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.minecraft != null && this.minecraft.gameMode != null
                && mouseX >= this.leftPos + 33 && mouseX < this.leftPos + 53
                && mouseY >= this.topPos + 21 && mouseY < this.topPos + 85) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, RbmkBoilerMenu.BUTTON_COMPRESS);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
