package com.hbm.port.missile.assembly;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineMissileAssembly}: 176 x 222, the five state
 * markers at their original texture coordinates and the 18 x 18 build button at 115,35.
 *
 * <p>The original rotated 3D missile preview needed the multipart renderer, which is not ported;
 * the port shows the assembled missile item icon in the same centre instead. All other GUI
 * elements and the button behaviour are preserved.</p>
 */
public class MissileAssemblyScreen extends AbstractContainerScreen<MissileAssemblyMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/gui_missile_assembly.png");

    public MissileAssemblyScreen(MissileAssemblyMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, this.imageWidth / 2 - font.width(title) / 2, 6, 4210752, false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        if (menu.fuselageState() == 1) graphics.blit(TEXTURE, leftPos + 49, topPos + 23, 194, 0, 6, 8);
        if (menu.warheadState() == 1) graphics.blit(TEXTURE, leftPos + 31, topPos + 23, 194, 0, 6, 8);
        if (menu.chipState() == 1) graphics.blit(TEXTURE, leftPos + 13, topPos + 23, 194, 0, 6, 8);
        if (menu.stabilityState() == 1) graphics.blit(TEXTURE, leftPos + 67, topPos + 23, 194, 0, 6, 8);
        if (menu.stabilityState() == 0) graphics.blit(TEXTURE, leftPos + 67, topPos + 23, 200, 0, 6, 8);
        if (menu.thrusterState() == 1) graphics.blit(TEXTURE, leftPos + 85, topPos + 23, 194, 0, 6, 8);
        if (menu.canBuild()) graphics.blit(TEXTURE, leftPos + 115, topPos + 35, 176, 0, 18, 18);

        ItemStack preview = menu.getSlot(MissileAssemblyEntity.SLOT_OUTPUT).getItem();
        if (preview.isEmpty() && menu.canBuild()) {
            preview = ItemCustomMissile.buildMissile(menu.getSlot(MissileAssemblyEntity.SLOT_CHIP).getItem(),
                    menu.getSlot(MissileAssemblyEntity.SLOT_WARHEAD).getItem(),
                    menu.getSlot(MissileAssemblyEntity.SLOT_FUSELAGE).getItem(),
                    menu.getSlot(MissileAssemblyEntity.SLOT_FINS).getItem(),
                    menu.getSlot(MissileAssemblyEntity.SLOT_THRUSTER).getItem());
        }
        if (!preview.isEmpty()) graphics.renderItem(preview, leftPos + 80, topPos + 90);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isHovering(115, 35, 18, 18, mouseX, mouseY)) {
            if (minecraft != null && minecraft.getConnection() != null) {
                minecraft.getConnection().send(new ServerboundContainerButtonClickPacket(menu.containerId, 0));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
