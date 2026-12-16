package com.hbm.port.block.jungle;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

/** Port of {@code com.hbm.inventory.gui.GUIBookLore}; client only, visually unverified. */
public final class BookLoreScreen extends Screen {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/book/book_lore.png");
    private static final int SIZE_X = 272;
    private static final int SIZE_Y = 182;

    private final String key;
    private final ItemStack stack;
    private final int color;
    private final int maxPage;
    private int guiLeft;
    private int guiTop;
    private int page;

    public BookLoreScreen(ItemStack stack) {
        super(Component.empty());
        this.stack = stack;
        if (!stack.hasTag()) {
            this.key = "";
            this.color = 0x303030;
            this.maxPage = -1;
            return;
        }
        var tag = stack.getTag();
        this.key = tag.getString("k");
        int cover = tag.getInt("cov_col");
        this.color = cover > 0 ? cover : 0x303030;
        this.maxPage = BookLoreItem.maxPage(tag.getInt("p"));
    }

    public static void open(ItemStack stack) {
        Minecraft.getInstance().setScreen(new BookLoreScreen(stack));
    }

    @Override
    protected void init() {
        if (this.key == null || this.key.isEmpty()) {
            this.onClose();
            return;
        }
        this.guiLeft = (this.width - SIZE_X) / 2;
        this.guiTop = (this.height - SIZE_Y) / 2;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        float r = (float) (this.color >> 16 & 255) / 255F;
        float g = (float) (this.color >> 8 & 255) / 255F;
        float b = (float) (this.color & 255) / 255F;
        graphics.setColor(r, g, b, 1.0F);
        graphics.blit(TEXTURE, this.guiLeft, this.guiTop, 0, 0, SIZE_X, SIZE_Y, 512, 512);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.blit(TEXTURE, this.guiLeft + 7, this.guiTop + 7, 0, 182, 258, 165, 512, 512);

        boolean overY = mouseY >= this.guiTop + 155 && mouseY < this.guiTop + 165;
        if (this.page > 0) {
            boolean over = overY && mouseX >= this.guiLeft + 24 && mouseX <= this.guiLeft + 42;
            graphics.blit(TEXTURE, this.guiLeft + 24, this.guiTop + 155, over ? 295 : 272, 13, 18, 10, 512, 512);
        }
        if (this.page < this.maxPage) {
            boolean over = overY && mouseX >= this.guiLeft + 230 && mouseX <= this.guiLeft + 248;
            graphics.blit(TEXTURE, this.guiLeft + 230, this.guiTop + 155, over ? 295 : 272, 0, 18, 10, 512, 512);
        }
        this.foreground(graphics);
    }

    private void foreground(GuiGraphics graphics) {
        if (!this.stack.hasTag()) return;
        int pages = this.stack.getTag().getInt("p");
        for (int i = 0; i < 2; i++) {
            int defacto = this.page * 2 + i;
            if (defacto >= pages) continue;
            List<String> args = BookLoreItem.pageArgs(this.stack, defacto);
            String text = args.isEmpty()
                    ? Component.translatable(BookLoreItem.pageKey(this.key, "page." + defacto)).getString()
                    : Component.translatable(BookLoreItem.pageKey(this.key, "page." + defacto), args.toArray()).getString();
            List<String> lines = wrap(text, 100);
            for (int l = 0; l < lines.size(); l++) {
                graphics.drawString(this.font, lines.get(l), this.guiLeft + 20 + i * 130, this.guiTop + 20 + 9 * l, 0x0F0F0F, false);
            }
        }
    }

    /** The original word wrap: greedy at width 100, with {@code $} forcing a line break. */
    private List<String> wrap(String text, int width) {
        List<String> lines = new ArrayList<>();
        String[] words = text.split(" ");
        lines.add(words[0]);
        int indent = this.font.width(words[0]);
        for (int w = 1; w < words.length; w++) {
            if (words[w].equals("$")) {
                if (w + 1 < words.length && !words[w + 1].equals("$")) {
                    lines.add(words[++w]);
                    indent = this.font.width(words[w]);
                } else {
                    lines.add("");
                }
                continue;
            }
            indent += this.font.width(" " + words[w]);
            if (indent <= width) {
                int last = lines.size() - 1;
                lines.set(last, lines.get(last) + " " + words[w]);
            } else {
                lines.add(words[w]);
                indent = this.font.width(words[w]);
            }
        }
        return lines;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (mouseY < this.guiTop + 155 || mouseY >= this.guiTop + 165) return super.mouseClicked(mouseX, mouseY, button);
        if (this.page > 0 && mouseX >= this.guiLeft + 24 && mouseX <= this.guiLeft + 42) {
            this.page--;
            click();
        }
        if (this.page < this.maxPage && mouseX >= this.guiLeft + 230 && mouseX <= this.guiLeft + 248) {
            this.page++;
            click();
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256 || Minecraft.getInstance().options.keyInventory.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
