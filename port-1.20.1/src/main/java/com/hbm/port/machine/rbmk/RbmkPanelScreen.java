package com.hbm.port.machine.rbmk;

import com.hbm.port.machine.rbmk.RbmkGraphEntity.GraphUnit;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Compact replacement for the seven original panel GUIs. The original screens were pixel
 * textures bound to a synced tile entity; this port keeps the same controls and labels with
 * plain graphics: the console gets the original 15 x 15 grid, selection, screen buttons, level
 * field and AZ-5, and the six configurable panels get one row per unit plus the original fields.
 * Every edit is sent as the original {@code receiveControl} NBT shape.
 */
public class RbmkPanelScreen extends AbstractContainerScreen<RbmkPanelMenu> {
    private static final int BACKGROUND = 0xFF1E1E1E;
    private static final int BORDER = 0xFF8A8A8A;
    private static final int TEXT = 0xFFE0E0E0;
    private static final int DIM = 0xFF909090;

    private final RbmkPanelKind kind;
    private int selected;
    private boolean az5Armed;
    private boolean[] selection = new boolean[RbmkConsoleEntity.COLUMN_COUNT];

    private EditBox levelField;
    private EditBox labelField;
    private EditBox channelField;
    private EditBox num1Field;
    private EditBox num2Field;
    private EditBox colorField;
    private EditBox commandField;

    public RbmkPanelScreen(RbmkPanelMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.kind = menu.kind();
        this.imageWidth = this.kind == RbmkPanelKind.CONSOLE ? 244 : 224;
        this.imageHeight = this.kind == RbmkPanelKind.CONSOLE ? 172 : 180;
    }

    @Override
    protected void init() {
        super.init();
        if (this.kind == RbmkPanelKind.CONSOLE) {
            this.levelField = this.addField(this.leftPos + 9, this.topPos + 84, 35, 10, 3);
            this.levelField.setValue("0");
            return;
        }
        if (this.kind == RbmkPanelKind.CRANE) return;

        this.labelField = this.addField(this.leftPos + 60, this.topPos + 40, 150, 12, 32);
        this.channelField = this.addField(this.leftPos + 60, this.topPos + 56, 150, 12, 32);
        int[] numbers = this.numberFieldCount();
        if (numbers[0] > 0) this.num1Field = this.addField(this.leftPos + 60, this.topPos + 72, 60, 12, 20);
        if (numbers[1] > 0) this.num2Field = this.addField(this.leftPos + 128, this.topPos + 72, 60, 12, 20);
        if (this.usesColor()) this.colorField = this.addField(this.leftPos + 60, this.topPos + 88, 60, 12, 10);
        if (this.usesCommand()) this.commandField = this.addField(this.leftPos + 60, this.topPos + 104, 150, 12, 100);
        this.syncFields();
    }

    private EditBox addField(int x, int y, int width, int height, int maxLength) {
        EditBox box = new EditBox(this.font, x, y, width, height, Component.empty());
        box.setMaxLength(maxLength);
        box.setTextColor(0x00FF00);
        this.addRenderableWidget(box);
        return box;
    }

    private int[] numberFieldCount() {
        return switch (this.kind) {
            case GRAPH, GAUGE, INDICATOR, LEVER -> new int[] {1, 1};
            default -> new int[] {0, 0};
        };
    }

    private boolean usesColor() {
        return this.kind == RbmkPanelKind.GAUGE || this.kind == RbmkPanelKind.KEYPAD;
    }

    private boolean usesCommand() {
        return this.kind == RbmkPanelKind.KEYPAD || this.kind == RbmkPanelKind.TERMINAL;
    }

    private RbmkPanelEntity panel() {
        if (this.minecraft == null || this.minecraft.level == null) return null;
        BlockEntity be = this.minecraft.level.getBlockEntity(this.menu.pos());
        return be instanceof RbmkPanelEntity entity ? entity : null;
    }

    private void syncFields() {
        RbmkPanelEntity panel = this.panel();
        if (panel == null) return;
        if (panel instanceof RbmkGraphEntity graph) {
            GraphUnit unit = graph.graphs[this.selected];
            this.labelField.setValue(unit.label);
            this.channelField.setValue(unit.rtty);
            this.num1Field.setValue(unit.minBound ? Long.toString(unit.min) : "");
            this.num2Field.setValue(unit.maxBound ? Long.toString(unit.max) : "");
        } else if (panel instanceof RbmkGaugeEntity gauge) {
            RbmkGaugeEntity.GaugeUnit unit = gauge.gauges[this.selected];
            this.labelField.setValue(unit.label);
            this.channelField.setValue(unit.rtty);
            this.num1Field.setValue(Long.toString(unit.min));
            this.num2Field.setValue(Long.toString(unit.max));
            this.colorField.setValue(String.format("%06X", unit.color));
        } else if (panel instanceof RbmkIndicatorEntity indicator) {
            RbmkIndicatorEntity.IndicatorUnit unit = indicator.indicators[this.selected];
            this.labelField.setValue(unit.label);
            this.channelField.setValue(unit.rtty);
            this.num1Field.setValue(Long.toString(unit.min));
            this.num2Field.setValue(Long.toString(unit.max));
        } else if (panel instanceof RbmkNumitronEntity numitron) {
            RbmkNumitronEntity.DisplayUnit unit = numitron.displays[this.selected];
            this.labelField.setValue(unit.label);
            this.channelField.setValue(unit.rtty);
        } else if (panel instanceof RbmkLeverEntity lever) {
            RbmkLeverEntity.LeverUnit unit = lever.levers[this.selected];
            this.labelField.setValue(unit.label);
            this.channelField.setValue(unit.rtty);
            this.num1Field.setValue(unit.commandOn);
            this.num2Field.setValue(unit.commandOff);
        } else if (panel instanceof RbmkKeyPadEntity keypad) {
            RbmkKeyPadEntity.KeyUnit unit = keypad.keys[this.selected];
            this.labelField.setValue(unit.label);
            this.channelField.setValue(unit.rtty);
            this.colorField.setValue(String.format("%06X", unit.color));
            this.commandField.setValue(unit.command);
        } else if (panel instanceof RbmkTerminalEntity terminal) {
            this.commandField.setValue("");
        }
    }

