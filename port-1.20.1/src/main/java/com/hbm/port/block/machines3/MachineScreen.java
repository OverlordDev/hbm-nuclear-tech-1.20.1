package com.hbm.port.block.machines3;

import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.client.gui.FluidGuiRenderer;
import com.hbm.port.machine.chemfactory.GhostItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = "hbm", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private final ResourceLocation texture;
    private final MachineEntity machine;

    @SubscribeEvent public static void client(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(Machines3Registration.MENU.get(), MachineScreen::new));
    }
    MachineScreen(MachineMenu menu, Inventory player, Component title) {
        super(menu, player, title);
        machine = menu.machine;
        imageWidth = 176;
        imageHeight = machine.mill ? 220 : 214;
        inventoryLabelY = imageHeight - 94;
        texture = new ResourceLocation("hbm", "textures/gui/processing/gui_" + (machine.mill ? "rockmill" : "strand_caster") + ".png");
    }

    @Override protected void renderLabels(GuiGraphics g, int x, int y) {
        g.drawString(font, title, (machine.mill ? 70 : 88) - font.width(title) / 2, machine.mill ? 6 : 4, machine.mill ? 4210752 : 0xffffff, false);
        g.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 4210752, false);
    }

    @Override protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        g.blit(texture, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (machine.mill) {
            int p = (int) (71 * machine.power / machine.getMaxPower());
            g.blit(texture, leftPos + 152, topPos + 89 - p, 176, 71 - p, 16, p);
            g.blit(texture, leftPos + 62, topPos + 90, 176, 71, (int) Math.round(70 * machine.progress), 16);
            if (machine.recipe != null) {
                RockRecipes r = machine.recipe;
                g.renderItem(new ItemStack(Machines3Registration.item(r.input().isEmpty() ? r.drops().get(0).item() : r.input())), leftPos + 8, topPos + 90);
            } else {
                g.renderItem(GhostItems.templateFolder(), leftPos + 8, topPos + 90);
            }
            drawGhostItems(g, machine.recipe);
            tank(g, machine.input, 8, 63, 52, 16);
            tank(g, machine.output, 80, 63, 52, 16);
        } else {
            int h = Math.min(machine.amount * 79 / machine.capacity(), 92);
            if (machine.metal != null && h > 0) {
                int color = machine.metal.moltenColor();
                g.setColor((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
                g.blit(texture, leftPos + 17, topPos + 93 - h, 176, 89 - h, 34, h);
                g.setColor(1, 1, 1, 1);
            }
            tank(g, machine.input, 82, 14, 16, 24);
            tank(g, machine.output, 82, 65, 16, 24);
        }
    }

    /** Original {@code GUIMachineRockMill} ghost input over the first empty solid-input slot. */
    private void drawGhostItems(GuiGraphics g, RockRecipes recipe) {
        if (recipe == null || recipe.input().isEmpty() || recipe.count() <= 0) return;
        Slot slot = menu.getSlot(2);
        if (slot.hasItem()) return;
        Item item = Machines3Registration.item(recipe.input());
        if (item == net.minecraft.world.item.Items.AIR) return;
        ItemStack ghost = new ItemStack(item, Math.max(1, recipe.count()));
        g.renderItem(ghost, leftPos + slot.x, topPos + slot.y);
        g.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, 0x7FB0B0B0);
    }

    private void tank(GuiGraphics g, HbmFluidTank tank, int x, int y, int w, int h) {
        if (machine.mill) FluidGuiRenderer.drawHorizontalTank(g, tank.getTankType(), tank.getFill(), tank.getMaxFill(), leftPos + x, topPos + y, w, h);
        else FluidGuiRenderer.drawVerticalTank(g, tank.getTankType(), tank.getFill(), tank.getMaxFill(), leftPos + x, topPos + y, w, h);
    }

    @Override public void render(GuiGraphics g, int x, int y, float partial) {
        renderBackground(g);
        super.render(g, x, y, partial);
        renderTooltip(g, x, y);
        String text = null;
        if (machine.mill && isHovering(7, 89, 18, 18, x, y)) text = machine.recipe == null ? "gui.recipe.setRecipe" : machine.recipe.id();
        if (machine.mill && isHovering(152, 18, 16, 71, x, y)) text = machine.power + "/" + machine.getMaxPower() + " HE";
        if (machine.caster && machine.metal != null && isHovering(17, 14, 34, 79, x, y)) text = machine.metal.name() + " " + machine.amount + "/" + machine.capacity();
        for (int i = 0; i < 2; i++) {
            if (machine.mill ? isHovering(8 + 72 * i, 63, 52, 16, x, y) : isHovering(82, 14 + 51 * i, 16, 24, x, y)) {
                HbmFluidTank t = i == 0 ? machine.input : machine.output;
                text = t.getTankType().getName() + " " + t.getFill() + "/" + t.getMaxFill() + " mB";
            }
        }
        if (text != null) g.renderTooltip(font, Component.translatable(text), x, y);
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (machine.mill && isHovering(7, 89, 18, 18, x, y)) {
            int index = machine.recipe == null ? -1 : RockRecipes.ALL.indexOf(machine.recipe);
            int next = Math.floorMod(index + (button == 1 ? -1 : 1), RockRecipes.ALL.size());
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, next);
            return true;
        }
        return super.mouseClicked(x, y, button);
    }
}
