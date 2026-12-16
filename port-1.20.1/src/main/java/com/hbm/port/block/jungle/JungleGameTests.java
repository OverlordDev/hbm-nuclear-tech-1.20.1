package com.hbm.port.block.jungle;

import com.hbm.port.HbmPort;
import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.item.med.MedRegistration;
import com.hbm.port.radiation.RadiationRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class JungleGameTests {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    private static BlockPos pos(GameTestHelper h) { return h.absolutePos(new BlockPos(1, 1, 1)); }

    private static BlockHitResult hit(BlockPos pos, Direction face) {
        return new BlockHitResult(pos.getCenter(), face, pos, false);
    }

    @GameTest(template = "empty")
    public static void jungleRegistrationAndLoot(GameTestHelper h) {
        for (String name : new String[]{"brick_forgotten", "brick_forgotten_lock", "brick_red", "brick_jungle_circle",
                "brick_jungle_fragile", "brick_jungle_glyph", "brick_jungle_mystic", "brick_jungle_ooze", "brick_jungle_trap"}) {
            var id = JungleRegistration.id(name);
            Block block = ForgeRegistries.BLOCKS.getValue(id);
            h.assertTrue(block != null && ForgeRegistries.ITEMS.getValue(id) instanceof BlockItem item && item.getBlock() == block, name);
            BlockState state = block.defaultBlockState();
            boolean forgotten = name.startsWith("brick_forgotten");
            boolean red = name.equals("brick_red");
            h.assertTrue(state.getDestroySpeed(h.getLevel(), pos(h)) == (forgotten ? -1 : red ? 0 : 15), name + " hardness");
            h.assertTrue(block.getExplosionResistance() == (forgotten ? 666666 : red ? 10000 : 360), name + " resistance");
            h.assertTrue(state.getSoundType() == SoundType.STONE && state.requiresCorrectToolForDrops(), name + " stone");
            h.assertTrue(state.getLightEmission() == (name.endsWith("mystic") || name.endsWith("ooze") ? 5 : 0), name + " light");
            var drops = Block.getDrops(state, h.getLevel(), pos(h), null);
            if (red || name.endsWith("fragile")) h.assertTrue(drops.isEmpty(), name + " empty loot");
            else h.assertTrue(drops.size() == 1 && drops.get(0).is(block.asItem()) && drops.get(0).getCount() == 1, name + " self drop");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void forgottenHoleEmptiesOnce(GameTestHelper h) {
        var level = h.getLevel();
        var pos = pos(h);
        Player player = h.makeMockPlayer();
        BlockState hole = JungleRegistration.FORGOTTEN.get().defaultBlockState().setValue(ForgottenBrick.META, 3);
        level.setBlockAndUpdate(pos, hole);
        player.setItemInHand(HAND, new ItemStack(Items.STICK));
        h.assertTrue(hole.use(level, player, HAND, hit(pos, Direction.NORTH)) == InteractionResult.PASS, "occupied hand");
        player.setItemInHand(HAND, ItemStack.EMPTY);
        hole.use(level, player, HAND, hit(pos, Direction.NORTH));
        h.assertTrue(player.getMainHandItem().is(ForgeRegistries.ITEMS.getValue(JungleRegistration.id("coal_eternal"))), "eternal coal");
        h.assertTrue(level.getBlockState(pos).getValue(ForgottenBrick.META) == 4, "empty hole");
        player.setItemInHand(HAND, ItemStack.EMPTY);
        level.getBlockState(pos).use(level, player, HAND, hit(pos, Direction.NORTH));
        h.assertTrue(player.getMainHandItem().isEmpty(), "coal duplicated");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void forgottenLockTunnel(GameTestHelper h) {
        var level = h.getLevel();
        var pos = pos(h).above(40);
        Player player = h.makeMockPlayer();
        BlockState lock = JungleRegistration.LOCK.get().defaultBlockState();
        for (var key : new net.minecraft.world.item.Item[]{JungleRegistration.KEY.get(), JungleRegistration.CRACKED_KEY.get()}) {
            level.setBlockAndUpdate(pos, lock);
            player.setItemInHand(HAND, new ItemStack(key));
            h.assertTrue(lock.use(level, player, HAND, hit(pos, Direction.UP)) == InteractionResult.PASS, "vertical lock");
            h.assertTrue(lock.use(level, player, HAND, hit(pos, Direction.NORTH)).consumesAction(), "horizontal lock");
            h.assertTrue(player.getMainHandItem().isEmpty() == (key == JungleRegistration.CRACKED_KEY.get()), "key cost");
            for (var p : BlockPos.betweenClosed(pos.offset(-2, -2, 0), pos.offset(2, 2, 14))) {
                boolean wall = Math.abs(p.getX() - pos.getX()) == 2 || Math.abs(p.getY() - pos.getY()) == 2 || p.getZ() == pos.getZ() + 14;
                h.assertTrue(level.getBlockState(p).is(wall ? JungleRegistration.FORGOTTEN.get() : Blocks.AIR), "tunnel " + p);
                if (wall) level.removeBlock(p, false);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void circleConsumesMechKey(GameTestHelper h) {
        var player = h.makeMockPlayer();
        var state = JungleRegistration.CIRCLE.get().defaultBlockState();
        h.getLevel().setBlockAndUpdate(pos(h), state);
        player.setItemInHand(HAND, new ItemStack(JungleRegistration.MECH_KEY.get()));
        h.assertTrue(state.use(h.getLevel(), player, HAND, hit(pos(h), Direction.UP)) == InteractionResult.PASS, "circle returns false");
        h.assertTrue(player.getMainHandItem().isEmpty() && h.getLevel().getBlockState(pos(h)).is(DecoRegistration.BRICK_JUNGLE_CRACKED.get()), "circle cost");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void fragileChainDelay(GameTestHelper h) {
        Block brick = JungleRegistration.FRAGILE.get();
        var pos = pos(h);
        h.getLevel().setBlockAndUpdate(pos, brick.defaultBlockState());
        h.getLevel().setBlockAndUpdate(pos.east(), brick.defaultBlockState());
        brick.stepOn(h.getLevel(), pos, brick.defaultBlockState(), h.makeMockPlayer());
        h.assertTrue(h.getLevel().isEmptyBlock(pos), "immediate collapse");
        h.runAfterDelay(7, () -> h.assertTrue(h.getLevel().getBlockState(pos.east()).is(brick), "early collapse"));
        h.runAfterDelay(12, () -> {
            h.assertTrue(h.getLevel().isEmptyBlock(pos.east()), "late collapse");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void glyphVariantsSurviveMining(GameTestHelper h) {
        for (int i = 0; i < 16; i++) {
            var state = JungleRegistration.GLYPH.get().defaultBlockState().setValue(VariantBrick.GLYPH, i);
            var drop = Block.getDrops(state, h.getLevel(), pos(h), null).get(0);
            h.assertTrue(drop.getTagElement("BlockStateTag").getString("meta").equals(Integer.toString(i)), "glyph " + i);
        }
        h.succeed();
    }

    private static void effect(GameTestHelper h, BlockState state, MobEffect effect, int amplifier) {
        var player = h.makeMockPlayer();
        h.getLevel().setBlockAndUpdate(pos(h), state);
        state.getBlock().stepOn(h.getLevel(), pos(h), state, player);
        var actual = player.getEffect(effect);
        h.assertTrue(actual != null && actual.getAmplifier() == amplifier && actual.getDuration() == 300, effect.toString());
    }

    @GameTest(template = "empty")
    public static void mysticStep(GameTestHelper h) {
        effect(h, JungleRegistration.MYSTIC.get().defaultBlockState(), MedRegistration.TAINT_EFFECT.get(), 2);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void oozeStep(GameTestHelper h) {
        effect(h, JungleRegistration.OOZE.get().defaultBlockState(), RadiationRegistration.RADIATION_EFFECT.get(), 9);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void trapVariantsAndReset(GameTestHelper h) {
        var state = JungleRegistration.TRAP.get().defaultBlockState();
        for (int i = 0; i < 15; i++) {
            var variant = state.setValue(TrappedBrick.META, i);
            h.getLevel().setBlockAndUpdate(pos(h), variant);
            boolean detector = switch (i) { case 0, 2, 6, 7, 12, 13, 14 -> true; default -> false; };
            h.assertTrue((h.getLevel().getBlockEntity(pos(h)) instanceof TrapDetector) == detector, "detector " + i);
            h.getLevel().removeBlock(pos(h), false);
        }
        effect(h, state.setValue(TrappedBrick.META, 10), MobEffects.MOVEMENT_SLOWDOWN, 2);
        effect(h, state.setValue(TrappedBrick.META, 11), MobEffects.WEAKNESS, 2);
        h.assertTrue(h.getLevel().getBlockState(pos(h)).is(DecoRegistration.BRICK_JUNGLE.get()), "spent trap");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void redRoomMarker(GameTestHelper h) {
        var level = h.getLevel();
        var pos = pos(h).above(60);
        var base = pos.south(4).below(12);
        var state = JungleRegistration.RED.get().defaultBlockState();
        h.assertTrue(state.getValue(RedBrick.META) == 0, "default red brick face");
        level.setBlockAndUpdate(base, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, state);
        RedBrick.corruptedImpact(level, hit(pos, Direction.NORTH));
        h.assertTrue(level.getBlockState(base).is(Blocks.STONE) && level.getBlockState(pos) == state, "ordinary brick opened shaft");
        level.setBlockAndUpdate(pos, state.setValue(RedBrick.META, 15));
        RedBrick.corruptedImpact(level, hit(pos, Direction.NORTH));
        var wall = state.setValue(RedBrick.META, 6);
        var pedestalBlock = ForgeRegistries.BLOCKS.getValue(JungleRegistration.id("pedestal"));
        h.assertTrue(level.isEmptyBlock(pos) && level.getBlockState(base.above()).is(pedestalBlock), "shaft opening");
        h.assertTrue(level.getBlockState(base) == wall && level.getBlockState(base.above(14)) == wall
                && level.getBlockState(base.west(4).above(7)) == wall, "9x9x15 shell");
        for (var p : BlockPos.betweenClosed(base.offset(-4, 0, -4), base.offset(4, 14, 4))) {
            if (level.getBlockState(p) == wall) level.removeBlock(p, false);
        }
        h.succeed();
    }
}
