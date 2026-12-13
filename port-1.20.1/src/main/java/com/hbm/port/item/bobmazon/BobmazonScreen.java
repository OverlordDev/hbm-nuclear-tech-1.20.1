package com.hbm.port.item.bobmazon;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Port of {@code com.hbm.inventory.gui.GUIScreenBobmazon}.
 *
 * <p>The 217 x 229 background, the three 18 x 18 offer buttons per page at x = 34 and
 * y = 35 + 54 * row, the previous/next buttons at (7, 107) and (192, 107), the 39 x 8 rating bar,
 * the 0.5-scaled name/comment text, the "Cap"/"Caps" price and the numeric page indicator all keep
 * their original coordinates and strings. The offer icon and the requirement icon are rendered in
 * the same two rows as the original. The only visual changes are that the NTM achievement icons
 * are replaced by the representative port items listed in {@link #requirementIcon} and that the
 * hover tooltip is drawn with the vanilla tooltip renderer.</p>
 */
public class BobmazonScreen extends AbstractContainerScreen<BobmazonMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/gui_bobmazon.png");
    private static final int TEXT_COLOR = 4210752;
    private static final int COMMENT_COLOR = 0x222222;

    private int page;

    public BobmazonScreen(BobmazonMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 217;
        this.imageHeight = 229;
        this.page = menu.page();
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        if (this.page > 0 && inside(mouseX, mouseY, this.leftPos + 7, this.topPos + 107)) {
            guiGraphics.renderTooltip(this.font, Component.literal("Previous"), mouseX, mouseY);
        }
        if (this.page < BobmazonOffers.pageCount(this.menu.kind())
                && inside(mouseX, mouseY, this.leftPos + 192, this.topPos + 107)) {
            guiGraphics.renderTooltip(this.font, Component.literal("Next"), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        List<BobmazonOffers.Offer> offers = this.menu.offers();
        int first = BobmazonOffers.firstOfferOnPage(this.page);

        for (int row = 0; row < BobmazonOffers.PAGE_SIZE; row++) {
            int index = first + row;
            if (index >= offers.size()) break;
            BobmazonOffers.Offer offer = offers.get(index);
            int x = this.leftPos + 34;
            int y = this.topPos + 35 + 54 * row;
            boolean hover = inside(mouseX, mouseY, x, y);
            guiGraphics.blit(TEXTURE, x, y, hover ? 235 : 217, 0, 18, 18);
            guiGraphics.renderItem(offer.stack(), x + 1, y + 1);

            int textRow = y + 18;
            String count = offer.count() > 1 ? " x" + offer.count() : "";
            guiGraphics.pose().pushPose();
            guiGraphics.pose().scale(0.5F, 0.5F, 0.5F);
            guiGraphics.drawString(this.font, Component.literal(offer.stack().getHoverName().getString() + count),
                    (x + 20) * 2, (textRow - 12) * 2, TEXT_COLOR, false);
            guiGraphics.pose().popPose();

            guiGraphics.blit(TEXTURE, x + 19, textRow - 4, 217, 62, 39, 8);
            int bar = offer.ratingBar();
            if (bar > 0) guiGraphics.blit(TEXTURE, x + 19, textRow - 4, 217, 54, bar, 8);

            String price = offer.cost() + (offer.cost() == 1 ? " Cap" : " Caps");
            guiGraphics.drawString(this.font, price, x + 62, textRow - 3, TEXT_COLOR, false);

            guiGraphics.pose().pushPose();
            guiGraphics.pose().scale(0.5F, 0.5F, 0.5F);
            if (!offer.author().isEmpty()) {
                guiGraphics.drawString(this.font, Component.literal("- " + offer.author()),
                        (x + 20) * 2, (textRow + 18) * 2, COMMENT_COLOR, false);
            }
            guiGraphics.drawString(this.font, Component.literal(offer.comment()),
                    (x + 20) * 2, (textRow + 8) * 2, COMMENT_COLOR, false);
            guiGraphics.pose().popPose();

            guiGraphics.renderItem(new ItemStack(requirementIcon(offer.requirement())), x + 1, textRow + 1);
        }

        if (this.page > 0) {
            boolean prevHover = inside(mouseX, mouseY, this.leftPos + 7, this.topPos + 107);
            guiGraphics.blit(TEXTURE, this.leftPos + 7, this.topPos + 107, prevHover ? 235 : 217, 18, 18, 18);
        }
        if (this.page < BobmazonOffers.pageCount(this.menu.kind())) {
            boolean nextHover = inside(mouseX, mouseY, this.leftPos + 192, this.topPos + 107);
            guiGraphics.blit(TEXTURE, this.leftPos + 192, this.topPos + 107, nextHover ? 235 : 217, 36, 18, 18);
        }

        String pageText = (this.page + 1) + "/" + (BobmazonOffers.pageCount(this.menu.kind()) + 1);
        guiGraphics.drawString(this.font, pageText,
                this.leftPos + this.imageWidth / 2 - this.font.width(pageText) / 2,
                this.topPos + 205, TEXT_COLOR, false);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) { }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            List<BobmazonOffers.Offer> offers = this.menu.offers();
            int first = BobmazonOffers.firstOfferOnPage(this.page);
            for (int row = 0; row < BobmazonOffers.PAGE_SIZE; row++) {
                int index = first + row;
                if (index >= offers.size()) break;
                int x = this.leftPos + 34;
                int y = this.topPos + 35 + 54 * row;
                if (inside(mouseX, mouseY, x, y)) {
                    click(index);
                    return true;
                }
            }
            if (this.page > 0 && inside(mouseX, mouseY, this.leftPos + 7, this.topPos + 107)) {
                this.page--;
                click(BobmazonMenu.PAGE_BUTTON_BASE + this.page);
                return true;
            }
            if (this.page < BobmazonOffers.pageCount(this.menu.kind())
                    && inside(mouseX, mouseY, this.leftPos + 192, this.topPos + 107)) {
                this.page++;
                click(BobmazonMenu.PAGE_BUTTON_BASE + this.page);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void click(int id) {
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1F));
        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y) {
        return mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18;
    }

    /**
     * The original used the achievement icons: Taking Inventory ({@code Items.book}), the blast
     * furnace, the assembly machine, the chemical plant, the desh ingot, the TcAlloy ingot and the
     * question-mark achievement item. The port has no achievement system, so this uses the same
     * blocks/items where they exist and the hidden catalog for the hidden tier.
     */
    private static Item requirementIcon(BobmazonOffers.Requirement requirement) {
        String id = switch (requirement) {
            case NONE -> "minecraft:book";
            case STEEL -> "hbm:machine_blast_furnace";
            case ASSEMBLY -> "hbm:machine_assembly_machine";
            case CHEMICS -> "hbm:machine_chemical_plant";
            case OIL -> "hbm:ingot_desh";
            case NUCLEAR -> "hbm:ingot_tcalloy";
            case HIDDEN -> "hbm:bobmazon_hidden";
        };
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(id));
        return item == Items.AIR ? Items.BOOK : item;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
