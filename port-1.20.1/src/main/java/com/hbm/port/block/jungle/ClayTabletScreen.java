package com.hbm.port.block.jungle;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** Port of {@code com.hbm.inventory.gui.GUIScreenClayTablet}; client only, visually unverified. */
public final class ClayTabletScreen extends Screen {
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm", "textures/gui/guide_pedestal.png");
    private static final int X_SIZE = 142;
    private static final int Y_SIZE = 84;

    private final ItemStack stack;
    private int guiLeft;
    private int guiTop;

    public ClayTabletScreen(ItemStack stack) {
        super(Component.empty());
        this.stack = stack;
    }

    public static void open(ItemStack stack) {
        Minecraft.getInstance().setScreen(new ClayTabletScreen(stack));
    }

    @Override
    protected void init() {
        this.guiLeft = (this.width - X_SIZE) / 2;
        this.guiTop = (this.height - Y_SIZE) / 2;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        int tabletMeta = 0;
        float revealChance = TabletRecipes.revealChance(tabletMeta);
        int tabletOffset = tabletMeta == 1 ? 84 : 0;
        int iconOffset = tabletMeta == 1 ? 16 : 0;
        graphics.blit(TEXTURE, this.guiLeft, this.guiTop, 0, tabletOffset, X_SIZE, Y_SIZE, 256, 256);

        var recipeSet = TabletRecipes.setForMeta(tabletMeta);
        Long seed = ClayTabletItem.seedOf(this.stack);
        if (seed != null && !recipeSet.isEmpty()) {
            Random rand = new Random(seed);
            var recipe = TabletRecipes.pick(rand, tabletMeta);
            switch (recipe.extra()) {
                case FULL_MOON -> graphics.blit(TEXTURE, this.guiLeft + 120, this.guiTop + 62, 142 + iconOffset, 32, 16, 16, 256, 256);
                case NEW_MOON -> graphics.blit(TEXTURE, this.guiLeft + 120, this.guiTop + 62, 142 + iconOffset, 48, 16, 16, 256, 256);
                case SUN -> graphics.blit(TEXTURE, this.guiLeft + 120, this.guiTop + 62, 142 + iconOffset, 64, 16, 16, 256, 256);
                default -> { }
            }
            for (int l = 0; l < 3; l++) {
                for (int r = 0; r < 3; r++) {
                    int x = this.guiLeft + 7 + r * 27;
                    int y = this.guiTop + 7 + l * 27;
                    if (rand.nextFloat() > revealChance) {
                        graphics.blit(TEXTURE, x, y, 142 + iconOffset, 16, 16, 16, 256, 256);
                        continue;
                    }
                    var input = recipe.inputs()[r + l * 3];
                    if (input == null) {
                        graphics.blit(TEXTURE, x, y, 142 + iconOffset, 0, 16, 16, 256, 256);
                        continue;
                    }
                    ItemStack shown = stackOf(input.id(), input.count());
                    if (shown.isEmpty()) {
                        graphics.blit(TEXTURE, x, y, 142 + iconOffset, 0, 16, 16, 256, 256);
                    } else {
                        graphics.renderFakeItem(shown, x, y);
                    }
                }
            }
            ItemStack output = stackOf(recipe.outputId(), recipe.outputCount());
            if (!output.isEmpty()) {
                graphics.renderFakeItem(output, this.guiLeft + X_SIZE / 2 - 8, this.guiTop - 20);
                String label = output.getHoverName().getString();
                graphics.drawString(this.font, label, this.guiLeft + (X_SIZE - this.font.width(label)) / 2, this.guiTop - 30, 0xFFFFFF, false);
            }
        } else {
            for (int l = 0; l < 3; l++) {
                for (int r = 0; r < 3; r++) {
                    graphics.blit(TEXTURE, this.guiLeft + 7 + r * 27, this.guiTop + 7 + l * 27, 142 + iconOffset, 16, 16, 16, 256, 256);
                }
            }
        }
    }

    private static ItemStack stackOf(String id, int count) {
        ResourceLocation key = ResourceLocation.tryParse(id.contains(":") ? id : "hbm:" + id);
        Item item = key == null ? null : ForgeRegistries.ITEMS.getValue(key);
        return item == null ? ItemStack.EMPTY : new ItemStack(item, count);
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
