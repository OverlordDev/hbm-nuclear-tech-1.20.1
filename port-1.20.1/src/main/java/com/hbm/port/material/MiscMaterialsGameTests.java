package com.hbm.port.material;

import com.hbm.port.HbmPort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class MiscMaterialsGameTests {
    @GameTest(template = "empty")
    public static void asbestosAndMercury(GameTestHelper helper) {
        Item ingotAsbestos = MiscMaterials.item("ingot_asbestos");
        Item powderAsbestos = MiscMaterials.item("powder_asbestos");
        Item cinnebar = MiscMaterials.item("cinnebar");
        Item ingotMercury = MiscMaterials.item("ingot_mercury");
        Item nuggetMercury = MiscMaterials.item("nugget_mercury");
        Block blockAsbestos = MiscMaterials.block("block_asbestos");
        if (ingotAsbestos == null || powderAsbestos == null || cinnebar == null || ingotMercury == null
                || nuggetMercury == null || blockAsbestos == null) {
            helper.fail("Missing asbestos or mercury content");
            return;
        }
        checkRecipe(helper, "block_asbestos", new ItemStack(ingotAsbestos), new ItemStack(blockAsbestos));
        checkRecipe(helper, "ingot_asbestos_from_block_asbestos", new ItemStack(blockAsbestos), new ItemStack(ingotAsbestos, 9));
        checkRecipe(helper, "nugget_mercury_from_ingot", new ItemStack(ingotMercury), new ItemStack(nuggetMercury, 9));
        checkRecipe(helper, "ingot_mercury_from_nuggets", new ItemStack(nuggetMercury), new ItemStack(ingotMercury));
        checkRecipe(helper, "ingot_asbestos_from_powder_asbestos", new ItemStack(powderAsbestos), new ItemStack(ingotAsbestos));

        checkTag(helper, "forge", "ores/asbestos", new ItemStack(MiscMaterials.block("ore_asbestos")));
        checkTag(helper, "forge", "ores/cinnebar", new ItemStack(MiscMaterials.block("ore_cinnebar")));
        checkTag(helper, "forge", "ingots/asbestos", new ItemStack(ingotAsbestos));
        checkTag(helper, "forge", "dusts/asbestos", new ItemStack(powderAsbestos));
        checkTag(helper, "forge", "storage_blocks/asbestos", new ItemStack(blockAsbestos));
        checkTag(helper, "forge", "ingots/mercury", new ItemStack(ingotMercury));
        checkTag(helper, "forge", "nuggets/mercury", new ItemStack(nuggetMercury));

        for (String ore : new String[]{"asbestos", "cinnebar"}) {
            Block block = MiscMaterials.block("ore_" + ore);
            var drops = Block.getDrops(block.defaultBlockState(), helper.getLevel(), BlockPos.ZERO, null, null,
                    new ItemStack(Items.IRON_PICKAXE));
            if (drops.size() != 1 || !drops.get(0).is(Item.byBlock(block))) {
                helper.fail("Incorrect drops for ore_" + ore);
                return;
            }
            var placed = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE)
                    .getOptional(new ResourceLocation("hbm", "ore_" + ore)).orElse(null);
            var plains = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
            if (placed == null || plains.getGenerationSettings().features().stream().flatMap(set -> set.stream())
                    .noneMatch(feature -> feature.value() == placed)) {
                helper.fail("Missing world generation for ore_" + ore);
                return;
            }
        }
        helper.succeed();
    }

    private static void checkTag(GameTestHelper helper, String namespace, String path, ItemStack stack) {
        TagKey<Item> tag = TagKey.create(Registries.ITEM, new ResourceLocation(namespace, path));
        if (!stack.is(tag)) helper.fail("Missing tag " + namespace + ":" + path + " on " + stack);
    }

    private static void checkRecipe(GameTestHelper helper, String name, ItemStack ingredient, ItemStack expected) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", name)).orElse(null);
        if (recipe == null) {
            helper.fail("Missing recipe " + name);
            return;
        }
        ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
        if (!ItemStack.isSameItemSameTags(result, expected) || result.getCount() != expected.getCount()
                || recipe.getIngredients().stream().anyMatch(input -> !input.test(ingredient))) {
            helper.fail("Incorrect recipe " + name);
        }
    }
}
