package com.hbm.port.block.final1;

import com.hbm.port.HbmPort;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Final1GameTests {
    private record Family(String single, String dbl, String[] bases, float hardness, float resistance) { }

    private static final List<Family> FAMILIES = List.of(
            new Family("brick_slab", "brick_double_slab", new String[] {"reinforced_stone", "reinforced_brick",
                    "brick_obsidian", "brick_light", "brick_compound", "brick_asbestos", "brick_fire"}, 15, 100),
            new Family("concrete_brick_slab", "concrete_brick_double_slab", new String[] {"brick_concrete",
                    "brick_concrete_mossy", "brick_concrete_cracked", "brick_concrete_broken", "brick_ducrete"}, 15, 160),
            new Family("concrete_slab", "concrete_double_slab", new String[] {"concrete_smooth", "concrete",
                    "concrete_asbestos", "ducrete_smooth", "ducrete", "asphalt"}, 15, 140));

    private static final String[] ALL = {
            "brick_slab", "brick_double_slab", "concrete_brick_slab", "concrete_brick_double_slab",
            "concrete_slab", "concrete_double_slab", "dungeon_spawner", "meteor_spawner",
            "event_tester", "obj_tester", "wood_barrier"};

    private static ResourceLocation id(String name) {
        return new ResourceLocation(HbmPort.MOD_ID, name);
    }

    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.get(id(name));
    }

    private static BlockState slabState(String single, int variant) {
        return block(single).defaultBlockState().setValue(MultiSlab.VARIANT, variant);
    }

    private static BlockState doubleState(String dbl, int variant) {
        return block(dbl).defaultBlockState().setValue(MultiDoubleSlab.VARIANT, variant);
    }

    @GameTest(template = "empty", batch = "final1")
    public static void final1Registry(GameTestHelper helper) {
        for (String name : ALL) {
            Block block = block(name);
            helper.assertTrue(block != Blocks.AIR && BuiltInRegistries.ITEM.get(id(name)) instanceof BlockItem item
                    && item.getBlock() == block, "Missing block or item " + name);
        }
        for (Family family : FAMILIES) {
            helper.assertTrue(block(family.single()) instanceof SlabBlock, family.single());
            helper.assertTrue(block(family.dbl()) instanceof MultiDoubleSlab, family.dbl());
        }
        helper.assertTrue(block("dungeon_spawner") instanceof DungeonSpawnerBlock
                && block("meteor_spawner") instanceof MeteorSpawnerBlock
                && block("event_tester") instanceof EventTesterBlock
                && block("obj_tester") instanceof ObjTesterBlock
                && block("wood_barrier") instanceof WoodBarrierBlock, "block classes");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "final1")
    public static void final1Properties(GameTestHelper helper) {
        check(helper, "dungeon_spawner", -1, 500_000, SoundType.STONE);
        check(helper, "meteor_spawner", 15, 360, SoundType.STONE);
        check(helper, "event_tester", 2.5F, 0, SoundType.STONE);
        check(helper, "obj_tester", 2.5F, 10, SoundType.STONE);
        check(helper, "wood_barrier", 5, 15, SoundType.WOOD);
        for (Family family : FAMILIES) {
            check(helper, family.single(), family.hardness(), family.resistance(), SoundType.STONE);
            check(helper, family.dbl(), family.hardness(), family.resistance(), SoundType.STONE);
        }
        helper.succeed();
    }

    private static void check(GameTestHelper helper, String name, float hardness, float resistance, SoundType sound) {
        Block block = block(name);
        BlockState state = block.defaultBlockState();
        boolean pickaxe = !name.equals("wood_barrier");
        TagKey<Block> tag = TagKey.create(BuiltInRegistries.BLOCK.key(), id("final1_mineable"));
        helper.assertTrue(state.getDestroySpeed(helper.getLevel(), BlockPos.ZERO) == hardness
                && block.getExplosionResistance() == resistance && state.getLightEmission() == 0
                && state.getSoundType() == sound && state.is(tag) == pickaxe, name + " properties hardness="
                + state.getDestroySpeed(helper.getLevel(), BlockPos.ZERO) + " resistance=" + block.getExplosionResistance());
    }

    @GameTest(template = "empty", batch = "final1")
    public static void final1SlabVariantResistanceAndProgress(GameTestHelper helper) {
        Level level = helper.getLevel();
        Player player = helper.makeMockPlayer();
        for (Family family : FAMILIES) {
            for (int i = 0; i < family.bases().length; i++) {
                Block base = block(family.bases()[i]);
                float resistance = base.getExplosionResistance();
                float hardness = base.defaultBlockState().getDestroySpeed(level, BlockPos.ZERO);
                for (String name : List.of(family.single(), family.dbl())) {
                    Block slab = block(name);
                    BlockState state = name.equals(family.single()) ? slabState(name, i) : doubleState(name, i);
                    float blast = slab.getExplosionResistance(state, level, BlockPos.ZERO, null);
                    helper.assertTrue(blast == resistance, name + " variant " + i + " resistance " + blast + " != " + resistance);
                    float progress = slab.getDestroyProgress(state, player, level, BlockPos.ZERO);
                    float expected = singleProgress(player, state, level, hardness);
                    helper.assertTrue(Math.abs(progress - expected) < 1.0E-6F,
                            name + " variant " + i + " progress " + progress + " != " + expected);
                }
            }
        }
        helper.succeed();
    }

    private static float singleProgress(Player player, BlockState state, Level level, float hardness) {
        int i = state.requiresCorrectToolForDrops() && !player.hasCorrectToolForDrops(state) ? 30 : 1;
        return player.getDigSpeed(state, BlockPos.ZERO) / hardness / (float) i;
    }

    @GameTest(template = "empty", batch = "final1")
    public static void final1SlabDropsKeepVariant(GameTestHelper helper) {
        for (Family family : FAMILIES) {
            for (int i = 0; i < family.bases().length; i++) {
                drops(helper, slabState(family.single(), i), family.single(), i, 1);
                drops(helper, slabState(family.single(), i).setValue(SlabBlock.TYPE, SlabType.TOP), family.single(), i, 1);
                drops(helper, slabState(family.single(), i).setValue(SlabBlock.TYPE, SlabType.DOUBLE), family.single(), i, 2);
                drops(helper, doubleState(family.dbl(), i), family.single(), i, 2);
                Block single = block(family.single());
                ItemStack clone = single.getCloneItemStack(helper.getLevel(), BlockPos.ZERO,
                        slabState(family.single(), i));
                helper.assertTrue(clone.is(single.asItem()) && MultiSlab.variantOf(clone, family.bases().length - 1) == i,
                        family.single() + " clone variant " + i);
            }
        }
        helper.succeed();
    }

    private static void drops(GameTestHelper helper, BlockState state, String itemName, int variant, int count) {
        List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), helper.absolutePos(BlockPos.ZERO), null);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(block(itemName).asItem())
                && drops.get(0).getCount() == count
                && MultiSlab.variantOf(drops.get(0), 10) == variant,
                state + " dropped " + drops + " expected " + itemName + "x" + count + " variant " + variant);
        if (variant != 0) {
            helper.assertTrue(drops.get(0).getTagElement("BlockStateTag") != null
                    && variant == Integer.parseInt(drops.get(0).getTagElement("BlockStateTag").getString("variant")),
                    state + " drop tag " + drops.get(0).getTag());
        }
    }

    @GameTest(template = "empty", batch = "final1")
    public static void final1SlabMergeOnBothFaces(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        for (Family family : FAMILIES) {
            Block slab = block(family.single());
            int variant = family.bases().length - 1;
            for (Direction face : List.of(Direction.UP, Direction.DOWN)) {
                SlabType type = face == Direction.UP ? SlabType.BOTTOM : SlabType.TOP;
                helper.getLevel().setBlockAndUpdate(pos, slabState(family.single(), variant).setValue(SlabBlock.TYPE, type));
                player.setItemInHand(InteractionHand.MAIN_HAND, MultiSlab.stack(slab, variant));
                BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false);
                slab.asItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
                BlockState merged = helper.getLevel().getBlockState(pos);
                helper.assertTrue(merged.is(block(family.dbl()))
                        && merged.getValue(MultiDoubleSlab.VARIANT) == variant,
                        family.single() + " merge " + type + " -> " + merged);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "final1")
    public static void final1SlabRecipes(GameTestHelper helper) {
        for (Family family : FAMILIES) {
            for (int i = 0; i < family.bases().length; i++) {
                var grid = new net.minecraft.world.inventory.TransientCraftingContainer(
                        new net.minecraft.world.inventory.AbstractContainerMenu(null, 0) {
                            @Override public boolean stillValid(Player player) { return true; }
                            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
                        }, 3, 3);
                for (int slot : new int[] {3, 4, 5}) grid.setItem(slot, new ItemStack(block(family.bases()[i])));
                var level = helper.getLevel();
                var recipe = (net.minecraft.world.item.crafting.CraftingRecipe) level.getRecipeManager()
                        .byKey(id(family.single() + "_" + i)).orElseThrow();
                ItemStack result = recipe.assemble(grid, level.registryAccess());
                helper.assertTrue(recipe.matches(grid, level) && result.is(block(family.single()).asItem())
                        && result.getCount() == 6 && MultiSlab.variantOf(result, family.bases().length - 1) == i,
                        family.single() + "_" + i + " recipe -> " + result);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "final1")
    public static void final1DungeonSpawnerSpire(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(1, 1, 1), block("dungeon_spawner").defaultBlockState());
        var tile = (DungeonSpawnerBlockEntity) helper.getBlockEntity(new BlockPos(1, 1, 1));
        helper.assertTrue(tile != null && tile.phase == 0 && tile.timer == 0
                && tile.type == DungeonSpawnerBlockEntity.Type.SPIRE, "spire defaults");
        tile.phase = 3;
        tile.tick();
        helper.assertTrue(helper.getLevel().getBlockState(pos).is(Blocks.OBSIDIAN), "spire phase 3 turns to obsidian");
        CompoundTag tag = new CompoundTag();
        tile.saveAdditional(tag);
        var restored = new DungeonSpawnerBlockEntity(pos, tile.getBlockState());
        restored.load(tag);
        helper.assertTrue(restored.phase == 3 && restored.type == DungeonSpawnerBlockEntity.Type.SPIRE
                && restored.timer == 0, "NBT round trip keeps phase/type, drops timer");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "final1")
    public static void final1DungeonSpawnerAltar(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        Block pedestalBlock = BuiltInRegistries.BLOCK.get(id("pedestal"));
        helper.assertTrue(pedestalBlock != Blocks.AIR, "pedestal registered");
        helper.setBlock(new BlockPos(1, 1, 1), block("dungeon_spawner").defaultBlockState());
        helper.setBlock(new BlockPos(1, 2, 1), pedestalBlock.defaultBlockState());
        var tile = (DungeonSpawnerBlockEntity) helper.getBlockEntity(new BlockPos(1, 1, 1));
        tile.type = DungeonSpawnerBlockEntity.Type.ALTAR;
        tile.phase = 1;
        tile.tick();
        helper.assertTrue(tile.phase == 2, "altar phase 1 gifts pedestal and advances to 2, got " + tile.phase);
        // Phase 3 without the pedestal: the obsidian conversion is unconditional there, and
        // this avoids the power-3 explosion destroying neighbouring test structures.
        helper.setBlock(new BlockPos(1, 2, 1), Blocks.AIR.defaultBlockState());
        tile.phase = 3;
        tile.tick();
        helper.assertTrue(helper.getLevel().getBlockState(pos).is(Blocks.OBSIDIAN), "altar phase 3 turns to obsidian");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "final1")
    public static void final1MeteorSpawnerAge(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(1, 1, 1), block("meteor_spawner").defaultBlockState());
        var tile = (MeteorSpawnerBlockEntity) helper.getBlockEntity(new BlockPos(1, 1, 1));
        tile.age = 200;
        tile.tick();
        helper.assertTrue(tile.age == 201, "age counts past 200 without reset, got " + tile.age);
        helper.getLevel().setBlockAndUpdate(pos.above(), Blocks.STONE.defaultBlockState());
        tile.age = 500;
        tile.tick();
        helper.assertTrue(tile.age == 501, "blocked above keeps counting, got " + tile.age);
        CompoundTag tag = tile.saveWithoutMetadata();
        helper.assertTrue(!tag.contains("age"), "age is not persisted");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "final1")
    public static void final1EventTesterStorage(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 1, 1), block("event_tester").defaultBlockState());
        var tile = (EventTesterBlockEntity) helper.getBlockEntity(new BlockPos(1, 1, 1));
        helper.assertTrue(tile != null && tile.getContainerSize() == 400 && "Balls".equals(tile.getDisplayName().getString()),
                "400 slots named Balls");
        tile.setItem(399, new ItemStack(Items.DIAMOND, 3));
        tile.setItem(80, new ItemStack(Items.EMERALD));
        CompoundTag tag = tile.saveWithoutMetadata();
        tile.clearContent();
        tile.load(tag);
        helper.assertTrue(tile.getItem(399).is(Items.DIAMOND) && tile.getItem(399).getCount() == 3
                && tile.getItem(80).is(Items.EMERALD), "slot persistence");
        Player player = helper.makeMockPlayer();
        var menu = (EventTesterMenu) tile.createMenu(0, player.getInventory(), player);
        helper.assertTrue(menu.slots.size() == 48 + 27 + 9, "window slots " + menu.slots.size());
        helper.assertTrue(menu.slots.get(0).getItem().isEmpty(), "row 0 slot 0 empty before scroll");
        menu.clicked(EventTesterMenu.SLOT_CLICK_ID_REFRESH, 10, net.minecraft.world.inventory.ClickType.PICKUP, player);
        helper.assertTrue(menu.scrollIndex == 10 && menu.slots.get(0).getItem().is(Items.EMERALD),
                "scroll refresh shows slot 80 first");
        menu.clicked(EventTesterMenu.SLOT_CLICK_ID_REFRESH, 999, net.minecraft.world.inventory.ClickType.PICKUP, player);
        helper.assertTrue(menu.scrollIndex == EventTesterMenu.SCROLL_BOUNDS, "scroll clamps to 43");
        helper.assertTrue(menu.quickMoveStack(player, 0).isEmpty(), "no shift-click transfer");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "final1")
    public static void final1ObjTester(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        player.setYRot(0);
        BlockState state = checkFacing(helper, player, pos, Direction.EAST);
        player.setYRot(90);
        checkFacing(helper, player, pos, Direction.SOUTH);
        player.setYRot(180);
        checkFacing(helper, player, pos, Direction.WEST);
        player.setYRot(270);
        checkFacing(helper, player, pos, Direction.NORTH);
        helper.assertTrue(state.getBlock() instanceof ObjTesterBlock && !state.canOcclude(), "non-opaque cube");
        helper.setBlock(new BlockPos(1, 1, 1), state);
        var tile = (ObjTesterBlockEntity) helper.getBlockEntity(new BlockPos(1, 1, 1));
        AABB bounds = tile.getRenderBoundingBox();
        helper.assertTrue(bounds.getXsize() > 256 && bounds.getYsize() > 256, "infinite render box " + bounds);
        helper.succeed();
    }

    private static BlockState checkFacing(GameTestHelper helper, Player player, BlockPos pos, Direction expected) {
        Block obj = block("obj_tester");
        var context = new net.minecraft.world.item.context.BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                new ItemStack(obj), new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        BlockState state = obj.getStateForPlacement(context);
        helper.assertTrue(state != null && state.getValue(ObjTesterBlock.FACING) == expected,
                "yaw " + player.getYRot() + " -> " + (state == null ? null : state.getValue(ObjTesterBlock.FACING)));
        return state;
    }

    @GameTest(template = "empty", batch = "final1")
    public static void final1WoodBarrier(GameTestHelper helper) {
        Block barrier = block("wood_barrier");
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        Level level = helper.getLevel();
        // Facing panel: FACING east puts the panel on the west edge (meta POS_X rule).
        BlockState state = barrier.defaultBlockState().setValue(WoodBarrierBlock.FACING, Direction.EAST);
        level.setBlockAndUpdate(pos, state);
        List<AABB> boxes = state.getCollisionShape(level, pos, net.minecraft.world.phys.shapes.CollisionContext.empty()).toAabbs();
        helper.assertTrue(boxes.size() == 1 && Math.abs(boxes.get(0).minX) < 1.0E-9
                && Math.abs(boxes.get(0).maxX - 0.125) < 1.0E-9 && Math.abs(boxes.get(0).maxY - 1) < 1.0E-9,
                "facing panel boxes " + boxes);
        // Neighbour link: stone to the north adds a north panel through updateShape.
        level.setBlockAndUpdate(pos.north(), Blocks.STONE.defaultBlockState());
        BlockState linked = level.getBlockState(pos);
        List<AABB> linkedBoxes = linked.getCollisionShape(level, pos, net.minecraft.world.phys.shapes.CollisionContext.empty()).toAabbs();
        boolean northPanel = linkedBoxes.stream().anyMatch(b -> Math.abs(b.minZ) < 1.0E-9 && Math.abs(b.maxZ - 0.125) < 1.0E-9);
        helper.assertTrue(linked.getValue(WoodBarrierBlock.NORTH) && northPanel, "north neighbour panel " + linkedBoxes);
        // Placement on a horizontal face stores that face as FACING.
        Player player = helper.makeMockPlayer();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos.north()), Direction.EAST, pos.north(), false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(barrier));
        var context = new net.minecraft.world.item.context.BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                new ItemStack(barrier), hit);
        BlockState placed = barrier.getStateForPlacement(context);
        helper.assertTrue(placed != null && placed.getValue(WoodBarrierBlock.FACING) == Direction.EAST,
                "side placement facing " + placed);
        // Recipe: two rows of SFS (wooden slabs + oak fence) -> 8.
        var grid = new net.minecraft.world.inventory.TransientCraftingContainer(
                new net.minecraft.world.inventory.AbstractContainerMenu(null, 0) {
                    @Override public boolean stillValid(Player player) { return true; }
                    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
                }, 3, 3);
        for (int slot : new int[] {0, 2, 3, 5}) grid.setItem(slot, new ItemStack(Items.OAK_SLAB));
        grid.setItem(1, new ItemStack(Items.OAK_FENCE));
        grid.setItem(4, new ItemStack(Items.OAK_FENCE));
        var recipe = (net.minecraft.world.item.crafting.CraftingRecipe) level.getRecipeManager()
                .byKey(id("wood_barrier")).orElseThrow();
        ItemStack result = recipe.assemble(grid, level.registryAccess());
        helper.assertTrue(recipe.matches(grid, level) && result.is(barrier.asItem()) && result.getCount() == 8,
                "wood barrier recipe -> " + result);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "final1")
    public static void final1NoDropAndSelfDropBlocks(GameTestHelper helper) {
        for (String name : List.of("dungeon_spawner", "meteor_spawner")) {
            List<ItemStack> drops = Block.getDrops(block(name).defaultBlockState(), helper.getLevel(),
                    helper.absolutePos(BlockPos.ZERO), null);
            helper.assertTrue(drops.isEmpty(), name + " drops nothing: " + drops);
        }
        for (String name : List.of("event_tester", "obj_tester", "wood_barrier")) {
            List<ItemStack> drops = Block.getDrops(block(name).defaultBlockState(), helper.getLevel(),
                    helper.absolutePos(BlockPos.ZERO), null);
            helper.assertTrue(drops.size() == 1 && drops.get(0).is(block(name).asItem()) && drops.get(0).getCount() == 1,
                    name + " drops itself: " + drops);
        }
        helper.succeed();
    }
}
