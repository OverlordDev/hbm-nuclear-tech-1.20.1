package com.hbm.port.energy.wiring2;

import com.hbm.port.HbmPort;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.energy.PowerTestContent.ProviderEntity;
import com.hbm.port.energy.PowerTestContent.ReceiverEntity;
import com.hbm.port.energy.UniNodespace;
import com.hbm.port.energy.wiring.WiringEntity;
import com.hbm.port.energy.wiring.WiringRegistration;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.material.tool.special.SpecialToolType;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Wiring2GameTests {
    private static final BlockPos BASE = new BlockPos(4, 1, 4);
    private static final BlockPos CENTER = new BlockPos(1, 1, 1);

    @GameTest(template = "empty", batch = "wiring2")
    public static void distributionRegistry(GameTestHelper h) {
        var entries = Wiring2Registration.BLOCKS.getEntries();
        h.assertTrue(entries.size() == 10, "block count");
        for (var entry : entries) {
            Block block = entry.get();
            h.assertTrue(entry.getId().equals(ForgeRegistries.ITEMS.getKey(block.asItem())), "item " + entry.getId());
            h.assertTrue(block.defaultDestroyTime() == 5 && block.getExplosionResistance() == 10
                    && block.defaultBlockState().getSoundType() == SoundType.STONE, "properties " + entry.getId());
            var drops = Block.getDrops(block.defaultBlockState(), h.getLevel(), h.absolutePos(CENTER), null);
            h.assertTrue(drops.size() == 1 && drops.get(0).is(block.asItem()) && drops.get(0).getCount() == 1, "drop " + entry.getId());
        }
        h.succeed();
    }

    private static Pylon.Entity pole(BlockPos pos, RegistryObject<Block> type) {
        return new Pylon.Entity(pos, type.get().defaultBlockState());
    }

    @GameTest(template = "empty", batch = "wiring2")
    public static void mediumMountsAndLimits(GameTestHelper h) {
        for (var type : List.of(Wiring2Registration.STEEL, Wiring2Registration.WOOD, Wiring2Registration.STEEL_T, Wiring2Registration.WOOD_T)) {
            var e = pole(BASE, type);
            boolean transformer = type == Wiring2Registration.STEEL_T || type == Wiring2Registration.WOOD_T;
            h.assertTrue(e.width() == 3 && e.sides().length == (transformer ? 1 : 0), "triple ports");
            for (Direction side : Direction.values()) h.assertTrue(e.canConnect(side) == (transformer && side == Direction.SOUTH), "side " + side);
            for (int i = 0; i < 3; i++) h.assertTrue(e.mount(i).equals(new Vec3(4.5, 8.5, 4.5 - i)), "mount " + i);
            h.assertTrue(e.connect(e) == 2 && e.connect(pole(BASE.east(45), type)) == 0
                    && e.connect(pole(BASE.east(46), type)) == 3 && e.connect(pole(BASE.east(), Wiring2Registration.LARGE)) == 1, "45m triple");
        }
        h.succeed();
    }

    @GameTest(template = "assemblyfactory_layout", batch = "wiring2")
    public static void largeFootprintAndQuadLinks(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(BASE);
        Block large = Wiring2Registration.LARGE.get();
        h.setBlock(BASE, large);
        large.setPlacedBy(level, pos, large.defaultBlockState(), null, ItemStack.EMPTY);
        var e = (Pylon.Entity) level.getBlockEntity(pos);
        h.assertTrue(e.width() == 4 && e.sides().length == 0, "wire-only quad");
        for (int i = 0; i < 4; i++) h.assertTrue(e.mount(i).equals(Vec3.atBottomCenterOf(pos).add(i < 2 ? 3.375 : -3.375,
                i % 2 == 0 ? 12.3125 : 10.6875, 0)), "quad mount " + i);
        var remote = pole(BASE, Wiring2Registration.LARGE);
        h.assertTrue(remote.connect(pole(BASE.east(100), Wiring2Registration.LARGE)) == 0
                && remote.connect(pole(BASE.east(101), Wiring2Registration.LARGE)) == 3, "100m");
        h.setBlock(BASE.west(3), WiringRegistration.SUBSTATION.get());
        var station = (WiringEntity) level.getBlockEntity(pos.west(3));
        h.assertTrue(station.connect(e) == 0 && e.connect(station) == 0
                && station.connect(pole(pos.east(20), Wiring2Registration.LARGE)) == 3, "substation range");
        BlockPos top = pos.above(13).east().south();
        h.assertTrue(level.getBlockState(top).getValue(Pylon.INDEX) == 125 && level.getBlockEntity(top) == null, "3x14x3");
        level.removeBlock(top, false);
        h.assertTrue(level.isEmptyBlock(pos) && level.isEmptyBlock(pos.west().north()), "large cleanup");
        h.succeed();
    }

    @GameTest(template = "assemblyfactory_layout", batch = "wiring2")
    public static void mediumTransformerTransfer(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos pos = h.absolutePos(BASE);
        var a = Wiring2Registration.WOOD_T.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST);
        var b = Wiring2Registration.STEEL_T.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST);
        h.setBlock(BASE.west(2), a);
        h.setBlock(BASE.east(2), b);
        a.getBlock().setPlacedBy(level, pos.west(2), a, null, ItemStack.EMPTY);
        b.getBlock().setPlacedBy(level, pos.east(2), b, null, ItemStack.EMPTY);
        var left = (Pylon.Entity) level.getBlockEntity(pos.west(2));
        var right = (Pylon.Entity) level.getBlockEntity(pos.east(2));
        h.setBlock(BASE.west(3), EnergyRegistration.POWER_TEST_PROVIDER.get());
        h.setBlock(BASE.east(3), EnergyRegistration.POWER_TEST_RECEIVER.get());
        ((ProviderEntity) level.getBlockEntity(pos.west(3))).power = 731;
        WiringEntity.serverTick(level, left.getBlockPos(), a, left);
        WiringEntity.serverTick(level, right.getBlockPos(), b, right);
        UniNodespace.tick(level);
        h.assertTrue(left.connect(right) == 0, "live triple link");
        UniNodespace.tick(level);
        h.assertTrue(((ReceiverEntity) level.getBlockEntity(pos.east(3))).power == 731, "transformer transfer");
        level.removeBlock(left.getBlockPos().above(6), false);
        h.assertTrue(UniNodespace.getNode(level, left.getBlockPos()) == null
                && UniNodespace.getNode(level, right.getBlockPos()).wireLinks.isEmpty(), "dummy break and reciprocal unlink");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wiring2")
    public static void boxSizesAndDrops(GameTestHelper h) {
        var pos = h.absolutePos(CENTER);
        var level = h.getLevel();
        for (int i = 0; i <= 4; i++) {
            var state = Wiring2Registration.BOX.get().defaultBlockState().setValue(BranchCable.SIZE, i);
            h.setBlock(CENTER, state);
            var shape = state.getShape(level, pos).bounds();
            h.assertTrue(shape.minX == (2 + i) / 16.0 && shape.maxY == (14 - i) / 16.0, "box size " + i);
            var drop = Block.getDrops(state, level, pos, level.getBlockEntity(pos)).get(0);
            h.assertTrue(ItemStack.isSameItemSameTags(drop, Wiring2Registration.box(i, 1)), "size drop " + i);
        }
        h.setBlock(CENTER.east(), Wiring2Registration.COATED.get());
        var state = level.getBlockState(pos);
        h.assertTrue(state.getCollisionShape(level, pos).bounds().getXsize() == 1, "one connection extends both ends");
        h.setBlock(CENTER.south(), Wiring2Registration.CLASSIC.get());
        h.assertTrue(state.getCollisionShape(level, pos).toAabbs().size() > 1 && state.getShape(level, pos).bounds().minX == 0.375, "elbow");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wiring2")
    public static void classicAndCoatedNetwork(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(CENTER);
        h.setBlock(CENTER, Wiring2Registration.CLASSIC.get());
        h.setBlock(CENTER.east(), Wiring2Registration.COATED.get());
        var bounds = level.getBlockState(pos).getCollisionShape(level, pos).bounds();
        h.assertTrue(bounds.minX == 5.5 / 16 && bounds.maxX == 1 && bounds.maxY == 10.5 / 16, "classic connected arm");
        var classic = (DistributionEntity) level.getBlockEntity(pos);
        var coated = (DistributionEntity) level.getBlockEntity(pos.east());
        classic.tick(level);
        coated.tick(level);
        UniNodespace.tick(level);
        h.assertTrue(classic.getNode().hasValidNet() && classic.getNode().net == coated.getNode().net
                && coated.getNode().connections.length == 6 && coated.getBlockState().isCollisionShapeFullBlock(level, pos.east()), "coated conductor");
        level.removeBlock(pos.east(), false);
        h.assertTrue(UniNodespace.getNode(level, pos.east()) == null && level.getBlockState(pos).getShape(level, pos).bounds().maxX == 10.5 / 16, "arm retract");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wiring2")
    public static void gaugeRolloverAndRadio(GameTestHelper h) {
        h.setBlock(CENTER, Wiring2Registration.GAUGE.get());
        var level = h.getLevel();
        var e = (DistributionEntity.Gauge) level.getBlockEntity(h.absolutePos(CENTER));
        e.tick(level);
        UniNodespace.tick(level);
        e.getNode().net.energyTracker = 9876543210L;
        e.tick(level);
        h.assertTrue(e.deltaTick == 9876543210L && !e.getBlockState().hasAnalogOutputSignal(), "HE tracker");
        e.sample(20, 1);
        for (int i = 21; i < 40; i++) e.sample(i, 2);
        e.sample(40, 7);
        h.assertTrue("39".equals(e.provideRORValue("VAL:deltasecond")) && "7".equals(e.provideRORValue("VAL:deltatick"))
                && e.deltaSecond == 7 && e.provideRORValue("VAL:unknown") == null, "previous second and current tick");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wiring2")
    public static void paintAndTools(GameTestHelper h) {
        var block = (DistributionBlock.Paint) Wiring2Registration.PAINT.get();
        var pos = h.absolutePos(CENTER);
        var level = h.getLevel();
        h.setBlock(CENTER, block);
        var e = (DistributionEntity) level.getBlockEntity(pos);
        var player = h.makeMockPlayer();
        var hand = InteractionHand.MAIN_HAND;
        player.setItemInHand(hand, new ItemStack(Items.BRICKS, 3));
        h.assertTrue(!e.allowed(Blocks.GRASS_BLOCK) && !e.allowed(block) && !e.allowed(Blocks.OAK_SLAB), "invalid paints");
        h.assertTrue(block.use(e.getBlockState(), level, pos, player, hand, null).consumesAction()
                && player.getItemInHand(hand).getCount() == 3 && e.paint == Blocks.BRICKS, "paint click");
        var copy = new DistributionEntity(pos, e.getBlockState());
        copy.load(e.saveWithoutMetadata());
        h.assertTrue(copy.paint == Blocks.BRICKS, "paint persistence");
        block.onToolUse(level, player, pos, Direction.UP, 0, 0, 0, SpecialToolType.DEFUSER);
        h.assertTrue(level.getBlockState(pos).getValue(DistributionBlock.Paint.HIDDEN), "port toggle");
        block.onToolUse(level, player, pos, Direction.UP, 0, 0, 0, SpecialToolType.SCREWDRIVER);
        h.assertTrue(e.paint == null, "screwdriver");
        e.pasteSettings(copy.getSettings());
        h.assertTrue(e.paint == Blocks.BRICKS, "copy settings");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wiring2")
    public static void distributionRecipes(GameTestHelper h) {
        var level = h.getLevel();
        for (var type : Wiring2Registration.BLOCKS.getEntries()) {
            if (type == Wiring2Registration.LARGE || type == Wiring2Registration.BOX) continue;
            var recipe = level.getRecipeManager().byKey(type.getId()).orElseThrow();
            var result = recipe.getResultItem(level.registryAccess());
            int count = type == Wiring2Registration.COATED || type == Wiring2Registration.PAINT ? 16
                    : type == Wiring2Registration.WOOD || type == Wiring2Registration.STEEL ? 2 : 1;
            h.assertTrue(result.is(type.get().asItem()) && result.getCount() == count, "output " + type.getId());
            for (var ingredient : recipe.getIngredients()) h.assertTrue(ingredient.isEmpty() || ingredient.getItems().length > 0, "empty tag " + type.getId());
        }
        for (String id : List.of("red_cable_from_classic", "cable_switch", "cable_detector")) {
            h.assertTrue(level.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm", id)).isPresent(), id);
        }
        var recipes = AnvilRecipes.selectableRecipes();
        var large = recipes.stream().filter(r -> r.getDisplay().is(Wiring2Registration.LARGE.get().asItem())).findFirst().orElseThrow();
        h.assertTrue(large.tierLower == 2 && large.input.stream().map(i -> i.stacksize).toList().equals(List.of(2, 8, 8, 4)), "large anvil");
        for (int size = 0; size <= 4; size++) {
            var stack = Wiring2Registration.box(size, 16);
            h.assertTrue(recipes.stream().anyMatch(r -> r.tierLower == 2 && ItemStack.matches(r.getDisplay(), stack)), "box build " + size);
            h.assertTrue(recipes.stream().anyMatch(r -> r.tierLower == 2 && r.input.size() == 1 && r.input.get(0).stacksize == 16
                    && r.input.get(0).matches(stack) && r.output.size() == 2), "recycle " + size);
        }
        h.succeed();
    }
}