    @Override
    public void containerTick() {
        super.containerTick();
        if (this.minecraft != null && this.minecraft.level != null && this.minecraft.level.getGameTime() % 10 == 0) {
            RbmkPanelNetwork.request(this.menu.pos());
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(this.leftPos, this.topPos, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, BACKGROUND);
        graphics.fill(this.leftPos, this.topPos, this.leftPos + this.imageWidth, this.topPos + 1, BORDER);
        graphics.fill(this.leftPos, this.topPos + this.imageHeight - 1, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, BORDER);
        graphics.fill(this.leftPos, this.topPos, this.leftPos + 1, this.topPos + this.imageHeight, BORDER);
        graphics.fill(this.leftPos + this.imageWidth - 1, this.topPos, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, BORDER);
        if (this.kind == RbmkPanelKind.CONSOLE) {
            this.renderConsole(graphics, mouseX, mouseY);
        } else {
            this.renderPanel(graphics, mouseX, mouseY);
        }
    }

    private void renderConsole(GuiGraphics graphics, int mouseX, int mouseY) {
        RbmkPanelEntity panelEntity = this.panel();
        RbmkConsoleEntity console = panelEntity instanceof RbmkConsoleEntity c ? c : null;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 2; col++) {
                int id = row * 2 + col;
                int x = this.leftPos + 6 + 40 * col;
                int y = this.topPos + 8 + 21 * row;
                graphics.fill(x, y, x + 18, y + 18, 0xFF303030);
                if (console != null) {
                    RbmkConsoleEntity.RBMKScreen screen = console.screens[id];
                    graphics.drawString(this.font, screen.type.name().substring(0, Math.min(3, screen.type.name().length())),
                            x + 2, y + 5, 0xFFFF55, false);
                    graphics.fill(x + 24, y, x + 42, y + 18, 0xFF404040);
                    graphics.drawString(this.font, "S" + (id + 1), x + 27, y + 5, TEXT, false);
                }
            }
        }

        graphics.drawString(this.font, "A", this.leftPos + 63, this.topPos + 71, 0x55FF55, false);
        graphics.drawString(this.font, "X", this.leftPos + 74, this.topPos + 71, 0xFF5555, false);
        int[] colors = {0xFF0000, 0xFFFF00, 0x00FF00, 0x0080FF, 0xA000FF};
        for (int i = 0; i < colors.length; i++) {
            graphics.fill(this.leftPos + 6 + i * 11, this.topPos + 70, this.leftPos + 16 + i * 11, this.topPos + 80, 0xFF000000 | colors[i]);
        }

        int gridX = this.leftPos + 86;
        int gridY = this.topPos + 11;
        if (console != null) {
            for (int index = 0; index < console.columns.length; index++) {
                int x = gridX + (index % 15) * 10;
                int y = gridY + (index / 15) * 10;
                graphics.fill(x, y, x + 9, y + 9, 0xFF202020);
                RbmkConsoleEntity.RbmkColumn column = console.columns[index];
                if (column == null) continue;
                graphics.fill(x, y, x + 9, y + 9, colorFor(column.type));
                double max = Math.max(1D, column.data.getDouble("maxHeat"));
                int height = (int) Math.min(9D, Math.max(0D, (column.data.getDouble("heat") - 20D) * 9D / max));
                if (height > 0) graphics.fill(x, y + 9 - height, x + 9, y + 9, 0x40000000);
                if (this.selection[index]) {
                    graphics.fill(x, y, x + 9, y + 1, 0xFFFFFFFF);
                    graphics.fill(x, y + 8, x + 9, y + 9, 0xFFFFFFFF);
                    graphics.fill(x, y, x + 1, y + 9, 0xFFFFFFFF);
                    graphics.fill(x + 8, y, x + 9, y + 9, 0xFFFFFFFF);
                }
            }

            RbmkConsoleEntity.RBMKScreen hovered = this.hoveredScreen(mouseX, mouseY);
            if (hovered != null) {
                String text = hovered.type == RbmkConsoleEntity.ScreenType.NONE ? "Off"
                        : translateDisplay(hovered.display);
                graphics.renderTooltip(this.font, Component.literal(text), mouseX, mouseY);
            }
            RbmkConsoleEntity.RbmkColumn hoveredColumn = this.hoveredColumn(console, mouseX, mouseY);
            if (hoveredColumn != null) {
                graphics.renderTooltip(this.font, List.of(
                        Component.literal(hoveredColumn.type.name()),
                        Component.literal(String.format("Heat: %.1f / %.1f", hoveredColumn.data.getDouble("heat"),
                                hoveredColumn.data.getDouble("maxHeat"))),
                        Component.literal("Level: " + String.format("%.1f%%", hoveredColumn.data.getDouble("level") * 100D))),
                        java.util.Optional.empty(), mouseX, mouseY);
            }
        }

