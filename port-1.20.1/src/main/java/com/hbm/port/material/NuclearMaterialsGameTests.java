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
public class NuclearMaterialsGameTests {
    @GameTest(template = "empty")
    public static void nuclearMaterialsAndRecipes(GameTestHelper helper) {
        for (String material : NuclearMaterials.INGOTS) {
            Item ingot = NuclearMaterials.item("ingot_" + material);
            Item nugget = NuclearMaterials.item("nugget_" + material);
            Item billet = NuclearMaterials.item("billet_" + material);
            if (ingot == null || nugget == null || billet == null) {
                helper.fail("Missing nuclear item for " + material);
                return;
            }
            checkRecipe(helper, "ingot_" + material + "_from_nuggets", new ItemStack(nugget), new ItemStack(ingot));
            checkRecipe(helper, "nugget_" + material + "_from_ingot", new ItemStack(ingot), new ItemStack(nugget, 9));
            checkRecipe(helper, "billet_" + material + "_from_nuggets", new ItemStack(nugget), new ItemStack(billet));
            checkRecipe(helper, "nugget_" + material + "_from_billet", new ItemStack(billet), new ItemStack(nugget, 6));
            checkRecipe(helper, "billet_" + material + "_from_ingots", new ItemStack(ingot), new ItemStack(billet, 3));
            checkRecipe(helper, "ingot_" + material + "_from_billets", new ItemStack(billet), new ItemStack(ingot, 2));

            TagKey<Item> ingotTag = TagKey.create(Registries.ITEM, new ResourceLocation("forge", "ingots/" + material));
            TagKey<Item> nuggetTag = TagKey.create(Registries.ITEM, new ResourceLocation("forge", "nuggets/" + material));
            if (!new ItemStack(ingot).is(ingotTag) || !new ItemStack(nugget).is(nuggetTag)) {
                helper.fail("Missing forge tags for " + material);
                return;
            }
        }
        for (String material : NuclearMaterials.EXTENDED) {
            Item ingot = NuclearMaterials.item("ingot_" + material);
            Item nugget = NuclearMaterials.item("nugget_" + material);
            Item billet = NuclearMaterials.item("billet_" + material);
            if (ingot == null || nugget == null || billet == null) {
                helper.fail("Missing extended nuclear item for " + material);
                return;
            }
            checkRecipe(helper, "ingot_" + material + "_from_nuggets", new ItemStack(nugget), new ItemStack(ingot));
            checkRecipe(helper, "nugget_" + material + "_from_ingot", new ItemStack(ingot), new ItemStack(nugget, 9));
            checkRecipe(helper, "billet_" + material + "_from_nuggets", new ItemStack(nugget), new ItemStack(billet));
            checkRecipe(helper, "nugget_" + material + "_from_billet", new ItemStack(billet), new ItemStack(nugget, 6));
            checkRecipe(helper, "billet_" + material + "_from_ingots", new ItemStack(ingot), new ItemStack(billet, 3));
            checkRecipe(helper, "ingot_" + material + "_from_billets", new ItemStack(billet), new ItemStack(ingot, 2));

            TagKey<Item> ingotTag = TagKey.create(Registries.ITEM, new ResourceLocation("forge", "ingots/" + material));
            TagKey<Item> nuggetTag = TagKey.create(Registries.ITEM, new ResourceLocation("forge", "nuggets/" + material));
            if (!new ItemStack(ingot).is(ingotTag) || !new ItemStack(nugget).is(nuggetTag)) {
                helper.fail("Missing forge tags for " + material);
                return;
            }
        }
        for (String material : NuclearMaterials.BLOCKS) {
            Block block = NuclearMaterials.block("block_" + material);
            Item ingot = NuclearMaterials.item("ingot_" + (material.equals("thorium") ? "th232" : material));
            if (block == null || ingot == null) {
                helper.fail("Missing nuclear block for " + material);
                return;
            }
            checkRecipe(helper, "block_" + material, new ItemStack(ingot), new ItemStack(block));
            checkRecipe(helper, "ingot_" + (material.equals("thorium") ? "th232" : material) + "_from_block_" + material,
                    new ItemStack(block), new ItemStack(ingot, 9));
            if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)
                    || !block.defaultBlockState().is(BlockTags.BEACON_BASE_BLOCKS)) {
                helper.fail("Missing mining or beacon tag for block_" + material);
                return;
            }
        }
        for (String powder : NuclearMaterials.POWDERS) {
            if (NuclearMaterials.item("powder_" + powder) == null) {
                helper.fail("Missing powder " + powder);
                return;
            }
        }
        checkRecipe(helper, "ingot_uranium_from_ore", new ItemStack(NuclearMaterials.block("ore_uranium")),
                new ItemStack(NuclearMaterials.item("ingot_uranium")));
        checkRecipe(helper, "ingot_th232_from_ore", new ItemStack(NuclearMaterials.block("ore_thorium")),
                new ItemStack(NuclearMaterials.item("ingot_th232")));
        checkRecipe(helper, "ingot_uranium_from_powder_uranium", new ItemStack(NuclearMaterials.item("powder_uranium")),
                new ItemStack(NuclearMaterials.item("ingot_uranium")));
        checkRecipe(helper, "ingot_plutonium_from_powder_plutonium", new ItemStack(NuclearMaterials.item("powder_plutonium")),
                new ItemStack(NuclearMaterials.item("ingot_plutonium")));
        checkRecipeResult(helper, "billet_uranium_fuel_from_billets", new ItemStack(NuclearMaterials.item("billet_uranium_fuel"), 6));
        checkRecipeResult(helper, "billet_thorium_fuel_from_billets", new ItemStack(NuclearMaterials.item("billet_thorium_fuel"), 6));
        checkRecipeResult(helper, "billet_mox_fuel_from_billets", new ItemStack(NuclearMaterials.item("billet_mox_fuel"), 3));

        for (String material : NuclearMaterials.ORES) {
            Block ore = NuclearMaterials.block("ore_" + material);
            Item oreItem = Item.byBlock(ore);
            TagKey<Item> oreTag = TagKey.create(Registries.ITEM, new ResourceLocation("forge", "ores/" + material));
            if (ore == null || oreItem == null || !new ItemStack(oreItem).is(oreTag)) {
                helper.fail("Missing nuclear ore or ore tag for " + material);
                return;
            }
            var drops = Block.getDrops(ore.defaultBlockState(), helper.getLevel(), BlockPos.ZERO, null, null,
                    new ItemStack(Items.IRON_PICKAXE));
            if (drops.size() != 1 || !drops.get(0).is(oreItem) || drops.get(0).getCount() != 1) {
                helper.fail("Incorrect drop for ore_" + material);
                return;
            }
            var placed = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE)
                    .getOptional(new ResourceLocation("hbm", "ore_" + material)).orElse(null);
            var plains = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
            boolean present = placed != null && plains.getGenerationSettings().features().stream()
                    .flatMap(set -> set.stream()).anyMatch(feature -> feature.value() == placed);
            if (!present) {
                helper.fail("Missing world generation for ore_" + material);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nuclearBlockProperties(GameTestHelper helper) {
        if (NuclearMaterials.block("block_pu238").defaultBlockState().getLightEmission() != 5) {
            helper.fail("block_pu238 must emit light level 5");
            return;
        }
        TagKey<Block> beacon = BlockTags.BEACON_BASE_BLOCKS;
        for (String material : new String[] {"block_neptunium", "block_ra226", "block_u235", "block_thorium"}) {
            if (!NuclearMaterials.block(material).defaultBlockState().is(beacon)) {
                helper.fail("Missing beacon base tag for " + material);
                return;
            }
        }
        helper.succeed();
    }

    private static void checkRecipeResult(GameTestHelper helper, String name, ItemStack expected) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", name)).orElse(null);
        if (recipe == null) {
            helper.fail("Missing recipe " + name);
            return;
        }
        ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
        if (!ItemStack.isSameItemSameTags(result, expected) || result.getCount() != expected.getCount()) {
            helper.fail("Incorrect recipe " + name);
        }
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
