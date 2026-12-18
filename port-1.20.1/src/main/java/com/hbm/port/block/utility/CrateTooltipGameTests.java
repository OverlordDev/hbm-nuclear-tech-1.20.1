package com.hbm.port.block.utility;

import com.hbm.port.HbmPort;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** A steel crate item lists what it holds, a mass storage item lists its stock. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CrateTooltipGameTests {
    private static ItemStack with(String id, java.util.function.Consumer<net.minecraft.core.NonNullList<ItemStack>> fill, int stock) {
        ItemStack stack = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id)));
        net.minecraft.core.NonNullList<ItemStack> items = net.minecraft.core.NonNullList.withSize(54, ItemStack.EMPTY);
        fill.accept(items);
        CompoundTag tag = new CompoundTag();
        net.minecraft.world.ContainerHelper.saveAllItems(tag, items);
        tag.putInt("stack", stock);
        BlockItem.setBlockEntityData(stack, com.hbm.port.block.utility.UtilityRegistration.ENTITIES.get(id).get(), tag);
        return stack;
    }

    @GameTest(template = "empty")
    public static void steelCrateListsItsContents(GameTestHelper helper) {
        var player = helper.makeMockSurvivalPlayer();
        ItemStack crate = with("crate_steel", items -> {
            items.set(0, new ItemStack(Items.IRON_INGOT, 63));
            items.set(5, new ItemStack(Items.STICK));
        }, 0);
        var lines = crate.getTooltipLines(player, TooltipFlag.Default.NORMAL).stream().map(c -> c.getString()).toList();
        helper.assertTrue(lines.contains("Contains:"), "no Contains: header " + lines);
        helper.assertTrue(lines.stream().anyMatch(l -> l.equals(" - Iron Ingot x63")), "missing stack line " + lines);
        helper.assertTrue(lines.stream().anyMatch(l -> l.equals(" - Stick")), "missing single line " + lines);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void massStorageListsItsStock(GameTestHelper helper) {
        var player = helper.makeMockSurvivalPlayer();
        ItemStack storage = with("mass_storage", items -> items.set(1, new ItemStack(Items.COBBLESTONE)), 1234);
        var lines = storage.getTooltipLines(player, TooltipFlag.Default.NORMAL).stream().map(c -> c.getString()).toList();
        helper.assertTrue(lines.contains("Cobblestone"), "missing type " + lines);
        helper.assertTrue(lines.contains("1,234 / 10,000"), "missing stock " + lines);
        helper.succeed();
    }
}
