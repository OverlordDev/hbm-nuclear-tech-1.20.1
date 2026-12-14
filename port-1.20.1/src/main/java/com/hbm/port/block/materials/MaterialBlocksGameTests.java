package com.hbm.port.block.materials;

import com.hbm.port.HbmPort;
import com.hbm.port.radiation.source.HazardBlock;
import com.hbm.port.radiation.source.HazardRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MaterialBlocksGameTests {
    private static final List<String> ALL = List.of("actinium", "australium", "bakelite", "boron", "cadmium",
            "cdalloy", "coke", "coke_lignite", "coke_petroleum", "combine_steel", "desh", "dineutronium",
            "dura_steel", "euphemium", "euphemium_cluster", "fiberglass", "insulator", "lanthanium");
    private static final List<String> PILLARS = List.of("euphemium_cluster", "fiberglass", "insulator");

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static Block block(String name) {
        return ForgeRegistries.BLOCKS.getValue(id("block_" + name));
    }

    @GameTest(template = "empty")
    public static void storageBlockItems(GameTestHelper h) {
        for (String name : ALL) {
            ResourceLocation key = id("block_" + name);
            h.assertTrue(ForgeRegistries.BLOCKS.containsKey(key) && ForgeRegistries.ITEMS.containsKey(key)
                    && block(name).asItem() == ForgeRegistries.ITEMS.getValue(key), "Registration " + name);
            Rarity expected = name.startsWith("euphemium") ? Rarity.EPIC
                    : name.equals("australium") ? Rarity.UNCOMMON : Rarity.COMMON;
            h.assertTrue(new ItemStack(block(name)).getRarity() == expected, "Rarity " + name);
        }
        h.succeed();
    }

    private static void properties(GameTestHelper h, String name, int hardness, int resistance, SoundType sound) {
        Block b = block(name);
        BlockState state = b.defaultBlockState();
        h.assertTrue(state.getDestroySpeed(h.getLevel(), BlockPos.ZERO) == hardness
                && b.getExplosionResistance() == resistance && b.getSoundType(state) == sound
                && state.getLightEmission() == 0, "Strength, sound or light " + name);
    }

    @GameTest(template = "empty")
    public static void storageMetals(GameTestHelper h) {
        for (String name : List.of("actinium", "boron", "lanthanium")) properties(h, name, 5, 10, SoundType.METAL);
        properties(h, "cadmium", 5, 90, SoundType.METAL);
        properties(h, "cdalloy", 5, 70, SoundType.METAL);
        properties(h, "australium", 5, 10, SoundType.STONE);
        properties(h, "bakelite", 3, 5, SoundType.STONE);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void storageReinforced(GameTestHelper h) {
        properties(h, "combine_steel", 5, 600, SoundType.METAL);
        properties(h, "desh", 5, 300, SoundType.METAL);
        properties(h, "dura_steel", 5, 200, SoundType.METAL);
        properties(h, "dineutronium", 5, 60000, SoundType.METAL);
        properties(h, "euphemium", 5, 60000, SoundType.METAL);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void storageBeaconBases(GameTestHelper h) {
        for (String name : ALL) {
            boolean beacon = !PILLARS.contains(name) && !name.startsWith("coke");
            h.assertTrue(block(name).defaultBlockState().is(BlockTags.BEACON_BASE_BLOCKS) == beacon, "Beacon " + name);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void storageHarvest(GameTestHelper h) {
        for (String name : ALL) {
            boolean tool = !name.equals("insulator") && !name.equals("fiberglass");
            BlockState state = block(name).defaultBlockState();
            h.assertTrue(state.requiresCorrectToolForDrops() == tool && state.is(BlockTags.MINEABLE_WITH_PICKAXE) == tool,
                    "Tool " + name);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void storageActinium(GameTestHelper h) {
        Block b = block("actinium");
        h.assertTrue(b instanceof HazardBlock hazard && hazard.getRadiation() == 30F && HazardBlock.TICK_RATE == 20
                && HazardRegistry.getRadiation(new ItemStack(b)) == 300F, "Ac-227 hazard");
        BlockPos pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, b);
        h.assertTrue(h.getLevel().getBlockTicks().hasScheduledTick(h.absolutePos(pos), b), "Missing radiation tick");
        h.destroyBlock(pos);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void storagePillars(GameTestHelper h) {
        properties(h, "euphemium_cluster", 5, 60000, SoundType.STONE);
        properties(h, "fiberglass", 5, 15, SoundType.WOOL);
        properties(h, "insulator", 5, 10, SoundType.WOOL);
        for (String name : PILLARS) {
            BlockState state = block(name).defaultBlockState();
            h.assertTrue(state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y
                    && state.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X).rotate(Rotation.CLOCKWISE_90)
                    .getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Z, "Axis " + name);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void storageCoke(GameTestHelper h) {
        for (String name : List.of("coke", "coke_lignite", "coke_petroleum")) {
            properties(h, name, 5, 10, SoundType.METAL);
            BlockState state = block(name).defaultBlockState();
            for (Direction face : Direction.values()) {
                h.assertTrue(state.getFlammability(h.getLevel(), BlockPos.ZERO, face) == 5
                        && state.getFireSpreadSpeed(h.getLevel(), BlockPos.ZERO, face) == 10, "Fire " + name);
            }
            h.assertTrue(new ItemStack(block(name)).getBurnTime(RecipeType.SMELTING) == 32000, "Burn time " + name);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void storageRecipes(GameTestHelper h) {
        long count = h.getLevel().getRecipeManager().getRecipes().stream()
                .filter(r -> r.getId().toString().startsWith("hbm:materials1/")).count();
        h.assertTrue(count == 34, "Expected 34 material recipes, got " + count);
        for (String head : List.of("shimmer_head", "shimmer_axe_head")) {
            Recipe<?> recipe = h.getLevel().getRecipeManager().byKey(id("materials1/" + head)).orElseThrow();
            h.assertTrue(recipe.getResultItem(h.getLevel().registryAccess()).is(ForgeRegistries.ITEMS.getValue(id(head)))
                    && recipe.getIngredients().stream().noneMatch(i -> i.getItems().length == 0)
                    && recipe.getIngredients().stream().filter(i -> i.test(new ItemStack(block("desh")))).count() == 2, head);
        }
        for (String name : ALL) {
            if (name.startsWith("euphemium")) continue;
            String item = switch (name) {
                case "insulator" -> "plate_polymer";
                case "coke" -> "coke_coal";
                case "coke_lignite", "coke_petroleum" -> name;
                default -> "ingot_" + name;
            };
            recipe(h, "block_" + name, item, "block_" + name, 1);
            recipe(h, item + "_from_block_" + name, "block_" + name, item, 9);
        }
        h.succeed();
    }

    private static void recipe(GameTestHelper h, String path, String input, String output, int count) {
        Recipe<?> recipe = h.getLevel().getRecipeManager().byKey(id("materials1/" + path)).orElseThrow();
        ItemStack result = recipe.getResultItem(h.getLevel().registryAccess());
        ItemStack ingredient = new ItemStack(ForgeRegistries.ITEMS.getValue(id(input)));
        h.assertTrue(recipe instanceof ShapedRecipe && recipe.getIngredients().size() == 9 / count
                && recipe.getIngredients().stream().allMatch(i -> i.test(ingredient))
                && result.is(ForgeRegistries.ITEMS.getValue(id(output))) && result.getCount() == count, path);
    }
}
