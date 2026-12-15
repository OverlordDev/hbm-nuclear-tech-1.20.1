package com.hbm.port.block.deco6;

import com.hbm.port.HbmPort;
import com.hbm.port.block.gases.GasExposure;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.material.tool.special.SpecialToolType;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Deco6GameTests {
    private static final BlockPos P = new BlockPos(2, 2, 2);
    private static final List<String> SUFFIXES = List.of("", "_machine_stripe", "_indigo", "_purple", "_pink", "_hazard", "_sand", "_bronze");

    private static ResourceLocation id(String name) { return new ResourceLocation(HbmPort.MOD_ID, name); }

    @GameTest(template = "empty")
    public static void deco6RegistrationAndDrops(GameTestHelper h) {
        h.assertTrue(Deco6Registration.BLOCKS.getEntries().size() == 14, "block count");
        ItemStack tool = new ItemStack(Items.DIAMOND_PICKAXE);
        tool.enchant(Enchantments.BLOCK_FORTUNE, 3);
        for (var entry : Deco6Registration.BLOCKS.getEntries()) {
            Block block = entry.get();
            BlockState state = block.defaultBlockState();
            String name = entry.getId().getPath();
            h.assertTrue(block.asItem() != Items.AIR && block.asItem() == ForgeRegistries.ITEMS.getValue(entry.getId()), name);
            h.assertTrue(state.is(TagKey.create(Registries.BLOCK, id("deco6_mineable"))) == !name.equals("deco_asbestos"), name + " tag");
            h.assertTrue(state.requiresCorrectToolForDrops() == !name.equals("deco_asbestos"), name + " tool");
            h.assertTrue(state.getSoundType() == SoundType.STONE && state.getLightEmission() == 0, name + " sound/light");
            BlockPos pos = h.absolutePos(P);
            h.assertTrue(state.isCollisionShapeFullBlock(h.getLevel(), pos), name + " collision");
            Player player = h.makeMockPlayer();
            h.assertTrue(player.hasCorrectToolForDrops(state) == name.equals("deco_asbestos"), name + " hand harvest");
            player.setItemInHand(InteractionHand.MAIN_HAND, tool);
            h.assertTrue(player.hasCorrectToolForDrops(state), name + " pickaxe harvest");
            var drops = Block.getDrops(state, h.getLevel(), pos, null, player, tool);
            h.assertTrue(drops.size() == 1 && drops.get(0).is(block.asItem()) && drops.get(0).getCount() == 1, name + " loot");
        }
        h.succeed();
    }

    private static BlockState check(GameTestHelper h, String name, int hardness, int resistance, boolean opaque) {
        Block block = ForgeRegistries.BLOCKS.getValue(id(name));
        BlockState state = block.defaultBlockState();
        h.assertTrue(state.getDestroySpeed(h.getLevel(), h.absolutePos(P)) == hardness && block.getExplosionResistance() == resistance, name + " strength");
        h.assertTrue(state.canOcclude() == opaque, name + " occlusion");
        return state;
    }

    @GameTest(template = "empty")
    public static void builderChoiceVariants(GameTestHelper h) {
        for (String suffix : SUFFIXES) {
            BlockState state = check(h, "concrete_colored_ext" + suffix, 15, 140, true);
            h.assertTrue(!state.isValidSpawn(h.getLevel(), h.absolutePos(P), EntityType.ZOMBIE), "spawn on " + suffix);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void asbestosRoofOutgas(GameTestHelper h) { outgas(h, "deco_asbestos", 10); }

    @GameTest(template = "empty")
    public static void asbestosBrickOutgas(GameTestHelper h) { outgas(h, "brick_asbestos", 1000); }

    @GameTest(template = "empty")
    public static void carriedBrickExposure(GameTestHelper h) {
        Player player = h.makeMockPlayer();
        player.getInventory().setItem(0, new ItemStack(Deco6Registration.ROOF.get()));
        player.getInventory().setItem(1, new ItemStack(Deco6Registration.BRICK.get(), 32));
        BlockOutgas.inventory(new LivingEvent.LivingTickEvent(player));
        h.assertTrue(GasExposure.getAsbestos(player) == 1, "one exposure per brick stack");
        h.succeed();
    }

    private static void outgas(GameTestHelper h, String name, int resistance) {
        BlockState state = check(h, name, 5, resistance, true);
        h.assertTrue(state.isRandomlyTicking(), "random tick disabled");
        var level = h.getLevel();
        BlockPos pos = h.absolutePos(P);
        Block gas = ForgeRegistries.BLOCKS.getValue(id("gas_asbestos"));
        h.assertTrue(gas != null && gas != Blocks.AIR, "gas missing");
        h.setBlock(P, state);
        BlockPos target = pos.relative(Direction.getRandom(RandomSource.create(6)));
        level.setBlockAndUpdate(target, Blocks.STONE.defaultBlockState());
        state.randomTick(level, pos, RandomSource.create(6));
        h.assertTrue(level.getBlockState(target).is(Blocks.STONE), "overwrote solid");
        level.removeBlock(target, false);
        state.randomTick(level, pos, RandomSource.create(6));
        h.assertTrue(level.getBlockState(target).is(gas), "no adjacent gas");
        level.removeBlock(pos, false);
        ItemStack silk = new ItemStack(Items.DIAMOND_PICKAXE);
        silk.enchant(Enchantments.SILK_TOUCH, 1);
        state.spawnAfterBreak(level, pos, silk, true);
        h.assertTrue(level.isEmptyBlock(pos), "silk gas");
        state.spawnAfterBreak(level, pos, ItemStack.EMPTY, true);
        h.assertTrue(level.getBlockState(pos).is(gas), "break gas");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void emitterBeamAndDye(GameTestHelper h) {
        BlockState state = check(h, "deco_emitter", 5, 20, false).setValue(BlockEmitter.FACING, Direction.UP);
        h.assertTrue(state.getBlock().getStateDefinition().getPossibleStates().size() == 6, "six axes");
        h.setBlock(P, state);
        BlockPos pos = h.absolutePos(P);
        var e = (EmitterEntity) h.getBlockEntity(P);
        h.assertTrue(e.girth == .5F && e.color == 0 && e.effect == 0, "initial beam");
        h.setBlock(P.above(), Blocks.GLASS);
        h.setBlock(P.above(2), Blocks.STONE);
        e.scan(h.getLevel(), pos, Direction.UP);
        h.assertTrue(e.beam == 2, "obstruction");
        h.setBlock(P.above(2), Blocks.AIR);
        // The structure roof can obstruct the beam. Test the cap in open sky.
        BlockPos sky = h.getLevel().getHeightmapPos(Heightmap.Types.WORLD_SURFACE, pos);
        h.assertTrue(sky.getY() + 101 < h.getLevel().getMaxBuildHeight(), "insufficient sky for range test");
        e.scan(h.getLevel(), sky, Direction.UP);
        h.assertTrue(e.beam == 100, "range");
        Player player = h.makeMockPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.RED_DYE, 2));
        state.use(h.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        h.assertTrue(e.color == 11743532 && player.getMainHandItem().getCount() == 1, "legacy red dye");
        h.assertTrue(!e.saveWithoutMetadata().contains("beam") && e.getUpdateTag().getInt("beam") == 100, "transient beam");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void emitterToolSettings(GameTestHelper h) { tools(h, "deco_emitter", 5); }

    @GameTest(template = "empty")
    public static void particleEmitterCycle(GameTestHelper h) { tools(h, "part_emitter", 4); }

    private static void tools(GameTestHelper h, String name, int count) {
        BlockState state = check(h, name, 5, 20, count == 4);
        h.setBlock(P, state);
        var e = (EmitterEntity) h.getBlockEntity(P);
        PartEmitter block = (PartEmitter) state.getBlock();
        BlockPos pos = h.absolutePos(P);
        Player p = h.makeMockPlayer();
        boolean widened = block.onToolUse(h.getLevel(), p, pos, Direction.UP, 0, 0, 0, SpecialToolType.SCREWDRIVER);
        h.assertTrue(widened == (count == 5) && e.girth == (widened ? .625F : .5F), "width");
        for (int i = 0; i < 6; i++) block.onToolUse(h.getLevel(), p, pos, Direction.UP, 0, 0, 0, SpecialToolType.DEFUSER);
        h.assertTrue(e.girth == (widened ? .125F : .5F), "width floor");
        for (int i = 1; i <= count; i++) {
            block.onToolUse(h.getLevel(), p, pos, Direction.UP, 0, 0, 0, SpecialToolType.HAND_DRILL);
            var copy = new EmitterEntity(pos, state);
            copy.load(e.saveWithoutMetadata());
            h.assertTrue(copy.effect == i % count && copy.girth == e.girth, "cycle and persist " + i);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void dishRotationAndSupport(GameTestHelper h) {
        BlockState state = check(h, "pole_satellite_receiver", 5, 15, false);
        h.assertTrue(state.getBlock().getStateDefinition().getPossibleStates().size() == 4, "dish orientations");
        for (Direction dir : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
            h.assertTrue(state.getValue(SatelliteDish.FACING) == dir && state.canSurvive(h.getLevel(), h.absolutePos(P)), "dish " + dir);
            state = state.rotate(Rotation.CLOCKWISE_90);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void antennaIndependentOfNeighbors(GameTestHelper h) {
        BlockState state = check(h, "pole_top", 5, 15, false);
        h.setBlock(P.below(), Blocks.IRON_BLOCK);
        h.setBlock(P, state);
        h.setBlock(P.below(), Blocks.AIR);
        h.assertTrue(h.getBlockState(P) == state && state.getProperties().isEmpty(), "antenna support or connection");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void deco6Recipes(GameTestHelper h) {
        var manager = h.getLevel().getRecipeManager();
        for (String suffix : SUFFIXES) {
            var recipe = manager.byKey(id("concrete_colored_ext" + suffix)).orElseThrow();
            h.assertTrue(recipe.getResultItem(h.getLevel().registryAccess()).getCount() == 6, "concrete yield");
            h.assertTrue(manager.byKey(id("concrete_smooth_from_colored_ext")).orElseThrow().getIngredients().get(0)
                    .test(recipe.getResultItem(h.getLevel().registryAccess())), "concrete recovery");
        }
        for (String name : List.of("deco_emitter", "brick_asbestos", "pole_top", "pole_satellite_receiver")) {
            var recipe = manager.byKey(id(name)).orElseThrow();
            h.assertTrue(!recipe.isIncomplete() && recipe.getResultItem(h.getLevel().registryAccess()).getCount() == (name.equals("brick_asbestos") ? 2 : 1), name);
        }
        for (String name : List.of("deco_asbestos", "pole_top", "pole_satellite_receiver")) {
            h.assertTrue(AnvilRecipes.selectableRecipes().stream().anyMatch(r -> r.getDisplay().is(ForgeRegistries.ITEMS.getValue(id(name)))
                    && r.tierLower == (name.equals("deco_asbestos") ? 1 : 2) && r.output.stream().noneMatch(o -> o.stack.isEmpty())), name + " recycling");
        }
        h.succeed();
    }
}
