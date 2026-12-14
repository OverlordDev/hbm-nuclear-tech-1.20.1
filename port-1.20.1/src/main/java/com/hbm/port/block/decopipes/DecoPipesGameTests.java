package com.hbm.port.block.decopipes;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.shredder.ShredderRecipes;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class DecoPipesGameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static void each(GameTestHelper h, BiConsumer<ResourceLocation, Block> check) {
        for (String base : List.of("deco_pipe", "deco_pipe_framed", "deco_pipe_quad", "deco_pipe_rim")) {
            for (String suffix : List.of("", "_green", "_green_rusted", "_marked", "_red", "_rusted")) {
                var id = new ResourceLocation(HbmPort.MOD_ID, base + suffix);
                Block block = ForgeRegistries.BLOCKS.getValue(id);
                h.assertTrue(block instanceof RotatedPillarBlock, id + " missing pillar");
                check.accept(id, block);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void decoPipeRegistration(GameTestHelper h) {
        var tag = TagKey.create(Registries.BLOCK, new ResourceLocation(HbmPort.MOD_ID, "decopipes_mineable"));
        each(h, (id, block) -> {
            h.assertTrue(ForgeRegistries.ITEMS.getValue(id) instanceof BlockItem item && item.getBlock() == block,
                    id + " block item");
            h.assertTrue(block.defaultBlockState().is(tag), id + " pickaxe tag");
        });
    }

    @GameTest(template = "empty")
    public static void decoPipeProperties(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(POS);
        each(h, (id, block) -> {
            var state = block.defaultBlockState();
            h.assertTrue(state.getDestroySpeed(level, pos) == 2 && block.getExplosionResistance() == 5, id + " strength");
            h.assertTrue(state.getMapColor(level, pos) == MapColor.METAL && state.requiresCorrectToolForDrops(), id + " iron");
            h.assertTrue(!state.canOcclude() && state.getLightBlock(level, pos) == 0
                    && state.getLightEmission(level, pos) == 0, id + " lighting");
        });
    }

    @GameTest(template = "empty")
    public static void decoPipeGrateSound(GameTestHelper h) {
        each(h, (id, block) -> {
            var sound = block.defaultBlockState().getSoundType(h.getLevel(), h.absolutePos(POS), null);
            h.assertTrue(sound.getVolume() == 0.5F && sound.getPitch() == 1.0F
                    && sound.getStepSound() == HbmSounds.get("step.metalBlock")
                    && sound.getBreakSound() == SoundType.STONE.getBreakSound()
                    && sound.getPlaceSound() == SoundType.STONE.getPlaceSound(), id + " grate sound");
        });
    }

    @GameTest(template = "empty")
    public static void decoPipeFacePlacement(GameTestHelper h) {
        var player = h.makeMockPlayer();
        var pos = h.absolutePos(POS);
        each(h, (id, block) -> {
            for (Direction face : Direction.values()) {
                var hit = new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false);
                var state = block.getStateForPlacement(new BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                        new ItemStack(block), hit));
                h.assertTrue(state != null && state.getValue(RotatedPillarBlock.AXIS) == face.getAxis(), id + " " + face);
                var rotated = state.rotate(Rotation.CLOCKWISE_90);
                h.assertTrue(rotated.getValue(RotatedPillarBlock.AXIS) == (face.getAxis().isVertical()
                        ? Direction.Axis.Y : face.getClockWise().getAxis()), id + " quarter turn");
            }
        });
    }

    @GameTest(template = "empty")
    public static void decoPipeBoundsAndNeighbors(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(POS);
        each(h, (id, block) -> {
            var states = block.getStateDefinition().getPossibleStates();
            h.assertTrue(states.size() == 3, id + " only three axes");
            for (var state : states) {
                h.assertTrue(Block.isShapeFullBlock(state.getShape(level, pos))
                        && state.isCollisionShapeFullBlock(level, pos) && !state.hasBlockEntity(), id + " full bounds");
                for (Direction face : Direction.values()) {
                    h.assertTrue(state.updateShape(face, block.defaultBlockState(), level, pos, pos.relative(face)) == state,
                            id + " changed with neighbor " + face);
                }
            }
        });
    }

    @GameTest(template = "empty")
    public static void decoPipeHarvestAndLoot(GameTestHelper h) {
        var player = h.makeMockPlayer();
        var pos = h.absolutePos(POS);
        each(h, (id, block) -> {
            var state = block.defaultBlockState();
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            h.assertTrue(!state.canHarvestBlock(h.getLevel(), pos, player), id + " bare hand");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WOODEN_PICKAXE));
            h.assertTrue(state.canHarvestBlock(h.getLevel(), pos, player), id + " pickaxe");
            for (var variant : block.getStateDefinition().getPossibleStates()) {
                var drops = Block.getDrops(variant, h.getLevel(), pos, null);
                h.assertTrue(drops.size() == 1 && drops.get(0).is(block.asItem()) && drops.get(0).getCount() == 1,
                        id + " self drop");
            }
        });
    }

    @GameTest(template = "empty")
    public static void decoPipeRecycling(GameTestHelper h) {
        each(h, (id, block) -> {
            var result = ShredderRecipes.getOutputs(h.getLevel(), new ItemStack(block));
            h.assertTrue(result != null && result.length == 1 && result[0].is(HbmPort.POWDER_STEEL.get())
                    && result[0].getCount() == 1, id + " shredder output");
        });
    }
}
