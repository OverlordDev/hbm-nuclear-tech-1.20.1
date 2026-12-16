package com.hbm.port.block.machines7;

import com.hbm.port.block.machines7.Machines7Registration.Kind;
import com.hbm.port.client.gui.FluidGuiRenderer;
import com.hbm.port.machine.chemfactory.GhostItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = "hbm", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private final ResourceLocation texture;
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(Machines7Registration.MENU.get(), MachineScreen::new));
    }
    MachineScreen(MachineMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = menu.height;
        texture = new ResourceLocation("hbm", "textures/gui/" + switch (menu.machine.kind) {
            case DRUM -> "processing/gui_drum.png";
            case COMPUTER -> "processing/gui_supercomputer.png";
            case TAPE -> "machine/gui_tape_drive.png";
            default -> "gui_siren.png";
        });
    }
    @Override protected void renderLabels(GuiGraphics g, int x, int y) {
        MachineEntity m = menu.machine;
        g.drawString(font, title, (m.kind == Kind.COMPUTER ? 70 : 88) - font.width(title) / 2, 6, m.kind == Kind.TAPE ? 0xffffff : 4210752, false);
        g.drawString(font, playerInventoryTitle, 8, imageHeight - 94, 4210752, false);
        if (m.kind == Kind.SIREN && m.track() != null) {
            Track t = m.track();
            g.drawString(font, t.title, 46, 28, t.color, false);
            g.drawString(font, "Type: " + t.type, 46, 40, t.color, false);
            g.drawString(font, "Volume: " + t.volume, 46, 52, t.color, false);
        }
    }
    @Override protected void renderBg(GuiGraphics g, float partial, int x, int y) {
        MachineEntity m = menu.machine;
        int l = leftPos, t = topPos;
        g.blit(texture, l, t, 0, 0, imageWidth, imageHeight);
        if (m.kind == Kind.DRUM) {
            for (int i = 0; i < 2; i++) {
                int fill = m.tanks[i].getFill() * 106 / m.tanks[i].getMaxFill();
                g.blit(texture, l + 17 + 135 * i, t + 130 - fill, 176 + 7 * i, 106 - fill, 7, fill);
            }
        } else if (m.kind == Kind.COMPUTER) {
            int power = (int) (m.power * 61 / Math.max(1, m.maxPower));
            g.blit(texture, l + 152, t + 79 - power, 176, 61 - power, 16, power);
            g.blit(texture, l + 62, t + 81, 176, 61, (int) Math.ceil(70 * m.progress), 16);
            for (int i = 0; i < 2; i++) {
                var tank = m.tanks[i];
                int left = l + 8 + i * 72;
                FluidGuiRenderer.drawHorizontalTank(g, tank.getTankType(), tank.getFill(), tank.getMaxFill(), left, t + 54, 52, 16);
                if (m.recipe != null && (i == 0 || m.processing || m.power >= m.recipe.power()))
                    g.blit(texture, l + 51 + i * 5, t + 76, m.processing ? 195 : 192, 0, 3, 6);
            }
            if (m.recipe != null) g.renderItem(m.recipe.output().stack(1), l + 8, t + 81);
            else g.renderItem(GhostItems.templateFolder(), l + 8, t + 81);
            this.drawGhostItems(g, m.recipe);
        }
    }

    /** Original {@code GUIMachineSuperComputer} ghost inputs over the three empty input slots. */
    private void drawGhostItems(GuiGraphics g, Computation recipe) {
        if (recipe == null) return;
        for (int i = 0; i < recipe.inputs().size() && i < 3; i++) {
            Slot slot = menu.getSlot(2 + i);
            if (slot.hasItem()) continue;
            ItemStack ghost = recipe.inputs().get(i).stack(1);
            if (ghost.isEmpty()) continue;
            ghost.setCount(Math.max(1, recipe.count()));
            g.renderItem(ghost, leftPos + slot.x, topPos + slot.y);
            g.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, 0x7FB0B0B0);
        }
    }
    @Override public boolean mouseClicked(double x, double y, int button) {
        if (menu.machine.kind == Kind.COMPUTER && isHovering(7, 80, 18, 18, x, y)) {
            int count = Computation.RECIPES.size() + 1;
            int current = Computation.RECIPES.indexOf(menu.machine.recipe) + 1;
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, Math.floorMod(current + (button == 1 ? -1 : 1), count));
            return true;
        }
        return super.mouseClicked(x, y, button);
    }
    @Override public void render(GuiGraphics g, int x, int y, float partial) {
        renderBackground(g);
        super.render(g, x, y, partial);
        renderTooltip(g, x, y);
        MachineEntity m = menu.machine;
        for (int i = 0; i < m.tanks.length; i++) {
            var tank = m.tanks[i];
            if (m.kind == Kind.DRUM ? isHovering(16 + i * 135, 23, 9, 108, x, y) : isHovering(8 + i * 72, 54, 52, 16, x, y))
                g.renderTooltip(font, Component.literal(tank.getTankType().getName() + " " + tank.getFill() + "/" + tank.getMaxFill() + " mB"), x, y);
        }
        if (m.kind != Kind.COMPUTER) return;
        if (isHovering(152, 18, 16, 61, x, y)) g.renderTooltip(font, Component.literal(m.power + "/" + m.maxPower + " HE"), x, y);
        if (isHovering(7, 80, 18, 18, x, y)) g.renderTooltip(font, m.recipe == null ? Component.translatable("gui.recipebook.toggleRecipes.all")
                : Component.literal(m.recipe.name() + "  " + m.recipe.duration() + " t  " + m.recipe.power() + " HE/t"), x, y);
    }
}
