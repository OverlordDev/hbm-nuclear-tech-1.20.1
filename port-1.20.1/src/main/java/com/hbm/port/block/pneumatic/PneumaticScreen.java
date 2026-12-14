package com.hbm.port.block.pneumatic;

import com.hbm.port.block.pneumatic.PneumaticRegistration.Kind;
import com.hbm.port.block.pneumatic.TerminalSync.Entry;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;

final class PneumaticScreen extends AbstractContainerScreen<PneumaticMenu> {
    private static final String[] SORT_LABELS = {"Amount", "Item ID", "Name", "Internal Name"};
    private static int sort;
    private static boolean focus, detailed;
    private final Kind kind;
    private EditBox search;
    private int scroll, maxScroll, revision = -1;
    private boolean dragging;
    private List<Entry> listing = List.of();

    PneumaticScreen(PneumaticMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        kind = menu.kind;
        imageWidth = kind == Kind.ACCESS ? 210 : kind.storage() ? 200 : 176;
        imageHeight = switch (kind) {
            case ACCESS -> 251;
            case CLUTTER -> 235;
            case MONO -> 181;
            default -> 185;
        };
    }
    @Override protected void init() {
        super.init();
        if (kind != Kind.ACCESS) return;
        String old = search == null ? "" : search.getValue();
        search = new EditBox(font, leftPos + 79, topPos + 129, 86, 12, Component.translatable("itemGroup.search"));
        search.setBordered(false);
        search.setMaxLength(50);
        search.setTextColor(0xffffff);
        search.setValue(old);
        search.setResponder(s -> { scroll = 0; revision = -1; });
        addRenderableWidget(search);
        if (focus) setInitialFocus(search);
    }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (search != null && search.isFocused() && key != 256 && (search.keyPressed(key, scan, mods) || search.canConsumeInput())) return true;
        return super.keyPressed(key, scan, mods);
    }
    private void refresh() {
        if (revision == menu.revision) return;
        revision = menu.revision;
        String query = search.getValue().toLowerCase(Locale.ROOT);
        Comparator<Entry> id = Comparator.comparingInt((Entry e) -> Item.getId(e.stack().getItem())).thenComparingInt(e -> e.stack().getDamageValue());
        Comparator<Entry> amount = Comparator.comparingLong(Entry::amount).reversed();
        Comparator<Entry> order = switch (sort) {
            case 1 -> id.thenComparing(amount);
            case 2 -> Comparator.comparing((Entry e) -> e.stack().getHoverName().getString(), String.CASE_INSENSITIVE_ORDER).thenComparing(id);
            case 3 -> Comparator.comparing((Entry e) -> e.stack().getDescriptionId(), String.CASE_INSENSITIVE_ORDER).thenComparing(id);
            default -> amount.thenComparing(id);
        };
        listing = menu.entries.values().stream().filter(e -> e.amount() > 0)
                .filter(e -> query.isEmpty() || e.stack().getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)
                        || detailed && e.stack().getTooltipLines(minecraft.player, TooltipFlag.Default.NORMAL).stream()
                        .anyMatch(line -> line.getString().toLowerCase(Locale.ROOT).contains(query))).sorted(order).toList();
        maxScroll = Math.max(1, (listing.size() + 7) / 8 - 6);
        scroll = Mth.clamp(scroll, 0, maxScroll);
    }
    private Entry entry(int i) {
        int index = scroll * 8 + i;
        return index < listing.size() ? listing.get(index) : null;
    }
    private boolean over(int x, int y, int w, int h, double mx, double my) {
        return mx >= leftPos + x && mx < leftPos + x + w && my >= topPos + y && my < topPos + y + h;
    }
    private int control(double mx, double my) {
        if (kind.storage() && over(174, 36, 20, 8, mx, my)) return 0;
        if (kind.tube()) {
            if (over(128, 30, 14, 26, mx, my)) return 1;
            if (menu.data.get(2) == 0) return -1;
            if (over(6, 36, 20, 8, mx, my)) return 0;
            if (over(7, 52, 18, 18, mx, my)) return 2;
            if (over(151, 52, 18, 18, mx, my)) return 3;
            if (over(151, 16, 18, 18, mx, my)) return 4;
        }
        if (kind == Kind.EXPORTER) {
            if (over(142, 16, 18, 18, mx, my)) return 5;
            if (over(142, 34, 18, 18, mx, my)) return 6;
        }
        return -1;
    }
    @Override public boolean mouseClicked(double x, double y, int button) {
        if (kind == Kind.ACCESS) {
            if (over(7, 7, 18, 108, x, y)) {
                int index = (int) (y - topPos - 7) / 18;
                if (index < 4) sort = index;
                else if (index == 4) focus = !focus;
                else detailed = !detailed;
                revision = -1;
                scroll = 0;
                return true;
            }
            if (over(187, 16, 14, 108, x, y)) {
                dragging = true;
                return mouseDragged(x, y, button, 0, 0);
            }
            for (int i = 0; i < 48; i++) {
                Slot slot = menu.getSlot(i);
                if (!over(slot.x - 1, slot.y - 1, 18, 18, x, y)) continue;
                Entry entry = entry(i);
                if (button < 2) TerminalSync.click(menu.containerId, entry == null ? -1 : entry.index(), hasShiftDown() && button == 0 ? 2 : button);
                return true;
            }
        }
        int id = control(x, y);
        if (id >= 0) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
            return true;
        }
        return super.mouseClicked(x, y, button);
    }
    @Override public boolean mouseScrolled(double x, double y, double delta) {
        if (kind != Kind.ACCESS) return super.mouseScrolled(x, y, delta);
        scroll = Mth.clamp(scroll - (int) Math.signum(delta), 0, maxScroll);
        return true;
    }
    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (!dragging) return super.mouseDragged(x, y, button, dx, dy);
        scroll = (int) Math.round(maxScroll * Mth.clamp((y - topPos - 24) / 92, 0, 1));
        return true;
    }
    @Override public boolean mouseReleased(double x, double y, int button) {
        dragging = false;
        return super.mouseReleased(x, y, button);
    }

    @Override protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        String file = kind.tube() ? (menu.data.get(2) == 0 ? "endpoint" : "pipe") : kind.name().toLowerCase(Locale.ROOT);
        ResourceLocation tex = ResourceLocation.fromNamespaceAndPath("hbm", "textures/gui/storage/gui_pneumatic_" + file + ".png");
        if (kind == Kind.ACCESS) {
            refresh();
            g.blit(tex, x + 34, y, 0, 0, 176, 251);
            g.blit(tex, x, y, 176, 15, 32, 122);
            g.blit(tex, x + 7, y + 7 + sort * 18, 208, 0, 18, 18);
            if (focus) g.blit(tex, x + 7, y + 79, 208, 18, 18, 18);
            if (detailed) g.blit(tex, x + 7, y + 97, 208, 18, 18, 18);
            g.blit(tex, x + 188, y + 17 + 91 * scroll / maxScroll, dragging ? 188 : 176, 0, 12, 15);
            return;
        }
        g.blit(tex, x, y, 0, 0, imageWidth, imageHeight);
        int pressure = menu.data.get(1);
        if (kind.storage() || kind.tube() && menu.data.get(2) != 0) {
            int offset = kind.storage() ? 174 : 6;
            g.blit(tex, x + offset + (pressure - 1) * 4, y + 36, kind.storage() ? 200 : 179, kind.storage() ? 0 : 18, 4, 8);
            double angle = Math.PI * (1 + menu.data.get(0) / 4000D);
            for (int i = 0; i <= 5; i++) {
                int px = x + offset + 10 + (int) Math.round(i * Math.cos(angle)), py = y + 25 + (int) Math.round(i * Math.sin(angle));
                g.fill(px, py, px + 1, py + 1, 0xffca6c43);
            }
        }
        if (kind.tube()) {
            g.blit(tex, x + 139, y + (menu.data.get(3) == 1 ? 33 : 47), 176, 0, 3, 6);
            if (menu.data.get(2) != 0) {
                if (menu.data.get(4) != 0) g.blit(tex, x + 7, y + 52, 179, 0, 18, 18);
                g.blit(tex, x + 151, y + 16, 197, menu.data.get(6) * 18, 18, 18);
                g.blit(tex, x + 151, y + 52, 215, menu.data.get(5) * 18, 18, 18);
            }
        } else if (kind == Kind.EXPORTER) {
            if (menu.data.get(7) == 0) g.blit(tex, x + 142, y + 16, 176, 0, 18, 18);
            if (menu.data.get(8) > 0) g.blit(tex, x + 142, y + 34, 194, (menu.data.get(8) - 1) * 18, 18, 18);
        } else if (kind == Kind.MONO) {
            for (int i = 0; i < 3; i++) g.blit(tex, x + 44, y + 17 + i * 18, 0, 181, menu.amount(i) * 124 / PneumaticEntity.CAPACITY, 16);
        }
    }
    @Override protected void renderLabels(GuiGraphics g, int mx, int my) {
        int offset = kind == Kind.ACCESS ? 34 : 0;
        g.drawString(font, title, offset + 88 - font.width(title) / 2, 5, 0x404040, false);
        g.drawString(font, playerInventoryTitle, offset + 8, imageHeight - 94, 0x404040, false);
        if (kind == Kind.MONO) for (int i = 0; i < 3; i++) if (menu.getSlot(i).hasItem()) {
            int n = menu.amount(i);
            g.drawString(font, String.format(Locale.US, "%,d (%.1f%%)", n, (n * 1000 / PneumaticEntity.CAPACITY) / 10D), 50, 22 + 18 * i, 0, false);
        }
        if (kind == Kind.ACCESS) for (int i = 0; i < 48; i++) {
            Entry entry = entry(i);
            if (entry == null) break;
            Slot slot = menu.getSlot(i);
            g.renderItem(entry.stack(), slot.x, slot.y);
            String text = Long.toString(entry.amount());
            g.pose().pushPose();
            g.pose().translate(slot.x + 16, slot.y + 16, 200);
            g.pose().scale(0.5F, 0.5F, 1);
            g.drawString(font, text, -font.width(text), -font.lineHeight, -1);
            g.pose().popPose();
        }
    }
    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        super.render(g, mx, my, partial);
        if (kind.tube() && hoveredSlot != null && hoveredSlot.index < 15 && hoveredSlot.hasItem() && menu.getCarried().isEmpty()) {
            int mode = menu.data.get(15 + hoveredSlot.index);
            List<String> tags = PneumaticEntity.tags(hoveredSlot.getItem());
            String match = switch (mode) {
                case -1 -> "Item and bedrock grade match";
                case 1 -> "Item matches";
                default -> mode >= 2 && mode - 2 < tags.size() ? tags.get(mode - 2) : "Item and meta match";
            };
            g.renderComponentTooltip(font, List.of(hoveredSlot.getItem().getHoverName(), Component.literal(match)), mx, my);
        } else renderTooltip(g, mx, my);
        int pressure = menu.data.get(1);
        String label = switch (control(mx, my)) {
            case 0 -> pressure + " PU / " + PneumaticEntity.RANGE[pressure] + " m";
            case 1 -> menu.data.get(3) == 1 ? "Whitelist" : "Blacklist";
            case 2 -> menu.data.get(4) == 1 ? "ON with Redstone" : "OFF with Redstone";
            case 3 -> List.of("First to last", "Last to first", "Random").get(menu.data.get(5));
            case 4 -> menu.data.get(6) == 0 ? "Round robin" : "Random";
            case 5 -> menu.data.get(7) == 0 ? "By request" : "Continuous";
            case 6 -> List.of("As much as possible", "Full stack", "Full request").get(menu.data.get(8));
            default -> null;
        };
        if ((kind.storage() || kind.tube() && menu.data.get(2) == 1) && over(kind.storage() ? 175 : 7, 16, 18, 18, mx, my)) label = menu.data.get(0) + "/4000 mB";
        if (kind == Kind.ACCESS && hoveredSlot != null && hoveredSlot.index < 48 && getMenu().getCarried().isEmpty()) {
            Entry entry = entry(hoveredSlot.index);
            if (entry != null) g.renderTooltip(font, entry.stack(), mx, my);
        }
        if (kind == Kind.ACCESS && over(7, 7, 18, 108, mx, my)) {
            int i = (my - topPos - 7) / 18;
            label = i < 4 ? "Sorting: " + SORT_LABELS[i] : i == 4 ? "Focus search by default" : "Include tooltips in search";
        }
        if (label != null) g.renderTooltip(font, Component.literal(label), mx, my);
    }
}
