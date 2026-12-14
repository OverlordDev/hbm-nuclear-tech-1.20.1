package com.hbm.port.block.glass;

import com.hbm.port.HbmPort;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GlassBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GlassGameTests {
    private record Spec(String name, float hardness, float resistance, int light, boolean drops) {
        Block block() {
            return ForgeRegistries.BLOCKS.getValue(id("glass_" + name));
        }
    }

    private static final List<Spec> GLASS = List.of(
            new Spec("ash", 3F, 3F, 0, false), new Spec("boron", 0.3F, 0.3F, 0, false),
            new Spec("lead", 0.3F, 0.3F, 0, false), new Spec("polarized", 0.3F, 0.3F, 0, false),
            new Spec("polonium", 0.3F, 0.3F, 5, false), new Spec("quartz", 1F, 40F, 0, true),
            new Spec("trinitite", 0.3F, 0.3F, 5, false), new Spec("uranium", 0.3F, 0.3F, 5, false));

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    @GameTest(template = "empty", batch = "glass")
    public static void glassBlocksItemsAndTools(GameTestHelper h) {
        TagKey<Block> tag = TagKey.create(Registries.BLOCK, id("glass_mineable"));
        for (Spec s : GLASS) {
            Block block = s.block();
            h.assertTrue(block instanceof GlassBlock && block.defaultBlockState().is(tag), s.name);
            h.assertTrue(ForgeRegistries.ITEMS.getValue(id("glass_" + s.name)) instanceof BlockItem item
                    && item.getBlock() == block && block.asItem() == item, s.name + " item");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "glass")
    public static void glassStrengthSoundAndLight(GameTestHelper h) {
        for (Spec s : GLASS) {
            BlockState state = s.block().defaultBlockState();
            h.assertTrue(state.getDestroySpeed(h.getLevel(), h.absolutePos(BlockPos.ZERO)) == s.hardness
                    && s.block().getExplosionResistance() == s.resistance, s.name + " strength");
            h.assertTrue(state.getSoundType() == SoundType.GLASS && state.getLightEmission() == s.light, s.name);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "glass")
    public static void glassBlastResistance(GameTestHelper h) {
        for (Spec s : GLASS) {
            float actual = s.block().defaultBlockState().getExplosionResistance(h.getLevel(), h.absolutePos(BlockPos.ZERO), null);
            h.assertTrue(actual == (s.name.equals("quartz") ? 24F : s.resistance), s.name + " blast");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "glass")
    public static void glassTransparencyAndCulling(GameTestHelper h) {
        BlockPos pos = h.absolutePos(BlockPos.ZERO);
        for (Spec s : GLASS) {
            BlockState state = s.block().defaultBlockState();
            h.assertTrue(!state.canOcclude() && state.getLightBlock(h.getLevel(), pos) == 0
                    && state.propagatesSkylightDown(h.getLevel(), pos), s.name + " opacity");
            for (Spec other : GLASS) {
                h.assertTrue(state.skipRendering(other.block().defaultBlockState(), Direction.UP) == (s == other),
                        s.name + " against " + other.name);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "glass")
    public static void glassNormalDrops(GameTestHelper h) {
        checkDrops(h, false);
    }

    @GameTest(template = "empty", batch = "glass")
    public static void glassSilkTouchDrops(GameTestHelper h) {
        checkDrops(h, true);
    }

    private static void checkDrops(GameTestHelper h, boolean silk) {
        ItemStack tool = new ItemStack(Items.DIAMOND_PICKAXE);
        if (silk) tool.enchant(Enchantments.SILK_TOUCH, 1);
        for (Spec s : GLASS) {
            List<ItemStack> drops = Block.getDrops(s.block().defaultBlockState(), h.getLevel(),
                    h.absolutePos(BlockPos.ZERO), null, null, tool);
            h.assertTrue(silk || s.drops ? drops.size() == 1 && drops.get(0).is(s.block().asItem())
                    && drops.get(0).getCount() == 1 : drops.isEmpty(), s.name + " drops " + drops);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "glass")
    public static void glassSmelting(GameTestHelper h) {
        checkRecipe(h, "ash_digamma", GlassRegistration.ASH.get(), 10F);
        checkRecipe(h, "waste_trinitite", GlassRegistration.TRINITITE.get(), 0.25F);
        checkRecipe(h, "waste_trinitite_red", GlassRegistration.TRINITITE.get(), 0.25F);
        h.succeed();
    }

    private static void checkRecipe(GameTestHelper h, String input, Block output, float xp) {
        var level = h.getLevel();
        var furnace = new SimpleContainer(new ItemStack(ForgeRegistries.ITEMS.getValue(id(input))));
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, furnace, level).orElseThrow();
        ItemStack result = recipe.assemble(furnace, level.registryAccess());
        h.assertTrue(result.is(output.asItem()) && result.getCount() == 1 && recipe.getExperience() == xp
                && recipe.getCookingTime() == 200, input + " smelting");
    }
}
