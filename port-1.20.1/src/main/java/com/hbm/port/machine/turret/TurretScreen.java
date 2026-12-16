package com.hbm.port.machine.turret;

import net.minecraft.client.gui.GuiGraphics;
import java.util.List;
import com.hbm.port.client.gui.FluidGuiRenderer;
import com.hbm.port.api.fluid.HbmFluids;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of {@code GUITurretBase} and its five per-turret subclasses: the shared 176 x 222 background,
 * the power bar at (152, 45) and the five buttons at the original positions. The whitelist field and
 * list of the original chip panel are omitted together with the chip item; the ammunition tooltip
 * strip is replaced by the plain slot tooltips.
 */
public class TurretScreen extends AbstractContainerScreen<TurretMenu> {
    private static final ResourceLocation[] TEXTURES = {
            texture("gui_turret_base"),
            texture("gui_turret_friendly"),
            texture("gui_turret_cannon"),
            texture("gui_turret_richard"),
            texture("gui_turret_howard"),
            texture("gui_turret_base"),
            texture("gui_turret_maxwell"),
            texture("gui_turret_arty"),
            texture("gui_turret_himars"),
            texture("gui_turret_tau"),
            texture("gui_turret_fritz"),
            texture("gui_turret_sentry")};

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("hbm", "textures/gui/weapon/" + name + ".png");
    }

    public TurretScreen(TurretMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
    }

    private ResourceLocation texture() {
        int index = this.menu.textureIndex();
        return TEXTURES[index < 0 || index >= TEXTURES.length ? 0 : index];
    }

    /** The two artillery turrets have the original mode lamp at (151, 16). */
    private boolean hasMode() {
        int index = this.menu.textureIndex();
        return index == 7 || index == 8;
    }

    /** The original {@code turret.arty.*} strings, keyed by the synced mode index. */
    private String modeKey() {
        int mode = this.menu.mode();
        if (this.menu.textureIndex() == 8) {
            return mode == 0 ? "gui.hbm.turret.mode.artillery_rocket" : "gui.hbm.turret.mode.manual_rocket";
        }
        return switch (mode) {
            case 1 -> "gui.hbm.turret.mode.cannon";
            case 2 -> "gui.hbm.turret.mode.manual";
            default -> "gui.hbm.turret.mode.artillery";
        };
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6,
                4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.imageHeight - 96 + 2, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        ResourceLocation texture = texture();
        graphics.blit(texture, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int power = this.menu.power() > 0
                ? (int) Math.min(53D, this.menu.power() * 53D / Math.max(this.menu.maxPower(), 1L))
                : 0;
        if (power > 0) graphics.blit(texture, this.leftPos + 152, this.topPos + 97 - power, 194,
                52 - power, 16, power);

        if (this.menu.textureIndex() == 10) FluidGuiRenderer.drawVerticalTank(graphics,
                HbmFluids.fromId(this.menu.tankTypeId()), this.menu.tankFill(), TurretFritzEntity.TANK_CAPACITY,
                this.leftPos + 134, this.topPos + 63, 7, 52);

        if (this.menu.isOn()) {
            graphics.blit(texture, this.leftPos + 115, this.topPos + 26, 176, 40, 18, 18);
        }
        if (this.menu.targetPlayers()) graphics.blit(texture, this.leftPos + 8, this.topPos + 30, 176, 0, 10, 10);
        if (this.menu.targetAnimals()) graphics.blit(texture, this.leftPos + 22, this.topPos + 30, 176, 10, 10, 10);
        if (this.menu.targetMobs()) graphics.blit(texture, this.leftPos + 36, this.topPos + 30, 176, 20, 10, 10);
        if (this.menu.targetMachines()) graphics.blit(texture, this.leftPos + 50, this.topPos + 30, 176, 30, 10, 10);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);

        if (isHovering(152, 45, 16, 52, mouseX, mouseY)) {
            graphics.renderTooltip(this.font, Component.literal(this.menu.power() + "/"
                    + this.menu.maxPower() + " HE"), mouseX, mouseY);
        }
        if (this.menu.textureIndex() == 10 && isHovering(134, 63, 7, 52, mouseX, mouseY)) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.literal(HbmFluids.fromId(this.menu.tankTypeId()).getName()),
                    Component.literal(this.menu.tankFill() + "/" + TurretFritzEntity.TANK_CAPACITY + " mB")), mouseX, mouseY);
        }
        if (isHovering(115, 26, 18, 18, mouseX, mouseY)) {
            graphics.renderTooltip(this.font, Component.translatable(this.menu.isOn()
                    ? "gui.hbm.turret.on" : "gui.hbm.turret.off"), mouseX, mouseY);
        }
        tooltip(graphics, 8, 30, "gui.hbm.turret.players", this.menu.targetPlayers(), mouseX, mouseY);
        tooltip(graphics, 22, 30, "gui.hbm.turret.animals", this.menu.targetAnimals(), mouseX, mouseY);
        tooltip(graphics, 36, 30, "gui.hbm.turret.mobs", this.menu.targetMobs(), mouseX, mouseY);
        tooltip(graphics, 50, 30, "gui.hbm.turret.machines", this.menu.targetMachines(), mouseX, mouseY);

        if (hasMode() && isHovering(151, 16, 18, 18, mouseX, mouseY)) {
            String[] lines = Component.translatable(modeKey()).getString().split("\\$");
            for (int i = 0; i < lines.length; i++) {
                graphics.drawString(this.font, lines[i], mouseX + 8, mouseY + 8 + i * 10, 0xFFFFFF, true);
            }
        }
    }

    private void tooltip(GuiGraphics graphics, int x, int y, String key, boolean on, int mouseX, int mouseY) {
        if (!isHovering(x, y, 10, 10, mouseX, mouseY)) return;
        Component state = Component.translatable(on ? "gui.hbm.turret.on" : "gui.hbm.turret.off");
        graphics.renderTooltip(this.font, Component.translatable(key, state), mouseX, mouseY);
    }

    /** Original {@code mouseClicked}: the five clickable regions send button ids 0..4. */
    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.minecraft != null && this.minecraft.gameMode != null) {
            int id = buttonId(mouseX, mouseY);
            if (id >= 0) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private int buttonId(double mouseX, double mouseY) {
        if (isHovering(115, 26, 18, 18, mouseX, mouseY)) return TurretMenu.BUTTON_POWER;
        if (isHovering(8, 30, 10, 10, mouseX, mouseY)) return TurretMenu.BUTTON_PLAYERS;
        if (isHovering(22, 30, 10, 10, mouseX, mouseY)) return TurretMenu.BUTTON_ANIMALS;
        if (isHovering(36, 30, 10, 10, mouseX, mouseY)) return TurretMenu.BUTTON_MOBS;
        if (isHovering(50, 30, 10, 10, mouseX, mouseY)) return TurretMenu.BUTTON_MACHINES;
        if (hasMode() && isHovering(151, 16, 18, 18, mouseX, mouseY)) return TurretMenu.BUTTON_MODE;
        return -1;
    }
}
