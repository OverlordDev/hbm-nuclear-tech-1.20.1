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
public class NetherOresGameTests {
    @GameTest(template = "empty")
    public static void netherOresExistAndGenerate(GameTestHelper helper) {
        for (String ore : NetherOres.ORES) {
            Block block = NetherOres.block(ore);
            if (block == null) {
                helper.fail("Missing nether ore " + ore);
                return;
            }
            TagKey<Item> oreTag = TagKey.create(Registries.ITEM, new ResourceLocation("forge", "ores/" + ore));
            if (!new ItemStack(Item.byBlock(block)).is(oreTag)) {
                helper.fail("Missing nether ore tag for " + ore);
                return;
            }
            var drops = Block.getDrops(block.defaultBlockState(), helper.getLevel(), BlockPos.ZERO, null, null,
                    new ItemStack(Items.IRON_PICKAXE));
            if (drops.size() != 1 || !drops.get(0).is(Item.byBlock(block))) {
                helper.fail("Incorrect nether ore drop for " + ore);
                return;
            }
            var placed = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE)
                    .getOptional(new ResourceLocation("hbm", "ore_nether_" + ore)).orElse(null);
            var nether = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.NETHER_WASTES);
            if (placed == null || nether.getGenerationSettings().features().stream().flatMap(set -> set.stream())
                    .noneMatch(feature -> feature.value() == placed)) {
                helper.fail("Missing nether world generation for " + ore);
                return;
            }
        }
        for (String[] smelt : new String[][]{{"uranium", "uranium"}, {"plutonium", "plutonium"}, {"tungsten", "tungsten"}, {"cobalt", "cobalt"}}) {
            Recipe<?> recipe = helper.getLevel().getRecipeManager()
                    .byKey(new ResourceLocation("hbm", "ingot_" + smelt[1] + "_from_nether_" + smelt[0])).orElse(null);
            if (recipe == null) {
                helper.fail("Missing nether smelting recipe for " + smelt[0]);
                return;
            }
            ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
            Item expected = smelt[0].equals("tungsten") ? HbmPort.INGOT_TUNGSTEN.get()
                    : smelt[0].equals("cobalt") ? CobaltMaterials.item("ingot_cobalt")
                    : NuclearMaterials.item("ingot_" + smelt[1]);
            if (!result.is(expected)) {
                helper.fail("Incorrect nether smelting result for " + smelt[0]);
                return;
            }
        }
        helper.succeed();
    }
}
