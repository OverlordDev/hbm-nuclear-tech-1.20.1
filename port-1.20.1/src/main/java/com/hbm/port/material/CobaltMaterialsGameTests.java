package com.hbm.port.material;

import com.hbm.port.HbmPort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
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
public class CobaltMaterialsGameTests {
    @GameTest(template = "empty")
    public static void cobaltMaterialsAndRecipes(GameTestHelper helper) {
        Item ingot = CobaltMaterials.item("ingot_cobalt");
        Item nugget = CobaltMaterials.item("nugget_cobalt");
        Item billet = CobaltMaterials.item("billet_cobalt");
        Item powder = CobaltMaterials.item("powder_cobalt");
        Item tiny = CobaltMaterials.item("powder_cobalt_tiny");
        Block block = CobaltMaterials.block("block_cobalt");
        Block ore = CobaltMaterials.block("ore_cobalt");
        if (ingot == null || nugget == null || billet == null || powder == null || tiny == null || block == null || ore == null) {
            helper.fail("Missing cobalt content");
            return;
        }
        checkRecipe(helper, "block_cobalt", new ItemStack(ingot), new ItemStack(block));
        checkRecipe(helper, "ingot_cobalt_from_block_cobalt", new ItemStack(block), new ItemStack(ingot, 9));
        checkRecipe(helper, "ingot_cobalt_from_nuggets", new ItemStack(nugget), new ItemStack(ingot));
        checkRecipe(helper, "nugget_cobalt_from_ingot", new ItemStack(ingot), new ItemStack(nugget, 9));
        checkRecipe(helper, "billet_cobalt_from_nuggets", new ItemStack(nugget), new ItemStack(billet));
        checkRecipe(helper, "nugget_cobalt_from_billet", new ItemStack(billet), new ItemStack(nugget, 6));
        checkRecipe(helper, "billet_cobalt_from_ingots", new ItemStack(ingot), new ItemStack(billet, 3));
        checkRecipe(helper, "ingot_cobalt_from_billets", new ItemStack(billet), new ItemStack(ingot, 2));
        checkRecipe(helper, "powder_cobalt", new ItemStack(tiny), new ItemStack(powder));
        checkRecipe(helper, "powder_cobalt_tiny_from_powder", new ItemStack(powder), new ItemStack(tiny, 9));
        checkRecipe(helper, "ingot_cobalt_from_ore", new ItemStack(ore), new ItemStack(ingot));
        checkRecipe(helper, "ingot_cobalt_from_powder_cobalt", new ItemStack(powder), new ItemStack(ingot));

        TagKey<Item> oreTag = TagKey.create(Registries.ITEM, new ResourceLocation("forge", "ores/cobalt"));
        TagKey<Item> ingotTag = TagKey.create(Registries.ITEM, new ResourceLocation("forge", "ingots/cobalt"));
        TagKey<Item> dustTag = TagKey.create(Registries.ITEM, new ResourceLocation("forge", "dusts/cobalt"));
        if (!new ItemStack(ore).is(oreTag) || !new ItemStack(ingot).is(ingotTag) || !new ItemStack(powder).is(dustTag)) {
            helper.fail("Missing cobalt forge tags");
            return;
        }
        if (!block.defaultBlockState().is(BlockTags.BEACON_BASE_BLOCKS)
                || !block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail("Missing cobalt block tags");
            return;
        }
        var drops = Block.getDrops(ore.defaultBlockState(), helper.getLevel(), BlockPos.ZERO, null, null,
                new ItemStack(Items.IRON_PICKAXE));
        if (drops.size() != 1 || !drops.get(0).is(Item.byBlock(ore))) {
            helper.fail("Incorrect cobalt ore drops");
            return;
        }
        var placed = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE)
                .getOptional(new ResourceLocation("hbm", "ore_cobalt")).orElse(null);
        var plains = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
        if (placed == null || plains.getGenerationSettings().features().stream().flatMap(set -> set.stream())
                .noneMatch(feature -> feature.value() == placed)) {
            helper.fail("Missing cobalt world generation");
            return;
        }
        helper.succeed();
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
