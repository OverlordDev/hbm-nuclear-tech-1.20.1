package com.hbm.port.block.machines3;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.item.HbmStamps;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.assembly.AssemblyEntity;
import com.hbm.port.machine.assembly.AssemblyRecipes;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.foundry.ItemMold;
import com.hbm.port.machine.foundry.MoltenMaterials;
import com.hbm.port.machine.foundry.MoltenStack;
import com.hbm.port.machine.press.PressEntity;
import com.hbm.port.machine.press.PressRegistration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm")
@PrefixGameTestTemplate(false)
public final class Machines3GameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static MachineEntity place(GameTestHelper h, Block block) {
        h.setBlock(POS, block);
        return (MachineEntity) h.getBlockEntity(POS);
    }

    @GameTest(template = "empty", batch = "machines3") public static void machines3Values(GameTestHelper h) {
        var blocks = List.of(Machines3Registration.MILL, Machines3Registration.CASTER, Machines3Registration.THRESHER,
                Machines3Registration.INTAKE, Machines3Registration.PREHEATER, Machines3Registration.VENDING);
        int[] cells = {75, 22, 1, 4, 1, 2};
        for (int i = 0; i < blocks.size(); i++) {
            Block block = blocks.get(i).get();
            var state = block.defaultBlockState();
            h.assertTrue(block.asItem() == Machines3Registration.item(blocks.get(i).getId().getPath()), "block item " + i);
            h.assertTrue(state.is(BlockTags.MINEABLE_WITH_PICKAXE), "pickaxe tag " + i);
            h.assertTrue(state.getDestroySpeed(h.getLevel(), h.absolutePos(POS)) == (i == 3 ? 10 : 5)
                    && block.getExplosionResistance() == (i == 0 ? 100 : i == 3 ? 20 : 10), "strength " + i);
            h.assertTrue(state.getLightEmission() == 0 && state.getSoundType() == SoundType.STONE, "light and step sound " + i);
            if (i != 4) h.assertTrue(MachineBlock.cells(state, POS).stream().distinct().count() == cells[i], "footprint " + i);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines3") public static void machines3Placement(GameTestHelper h) {
        var state = Machines3Registration.INTAKE.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH);
        var pos = h.absolutePos(POS);
        var level = h.getLevel();
        level.setBlockAndUpdate(pos, state);
        state.getBlock().setPlacedBy(level, pos, state, h.makeMockPlayer(), new ItemStack(state.getBlock()));
        MachineEntity corner = (MachineEntity) level.getBlockEntity(pos.north().west());
        corner.load(corner.saveWithoutMetadata());
        corner.setPower(2000);
        h.assertTrue(corner.root() == level.getBlockEntity(pos) && corner.root().power == 2000, "south footprint and shared power");
        level.removeBlock(pos.west(), false);
        h.assertTrue(level.isEmptyBlock(pos) && level.isEmptyBlock(pos.north()) && level.isEmptyBlock(pos.north().west()), "intake teardown");
        var caster = Machines3Registration.CASTER.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH);
        h.assertTrue(MachineBlock.cells(caster, pos).contains(pos.south(6).east())
                && MachineBlock.cells(caster, pos).contains(pos.south().east().above(2)), "caster end and upper corner");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines3") public static void machines3Intake(GameTestHelper h) {
        MachineEntity m = place(h, Machines3Registration.INTAKE.get());
        h.assertTrue(m.getMaxPower() == 2000 && !m.canConnect(Direction.UP) && m.canConnect(HbmFluids.AIR, Direction.WEST), "horizontal air");
        m.setPower(99);
        m.tick();
        h.assertTrue(m.output.getFill() == 0 && m.power == 99, "threshold");
        m.setPower(200);
        m.tick();
        m.tick();
        h.assertTrue(m.output.getFill() == 1000 && m.power == 0, "full tank still consumes power");
        m.useUpFluid(HbmFluids.AIR, 0, 300);
        h.assertTrue(m.saveWithoutMetadata().getInt("compair") == 700, "saved air");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines3") public static void machines3MillCycle(GameTestHelper h) {
        MachineEntity m = place(h, Machines3Registration.MILL.get());
        m.recipe = RockRecipes.ALL.get(0);
        m.recipe.configure(m);
        m.inventory.setItem(2, new ItemStack(Items.COBBLESTONE, 2));
        m.setPower(2500);
        m.input.setFill(500);
        for (int i = 0; i < 99; i++) m.tick();
        h.assertTrue(m.power == 25 && m.inventory.getItem(5).isEmpty() && m.input.getFill() == 500, "99 ticks");
        m.tick();
        h.assertTrue(m.power == 0 && m.input.getFill() == 250 && m.output.getFill() == 250 && m.output.getTankType() == HbmFluids.COLLOID, "liquid balance");
        h.assertTrue(m.inventory.getItem(5).is(Items.GRAVEL) || m.inventory.getItem(5).is(Machines3Registration.item("powder_quartz")), "weighted drop");
        m.setPower(25);
        m.tick();
        h.assertTrue(m.power == 25, "occupied random output");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines3") public static void machines3ClayAndReload(GameTestHelper h) {
        MachineEntity m = place(h, Machines3Registration.MILL.get());
        h.assertTrue(RockRecipes.ALL.size() == 9, "supported recipes");
        for (RockRecipes recipe : RockRecipes.ALL) for (var drop : recipe.drops()) h.assertTrue(Machines3Registration.item(drop.item()) != Items.AIR, drop.item());
        m.recipe = RockRecipes.ALL.get(7);
        m.recipe.configure(m);
        h.assertTrue(m.input.getMaxFill() == 5000 && m.output.getMaxFill() == 4000, "clay tank size");
        m.input.setFill(2500);
        m.inventory.setItem(2, new ItemStack(Items.SAND, 2));
        for (int j = 0; j < 2; j++) {
            m.setPower(2500);
            for (int i = 0; i < 100; i++) m.tick();
            m.load(m.saveWithoutMetadata());
        }
        h.assertTrue(m.inventory.getItem(5).is(Items.CLAY_BALL) && m.inventory.getItem(5).getCount() == 4 && m.input.getFill() == 0, "clay conversion");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines3") public static void machines3CasterFlush(GameTestHelper h) {
        MachineEntity m = place(h, Machines3Registration.CASTER.get());
        h.assertTrue(m.capacity() == 50000 && m.input.getMaxFill() == 64000 && m.output.getMaxFill() == 64000, "empty capacity");
        m.inventory.setItem(0, ItemMold.stackFor(ItemMold.moldById(2)));
        m.metal = MoltenMaterials.IRON;
        m.amount = 72;
        m.input.setFill(360);
        m.cast(199);
        h.assertTrue(m.capacity() == 720 && m.amount == 72, "early flush");
        m.cast(200);
        h.assertTrue(m.amount == 0 && m.input.getFill() == 0 && m.output.getFill() == 360 && m.inventory.getItem(1).is(Items.IRON_INGOT), "single ingot");
        m.load(m.saveWithoutMetadata());
        h.assertTrue(m.lastProgressTick == 200 && m.output.getTankType() == HbmFluids.SPENTSTEAM, "steam reload");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines3") public static void machines3CasterPour(GameTestHelper h) {
        MachineEntity m = place(h, Machines3Registration.CASTER.get());
        var pos = m.core.above(2);
        h.getLevel().setBlockAndUpdate(pos, m.getBlockState().setValue(MachineBlock.PART, true));
        MachineEntity port = (MachineEntity) h.getLevel().getBlockEntity(pos);
        port.core = m.core;
        m.inventory.setItem(0, ItemMold.stackFor(ItemMold.moldById(2)));
        MoltenStack stack = new MoltenStack(MoltenMaterials.IRON, 650);
        h.assertTrue(!port.canAcceptPartialPour(h.getLevel(), pos, 0, 0, 0, Direction.DOWN, stack), "side check");
        h.assertTrue(port.pour(h.getLevel(), pos, 0, 0, 0, Direction.UP, stack).amount == 2 && m.amount == 648, "nine mold limit");
        m.input.setFill(3240);
        m.cast(m.lastProgressTick);
        h.assertTrue(m.inventory.getItem(1).getCount() == 9 && m.output.getFill() == 3240, "instant batch");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines3") public static void machines3ThresherMotion(GameTestHelper h) {
        MachineEntity m = place(h, Machines3Registration.THRESHER.get());
        h.assertTrue(m.input.getTankType() == HbmFluids.WOODOIL && m.input.getMaxFill() == 100, "fuel tank");
        m.input.setFill(2);
        Thresher.tick(m, 20);
        h.assertTrue(m.on && m.input.getFill() == 1 && m.angle == 1.375F, "extension");
        m.suspended = true;
        Thresher.tick(m, 40);
        m.load(m.saveWithoutMetadata());
        h.assertTrue(m.suspended && m.input.getFill() == 1 && m.angle == 1.375F, "suspended");
        m.suspended = false;
        m.phase = 2;
        Thresher.tick(m, 41);
        h.assertTrue(m.angle == 0 && m.delay >= 200 && m.delay < 300, "retraction");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines3") public static void machines3ThresherReplants(GameTestHelper h) {
        MachineEntity m = place(h, Machines3Registration.THRESHER.get());
        BlockPos crop = m.core.east();
        h.getLevel().setBlockAndUpdate(crop.below(), Blocks.FARMLAND.defaultBlockState());
        h.getLevel().setBlockAndUpdate(crop, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7));
        Thresher.harvest(m, crop, true);
        h.assertTrue(h.getLevel().getBlockState(crop).equals(Blocks.WHEAT.defaultBlockState()), "wheat reset");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines3") public static void machines3Preheat(GameTestHelper h) {
        h.setBlock(POS, PressRegistration.PRESS.get());
        PressEntity press = (PressEntity) h.getBlockEntity(POS);
        press.setItem(1, new ItemStack(HbmStamps.STAMP_IRON_PLATE.get()));
        press.setItem(2, new ItemStack(HbmPort.INGOT_COPPER.get()));
        press.burnTime = 200;
        h.setBlock(POS.east(), Machines3Registration.PREHEATER.get());
        h.setBlock(POS.south(), Machines3Registration.PREHEATER.get());
        PressEntity.tick(h.getLevel(), press.getBlockPos(), press.getBlockState(), press);
        h.assertTrue(press.speed == 4 && press.burnTime == 200, "preheat does not stack");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines3") public static void machines3Vending(GameTestHelper h) {
        var state = Machines3Registration.VENDING.get().defaultBlockState().setValue(MachineBlock.SNACKS, true);
        h.setBlock(POS, state);
        var m = (MachineEntity) h.getBlockEntity(POS);
        state.getBlock().setPlacedBy(h.getLevel(), m.core, state, h.makeMockPlayer(), new ItemStack(state.getBlock()));
        var top = h.getLevel().getBlockState(m.core.above());
        var drop = Block.getDrops(top, h.getLevel(), m.core.above(), h.getLevel().getBlockEntity(m.core.above())).get(0);
        h.assertTrue(drop.getOrCreateTagElement("BlockStateTag").getString("snacks").equals("true"), "variant drop");
        h.assertTrue(VendingOffers.SODA.stream().mapToInt(VendingOffers::weight).sum() == 47
                && VendingOffers.SNACKS.stream().mapToInt(VendingOffers::weight).sum() == 40, "offer weights");
        h.assertTrue(!VendingOffers.roll(true, h.getLevel().random).isEmpty(), "snack stock");
        h.getLevel().removeBlock(m.core.above(), false);
        h.assertTrue(h.getLevel().isEmptyBlock(m.core), "upper half teardown");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines3") public static void machines3CasterAssembly(GameTestHelper h) {
        h.setBlock(POS, AssemblyRegistration.ASSEMBLY_MACHINE.get());
        var entity = (AssemblyEntity) h.getBlockEntity(POS);
        entity.setRecipe(Machines3Registration.STRAND_RECIPE.toString());
        var recipe = entity.getRecipe();
        h.assertTrue(entity.recipeIndex() >= 0 && recipe != null, "select caster without blueprint");
        int[] counts = {16, 6, 2, 2, 8};
        for (int i = 0; i < counts.length; i++) {
            var items = recipe.input(i).getItems();
            h.assertTrue(items.length > 0 && !items[0].isEmpty(), "caster ingredient " + i);
            entity.setItem(AssemblyEntity.SLOT_INPUT + i, items[0].copyWithCount(counts[i]));
        }
        entity.setPower(20000);
        for (int i = 0; i < 200; i++) AssemblyEntity.serverTick(h.getLevel(), entity.getBlockPos(), entity.getBlockState(), entity);
        h.assertTrue(entity.getItem(AssemblyEntity.SLOT_OUTPUT).is(Machines3Registration.CASTER.get().asItem()) && entity.power() == 0, "caster assembly cycle");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines3") public static void machines3MenusAndRecipes(GameTestHelper h) {
        var player = h.makeMockPlayer();
        MachineMenu mill = new MachineMenu(0, player.getInventory(), place(h, Machines3Registration.MILL.get()));
        h.assertTrue(mill.slots.size() == 44 && mill.getSlot(0).x == 152 && mill.getSlot(7).x == 116 && mill.getSlot(8).y == 138, "mill slots");
        MachineMenu caster = new MachineMenu(1, player.getInventory(), place(h, Machines3Registration.CASTER.get()));
        h.assertTrue(caster.slots.size() == 43 && caster.getSlot(0).x == 57 && caster.getSlot(6).y == 62 && caster.getSlot(7).y == 132, "caster slots");
        var recipe = AssemblyRecipes.available(h.getLevel(), null).stream().filter(r -> r.getId().equals(Machines3Registration.STRAND_RECIPE)).findFirst().orElseThrow();
        h.assertTrue(recipe.duration() == 200 && recipe.power() == 100 && recipe.inputCount() == 5 && recipe.input(4).test(new ItemStack(Machines3Registration.item("concrete"))), "caster construction");
        var selectable = AnvilRecipes.selectableRecipes();
        var thresher = selectable.get(AnvilRecipes.availableRecipes().size());
        h.assertTrue(thresher.getDisplay().is(Machines3Registration.THRESHER.get().asItem()) && thresher.tierLower == 2
                && selectable.get(AnvilRecipes.indexOf(thresher)) == thresher, "tier two thresher packet index");
        for (String id : List.of("machine_intake", "press_preheater")) h.assertTrue(h.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", id)).isPresent(), id);
        h.succeed();
    }
}
