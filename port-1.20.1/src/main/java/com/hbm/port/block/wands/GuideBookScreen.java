package com.hbm.port.block.wands;

import com.hbm.port.block.wands.GuideBookItem.BookType;
import com.hbm.port.block.wands.GuideBookItem.GuideImage;
import com.hbm.port.block.wands.GuideBookItem.GuidePage;
import com.hbm.port.block.wands.GuideBookItem.GuideText;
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

/** Port of {@code com.hbm.inventory.gui.GUIScreenGuide}; client only. */
public class GuideBookScreen extends Screen {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/book/book.png");
    private static final ResourceLocation TEXTURE_COVER = new ResourceLocation("hbm", "textures/gui/book/book_cover.png");

    private final BookType type;
    private final int xSize = 272;
    private final int ySize = 182;
    private int guiLeft;
    private int guiTop;
    private int page;
    private final int maxPage;

    public GuideBookScreen(ItemStack stack) {
        super(Component.empty());
        this.type = BookType.getType(GuideBookItem.getType(stack));
        this.page = -1;
        this.maxPage = (int) Math.ceil(this.type.pages.size() / 2D) - 1;
    }

    public static void open(ItemStack stack) {
        Minecraft.getInstance().setScreen(new GuideBookScreen(stack));
    }

    @Override
    protected void init() {
        this.guiLeft = (this.width - this.xSize) / 2;
        this.guiTop = (this.height - this.ySize) / 2;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        g.setColor(1F, 1F, 1F, 1F);
        if (this.page < 0) {
            g.blit(TEXTURE_COVER, this.guiLeft, this.guiTop, 0, 0, this.xSize, this.ySize, 512, 512);
        } else {
            g.blit(TEXTURE, this.guiLeft, this.guiTop, 0, 0, this.xSize, this.ySize, 512, 512);
            boolean overLeft = mouseX >= guiLeft + 24 && mouseX < guiLeft + 42 && mouseY >= guiTop + 155 && mouseY < guiTop + 165;
            boolean overRight = mouseX >= guiLeft + 230 && mouseX < guiLeft + 248 && mouseY >= guiTop + 155 && mouseY < guiTop + 165;
            if (this.page > 0) {
                g.blit(TEXTURE, guiLeft + 24, guiTop + 155, overLeft ? 26 : 3, 207, 18, 10, 512, 512);
            }
            if (this.page < this.maxPage) {
                g.blit(TEXTURE, guiLeft + 230, guiTop + 155, overRight ? 26 : 3, 194, 18, 10, 512, 512);
            }
        }
        this.foreground(g);
    }

    private void foreground(GuiGraphics g) {
        if (this.page < 0) {
            float scale = this.type.titleScale;
            String[] coverLines = Component.translatable(this.type.title).getString().split("\n");
            for (int i = 0; i < coverLines.length; i++) {
                String cover = coverLines[i];
                var pose = g.pose();
                pose.pushPose();
                pose.scale(scale, scale, 1F);
                g.drawString(this.font, cover, (int) ((guiLeft + ((xSize / 2) - (this.font.width(cover) / 2 * scale))) / scale),
                        (int) ((guiTop + 50 + i * 10 * scale) / scale), 0xfece00, false);
                pose.popPose();
            }
            return;
        }
        int sideOffset = 130;
        for (int i = 0; i < 2; i++) {
            int defacto = this.page * 2 + i;
            if (defacto >= this.type.pages.size()) continue;
            GuidePage page = this.type.pages.get(defacto);
            for (GuideText textBox : page.texts) {
                float scale = textBox.scale;
                String text = Component.translatable(textBox.text).getString();
                int widthScaled = (int) (textBox.width * scale);
                List<String> lines = new ArrayList<>();
                String[] words = text.split(" ");
                lines.add(words[0]);
                int indent = this.font.width(words[0]);
                for (int w = 1; w < words.length; w++) {
                    indent += this.font.width(" " + words[w]);
                    if (indent <= widthScaled) {
                        int last = lines.size() - 1;
                        lines.set(last, lines.get(last) + " " + words[w]);
                    } else {
                        lines.add(words[w]);
                        indent = this.font.width(words[w]);
                    }
                }
                float titleScale = getOverrideScale(page.titleScale, page.title + ".scale");
                var pose = g.pose();
                pose.pushPose();
                pose.scale(1F / scale, 1F / scale, 1F);
                float topOffset;
                if (textBox.yOffset == -1) {
                    topOffset = page.title == null ? -10 : 6 / titleScale;
                } else {
                    topOffset = textBox.yOffset;
                }
                for (int l = 0; l < lines.size(); l++) {
                    g.drawString(this.font, lines.get(l), (int) ((guiLeft + 20 + i * sideOffset + textBox.xOffset) * scale),
                            (int) ((guiTop + 30 + topOffset) * scale + 12 * l), 4210752, false);
                }
                pose.popPose();
            }
            if (page.title != null) {
                float tScale = page.titleScale;
                String titleLoc = Component.translatable(page.title).getString();
                var pose = g.pose();
                pose.pushPose();
                pose.scale(1F / tScale, 1F / tScale, 1F);
                g.drawString(this.font, titleLoc, (int) ((guiLeft + 20 + i * sideOffset + ((100 / 2) - (this.font.width(titleLoc) / 2 / tScale))) * tScale),
                        (int) ((guiTop + 20) * tScale), page.titleColor, false);
                pose.popPose();
            }
            if (!page.images.isEmpty()) {
                for (GuideImage image : page.images) {
                    g.setColor(1F, 1F, 1F, 1F);
                    int ix = image.x;
                    if (ix == -1) ix = 100 / 2 - image.sizeX / 2;
                    g.blit(image.image, guiLeft + 20 + ix + sideOffset * i, guiTop + image.y, 0, 0,
                            image.sizeX, image.sizeY, image.sizeX, image.sizeY);
                }
            }
            String pageLabel = (defacto + 1) + "/" + this.type.pages.size();
            g.drawString(this.font, pageLabel, guiLeft + 44 + i * 185 - i * this.font.width(pageLabel), guiTop + 156, 4210752, false);
        }
    }

    private static float getOverrideScale(float def, String tag) {
        String scale = Component.translatable(tag).getString();
        try {
            return 1F / Float.parseFloat(scale);
        } catch (NumberFormatException ex) {
            return def;
        }
    }

    private static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.page < 0) {
            this.page = 0;
            click();
            return true;
        }
        boolean overLeft = mouseX >= guiLeft + 24 && mouseX < guiLeft + 42 && mouseY >= guiTop + 155 && mouseY < guiTop + 165;
        boolean overRight = mouseX >= guiLeft + 230 && mouseX < guiLeft + 248 && mouseY >= guiTop + 155 && mouseY < guiTop + 165;
        if (overLeft && this.page > 0) {
            this.page--;
            click();
        }
        if (overRight && this.page < this.maxPage) {
            this.page++;
            click();
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256 || Minecraft.getInstance().options.keyInventory.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
