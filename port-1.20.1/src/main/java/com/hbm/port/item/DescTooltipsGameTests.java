package com.hbm.port.item;

import com.hbm.port.HbmPort;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** The ported ".desc" lines reach the tooltip once and only once. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DescTooltipsGameTests {
    private static List<Component> tooltip(Player player, String id) {
        ItemStack stack = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id)));
        return stack.getTooltipLines(player, TooltipFlag.Default.NORMAL);
    }

    @GameTest(template = "empty")
    public static void descLinesAreAddedUnderTheNameOnce(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        for (String id : new String[]{"canned_beef", "billet_gh336"}) {
            if (ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id)) == null) continue;
            List<Component> lines = tooltip(player, id);
            helper.assertTrue(lines.size() > 1, id + " must have a description line");
            String second = lines.get(1).getString();
            long count = lines.stream().filter(l -> l.getString().equals(second)).count();
            helper.assertTrue(count == 1, id + " description line repeated");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tableTooltipsAndRbmkStatSheet(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        List<Component> shell = tooltip(player, "ammo_arty_he");
        helper.assertTrue(shell.get(1).getString().equals("\u00a7eStrength: 15"), "arty shell line " + shell);
        helper.assertTrue(shell.get(3).getString().equals("\u00a7cDestroys blocks"), "arty shell destroys line " + shell);
        List<Component> charge = tooltip(player, "charge_c4");
        helper.assertTrue(charge.stream().anyMatch(l -> l.getString().endsWith("Does not drop blocks.")), "charge line " + charge);
        List<Component> worm = tooltip(player, "spawn_worm");
        helper.assertTrue(worm.size() == 6 && worm.get(3).getString().isEmpty(), "blank line kept " + worm);
        List<Component> rod = tooltip(player, "rbmk_fuel_ueu");
        helper.assertTrue(rod.stream().anyMatch(l -> l.getString().contains("Xenon poison: 0.0%")), "rbmk xenon line " + rod);
        helper.assertTrue(rod.stream().anyMatch(l -> l.getString().contains("Melting point")), "rbmk melting line " + rod);
        helper.succeed();
    }
}
