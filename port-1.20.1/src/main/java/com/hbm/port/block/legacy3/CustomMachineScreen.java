package com.hbm.port.block.legacy3;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.legacy3.Legacy3CustomMachines.MachineConfiguration;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Port of {@code GUIMachineCustom}: 176 x 256, original texture regions and tank overlays. */
public class CustomMachineScreen extends AbstractContainerScreen<CustomMachineMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(HbmPort.MOD_ID, "textures/gui/processing/gui_custom.png");

    public CustomMachineScreen(CustomMachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 256;
    }

    private MachineConfiguration config() { return this.menu.config; }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        MachineConfiguration config = this.config();
        if (config == null) return;
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        if (config.fluxMode) {
            graphics.blit(TEXTURE, this.leftPos + 78, this.topPos + 54, 192, 122, 51, 15);
        }
        if (config.maxHeat > 0) {
            graphics.blit(TEXTURE, this.leftPos + 61, this.topPos + 53, 236, 0, 18, 18);
            double frac = this.menu.maxHeat() == 0 ? 0D : (double) this.menu.heat() / (double) this.menu.maxHeat();
            this.drawHeatNeedle(graphics, this.leftPos + 70, this.topPos + 62, frac);
        }
        int p = this.menu.progress() * 90 / this.menu.maxProgress();
        if (p > 0) graphics.blit(TEXTURE, this.leftPos + 78, this.topPos + 119, 192, 0, Math.min(p, 44), 16);
        if (p > 44) {
            graphics.blit(TEXTURE, this.leftPos + 78 + 44, this.topPos + 119, 192, 16, p - 44, 16);
        }
        long maxPower = Math.max(config.maxPower, 1L);
        int e = (int) (this.menu.power() * 52L / maxPower);
        if (e > 0) graphics.blit(TEXTURE, this.leftPos + 150, this.topPos + 70 - e, 176, 52 - e, 16, e);

        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 3; j++) {
                int index = i * 3 + j;
                if (config.itemInCount <= index) {
                    graphics.blit(TEXTURE, this.leftPos + 7 + j * 18, this.topPos + 71 + i * 18, 192 + j * 18, 86 + i * 18, 18, 18);
                    graphics.blit(TEXTURE, this.leftPos + 7 + j * 18, this.topPos + 107 + i * 18, 192 + j * 18, 86 + i * 18, 18, 18);
                }
                if (config.itemOutCount <= index) {
                    graphics.blit(TEXTURE, this.leftPos + 77 + j * 18, this.topPos + 71 + i * 18, 192 + j * 18, 86 + i * 18, 18, 18);
                }
            }
        }
        for (int i = 0; i < 3; i++) {
            if (config.fluidInCount <= i) {
                graphics.blit(TEXTURE, this.leftPos + 7 + i * 18, this.topPos + 17, 192 + i * 18, 32, 18, 54);
            }
            if (config.fluidOutCount <= i) {
                graphics.blit(TEXTURE, this.leftPos + 77 + i * 18, this.topPos + 17, 192 + i * 18, 32, 18, 36);
            }
        }
        for (int i = 0; i < Math.min(config.fluidInCount, 3); i++) {
            this.drawTank(graphics, true, i, config.fluidInCap);
        }
        for (int i = 0; i < Math.min(config.fluidOutCount, 3); i++) {
            this.drawTank(graphics, false, i, config.fluidOutCap);
        }
    }

    private void drawTank(GuiGraphics graphics, boolean input, int i, int cap) {
        int fill = this.menu.tankFill(input, i);
        if (fill <= 0 || cap <= 0) return;
        HbmFluid fluid = HbmFluids.fromId(this.menu.tankType(input, i));
        if (fluid == null || fluid.isNone()) return;
        int height = (int) ((long) fill * 34L / cap);
        if (height <= 0) return;
        int x = this.leftPos + (input ? 8 : 78) + 18 * i;
        int bottom = this.topPos + 52;
        graphics.fill(x, bottom - height, x + 16, bottom, 0xFF000000 | (fluid.getColor() & 0xFFFFFF));
    }

    /** Stand-in for {@code GUIElements.drawSmoothGauge}: needle from the gauge centre. */
    private void drawHeatNeedle(GuiGraphics graphics, int cx, int cy, double progress) {
        double clamped = Math.max(0D, Math.min(1D, progress));
        double angle = Math.toRadians(-clamped * 270D - 45D);
        int x = cx + (int) Math.round(Math.cos(angle) * 6D);
        int y = cy + (int) Math.round(Math.sin(angle) * 6D);
        graphics.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0xFF7F0000);
        graphics.fill(Math.min(cx, x), Math.min(cy, y), Math.max(cx, x) + 1, Math.max(cy, y) + 1, 0xFF7F0000);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        MachineConfiguration config = this.config();
        if (config == null) return;
        String language = net.minecraft.client.Minecraft.getInstance().getLanguageManager().getSelected();
        String localized = null;
        for (java.util.Map.Entry<String, String> entry : config.localization.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(language)) { localized = entry.getValue(); break; }
        }
        Component name = Component.literal(localized != null ? localized : config.localizedName);
        graphics.drawString(this.font, name, 68 - this.font.width(name) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.imageHeight - 96 + 2, 4210752, false);
        if (config.fluxMode) {
            graphics.drawString(this.font, "Flux:" + this.menu.flux(), 83, 57, 0x08FF00, false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        MachineConfiguration config = this.config();
        if (config == null) return;
        if (this.inRect(mouseX, mouseY, 150, 18, 16, 52)) {
            graphics.renderTooltip(this.font, Component.literal("Energy: " + this.menu.power() + "/" + config.maxPower), mouseX, mouseY);
        } else if (config.maxHeat > 0 && this.inRect(mouseX, mouseY, 61, 53, 18, 18)) {
            graphics.renderTooltip(this.font, Component.literal("Heat: " + this.menu.heat() + " / " + config.maxHeat), mouseX, mouseY);
        } else {
            for (int i = 0; i < Math.min(config.fluidInCount, 3); i++) {
                if (this.inRect(mouseX, mouseY, 8 + 18 * i, 18, 16, 34)) {
                    this.fluidTooltip(graphics, true, i, config.fluidInCap, mouseX, mouseY);
                    break;
                }
            }
            for (int i = 0; i < Math.min(config.fluidOutCount, 3); i++) {
                if (this.inRect(mouseX, mouseY, 78 + 18 * i, 18, 16, 34)) {
                    this.fluidTooltip(graphics, false, i, config.fluidOutCap, mouseX, mouseY);
                    break;
                }
            }
        }
    }

    private void fluidTooltip(GuiGraphics graphics, boolean input, int i, int cap, int mouseX, int mouseY) {
        HbmFluid fluid = HbmFluids.fromId(this.menu.tankType(input, i));
        String label = fluid == null ? "NONE" : fluid.getName();
        graphics.renderTooltip(this.font, Component.literal(label + ": " + this.menu.tankFill(input, i) + "/" + cap + "mB"), mouseX, mouseY);
    }

    private boolean inRect(double mouseX, double mouseY, int x, int y, int w, int h) {
        double lx = mouseX - this.leftPos;
        double ly = mouseY - this.topPos;
        return lx >= x && lx < x + w && ly >= y && ly < y + h;
    }
}
