package com.hbm.port;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TabDumpGameTests {
    @GameTest(template = "empty")
    public static void dump(GameTestHelper h) throws Exception {
        CreativeModeTabs.tryRebuildTabContents(FeatureFlags.DEFAULT_FLAGS, true, h.getLevel().registryAccess());
        List<String> lines = new ArrayList<>();
        for (var entry : BuiltInRegistries.CREATIVE_MODE_TAB.entrySet()) {
            CreativeModeTab tab = entry.getValue();
            for (ItemStack stack : tab.getDisplayItems()) {
                var key = BuiltInRegistries.ITEM.getKey(stack.getItem());
                if (!key.getNamespace().equals("hbm")) continue;
                lines.add(entry.getKey().location() + "\t" + key.getPath() + "\t" + (stack.hasTag() ? stack.getTag().toString() : ""));
            }
        }
        Files.write(Path.of("C:/Users/negrozoido/AppData/Local/Temp/claude/s/609477805616/scratchpad/tab_dump.tsv"), lines);
        h.succeed();
    }
}
