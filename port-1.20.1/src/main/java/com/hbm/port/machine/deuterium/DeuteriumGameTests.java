package com.hbm.port.machine.deuterium;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IEnergyHandler;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidUser;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests for the deuterium extractor, deuterium tower, PUF6 tank and big tank.
 *
 * <p>The rates are driven directly on the block entities so the arithmetic is deterministic. Single
 * blocks use the 3 x 3 x 3 {@code empty} template; the 40-cell tower and the 594-cell big tank use
 * the 17 x 20 x 17 {@code turbinereformer_layout} with the tower core at (8, 1, 8) and the big tank
 * core at (8, 1, 8) with its clicked anchor six blocks north.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class DeuteriumGameTests {
    private static final Direction FACING = Direction.NORTH;
    private static final BlockPos TOWER_CORE = new BlockPos(8, 1, 8);
    private static final BlockPos TANK_CORE = new BlockPos(8, 1, 8);
    private static final BlockPos TANK_ANCHOR = TANK_CORE.relative(FACING, 6);

    @GameTest(template = "empty")
    public static void registrationsKeepOriginalIdsAndValues(GameTestHelper helper) {
        expectId(helper, DeuteriumRegistration.MACHINE_DEUTERIUM_EXTRACTOR.get(), "machine_deuterium_extractor");
        expectId(helper, DeuteriumRegistration.MACHINE_DEUTERIUM_TOWER.get(), "machine_deuterium_tower");
        expectId(helper, DeuteriumRegistration.MACHINE_PUF6_TANK.get(), "machine_puf6_tank");
        expectId(helper, DeuteriumRegistration.MACHINE_BIGASSTANK.get(), "machine_bigasstank");
        expectId(helper, DeuteriumRegistration.DEUTERIUM_TOWER_PART.get(), "machine_deuterium_tower_part");
        expectId(helper, DeuteriumRegistration.BIGASSTANK_PART.get(), "machine_bigasstank_part");
        expectItemId(helper, DeuteriumRegistration.MACHINE_DEUTERIUM_EXTRACTOR_ITEM.get(), "machine_deuterium_extractor");
        expectItemId(helper, DeuteriumRegistration.MACHINE_DEUTERIUM_TOWER_ITEM.get(), "machine_deuterium_tower");
        expectItemId(helper, DeuteriumRegistration.MACHINE_PUF6_TANK_ITEM.get(), "machine_puf6_tank");
        expectItemId(helper, DeuteriumRegistration.MACHINE_BIGASSTANK_ITEM.get(), "machine_bigasstank");

        if (DeuteriumRegistration.MACHINE_DEUTERIUM_EXTRACTOR.get().defaultDestroyTime() != 5.0F
                || DeuteriumRegistration.MACHINE_DEUTERIUM_EXTRACTOR.get().getExplosionResistance() != 10.0F) {
            helper.fail("Extractor hardness/resistance differ from the original 5/10"); return;
        }
        if (DeuteriumRegistration.MACHINE_DEUTERIUM_TOWER.get().defaultDestroyTime() != 10.0F
                || DeuteriumRegistration.MACHINE_DEUTERIUM_TOWER.get().getExplosionResistance() != 20.0F) {
            helper.fail("Tower hardness/resistance differ from the original 10/20"); return;
        }
        if (DeuteriumRegistration.MACHINE_PUF6_TANK.get().defaultDestroyTime() != 5.0F
                || DeuteriumRegistration.MACHINE_PUF6_TANK.get().getExplosionResistance() != 10.0F
                || DeuteriumRegistration.MACHINE_BIGASSTANK.get().defaultDestroyTime() != 5.0F
                || DeuteriumRegistration.MACHINE_BIGASSTANK.get().getExplosionResistance() != 10.0F) {
            helper.fail("PUF6 tank or big tank hardness/resistance differ from the original 5/10"); return;
        }

        for (Block block : List.of(DeuteriumRegistration.MACHINE_DEUTERIUM_EXTRACTOR.get(),
                DeuteriumRegistration.MACHINE_DEUTERIUM_TOWER.get(), DeuteriumRegistration.MACHINE_PUF6_TANK.get(),
                DeuteriumRegistration.MACHINE_BIGASSTANK.get(), DeuteriumRegistration.DEUTERIUM_TOWER_PART.get(),
                DeuteriumRegistration.BIGASSTANK_PART.get())) {
            if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail(block + " is not in the pickaxe tag"); return;
            }
        }
        if (!DeuteriumRegistration.MACHINE_DEUTERIUM_EXTRACTOR.get().getDescriptionId()
                .equals("block.hbm.machine_deuterium_extractor")
                || !DeuteriumRegistration.MACHINE_DEUTERIUM_TOWER.get().getDescriptionId()
                .equals("block.hbm.machine_deuterium_tower")
                || !DeuteriumRegistration.MACHINE_PUF6_TANK.get().getDescriptionId()
                .equals("block.hbm.machine_puf6_tank")
                || !DeuteriumRegistration.MACHINE_BIGASSTANK.get().getDescriptionId()
                .equals("block.hbm.machine_bigasstank")) {
            helper.fail("A block description id differs from block.hbm.machine_*"); return;
        }

        for (String id : List.of("machine_deuterium_extractor", "machine_deuterium_tower", "machine_bigasstank")) {
            Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", id));
            if (block == null || !block.getLootTable().equals(new ResourceLocation("hbm", "blocks/" + id))) {
                helper.fail("The loot table of " + id + " is not hbm:blocks/" + id); return;
            }
        }
        if (!DeuteriumRegistration.MACHINE_PUF6_TANK.get().getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("The PUF6 tank keeps a loot table, but the original getItemDropped returns null"); return;
        }
        if (!DeuteriumRegistration.DEUTERIUM_TOWER_PART.get().getLootTable().equals(BuiltInLootTables.EMPTY)
                || !DeuteriumRegistration.BIGASSTANK_PART.get().getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("An invisible part carries a loot table"); return;
        }

        if (DeuteriumRegistration.DEUTERIUM_EXTRACTOR_ENTITY.get() == null
                || DeuteriumRegistration.DEUTERIUM_TOWER_ENTITY.get() == null
                || DeuteriumRegistration.PUF6_TANK_ENTITY.get() == null
                || DeuteriumRegistration.BIGASSTANK_ENTITY.get() == null
                || DeuteriumRegistration.DEUTERIUM_PART_ENTITY.get() == null
                || DeuteriumRegistration.BIGASSTANK_MENU.get() == null) {
            helper.fail("A block entity type or the big tank menu is missing"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void extractorConvertsAtOriginalRates(GameTestHelper helper) {
        DeuteriumExtractorEntity extractor = placeExtractor(helper, new BlockPos(1, 1, 1));
        if (extractor == null) { helper.fail("Extractor core was not created"); return; }

        if (extractor.tanks[0].getMaxFill() != 1_000 || extractor.tanks[1].getMaxFill() != 100
                || extractor.getMaxPower() != 10_000L) {
            helper.fail("Extractor capacities/power differ from the original 1,000 / 100 / 10,000"); return;
        }

        extractor.tanks[0].setFill(1_000);
        extractor.power = 10_000L;
        extractor.tick();
        if (extractor.tanks[0].getFill() != 900 || extractor.tanks[1].getFill() != 2
                || extractor.power != 9_500L) {
            helper.fail("One extractor tick is not 100 water -> 2 heavy water for 500 HE: "
                    + extractor.tanks[0].getFill() + " / " + extractor.tanks[1].getFill() + " / " + extractor.power);
            return;
        }
        extractor.tick();
        if (extractor.tanks[0].getFill() != 800 || extractor.tanks[1].getFill() != 4
                || extractor.power != 9_000L) {
            helper.fail("The second extractor tick is not another 100 -> 2 for 500 HE"); return;
        }

        extractor.tanks[0].setFill(99);
        extractor.tanks[1].setFill(0);
        extractor.power = 10_000L;
        extractor.tick();
        if (extractor.tanks[0].getFill() != 99 || extractor.tanks[1].getFill() != 0 || extractor.power != 10_000L) {
            helper.fail("The extractor worked with less than the required 100 mB of water"); return;
        }

        extractor.tanks[0].setFill(1_000);
        extractor.power = 499L;
        extractor.tick();
        if (extractor.tanks[0].getFill() != 1_000 || extractor.tanks[1].getFill() != 0 || extractor.power != 499L) {
            helper.fail("The extractor worked below getMaxPower() / 20 = 500 HE"); return;
        }

        extractor.power = 10_000L;
        extractor.tanks[1].setFill(100);
        extractor.tick();
        if (extractor.tanks[0].getFill() != 1_000 || extractor.tanks[1].getFill() != 100 || extractor.power != 10_000L) {
            helper.fail("The extractor converted while the heavy water tank was full"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void towerConvertsAtOriginalRatesAndPowerCost(GameTestHelper helper) {
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(new BlockPos(1, 1, 1)),
                DeuteriumRegistration.MACHINE_DEUTERIUM_TOWER.get().defaultBlockState());
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(1, 1, 1)))
                instanceof DeuteriumTowerEntity tower)) {
            helper.fail("Tower core was not created"); return;
        }
        if (tower.tanks[0].getMaxFill() != 50_000 || tower.tanks[1].getMaxFill() != 5_000
                || tower.getMaxPower() != 100_000L) {
            helper.fail("Tower capacities/power differ from the original 50,000 / 5,000 / 100,000"); return;
        }

        tower.tanks[0].setFill(50_000);
        tower.power = 100_000L;
        tower.tick();
        if (tower.tanks[0].getFill() != 45_000 || tower.tanks[1].getFill() != 100
                || tower.power != 95_000L) {
            helper.fail("One tower tick is not 5,000 water -> 100 heavy water for 5,000 HE: "
                    + tower.tanks[0].getFill() + " / " + tower.tanks[1].getFill() + " / " + tower.power);
            return;
        }

        tower.tanks[0].setFill(50_000);
        tower.tanks[1].setFill(0);
        tower.power = 4_999L;
        tower.tick();
        if (tower.tanks[0].getFill() != 50_000 || tower.tanks[1].getFill() != 0 || tower.power != 4_999L) {
            helper.fail("The tower worked below getMaxPower() / 20 = 5,000 HE"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "turbinereformer_layout")
    public static void towerBuildsAndDismantlesWithOriginalPorts(GameTestHelper helper) {
        if (!java.util.Arrays.equals(DeuteriumTowerLayout.DIMENSIONS, new int[]{9, 0, 1, 0, 0, 1})
                || DeuteriumTowerLayout.OFFSET != 0) {
            helper.fail("Tower dimensions/offset differ from the original {9,0,1,0,0,1}/0"); return;
        }
        List<BlockPos> occupied = DeuteriumTowerLayout.occupiedPositions(TOWER_CORE, FACING);
        if (occupied.size() != 40) { helper.fail("The tower footprint is " + occupied.size() + " instead of 40"); return; }

        Player player = helper.makeMockPlayer();
        player.setYRot(0F);
        player.setYHeadRot(0F);
        BlockItem item = (BlockItem) DeuteriumRegistration.MACHINE_DEUTERIUM_TOWER_ITEM.get();
        if (!item.place(placementContext(player, helper.absolutePos(TOWER_CORE), item)).consumesAction()) {
            helper.fail("Tower placement failed at " + TOWER_CORE); return;
        }

        BlockState coreState = helper.getLevel().getBlockState(helper.absolutePos(TOWER_CORE));
        if (!coreState.is(DeuteriumRegistration.MACHINE_DEUTERIUM_TOWER.get())
                || coreState.getValue(DeuteriumTowerBlock.FACING) != FACING) {
            helper.fail("Tower core block/facing is wrong"); return;
        }
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(TOWER_CORE)) instanceof DeuteriumTowerEntity tower)) {
            helper.fail("Tower block entity was not created"); return;
        }

        List<BlockPos> portCells = DeuteriumTowerLayout.portCells(TOWER_CORE, FACING);
        BlockPos absCore = helper.absolutePos(TOWER_CORE);
        List<DeuteriumTowerLayout.Port> expectedPorts = List.of(
                new DeuteriumTowerLayout.Port(absCore.relative(FACING.getOpposite()), Direction.SOUTH),
                new DeuteriumTowerLayout.Port(absCore.relative(FACING.getOpposite()), Direction.EAST),
                new DeuteriumTowerLayout.Port(absCore.relative(FACING.getOpposite()).relative(Direction.WEST), Direction.SOUTH),
                new DeuteriumTowerLayout.Port(absCore.relative(FACING.getOpposite()).relative(Direction.WEST), Direction.WEST),
                new DeuteriumTowerLayout.Port(absCore, Direction.EAST),
                new DeuteriumTowerLayout.Port(absCore, Direction.NORTH),
                new DeuteriumTowerLayout.Port(absCore.relative(Direction.WEST), Direction.NORTH),
                new DeuteriumTowerLayout.Port(absCore.relative(Direction.WEST), Direction.WEST));
        if (!tower.getPorts().equals(expectedPorts)) {
            helper.fail("Tower ports differ from TileEntityDeuteriumTower.getPorts: " + tower.getPorts()); return;
        }

        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(TOWER_CORE)) continue;
            if (!state.is(DeuteriumRegistration.DEUTERIUM_TOWER_PART.get())) {
                helper.fail("Tower part missing at " + pos); return;
            }
            if (!DeuteriumPartBlock.core(pos, state).equals(TOWER_CORE)) {
                helper.fail("Tower part at " + pos + " points at the wrong core"); return;
            }
            boolean port = portCells.contains(pos);
            if (state.getValue(DeuteriumPartBlock.PORT) != port) {
                helper.fail("Wrong port flag at " + pos); return;
            }
            if (port) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof DeuteriumPartEntity proxy)
                        || proxy.getFluidCore() != tower || proxy.getEnergyHandler() != tower) {
                    helper.fail("Tower port at " + pos + " does not resolve to the core"); return;
                }
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port tower part at " + pos + " carries a block entity"); return;
            }
        }

        helper.getLevel().destroyBlock(helper.absolutePos(TOWER_CORE.above(3)), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a tower part left " + pos + " behind"); return;
            }
        }

        if (!item.place(placementContext(player, helper.absolutePos(TOWER_CORE), item)).consumesAction()) {
            helper.fail("Tower rebuild failed"); return;
        }
        helper.getLevel().destroyBlock(helper.absolutePos(TOWER_CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the tower core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "turbinereformer_layout")
    public static void bigAssTankBuildsWithOriginalCapacityAndPorts(GameTestHelper helper) {
        if (!java.util.Arrays.equals(BigAssTankLayout.DIMENSIONS, new int[]{5, 0, 4, 4, 4, 4})
                || BigAssTankLayout.OFFSET != 6) {
            helper.fail("Big tank dimensions/offset differ from the original {5,0,4,4,4,4}/6"); return;
        }
        List<BlockPos> occupied = BigAssTankLayout.occupiedPositions(TANK_CORE, FACING);
        if (occupied.size() != 594 || BigAssTankLayout.VOLUME != 594) {
            helper.fail("The big tank footprint is " + occupied.size() + " instead of 594"); return;
        }
        if (!BigAssTankLayout.coreFromAnchor(TANK_ANCHOR, FACING).equals(TANK_CORE)) {
            helper.fail("The big tank anchor does not resolve back to the core"); return;
        }

        Player player = helper.makeMockPlayer();
        player.setYRot(0F);
        player.setYHeadRot(0F);
        BlockItem item = (BlockItem) DeuteriumRegistration.MACHINE_BIGASSTANK_ITEM.get();
        if (!item.place(placementContext(player, helper.absolutePos(TANK_ANCHOR), item)).consumesAction()) {
            helper.fail("Big tank placement failed at " + TANK_ANCHOR); return;
        }

        BlockState coreState = helper.getLevel().getBlockState(helper.absolutePos(TANK_CORE));
        if (!coreState.is(DeuteriumRegistration.MACHINE_BIGASSTANK.get())
                || coreState.getValue(BigAssTankBlock.FACING) != FACING) {
            helper.fail("Big tank core block/facing is wrong"); return;
        }
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(TANK_CORE)) instanceof BigAssTankEntity tank)) {
            helper.fail("Big tank block entity was not created"); return;
        }
        if (tank.tank.getMaxFill() != 16_000_000 || tank.getContainerSize() != 6) {
            helper.fail("Big tank capacity/slots differ from the original 16,000,000 / 6"); return;
        }
        if (!tank.getPorts().equals(List.of(
                new BigAssTankLayout.Port(helper.absolutePos(TANK_ANCHOR), Direction.NORTH),
                new BigAssTankLayout.Port(helper.absolutePos(TANK_CORE.relative(FACING, -6)), Direction.SOUTH)))) {
            helper.fail("Big tank ports differ from the original +/- 6 end caps"); return;
        }

        List<BlockPos> portCells = BigAssTankLayout.portCells(TANK_CORE, FACING);
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(TANK_CORE)) continue;
            if (!state.is(DeuteriumRegistration.BIGASSTANK_PART.get())) {
                helper.fail("Big tank part missing at " + pos); return;
            }
            if (!DeuteriumPartBlock.core(pos, state).equals(TANK_CORE)) {
                helper.fail("Big tank part at " + pos + " points at the wrong core"); return;
            }
            boolean port = portCells.contains(pos);
            if (state.getValue(DeuteriumPartBlock.PORT) != port) {
                helper.fail("Wrong big tank port flag at " + pos); return;
            }
            if (port) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof DeuteriumPartEntity proxy)
                        || proxy.getFluidCore() != tank || proxy.getEnergyHandler() != null) {
                    helper.fail("Big tank port at " + pos + " is not a fluid-only proxy"); return;
                }
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port big tank part at " + pos + " carries a block entity"); return;
            }
        }

        helper.getLevel().destroyBlock(helper.absolutePos(TANK_CORE.above(5)), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a big tank part left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bigAssTankSpeedsModesAndComparator(GameTestHelper helper) {
        BigAssTankEntity tank = placeTank(helper, new BlockPos(1, 1, 1));
        if (tank == null) { helper.fail("Big tank core was not created"); return; }
        tank.setTankType(HbmFluids.WATER);

        if (tank.getReceiverSpeed(HbmFluids.WATER, 0) != 160_000L) {
            helper.fail("Empty-tank receiver speed is not max(50,000, 16,000,000 / 100)"); return;
        }
        if (tank.getProviderSpeed(HbmFluids.WATER, 0) != 0L || tank.getDemand(HbmFluids.WATER, 0) != 16_000_000L
                || tank.getFluidAvailable(HbmFluids.WATER, 0) != 0L) {
            helper.fail("Mode 0 is not receive-only"); return;
        }

        tank.tank.setFill(8_000_000);
        tank.setMode(BigAssTankEntity.MODE_SEND);
        if (tank.getProviderSpeed(HbmFluids.WATER, 0) != 80_000L
                || tank.getReceiverSpeed(HbmFluids.WATER, 0) != 0L
                || tank.getFluidAvailable(HbmFluids.WATER, 0) != 8_000_000L) {
            helper.fail("Mode 2 is not send-only at max(50,000, fill / 100)"); return;
        }
        if (tank.getComparatorPower() != 8) {
            helper.fail("Half-full comparator output is " + tank.getComparatorPower() + " instead of 8"); return;
        }
        tank.setMode(BigAssTankEntity.MODE_BOTH);
        if (tank.getProviderSpeed(HbmFluids.WATER, 0) != 80_000L
                || tank.getReceiverSpeed(HbmFluids.WATER, 0) != 80_000L) {
            helper.fail("Mode 1 does not send and receive at both speeds"); return;
        }
        tank.setMode(BigAssTankEntity.MODE_DISABLED);
        if (tank.getProviderSpeed(HbmFluids.WATER, 0) != 0L || tank.getReceiverSpeed(HbmFluids.WATER, 0) != 0L
                || tank.getDemand(HbmFluids.WATER, 0) != 0L || tank.getFluidAvailable(HbmFluids.WATER, 0) != 0L) {
            helper.fail("Mode 3 is not disabled"); return;
        }
        tank.setMode(BigAssTankEntity.MODE_RECEIVE);
        tank.tank.setFill(16_000_000);
        if (tank.getComparatorPower() != 15) {
            helper.fail("Full-tank comparator output is not 15"); return;
        }
        if (!tank.canConnect(HbmFluids.WATER, Direction.NORTH)
                || !tank.canConnect(HbmFluids.WATER, Direction.EAST)
                || tank.canConnect(HbmFluids.HEAVYWATER, Direction.UP)) {
            helper.fail("Big tank connection does not follow the original barrel type-only rule"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bigAssTankNbtIdentifierAndMenu(GameTestHelper helper) {
        BigAssTankEntity tank = placeTank(helper, new BlockPos(1, 1, 1));
        if (tank == null) { helper.fail("Big tank core was not created"); return; }

        tank.setTankType(HbmFluids.HEAVYWATER);
        tank.tank.setFill(1_234_567);
        tank.setMode(BigAssTankEntity.MODE_SEND);
        ItemStack identifier = ItemFluidIdentifier.create(HbmFluids.WATER, HbmFluids.NONE);
        tank.setItem(0, identifier);

        CompoundTag saved = tank.saveWithoutMetadata();
        if (!saved.contains("mode") || !saved.contains("tank") || !saved.contains("tank_type")
                || saved.getShort("mode") != BigAssTankEntity.MODE_SEND) {
            helper.fail("Big tank NBT does not use the original mode/tank/tank_type keys"); return;
        }
        BigAssTankEntity loaded = new BigAssTankEntity(tank.getBlockPos(), tank.getBlockState());
        loaded.load(saved);
        if (loaded.getMode() != BigAssTankEntity.MODE_SEND || loaded.tank.getFill() != 1_234_567
                || loaded.tank.getTankType() != HbmFluids.HEAVYWATER) {
            helper.fail("Big tank NBT round-trip lost mode or tank contents"); return;
        }

        Player player = helper.makeMockPlayer();
        var menu = tank.createMenu(0, player.getInventory(), player);
        if (!(menu instanceof BigAssTankMenu bigMenu) || bigMenu.slots.size() != 42
                || bigMenu.fill() != 1_234_567 || bigMenu.capacity() != 16_000_000) {
            helper.fail("Big tank menu has the wrong slots or data"); return;
        }
        if (!bigMenu.clickMenuButton(player, 0) || tank.getMode() != BigAssTankEntity.MODE_DISABLED) {
            helper.fail("The menu mode button does not cycle the original 0..3 modes"); return;
        }

        tank.tick();
        if (tank.tank.getTankType() != HbmFluids.WATER || !tank.getItem(0).isEmpty()
                || !tank.getItem(1).is(ItemFluidIdentifier.create(HbmFluids.WATER, HbmFluids.NONE).getItem())) {
            helper.fail("The identifier in slot 0 did not set the type and move to slot 1"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void extractorNbtUsesOriginalKeys(GameTestHelper helper) {
        DeuteriumExtractorEntity extractor = placeExtractor(helper, new BlockPos(1, 1, 1));
        if (extractor == null) { helper.fail("Extractor core was not created"); return; }
        extractor.tanks[0].setFill(777);
        extractor.tanks[1].setFill(33);
        extractor.power = 4_321L;

        CompoundTag saved = extractor.saveWithoutMetadata();
        if (!saved.contains("power") || !saved.contains("water") || !saved.contains("heavyWater")) {
            helper.fail("Extractor NBT does not use power/water/heavyWater"); return;
        }
        DeuteriumExtractorEntity loaded = new DeuteriumExtractorEntity(extractor.getBlockPos(), extractor.getBlockState());
        loaded.load(saved);
        if (loaded.power != 4_321L || loaded.tanks[0].getFill() != 777 || loaded.tanks[1].getFill() != 33) {
            helper.fail("Extractor NBT round-trip failed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fluidRolesAndConnectionSidesMatchOriginal(GameTestHelper helper) {
        DeuteriumExtractorEntity extractor = placeExtractor(helper, new BlockPos(1, 1, 1));
        if (extractor == null) { helper.fail("Extractor core was not created"); return; }
        if (extractor.getAllTanks().length != 2 || extractor.getReceivingTanks().length != 1
                || extractor.getSendingTanks().length != 1
                || extractor.getReceivingTanks()[0] != extractor.tanks[0]
                || extractor.getSendingTanks()[0] != extractor.tanks[1]) {
            helper.fail("Extractor tank roles are not water-in/heavy-water-out"); return;
        }
        for (Direction side : Direction.values()) {
            if (!extractor.canConnect(HbmFluids.WATER, side)
                    || !extractor.canConnect(HbmFluids.HEAVYWATER, side)) {
                helper.fail("The extractor refuses its two fluids on side " + side); return;
            }
        }
        if (extractor.canConnect(HbmFluids.DEUTERIUM, Direction.UP)) {
            helper.fail("The extractor accepts DEUTERIUM, which it does not hold"); return;
        }

        helper.getLevel().setBlockAndUpdate(helper.absolutePos(new BlockPos(1, 2, 1)),
                DeuteriumRegistration.MACHINE_DEUTERIUM_TOWER.get().defaultBlockState());
        if (helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(1, 2, 1)))
                instanceof DeuteriumTowerEntity tower) {
            if (!tower.canConnect(HbmFluids.WATER, Direction.NORTH) || !tower.canConnect(HbmFluids.WATER, Direction.DOWN)
                    || !tower.canConnect(HbmFluids.WATER, Direction.UP)
                    || !tower.canConnect(Direction.NORTH) || !tower.canConnect(Direction.UP)) {
                helper.fail("Tower connection does not follow the original all-face proxy rule"); return;
            }
        } else {
            helper.fail("Tower core was not created for the side check"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void puf6TankIsTheOriginalEmptyDecoration(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        player.setYRot(0F);
        BlockItem item = (BlockItem) DeuteriumRegistration.MACHINE_PUF6_TANK_ITEM.get();
        if (!item.place(placementContext(player, helper.absolutePos(new BlockPos(1, 1, 1)), item)).consumesAction()) {
            helper.fail("PUF6 tank placement failed"); return;
        }
        BlockEntity be = helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(1, 1, 1)));
        if (!(be instanceof PuF6TankEntity) || be instanceof IFluidUser || be instanceof IEnergyHandler
                || be instanceof MenuProvider || be instanceof WorldlyContainer) {
            helper.fail("PUF6 tank block entity is not the original empty TileEntity"); return;
        }
        BlockState state = helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(1, 1, 1)));
        if (state.getValue(PuF6TankBlock.FACING) != FACING) {
            helper.fail("PUF6 tank facing is not the original placement direction"); return;
        }
        List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)),
                null, null, new ItemStack(Items.IRON_PICKAXE));
        if (!drops.isEmpty()) {
            helper.fail("PUF6 tank dropped an item, but the original getItemDropped returns null"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void extractorAnvilRecipeKeepsOriginalIngredients(GameTestHelper helper) {
        AnvilConstructionRecipe recipe = null;
        for (AnvilConstructionRecipe candidate : AnvilRecipes.getConstruction()) {
            if (candidate.output.size() == 1
                    && candidate.output.get(0).stack.is(DeuteriumRegistration.MACHINE_DEUTERIUM_EXTRACTOR_ITEM.get())) {
                recipe = candidate;
                break;
            }
        }
        if (recipe == null) { helper.fail("The deuterium extractor anvil recipe is missing"); return; }
        if (recipe.tierLower != 2 || recipe.input.size() != 4
                || recipe.input.get(0).stacksize != 12 || recipe.input.get(1).stacksize != 4
                || recipe.input.get(2).stacksize != 6 || recipe.input.get(3).stacksize != 2) {
            helper.fail("The extractor anvil recipe is not tier 2 with 12/4/6/2 ingredients"); return;
        }
        helper.succeed();
    }

    private static DeuteriumExtractorEntity placeExtractor(GameTestHelper helper, BlockPos pos) {
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(pos),
                DeuteriumRegistration.MACHINE_DEUTERIUM_EXTRACTOR.get().defaultBlockState());
        return helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof DeuteriumExtractorEntity extractor
                ? extractor : null;
    }

    private static BigAssTankEntity placeTank(GameTestHelper helper, BlockPos pos) {
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(pos),
                DeuteriumRegistration.MACHINE_BIGASSTANK.get().defaultBlockState());
        return helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof BigAssTankEntity tank
                ? tank : null;
    }

    private static void expectId(GameTestHelper helper, Block block, String id) {
        ResourceLocation key = ForgeRegistries.BLOCKS.getKey(block);
        if (key == null || !key.equals(new ResourceLocation("hbm", id))) {
            helper.fail("Block id is " + key + " instead of hbm:" + id);
        }
    }

    private static void expectItemId(GameTestHelper helper, net.minecraft.world.item.Item item, String id) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
        if (key == null || !key.equals(new ResourceLocation("hbm", id))) {
            helper.fail("Item id is " + key + " instead of hbm:" + id);
        }
    }

    private static BlockPlaceContext placementContext(Player player, BlockPos pos, BlockItem item) {
        return new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(item),
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }
}