        graphics.drawString(this.font, "AZ-5", this.leftPos + 34, this.topPos + 149, this.az5Armed ? 0xFFAA00 : 0xFF5555, false);
        if (console != null) {
            int highest = Integer.MIN_VALUE;
            int lowest = Integer.MAX_VALUE;
            for (int value : console.fluxBuffer) {
                highest = Math.max(highest, value);
                lowest = Math.min(lowest, value);
            }
            int range = Math.max(1, highest - lowest);
            for (int i = 0; i < console.fluxBuffer.length - 1; i++) {
                int x1 = this.leftPos + 7 + i * 74 / console.fluxBuffer.length;
                int x2 = this.leftPos + 7 + (i + 1) * 74 / console.fluxBuffer.length;
                int y1 = this.topPos + 127 - (console.fluxBuffer[i] - lowest) * 24 / range;
                int y2 = this.topPos + 127 - (console.fluxBuffer[i + 1] - lowest) * 24 / range;
                int steps = Math.max(1, Math.abs(x2 - x1));
                for (int step = 0; step <= steps; step++) {
                    int x = x1 + (x2 - x1) * step / steps;
                    int y = y1 + (y2 - y1) * step / steps;
                    graphics.fill(x, y, x + 1, y + 1, 0xFF00FF00);
                }
            }
        }
    }

    private void renderPanel(GuiGraphics graphics, int mouseX, int mouseY) {
        RbmkPanelEntity panel = this.panel();
        if (panel == null) return;
        if (panel instanceof RbmkCraneConsoleEntity crane) {
            this.renderCrane(graphics, crane);
            return;
        }
        int rows = this.unitCount(panel);
        for (int i = 0; i < rows; i++) {
            int y = this.topPos + 20 + i * 16;
            graphics.fill(this.leftPos + 6, y - 1, this.leftPos + 218, y + 14, i == this.selected ? 0xFF404040 : 0xFF282828);
            graphics.drawString(this.font, this.unitSummary(panel, i), this.leftPos + 9, y + 2, i == this.selected ? 0xFFFFFF : TEXT, false);
        }

        graphics.drawString(this.font, "Label", this.leftPos + 6, this.topPos + 42, DIM, false);
        graphics.drawString(this.font, "Channel", this.leftPos + 6, this.topPos + 58, DIM, false);
        int[] numbers = this.numberFieldCount();
        if (numbers[0] > 0) graphics.drawString(this.font, this.numberLabel(1), this.leftPos + 6, this.topPos + 74, DIM, false);
        if (numbers[1] > 0) graphics.drawString(this.font, this.numberLabel(2), this.leftPos + 100, this.topPos + 74, DIM, false);
        if (this.usesColor()) graphics.drawString(this.font, "Color", this.leftPos + 6, this.topPos + 90, DIM, false);
        if (this.usesCommand()) graphics.drawString(this.font, "Command", this.leftPos + 6, this.topPos + 106, DIM, false);

        graphics.fill(this.leftPos + 150, this.topPos + 6, this.leftPos + 214, this.topPos + 18, 0xFF303030);
        graphics.drawString(this.font, this.unitActive(panel) ? "Active: ON" : "Active: OFF", this.leftPos + 153, this.topPos + 8,
                this.unitActive(panel) ? 0x55FF55 : 0xFF5555, false);
        graphics.fill(this.leftPos + 150, this.topPos + 20, this.leftPos + 214, this.topPos + 32, 0xFF303030);
        graphics.drawString(this.font, this.unitPolling(panel) ? "Polling: ON" : "Polling: OFF", this.leftPos + 153, this.topPos + 22,
                this.unitPolling(panel) ? 0xFFFF55 : DIM, false);

        if (panel instanceof RbmkNumitronEntity numitron) {
            RbmkNumitronEntity.DisplayUnit unit = numitron.displays[this.selected];
            graphics.fill(this.leftPos + 60, this.topPos + 130, this.leftPos + 120, this.topPos + 144, unit.shortenNumber ? 0xFF307030 : 0xFF303030);
            graphics.drawString(this.font, "Shorten", this.leftPos + 63, this.topPos + 133, TEXT, false);
            graphics.fill(this.leftPos + 126, this.topPos + 130, this.leftPos + 186, this.topPos + 144, unit.leadingZeroes ? 0xFF307030 : 0xFF303030);
            graphics.drawString(this.font, "Zeroes", this.leftPos + 131, this.topPos + 133, TEXT, false);
        }
        if (panel instanceof RbmkTerminalEntity terminal) {
            for (int i = 0; i < 5; i++) {
                String line = terminal.history[i] == null ? "" : terminal.history[i];
                graphics.drawString(this.font, line, this.leftPos + 8, this.topPos + 122 + i * 10, 0x55FF55, false);
            }
            graphics.fill(this.leftPos + 150, this.topPos + 156, this.leftPos + 214, this.topPos + 172, 0xFF305030);
            graphics.drawString(this.font, "Send", this.leftPos + 174, this.topPos + 160, 0xFFFFFF, false);
        } else {
            graphics.fill(this.leftPos + 150, this.topPos + 156, this.leftPos + 214, this.topPos + 172, 0xFF305030);
            graphics.drawString(this.font, "Apply", this.leftPos + 172, this.topPos + 160, 0xFFFFFF, false);
        }
    }

    private void renderCrane(GuiGraphics graphics, RbmkCraneConsoleEntity crane) {
        graphics.drawString(this.font, "Centre: " + crane.centerX + ", " + crane.centerY + ", " + crane.centerZ,
                this.leftPos + 8, this.topPos + 20, TEXT, false);
        graphics.drawString(this.font, "Spans F/B/L/R: " + crane.spanF + "/" + crane.spanB + "/" + crane.spanL + "/" + crane.spanR,
                this.leftPos + 8, this.topPos + 32, DIM, false);
        graphics.drawString(this.font, "Position: " + String.format("%.2f", crane.posFront) + " / "
                + String.format("%.2f", crane.posLeft), this.leftPos + 8, this.topPos + 44, TEXT, false);
        graphics.drawString(this.font, "Progress: " + String.format("%.0f%%", crane.progress * 100D),
                this.leftPos + 8, this.topPos + 56, TEXT, false);
        graphics.drawString(this.font, "Loaded: " + (crane.hasItemLoaded() ? "yes" : "no")
                + (crane.hasItemLoaded() ? " (" + String.format("%.1f", crane.loadedHeat) + " / "
                + String.format("%.3f", crane.loadedEnrichment) + ")" : ""), this.leftPos + 8, this.topPos + 68, TEXT, false);

        String[] labels = {"Up", "Down", "Left", "Right", "Load", "Rotate"};
        for (int i = 0; i < labels.length; i++) {
            int x = this.leftPos + 10 + (i % 3) * 68;
            int y = this.topPos + 96 + (i / 3) * 22;
            graphics.fill(x, y, x + 60, y + 18, 0xFF303030);
            graphics.drawString(this.font, labels[i], x + 6, y + 5, TEXT, false);
        }
        graphics.drawString(this.font, crane.isCraneLoading() ? "Crane is moving" : "Crane ready",
                this.leftPos + 8, this.topPos + 150, crane.isCraneLoading() ? 0xFFFF55 : 0x55FF55, false);
    }

    private boolean craneClick(double mouseX, double mouseY) {
        String[] labels = {"Up", "Down", "Left", "Right", "Load", "Rotate"};
        for (int i = 0; i < labels.length; i++) {
            int x = this.leftPos + 10 + (i % 3) * 68;
            int y = this.topPos + 96 + (i / 3) * 22;
            if (this.inside(mouseX, mouseY, x, y, 60, 18)) {
                CompoundTag tag = new CompoundTag();
                tag.putInt("crane", i);
                RbmkPanelNetwork.configure(this.menu.pos(), tag);
                return true;
            }
        }
        return false;
    }

    private static String translateDisplay(String display) {
        if (display == null) return "";
        int split = display.indexOf('=');
        if (split < 0) return display;
        return Component.translatable(display.substring(0, split)).getString() + " " + display.substring(split + 1);
    }

    private static int colorFor(RbmkColumnType type) {
        return switch (type) {
            case BLANK -> 0xFF808080;
            case FUEL, FUEL_SIM -> 0xFF20B020;
            case CONTROL, CONTROL_AUTO -> 0xFF4060FF;
            case MODERATOR -> 0xFFC0C020;
            case ABSORBER -> 0xFF404040;
            case REFLECTOR -> 0xFF20C0C0;
            default -> 0xFFA020A0;
        };
    }

    private int unitCount(RbmkPanelEntity panel) {
        if (panel instanceof RbmkGraphEntity g) return g.graphs.length;
        if (panel instanceof RbmkGaugeEntity g) return g.gauges.length;
        if (panel instanceof RbmkIndicatorEntity i) return i.indicators.length;
        if (panel instanceof RbmkNumitronEntity n) return n.displays.length;
        if (panel instanceof RbmkLeverEntity l) return l.levers.length;
        if (panel instanceof RbmkKeyPadEntity k) return k.keys.length;
        return 0;
    }

    private boolean unitActive(RbmkPanelEntity panel) {
        if (panel instanceof RbmkGraphEntity g) return g.graphs[this.selected].active;
        if (panel instanceof RbmkGaugeEntity g) return g.gauges[this.selected].active;
        if (panel instanceof RbmkIndicatorEntity i) return i.indicators[this.selected].active;
        if (panel instanceof RbmkNumitronEntity n) return n.displays[this.selected].active;
        if (panel instanceof RbmkLeverEntity l) return l.levers[this.selected].active;
        if (panel instanceof RbmkKeyPadEntity k) return k.keys[this.selected].active;
        return false;
    }

    private boolean unitPolling(RbmkPanelEntity panel) {
        if (panel instanceof RbmkGraphEntity g) return g.graphs[this.selected].polling;
        if (panel instanceof RbmkGaugeEntity g) return g.gauges[this.selected].polling;
        if (panel instanceof RbmkIndicatorEntity i) return i.indicators[this.selected].polling;
        if (panel instanceof RbmkNumitronEntity n) return n.displays[this.selected].polling;
        if (panel instanceof RbmkLeverEntity l) return l.levers[this.selected].polling;
        if (panel instanceof RbmkKeyPadEntity k) return k.keys[this.selected].polling;
        return false;
    }

    private String unitSummary(RbmkPanelEntity panel, int index) {
        if (panel instanceof RbmkGraphEntity g) {
            GraphUnit unit = g.graphs[index];
            return unit.label + " [" + unit.rtty + "] " + unit.values[unit.values.length - 1];
        }
        if (panel instanceof RbmkGaugeEntity g) return g.gauges[index].label + " " + g.gauges[index].value;
        if (panel instanceof RbmkIndicatorEntity i) return i.indicators[index].label + (i.indicators[index].light ? " ON" : " off");
        if (panel instanceof RbmkNumitronEntity n) return n.displays[index].label + " " + n.displays[index].value;
        if (panel instanceof RbmkLeverEntity l) return l.levers[index].label + " " + String.format("%.0f%%", l.levers[index].flipProgress * 100F);
        if (panel instanceof RbmkKeyPadEntity k) return k.keys[index].label + (k.keys[index].isPressed ? " pressed" : "");
        return "";
    }

    private String numberLabel(int index) {
        return switch (this.kind) {
            case LEVER -> index == 1 ? "On" : "Off";
            case KEYPAD, GAUGE, GRAPH, INDICATOR -> index == 1 ? "Min" : "Max";
            default -> "";
        };
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 6, 4, TEXT, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        if (this.kind == RbmkPanelKind.CONSOLE) return this.consoleClick(mouseX, mouseY, button);
        return this.panelClick(mouseX, mouseY, button);
    }

    private boolean consoleClick(double mouseX, double mouseY, int button) {
        RbmkPanelEntity entity = this.panel();
        if (!(entity instanceof RbmkConsoleEntity console)) return false;

        int gridX = this.leftPos + 86;
        int gridY = this.topPos + 11;
        if (mouseX >= gridX && mouseX < gridX + 150 && mouseY >= gridY && mouseY < gridY + 150) {
            int index = ((int) (mouseX - gridX) / 10) + ((int) (mouseY - gridY) / 10) * 15;
            if (index >= 0 && index < this.selection.length && console.columns[index] != null) {
                this.selection[index] = !this.selection[index];
            }
            return true;
        }

        if (this.inside(mouseX, mouseY, this.leftPos + 61, this.topPos + 70, 10, 10)) {
            this.selection = new boolean[RbmkConsoleEntity.COLUMN_COUNT];
            for (int i = 0; i < console.columns.length; i++) {
                if (console.columns[i] != null && console.columns[i].type == RbmkColumnType.CONTROL) this.selection[i] = true;
            }
            return true;
        }
        if (this.inside(mouseX, mouseY, this.leftPos + 72, this.topPos + 70, 10, 10)) {
            this.selection = new boolean[RbmkConsoleEntity.COLUMN_COUNT];
            return true;
        }
        for (int i = 0; i < 5; i++) {
            if (!this.inside(mouseX, mouseY, this.leftPos + 6 + i * 11, this.topPos + 70, 10, 10)) continue;
            if (button == 0) {
                this.selection = new boolean[RbmkConsoleEntity.COLUMN_COUNT];
                for (int j = 0; j < console.columns.length; j++) {
                    if (console.columns[j] != null && console.columns[j].type == RbmkColumnType.CONTROL
                            && console.columns[j].data.getShort("color") == i) this.selection[j] = true;
                }
            } else {
                CompoundTag control = new CompoundTag();
                control.putByte("assignColor", (byte) i);
                control.putIntArray("cols", this.selectedIndices(console));
                RbmkPanelNetwork.configure(this.menu.pos(), control);
            }
            return true;
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 2; col++) {
                int id = row * 2 + col;
                int x = this.leftPos + 6 + 40 * col;
                int y = this.topPos + 8 + 21 * row;
                if (this.inside(mouseX, mouseY, x, y, 18, 18)) {
                    CompoundTag control = new CompoundTag();
                    control.putByte("toggle", (byte) id);
                    RbmkPanelNetwork.configure(this.menu.pos(), control);
                    return true;
                }
                if (this.inside(mouseX, mouseY, x + 24, y, 18, 18)) {
                    CompoundTag control = new CompoundTag();
                    control.putByte("id", (byte) id);
                    for (int index : this.selectedIndices(console)) control.putBoolean("s" + index, true);
                    RbmkPanelNetwork.configure(this.menu.pos(), control);
                    return true;
                }
            }
        }

        if (this.inside(mouseX, mouseY, this.leftPos + 48, this.topPos + 82, 12, 12)) {
            double level;
            try {
                level = Math.max(0D, Math.min(100D, Double.parseDouble(this.levelField.getValue()))) * 0.01D;
            } catch (NumberFormatException ignored) {
                return true;
            }
            CompoundTag control = new CompoundTag();
            control.putDouble("level", level);
            for (int index : this.selectedIndices(console)) control.putInt("sel_" + index, index);
            RbmkPanelNetwork.configure(this.menu.pos(), control);
            return true;
        }

        if (this.inside(mouseX, mouseY, this.leftPos + 30, this.topPos + 138, 28, 28)) {
            if (!this.az5Armed) {
                this.az5Armed = true;
            } else {
                CompoundTag control = new CompoundTag();
                control.putDouble("level", 0D);
                for (int i = 0; i < console.columns.length; i++) {
                    if (console.columns[i] != null && console.columns[i].type == RbmkColumnType.CONTROL) control.putInt("sel_" + i, i);
                }
                RbmkPanelNetwork.configure(this.menu.pos(), control);
                this.az5Armed = false;
            }
            return true;
        }
        return false;
    }

    private boolean panelClick(double mouseX, double mouseY, int button) {
        RbmkPanelEntity panel = this.panel();
        if (panel == null) return false;
        if (panel instanceof RbmkCraneConsoleEntity) return this.craneClick(mouseX, mouseY);
        int rows = this.unitCount(panel);
        for (int i = 0; i < rows; i++) {
            int y = this.topPos + 20 + i * 16;
            if (this.inside(mouseX, mouseY, this.leftPos + 6, y - 1, 212, 15)) {
                this.selected = i;
                this.syncFields();
                return true;
            }
        }

        if (this.inside(mouseX, mouseY, this.leftPos + 150, this.topPos + 6, 64, 12)) {
            this.toggleActive(panel);
            this.apply(panel);
            return true;
        }
        if (this.inside(mouseX, mouseY, this.leftPos + 150, this.topPos + 20, 64, 12)) {
            this.togglePolling(panel);
            this.apply(panel);
            return true;
        }
        if (panel instanceof RbmkNumitronEntity numitron) {
            if (this.inside(mouseX, mouseY, this.leftPos + 60, this.topPos + 130, 60, 14)) {
                numitron.displays[this.selected].shortenNumber = !numitron.displays[this.selected].shortenNumber;
                this.apply(panel);
                return true;
            }
            if (this.inside(mouseX, mouseY, this.leftPos + 126, this.topPos + 130, 60, 14)) {
                numitron.displays[this.selected].leadingZeroes = !numitron.displays[this.selected].leadingZeroes;
                this.apply(panel);
                return true;
            }
        }
        if (panel instanceof RbmkTerminalEntity) {
            if (this.inside(mouseX, mouseY, this.leftPos + 150, this.topPos + 156, 64, 16)) {
                this.apply(panel);
                return true;
            }
        }
        if (!(panel instanceof RbmkTerminalEntity) && this.inside(mouseX, mouseY, this.leftPos + 150, this.topPos + 156, 64, 16)) {
            this.apply(panel);
            return true;
        }
        return false;
    }

    private void toggleActive(RbmkPanelEntity panel) {
        if (panel instanceof RbmkGraphEntity g) g.graphs[this.selected].active = !g.graphs[this.selected].active;
        if (panel instanceof RbmkGaugeEntity g) g.gauges[this.selected].active = !g.gauges[this.selected].active;
        if (panel instanceof RbmkIndicatorEntity i) i.indicators[this.selected].active = !i.indicators[this.selected].active;
        if (panel instanceof RbmkNumitronEntity n) n.displays[this.selected].active = !n.displays[this.selected].active;
        if (panel instanceof RbmkLeverEntity l) l.levers[this.selected].active = !l.levers[this.selected].active;
        if (panel instanceof RbmkKeyPadEntity k) k.keys[this.selected].active = !k.keys[this.selected].active;
    }

    private void togglePolling(RbmkPanelEntity panel) {
        if (panel instanceof RbmkGraphEntity g) g.graphs[this.selected].polling = !g.graphs[this.selected].polling;
        if (panel instanceof RbmkGaugeEntity g) g.gauges[this.selected].polling = !g.gauges[this.selected].polling;
        if (panel instanceof RbmkIndicatorEntity i) i.indicators[this.selected].polling = !i.indicators[this.selected].polling;
        if (panel instanceof RbmkNumitronEntity n) n.displays[this.selected].polling = !n.displays[this.selected].polling;
        if (panel instanceof RbmkLeverEntity l) l.levers[this.selected].polling = !l.levers[this.selected].polling;
        if (panel instanceof RbmkKeyPadEntity k) k.keys[this.selected].polling = !k.keys[this.selected].polling;
    }

    private void apply(RbmkPanelEntity panel) {
        if (panel instanceof RbmkTerminalEntity terminal) {
            CompoundTag tag = new CompoundTag();
            tag.putString("cmd", this.commandField == null ? "" : this.commandField.getValue());
            RbmkPanelNetwork.configure(this.menu.pos(), tag);
            return;
        }

        if (this.labelField != null) this.setLabel(panel, this.labelField.getValue());
        if (this.channelField != null) this.setChannel(panel, this.channelField.getValue());
        this.applyNumbers(panel);

        CompoundTag tag = new CompoundTag();
        int active = 0;
        int polling = 0;
        for (int i = 0; i < this.unitCount(panel); i++) {
            if (this.activeAt(panel, i)) active |= 1 << i;
            if (this.pollingAt(panel, i)) polling |= 1 << i;
        }
        tag.putByte("active", (byte) active);
        tag.putByte("polling", (byte) polling);
        this.writeUnits(panel, tag);
        RbmkPanelNetwork.configure(this.menu.pos(), tag);
    }

    private void applyNumbers(RbmkPanelEntity panel) {
        long min = parseLong(this.num1Field, 0L);
        long max = parseLong(this.num2Field, 100L);
        if (panel instanceof RbmkGraphEntity graph) {
            GraphUnit unit = graph.graphs[this.selected];
            unit.minBound = this.num1Field != null && !this.num1Field.getValue().isEmpty();
            unit.maxBound = this.num2Field != null && !this.num2Field.getValue().isEmpty();
            unit.min = min;
            unit.max = max;
        }
        if (panel instanceof RbmkGaugeEntity gauge) {
            RbmkGaugeEntity.GaugeUnit unit = gauge.gauges[this.selected];
            unit.min = min;
            unit.max = max;
            if (this.colorField != null) unit.color = (int) Math.max(0L, Math.min(0xFFFFFFL, parseLong(this.colorField, unit.color)));
        }
        if (panel instanceof RbmkIndicatorEntity indicator) {
            indicator.indicators[this.selected].min = min;
            indicator.indicators[this.selected].max = max;
        }
        if (panel instanceof RbmkLeverEntity lever) {
            lever.levers[this.selected].commandOn = this.num1Field == null ? "" : this.num1Field.getValue();
            lever.levers[this.selected].commandOff = this.num2Field == null ? "" : this.num2Field.getValue();
        }
        if (panel instanceof RbmkKeyPadEntity keypad) {
            RbmkKeyPadEntity.KeyUnit unit = keypad.keys[this.selected];
            if (this.colorField != null) unit.color = (int) Math.max(0L, Math.min(0xFFFFFFL, parseLong(this.colorField, unit.color)));
            if (this.commandField != null) unit.command = this.commandField.getValue();
        }
    }

    private void writeUnits(RbmkPanelEntity panel, CompoundTag tag) {
        if (panel instanceof RbmkGraphEntity graph) {
            for (int i = 0; i < graph.graphs.length; i++) {
                GraphUnit unit = graph.graphs[i];
                tag.putString("label" + i, unit.label);
                tag.putString("rtty" + i, unit.rtty);
                if (unit.minBound) tag.putLong("min" + i, unit.min);
                if (unit.maxBound) tag.putLong("max" + i, unit.max);
            }
        } else if (panel instanceof RbmkGaugeEntity gauge) {
            for (int i = 0; i < gauge.gauges.length; i++) {
                RbmkGaugeEntity.GaugeUnit unit = gauge.gauges[i];
                tag.putString("label" + i, unit.label);
                tag.putString("rtty" + i, unit.rtty);
                tag.putInt("color" + i, unit.color);
                tag.putInt("min" + i, (int) unit.min);
                tag.putInt("max" + i, (int) unit.max);
            }
        } else if (panel instanceof RbmkIndicatorEntity indicator) {
            for (int i = 0; i < indicator.indicators.length; i++) {
                RbmkIndicatorEntity.IndicatorUnit unit = indicator.indicators[i];
                tag.putString("label" + i, unit.label);
                tag.putString("rtty" + i, unit.rtty);
                tag.putInt("color" + i, unit.color);
                tag.putInt("min" + i, (int) unit.min);
                tag.putInt("max" + i, (int) unit.max);
            }
        } else if (panel instanceof RbmkNumitronEntity numitron) {
            int shorten = 0;
            int leading = 0;
            for (int i = 0; i < numitron.displays.length; i++) {
                RbmkNumitronEntity.DisplayUnit unit = numitron.displays[i];
                if (unit.shortenNumber) shorten |= 1 << i;
                if (unit.leadingZeroes) leading |= 1 << i;
                tag.putString("label" + i, unit.label);
                tag.putString("rtty" + i, unit.rtty);
            }
            tag.putByte("shorten_number", (byte) shorten);
            tag.putByte("leading_zeroes", (byte) leading);
        } else if (panel instanceof RbmkLeverEntity lever) {
            for (int i = 0; i < lever.levers.length; i++) {
                RbmkLeverEntity.LeverUnit unit = lever.levers[i];
                tag.putString("label" + i, unit.label);
                tag.putString("rtty" + i, unit.rtty);
                tag.putString("cmdOn" + i, unit.commandOn);
                tag.putString("cmdOff" + i, unit.commandOff);
            }
        } else if (panel instanceof RbmkKeyPadEntity keypad) {
            for (int i = 0; i < keypad.keys.length; i++) {
                RbmkKeyPadEntity.KeyUnit unit = keypad.keys[i];
                tag.putString("label" + i, unit.label);
                tag.putString("rtty" + i, unit.rtty);
                tag.putString("cmd" + i, unit.command);
                tag.putInt("color" + i, unit.color);
            }
        }
    }

    private boolean activeAt(RbmkPanelEntity panel, int index) {
        if (panel instanceof RbmkGraphEntity g) return g.graphs[index].active;
        if (panel instanceof RbmkGaugeEntity g) return g.gauges[index].active;
        if (panel instanceof RbmkIndicatorEntity i) return i.indicators[index].active;
        if (panel instanceof RbmkNumitronEntity n) return n.displays[index].active;
        if (panel instanceof RbmkLeverEntity l) return l.levers[index].active;
        if (panel instanceof RbmkKeyPadEntity k) return k.keys[index].active;
        return false;
    }

    private boolean pollingAt(RbmkPanelEntity panel, int index) {
        if (panel instanceof RbmkGraphEntity g) return g.graphs[index].polling;
        if (panel instanceof RbmkGaugeEntity g) return g.gauges[index].polling;
        if (panel instanceof RbmkIndicatorEntity i) return i.indicators[index].polling;
        if (panel instanceof RbmkNumitronEntity n) return n.displays[index].polling;
        if (panel instanceof RbmkLeverEntity l) return l.levers[index].polling;
        if (panel instanceof RbmkKeyPadEntity k) return k.keys[index].polling;
        return false;
    }

    private void setLabel(RbmkPanelEntity panel, String value) {
        if (panel instanceof RbmkGraphEntity g) g.graphs[this.selected].label = value;
        if (panel instanceof RbmkGaugeEntity g) g.gauges[this.selected].label = value;
        if (panel instanceof RbmkIndicatorEntity i) i.indicators[this.selected].label = value;
        if (panel instanceof RbmkNumitronEntity n) n.displays[this.selected].label = value;
        if (panel instanceof RbmkLeverEntity l) l.levers[this.selected].label = value;
        if (panel instanceof RbmkKeyPadEntity k) k.keys[this.selected].label = value;
    }

    private void setChannel(RbmkPanelEntity panel, String value) {
        if (panel instanceof RbmkGraphEntity g) g.graphs[this.selected].rtty = value;
        if (panel instanceof RbmkGaugeEntity g) g.gauges[this.selected].rtty = value;
        if (panel instanceof RbmkIndicatorEntity i) i.indicators[this.selected].rtty = value;
        if (panel instanceof RbmkNumitronEntity n) n.displays[this.selected].rtty = value;
        if (panel instanceof RbmkLeverEntity l) l.levers[this.selected].rtty = value;
        if (panel instanceof RbmkKeyPadEntity k) k.keys[this.selected].rtty = value;
    }

    private int[] selectedIndices(RbmkConsoleEntity console) {
        int count = 0;
        for (int i = 0; i < this.selection.length; i++) if (this.selection[i] && console.columns[i] != null) count++;
        int[] result = new int[count];
        int cursor = 0;
        for (int i = 0; i < this.selection.length; i++) if (this.selection[i] && console.columns[i] != null) result[cursor++] = i;
        return result;
    }

    private RbmkConsoleEntity.RBMKScreen hoveredScreen(int mouseX, int mouseY) {
        if (!(this.panel() instanceof RbmkConsoleEntity console)) return null;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 2; col++) {
                int x = this.leftPos + 6 + 40 * col;
                int y = this.topPos + 8 + 21 * row;
                if (this.inside(mouseX, mouseY, x, y, 18, 18)) return console.screens[row * 2 + col];
            }
        }
        return null;
    }

    private RbmkConsoleEntity.RbmkColumn hoveredColumn(RbmkConsoleEntity console, int mouseX, int mouseY) {
        int gridX = this.leftPos + 86;
        int gridY = this.topPos + 11;
        if (!this.inside(mouseX, mouseY, gridX, gridY, 150, 150)) return null;
        int index = ((int) (mouseX - gridX) / 10) + ((int) (mouseY - gridY) / 10) * 15;
        return index >= 0 && index < console.columns.length ? console.columns[index] : null;
    }

    private boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private static long parseLong(EditBox box, long fallback) {
        if (box == null) return fallback;
        String text = box.getValue().trim();
        try {
            if (text.startsWith("0x") || text.startsWith("0X")) return Long.parseLong(text.substring(2), 16);
            return Long.parseLong(text);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) {
            RbmkPanelEntity panel = this.panel();
            if (panel != null && this.kind != RbmkPanelKind.CONSOLE) {
                this.apply(panel);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
