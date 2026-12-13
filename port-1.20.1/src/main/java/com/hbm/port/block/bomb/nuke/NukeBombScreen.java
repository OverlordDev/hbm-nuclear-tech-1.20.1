package com.hbm.port.block.bomb.nuke;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code GUINukeGadget}, {@code GUINukeBoy}, {@code GUINukeMan} and {@code GUINukeMike} in
 * one screen: the original 176 x N schematic texture, the original component ghost overlays, the
 * original green "ready" indicator and the original info panel with
 * {@code desc.gui.nuke*.desc}.
 *
 * <p>The original GUIs have no text fields and no buttons; the only dynamic elements are those
 * overlays, so there is nothing to send back to the server. The client computes the component
 * checks from the synchronised slots through {@link NukeBombMenu}, exactly like the 1.7.10 GUI read
 * the tile entity directly.</p>
 */
public class NukeBombScreen extends AbstractContainerScreen<NukeBombMenu> {
    private static final ResourceLocation UTILITY = new ResourceLocation("hbm", "textures/gui/gui_utility.png");

    private final NukeBombKind kind;
    private final ResourceLocation texture;

    public NukeBombScreen(NukeBombMenu menu, Inventory inventory, Component title, NukeBombKind kind) {
        super(menu, inventory, title);
        this.kind = kind;
        this.texture = kind.guiTexture();
        this.imageWidth = 176;
        this.imageHeight = kind.guiHeight();
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title,
                this.imageWidth / 2 - this.font.width(this.title) / 2, this.kind.titleY(), 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.imageHeight - 94, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(this.texture, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        switch (this.kind) {
            case GADGET, MAN -> this.drawLensOverlays(graphics);
            case BOY -> this.drawBoyOverlays(graphics);
            case MIKE -> this.drawMikeOverlays(graphics);
        }
        graphics.blit(UTILITY, this.leftPos - 16, this.topPos + 16, 8, 0, 16, 16);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (this.isHovering(-16, 16, 16, 16, mouseX, mouseY)) this.drawDesc(graphics);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    /** {@code GUINukeGadget} / {@code GUINukeMan}: four lens quadrants and the readiness lamp. */
    private void drawLensOverlays(GuiGraphics graphics) {
        if (this.menu.lens(1)) graphics.blit(this.texture, this.leftPos + 82, this.topPos + 19, 176, 0, 24, 24);
        if (this.menu.lens(2)) graphics.blit(this.texture, this.leftPos + 106, this.topPos + 19, 200, 0, 24, 24);
        if (this.menu.lens(3)) graphics.blit(this.texture, this.leftPos + 82, this.topPos + 43, 176, 24, 24, 24);
        if (this.menu.lens(4)) graphics.blit(this.texture, this.leftPos + 106, this.topPos + 43, 200, 24, 24, 24);
        if (this.menu.ready()) graphics.blit(this.texture, this.leftPos + 134, this.topPos + 35, 176, 48, 16, 16);
    }

    /** {@code GUINukeBoy}: readiness lamp plus the five inserted component ghosts. */
    private void drawBoyOverlays(GuiGraphics graphics) {
        if (this.menu.ready()) graphics.blit(this.texture, this.leftPos + 142, this.topPos + 90, 176, 0, 16, 16);
        if (this.menu.hasItem(0, NukeBombRegistration.BOY_SHIELDING.get()))
            graphics.blit(this.texture, this.leftPos + 27, this.topPos + 87, 176, 16, 21, 22);
        if (this.menu.hasItem(1, NukeBombRegistration.BOY_TARGET.get()))
            graphics.blit(this.texture, this.leftPos + 27, this.topPos + 89, 176, 38, 21, 18);
        if (this.menu.hasItem(2, NukeBombRegistration.BOY_BULLET.get()))
            graphics.blit(this.texture, this.leftPos + 74, this.topPos + 94, 176, 57, 19, 8);
        if (this.menu.hasItem(3, NukeBombRegistration.BOY_PROPELLANT.get()))
            graphics.blit(this.texture, this.leftPos + 92, this.topPos + 95, 176, 66, 12, 6);
        if (this.menu.hasItem(4, NukeBombRegistration.BOY_IGNITER.get()))
            graphics.blit(this.texture, this.leftPos + 107, this.topPos + 91, 176, 75, 16, 14);
    }

    /** {@code GUINukeMike}: the two-stage lamp, the casing ghosts and the four lens positions. */
    private void drawMikeOverlays(GuiGraphics graphics) {
        if (this.menu.ready() && !this.menu.filled())
            graphics.blit(this.texture, this.leftPos + 5, this.topPos + 35, 177, 1, 16, 16);
        if (this.menu.ready() && this.menu.filled())
            graphics.blit(this.texture, this.leftPos + 5, this.topPos + 35, 177, 19, 16, 16);
        if (this.menu.hasItem(5, NukeBombRegistration.MIKE_CORE.get()))
            graphics.blit(this.texture, this.leftPos + 75, this.topPos + 25, 176, 49, 80, 36);
        if (this.menu.hasItem(6, NukeBombRegistration.MIKE_DEUT.get()))
            graphics.blit(this.texture, this.leftPos + 79, this.topPos + 30, 180, 88, 58, 26);
        if (this.menu.hasItem(7, NukeBombRegistration.MIKE_COOLING_UNIT.get()))
            graphics.blit(this.texture, this.leftPos + 140, this.topPos + 30, 240, 88, 12, 26);
        for (int i = 0; i < 4; i++) {
            if (!this.menu.hasItem(i, NukeBombRegistration.EXPLOSIVE_LENSES.get())) continue;
            switch (i) {
                case 0 -> graphics.blit(this.texture, this.leftPos + 24, this.topPos + 20, 209, 1, 23, 23);
                case 1 -> graphics.blit(this.texture, this.leftPos + 24, this.topPos + 43, 209, 24, 23, 23);
                case 2 -> graphics.blit(this.texture, this.leftPos + 47, this.topPos + 20, 232, 1, 23, 23);
                default -> graphics.blit(this.texture, this.leftPos + 47, this.topPos + 43, 232, 24, 23, 23);
            }
        }
    }

    /** {@code drawCustomInfoStat} of the original: the requirement list at the info panel anchor. */
    private void drawDesc(GuiGraphics graphics) {
        String[] lines = Component.translatable(this.kind.descKey()).getString().split("\\$");
        int width = 0;
        for (String line : lines) width = Math.max(width, this.font.width(line));
        int x = this.leftPos - 8;
        int y = this.topPos + 32;
        graphics.fill(x - 4, y - 4, x + width + 4, y + lines.length * 10 + 2, 0xF0100010);
        graphics.fill(x - 4, y - 4, x + width + 4, y - 3, 0x505000FF);
        graphics.fill(x - 4, y + lines.length * 10 + 1, x + width + 4, y + lines.length * 10 + 2, 0x505000FF);
        for (int i = 0; i < lines.length; i++) {
            graphics.drawString(this.font, lines[i], x, y + i * 10, 0xFFFFFF, true);
        }
    }
}
