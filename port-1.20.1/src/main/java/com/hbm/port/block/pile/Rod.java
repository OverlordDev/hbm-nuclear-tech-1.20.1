package com.hbm.port.block.pile;

import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.RegistryObject;

enum Rod {
    RA226BE(0, 0, 0), PO210BE(0, 0, 0), ZR(0, 0, 2), NU(25000, 0.25, 4), PU239(500, 0.5, 5),
    RGP(1000, 0.5, 6), WASTE(0, 1.5, 6), THORIUM(35000, 0.25, 8), THORIUM_FUEL(2000, 0.5, 6);
    final int life, next;
    final double heat;
    RegistryObject<Item> item;
    Rod(int life, double heat, int next) { this.life = life; this.heat = heat; this.next = next; }
    String id() { return "pile_rod." + name().toLowerCase(Locale.ROOT); }
    double output(double x) {
        if (this == RA226BE || this == PO210BE) return 1;
        if (this == ZR) return 0;
        return Math.sqrt(x + 1 / ((x + 2) * (x + 2))) - 1 / (x + 2);
    }
    static double depletion(ItemStack s) { return s.hasTag() ? s.getTag().getDouble("depletion") : 0; }
    ItemStack react(ItemStack s, double flux) {
        if (life == 0) return s;
        double used = depletion(s) + flux;
        if (used >= life) return new ItemStack(values()[next].item.get());
        s.getOrCreateTag().putDouble("depletion", used);
        return s;
    }
    static final class RodItem extends Item {
        final Rod rod;
        RodItem(Rod rod) { super(new Properties()); this.rod = rod; }
        @Override public boolean isBarVisible(ItemStack s) { return rod.life > 0 && depletion(s) > 0; }
        @Override public int getBarWidth(ItemStack s) { return (int) Math.round(13 * (1 - depletion(s) / rod.life)); }
        @Override public void appendHoverText(ItemStack s, Level l, List<Component> text, TooltipFlag flag) {
            if (rod.life > 0) {
                text.add(Component.literal("Lifetime: " + rod.life));
                if (depletion(s) > 0) text.add(Component.literal("Depletion: " + Math.round(100 * depletion(s) / rod.life) + "%"));
            }
            text.add(Component.translatable(getDescriptionId() + ".desc").withStyle(net.minecraft.ChatFormatting.YELLOW));
        }
    }
}
