package com.hbm.port.block.bomb.multi;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIBombMulti}: the original 176 x 166
 * {@code textures/gui/weapon/bombGeneric.png} background (ported as lowercase
 * {@code bomb_generic.png}), the centred title at {@code y = 6}, the inventory label at
 * {@code (8, 72)} ({@code ySize - 96 + 2}) and the 18 x 18 payload indicator at
 * {@code (guiLeft + 124, guiTop + 34)}.
 *
 * <p>Indicator rule ({@code drawGuiContainerBackgroundLayer}): when
 * {@code return2type() == return5type()}, sprite row {@code type - 1} from {@code u = 176} is drawn
 * for types 1..6 (type 0 draws nothing); when the two types differ, row 7 is drawn. The row
 * arithmetic lives in {@link BombMultiLogic#indicatorRow(int, int)} so it is testable without a
 * client. The original GUI has no buttons and no text fields.</p>
 */
public class BombMultiScreen extends AbstractContainerScreen<BombMultiMenu> {
    public static final ResourceLocation TEXTURE = new ResourceLocation(HbmPort.MOD_ID,
            "textures/gui/weapon/bomb_generic.png");
    /** {@code drawTexturedModalRect(guiLeft + 124, guiTop + 34, 176, row * 18, 18, 18)}. */
    public static final int INDICATOR_X = 124;
    public static final int INDICATOR_Y = 34;
    public static final int INDICATOR_U = 176;
    public static final int INDICATOR_SIZE = 18;
    /** {@code this.fontRendererObj.drawString(name, ..., 6, 4210752)}. */
    public static final int TITLE_Y = 6;
    /** {@code this.ySize - 96 + 2} = 72. */
    public static final int INVENTORY_LABEL_Y = 72;
    public static final int LABEL_COLOR = 4210752;

    public BombMultiScreen(BombMultiMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int type2 = this.menu.payloadType(BombMultiLogic.PAYLOAD_SLOT_A);
        int type5 = this.menu.payloadType(BombMultiLogic.PAYLOAD_SLOT_B);
        int row = BombMultiLogic.indicatorRow(type2, type5);
        if (row >= 0) {
            graphics.blit(TEXTURE, this.leftPos + INDICATOR_X, this.topPos + INDICATOR_Y,
                    INDICATOR_U, row * INDICATOR_SIZE, INDICATOR_SIZE, INDICATOR_SIZE);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title,
                this.imageWidth / 2 - this.font.width(this.title) / 2, TITLE_Y, LABEL_COLOR, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, INVENTORY_LABEL_Y, LABEL_COLOR, false);
    }
}
