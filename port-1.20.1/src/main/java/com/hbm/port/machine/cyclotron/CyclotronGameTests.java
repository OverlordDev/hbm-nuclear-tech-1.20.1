package com.hbm.port.machine.cyclotron;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the cyclotron/PUREX slice: the original 5 x 3 x 5 and 5 x 5 x 5 multiblocks,
 * the twelve and sixteen port connections, the 28 ported cyclotron recipes against 42 original
 * lines, the 30 ported PUREX recipes against the 52 original entries and the 22-recipe skip list,
 * the original power/time/coolant values, the stops, the NBT keys and both 1.20 menus.
 *
 * <p>The template is the 17 x 16 x 17 all-air {@code oil_layout}; the cores sit at relative y 5 so
 * the five-block PUREX height fits.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class CyclotronGameTests {
    private static final Direction FACING = Direction.NORTH;
    private static final BlockPos CORE = new BlockPos(8, 5, 8);
    private static final String UZH = "hbm:purex/uzh";

    @GameTest(template = "oil_layout")
    public static void blocksKeepOriginalPropertiesAndLoot(GameTestHelper helper) {
        BlockState cyclotron = CyclotronRegistration.MACHINE_CYCLOTRON.get().defaultBlockState();
        BlockState cyclotronPart = CyclotronRegistration.MACHINE_CYCLOTRON_PART.get().defaultBlockState();
        BlockState purex = CyclotronRegistration.MACHINE_PUREX.get().defaultBlockState();
        BlockState purexPart = CyclotronRegistration.MACHINE_PUREX_PART.get().defaultBlockState();

        if (cyclotron.getBlock().defaultDestroyTime() != 5.0F || cyclotronPart.getBlock().defaultDestroyTime() != 5.0F
                || purex.getBlock().defaultDestroyTime() != 5.0F || purexPart.getBlock().defaultDestroyTime() != 5.0F) {
            helper.fail("A machine block does not keep the original hardness 5"); return;
        }
        if (cyclotron.getBlock().getExplosionResistance() != 10.0F || cyclotronPart.getBlock().getExplosionResistance() != 10.0F) {
            helper.fail("The cyclotron does not keep the original blast resistance 10"); return;
        }
        if (purex.getBlock().getExplosionResistance() != 30.0F || purexPart.getBlock().getExplosionResistance() != 30.0F) {
            helper.fail("The PUREX does not keep the original blast resistance 30"); return;
        }
        for (BlockState state : List.of(cyclotron, cyclotronPart, purex, purexPart)) {
            if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail(state.getBlock() + " is not in the pickaxe tag"); return;
            }
        }
        if (!cyclotronPart.getBlock().getLootTable().equals(BuiltInLootTables.EMPTY)
                || !purexPart.getBlock().getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("An invisible part carries a loot table"); return;
        }
        if (!cyclotron.getBlock().getDescriptionId().equals("block.hbm.machine_cyclotron")) {
            helper.fail("The cyclotron does not use the block.hbm.machine_cyclotron key"); return;
        }
        if (!purex.getBlock().getDescriptionId().equals("block.hbm.machine_purex")) {
            helper.fail("The PUREX does not use the block.hbm.machine_purex key"); return;
        }
        if (!BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(CyclotronRegistration.MACHINE_PUREX_ENTITY.get()).getPath().equals("machine_purex")) {
            helper.fail("The PUREX block entity is not registered as hbm:machine_purex"); return;
        }
        if (!BuiltInRegistries.MENU.getKey(CyclotronRegistration.MACHINE_CYCLOTRON_MENU.get()).getPath().equals("cyclotron")) {
            helper.fail("The cyclotron menu is not registered as hbm:cyclotron"); return;
        }

        for (Block block : new Block[]{CyclotronRegistration.MACHINE_CYCLOTRON.get(), CyclotronRegistration.MACHINE_PUREX.get()}) {
            BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
            helper.getLevel().setBlockAndUpdate(pos, block.defaultBlockState());
            List<ItemStack> drops = Block.getDrops(helper.getLevel().getBlockState(pos), helper.getLevel(), pos, null);
            if (drops.size() != 1 || !drops.get(0).is(block.asItem())) {
                helper.fail(block + " does not drop itself exactly once"); return;
            }
            helper.getLevel().removeBlock(pos, false);
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void buildsAndDismantlesCyclotronMultiblock(GameTestHelper helper) {
        if (!Arrays.equals(CyclotronLayout.DIMENSIONS, new int[]{2, 0, 2, 2, 2, 2}) || CyclotronLayout.OFFSET != 2) {
            helper.fail("The cyclotron dimensions or placement offset differ from MachineCyclotron"); return;
        }
        List<BlockPos> occupied = CyclotronLayout.occupiedPositions(CORE);
        if (occupied.size() != 75) { helper.fail("The cyclotron footprint is " + occupied.size() + " instead of 75"); return; }

        List<CyclotronLayout.Port> literalPorts = List.of(
                new CyclotronLayout.Port(CORE.offset(2, 0, -1), List.of(Direction.EAST)),
                new CyclotronLayout.Port(CORE.offset(2, 0, 0), List.of(Direction.EAST)),
                new CyclotronLayout.Port(CORE.offset(2, 0, 1), List.of(Direction.EAST)),
                new CyclotronLayout.Port(CORE.offset(-2, 0, -1), List.of(Direction.WEST)),
                new CyclotronLayout.Port(CORE.offset(-2, 0, 0), List.of(Direction.WEST)),
                new CyclotronLayout.Port(CORE.offset(-2, 0, 1), List.of(Direction.WEST)),
                new CyclotronLayout.Port(CORE.offset(-1, 0, 2), List.of(Direction.SOUTH)),
                new CyclotronLayout.Port(CORE.offset(0, 0, 2), List.of(Direction.SOUTH)),
                new CyclotronLayout.Port(CORE.offset(1, 0, 2), List.of(Direction.SOUTH)),
                new CyclotronLayout.Port(CORE.offset(-1, 0, -2), List.of(Direction.NORTH)),
                new CyclotronLayout.Port(CORE.offset(0, 0, -2), List.of(Direction.NORTH)),
                new CyclotronLayout.Port(CORE.offset(1, 0, -2), List.of(Direction.NORTH)));
        if (!CyclotronLayout.ports(CORE).equals(literalPorts)) {
            helper.fail("The twelve port definitions differ from TileEntityMachineCyclotron.getPorts"); return;
        }
        if (CyclotronLayout.portPositions(CORE).size() != 12) { helper.fail("The ports do not share twelve cells"); return; }

        CyclotronEntity cyclotron = buildCyclotron(helper, CORE, FACING);
        if (cyclotron == null) { helper.fail("Cyclotron core was not created at " + CORE); return; }

        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(CyclotronRegistration.MACHINE_CYCLOTRON.get())) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(CyclotronRegistration.MACHINE_CYCLOTRON_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!CyclotronPartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean shouldBePort = CyclotronLayout.isPortOffset(pos.getX() - CORE.getX() + 2, pos.getY() - CORE.getY(), pos.getZ() - CORE.getZ() + 2);
            if (state.getValue(CyclotronPartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof CyclotronPartEntity)) {
                    helper.fail("Port part at " + pos + " has no proxy entity"); return;
                }
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port part at " + pos + " carries a block entity"); return;
            }
        }

        List<CyclotronLayout.Port> actual = cyclotron.getPorts();
        if (actual.size() != 12) { helper.fail("getPorts returned " + actual.size() + " entries"); return; }
        for (int i = 0; i < 12; i++) {
            CyclotronLayout.Port expected = literalPorts.get(i);
            CyclotronLayout.Port found = actual.get(i);
            if (!found.pos().equals(helper.absolutePos(expected.pos())) || !found.directions().equals(expected.directions())) {
                helper.fail("getPorts entry " + i + " does not match the original position/direction"); return;
            }
        }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.above()), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }

        cyclotron = buildCyclotron(helper, CORE, FACING);
        if (cyclotron == null) { helper.fail("Cyclotron core was not rebuilt"); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void buildsAndDismantlesPurexMultiblock(GameTestHelper helper) {
        if (!Arrays.equals(PurexLayout.DIMENSIONS, new int[]{4, 0, 2, 2, 2, 2}) || PurexLayout.OFFSET != 2) {
            helper.fail("The PUREX dimensions or placement offset differ from MachinePUREX"); return;
        }
        List<BlockPos> occupied = PurexLayout.occupiedPositions(CORE);
        if (occupied.size() != 125) { helper.fail("The PUREX footprint is " + occupied.size() + " instead of 125"); return; }
        if (PurexLayout.portPositions(CORE).size() != 16) { helper.fail("The PUREX ports do not share sixteen cells"); return; }

        List<CyclotronLayout.Port> ports = PurexLayout.ports(CORE);
        if (ports.size() != 16) { helper.fail("The PUREX has " + ports.size() + " port definitions instead of 16"); return; }
        if (!ports.get(3).directions().equals(List.of(Direction.EAST, Direction.SOUTH))
                || !ports.get(7).directions().equals(List.of(Direction.WEST, Direction.SOUTH))
                || !ports.get(11).directions().equals(List.of(Direction.WEST, Direction.NORTH))
                || !ports.get(15).directions().equals(List.of(Direction.EAST, Direction.NORTH))) {
            helper.fail("The four dual-direction corner ports differ from TilePortShapes.purex"); return;
        }

        PurexEntity purex = buildPurex(helper, CORE, FACING);
        if (purex == null) { helper.fail("PUREX core was not created at " + CORE); return; }

        int portCells = 0;
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(CyclotronRegistration.MACHINE_PUREX.get())) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(CyclotronRegistration.MACHINE_PUREX_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!PurexPartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean shouldBePort = PurexLayout.isPortOffset(pos.getX() - CORE.getX() + 2, pos.getY() - CORE.getY(), pos.getZ() - CORE.getZ() + 2);
            if (state.getValue(PurexPartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort) {
                portCells++;
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof PurexPartEntity)) {
                    helper.fail("Port part at " + pos + " has no proxy entity"); return;
                }
            }
        }
        if (portCells != 16) { helper.fail("The PUREX has " + portCells + " port parts instead of 16"); return; }
        if (purex.getPorts().size() != 16) { helper.fail("getPorts returned " + purex.getPorts().size() + " entries"); return; }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.offset(2, 4, 2)), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }

        buildPurex(helper, CORE, FACING);
        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cyclotronRecipesKeepOriginalValues(GameTestHelper helper) {
        if (CyclotronRecipes.ENUMERATED_RECIPES != 42) { helper.fail("The original cyclotron table has 42 recipes"); return; }
        if (CyclotronRecipes.examinedCount() != 42) { helper.fail("Examined " + CyclotronRecipes.examinedCount() + " recipes instead of 42"); return; }
        if (CyclotronRecipes.portedCount() != 40) { helper.fail("Ported " + CyclotronRecipes.portedCount() + " recipes instead of 40"); return; }
        if (CyclotronRecipes.skippedCount() != 2) { helper.fail("Skipped " + CyclotronRecipes.skippedCount() + " recipes instead of 2"); return; }
        Map<String, Integer> skipped = CyclotronRecipes.skippedReasons();
        if (skipped.getOrDefault("part_lithium", 0) != 0 || skipped.getOrDefault("dustPhosphorus", 0) != 2) {
            helper.fail("The skip list is not the two phosphorus lines: " + skipped); return;
        }

        CyclotronRecipes.Result result = CyclotronRecipes.getOutput(itemStack("powder_quartz"), itemStack("part_beryllium"));
        if (result == null) { helper.fail("part_beryllium + quartz dust does not match a recipe"); return; }
        if (!result.output().is(item("sulfur")) || result.output().getCount() != 1) {
            helper.fail("The beryllium/quartz recipe does not produce one sulfur"); return;
        }
        if (result.antimatter() != 25) { helper.fail("The beryllium/quartz recipe yields " + result.antimatter() + " antimatter instead of 25"); return; }

        CyclotronRecipes.Result tennessine = CyclotronRecipes.getOutput(itemStack("pellet_charged"), itemStack("part_plutonium"));
        if (tennessine == null || !tennessine.output().is(item("nugget_schrabidium")) || tennessine.antimatter() != 1_000) {
            helper.fail("The charged-pellet recipe is not nugget_schrabidium with 1000 antimatter"); return;
        }
        CyclotronRecipes.Result lithium = CyclotronRecipes.getOutput(itemStack("powder_quartz"), itemStack("part_lithium"));
        if (lithium == null || !lithium.output().is(item("powder_fire")) || lithium.antimatter() != 50) {
            helper.fail("The lithium/quartz recipe is not powder_fire with 50 antimatter"); return;
        }
        if (CyclotronRecipes.getOutput(new ItemStack(Items.DIRT), itemStack("part_beryllium")) != null) {
            helper.fail("The cyclotron accepts an unrelated item as a target"); return;
        }
        if (CyclotronRecipes.isParticle(itemStack("part_carbon")) != true || CyclotronRecipes.isTarget(itemStack("powder_quartz")) != true) {
            helper.fail("The particle/target slot tests do not recognise ported items"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void purexRecipesKeepOriginalValues(GameTestHelper helper) {
        if (PurexRecipes.all(helper.getLevel()).size() != 50) {
            helper.fail("Loaded " + PurexRecipes.all(helper.getLevel()).size() + " PUREX recipes instead of 50"); return;
        }
        if (PurexRecipes.ORIGINAL_RECIPES != 52) { helper.fail("The original PUREX table has 52 entries"); return; }
        if (PurexRecipes.SKIPPED_NAMES.size() != 2) { helper.fail("The PUREX skip list is not 2 entries"); return; }

        PurexRecipe uzh = PurexRecipes.byName(helper.getLevel(), "purex.uzh");
        if (uzh == null) { helper.fail("purex.uzh is not loaded"); return; }
        if (!uzh.getId().toString().equals(UZH)) { helper.fail("purex.uzh has id " + uzh.getId()); return; }
        if (uzh.itemInputCount() != 2 || uzh.itemInput(0).count() != 1 || uzh.itemInput(1).count() != 3) {
            helper.fail("purex.uzh is not one uranium fuel billet plus three zirconium billets"); return;
        }
        if (!uzh.itemInput(0).ingredient().test(itemStack("billet_uranium_fuel"))
                || !uzh.itemInput(1).ingredient().test(itemStack("billet_zirconium"))) {
            helper.fail("purex.uzh does not accept its original items"); return;
        }
        if (uzh.fluidInputCount() != 2 || uzh.fluidInput(0).fluid() != HbmFluids.NITRIC_ACID || uzh.fluidInput(0).amount() != 1_000
                || uzh.fluidInput(1).fluid() != HbmFluids.HYDROGEN || uzh.fluidInput(1).amount() != 4_000) {
            helper.fail("purex.uzh is not 1000 mB nitric acid + 4000 mB hydrogen"); return;
        }
        if (uzh.itemOutputCount() != 1 || !uzh.itemOutput(0).stack().is(item("billet_uzh")) || uzh.itemOutput(0).stack().getCount() != 4) {
            helper.fail("purex.uzh is not four UZH billets"); return;
        }
        if (uzh.duration() != 600 || uzh.power() != 1_000L) { helper.fail("purex.uzh does not keep 600 ticks / 1000 HE/t"); return; }
        if (uzh.autoSwitch() != null || uzh.nameWrapper() != null) { helper.fail("purex.uzh was given an auto-switch group or wrapper"); return; }

        PurexRecipe les = PurexRecipes.byName(helper.getLevel(), "purex.zirnoxles");
        if (les == null) { helper.fail("purex.zirnoxles is not loaded"); return; }
        if (les.itemOutputCount() != 4 || !les.itemOutput(2).stack().is(item("nuclear_waste_tiny"))
                || les.itemOutput(2).stack().getCount() != 1 || !les.itemOutput(3).stack().is(item("nuclear_waste_tiny"))
                || les.itemOutput(3).stack().getCount() != 2) {
            helper.fail("purex.zirnoxles does not keep its two separate tiny-waste outputs"); return;
        }
        if (!"autoswitch.zirnox".equals(les.autoSwitch()) || !"purex.recycle".equals(les.nameWrapper())) {
            helper.fail("purex.zirnoxles lost its auto-switch group or name wrapper"); return;
        }

        PurexRecipe salt = PurexRecipes.byName(helper.getLevel(), "purex.thoriumsalt");
        if (salt == null) { helper.fail("purex.thoriumsalt is not loaded"); return; }
        if (salt.itemOutput(0).chance() != 0.5F || salt.itemOutput(1).chance() != 0.25F) {
            helper.fail("purex.thoriumsalt lost its 50%/25% chances"); return;
        }
        if (salt.fluidInput(0).amount() != 16_000 || salt.fluidOutput(0).fluid() != HbmFluids.THORIUM_SALT
                || salt.fluidOutput(0).amount() != 16_000) {
            helper.fail("purex.thoriumsalt is not 16000 mB depleted salt to 16000 mB thorium salt"); return;
        }

        for (String skipped : PurexRecipes.SKIPPED_NAMES) {
            if (PurexRecipes.byName(helper.getLevel(), skipped) != null) {
                helper.fail("Skipped recipe " + skipped + " is in the recipe manager"); return;
            }
        }
        if (PurexRecipes.group(helper.getLevel(), "autoswitch.zirnox").size() != 9
                || PurexRecipes.group(helper.getLevel(), "autoswitch.pwr").size() != 15
                || PurexRecipes.group(helper.getLevel(), "autoswitch.schrab").size() != 3
                || PurexRecipes.group(helper.getLevel(), "autoswitch.pile").size() != 4
                || PurexRecipes.group(helper.getLevel(), "autoswitch.watz").size() != 10) {
            helper.fail("The auto-switch groups are not 9 zirnox / 15 PWR / 3 schrabidium / 4 pile / 10 watz recipes"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void cyclotronConsumesOriginalPowerCoolantAndTime(GameTestHelper helper) {
        CyclotronEntity cyclotron = buildCyclotron(helper, CORE, FACING);
        if (cyclotron == null) { helper.fail("Cyclotron core was not created"); return; }
        if (CyclotronEntity.MAX_POWER != 100_000_000L || CyclotronEntity.CONSUMPTION != 1_000_000 || CyclotronEntity.DURATION != 690) {
            helper.fail("The cyclotron constants differ from the original"); return;
        }
        if (CyclotronEntity.WATER_CAPACITY != 32_000 || CyclotronEntity.SPENTSTEAM_CAPACITY != 32_000 || CyclotronEntity.AMAT_CAPACITY != 8_000) {
            helper.fail("The cyclotron tank sizes differ from the original"); return;
        }
        cyclotron.setItem(CyclotronEntity.SLOT_PARTICLE, itemStack("part_beryllium"));
        cyclotron.setItem(CyclotronEntity.SLOT_TARGET, itemStack("powder_quartz"));
        cyclotron.tanks[0].setFill(32_000);
        cyclotron.power = CyclotronEntity.MAX_POWER;

        cyclotron.tick();
        if (cyclotron.power != CyclotronEntity.MAX_POWER - 1_000_000) {
            helper.fail("One tick cost " + (CyclotronEntity.MAX_POWER - cyclotron.power) + " HE instead of 1,000,000"); return;
        }
        if (cyclotron.progress != 1) { helper.fail("One tick advanced progress by " + cyclotron.progress + " instead of 1"); return; }
        if (cyclotron.tanks[0].getFill() != 31_500 || cyclotron.tanks[1].getFill() != 500) {
            helper.fail("The coolant loop is not 500 mB water to spent steam per tick"); return;
        }

        int ticks = 1;
        while (ticks < CyclotronEntity.DURATION) {
            cyclotron.power = CyclotronEntity.MAX_POWER;
            cyclotron.tanks[0].setFill(32_000);
            cyclotron.tanks[1].setFill(0);
            cyclotron.tick();
            ticks++;
        }
        if (!cyclotron.getItem(CyclotronEntity.SLOT_OUTPUT).is(item("sulfur"))
                || cyclotron.getItem(CyclotronEntity.SLOT_OUTPUT).getCount() != 1) {
            helper.fail("690 ticks did not produce one sulfur"); return;
        }
        if (!cyclotron.getItem(CyclotronEntity.SLOT_PARTICLE).isEmpty() || !cyclotron.getItem(CyclotronEntity.SLOT_TARGET).isEmpty()) {
            helper.fail("The operation did not consume one particle and one target"); return;
        }
        if (cyclotron.tanks[2].getFill() != 25) { helper.fail("The AMAT tank holds " + cyclotron.tanks[2].getFill() + " instead of 25"); return; }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void cyclotronStopsWithoutPowerInputOrCoolant(GameTestHelper helper) {
        CyclotronEntity cyclotron = buildCyclotron(helper, CORE, FACING);
        if (cyclotron == null) { helper.fail("Cyclotron core was not created"); return; }
        cyclotron.setItem(CyclotronEntity.SLOT_PARTICLE, itemStack("part_beryllium"));
        cyclotron.setItem(CyclotronEntity.SLOT_TARGET, itemStack("powder_quartz"));
        cyclotron.tanks[0].setFill(32_000);
        cyclotron.power = CyclotronEntity.CONSUMPTION - 1;
        cyclotron.tick();
        if (cyclotron.progress != 0 || cyclotron.power != CyclotronEntity.CONSUMPTION - 1) {
            helper.fail("The cyclotron runs without enough power"); return;
        }

        cyclotron.power = 10_000_000L;
        cyclotron.tanks[0].setFill(499);
        cyclotron.tick();
        if (cyclotron.progress != 0) { helper.fail("The cyclotron runs without the 500 mB coolant"); return; }

        cyclotron.tanks[0].setFill(32_000);
        cyclotron.setItem(CyclotronEntity.SLOT_TARGET, ItemStack.EMPTY);
        cyclotron.tick();
        if (cyclotron.progress != 0) { helper.fail("The cyclotron runs without a target"); return; }

        cyclotron.setItem(CyclotronEntity.SLOT_TARGET, itemStack("powder_quartz"));
        cyclotron.tanks[1].setFill(32_000);
        cyclotron.tick();
        if (cyclotron.progress != 0) { helper.fail("The cyclotron runs with a full spent-steam tank"); return; }

        if (cyclotron.canPlaceItem(CyclotronEntity.SLOT_TARGET, itemStack("part_beryllium"))) {
            helper.fail("A particle is accepted in a target slot"); return;
        }
        if (cyclotron.canPlaceItem(CyclotronEntity.SLOT_UPGRADE, itemStack("upgrade_speed_3"))) {
            helper.fail("An upgrade is accepted through the sided inventory"); return;
        }
        if (!cyclotron.canTakeItemThroughFace(CyclotronEntity.SLOT_OUTPUT, ItemStack.EMPTY, Direction.UP)
                || cyclotron.canTakeItemThroughFace(CyclotronEntity.SLOT_TARGET, ItemStack.EMPTY, Direction.UP)) {
            helper.fail("The cyclotron extracts the wrong slots"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cyclotronNbtRoundTrips(GameTestHelper helper) {
        CyclotronEntity cyclotron = new CyclotronEntity(BlockPos.ZERO, CyclotronRegistration.MACHINE_CYCLOTRON.get().defaultBlockState());
        cyclotron.power = 12_345_678L;
        cyclotron.progress = 321;
        cyclotron.setPlug(0);
        cyclotron.setPlug(3);
        cyclotron.tanks[0].setFill(1_234);
        cyclotron.tanks[1].setTankType(HbmFluids.SPENTSTEAM);
        cyclotron.tanks[1].setFill(4_321);
        cyclotron.tanks[2].setFill(777);
        cyclotron.setItem(0, new ItemStack(item("part_carbon"), 5));
        CompoundTag tag = new CompoundTag();
        cyclotron.saveAdditional(tag);

        if (!tag.contains("t0") || !tag.contains("t0_max") || !tag.contains("t0_type")) {
            helper.fail("The cyclotron tank NBT keys are not the original t0..t2 scheme"); return;
        }
        if (tag.getInt("progress") != 321 || tag.getLong("power") != 12_345_678L || tag.getByte("plugs") != 9) {
            helper.fail("The cyclotron did not write progress/power/plugs"); return;
        }

        CyclotronEntity loaded = new CyclotronEntity(BlockPos.ZERO, CyclotronRegistration.MACHINE_CYCLOTRON.get().defaultBlockState());
        loaded.load(tag);
        if (loaded.power != 12_345_678L || loaded.progress != 321 || !loaded.getPlug(0) || !loaded.getPlug(3) || loaded.getPlug(1)) {
            helper.fail("The cyclotron did not round-trip power/progress/plugs"); return;
        }
        if (loaded.tanks[0].getFill() != 1_234 || loaded.tanks[1].getFill() != 4_321 || loaded.tanks[2].getFill() != 777) {
            helper.fail("The cyclotron did not round-trip its tanks"); return;
        }
        if (!loaded.getItem(0).is(item("part_carbon")) || loaded.getItem(0).getCount() != 5) {
            helper.fail("The cyclotron did not round-trip its inventory"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void purexRunsAnExactRecipe(GameTestHelper helper) {
        PurexEntity purex = buildPurex(helper, CORE, FACING);
        if (purex == null) { helper.fail("PUREX core was not created"); return; }
        purex.setRecipe(UZH, false);
        PurexRecipe uzh = purex.getRecipe();
        if (uzh == null) { helper.fail("The PUREX did not resolve purex.uzh"); return; }
        purex.setItem(PurexEntity.SLOT_ITEM_INPUT, itemStack("billet_uranium_fuel"));
        purex.setItem(PurexEntity.SLOT_ITEM_INPUT + 1, new ItemStack(item("billet_zirconium"), 3));
        purex.inputTanks[0].setTankType(HbmFluids.NITRIC_ACID);
        purex.inputTanks[0].setFill(1_000);
        purex.inputTanks[1].setTankType(HbmFluids.HYDROGEN);
        purex.inputTanks[1].setFill(4_000);
        purex.power = PurexEntity.BASE_MAX_POWER;

        purex.tick();
        if (purex.maxPower != PurexEntity.BASE_MAX_POWER) {
            helper.fail("maxPower is " + purex.maxPower + " instead of the 1,000,000 floor"); return;
        }
        if (purex.progress <= 0D || purex.progress > 1D / 600D + 1.0E-9D) {
            helper.fail("One tick of a 600-tick recipe reached progress " + purex.progress); return;
        }
        if (purex.power != PurexEntity.BASE_MAX_POWER - 1_000L) {
            helper.fail("One tick cost " + (PurexEntity.BASE_MAX_POWER - purex.power) + " HE instead of 1000"); return;
        }

        for (int tick = 1; tick < 600; tick++) purex.tick();
        if (!purex.getItem(PurexEntity.SLOT_ITEM_OUTPUT).is(item("billet_uzh"))
                || purex.getItem(PurexEntity.SLOT_ITEM_OUTPUT).getCount() != 4) {
            helper.fail("600 ticks did not produce four UZH billets: " + purex.getItem(PurexEntity.SLOT_ITEM_OUTPUT)); return;
        }
        if (!purex.getItem(PurexEntity.SLOT_ITEM_INPUT).isEmpty() || !purex.getItem(PurexEntity.SLOT_ITEM_INPUT + 1).isEmpty()) {
            helper.fail("The operation did not consume both item inputs"); return;
        }
        if (purex.inputTanks[0].getFill() != 0 || purex.inputTanks[1].getFill() != 0) {
            helper.fail("The operation did not consume 1000 mB nitric acid and 4000 mB hydrogen"); return;
        }
        if (purex.power != PurexEntity.BASE_MAX_POWER - 600L * 1_000L) {
            helper.fail("600 ticks cost " + (PurexEntity.BASE_MAX_POWER - purex.power) + " HE instead of 600,000"); return;
        }
        if (purex.progress != 0D || !purex.didProcess) { helper.fail("The recipe did not end in the processed state"); return; }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void purexStopsWithoutPowerOrInput(GameTestHelper helper) {
        PurexEntity purex = buildPurex(helper, CORE, FACING);
        if (purex == null) { helper.fail("PUREX core was not created"); return; }
        purex.setRecipe(UZH, false);
        purex.setItem(PurexEntity.SLOT_ITEM_INPUT, itemStack("billet_uranium_fuel"));
        purex.setItem(PurexEntity.SLOT_ITEM_INPUT + 1, new ItemStack(item("billet_zirconium"), 3));
        purex.inputTanks[0].setTankType(HbmFluids.NITRIC_ACID);
        purex.inputTanks[0].setFill(1_000);
        purex.inputTanks[1].setTankType(HbmFluids.HYDROGEN);
        purex.inputTanks[1].setFill(4_000);
        purex.power = 999L;
        purex.tick();
        if (purex.progress != 0D || purex.power != 999L) { helper.fail("The PUREX runs without 1000 HE/t"); return; }

        purex.power = PurexEntity.BASE_MAX_POWER;
        purex.inputTanks[1].setFill(3_999);
        purex.tick();
        if (purex.progress != 0D) { helper.fail("The PUREX runs without the full 4000 mB hydrogen"); return; }

        purex.inputTanks[1].setFill(4_000);
        purex.setItem(PurexEntity.SLOT_ITEM_INPUT + 1, new ItemStack(item("billet_zirconium"), 2));
        purex.tick();
        if (purex.progress != 0D) { helper.fail("The PUREX runs without three zirconium billets"); return; }

        purex.setItem(PurexEntity.SLOT_ITEM_INPUT + 1, new ItemStack(item("billet_zirconium"), 3));
        purex.setItem(PurexEntity.SLOT_ITEM_OUTPUT, new ItemStack(Items.DIRT));
        purex.tick();
        if (purex.progress != 0D) { helper.fail("The PUREX runs with an occupied output slot"); return; }

        if (purex.canPlaceItem(PurexEntity.SLOT_ITEM_INPUT, new ItemStack(Items.DIRT))) {
            helper.fail("The PUREX accepts an item that is not a recipe input"); return;
        }
        if (!purex.canTakeItemThroughFace(PurexEntity.SLOT_ITEM_OUTPUT, ItemStack.EMPTY, Direction.UP)) {
            helper.fail("The PUREX refuses to extract its output slots"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void purexAutoSwitchFollowsTheFirstInput(GameTestHelper helper) {
        PurexEntity purex = buildPurex(helper, CORE, FACING);
        if (purex == null) { helper.fail("PUREX core was not created"); return; }
        PurexRecipe nu = PurexRecipes.byName(helper.getLevel(), "purex.zirnoxnu");
        if (nu == null) { helper.fail("purex.zirnoxnu is not loaded"); return; }
        purex.setRecipe(nu.getId().toString(), false);
        purex.setItem(PurexEntity.SLOT_ITEM_INPUT, itemStack("waste_uranium"));
        purex.power = PurexEntity.BASE_MAX_POWER;
        purex.tick();
        PurexRecipe switched = purex.getRecipe();
        if (switched == null || !"purex.zirnoxmeu".equals(switched.name())) {
            helper.fail("The PUREX did not auto-switch to purex.zirnoxmeu for UEU waste"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void purexNbtRoundTrips(GameTestHelper helper) {
        PurexEntity purex = new PurexEntity(BlockPos.ZERO, CyclotronRegistration.MACHINE_PUREX.get().defaultBlockState());
        purex.power = 987_654L;
        purex.maxPower = 2_500_000L;
        purex.progress = 0.375D;
        purex.restrictedMode = true;
        purex.setRecipe(UZH, true);
        purex.inputTanks[0].setTankType(HbmFluids.KEROSENE);
        purex.inputTanks[0].setFill(500);
        purex.inputTanks[2].setTankType(HbmFluids.SOLVENT);
        purex.inputTanks[2].setFill(4_000);
        purex.outputTanks[0].setTankType(HbmFluids.WATZ);
        purex.outputTanks[0].setFill(1_000);
        purex.setItem(PurexEntity.SLOT_ITEM_INPUT, new ItemStack(item("waste_plutonium"), 2));
        CompoundTag tag = new CompoundTag();
        purex.saveAdditional(tag);

        if (!tag.contains("i0") || !tag.contains("i2") || !tag.contains("o0")) {
            helper.fail("The PUREX tank NBT keys are not the original i0..i2/o0 scheme"); return;
        }
        if (!tag.getString("recipe0").equals(UZH) || !tag.getBoolean("restrictedMode")
                || tag.getDouble("progress0") != 0.375D) {
            helper.fail("The PUREX did not write recipe0/progress0/restrictedMode"); return;
        }

        PurexEntity loaded = new PurexEntity(BlockPos.ZERO, CyclotronRegistration.MACHINE_PUREX.get().defaultBlockState());
        loaded.load(tag);
        if (loaded.power != 987_654L || loaded.maxPower != 2_500_000L || loaded.progress != 0.375D
                || !loaded.restrictedMode || !loaded.getRecipeId().equals(UZH)) {
            helper.fail("The PUREX did not round-trip power/maxPower/progress/recipe"); return;
        }
        if (loaded.inputTanks[0].getFill() != 500 || loaded.inputTanks[2].getFill() != 4_000
                || loaded.outputTanks[0].getFill() != 1_000) {
            helper.fail("The PUREX did not round-trip its four tanks"); return;
        }
        if (!loaded.getItem(PurexEntity.SLOT_ITEM_INPUT).is(item("waste_plutonium"))
                || loaded.getItem(PurexEntity.SLOT_ITEM_INPUT).getCount() != 2) {
            helper.fail("The PUREX did not round-trip its inventory"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cyclotronMenuKeepsOriginalSlots(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        CyclotronEntity cyclotron = new CyclotronEntity(BlockPos.ZERO, CyclotronRegistration.MACHINE_CYCLOTRON.get().defaultBlockState());
        cyclotron.power = 54_321_000L;
        cyclotron.progress = 345;
        cyclotron.tanks[0].setFill(32_000);
        cyclotron.tanks[1].setTankType(HbmFluids.SPENTSTEAM);
        cyclotron.tanks[1].setFill(500);
        cyclotron.tanks[2].setTankType(HbmFluids.AMAT);
        cyclotron.tanks[2].setFill(100);
        CyclotronMenu menu = (CyclotronMenu) cyclotron.createMenu(0, player.getInventory(), player);

        if (!cyclotron.getDisplayName().equals(Component.translatable("container.hbm.cyclotron"))) {
            helper.fail("The menu title is not container.hbm.cyclotron"); return;
        }
        if (menu.slots.size() != 48) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 48"); return; }
        int[][] expected = {{11, 18}, {11, 36}, {11, 54}, {101, 18}, {101, 36}, {101, 54},
                {131, 18}, {131, 36}, {131, 54}, {168, 83}, {60, 81}, {78, 81}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.slots.get(i).x != expected[i][0] || menu.slots.get(i).y != expected[i][1]) {
                helper.fail("Machine slot " + i + " is at " + menu.slots.get(i).x + "/" + menu.slots.get(i).y
                        + " instead of " + expected[i][0] + "/" + expected[i][1]); return;
            }
        }
        for (int slot = 6; slot <= 8; slot++) {
            if (menu.slots.get(slot).mayPlace(itemStack("sulfur"))) { helper.fail("Output slot " + slot + " accepts items"); return; }
        }
        if (menu.slots.get(9).mayPlace(itemStack("sulfur"))) { helper.fail("The battery slot accepts items"); return; }
        if (!menu.slots.get(10).mayPlace(itemStack("upgrade_speed_1"))) { helper.fail("Slot 10 rejects upgrades"); return; }
        if (menu.slots.get(10).mayPlace(itemStack("sulfur"))) { helper.fail("Slot 10 accepts non-upgrades"); return; }
        if (!menu.slots.get(0).mayPlace(itemStack("part_carbon"))) { helper.fail("Slot 0 rejects particles"); return; }
        if (menu.slots.get(3).mayPlace(itemStack("part_carbon"))) { helper.fail("Slot 3 accepts particles"); return; }
        if (menu.slots.get(12).x != 15 || menu.slots.get(12).y != 133 || menu.slots.get(39).x != 15
                || menu.slots.get(39).y != 191) {
            helper.fail("Player inventory is not at the original 190 x 215 coordinates"); return;
        }
        if (menu.power() != 54_321_000L || menu.maxPower() != CyclotronEntity.MAX_POWER) {
            helper.fail("Menu power values are wrong"); return;
        }
        if (menu.progressPermille() != 500) { helper.fail("Menu progress is " + menu.progressPermille() + " instead of 500"); return; }
        if (menu.tankFill(0) != 32_000 || menu.tankFill(1) != 500 || menu.tankFill(2) != 100) {
            helper.fail("Menu tank fills are wrong"); return;
        }
        if (menu.tankTypeId(1) != HbmFluids.SPENTSTEAM.getId() || menu.tankCapacity(2) != 8_000) {
            helper.fail("Menu tank types or capacities are wrong"); return;
        }

        menu.slots.get(12).set(itemStack("part_carbon"));
        menu.quickMoveStack(player, 12);
        if (!menu.slots.get(0).getItem().is(item("part_carbon"))) { helper.fail("Shift-clicking a particle did not reach slot 0"); return; }
        menu.slots.get(13).set(itemStack("powder_quartz"));
        menu.quickMoveStack(player, 13);
        if (!menu.slots.get(3).getItem().is(item("powder_quartz"))) { helper.fail("Shift-clicking a target did not reach slot 3"); return; }
        menu.slots.get(14).set(itemStack("upgrade_effect_1"));
        menu.quickMoveStack(player, 14);
        if (!menu.slots.get(10).getItem().is(item("upgrade_effect_1"))) { helper.fail("Shift-clicking an upgrade did not reach slot 10"); return; }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void purexMenuKeepsOriginalSlots(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        PurexEntity purex = buildPurex(helper, CORE, FACING);
        if (purex == null) { helper.fail("PUREX core was not created"); return; }
        purex.power = 123_456L;
        purex.maxPower = 1_000_000L;
        purex.progress = 0.5D;
        purex.didProcess = true;
        purex.inputTanks[0].setTankType(HbmFluids.KEROSENE);
        purex.inputTanks[0].setFill(500);
        purex.inputTanks[1].setTankType(HbmFluids.NITRIC_ACID);
        purex.inputTanks[1].setFill(250);
        purex.outputTanks[0].setTankType(HbmFluids.WATZ);
        purex.outputTanks[0].setFill(1_000);
        purex.setRecipe(UZH, false);
        PurexMenu menu = (PurexMenu) purex.createMenu(0, player.getInventory(), player);

        if (!purex.getDisplayName().equals(Component.translatable("container.hbm.machinePUREX"))) {
            helper.fail("The menu title is not container.hbm.machinePUREX"); return;
        }
        if (menu.slots.size() != 49) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 49"); return; }
        int[][] expected = {{152, 81}, {35, 126}, {152, 108}, {152, 126},
                {8, 90}, {26, 90}, {44, 90}, {80, 36}, {98, 36}, {80, 54}, {98, 54}, {80, 72}, {98, 72}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.slots.get(i).x != expected[i][0] || menu.slots.get(i).y != expected[i][1]) {
                helper.fail("Machine slot " + i + " is at " + menu.slots.get(i).x + "/" + menu.slots.get(i).y
                        + " instead of " + expected[i][0] + "/" + expected[i][1]); return;
            }
        }
        for (int slot = 7; slot <= 12; slot++) {
            if (menu.slots.get(slot).mayPlace(itemStack("sulfur"))) { helper.fail("Output slot " + slot + " accepts items"); return; }
        }
        if (menu.power() != 123_456L || menu.maxPower() != 1_000_000L) { helper.fail("Menu power values are wrong"); return; }
        if (menu.progressPermille() != 500 || !menu.didProcess()) { helper.fail("Menu progress or processed flag is wrong"); return; }
        if (menu.tankFill(0) != 500 || menu.tankFill(1) != 250 || menu.tankFill(3) != 1_000
                || menu.tankTypeId(3) != HbmFluids.WATZ.getId() || menu.tankCapacity(0) != 24_000) {
            helper.fail("Menu tank values are wrong"); return;
        }
        if (menu.slots.get(13).x != 8 || menu.slots.get(13).y != 174 || menu.slots.get(40).x != 8
                || menu.slots.get(48).y != 232) {
            helper.fail("Player inventory is not at the original 176 x 256 coordinates"); return;
        }

        menu.slots.get(13).set(itemStack("billet_uranium_fuel"));
        menu.quickMoveStack(player, 13);
        if (!menu.slots.get(4).getItem().is(item("billet_uranium_fuel"))) { helper.fail("Shift-clicking an input did not reach slot 4"); return; }
        menu.slots.get(14).set(new ItemStack(AssemblyRegistration.BLUEPRINTS.get()));
        menu.quickMoveStack(player, 14);
        if (!menu.slots.get(1).getItem().is(AssemblyRegistration.BLUEPRINTS.get())) { helper.fail("Shift-clicking a blueprint did not reach slot 1"); return; }
        menu.slots.get(15).set(itemStack("upgrade_speed_1"));
        menu.quickMoveStack(player, 15);
        if (!menu.slots.get(2).getItem().is(item("upgrade_speed_1"))) { helper.fail("Shift-clicking an upgrade did not reach slot 2"); return; }
        helper.succeed();
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", id));
    }

    private static ItemStack itemStack(String id) {
        return new ItemStack(item(id));
    }

    private static CyclotronEntity buildCyclotron(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos anchor = core.relative(facing, CyclotronLayout.OFFSET);
        BlockState state = CyclotronRegistration.MACHINE_CYCLOTRON.get().defaultBlockState().setValue(CyclotronBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((CyclotronBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof CyclotronEntity cyclotron ? cyclotron : null;
    }

    private static PurexEntity buildPurex(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos anchor = core.relative(facing, PurexLayout.OFFSET);
        BlockState state = CyclotronRegistration.MACHINE_PUREX.get().defaultBlockState().setValue(PurexBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((PurexBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof PurexEntity purex ? purex : null;
    }
}
