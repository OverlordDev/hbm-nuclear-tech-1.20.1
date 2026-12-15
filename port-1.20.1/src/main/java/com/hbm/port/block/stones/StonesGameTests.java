package com.hbm.port.block.stones;

import static com.hbm.port.block.stones.StonesRegistration.block;
import static com.hbm.port.block.stones.StonesRegistration.id;
import static com.hbm.port.block.stones.StonesRegistration.item;

import com.hbm.port.HbmPort;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StonesGameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static BlockState check(GameTestHelper h, String name, float hardness, float resistance, boolean opaque) {
        Block b = block(name);
        h.assertTrue(b != null && item(name) instanceof BlockItem i && i.getBlock() == b, name);
        BlockState s = b.defaultBlockState();
        h.assertTrue(s.getDestroySpeed(h.getLevel(), h.absolutePos(POS)) == hardness && b.getExplosionResistance() == resistance
                && s.canOcclude() == opaque && s.getLightEmission() == 0
                && b.getSoundType(s) == (name.startsWith("sand") ? SoundType.SAND : SoundType.STONE), name + " properties");
        return s;
    }

    private static List<ItemStack> drops(GameTestHelper h, BlockState s, ItemStack tool) {
        return Block.getDrops(s, h.getLevel(), h.absolutePos(POS), null, null, tool);
    }

    @GameTest(template = "empty", batch = "stones1")
    public static void biomeStoneCover(GameTestHelper h) {
        BlockState desert = check(h, "stone_biome", 5, 10, true);
        BlockState woods = check(h, "stone_biome_woodland", 5, 10, true);
        h.setBlock(POS, desert);
        h.assertTrue(!h.getBlockState(POS).getValue(BiomeStone.COVERED), "exposed stone");
        h.setBlock(POS.above(), desert);
        h.assertTrue(h.getBlockState(POS).getValue(BiomeStone.COVERED), "same biome above");
        h.setBlock(POS.above(), woods);
        h.assertTrue(!h.getBlockState(POS).getValue(BiomeStone.COVERED), "mixed biome edge");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "stones1")
    public static void porousStoneHarvest(GameTestHelper h) {
        BlockState porous = check(h, "stone_porous", 1.5F, 30, true);
        h.assertTrue(porous.is(BlockTags.STONE_ORE_REPLACEABLES), "stone ore target");
        ItemStack tool = new ItemStack(Items.DIAMOND_PICKAXE);
        h.assertTrue(drops(h, porous, tool).get(0).is(Items.COBBLESTONE), "ordinary harvest");
        tool.enchant(Enchantments.SILK_TOUCH, 1);
        h.assertTrue(drops(h, porous, tool).get(0).is(Items.STONE), "silk harvest");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "stones1")
    public static void resourceStoneDrops(GameTestHelper h) {
        for (String suffix : List.of("", "_asbestos", "_hematite", "_limestone", "_bauxite")) {
            BlockState s = check(h, "stone_resource" + suffix, 5, 10, true);
            h.assertTrue(drops(h, s, ItemStack.EMPTY).get(0).is(s.getBlock().asItem()), suffix);
        }
        BlockState ore = check(h, "stone_resource_malachite", 5, 10, true);
        ItemStack silk = new ItemStack(Items.DIAMOND_PICKAXE);
        silk.enchant(Enchantments.SILK_TOUCH, 1);
        h.assertTrue(drops(h, ore, silk).get(0).is(ore.getBlock().asItem()), "silk malachite");
        for (int fortune : new int[]{0, 1, 3}) {
            ItemStack tool = new ItemStack(Items.DIAMOND_PICKAXE);
            if (fortune > 0) tool.enchant(Enchantments.BLOCK_FORTUNE, fortune);
            ItemStack stack = drops(h, ore, tool).get(0);
            h.assertTrue(stack.is(item("chunk_malachite")) && stack.getCount() >= 3 + fortune
                    && stack.getCount() <= 4 + 2 * fortune, "malachite fortune " + fortune);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "stones1")
    public static void chrysotileGas(GameTestHelper h) {
        BlockState s = block("stone_resource_asbestos").defaultBlockState();
        ItemStack tool = new ItemStack(Items.DIAMOND_PICKAXE);
        tool.enchant(Enchantments.SILK_TOUCH, 1);
        s.spawnAfterBreak(h.getLevel(), h.absolutePos(POS), tool, true);
        h.assertTrue(h.getBlockState(POS).isAir(), "silk released gas");
        s.spawnAfterBreak(h.getLevel(), h.absolutePos(POS), ItemStack.EMPTY, true);
        h.assertBlockPresent(block("gas_asbestos"), POS);
        h.succeed();
    }

    private static void formation(GameTestHelper h, String name, Direction support) {
        var expected = List.of(item("sulfur"), item("powder_asbestos"), item("powder_ice"), Items.SNOWBALL);
        int i = 0;
        for (String suffix : List.of("", "_asbestos", "_ice", "_snow", "_glyphid1", "_glyphid2", "_glyphid3")) {
            BlockState state = check(h, name + suffix, 0.5F, 2, false);
            h.assertTrue(state.getCollisionShape(h.getLevel(), h.absolutePos(POS)).isEmpty(), "formation collision");
            var stacks = drops(h, state, ItemStack.EMPTY);
            h.assertTrue(i < 4 ? stacks.size() == 1 && stacks.get(0).is(expected.get(i)) : stacks.isEmpty(), name + suffix);
            i++;
        }
        h.setBlock(POS.relative(support), Blocks.STONE);
        h.setBlock(POS, block(name));
        h.assertTrue(h.getBlockState(POS).canSurvive(h.getLevel(), h.absolutePos(POS)), "supported");
        h.setBlock(POS.relative(support), Blocks.AIR);
        h.assertTrue(h.getBlockState(POS).isAir(), "support loss");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "stones1")
    public static void stoneStalactite(GameTestHelper h) { formation(h, "stalactite", Direction.UP); }

    @GameTest(template = "empty", batch = "stones1")
    public static void stoneStalagmite(GameTestHelper h) { formation(h, "stalagmite", Direction.DOWN); }

    @GameTest(template = "empty", batch = "stones1")
    public static void boronLayerSupport(GameTestHelper h) {
        BlockState layer = check(h, "sand_boron_layer", 0.1F, 0, false);
        var pos = h.absolutePos(POS);
        for (int i = 1; i <= 8; i++) {
            BlockState s = layer.setValue(BoronLayer.LAYERS, i);
            var box = s.getCollisionShape(h.getLevel(), pos);
            h.assertTrue(s.getShape(h.getLevel(), pos).max(Direction.Axis.Y) == i / 8.0
                    && (i == 1 ? box.isEmpty() : box.max(Direction.Axis.Y) == (i - 1) / 8.0)
                    && s.getLightBlock(h.getLevel(), pos) == 0 && drops(h, s, ItemStack.EMPTY).isEmpty(), "layer " + i);
        }
        h.setBlock(POS.below(), Blocks.OAK_LEAVES);
        h.setBlock(POS, layer);
        h.assertTrue(layer.canSurvive(h.getLevel(), pos), "leaves");
        h.setBlock(POS.below(), Blocks.PACKED_ICE);
        h.assertTrue(h.getBlockState(POS).isAir(), "packed ice");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "stones1")
    public static void sandMixGravity(GameTestHelper h) {
        for (String suffix : List.of("", "_lead", "_uranium", "_polonium", "_quartz")) {
            BlockState s = check(h, "sand_mix" + suffix, 0.5F, 0, true);
            h.assertTrue(drops(h, s, ItemStack.EMPTY).get(0).is(s.getBlock().asItem()), "sand variant");
        }
        h.setBlock(POS.below(), Blocks.STONE);
        h.setBlock(POS.above(), block("sand_mix_quartz"));
        h.succeedWhen(() -> h.assertBlockPresent(block("sand_mix_quartz"), POS));
    }

    private static void room(GameTestHelper h, boolean black) {
        var level = h.getLevel();
        BlockPos center = h.absolutePos(new BlockPos(5, 1, 5));
        BlockPos pos = center.north(4).above(2);
        BlockState s = check(h, black ? "stone_keyhole_meta" : "stone_keyhole", 0, black ? 10000 : 0, true);
        level.setBlockAndUpdate(pos, s);
        h.assertTrue(s.getBlock().getCloneItemStack(level, pos, s).is(black ? item("brick_red") : Items.STONE), "pick block");
        var player = h.makeMockPlayer();
        ItemStack key = new ItemStack(item(black ? "key_red_cracked" : "key_red"));
        player.setItemInHand(InteractionHand.MAIN_HAND, key);
        for (Direction dir : List.of(Direction.UP, Direction.NORTH)) {
            var result = s.use(level, player, InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), dir, pos, false));
            h.assertTrue(result.consumesAction() == (dir == Direction.NORTH), "activation " + dir);
        }
        h.assertTrue(key.isEmpty() == black && level.getBlockState(pos).is(block("door_red"))
                && level.getBlockState(pos.below()).getValue(DoorBlock.FACING) == Direction.SOUTH, "door and key");
        h.assertTrue(level.getBlockState(center).getValue(Keyhole.META) == (black ? 6 : 1)
                && level.getBlockState(center.above(4)).getValue(Keyhole.META) == (black ? 6 : 0), "floor and ceiling");
        var reward = level.getBlockEntity(center.above());
        h.assertTrue(reward != null, "room reward");
        if (level.getBlockState(center.above()).is(block("pedestal"))) {
            ItemStack stack = ItemStack.of(reward.saveWithoutMetadata().getCompound("item"));
            h.assertTrue(black ? stack.is(item("clay_tablet")) : !stack.isEmpty(), "pedestal contents");
        }
        if (black && center.getY() >= 15) h.assertTrue(level.getBlockState(center.south(4).above(2)).getValue(Keyhole.META) == 15, "marker");
        h.succeed();
    }

    @GameTest(template = "gases_test", batch = "stones1")
    public static void stoneKeyholeRedRoom(GameTestHelper h) { room(h, false); }

    @GameTest(template = "gases_test", batch = "stones1")
    public static void stoneKeyholeBlackRoom(GameTestHelper h) { room(h, true); }

    @GameTest(template = "empty", batch = "stones1")
    public static void stoneProcessingRecipes(GameTestHelper h) {
        for (String path : List.of("sand_mix", "sand_mix_lead", "sand_mix_uranium", "sand_mix_polonium", "sand_mix_quartz",
                "glass_lead", "glass_boron", "glass_uranium", "glass_polonium", "glass_quartz", "shred_limestone", "shred_porous", "fireclay")) {
            h.assertTrue(h.getLevel().getRecipeManager().byKey(id("stones1/" + path)).isPresent(), path);
        }
        h.succeed();
    }
}
