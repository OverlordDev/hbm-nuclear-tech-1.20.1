package com.hbm.port.machine.oreproc;

import com.hbm.port.client.gui.MoltenColumnRenderer;
import com.hbm.port.client.gui.MoltenColumnSpec;
import com.hbm.port.machine.foundry.MatsFormat;
import com.hbm.port.machine.foundry.MoltenStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code com.hbm.inventory.gui.GUIMachineArcFurnaceLarge}: 176 x 256
 * {@code textures/gui/processing/gui_arc_furnace.png}, the 7 x 70 energy bar at (8, 36), the
 * 7 x 70 progress bar at (17, 36), the 16 x 70 molten column at (152, 36) and the liquid-mode
 * button at (151, 17) 18 x 18.
 */
public class ArcFurnaceScreen extends AbstractContainerScreen<ArcFurnaceMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_arc_furnace.png");
    private static final int POWER_X = 8;
    private static final int PROGRESS_X = 17;
    private static final int BAR_Y = 36;
    private static final int BAR_HEIGHT = 70;
    private static final int LIQUID_X = 152;
    private static final int BUTTON_X = 151;
    private static final int BUTTON_Y = 17;

    public ArcFurnaceScreen(ArcFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 256;
        this.inventoryLabelY = this.imageHeight - 96 + 2;
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 0xFFFFFF, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        if (this.menu.liquidMode()) graphics.blit(TEXTURE, this.leftPos + BUTTON_X, this.topPos + BUTTON_Y, 190, 18, 18, 18);
        if (this.menu.isProgressing()) graphics.blit(TEXTURE, this.leftPos + 7, this.topPos + 17, 190, 0, 18, 18);

        int powerBar = (int) Math.min(BAR_HEIGHT, this.menu.power() * BAR_HEIGHT / this.menu.maxPower());
        if (powerBar > 0) {
            graphics.blit(TEXTURE, this.leftPos + POWER_X, this.topPos + BAR_Y + BAR_HEIGHT - powerBar,
                    176, BAR_HEIGHT - powerBar, 7, powerBar);
        }

        int progress = Math.min(BAR_HEIGHT, this.menu.progress() * BAR_HEIGHT / 1_000);
        if (progress > 0) {
            graphics.blit(TEXTURE, this.leftPos + PROGRESS_X, this.topPos + BAR_Y + BAR_HEIGHT - progress,
                    183, BAR_HEIGHT - progress, 7, progress);
        }

        drawLiquids(graphics);
    }

    /** Original {@code drawStack(arc.liquids, arc.maxLiquid, 152, 106)}: additive strips from gui_arc_furnace.png u=208. */
    private void drawLiquids(GuiGraphics graphics) {
        List<MoltenStack> liquids = this.menu.liquids();
        if (liquids.isEmpty()) return;
        List<MoltenColumnSpec.Stack> layers = new ArrayList<>(liquids.size());
        for (MoltenStack stack : liquids) {
            layers.add(new MoltenColumnSpec.Stack(stack.amount, false, stack.material.moltenColor()));
        }
        MoltenColumnRenderer.draw(graphics, TEXTURE, this.leftPos, this.topPos,
                MoltenColumnSpec.arc(layers, this.menu.maxLiquid()));
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if ((button == 0 || button == 1) && this.isHovering(BUTTON_X, BUTTON_Y, 18, 18, mouseX, mouseY)) {
            if (this.minecraft != null && this.minecraft.getConnection() != null) {
                this.minecraft.getConnection().send(new ServerboundContainerButtonClickPacket(this.menu.containerId, 0));
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.isHovering(POWER_X, BAR_Y, 16, BAR_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.power() + "/" + this.menu.maxPower() + " HE")), mouseX, mouseY);
        }
        if (this.isHovering(PROGRESS_X, BAR_Y, 16, BAR_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(this.menu.progress() + "/1000")), mouseX, mouseY);
        }
        if (this.isHovering(LIQUID_X, BAR_Y, 16, BAR_HEIGHT, mouseX, mouseY)) {
            List<Component> lines = new ArrayList<>();
            List<MoltenStack> liquids = this.menu.liquids();
            if (liquids.isEmpty()) lines.add(Component.literal(ChatFormatting.RED + "Empty"));
            boolean shift = Screen.hasShiftDown();
            for (MoltenStack stack : liquids) {
                lines.add(Component.literal(ChatFormatting.YELLOW
                        + Component.translatable(stack.material.unlocalizedName()).getString()
                        + ": " + MatsFormat.amount(stack.amount, shift)));
            }
            graphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
