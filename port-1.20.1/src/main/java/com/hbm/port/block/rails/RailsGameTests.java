package com.hbm.port.block.rails;

import com.hbm.port.HbmPort;
import com.hbm.port.block.rails.IRailNTM.MoveContext;
import com.hbm.port.block.rails.IRailNTM.RailContext;
import com.hbm.port.block.rails.IRailNTM.RailCheckType;
import com.hbm.port.block.rails.IRailNTM.TrackGauge;
import com.hbm.port.block.rails.RailDummyBlock.DummyCell;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Contract tests for the 15 original rail blocks. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RailsGameTests {
    private static final double EPS = 2.0E-4D;
    private static final String[] ALL_IDS = {
            "rail_booster", "rail_highspeed", "rail_large_buffer", "rail_large_curve", "rail_large_curve_7",
            "rail_large_curve_9", "rail_large_ramp", "rail_large_straight", "rail_large_straight_short",
            "rail_large_switch", "rail_large_switch_flipped", "rail_narrow", "rail_narrow_curve",
            "rail_narrow_straight", "rail_wood"
    };
    private static final int[][] BASE_CELLS = {
            {1, 0, 0}, {0, 1, 1}, {1, 1, 1}, {1, 2, 1}, {2, 1, 0}, {2, 2, 0}, {3, 1, 0},
            {3, 2, 0}, {2, 3, 1}, {3, 3, 1}, {4, 3, 0}, {3, 4, 1}, {4, 4, 1}
    };
    private static final int[][] WIDE7_CELLS = {
            {1, 0, 0}, {2, 0, 0}, {0, 1, 1}, {1, 1, 1}, {2, 1, 1}, {3, 1, 0}, {4, 1, 0},
            {2, 2, 1}, {3, 2, 0}, {4, 2, 0}, {5, 2, 0}, {3, 3, 1}, {4, 3, 0}, {5, 3, 0},
            {4, 4, 1}, {5, 4, 0}, {6, 4, 0}, {5, 5, 1}, {5, 6, 1}, {6, 5, 1}, {6, 6, 1}
    };
    private static final int[][] WIDE9_CELLS = {
            {1, 0, 0}, {2, 0, 0}, {0, 1, 1}, {1, 1, 0}, {2, 1, 0}, {3, 1, 0}, {4, 1, 0},
            {2, 2, 1}, {3, 2, 1}, {4, 2, 1}, {5, 2, 0}, {4, 3, 1}, {5, 3, 1}, {5, 4, 1},
            {6, 3, 0}, {6, 4, 0}, {7, 4, 0}, {6, 5, 1}, {7, 5, 1}, {6, 6, 1}, {7, 6, 1},
            {7, 7, 1}, {7, 8, 1}, {8, 6, 0}, {8, 7, 0}, {8, 8, 0}
    };

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, name);
    }

    private static Block block(String name) {
        return ForgeRegistries.BLOCKS.getValue(id(name));
    }

    private static BlockState state(String name) {
        return block(name).defaultBlockState();
    }

    private static void near(GameTestHelper h, double actual, double expected, String what) {
        h.assertTrue(Math.abs(actual - expected) <= EPS, what + " expected " + expected + " got " + actual);
    }

    private static void nearVec(GameTestHelper h, RailVec3 v, double x, double y, double z, String what) {
        near(h, v.x, x, what + ".x");
        near(h, v.y, y, what + ".y");
        near(h, v.z, z, what + ".z");
    }

    private static void nearPos(GameTestHelper h, BlockPos actual, int x, int y, int z, String what) {
        h.assertTrue(actual != null && actual.getX() == x && actual.getY() == y && actual.getZ() == z,
                what + " expected (" + x + "," + y + "," + z + ") got " + actual);
    }

    @GameTest(template = "empty", batch = "rails1")
    public static void registrationsHardnessDropsAndTags(GameTestHelper h) {
        BlockPos p = h.absolutePos(new BlockPos(1, 1, 1));
        for (String name : ALL_IDS) {
            Block b = block(name);
            BlockState s = state(name);
            if (b == null || b == Blocks.AIR) {
                h.fail(name + " missing"); return;
            }
            if (!id(name).equals(ForgeRegistries.BLOCKS.getKey(b)) || b.asItem() == null
                    || !(b.asItem() instanceof BlockItem bi) || bi.getBlock() != b
                    || !id(name).equals(ForgeRegistries.ITEMS.getKey(b.asItem()))) {
                h.fail(name + " registration/item"); return;
            }
            if (s.getDestroySpeed(h.getLevel(), p) != 5.0F || b.getExplosionResistance() != 10.0F
                    || s.getSoundType() != SoundType.STONE || s.requiresCorrectToolForDrops()) {
                h.fail(name + " hardness/resistance/sound/tool"); return;
            }
            boolean wood = name.equals("rail_wood");
            // Vanilla minecraft:mineable/pickaxe includes #minecraft:rails, so all four generic rails
            // and (via rails1_mineable) all dummy rails are pickaxe-mineable; wood is also axe-mineable.
            if (!s.is(BlockTags.MINEABLE_WITH_PICKAXE) || s.is(BlockTags.MINEABLE_WITH_AXE) != wood) {
                h.fail(name + " vanilla mineable tag pick=" + s.is(BlockTags.MINEABLE_WITH_PICKAXE)
                        + " axe=" + s.is(BlockTags.MINEABLE_WITH_AXE)); return;
            }
            var drops = Block.getDrops(s, h.getLevel(), p, null);
            if (drops.size() != 1 || !drops.get(0).is(b.asItem()) || drops.get(0).getCount() != 1) {
                h.fail(name + " loot table"); return;
            }
        }
        var pickTag = net.minecraft.tags.BlockTags.create(id("rails1_mineable"));
        var axeTag = net.minecraft.tags.BlockTags.create(id("rails1_axe"));
        for (String name : ALL_IDS) if (!state(name).is(pickTag)) { h.fail(name + " in rails1_mineable"); return; }
        if (!state("rail_wood").is(axeTag)) { h.fail("rail_wood axe tag"); return; }
        for (String name : new String[]{"rail_wood", "rail_narrow", "rail_highspeed", "rail_booster"}) {
            if (!state(name).is(BlockTags.RAILS)) { h.fail(name + " not in minecraft:rails"); return; }
        }
        for (String name : new String[]{"rail_large_straight", "rail_narrow_curve"}) {
            if (state(name).is(BlockTags.RAILS)) { h.fail(name + " must not be a vanilla minecart rail"); return; }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "rails1")
    public static void genericRailSpeedsFlexibilityAndTooltips(GameTestHelper h) {
        RailGenericBlock wood = (RailGenericBlock) RailsRegistration.RAIL_WOOD.get();
        RailGenericBlock narrow = (RailGenericBlock) RailsRegistration.RAIL_NARROW.get();
        RailGenericBlock fast = (RailGenericBlock) RailsRegistration.RAIL_HIGHSPEED.get();
        RailGenericBlock boost = (RailGenericBlock) RailsRegistration.RAIL_BOOSTER.get();
        if (wood.maxSpeed != 0.2F || !wood.flexible || !wood.slopable || wood.booster
                || narrow.maxSpeed != 0.4F || !narrow.flexible || narrow.booster
                || fast.maxSpeed != 1.0F || fast.flexible || !fast.slopable || fast.booster
                || boost.maxSpeed != 1.0F || boost.flexible || !boost.booster || RailGenericBlock.BASE_SPEED != 0.4F) {
            h.fail("generic rail field values"); return;
        }
        for (String name : new String[]{"rail_wood", "rail_narrow", "rail_highspeed", "rail_booster"}) {
            BlockState s = state(name);
            RailGenericBlock b = (RailGenericBlock) s.getBlock();
            BlockPos p = h.absolutePos(new BlockPos(1, 1, 1));
            if (!b.isFlexibleRail(s, h.getLevel(), p) || !b.canMakeSlopes(s, h.getLevel(), p)) {
                h.fail(name + " rail hooks"); return;
            }
        }
        Player player = h.makeMockPlayer();
        List<Component> woodTip = new ItemStack(wood).getTooltipLines(player, TooltipFlag.NORMAL);
        h.assertTrue(woodTip.size() == 2 && woodTip.get(1).getString().equals("Speed: 50%")
                && ChatFormatting.RED.getColor().equals(((net.minecraft.network.chat.TextColor) woodTip.get(1).getStyle().getColor()).getValue()),
                "rail_wood tooltip");
        List<Component> narrowTip = new ItemStack(narrow).getTooltipLines(player, TooltipFlag.NORMAL);
        h.assertTrue(narrowTip.size() == 1, "rail_narrow tooltip empty");
        for (RailGenericBlock b : new RailGenericBlock[]{fast, boost}) {
            List<Component> tip = new ItemStack(b).getTooltipLines(player, TooltipFlag.NORMAL);
            h.assertTrue(tip.size() == 3 && tip.get(1).getString().equals("Speed: 250%")
                    && tip.get(2).getString().equals("Cannot be used for turns!"), "fast rail tooltip");
            h.assertTrue(ChatFormatting.BLUE.getColor().equals(((net.minecraft.network.chat.TextColor) tip.get(1).getStyle().getColor()).getValue())
                    && ChatFormatting.RED.getColor().equals(((net.minecraft.network.chat.TextColor) tip.get(2).getStyle().getColor()).getValue()),
                    "fast rail tooltip colors");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "rails1")
    public static void genericRailsMinecartPhysicsAndShapes(GameTestHelper h) {
        var level = h.getLevel();
        for (int x = 0; x <= 2; x++) for (int z = 0; z <= 2; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        BlockPos pos = h.absolutePos(new BlockPos(1, 1, 1));
        BlockPos north = h.absolutePos(new BlockPos(1, 1, 0));
        BlockPos east = h.absolutePos(new BlockPos(2, 1, 1));
        level.setBlockAndUpdate(pos, state("rail_highspeed"));
        level.setBlockAndUpdate(north, state("rail_highspeed"));
        level.setBlockAndUpdate(east, state("rail_highspeed"));
        h.assertTrue(level.getBlockState(pos).getValue(RailGenericBlock.SHAPE) == RailShape.NORTH_EAST,
                "high speed curve shape " + level.getBlockState(pos).getValue(RailGenericBlock.SHAPE));
        level.setBlockAndUpdate(east, Blocks.AIR.defaultBlockState());
        h.assertTrue(level.getBlockState(pos).getValue(RailGenericBlock.SHAPE) == RailShape.NORTH_SOUTH, "straight shape");
        h.setBlock(new BlockPos(1, 1, 0), state("rail_highspeed"));

        AbstractMinecart cart = EntityType.MINECART.create(level);
        if (cart == null) { h.fail("minecart create"); return; }
        cart.setPos(pos.getX() + 0.5D, pos.getY() + 0.1D, pos.getZ() + 0.5D);
        level.addFreshEntity(cart);
        Object[][] speeds = {{"rail_wood", 0.2D}, {"rail_narrow", 0.4D}, {"rail_highspeed", 1.0D}, {"rail_booster", 1.0D}};
        for (Object[] row : speeds) {
            level.setBlockAndUpdate(pos, state((String) row[0]));
            cart.setPos(pos.getX() + 0.5D, pos.getY() + 0.1D, pos.getZ() + 0.5D);
            double max = cart.getMaxSpeedWithRail();
            h.assertTrue(Math.abs(max - (double) row[1]) < 1.0E-6D, row[0] + " minecart max speed " + max);
        }
        cart.setDeltaMovement(0.2D, 0.01D, 0.3D);
        RailGenericBlock boosterBlock = (RailGenericBlock) block("rail_booster");
        boosterBlock.onMinecartPass(state("rail_booster"), level, pos, cart);
        Vec3 moved = cart.getDeltaMovement();
        h.assertTrue(moved.x == 0.2D * 1.15F && moved.y == 0.01D * 1.15F && moved.z == 0.3D * 1.15F, "booster 1.15x");
        Vec3 before = cart.getDeltaMovement();
        ((RailGenericBlock) block("rail_highspeed")).onMinecartPass(state("rail_highspeed"), level, pos, cart);
        h.assertTrue(cart.getDeltaMovement().equals(before), "non-booster no-op");
        cart.discard();
        h.succeed();
    }

    private static void craft(GameTestHelper h, String name, int count, String pattern, String... inputs) {
        var menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        var grid = new TransientCraftingContainer(menu, 3, 3);
        Map<Character, Integer> letters = new java.util.HashMap<>();
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c == ' ') continue;
            int inputIndex = letters.computeIfAbsent(c, key -> letters.size());
            String input = inputs[inputIndex];
            Item item = ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(input));
            if (item == null) { h.fail(name + " missing ingredient " + input); return; }
            grid.setItem(i, new ItemStack(item));
        }
        CraftingRecipe recipe = (CraftingRecipe) h.getLevel().getRecipeManager().byKey(id(name)).orElseThrow();
        ItemStack out = recipe.assemble(grid, h.getLevel().registryAccess());
        h.assertTrue(recipe.matches(grid, h.getLevel()) && out.is(block(name).asItem()) && out.getCount() == count,
                name + " recipe " + out);
    }

    @GameTest(template = "empty", batch = "rails1")
    public static void genericRailRecipes(GameTestHelper h) {
        craft(h, "rail_wood", 16, "S S" + "SRS" + "S S", "minecraft:stick", "hbm:plant_item_rope");
        craft(h, "rail_narrow", 64, "S S" + "S S" + "S S", "hbm:steel_beam");
        craft(h, "rail_highspeed", 16, "S S" + "SIS" + "S S", "hbm:ingot_steel", "hbm:plate_iron");
        craft(h, "rail_booster", 6, "S S" + "CIC" + "SRS", "hbm:ingot_steel", "hbm:coil_copper", "hbm:plate_iron", "hbm:ingot_red_copper");
        for (String name : new String[]{"rail_large_straight", "rail_large_straight_short", "rail_large_buffer",
                "rail_large_curve", "rail_large_curve_7", "rail_large_curve_9", "rail_large_ramp",
                "rail_large_switch", "rail_large_switch_flipped"}) {
            h.assertTrue(h.getLevel().getRecipeManager().byKey(id(name)).isEmpty(), name + " must have no recipe");
        }
        h.succeed();
    }

    // ---- independent test-side layouts (copied from the 1.7.10 formulas) ----
    private static int[] rotate(int[] dim, Direction dir) {
        if (dir == Direction.SOUTH) return dim;
        if (dir == Direction.NORTH) return new int[] {dim[0], dim[1], dim[3], dim[2], dim[5], dim[4]};
        if (dir == Direction.EAST) return new int[] {dim[0], dim[1], dim[5], dim[4], dim[2], dim[3]};
        if (dir == Direction.WEST) return new int[] {dim[0], dim[1], dim[4], dim[5], dim[3], dim[2]};
        return dim;
    }

    private static void addBox(Map<BlockPos, Direction> map, BlockPos core, int[] dims, Direction dir) {
        int[] rot = rotate(dims, dir);
        for (int a = core.getX() - rot[4]; a <= core.getX() + rot[5]; a++) {
            for (int b = core.getY() - rot[1]; b <= core.getY() + rot[0]; b++) {
                for (int c = core.getZ() - rot[2]; c <= core.getZ() + rot[3]; c++) {
                    if (a == core.getX() && b == core.getY() && c == core.getZ()) continue;
                    Direction meta;
                    if (b < core.getY()) meta = Direction.DOWN;
                    else if (b > core.getY()) meta = Direction.UP;
                    else if (a < core.getX()) meta = Direction.WEST;
                    else if (a > core.getX()) meta = Direction.EAST;
                    else if (c < core.getZ()) meta = Direction.NORTH;
                    else meta = Direction.SOUTH;
                    map.put(new BlockPos(a, b, c), meta);
                }
            }
        }
    }

    private static BlockPos branch(BlockPos placed, Direction d, Direction r, int alongD, int alongR) {
        return placed.offset(d.getStepX() * alongD + r.getStepX() * alongR, 0,
                d.getStepZ() * alongD + r.getStepZ() * alongR);
    }

    private static Map<BlockPos, Direction> expectedCells(RailDummyBlock block, BlockPos core, Direction dir) {
        Map<BlockPos, Direction> map = new LinkedHashMap<>();
        map.put(core, dir);
        if (block instanceof RailStandardCurveBase) {
            int[][] table = block instanceof RailStandardCurveWide7 ? WIDE7_CELLS
                    : block instanceof RailStandardCurveWide9 ? WIDE9_CELLS : BASE_CELLS;
            Direction d = dir.getOpposite();
            Direction r = dir.getClockWise();
            for (int[] def : table) {
                map.put(core.offset(d.getStepX() * def[0] + r.getStepX() * def[1], 0,
                        d.getStepZ() * def[0] + r.getStepZ() * def[1]), def[2] == 0 ? d : r);
            }
            return map;
        }
        if (block instanceof RailStandardRamp) {
            addBox(map, core, new int[] {0, 0, 2, 2, 1, 0}, dir);
            addBox(map, core, new int[] {1, -1, 2, 2, 1, 0}, dir);
            return map;
        }
        if (block instanceof RailWaypointBlock) {
            addBox(map, core, new int[] {0, 0, 7, 7, 1, 0}, dir);
            BlockPos placed = core.relative(dir, 7);
            Direction d = dir.getOpposite();
            boolean flipped = block instanceof RailStandardSwitchFlipped;
            Direction r = flipped ? dir.getCounterClockWise() : dir.getClockWise();
            for (int i = 0; i < 4; i++) map.put(branch(placed, d, r, 2 + i, flipped ? 1 : 2), r);
            for (int i = 0; i < 2; i++) map.put(branch(placed, d, r, 4 + i, flipped ? 2 : 3), r);
            map.put(branch(placed, d, r, 5, flipped ? 3 : 4), r);
            for (int j = 0; j < 2; j++) for (int i = 0; i < 2; i++)
                map.put(branch(placed, d, r, 6 + j, (flipped ? 2 : 3) + i), d);
            map.put(branch(placed, d, r, 7, flipped ? 4 : 5), r);
            for (int j = 0; j < 7; j++) for (int i = 0; i < 2; i++)
                map.put(branch(placed, d, r, 8 + j, (flipped ? 3 : 4) + i), d);
            return map;
        }
        if (block instanceof RailNarrowStraight) {
            addBox(map, core, new int[] {0, 0, 2, 2, 0, 0}, dir);
        } else if (block instanceof RailNarrowCurve) {
            addBox(map, core, new int[] {0, 0, 4, 0, 4, 0}, dir);
        } else if (block instanceof RailStandardStraightShort) {
            addBox(map, core, new int[] {0, 0, 0, 0, 1, 0}, dir);
        } else {
            addBox(map, core, new int[] {0, 0, 2, 2, 1, 0}, dir);
        }
        return map;
    }

    private static void assertStructure(GameTestHelper h, RailDummyBlock block, Map<BlockPos, Direction> expected, String label) {
        BlockPos origin = h.absolutePos(BlockPos.ZERO);
        Map<BlockPos, Direction> actual = new LinkedHashMap<>();
        for (int x = 0; x <= 16; x++) for (int y = 1; y <= 2; y++) for (int z = 0; z <= 16; z++) {
            BlockPos p = origin.offset(x, y, z);
            BlockState s = h.getLevel().getBlockState(p);
            if (s.getBlock() != block) continue;
            actual.put(p, s.getValue(RailDummyBlock.FACING));
        }
        if (!actual.keySet().equals(expected.keySet())) {
            Set<BlockPos> missing = new HashSet<>(expected.keySet());
            missing.removeAll(actual.keySet());
            Set<BlockPos> extra = new HashSet<>(actual.keySet());
            extra.removeAll(expected.keySet());
            h.fail(label + " footprint mismatch expected " + expected.size() + " got " + actual.size()
                    + " missing " + missing + " extra " + extra);
            return;
        }
        for (BlockPos p : expected.keySet()) {
            BlockState s = h.getLevel().getBlockState(p);
            if (s.getValue(RailDummyBlock.FACING) != expected.get(p)) {
                h.fail(label + " facing at " + p + " expected " + expected.get(p) + " got " + s.getValue(RailDummyBlock.FACING));
                return;
            }
        }
        BlockPos core = null;
        for (BlockPos p : expected.keySet()) {
            if (!h.getLevel().getBlockState(p).getValue(RailDummyBlock.PART)) {
                if (core != null) { h.fail(label + " multiple cores"); return; }
                core = p;
            }
        }
        if (core == null) { h.fail(label + " no core"); return; }
        for (BlockPos p : expected.keySet()) {
            boolean part = !p.equals(core);
            if (h.getLevel().getBlockState(p).getValue(RailDummyBlock.PART) != part) {
                h.fail(label + " part flag at " + p); return;
            }
        }
    }

    private static void assertAir(GameTestHelper h, Set<BlockPos> positions, String label) {
        for (BlockPos p : positions) if (!h.getLevel().getBlockState(p).isAir()) {
            h.fail(label + " cell not air at " + p + " -> " + h.getLevel().getBlockState(p)); return;
        }
    }

    private static Player placeItem(GameTestHelper h, Block block, BlockPos placedAbs, float yaw, boolean creative) {
        Player player = h.makeMockPlayer();
        player.setYRot(yaw);
        player.getAbilities().instabuild = creative;
        ItemStack stack = new ItemStack(block.asItem());
        BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(placedAbs), Direction.UP, placedAbs, false));
        ((BlockItem) stack.getItem()).place(context);
        return player;
    }

    private static void destroyCore(GameTestHelper h, BlockPos coreAbs) {
        h.getLevel().setBlock(coreAbs, Blocks.AIR.defaultBlockState(), 3);
    }

    @GameTest(template = "oil_layout", batch = "rails1")
    public static void dummyRailFootprints(GameTestHelper h) {
        BlockPos core = h.absolutePos(new BlockPos(8, 1, 8));
        Direction dir = Direction.SOUTH;
        Object[][] cases = {
                {RailsRegistration.RAIL_LARGE_STRAIGHT, 10}, {RailsRegistration.RAIL_LARGE_STRAIGHT_SHORT, 2},
                {RailsRegistration.RAIL_LARGE_BUFFER, 10}, {RailsRegistration.RAIL_LARGE_RAMP, 20},
                {RailsRegistration.RAIL_LARGE_CURVE, 14}, {RailsRegistration.RAIL_LARGE_CURVE_7, 22},
                {RailsRegistration.RAIL_LARGE_CURVE_9, 27}, {RailsRegistration.RAIL_LARGE_SWITCH, 56},
                {RailsRegistration.RAIL_LARGE_SWITCH_FLIPPED, 56}, {RailsRegistration.RAIL_NARROW_STRAIGHT, 5},
                {RailsRegistration.RAIL_NARROW_CURVE, 25}
        };
        for (Object[] row : cases) {
            @SuppressWarnings("unchecked")
            RegistryObject<Block> reg = (RegistryObject<Block>) row[0];
            RailDummyBlock block = (RailDummyBlock) reg.get();
            int size = (Integer) row[1];
            Map<BlockPos, Direction> expected = expectedCells(block, core, dir);
            if (expected.size() != size) { h.fail(reg.getId() + " test table size " + expected.size()); return; }
            BlockPos placed = core.relative(dir, block.placementOffset());
            placeItem(h, block, placed, 180.0F, false);
            assertStructure(h, block, expected, reg.getId().toString());
            if (block instanceof RailWaypointBlock && !(h.getLevel().getBlockEntity(core) instanceof RailCoreBlockEntity)) {
                h.fail(reg.getId() + " core block entity missing"); return;
            }
            destroyCore(h, core);
            assertAir(h, expected.keySet(), reg.getId() + " break");
        }
        // placement yaw mapping on the 1m straight (offset 0)
        RailDummyBlock shortRail = (RailDummyBlock) RailsRegistration.RAIL_LARGE_STRAIGHT_SHORT.get();
        float[] yaws = {0.0F, 90.0F, 180.0F, 270.0F};
        Direction[] dirs = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        for (int i = 0; i < yaws.length; i++) {
            placeItem(h, shortRail, core, yaws[i], false);
            Map<BlockPos, Direction> expected = expectedCells(shortRail, core, dirs[i]);
            assertStructure(h, shortRail, expected, "yaw " + yaws[i]);
            destroyCore(h, core);
            assertAir(h, expected.keySet(), "yaw cleanup");
        }
        h.succeed();
    }

    @GameTest(template = "oil_layout", batch = "rails1")
    public static void dummyPlacementBlockedRefundAndOriginalQuirks(GameTestHelper h) {
        BlockPos origin = h.absolutePos(BlockPos.ZERO);
        BlockPos core = origin.offset(8, 1, 8);
        Direction dir = Direction.SOUTH;
        RailStandardStraight straight = (RailStandardStraight) RailsRegistration.RAIL_LARGE_STRAIGHT.get();
        BlockPos placed = core.relative(dir, 2);
        BlockPos obstacle = origin.offset(7, 1, 6);
        h.setBlock(new BlockPos(7, 1, 6), Blocks.STONE);
        Player failed = placeItem(h, straight, placed, 180.0F, false);
        h.assertTrue(h.getLevel().getBlockState(placed).isAir() && failed.getInventory().countItem(straight.asItem()) == 1,
                "straight blocked refund");
        h.assertTrue(h.getLevel().getBlockState(obstacle).is(Blocks.STONE), "obstacle untouched");
        Player creative = placeItem(h, straight, placed, 180.0F, true);
        h.assertTrue(creative.getInventory().countItem(straight.asItem()) == 0, "creative no refund");
        h.setBlock(new BlockPos(7, 1, 6), Blocks.AIR);
        placeItem(h, straight, placed, 180.0F, false);
        Map<BlockPos, Direction> expStraight = expectedCells(straight, core, dir);
        assertStructure(h, straight, expStraight, "straight success");
        destroyCore(h, core);
        assertAir(h, expStraight.keySet(), "straight cleanup");

        // Original wide7 quirk: the 5m 13-cell table is checked, 21 cells are filled.
        RailStandardCurveWide7 wide7 = (RailStandardCurveWide7) RailsRegistration.RAIL_LARGE_CURVE_7.get();
        BlockPos outerOnly = origin.offset(4, 1, 2); // core + d*6 + r*4 = (8-4, 1, 8-6)
        h.setBlock(new BlockPos(4, 1, 2), Blocks.STONE);
        Player wide7Ok = placeItem(h, wide7, core, 180.0F, false);
        Map<BlockPos, Direction> exp7 = expectedCells(wide7, core, dir);
        h.assertTrue(wide7Ok.getInventory().countItem(wide7.asItem()) == 0, "wide7 outer cell not checked");
        assertStructure(h, wide7, exp7, "wide7 outer overwrite");
        h.assertTrue(h.getLevel().getBlockState(outerOnly).is(wide7), "wide7 outer cell overwritten");
        destroyCore(h, core);
        assertAir(h, exp7.keySet(), "wide7 cleanup");
        BlockPos inner = origin.offset(8, 1, 7); // (1,0) is in the 5m check table
        h.setBlock(new BlockPos(8, 1, 7), Blocks.STONE);
        Player wide7Fail = placeItem(h, wide7, core, 180.0F, false);
        h.assertTrue(wide7Fail.getInventory().countItem(wide7.asItem()) == 1
                && h.getLevel().getBlockState(inner).is(Blocks.STONE), "wide7 inner cell checked");
        h.setBlock(new BlockPos(8, 1, 7), Blocks.AIR);

        // Original flipped switch quirk: check uses clockwise offsets 2..5, fill uses CCW offsets 1..4.
        RailStandardSwitchFlipped flipped = (RailStandardSwitchFlipped) RailsRegistration.RAIL_LARGE_SWITCH_FLIPPED.get();
        BlockPos swPlaced = core.relative(dir, 7); // origin + (8,1,15)
        BlockPos checkSide = origin.offset(6, 1, 13); // placed + d*2 + cw(dir)*2
        h.setBlock(new BlockPos(6, 1, 13), Blocks.STONE);
        Player swFail = placeItem(h, flipped, swPlaced, 180.0F, false);
        h.assertTrue(swFail.getInventory().countItem(flipped.asItem()) == 1
                && h.getLevel().getBlockState(checkSide).is(Blocks.STONE), "flipped check side");
        h.setBlock(new BlockPos(6, 1, 13), Blocks.AIR);
        BlockPos fillSide = origin.offset(9, 1, 13); // placed + d*2 + ccw(dir)*1, not checked
        h.setBlock(new BlockPos(9, 1, 13), Blocks.STONE);
        Player swOk = placeItem(h, flipped, swPlaced, 180.0F, false);
        h.assertTrue(swOk.getInventory().countItem(flipped.asItem()) == 0, "flipped unchecked fill side");
        Map<BlockPos, Direction> expFlip = expectedCells(flipped, core, dir);
        assertStructure(h, flipped, expFlip, "flipped fill");
        h.assertTrue(h.getLevel().getBlockState(fillSide).is(flipped)
                && h.getLevel().getBlockState(fillSide).getValue(RailDummyBlock.FACING) == Direction.EAST,
                "flipped fill cell overwritten with EAST");
        destroyCore(h, core);
        assertAir(h, expFlip.keySet(), "flipped cleanup");
        h.succeed();
    }

    private static int railItems(GameTestHelper h, BlockPos origin, Item item) {
        int count = 0;
        AABB box = new AABB(origin.getX(), origin.getY(), origin.getZ(), origin.getX() + 17, origin.getY() + 16, origin.getZ() + 17);
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, box)) {
            if (e.getItem().is(item)) count += e.getItem().getCount();
        }
        return count;
    }

    @GameTest(template = "oil_layout", batch = "rails1")
    public static void dummyBreakCollapsesStructureAndDropsOnce(GameTestHelper h) {
        BlockPos origin = h.absolutePos(BlockPos.ZERO);
        BlockPos core = origin.offset(8, 1, 8);
        Direction dir = Direction.SOUTH;
        RailStandardStraight straight = (RailStandardStraight) RailsRegistration.RAIL_LARGE_STRAIGHT.get();
        BlockPos placed = core.relative(dir, 2);
        placeItem(h, straight, placed, 180.0F, false);
        Map<BlockPos, Direction> expected = expectedCells(straight, core, dir);
        assertStructure(h, straight, expected, "break setup");
        BlockPos dummy = origin.offset(7, 1, 6);
        int before = railItems(h, origin, straight.asItem());
        h.getLevel().destroyBlock(dummy, true);
        assertAir(h, expected.keySet(), "dummy break collapse");
        int after = railItems(h, origin, straight.asItem());
        h.assertTrue(after - before == 1, "dummy break drops once, got " + (after - before));

        placeItem(h, straight, placed, 180.0F, false);
        assertStructure(h, straight, expected, "core break setup");
        before = railItems(h, origin, straight.asItem());
        h.getLevel().destroyBlock(core, true);
        assertAir(h, expected.keySet(), "core break collapse");
        after = railItems(h, origin, straight.asItem());
        h.assertTrue(after - before == 1, "core break drops once, got " + (after - before));
        AABB area = new AABB(origin.getX(), origin.getY(), origin.getZ(), origin.getX() + 17, origin.getY() + 16, origin.getZ() + 17);
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, area)) e.discard();
        h.succeed();
    }

    @GameTest(template = "oil_layout", batch = "rails1")
    public static void dummyShapesAndRampCollision(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos origin = h.absolutePos(BlockPos.ZERO);
        BlockPos core = origin.offset(8, 1, 8);
        RailStandardStraight straight = (RailStandardStraight) RailsRegistration.RAIL_LARGE_STRAIGHT.get();
        placeItem(h, straight, core.relative(Direction.SOUTH, 2), 180.0F, false);
        Map<BlockPos, Direction> exp = expectedCells(straight, core, Direction.SOUTH);
        for (BlockPos p : exp.keySet()) {
            VoxelShape shape = level.getBlockState(p).getShape(level, p);
            VoxelShape col = level.getBlockState(p).getCollisionShape(level, p);
            h.assertTrue(shape.bounds().equals(Block.box(0, 0, 0, 16, 2, 16).bounds())
                    && col.bounds().equals(Block.box(0, 0, 0, 16, 2, 16).bounds()), "flat rail shape " + p);
        }
        destroyCore(h, core);
        assertAir(h, exp.keySet(), "shape cleanup");

        RailStandardRamp ramp = (RailStandardRamp) RailsRegistration.RAIL_LARGE_RAMP.get();
        BlockPos placed = core.relative(Direction.NORTH, 2); // yaw 0 -> NORTH
        placeItem(h, ramp, placed, 0.0F, false);
        Map<BlockPos, Direction> expRamp = expectedCells(ramp, core, Direction.NORTH);
        if (expRamp.size() != 20) { h.fail("ramp table size"); return; }
        double[] heights = {0.1D, 0.3D, 0.5D, 0.7D, 0.9D};
        for (int dx = 0; dx <= 1; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos p = core.offset(dx, 0, dz);
                BlockState s = level.getBlockState(p);
                if (s.getBlock() != ramp) { h.fail("ramp cell missing " + p); return; }
                double height = heights[dz + 2];
                for (VoxelShape shape : new VoxelShape[] {s.getShape(level, p), s.getCollisionShape(level, p)}) {
                    AABB b = shape.bounds();
                    near(h, b.minX, 0.0D, "ramp minX");
                    near(h, b.minY, 0.0D, "ramp minY");
                    near(h, b.minZ, 0.0D, "ramp minZ");
                    near(h, b.maxX, 1.0D, "ramp maxX");
                    near(h, b.maxY, height, "ramp maxY " + dz);
                    near(h, b.maxZ, 1.0D, "ramp maxZ");
                }
                BlockPos upper = p.above();
                if (!level.getBlockState(upper).is(ramp) || level.getBlockState(upper).getValue(RailDummyBlock.FACING) != Direction.UP
                        || !level.getBlockState(upper).getValue(RailDummyBlock.PART)) {
                    h.fail("ramp upper cell " + upper); return;
                }
                h.assertTrue(level.getBlockState(upper).getShape(level, upper).isEmpty()
                        && level.getBlockState(upper).getCollisionShape(level, upper).isEmpty(), "ramp upper empty shape");
            }
        }
        destroyCore(h, core);
        assertAir(h, expRamp.keySet(), "ramp cleanup");
        h.succeed();
    }

    private static BlockPos singleCore(GameTestHelper h, Block block, Direction dir) {
        BlockPos p = h.absolutePos(new BlockPos(1, 1, 1));
        h.setBlock(new BlockPos(1, 1, 1), block.defaultBlockState().setValue(RailDummyBlock.PART, false)
                .setValue(RailDummyBlock.FACING, dir));
        return p;
    }

    @GameTest(template = "empty", batch = "rails1")
    public static void straightShortBufferGeometry(GameTestHelper h) {
        var level = h.getLevel();
        RailStandardStraight straight = (RailStandardStraight) RailsRegistration.RAIL_LARGE_STRAIGHT.get();
        BlockPos c = singleCore(h, straight, Direction.SOUTH);
        int cx = c.getX(), cy = c.getY(), cz = c.getZ();
        RailContext info = new RailContext();
        RailVec3 v = straight.getSnappingPos(level, c, cx + 0.3, cy + 0.2, cz + 10.0);
        nearVec(h, v, cx, cy + 0.1875, cz + 3.0, "straight snap");
        MoveContext ctx = new MoveContext(RailCheckType.OTHER, 0.0);
        v = straight.getTravelLocation(level, c, cx + 0.2, cy + 0.1875, cz + 2.5, 0, 0, 1.0, 1.0, info, ctx);
        nearVec(h, v, cx, cy + 0.1875, cz + 3.0, "straight travel");
        near(h, info.yaw, 0.0, "straight yaw");
        near(h, info.overshoot, 0.5, "straight dist");
        nearPos(h, info.pos, cx, cy, cz + 3, "straight pos");
        c = singleCore(h, straight, Direction.EAST);
        cx = c.getX(); cy = c.getY(); cz = c.getZ();
        info = new RailContext();
        v = straight.getTravelLocation(level, c, cx + 2.5, cy + 0.1875, cz + 0.1, 1.0, 0, 0, 1.0, info, ctx);
        nearVec(h, v, cx + 3.0, cy + 0.1875, cz + 1.0, "straight east travel");
        near(h, info.yaw, -90.0, "straight east yaw");
        near(h, info.overshoot, 0.5, "straight east dist");
        nearPos(h, info.pos, cx + 3, cy, cz, "straight east pos");

        RailStandardStraightShort shortRail = (RailStandardStraightShort) RailsRegistration.RAIL_LARGE_STRAIGHT_SHORT.get();
        c = singleCore(h, shortRail, Direction.SOUTH);
        cx = c.getX(); cy = c.getY(); cz = c.getZ();
        v = shortRail.getSnappingPos(level, c, cx + 0.3, cy + 0.2, cz + 5.0);
        nearVec(h, v, cx, cy + 0.1875, cz + 1.0, "short snap");
        info = new RailContext();
        v = shortRail.getTravelLocation(level, c, cx + 0.2, cy + 0.1875, cz + 0.6, 0, 0, 1.0, 1.0, info, ctx);
        nearVec(h, v, cx, cy + 0.1875, cz + 1.0, "short travel");
        near(h, info.yaw, 0.0, "short yaw");
        near(h, info.overshoot, 0.6, "short dist");
        nearPos(h, info.pos, cx, cy, cz + 1, "short pos");

        RailStandardBuffer buffer = (RailStandardBuffer) RailsRegistration.RAIL_LARGE_BUFFER.get();
        c = singleCore(h, buffer, Direction.NORTH);
        cx = c.getX(); cy = c.getY(); cz = c.getZ();
        info = new RailContext();
        ctx = new MoveContext(RailCheckType.OTHER, 1.0);
        double targetZ = cz + 1.5;
        double vecX = cx + 1.0;
        double vecZ = Math.max(cz - 2.0, Math.min(cz + 3.0, targetZ));
        double buf = Math.max(cz - 2.0, Math.min(cz - 1.0, targetZ));
        v = buffer.getTravelLocation(level, c, cx + 0.3, cy + 0.1875, cz + 0.5, 0, 0, 1.0, 1.0, info, ctx);
        if (buf != vecX) {
            nearVec(h, v, vecX, cy + 0.1875, buf, "buffer collision");
            h.assertTrue(ctx.collision && Math.abs(ctx.overshoot - Math.abs(buf - vecZ)) < EPS && info.pos == null,
                    "buffer collision flags");
        } else {
            nearVec(h, v, vecX, cy + 0.1875, vecZ, "buffer pass");
            h.assertTrue(!ctx.collision, "buffer no collision");
        }
        near(h, info.yaw, 0.0, "buffer yaw");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "rails1")
    public static void curveGeometries(GameTestHelper h) {
        var level = h.getLevel();
        RailStandardCurveBase curve = (RailStandardCurveBase) RailsRegistration.RAIL_LARGE_CURVE.get();
        BlockPos c = singleCore(h, curve, Direction.SOUTH);
        int cx = c.getX(), cy = c.getY(), cz = c.getZ();
        double length90 = 4.0D * Math.PI / 2.0D;
        RailContext info = new RailContext();
        MoveContext ctx = new MoveContext(RailCheckType.CORE, 0.0);
        RailVec3 v = curve.getTravelLocation(level, c, cx, cy + 0.1875, cz + 1.0, 0, 0, -1.0, length90 / 2.0, info, ctx);
        nearVec(h, v, cx - 1.17157287525381, cy + 0.1875, cz - 1.82842712474619, "curve half");
        near(h, info.overshoot, 0.0, "curve half overshoot");
        info = new RailContext();
        v = curve.getTravelLocation(level, c, cx, cy + 0.1875, cz + 1.0, 0, 0, -1.0, length90 + 1.0, info, ctx);
        nearVec(h, v, cx - 4.0, cy + 0.1875, cz - 3.0, "curve exit");
        near(h, info.overshoot, 1.0, "curve exit overshoot");
        near(h, info.yaw, 360.0, "curve exit yaw");
        nearPos(h, info.pos, cx - 5, cy, cz - 4, "curve exit pos");
        info = new RailContext();
        v = curve.getTravelLocation(level, c, cx, cy + 0.1875, cz + 1.0, 0, 0, 1.0, length90 / 4.0, info, ctx);
        nearVec(h, v, cx, cy + 0.1875, cz + 1.0, "curve back exit");
        near(h, info.overshoot, length90 / 4.0, "curve back overshoot");
        near(h, info.yaw, 45.0, "curve back yaw");
        nearPos(h, info.pos, cx, cy, cz + 1, "curve back pos");
        info = new RailContext();
        v = curve.getTravelLocation(level, c, cx + 0.3, cy + 0.2, cz + 1.0, 0, 0, -1.0, 0.0, info, ctx);
        nearVec(h, v, cx, cy, cz + 1.0, "curve snap");
        near(h, info.yaw, 270.0, "curve snap yaw");
        nearPos(h, info.pos, cx, cy, cz, "curve snap pos");

        RailStandardCurveWide7 wide7 = (RailStandardCurveWide7) RailsRegistration.RAIL_LARGE_CURVE_7.get();
        c = singleCore(h, wide7, Direction.SOUTH);
        cx = c.getX(); cy = c.getY(); cz = c.getZ();
        length90 = 6.0D * Math.PI / 2.0D;
        info = new RailContext();
        v = wide7.getTravelLocation(level, c, cx, cy + 0.1875, cz + 1.0, 0, 0, -1.0, length90 / 2.0, info, ctx);
        nearVec(h, v, cx - 1.75735931288071, cy + 0.1875, cz - 3.24264068711929, "wide7 half");
        near(h, wide7.width(), 6.0, "wide7 width");

        RailStandardCurveWide9 wide9 = (RailStandardCurveWide9) RailsRegistration.RAIL_LARGE_CURVE_9.get();
        c = singleCore(h, wide9, Direction.SOUTH);
        cx = c.getX(); cy = c.getY(); cz = c.getZ();
        length90 = 8.0D * Math.PI / 2.0D;
        info = new RailContext();
        v = wide9.getTravelLocation(level, c, cx, cy + 0.1875, cz + 1.0, 0, 0, -1.0, length90 / 2.0, info, ctx);
        nearVec(h, v, cx - 2.34314575050762, cy + 0.1875, cz - 4.65685424949238, "wide9 half");
        near(h, wide9.width(), 8.0, "wide9 width");
        info = new RailContext();
        v = wide9.getTravelLocation(level, c, cx, cy + 0.1875, cz + 1.0, 0, 0, -1.0, length90 + 1.0, info, ctx);
        near(h, info.overshoot, 1.0, "wide9 exit overshoot");
        nearPos(h, info.pos, cx - 9, cy, cz - 8, "wide9 exit pos");
        nearVec(h, v, cx - 8.0, cy + 0.1875, cz - 7.0, "wide9 exit");

        RailNarrowCurve narrowCurve = (RailNarrowCurve) RailsRegistration.RAIL_NARROW_CURVE.get();
        c = singleCore(h, narrowCurve, Direction.SOUTH);
        cx = c.getX(); cy = c.getY(); cz = c.getZ();
        length90 = 4.5D * Math.PI / 2.0D;
        info = new RailContext();
        v = narrowCurve.getTravelLocation(level, c, cx + 0.5, cy + 0.1, cz + 1.0, 0, 0, -1.0, length90 / 2.0, info, ctx);
        nearVec(h, v, cx - 0.818019484660536, cy, cz - 2.18198051533946, "narrow curve half");
        info = new RailContext();
        v = narrowCurve.getTravelLocation(level, c, cx + 0.5, cy + 0.1, cz + 1.0, 0, 0, -1.0, length90 + 1.0, info, ctx);
        nearVec(h, v, cx - 4.0, cy, cz - 3.5, "narrow curve exit");
        near(h, info.overshoot, 1.0, "narrow curve exit overshoot");
        nearPos(h, info.pos, cx - 5, cy, cz - 4, "narrow curve exit pos");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "rails1")
    public static void rampAndNarrowStraightGeometry(GameTestHelper h) {
        var level = h.getLevel();
        RailStandardRamp ramp = (RailStandardRamp) RailsRegistration.RAIL_LARGE_RAMP.get();
        BlockPos c = singleCore(h, ramp, Direction.SOUTH);
        int cx = c.getX(), cy = c.getY(), cz = c.getZ();
        RailContext info = new RailContext();
        MoveContext ctx = new MoveContext(RailCheckType.CORE, 0.0);
        RailVec3 v = ramp.getSnappingPos(level, c, cx + 0.2, cy + 0.2, cz - 2.0);
        nearVec(h, v, cx, cy + 1.1875, cz - 2.0, "ramp high snap");
        info = new RailContext();
        v = ramp.getTravelLocation(level, c, cx + 0.2, cy + 0.1875, cz + 0.5, 0, 0, 1.0, 1.0, info, ctx);
        nearVec(h, v, cx, cy + 0.4875, cz + 1.5, "ramp travel");
        near(h, info.yaw, 0.0, "ramp yaw");
        near(h, info.overshoot, 0.0, "ramp dist");
        nearPos(h, info.pos, cx, cy, cz + 3, "ramp pos low");
        info = new RailContext();
        v = ramp.getTravelLocation(level, c, cx + 0.2, cy + 0.1875, cz - 2.0, 0, 0, -1.0, 0.0, info, ctx);
        nearVec(h, v, cx, cy + 1.1875, cz - 2.0, "ramp high travel");
        near(h, info.yaw, 180.0, "ramp north yaw");
        nearPos(h, info.pos, cx, cy + 1, cz - 3, "ramp pos high");

        RailNarrowStraight narrow = (RailNarrowStraight) RailsRegistration.RAIL_NARROW_STRAIGHT.get();
        c = singleCore(h, narrow, Direction.SOUTH);
        cx = c.getX(); cy = c.getY(); cz = c.getZ();
        info = new RailContext();
        v = narrow.getTravelLocation(level, c, cx + 0.2, cy + 0.1, cz + 2.5, 0, 0, 1.0, 1.0, info, ctx);
        nearVec(h, v, cx + 0.5, cy, cz + 3.0, "narrow straight travel");
        near(h, info.yaw, 0.0, "narrow straight yaw");
        near(h, info.overshoot, 0.5, "narrow straight dist");
        nearPos(h, info.pos, cx, cy, cz + 3, "narrow straight pos");
        v = narrow.getSnappingPos(level, c, cx + 0.9, cy + 0.4, cz - 10.0);
        nearVec(h, v, cx + 0.5, cy, cz - 2.0, "narrow straight snap");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "rails1")
    public static void gaugesWaypointsAndSwitchToggle(GameTestHelper h) {
        var level = h.getLevel();
        Object[][] gauges = {
                {RailsRegistration.RAIL_LARGE_STRAIGHT, TrackGauge.STANDARD},
                {RailsRegistration.RAIL_LARGE_STRAIGHT_SHORT, TrackGauge.STANDARD},
                {RailsRegistration.RAIL_LARGE_BUFFER, TrackGauge.STANDARD},
                {RailsRegistration.RAIL_LARGE_RAMP, TrackGauge.STANDARD},
                {RailsRegistration.RAIL_LARGE_CURVE, TrackGauge.STANDARD},
                {RailsRegistration.RAIL_LARGE_CURVE_7, TrackGauge.STANDARD},
                {RailsRegistration.RAIL_LARGE_CURVE_9, TrackGauge.STANDARD},
                {RailsRegistration.RAIL_LARGE_SWITCH, TrackGauge.STANDARD},
                {RailsRegistration.RAIL_LARGE_SWITCH_FLIPPED, TrackGauge.STANDARD},
                {RailsRegistration.RAIL_NARROW_STRAIGHT, TrackGauge.NARROW},
                {RailsRegistration.RAIL_NARROW_CURVE, TrackGauge.NARROW}
        };
        BlockPos pos = h.absolutePos(new BlockPos(1, 1, 1));
        for (Object[] row : gauges) {
            @SuppressWarnings("unchecked")
            RegistryObject<Block> reg = (RegistryObject<Block>) row[0];
            IRailNTM rail = (IRailNTM) reg.get();
            h.assertTrue(rail.getGauge(level, pos) == row[1], reg.getId() + " gauge");
        }
        RailStandardSwitch sw = (RailStandardSwitch) RailsRegistration.RAIL_LARGE_SWITCH.get();
        BlockPos c = singleCore(h, sw, Direction.SOUTH);
        int cx = c.getX(), cy = c.getY(), cz = c.getZ();
        RailCoreBlockEntity be = (RailCoreBlockEntity) level.getBlockEntity(c);
        if (be == null) { h.fail("switch block entity missing"); return; }
        h.assertTrue(!be.isSwitched && sw.railDefs.size() == 2 && sw.railDefs.get(0).name.equals("main")
                && sw.railDefs.get(1).name.equals("side") && sw.railDefs.get(1).nodes.size() == 18, "switch defs");

        RailContext info = new RailContext();
        MoveContext ctx = new MoveContext(RailCheckType.CORE, 0.0);
        RailVec3 snap = sw.getSnappingPos(level, c, cx, cy + 0.1875, cz + 0.5);
        nearVec(h, snap, cx, cy + 0.1875, cz + 0.5, "switch snap");
        info = new RailContext();
        RailVec3 south = sw.getTravelLocation(level, c, cx, cy + 0.1875, cz + 0.5, 0, 0, 1.0, 2.0, info, ctx);
        nearVec(h, south, cx, cy + 0.1875, cz + 2.5, "switch south travel");
        near(h, info.overshoot, 0.0, "switch south overshoot");
        near(h, info.yaw, 90.0, "switch south yaw");
        info = new RailContext();
        RailVec3 north = sw.getTravelLocation(level, c, cx, cy + 0.1875, cz + 0.5, 0, 0, -1.0, 2.0, info, ctx);
        nearVec(h, north, cx, cy + 0.1875, cz - 1.5, "switch north travel");
        near(h, info.yaw, 270.0, "switch north yaw");
        info = new RailContext();
        RailVec3 across = sw.getTravelLocation(level, c, cx, cy + 0.1875, cz + 0.5, 0, 0, 1.0, 10.0, info, ctx);
        nearVec(h, across, cx, cy + 0.1875, cz + 9.0, "switch across");
        near(h, info.overshoot, 1.5, "switch across overshoot");
        nearPos(h, info.pos, cx, cy, cz + 9, "switch across pos");

        RailWaypointBlock.RailDef main = sw.railDefs.get(0);
        RailWaypointBlock.RailDef side = sw.railDefs.get(1);
        RailVec3 farFrom = new RailVec3(cx + 0.5, cy + 0.1875, cz + 8.5);
        RailVec3 farTo = new RailVec3(cx + 0.5, cy + 0.1875, cz + 8.0);
        h.assertTrue(sw.canCross(level, cx, cy, cz, farFrom, farTo, main)
                && !sw.canCross(level, cx, cy, cz, farFrom, farTo, side), "switch main default");
        h.assertTrue(sw.canCross(level, cx, cy, cz, new RailVec3(cx + 0.5, cy + 0.1875, cz + 0.5),
                new RailVec3(cx + 0.5, cy + 0.1875, cz + 6.5), side), "southbound always allowed");
        h.assertTrue(sw.canCross(level, cx, cy, cz, new RailVec3(cx + 0.5, cy + 0.1875, cz + 0.5),
                new RailVec3(cx + 0.5, cy + 0.1875, cz - 1.0), side), "inside 7m threshold allowed");

        Player player = h.makeMockPlayer();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(c), Direction.UP, c, false);
        BlockState coreState = level.getBlockState(c);
        h.assertTrue(coreState.use(level, player, InteractionHand.MAIN_HAND, hit) == InteractionResult.SUCCESS && be.isSwitched,
                "switch toggle on");
        CompoundTag saved = be.saveWithoutMetadata();
        h.assertTrue(saved.getBoolean("isSwitched") && be.getUpdateTag().getBoolean("isSwitched"), "switch NBT");
        h.assertTrue(!sw.canCross(level, cx, cy, cz, farFrom, farTo, main)
                && sw.canCross(level, cx, cy, cz, farFrom, farTo, side), "switch side when switched");
        h.setBlock(new BlockPos(0, 1, 1), sw.defaultBlockState().setValue(RailDummyBlock.PART, true)
                .setValue(RailDummyBlock.FACING, Direction.WEST));
        BlockPos dummy = h.absolutePos(new BlockPos(0, 1, 1));
        BlockState dummyState = level.getBlockState(dummy);
        h.assertTrue(sw.findCore(level, dummy).equals(c), "dummy finds core");
        h.assertTrue(dummyState.use(level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(dummy), Direction.UP, dummy, false)) == InteractionResult.SUCCESS
                && !be.isSwitched, "dummy click toggles core off");
        player.setShiftKeyDown(true);
        h.assertTrue(level.getBlockState(c).use(level, player, InteractionHand.MAIN_HAND, hit) == InteractionResult.PASS
                && !be.isSwitched, "sneak does not toggle");
        player.setShiftKeyDown(false);

        RailCoreBlockEntity copy = new RailCoreBlockEntity(c, level.getBlockState(c));
        copy.load(saved);
        h.assertTrue(copy.isSwitched, "switch load NBT");

        RailStandardSwitchFlipped flipped = (RailStandardSwitchFlipped) RailsRegistration.RAIL_LARGE_SWITCH_FLIPPED.get();
        BlockPos fc = singleCore(h, flipped, Direction.SOUTH);
        int fx = fc.getX(), fy = fc.getY(), fz = fc.getZ();
        RailVec3 fsouth = flipped.getTravelLocation(level, fc, fx, fy + 0.1875, fz + 0.5, 0, 0, 1.0, 2.0, new RailContext(), ctx);
        nearVec(h, fsouth, fx, fy + 0.1875, fz + 2.5, "flipped south travel");
        nearVec(h, flipped.getSnappingPos(level, fc, fx, fy + 0.1875, fz + 0.5), fx, fy + 0.1875, fz + 0.5, "flipped snap");
        h.assertTrue(flipped.railDefs.get(1).nodes.get(0).z == -3.5D && flipped.visual().signTexture.equals("block/rail_switch_sign_flipped")
                && sw.visual().signTexture.equals("block/rail_switch_sign"), "flipped nodes/sign");
        h.succeed();
    }
}
