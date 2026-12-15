package com.hbm.port.block.ducts;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidPipe;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.fluid.FluidTestContent;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.material.tool.special.SpecialToolType;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class DuctsGameTests {
    private static final BlockPos P = new BlockPos(1, 1, 1);

    private static DuctEntity place(GameTestHelper h, BlockPos pos, Block block) {
        h.setBlock(pos, block);
        return (DuctEntity) h.getBlockEntity(pos);
    }

    @GameTest(template = "empty") public static void ductRegistrationsAndProperties(GameTestHelper h) {
        var tag = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("hbm", "ducts1_mineable"));
        for (String id : List.of("box", "exhaust", "gauge", "paintable", "paintable_block_exhaust")) {
            var key = ResourceLocation.fromNamespaceAndPath("hbm", "fluid_duct_" + id);
            Block b = BuiltInRegistries.BLOCK.get(key);
            var state = b.defaultBlockState();
            boolean box = id.equals("box") || id.equals("exhaust");
            h.assertTrue(b instanceof DuctBlock && BuiltInRegistries.ITEM.get(key) == b.asItem() && state.is(tag), id + " registration");
            h.assertTrue(state.getDestroySpeed(h.getLevel(), h.absolutePos(P)) == 5 && b.getExplosionResistance() == 10
                    && state.requiresCorrectToolForDrops() && state.canOcclude() != box, id + " properties");
            var sound = state.getSoundType(h.getLevel(), h.absolutePos(P), null);
            h.assertTrue(box ? sound.getVolume() == 0.85F && sound.getPitch() == 0.85F && sound.getBreakSound() == HbmSounds.get("block.pipePlaced")
                    && sound.getPlaceSound() == sound.getBreakSound() : sound == SoundType.STONE, id + " sound");
            if (!box) h.assertTrue(state.isCollisionShapeFullBlock(h.getLevel(), h.absolutePos(P)), id + " full cube");
        }
        h.succeed();
    }

    @GameTest(template = "empty") public static void ductBoxSizesAndLoot(GameTestHelper h) {
        for (Block b : List.of(DuctsRegistration.BOX.get(), DuctsRegistration.EXHAUST.get())) {
            var states = b.getStateDefinition().getPossibleStates();
            h.assertTrue(states.size() == (b == DuctsRegistration.BOX.get() ? 15 : 5), "variant count");
            for (var state : states) {
                int meta = ((DuctBlock.Box) b).meta(state);
                double inset = (1 + meta / 3) / 16D;
                h.setBlock(P, state);
                var shape = state.getCollisionShape(h.getLevel(), h.absolutePos(P));
                h.assertTrue(shape.bounds().equals(new AABB(inset, inset, inset, 1 - inset, 1 - inset, 1 - inset)), "junction " + meta);
                var drops = Block.getDrops(state, h.getLevel(), h.absolutePos(P), h.getBlockEntity(P));
                h.assertTrue(drops.size() == 1 && ItemStack.matches(drops.get(0), DuctsRegistration.stack(b, meta, 1)), "drop " + meta);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty") public static void ductBoxStraightAndElbow(GameTestHelper h) {
        var box = place(h, P, DuctsRegistration.BOX.get());
        box.setFluidType(HbmFluids.WATER);
        place(h, P.east(), DuctsRegistration.PAINT.get()).setFluidType(HbmFluids.WATER);
        var north = place(h, P.north(), DuctsRegistration.GAUGE.get());
        north.setFluidType(HbmFluids.OIL);
        var state = box.getBlockState();
        var pos = box.getBlockPos();
        h.assertTrue(state.getCollisionShape(h.getLevel(), pos).bounds().equals(new AABB(0, .125, .125, 1, .875, .875)), "one arm spans X");
        north.setFluidType(HbmFluids.WATER);
        var elbow = state.getCollisionShape(h.getLevel(), pos);
        h.assertTrue(elbow.toAabbs().size() > 1 && state.getShape(h.getLevel(), pos).bounds().equals(new AABB(.125, .125, 0, 1, .875, .875)), "elbow");
        h.succeed();
    }

    @GameTest(template = "empty") public static void ductIdentifierRetypesMatchingRun(GameTestHelper h) {
        var box = place(h, P, DuctsRegistration.BOX.get());
        var paint = place(h, P.east(), DuctsRegistration.PAINT.get());
        var gauge = place(h, P.west(), DuctsRegistration.GAUGE.get());
        gauge.setFluidType(HbmFluids.OIL);
        var player = h.makeMockPlayer();
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemFluidIdentifier.create(HbmFluids.WATER, HbmFluids.NONE));
        box.getBlockState().use(h.getLevel(), player, InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(
                box.getBlockPos().getCenter(), Direction.UP, box.getBlockPos(), false));
        h.assertTrue(box.getFluidType() == HbmFluids.WATER && paint.getFluidType() == HbmFluids.WATER && gauge.getFluidType() == HbmFluids.OIL, "type boundary");
        box.tick(h.getLevel());
        var old = box.getNode();
        box.setFluidType(HbmFluids.OIL);
        h.assertTrue(old.expired && box.getNode() == null, "old node invalidated");
        h.succeed();
    }

    @GameTest(template = "empty") public static void ductExhaustThreeIndependentNetworks(GameTestHelper h) {
        var pipe = place(h, P, DuctsRegistration.EXHAUST.get());
        var paint = place(h, P.east(), DuctsRegistration.PAINT_EXHAUST.get());
        for (var duct : List.of(pipe, paint)) {
            h.assertTrue(!(duct instanceof IFluidPipe), "recursive identifier must stop at an exhaust");
            duct.setFluidType(HbmFluids.WATER);
            duct.tick(h.getLevel());
            h.assertTrue(!duct.canConnect(HbmFluids.WATER, Direction.NORTH) && !duct.canConnect(HbmFluids.SMOKE, null), "exhaust filter");
        }
        FluidNodespace.tick(h.getLevel());
        for (HbmFluid smoke : List.of(HbmFluids.SMOKE, HbmFluids.SMOKE_LEADED, HbmFluids.SMOKE_POISON)) {
            var node = FluidNodespace.getNode(h.getLevel(), pipe.getBlockPos(), smoke);
            var other = FluidNodespace.getNode(h.getLevel(), paint.getBlockPos(), smoke);
            h.assertTrue(node != null && other != null && node.net != null && node.net == other.net && node.fluid == smoke, smoke.getName());
            for (Direction d : Direction.values()) h.assertTrue(pipe.canConnect(smoke, d) && paint.canConnect(smoke, d), "six sides");
        }
        h.setBlock(P, Blocks.AIR);
        for (HbmFluid smoke : DuctEntity.SMOKES) h.assertTrue(FluidNodespace.getNode(h.getLevel(), h.absolutePos(P), smoke) == null, "cleanup");
        h.succeed();
    }

    @GameTest(template = "empty") public static void ductGaugeNetworkFlow(GameTestHelper h) {
        h.setBlock(P.west(), FluidRegistration.FLUID_TEST_PROVIDER.get());
        h.setBlock(P.east(), FluidRegistration.FLUID_TEST_RECEIVER.get());
        var provider = (FluidTestContent.ProviderEntity) h.getBlockEntity(P.west());
        var receiver = (FluidTestContent.ReceiverEntity) h.getBlockEntity(P.east());
        provider.tank.setFill(600);
        var gauge = place(h, P, DuctsRegistration.GAUGE.get());
        gauge.setFluidType(HbmFluids.FLUE);
        gauge.tick(h.getLevel());
        FluidNodespace.tick(h.getLevel());
        gauge.tick(h.getLevel());
        h.assertTrue(gauge.deltaTick == 600 && receiver.tank.getFill() == 600 && provider.tank.getFill() == 0, "actual mB/t");
        h.succeed();
    }

    @GameTest(template = "empty") public static void ductGaugeSecondAndFacing(GameTestHelper h) {
        var gauge = place(h, P, DuctsRegistration.GAUGE.get());
        for (int i = 0; i < 20; i++) gauge.sample(i, 1L << 32);
        gauge.sample(20, 7);
        var copy = DuctEntity.create(gauge.getBlockPos(), gauge.getBlockState());
        copy.load(gauge.getUpdateTag());
        h.assertTrue(copy.deltaTick == 7 && copy.deltaLastSecond == (20L << 32), "64-bit previous second excludes current tick");
        var state = gauge.getBlockState().setValue(DuctBlock.Gauge.FACE, Direction.NORTH);
        h.assertTrue(state.getBlock().getStateDefinition().getPossibleStates().size() == 6 && state.rotate(Rotation.CLOCKWISE_90).getValue(DuctBlock.Gauge.FACE) == Direction.EAST, "gauge rotation");
        h.succeed();
    }

    @GameTest(template = "empty") public static void ductCoatingsToolsCopyAndPersistence(GameTestHelper h) {
        var player = h.makeMockPlayer();
        for (Block block : List.of(DuctsRegistration.PAINT.get(), DuctsRegistration.PAINT_EXHAUST.get())) {
            var duct = place(h, P, block);
            var pos = duct.getBlockPos();
            var paint = (DuctBlock.Paint) block;
            h.assertTrue(!duct.allowed(Blocks.GRASS_BLOCK.defaultBlockState()) && !duct.allowed(Blocks.STONE_SLAB.defaultBlockState()) && !duct.allowed(duct.getBlockState()), "invalid coatings");
            var stack = new ItemStack(Blocks.RED_WOOL);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            paint.use(duct.getBlockState(), h.getLevel(), pos, player, InteractionHand.MAIN_HAND, null);
            h.assertTrue(stack.getCount() == 1 && duct.paint.is(Blocks.RED_WOOL), "non-consuming coating");
            var copy = DuctEntity.create(pos, duct.getBlockState());
            copy.load(duct.saveWithoutMetadata());
            h.assertTrue(copy.paint == duct.paint, "NBT");
            paint.onToolUse(h.getLevel(), player, pos, Direction.UP, 0, 0, 0, SpecialToolType.DEFUSER);
            h.assertTrue(duct.getBlockState().getValue(DuctBlock.Paint.HIDDEN) && duct.paint != null, "hide port");
            paint.onToolUse(h.getLevel(), player, pos, Direction.UP, 0, 0, 0, SpecialToolType.SCREWDRIVER);
            h.assertTrue(duct.paint == null, "clear coating");
            duct.pasteSettings(copy.getSettings());
            h.assertTrue(duct.paint == copy.paint, "paste coating");
            var drops = Block.getDrops(duct.getBlockState(), h.getLevel(), pos, duct);
            h.assertTrue(drops.size() == 1 && ItemStack.matches(drops.get(0), new ItemStack(block)), "plain drop");
        }
        h.succeed();
    }

    @GameTest(template = "empty") public static void ductRecipesAndRecycling(GameTestHelper h) {
        for (String id : List.of("fluid_duct_paintable", "fluid_duct_paintable_block_exhaust", "fluid_duct_gauge", "fluid_valve", "fluid_switch")) {
            var recipe = h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm", "ducts1/" + id)).orElseThrow();
            h.assertTrue(recipe.getResultItem(h.getLevel().registryAccess()).getCount() == (id.contains("paintable") ? 8 : 1), id);
        }
        for (Block block : List.of(DuctsRegistration.BOX.get(), DuctsRegistration.EXHAUST.get())) {
            boolean box = block == DuctsRegistration.BOX.get();
            for (int meta = 0; meta < 15; meta += box ? 1 : 3) {
                ItemStack stack = DuctsRegistration.stack(block, meta, box ? 1 : 8);
                var recipes = AnvilRecipes.selectableRecipes();
                h.assertTrue(recipes.stream().anyMatch(r -> r.tierLower == 2 && ItemStack.matches(r.output.get(0).stack, stack)), "construction " + meta);
                h.assertTrue(recipes.stream().anyMatch(r -> r.tierLower == 2 && r.input.get(0).matches(stack) && r.input.get(0).stacksize == stack.getCount()
                        && r.output.size() == (box ? 1 : 2)), "recycling " + meta);
            }
        }
        h.succeed();
    }
}
