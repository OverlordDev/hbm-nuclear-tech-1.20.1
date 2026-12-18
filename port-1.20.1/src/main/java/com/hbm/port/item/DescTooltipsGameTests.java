package com.hbm.port.item;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** The ported ".desc" lines reach the tooltip once and only once. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DescTooltipsGameTests {
    private static List<Component> tooltip(Player player, String id) {
        ItemStack stack = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id)));
        ArrayList<Component> lines = new ArrayList<>();
        lines.add(stack.getHoverName());
        MinecraftForge.EVENT_BUS.post(new ItemTooltipEvent(stack, player, lines, TooltipFlag.Default.NORMAL));
        return lines;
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
}
