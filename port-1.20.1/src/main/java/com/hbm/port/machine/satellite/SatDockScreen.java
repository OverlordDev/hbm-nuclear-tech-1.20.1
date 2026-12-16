package com.hbm.port.machine.satellite;

import com.hbm.port.client.gui.GuiInfoPanels;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUISatDock}: 176 x 186
 * {@code textures/gui/storage/gui_sat_dock.png}, the title centred at x 115 and the original
 * info icon (type 2) at (guiLeft - 7, guiTop + 36) with {@code desc.gui.satdock.desc}.
 *
 * <p>The 1.7.10 terminal input was the SatLink RoR {@code tx}/{@code txrx} function, which has no
 * GUI; the port adds its packet form at the bottom of the dock panel: a command field and a send
 * button that emit {@link SatelliteTerminalMessage} for the dock at this menu's position. The
 * server resolves the dock and its linked satellite itself.</p>
 */
public class SatDockScreen extends AbstractContainerScreen<SatDockMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/storage/gui_sat_dock.png");
    private EditBox commandField;

    public SatDockScreen(SatDockMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void init() {
        super.init();
        this.commandField = new EditBox(this.font, this.leftPos + 8, this.topPos + 76, 120, 12,
                Component.translatable("gui.hbm.clientgui1.sat_terminal.label"));
        this.commandField.setMaxLength(SatelliteTerminalMessage.MAX_COMMAND_LENGTH);
        this.commandField.setResponder(value -> { });
        this.addRenderableWidget(this.commandField);
        this.addRenderableWidget(Button.builder(Component.translatable("gui.hbm.clientgui1.sat_terminal.send"),
                button -> this.sendCommand()).bounds(this.leftPos + 132, this.topPos + 75, 36, 14).build());
    }

    private void sendCommand() {
        if (this.commandField == null || this.menu.dockPos() == null) return;
        SatelliteNetwork.sendToServer(new SatelliteTerminalMessage(this.menu.dockPos(), this.commandField.getValue()));
    }

    @Override public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.commandField != null && this.commandField.isFocused() && keyCode != 256) {
            if (keyCode == 257 || keyCode == 335) {
                this.sendCommand();
                return true;
            }
            return this.commandField.keyPressed(keyCode, scanCode, modifiers) || this.commandField.canConsumeInput();
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 115 - this.font.width(this.title) / 2, 6, 0x404040, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 0x404040, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        GuiInfoPanels.draw(graphics, this.leftPos - 7, this.topPos + 36, 2);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (this.isHovering(-7, 36, 16, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(Component.translatable("desc.gui.satdock.desc")), mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
