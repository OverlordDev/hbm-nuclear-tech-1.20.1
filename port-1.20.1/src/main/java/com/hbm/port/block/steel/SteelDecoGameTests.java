package com.hbm.port.block.steel;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.shredder.ShredderRecipe;
import com.hbm.port.material.tool.special.SpecialToolType;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SteelDecoGameTests {
    private static final BlockPos P = new BlockPos(2, 2, 2);
    private static final List<String> FRAMES = List.of("steel_scaffold", "steel_scaffold_red", "steel_scaffold_white", "steel_scaffold_yellow");

    private static ResourceLocation id(String name) { return new ResourceLocation(HbmPort.MOD_ID, name); }
    private static Block block(String name) { return ForgeRegistries.BLOCKS.getValue(id(name)); }

    private static void check(GameTestHelper h, String name, float strength, float resistance) {
        Block b = block(name);
        h.assertTrue(b != null && b.asItem() instanceof BlockItem bi && bi.getBlock() == b
                && b.asItem() == ForgeRegistries.ITEMS.getValue(id(name)), name + " registration");
        BlockState state = b.defaultBlockState();
        BlockPos pos = h.absolutePos(P);
        h.assertTrue(state.getDestroySpeed(h.getLevel(), pos) == strength && b.getExplosionResistance() == resistance, name + " strength");
        h.assertTrue(!state.canOcclude() && state.getLightEmission() == 0 && state.requiresCorrectToolForDrops()
                && state.is(TagKey.create(Registries.BLOCK, id("steel1_mineable"))), name + " light/tool");
        SoundType sound = state.getSoundType();
        if (name.equals("steel_grate_wide")) {
            h.assertTrue(sound.getStepSound() == HbmSounds.get("step.metalBlock") && sound.getVolume() == 0.5F
                    && sound.getPitch() == 1F, "grate sound");
        } else h.assertTrue(sound == SoundType.STONE, name + " default sound");
        List<ItemStack> drops = Block.getDrops(state, h.getLevel(), pos, null, null, new ItemStack(Items.IRON_PICKAXE));
        h.assertTrue(drops.size() == 1 && drops.get(0).is(b.asItem()) && drops.get(0).getCount() == 1, name + " self drop");
    }

    private static BlockState placed(GameTestHelper h, String name, Direction face, float yaw, double y, boolean sneak) {
        Player player = h.makeMockPlayer();
        player.setYRot(yaw);
        player.setShiftKeyDown(sneak);
        BlockPos pos = h.absolutePos(P);
        BlockHitResult hit = new BlockHitResult(Vec3.atLowerCornerOf(pos).add(0.5, y, 0.5), face, pos.relative(face.getOpposite()), false);
        return block(name).getStateForPlacement(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(block(name)), hit));
    }

    private static AABB bounds(GameTestHelper h, BlockState state) {
        return state.getCollisionShape(h.getLevel(), h.absolutePos(P)).bounds();
    }

    @GameTest(template = "empty")
    public static void steelPanelRotation(GameTestHelper h) {
        check(h, "steel_wall", 5, 15);
        BlockState wall = placed(h, "steel_wall", Direction.UP, 0, 0, false);
        h.assertTrue(bounds(h, wall).equals(new AABB(0, 0, 0, 1, 1, 0.125)), "south placement");
        h.setBlock(P, wall);
        Player player = h.makeMockPlayer();
        for (boolean sneak : List.of(false, true)) {
            player.setShiftKeyDown(sneak);
            ((DecoBlock) wall.getBlock()).onToolUse(h.getLevel(), player, h.absolutePos(P), Direction.UP, 0, 0, 0, SpecialToolType.SCREWDRIVER);
            h.assertTrue(h.getBlockState(P).getValue(DecoBlock.FACING) == (sneak ? Direction.SOUTH : Direction.WEST), "screwdriver direction");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void steelCornerOutlineAndCollision(GameTestHelper h) {
        check(h, "steel_corner", 15, 15);
        BlockState state = placed(h, "steel_corner", Direction.UP, 0, 0, false);
        var shape = state.getCollisionShape(h.getLevel(), h.absolutePos(P));
        h.assertTrue(state.getShape(h.getLevel(), h.absolutePos(P)).toAabbs().equals(List.of(new AABB(0, 0, 0, 1, 1, 1))), "full selection");
        h.assertTrue(shape.toAabbs().size() == 3 && shape.toAabbs().stream().noneMatch(b -> b.contains(0.5, 0.5, 0.5))
                && shape.toAabbs().stream().anyMatch(b -> b.contains(0.8, 0.5, 0.2)), "corner cap and hollow center");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void steelRoofHeight(GameTestHelper h) {
        check(h, "steel_roof", 5, 15);
        h.assertTrue(bounds(h, block("steel_roof").defaultBlockState()).equals(new AABB(0, 0, 0, 1, 0.0625, 1)), "roof height");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void steelPoleFacing(GameTestHelper h) {
        check(h, "steel_poles", 5, 15);
        BlockState state = placed(h, "steel_poles", Direction.UP, 90, 0, false);
        h.assertTrue(state.getValue(DecoBlock.FACING) == Direction.EAST && bounds(h, state).equals(new AABB(0, 0, 0, 1, 1, 1)), "pole yaw and collision");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void steelScaffoldSuspended(GameTestHelper h) {
        for (String name : FRAMES) {
            check(h, name, 5, 15);
            for (Direction face : Direction.values()) {
                BlockState state = placed(h, name, face, 0, 0, false);
                int frame = face.getAxis() == Direction.Axis.Y ? 0 : face.getAxis() == Direction.Axis.Z ? 1 : 3;
                h.assertTrue(state.getValue(SteelScaffoldBlock.FRAME) == frame, "placement " + face);
                h.assertTrue(bounds(h, state).equals(frame == 0 ? new AABB(0, 0, 0.125, 1, 1, 0.875)
                        : new AABB(0, 0.125, 0, 1, 0.875, 1)), "scaffold bounds");
            }
        }
        BlockState state = placed(h, "steel_scaffold", Direction.UP, 90, 0, false);
        h.assertTrue(bounds(h, state).equals(new AABB(0.125, 0, 0, 0.875, 1, 1)), "sideways frame");
        h.setBlock(P.below(), Blocks.STONE);
        h.setBlock(P, state);
        h.setBlock(P.below(), Blocks.AIR);
        h.assertTrue(!state.is(BlockTags.CLIMBABLE) && state.canSurvive(h.getLevel(), h.absolutePos(P)), "unsupported rigid frame");
        h.runAfterDelay(6, () -> {
            h.assertTrue(h.getBlockState(P) == state, "frame fell");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void steelGrateWalkingAndItems(GameTestHelper h) {
        check(h, "steel_grate_wide", 2, 5);
        var level = h.getLevel();
        BlockPos pos = h.absolutePos(P);
        for (int i = 0; i < 8; i++) {
            BlockState layer = placed(h, "steel_grate_wide", Direction.WEST, 0, i / 8.0, false);
            h.assertTrue(bounds(h, layer).minY == i / 8.0 && bounds(h, layer).maxY == (i + 1) * 0.125F - 0.001F, "layer " + i);
            h.assertTrue(layer.isFaceSturdy(level, pos, Direction.UP) == (i == 7)
                    && layer.isFaceSturdy(level, pos, Direction.DOWN) == (i == 0), "grate support " + i);
        }
        BlockState state = block("steel_grate_wide").defaultBlockState();
        h.assertTrue(!state.getCollisionShape(level, pos, CollisionContext.of(h.makeMockPlayer())).isEmpty(), "player needs footing");
        for (var entity : List.of(new ItemEntity(level, 0, 0, 0, new ItemStack(Items.APPLE)), new ExperienceOrb(level, 0, 0, 0, 1))) {
            entity.setPos(Vec3.atLowerCornerOf(pos).add(0.5, 0.25, 0.5));
            h.assertTrue(state.getCollisionShape(level, pos, CollisionContext.of(entity)).isEmpty(), "item or XP blocked");
            state.entityInside(level, pos, entity);
            h.assertTrue(entity.getY() == pos.getY() + 0.125 && entity.getDeltaMovement().equals(new Vec3(0, -0.25, 0)), "drop impulse");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void steelGrateRecess(GameTestHelper h) {
        h.setBlock(P.below(), Blocks.STONE_SLAB);
        BlockState state = placed(h, "steel_grate_wide", Direction.UP, 0, 0, true);
        h.assertTrue(bounds(h, state).minY == -0.125, "sneak recess");
        h.setBlock(P, state);
        h.setBlock(P.below(), Blocks.STONE);
        h.assertTrue(h.getBlockState(P).isAir(), "blocked grate must break");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void steelFenceJoins(GameTestHelper h) {
        check(h, "fence_metal", 15, 0.25F);
        check(h, "fence_metal_post", 15, 0.25F);
        h.setBlock(P, block("fence_metal"));
        h.assertTrue(bounds(h, h.getBlockState(P)).equals(new AABB(0.375, 0, 0.375, 0.625, 1, 0.625)), "isolated post");
        h.setBlock(P.north(), block("fence_metal_post"));
        h.setBlock(P.east(), Blocks.STONE);
        h.setBlock(P.west(), Blocks.GLASS);
        h.setBlock(P.south(), Blocks.OAK_FENCE_GATE);
        BlockState state = h.getBlockState(P);
        h.assertTrue(bounds(h, state).equals(new AABB(0.375, 0, 0, 1, 1, 1)), "connections");
        h.assertTrue(state.getCollisionShape(h.getLevel(), h.absolutePos(P)).toAabbs().stream().noneMatch(b -> b.contains(0.9, 0.5, 0.9)), "open corners");
        h.succeed();
    }

    private static void craft(GameTestHelper h, String recipe, String result, int count, String pattern, String material, String second) {
        var menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        var grid = new TransientCraftingContainer(menu, 3, 3);
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c == ' ') continue;
            ResourceLocation key = c == 'S' ? id(material) : new ResourceLocation(c == 'B' ? "iron_bars" : second);
            grid.setItem(i, new ItemStack(ForgeRegistries.ITEMS.getValue(key)));
        }
        var value = h.getLevel().getRecipeManager().byKey(id(recipe)).orElseThrow();
        h.assertTrue(value instanceof CraftingRecipe cr && cr.matches(grid, h.getLevel()), recipe + " ingredients");
        ItemStack out = ((CraftingRecipe) value).assemble(grid, h.getLevel().registryAccess());
        h.assertTrue(out.is(block(result).asItem()) && out.getCount() == count, recipe + " result");
    }

    @GameTest(template = "empty")
    public static void steelDecoCrafting(GameTestHelper h) {
        craft(h, "steel_wall", "steel_wall", 4, "SSSSSS", "ingot_steel", null);
        craft(h, "steel_corner", "steel_corner", 1, "S   S", "steel_wall", null);
        craft(h, "steel_roof", "steel_roof", 2, "SSS", "ingot_steel", null);
        craft(h, "steel_poles", "steel_poles", 16, "S SSSSS S", "ingot_steel", null);
        craft(h, "steel_scaffold", "steel_scaffold", 8, "SSS S SSS", "ingot_steel", null);
        craft(h, "steel_beam_from_scaffold", "steel_beam", 8, "S  S  S", "steel_scaffold", null);
        craft(h, "steel_grate_wide", "steel_grate_wide", 4, "SS", "steel_grate", null);
        craft(h, "steel_grate_from_wide", "steel_grate", 1, "SS", "steel_grate_wide", null);
        craft(h, "fence_metal", "fence_metal", 6, "BIBBIB", null, "iron_ingot");
        craft(h, "fence_metal_post", "fence_metal_post", 1, "S", "fence_metal", null);
        craft(h, "fence_metal_from_post", "fence_metal", 1, "S", "fence_metal_post", null);
        for (int i = 0; i < 4; i++) {
            String dye = List.of("gray", "red", "white", "yellow").get(i);
            craft(h, "steel_scaffold_" + dye, FRAMES.get(i), 8, "SSSSDSSSS", "steel_scaffold_red", dye + "_dye");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void steelDecoShredding(GameTestHelper h) {
        for (String name : List.of("steel_poles", "steel_roof", "steel_corner", "steel_wall", "steel_scaffold",
                "steel_scaffold_red", "steel_scaffold_white", "steel_scaffold_yellow")) {
            var recipe = (ShredderRecipe) h.getLevel().getRecipeManager().byKey(id("shredder/" + name)).orElseThrow();
            int count = switch (name) {
                case "steel_poles" -> 2;
                case "steel_corner" -> 18;
                case "steel_roof", "steel_wall" -> 9;
                default -> 4;
            };
            ItemStack out = recipe.copyOutputs()[0];
            h.assertTrue(recipe.input().test(new ItemStack(block(name))) && out.getCount() == count
                    && out.is(ForgeRegistries.ITEMS.getValue(id("powder_steel_tiny"))), name + " recycling");
        }
        h.succeed();
    }
}
