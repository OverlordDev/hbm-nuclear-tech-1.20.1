package com.hbm.port.block.stairs1;

import com.hbm.port.HbmPort;
import com.hbm.port.block.deco.AsphaltBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Stairs1GameTests {
    private record Spec(String name, float hardness, float resistance) { }

    private static final List<Spec> BLOCKS = List.of(
            new Spec("asphalt_stairs", 15, 120), new Spec("brick_asbestos_stairs", 5, 1000),
            new Spec("brick_compound_stairs", 15, 400), new Spec("brick_ducrete_stairs", 15, 750),
            new Spec("brick_fire_stairs", 5, 35), new Spec("brick_light_stairs", 5, 20),
            new Spec("brick_obsidian_stairs", 15, 120), new Spec("concrete_asbestos_stairs", 15, 150),
            new Spec("ducrete_smooth_stairs", 20, 500), new Spec("ducrete_stairs", 20, 500),
            new Spec("lightstone_bricks_stairs", 2, 15), new Spec("lightstone_tile_stairs", 2, 15),
            new Spec("reinforced_brick_stairs", 15, 300), new Spec("pink_log", 0.5F, 2),
            new Spec("pink_planks", 0, 0), new Spec("pink_stairs", 0, 0),
            new Spec("pink_slab", 0, 0), new Spec("pink_double_slab", 0, 0));

    private static ResourceLocation id(String name) { return new ResourceLocation(HbmPort.MOD_ID, name); }
    private static Block block(String name) { return BuiltInRegistries.BLOCK.get(id(name)); }

    @GameTest(template = "empty", batch = "stairs1")
    public static void stairs1Registry(GameTestHelper helper) {
        for (Spec spec : BLOCKS) {
            Block block = block(spec.name);
            helper.assertTrue(block != Blocks.AIR && BuiltInRegistries.ITEM.get(id(spec.name)) instanceof BlockItem item
                    && item.getBlock() == block, "Missing block or item " + spec.name);
            if (spec.name.endsWith("_stairs")) helper.assertTrue(block instanceof StairBlock, spec.name);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "stairs1")
    public static void stairs1Properties(GameTestHelper helper) {
        TagKey<Block> tag = TagKey.create(BuiltInRegistries.BLOCK.key(), id("stairs1_mineable"));
        for (Spec spec : BLOCKS) {
            Block block = block(spec.name);
            BlockState state = block.defaultBlockState();
            boolean wood = spec.name.startsWith("pink_");
            helper.assertTrue(state.getDestroySpeed(helper.getLevel(), BlockPos.ZERO) == spec.hardness
                    && block.getExplosionResistance() == spec.resistance && state.getLightEmission() == 0
                    && state.getSoundType() == (wood ? SoundType.WOOD : SoundType.STONE)
                    && state.requiresCorrectToolForDrops() == !wood && state.is(tag) == !wood, spec.name + " properties");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "stairs1")
    public static void pinkWoodFuelAndAxes(GameTestHelper helper) {
        for (Spec spec : BLOCKS) {
            if (!spec.name.startsWith("pink_")) continue;
            Block block = block(spec.name);
            helper.assertTrue(block.defaultBlockState().ignitedByLava()
                    && block.asItem().getBurnTime(new ItemStack(block), RecipeType.SMELTING) == 300, spec.name);
        }
        BlockState log = block("pink_log").defaultBlockState();
        helper.assertTrue(log.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y
                && log.getBlock().getStateDefinition().getPossibleStates().size() == 3, "Log axes");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "stairs1")
    public static void pinkSlabsCombineOnBothFaces(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        Block slab = block("pink_slab");
        for (Direction face : List.of(Direction.UP, Direction.DOWN)) {
            SlabType type = face == Direction.UP ? SlabType.BOTTOM : SlabType.TOP;
            helper.getLevel().setBlockAndUpdate(pos, slab.defaultBlockState().setValue(SlabBlock.TYPE, type));
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(slab));
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false);
            slab.asItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            helper.assertTrue(helper.getLevel().getBlockState(pos).is(block("pink_double_slab")), "Combine " + type);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "stairs1")
    public static void stairs1Drops(GameTestHelper helper) {
        for (Spec spec : BLOCKS) {
            boolean full = spec.name.equals("pink_double_slab");
            drops(helper, block(spec.name).defaultBlockState(), full ? "pink_slab" : spec.name, full ? 2 : 1);
        }
        BlockState slab = block("pink_slab").defaultBlockState();
        drops(helper, slab.setValue(SlabBlock.TYPE, SlabType.TOP), "pink_slab", 1);
        drops(helper, slab.setValue(SlabBlock.TYPE, SlabType.DOUBLE), "pink_slab", 2);
        helper.succeed();
    }

    private static void drops(GameTestHelper helper, BlockState state, String name, int count) {
        List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), helper.absolutePos(BlockPos.ZERO), null);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(block(name).asItem()) && drops.get(0).getCount() == count,
                state + " dropped " + drops);
    }

    @GameTest(template = "empty", batch = "stairs1")
    public static void asphaltStairMotion(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        player.zza = 1;
        player.setDeltaMovement(2, 1, -4);
        Block stairs = block("asphalt_stairs");
        stairs.stepOn(helper.getLevel(), BlockPos.ZERO, stairs.defaultBlockState(), player);
        helper.assertTrue(stairs instanceof Stairs1Registration.AsphaltStairs
                && player.getDeltaMovement().equals(new Vec3(2, 1, -4)), "Server applied client boost");
        AsphaltBlock.applySpeed(player);
        helper.assertTrue(player.getDeltaMovement().equals(new Vec3(3, 1, -6)), "Horizontal boost");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "stairs1")
    public static void stairs1Crafting(GameTestHelper helper) {
        for (String base : List.of("asphalt", "brick_compound", "brick_ducrete", "brick_fire", "brick_light",
                "brick_obsidian", "concrete_asbestos", "ducrete_smooth", "ducrete", "reinforced_brick", "pink_planks")) {
            craft(helper, base, base.equals("pink_planks") ? "pink_stairs" : base + "_stairs", 4, 0, 3, 4, 6, 7, 8);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "stairs1")
    public static void pinkWoodConversions(GameTestHelper helper) {
        craft(helper, "pink_log", "pink_planks", 4, 4);
        craft(helper, "pink_planks", "pink_slab", 6, 3, 4, 5);
        helper.succeed();
    }

    private static void craft(GameTestHelper helper, String input, String output, int count, int... slots) {
        var grid = new TransientCraftingContainer(new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        }, 3, 3);
        for (int slot : slots) grid.setItem(slot, new ItemStack(block(input)));
        var level = helper.getLevel();
        var recipe = (CraftingRecipe) level.getRecipeManager().byKey(id(output)).orElseThrow();
        ItemStack result = recipe.assemble(grid, level.registryAccess());
        helper.assertTrue(recipe.matches(grid, level) && result.is(block(output).asItem()) && result.getCount() == count, output);
    }
}
