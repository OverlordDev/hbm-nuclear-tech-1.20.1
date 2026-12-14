package com.hbm.port.machine.anvil;

import com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilOutput;
import com.hbm.port.machine.anvil.AnvilRecipes.OverlayType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.gui.GUIAnvil}. The search field is omitted: in the
 * original its click handler was commented out, so it could only be focused by keyboard
 * and never acted as an operable control. Everything else (recipe paging, tier filter,
 * overlay cycle, craft button, right-hand ingredient panel) follows the original.
 */
public class AnvilScreen extends AbstractContainerScreen<AnvilMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/processing/gui_anvil.png");

    private final int tier;
    private final List<AnvilConstructionRecipe> originList = new ArrayList<>();
    private final List<AnvilConstructionRecipe> recipes = new ArrayList<>();
    private int index;
    private int size;
    private int selection = -1;
    private OverlayType state = OverlayType.NONE;
    private int lastSize = 1;

    public AnvilScreen(AnvilMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.tier = menu.tier;
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.inventoryLabelY = this.imageHeight - 94;

        for (AnvilConstructionRecipe recipe : AnvilRecipes.selectableRecipes()) {
            if (recipe.isTierValid(this.tier)) this.originList.add(recipe);
        }
        this.regenerateRecipes();
    }

    private void regenerateRecipes() {
        this.recipes.clear();
        for (AnvilConstructionRecipe recipe : this.originList) {
            if (this.state == OverlayType.NONE || recipe.getOverlay() == this.state) this.recipes.add(recipe);
        }
        this.resetPaging();
    }

    private void resetPaging() {
        this.index = 0;
        this.selection = -1;
        this.size = Math.max(0, (int) Math.ceil((this.recipes.size() - 10) / 2D));
    }

    private void playClick() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private boolean inRect(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= this.leftPos + x && mouseX < this.leftPos + x + width
                && mouseY >= this.topPos + y && mouseY < this.topPos + y + height;
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        if (button != 0) return false;

        if (inRect(mouseX, mouseY, 7, 71, 9, 36)) {
            playClick();
            if (this.index > 0) this.index--;
            return true;
        }
        if (inRect(mouseX, mouseY, 106, 71, 9, 36)) {
            playClick();
            if (this.index < this.size) this.index++;
            return true;
        }
        if (inRect(mouseX, mouseY, 52, 53, 18, 18)) {
            if (this.selection == -1) return true;
            playClick();
            AnvilConstructionRecipe recipe = this.recipes.get(this.selection);
            AnvilNetwork.sendToServer(new AnvilCraftMessage(AnvilRecipes.indexOf(recipe), Screen.hasShiftDown() ? 1 : 0));
            return true;
        }
        if (inRect(mouseX, mouseY, 88, 53, 18, 18)) {
            playClick();
            OverlayType[] values = OverlayType.values();
            this.state = values[(this.state.ordinal() + 1) % values.length];
            this.regenerateRecipes();
            return true;
        }

        for (int i = this.index * 2; i < this.index * 2 + 10; i++) {
            if (i >= this.recipes.size()) break;
            int ind = i - this.index * 2;
            int ix = 16 + 18 * (ind / 2);
            int iy = 71 + 18 * (ind % 2);
            if (inRect(mouseX, mouseY, ix, iy, 18, 18)) {
                this.selection = this.selection != i ? i : -1;
                playClick();
                return true;
            }
        }

        return false;
    }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (this.isHovering(0, 0, this.imageWidth, this.imageHeight, mouseX, mouseY)) {
            if (delta > 0 && this.index > 0) this.index--;
            if (delta < 0 && this.index < this.size) this.index++;
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
        if (this.inRect(mouseX, mouseY, 88, 53, 18, 18)) {
            String name = this.state == OverlayType.NONE ? "All recipes"
                    : this.state == OverlayType.SMITHING ? "Smithing"
                    : this.state == OverlayType.CONSTRUCTION ? "Construction"
                    : "Recycling";
            graphics.renderTooltip(this.font, Component.literal(name), mouseX, mouseY);
        }
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        Component name = Component.translatable("container.hbm.anvil", this.tier);
        graphics.drawString(this.font, name, 61 - this.font.width(name) / 2, 8, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.imageHeight - 94, 4210752, false);

        if (this.selection >= 0 && this.selection < this.recipes.size()) {
            AnvilConstructionRecipe recipe = this.recipes.get(this.selection);
            List<String> list = this.recipeToList(recipe, this.minecraft == null ? null : this.minecraft.player.getInventory());
            int longest = 0;
            for (String line : list) longest = Math.max(longest, this.font.width(line));

            float scale = 0.5F;
            graphics.pose().pushPose();
            graphics.pose().scale(scale, scale, 1.0F);
            int offset = 0;
            for (String line : list) {
                graphics.drawString(this.font, line, 260, 50 + offset, 0xFFFFFF, false);
                offset += 9;
            }
            graphics.pose().popPose();
            this.lastSize = (int) (longest * scale);
        } else {
            this.lastSize = 0;
        }
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int slide = Mth.clamp(this.lastSize - 42, 0, 1000);
        int mul = 1;
        while (slide >= 51 * mul) {
            graphics.blit(TEXTURE, this.leftPos + 125 + 51 * mul, this.topPos + 17, 125, 17, 54, 108);
            mul++;
        }
        graphics.blit(TEXTURE, this.leftPos + 125 + slide, this.topPos + 17, 125, 17, 54, 108);

        if (inRect(mouseX, mouseY, 7, 71, 9, 36)) {
            graphics.blit(TEXTURE, this.leftPos + 7, this.topPos + 71, 176, 186, 9, 36);
        }
        if (inRect(mouseX, mouseY, 106, 71, 9, 36)) {
            graphics.blit(TEXTURE, this.leftPos + 106, this.topPos + 71, 185, 186, 9, 36);
        }
        if (inRect(mouseX, mouseY, 52, 53, 18, 18)) {
            graphics.blit(TEXTURE, this.leftPos + 52, this.topPos + 53, 176, 150, 18, 18);
        }

        if (this.state == OverlayType.SMITHING) {
            graphics.blit(TEXTURE, this.leftPos + 88, this.topPos + 53, 200, 0, 18, 18);
            if (inRect(mouseX, mouseY, 88, 53, 18, 18)) {
                graphics.blit(TEXTURE, this.leftPos + 88, this.topPos + 53, 200, 18, 18, 18);
            }
        } else if (this.state == OverlayType.CONSTRUCTION) {
            graphics.blit(TEXTURE, this.leftPos + 88, this.topPos + 53, 218, 0, 18, 18);
            if (inRect(mouseX, mouseY, 88, 53, 18, 18)) {
                graphics.blit(TEXTURE, this.leftPos + 88, this.topPos + 53, 218, 18, 18, 18);
            }
        } else if (this.state == OverlayType.RECYCLING) {
            graphics.blit(TEXTURE, this.leftPos + 88, this.topPos + 53, 236, 0, 18, 18);
            if (inRect(mouseX, mouseY, 88, 53, 18, 18)) {
                graphics.blit(TEXTURE, this.leftPos + 88, this.topPos + 53, 236, 18, 18, 18);
            }
        }

        for (int i = this.index * 2; i < this.index * 2 + 10; i++) {
            if (i >= this.recipes.size()) break;
            int ind = i - this.index * 2;
            AnvilConstructionRecipe recipe = this.recipes.get(i);

            graphics.renderItem(recipe.getDisplay(),
                    this.leftPos + 17 + 18 * (ind / 2), this.topPos + 72 + 18 * (ind % 2));
            // GUIAnvil drew the overlay/selection frames above the item (zLevel 300).
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 200.0F);
            graphics.blit(TEXTURE, this.leftPos + 16 + 18 * (ind / 2), this.topPos + 71 + 18 * (ind % 2),
                    18 + 18 * recipe.getOverlay().ordinal(), 222, 18, 18);
            if (this.selection == i) {
                graphics.blit(TEXTURE, this.leftPos + 16 + 18 * (ind / 2), this.topPos + 71 + 18 * (ind % 2),
                        0, 222, 18, 18);
            }
            graphics.pose().popPose();
        }
    }

    /** Port of GUIAnvil.recipeToList, including the red "missing ingredient" marker. */
    public List<String> recipeToList(AnvilConstructionRecipe recipe, Inventory inventory) {
        List<String> list = new ArrayList<>();
        list.add(ChatFormatting.YELLOW + "Inputs:");

        for (AnvilIngredient ingredient : recipe.input) {
            ItemStack display = ingredient.displayStack();
            boolean hasItem = false;
            int amount = 0;
            if (inventory != null) {
                for (int i = 0; i < inventory.items.size(); i++) {
                    ItemStack stackItem = inventory.items.get(i);
                    if (stackItem.isEmpty()) continue;
                    if (ingredient.matches(stackItem)) {
                        hasItem = true;
                        amount += stackItem.getCount();
                    }
                }
            }
            String line = ">" + ingredient.stacksize + "x " + display.getHoverName().getString();
            list.add(hasItem && amount >= ingredient.stacksize ? line : ChatFormatting.RED + line);
        }

        list.add("");
        list.add(ChatFormatting.YELLOW + "Outputs:");

        for (AnvilOutput output : recipe.output) {
            String percent = output.chance != 1F ? " (" + (output.chance * 100) + "%)" : "";
            list.add(">" + output.stack.getCount() + "x " + output.stack.getHoverName().getString() + percent);
        }

        return list;
    }
}
