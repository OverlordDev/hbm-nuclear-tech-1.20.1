package com.hbm.port.creative;

import com.hbm.port.HbmPort;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** The nine NTM tabs hold the mod's items and the vanilla tabs no longer do. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NtmCreativeTabsGameTests {
    private static boolean has(CreativeModeTab tab, String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
        for (ItemStack stack : tab.getDisplayItems()) if (stack.is(item)) return true;
        return false;
    }

    @GameTest(template = "empty")
    public static void itemsLiveInTheOriginalTabs(GameTestHelper h) {
        CreativeModeTabs.tryRebuildTabContents(FeatureFlags.DEFAULT_FLAGS, true, h.getLevel().registryAccess());
        for (NtmCreativeTabs.Tab tab : NtmCreativeTabs.Tab.values()) {
            if (NtmCreativeTabs.tab(tab).getDisplayItems().isEmpty()) { h.fail("The " + tab.id() + " tab is empty"); return; }
        }
        String[][] expected = {{"parts", "ingot_uranium"}, {"control", "pellet_rtg"}, {"block", "ore_uranium"}, {"machine", "pwr_controller"},
                {"nuke", "nuke_man"}, {"missile", "missile_nuclear"}, {"weapon", "gun_greasegun"}, {"consumable", "bottle_nuka"}};
        for (String[] pair : expected) {
            CreativeModeTab tab = NtmCreativeTabs.tab(NtmCreativeTabs.Tab.valueOf(pair[0].toUpperCase(java.util.Locale.ROOT)));
            if (!has(tab, pair[1])) { h.fail(pair[1] + " is missing from the " + pair[0] + " tab"); return; }
        }
        for (var entry : BuiltInRegistries.CREATIVE_MODE_TAB.entrySet()) {
            ResourceLocation id = entry.getKey().location();
            if (id.getNamespace().equals(HbmPort.MOD_ID) || !id.getNamespace().equals("minecraft") || id.getPath().equals("search")) continue;
            for (ItemStack stack : entry.getValue().getDisplayItems()) {
                if (BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(HbmPort.MOD_ID)) {
                    h.fail(BuiltInRegistries.ITEM.getKey(stack.getItem()) + " is still in the vanilla tab " + id); return;
                }
            }
        }
        h.succeed();
    }
}
