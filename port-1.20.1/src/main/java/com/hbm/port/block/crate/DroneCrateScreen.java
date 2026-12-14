package com.hbm.port.block.crate;

import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code GUIDroneCrate}: 176 x 185 original texture, type button at (151, 16) from texture
 * (194, 0/18), mode button at (151, 52) from (176, 0/18), and the 16 x 34 tank gauge above y = 51.
 * The tank is drawn as a colour fill because the port has no 1.7.10 fluid texture atlas.
 */
public final class DroneCrateScreen extends AbstractContainerScreen<DroneCrateMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/storage/gui_crate_drone.png");

    public DroneCrateScreen(DroneCrateMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 185;
        inventoryLabelY = 91;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, imageWidth / 2 - font.width(title) / 2, 6, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, 8, imageHeight - 94, 0x404040, false);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        graphics.blit(TEXTURE, leftPos + 151, topPos + 16, 194, menu.itemType() != 0 ? 0 : 18, 18, 18);
        graphics.blit(TEXTURE, leftPos + 151, topPos + 52, 176, menu.sendingMode() != 0 ? 18 : 0, 18, 18);
        int capacity = Math.max(1, menu.capacity());
        int height = Math.round(Math.max(0, Math.min(capacity, menu.fill())) * 34F / capacity);
        if (height > 0) graphics.fill(leftPos + 125, topPos + 51 - height, leftPos + 141, topPos + 51, 0xFF000000 | menu.color());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (isHovering(125, 17, 16, 34, mouseX, mouseY)) {
            graphics.renderComponentTooltip(font, List.of(
                    Component.literal(HbmFluids.fromId(menu.fluidId()).getName()),
                    Component.literal(menu.fill() + "/" + menu.capacity() + " mB")), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (clickButton(mouseX, mouseY, 151, 16, DroneCrateMenu.BUTTON_TYPE)) return true;
        if (clickButton(mouseX, mouseY, 151, 52, DroneCrateMenu.BUTTON_MODE)) return true;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean clickButton(double mouseX, double mouseY, int x, int y, int id) {
        if (mouseX < leftPos + x || mouseX >= leftPos + x + 18 || mouseY <= topPos + y || mouseY > topPos + y + 18) return false;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        return true;
    }
}
