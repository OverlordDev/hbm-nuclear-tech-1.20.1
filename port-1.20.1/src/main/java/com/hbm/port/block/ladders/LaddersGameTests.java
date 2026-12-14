package com.hbm.port.block.ladders;

import com.hbm.port.HbmPort;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LaddersGameTests {
    private static final List<String> LADDERS = List.of("ladder_copper", "ladder_gold", "ladder_steel", "ladder_sturdy", "ladder_titanium");
    private static final List<String> TILES = List.of("tile_lab", "tile_lab_cracked", "tile_lab_broken");
    private static final BlockPos POS = new BlockPos(2, 1, 2);

    private static ResourceLocation id(String name) { return new ResourceLocation(HbmPort.MOD_ID, name); }
    private static Block block(String name) { return ForgeRegistries.BLOCKS.getValue(id(name)); }
    private static Item item(String name) { return ForgeRegistries.ITEMS.getValue(id(name)); }

    private static void check(GameTestHelper h, String name, float hardness, float resistance, SoundType sound) {
        Block b = block(name);
        h.assertTrue(b != null && b != Blocks.AIR && b.asItem() == item(name) && item(name) != Items.AIR, name);
        BlockState s = b.defaultBlockState();
        h.assertTrue(s.getDestroySpeed(h.getLevel(), POS) == hardness && b.getExplosionResistance() == resistance, name + " strength");
        h.assertTrue(s.getSoundType() == sound && s.is(BlockTags.CLIMBABLE) == LADDERS.contains(name), name + " sound/climbable");
        h.assertTrue(s.is(BlockTags.create(id("ladders_mineable"))) == !LADDERS.contains(name), name + " local tag");
        List<ItemStack> drops = Block.getDrops(s, h.getLevel(), h.absolutePos(POS), null);
        h.assertTrue(name.equals("deco_loot") ? drops.isEmpty() : drops.size() == 1 && drops.get(0).is(b.asItem())
                && drops.get(0).getCount() == 1, name + " drops");
    }

    @GameTest(template = "empty", batch = "ladders1")
    public static void ladderValuesAndBounds(GameTestHelper h) {
        for (String name : LADDERS) {
            check(h, name, 0.25F, 2, SoundType.STONE);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockState s = block(name).defaultBlockState().setValue(LadderBlock.FACING, d);
                AABB box = s.getShape(h.getLevel(), POS).bounds();
                h.assertTrue(box.equals(s.getCollisionShape(h.getLevel(), POS).bounds()) && box.getYsize() == 1
                        && box.getXsize() * box.getZsize() == 0.125 && box.getCenter().get(d.getAxis()) ==
                        (d.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 0.0625 : 0.9375), name + " " + d);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ladders1")
    public static void ladderPlacementAndSupport(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(POS);
        Player player = h.makeMockPlayer();
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        for (String name : LADDERS) {
            Block b = block(name);
            BlockPlaceContext floor = context(player, b, pos.below(), Direction.UP);
            h.assertTrue(b.getStateForPlacement(floor) == null, name + " floor only");
            level.setBlockAndUpdate(pos.south(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(pos.west(), Blocks.STONE.defaultBlockState());
            h.assertTrue(b.getStateForPlacement(floor).getValue(LadderBlock.FACING) == Direction.NORTH, name + " fallback");
            BlockState placed = b.getStateForPlacement(context(player, b, pos.west(), Direction.EAST));
            h.assertTrue(placed.getValue(LadderBlock.FACING) == Direction.EAST, name + " clicked wall");
            level.setBlockAndUpdate(pos, placed);
            level.removeBlock(pos.west(), false);
            h.assertTrue(level.isEmptyBlock(pos), name + " lost support");
            level.removeBlock(pos.south(), false);
        }
        h.succeed();
    }

    private static BlockPlaceContext context(Player player, Block b, BlockPos pos, Direction face) {
        return new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(b),
                new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false));
    }

    @GameTest(template = "empty", batch = "ladders1")
    public static void laboratoryValuesAndTicks(GameTestHelper h) {
        for (String name : TILES) {
            check(h, name, 1, 20, SoundType.GLASS);
            BlockState s = block(name).defaultBlockState();
            h.assertTrue(s.isCollisionShapeFullBlock(h.getLevel(), POS) && s.requiresCorrectToolForDrops(), name + " cube/tool");
            h.assertTrue(s.isRandomlyTicking() == name.equals("tile_lab_broken"), name + " random ticks");
            Player player = h.makeMockPlayer();
            h.assertTrue(!s.canHarvestBlock(h.getLevel(), POS, player), name + " bare hand");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WOODEN_PICKAXE));
            h.assertTrue(s.canHarvestBlock(h.getLevel(), POS, player), name + " pickaxe");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ladders1")
    public static void lootPileShapeAndSync(GameTestHelper h) {
        check(h, "deco_loot", 0, 0, SoundType.STONE);
        LootPile pile = pile(h);
        BlockState state = pile.getBlockState();
        AABB expected = new AABB(0, 0, 0, 1, 0.0625, 1);
        h.assertTrue(state.getShape(h.getLevel(), POS).bounds().equals(expected)
                && state.getCollisionShape(h.getLevel(), POS).bounds().equals(expected), "pile bounds");
        var tag = pile.getUpdateTag();
        pile.load(tag);
        pile.load(tag);
        LootPile.Entry e = pile.items().get(0);
        h.assertTrue(pile.items().size() == 2 && e.stack().is(Items.APPLE) && e.stack().getCount() == 3
                && e.x() == 0.25 && e.y() == 0.5 && e.z() == 0.75, "pile NBT");
        h.succeed();
    }

    private static LootPile pile(GameTestHelper h) {
        h.setBlock(POS, block("deco_loot"));
        return ((LootPile) h.getLevel().getBlockEntity(h.absolutePos(POS))).addItem(new ItemStack(Items.APPLE, 3),
                0.25, 0.5, 0.75).addItem(new ItemStack(Items.DIAMOND), 0, 0, 0);
    }

    private static void released(GameTestHelper h) {
        BlockPos pos = h.absolutePos(POS);
        List<ItemEntity> drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos));
        h.assertTrue(h.getLevel().isEmptyBlock(pos) && drops.size() == 2
                && drops.stream().anyMatch(e -> e.getItem().is(Items.APPLE) && e.getItem().getCount() == 3)
                && drops.stream().anyMatch(e -> e.getItem().is(Items.DIAMOND))
                && drops.stream().allMatch(e -> e.position().equals(Vec3.atBottomCenterOf(pos))), "pile contents");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ladders1")
    public static void lootPileClick(GameTestHelper h) {
        BlockState state = pile(h).getBlockState();
        BlockPos pos = h.absolutePos(POS);
        Player player = h.makeMockPlayer();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        player.setShiftKeyDown(true);
        h.assertTrue(state.use(h.getLevel(), player, InteractionHand.MAIN_HAND, hit) == InteractionResult.PASS
                && h.getBlockState(POS).is(block("deco_loot")), "sneaking");
        player.setShiftKeyDown(false);
        h.assertTrue(state.use(h.getLevel(), player, InteractionHand.MAIN_HAND, hit).consumesAction(), "activate");
        released(h);
    }

    @GameTest(template = "empty", batch = "ladders1")
    public static void lootPileBreak(GameTestHelper h) {
        pile(h);
        h.getLevel().destroyBlock(h.absolutePos(POS), true);
        released(h);
    }

    private static void craft(GameTestHelper h, String name, int count, Item... inputs) {
        var grid = new TransientCraftingContainer(new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
        }, 3, 3);
        for (int i = 0; i < inputs.length; i++) grid.setItem(i, new ItemStack(inputs[i]));
        CraftingRecipe recipe = (CraftingRecipe) h.getLevel().getRecipeManager().byKey(id(name)).orElseThrow();
        ItemStack result = recipe.assemble(grid, h.getLevel().registryAccess());
        h.assertTrue(recipe.matches(grid, h.getLevel()) && result.is(item(name)) && result.getCount() == count, name);
        grid.setItem(1, ItemStack.EMPTY);
        h.assertTrue(!recipe.matches(grid, h.getLevel()), name + " missing input");
    }

    @GameTest(template = "empty", batch = "ladders1")
    public static void ladderRecipes(GameTestHelper h) {
        Item l = Items.LADDER;
        Item[] centers = {item("ingot_copper"), Items.GOLD_INGOT, item("ingot_steel"), Items.BIRCH_PLANKS, item("ingot_titanium")};
        for (int i = 0; i < centers.length; i++) craft(h, LADDERS.get(i), 8, l, l, l, l, centers[i], l, l, l, l);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ladders1")
    public static void laboratoryRecipes(GameTestHelper h) {
        Item b = Items.BRICK, a = item("ingot_asbestos");
        craft(h, "tile_lab", 4, b, a, b, b, a, b, b, a, b);
        for (int i = 1; i < 3; i++) {
            Item t = item(TILES.get(i - 1)), e = Items.AIR;
            craft(h, TILES.get(i), 6, e, t, e, t, e, t, e, t, e);
        }
        h.succeed();
    }
}
