package com.hbm.port.machine.converters;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.energy.CableEntity;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.energy.PowerTestContent;
import com.hbm.port.energy.UniNodespace;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests for the converter slice: the four block ids with the original hardness,
 * resistance, loot and description ids, the two HE/RF conversion formulas down to the integer
 * truncation, the real Forge Energy exchange and the UNINOS output, the drain's half-per-tick spill
 * and its three-sided fluid port, the funnel's nine/four compression with all three modes, the
 * sided access rules, the menu button and the original NBT keys of all four machines.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ConvertersGameTests {
    private static final BlockPos HE_RF_POS = new BlockPos(1, 1, 1);
    private static final BlockPos RF_HE_POS = new BlockPos(2, 1, 1);
    private static final BlockPos DRAIN_POS = new BlockPos(1, 3, 1);
    private static final BlockPos FUNNEL_POS = new BlockPos(3, 3, 1);

    @GameTest(template = "empty")
    public static void registrationsKeepOriginalIdsAndValues(GameTestHelper helper) {
        expectBlockId(helper, ConverterRegistration.MACHINE_CONVERTER_HE_RF.get(), "machine_converter_he_rf");
        expectBlockId(helper, ConverterRegistration.MACHINE_CONVERTER_RF_HE.get(), "machine_converter_rf_he");
        expectBlockId(helper, ConverterRegistration.MACHINE_DRAIN.get(), "machine_drain");
        expectBlockId(helper, ConverterRegistration.MACHINE_FUNNEL.get(), "machine_funnel");
        expectBlockId(helper, ConverterRegistration.OIL_SPILL.get(), "oil_spill");

        expectItemId(helper, ConverterRegistration.MACHINE_CONVERTER_HE_RF_ITEM.get(), "machine_converter_he_rf");
        expectItemId(helper, ConverterRegistration.MACHINE_CONVERTER_RF_HE_ITEM.get(), "machine_converter_rf_he");
        expectItemId(helper, ConverterRegistration.MACHINE_DRAIN_ITEM.get(), "machine_drain");
        expectItemId(helper, ConverterRegistration.MACHINE_FUNNEL_ITEM.get(), "machine_funnel");
        if (ForgeRegistries.ITEMS.containsKey(ConverterRegistration.id("oil_spill"))) {
            helper.fail("The oil-spill support block got an item of its own"); return;
        }

        expectBlockValues(helper, ConverterRegistration.MACHINE_CONVERTER_HE_RF.get(), 5.0F, 10.0F, true);
        expectBlockValues(helper, ConverterRegistration.MACHINE_CONVERTER_RF_HE.get(), 5.0F, 10.0F, true);
        expectBlockValues(helper, ConverterRegistration.MACHINE_DRAIN.get(), 5.0F, 10.0F, true);
        expectBlockValues(helper, ConverterRegistration.MACHINE_FUNNEL.get(), 10.0F, 20.0F, true);
        if (ConverterRegistration.OIL_SPILL.get().defaultDestroyTime() != 0.1F) {
            helper.fail("The oil-spill layer is not hardness 0.1"); return;
        }

        if (!ConverterRegistration.MACHINE_FUNNEL.get().getDescriptionId().equals("block.hbm.machine_funnel")
                || !ConverterRegistration.MACHINE_DRAIN.get().getDescriptionId().equals("block.hbm.machine_drain")
                || !ConverterRegistration.MACHINE_CONVERTER_HE_RF.get().getDescriptionId()
                        .equals("block.hbm.machine_converter_he_rf")
                || !ConverterRegistration.MACHINE_CONVERTER_RF_HE.get().getDescriptionId()
                        .equals("block.hbm.machine_converter_rf_he")) {
            helper.fail("A block description id differs from block.hbm.<id>"); return;
        }
        if (!ConverterRegistration.MACHINE_FUNNEL.get().getLootTable().equals(ConverterRegistration.id("blocks/machine_funnel"))
                || !ConverterRegistration.MACHINE_DRAIN.get().getLootTable().equals(ConverterRegistration.id("blocks/machine_drain"))
                || !ConverterRegistration.MACHINE_CONVERTER_HE_RF.get().getLootTable()
                        .equals(ConverterRegistration.id("blocks/machine_converter_he_rf"))
                || !ConverterRegistration.MACHINE_CONVERTER_RF_HE.get().getLootTable()
                        .equals(ConverterRegistration.id("blocks/machine_converter_rf_he"))) {
            helper.fail("A machine loot table is not hbm:blocks/<id>"); return;
        }
        if (!ConverterRegistration.OIL_SPILL.get().getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("The oil-spill layer carries a loot table"); return;
        }
        if (ConverterRegistration.machines().size() != 4) {
            helper.fail("The slice does not expose exactly four machines"); return;
        }

        expectBlockEntityId(helper, ConverterRegistration.MACHINE_CONVERTER_HE_RF_ENTITY.get(), "machine_converter_he_rf");
        expectBlockEntityId(helper, ConverterRegistration.MACHINE_CONVERTER_RF_HE_ENTITY.get(), "machine_converter_rf_he");
        expectBlockEntityId(helper, ConverterRegistration.MACHINE_DRAIN_ENTITY.get(), "machine_drain");
        expectBlockEntityId(helper, ConverterRegistration.MACHINE_FUNNEL_ENTITY.get(), "machine_funnel");
        ResourceLocation menu = BuiltInRegistries.MENU.getKey(ConverterRegistration.MACHINE_FUNNEL_MENU.get());
        if (menu == null || !menu.equals(ConverterRegistration.id("machine_funnel"))) {
            helper.fail("The funnel menu id is wrong: " + menu); return;
        }

        if (ConverterHeRfEntity.MAX_POWER != 5_000_000L || ConverterHeRfEntity.HE_INPUT != 5L
                || ConverterHeRfEntity.RF_OUTPUT != 1L || ConverterHeRfEntity.INPUT_DECAY != 0.0D
                || ConverterHeRfEntity.RF_CAPACITY != 1_000_000 || ConverterHeRfEntity.RF_TRANSFER != 1_000_000
                || ConverterRfHeEntity.MAX_POWER != 5_000_000L || ConverterRfHeEntity.RF_INPUT != 2L
                || ConverterRfHeEntity.HE_OUTPUT != 5L || ConverterRfHeEntity.INPUT_DECAY != 0.0D
                || ConverterRfHeEntity.RF_CAPACITY != 1_000_000 || ConverterRfHeEntity.RF_TRANSFER != 1_000_000) {
            helper.fail("A converter ratio, buffer or limit differs from the original"); return;
        }
        if (MachineDrainEntity.TANK_CAPACITY != 2_000) {
            helper.fail("The drain tank is not 2,000 mB"); return;
        }
        if (MachineFunnelEntity.INVENTORY_SIZE != 18 || MachineFunnelEntity.INPUT_SLOTS != 9
                || MachineFunnelEntity.OUTPUT_OFFSET != 9 || MachineFunnelEntity.MODE_ALL != 0
                || MachineFunnelEntity.MODE_3x3 != 1 || MachineFunnelEntity.MODE_2x2 != 2) {
            helper.fail("A funnel slot or mode constant differs from the original"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void converterHeRfKeepsTheFiveToOneRatioAndBuffer(GameTestHelper helper) {
        ConverterHeRfEntity converter = place(helper, HE_RF_POS,
                ConverterRegistration.MACHINE_CONVERTER_HE_RF.get(), ConverterHeRfEntity.class);
        if (converter == null) { helper.fail("The HE to RF converter was not created"); return; }

        converter.power = 5_000_000L;
        converter.tick();
        if (converter.storage.getEnergyStored() != 1_000_000 || converter.power != 0L) {
            helper.fail("5,000,000 HE did not become 1,000,000 RF: power " + converter.power
                    + ", RF " + converter.storage.getEnergyStored()); return;
        }

        converter.power = 7L;
        converter.storage.setEnergyStored(0);
        converter.tick();
        if (converter.power != 2L || converter.storage.getEnergyStored() != 1) {
            helper.fail("7 HE did not become 1 RF and 2 HE remainder: power " + converter.power
                    + ", RF " + converter.storage.getEnergyStored()); return;
        }

        converter.tick();
        if (converter.power != 2L || converter.storage.getEnergyStored() != 1) {
            helper.fail("2 HE remainder created RF: power " + converter.power
                    + ", RF " + converter.storage.getEnergyStored()); return;
        }

        converter.power = 5_000_000L;
        converter.storage.setEnergyStored(999_999);
        converter.tick();
        if (converter.storage.getEnergyStored() != 1_000_000 || converter.power != 4_999_995L) {
            helper.fail("The RF buffer did not clamp at 1,000,000: power " + converter.power
                    + ", RF " + converter.storage.getEnergyStored()); return;
        }

        if (converter.getMaxPower() != 5_000_000L
                || converter.getPriority() != com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority.LOW) {
            helper.fail("The converter lost its 5,000,000 HE buffer or LOW priority"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void converterRfHeKeepsTheTwoToFiveRatioAndTruncates(GameTestHelper helper) {
        ConverterRfHeEntity converter = place(helper, HE_RF_POS,
                ConverterRegistration.MACHINE_CONVERTER_RF_HE.get(), ConverterRfHeEntity.class);
        if (converter == null) { helper.fail("The RF to HE converter was not created"); return; }

        converter.storage.setEnergyStored(1_000_000);
        converter.tick();
        if (converter.storage.getEnergyStored() != 0 || converter.power != 2_500_000L) {
            helper.fail("1,000,000 RF did not become 2,500,000 HE: power " + converter.power
                    + ", RF " + converter.storage.getEnergyStored()); return;
        }

        converter.power = 0L;
        converter.storage.setEnergyStored(3);
        converter.tick();
        if (converter.power != 7L || converter.storage.getEnergyStored() != 0) {
            helper.fail("3 RF did not convert to the truncated 7 HE: power " + converter.power); return;
        }

        converter.power = 4_999_997L;
        converter.storage.setEnergyStored(1);
        converter.tick();
        if (converter.power != 4_999_999L || converter.storage.getEnergyStored() != 0) {
            helper.fail("The HE buffer did not clamp through the 2 RF step: power " + converter.power); return;
        }

        converter.power = 4_999_999L;
        converter.storage.setEnergyStored(1_000_000);
        converter.tick();
        if (converter.power != 4_999_999L || converter.storage.getEnergyStored() != 1_000_000) {
            helper.fail("The converter converted past its 5,000,000 HE buffer"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void convertersExchangeThroughTheForgeEnergyCapability(GameTestHelper helper) {
        ConverterHeRfEntity heRf = place(helper, HE_RF_POS,
                ConverterRegistration.MACHINE_CONVERTER_HE_RF.get(), ConverterHeRfEntity.class);
        ConverterRfHeEntity rfHe = place(helper, RF_HE_POS,
                ConverterRegistration.MACHINE_CONVERTER_RF_HE.get(), ConverterRfHeEntity.class);
        if (heRf == null || rfHe == null) { helper.fail("A converter block entity is missing"); return; }
        if (!heRf.getBlockPos().relative(Direction.EAST).equals(rfHe.getBlockPos())) {
            helper.fail("The two converters are not adjacent"); return;
        }

        heRf.power = 5_000_000L;
        heRf.tick();
        if (rfHe.storage.getEnergyStored() != 1_000_000 || heRf.storage.getEnergyStored() != 0) {
            helper.fail("The HE converter did not push 1,000,000 RF into its neighbour: "
                    + rfHe.storage.getEnergyStored()); return;
        }

        rfHe.tick();
        if (rfHe.power != 2_500_000L || rfHe.storage.getEnergyStored() != 0) {
            helper.fail("The RF converter did not turn the pushed RF into 2,500,000 HE: "
                    + rfHe.power); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void converterRfHeFeedsItsUninosPowerPort(GameTestHelper helper) {
        UniNodespace.clearAll();
        ConverterRfHeEntity converter = place(helper, new BlockPos(1, 1, 1),
                ConverterRegistration.MACHINE_CONVERTER_RF_HE.get(), ConverterRfHeEntity.class);
        if (converter == null) { helper.fail("The RF to HE converter was not created"); return; }

        helper.setBlock(new BlockPos(2, 1, 1), EnergyRegistration.RED_CABLE.get());
        helper.setBlock(new BlockPos(3, 1, 1), EnergyRegistration.POWER_TEST_RECEIVER.get());
        CableEntity cable = (CableEntity) helper.getBlockEntity(new BlockPos(2, 1, 1));
        PowerTestContent.ReceiverEntity receiver =
                (PowerTestContent.ReceiverEntity) helper.getBlockEntity(new BlockPos(3, 1, 1));
        if (cable == null || receiver == null) { helper.fail("The cable or test receiver is missing"); return; }

        converter.power = 2_500_000L;
        receiver.maxPower = 10_000_000L;
        receiver.speed = 10_000_000L;

        converter.tick();
        cable.tick(helper.getLevel());
        UniNodespace.tick(helper.getLevel());
        converter.tick();
        UniNodespace.tick(helper.getLevel());

        if (receiver.power != 2_500_000L || converter.power != 0L) {
            helper.fail("The UNINOS net did not carry the 2,500,000 HE: receiver " + receiver.power
                    + ", converter " + converter.power); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void drainSpillsHalfPerTickAndKeepsItsThreeSidedPort(GameTestHelper helper) {
        MachineDrainEntity drain = place(helper, DRAIN_POS,
                ConverterRegistration.MACHINE_DRAIN.get(), MachineDrainEntity.class);
        if (drain == null) { helper.fail("The drain was not created"); return; }

        drain.tank.setTankType(HbmFluids.WATER);
        drain.tank.setFill(2_000);
        drain.tick();
        if (drain.tank.getFill() != 1_000) {
            helper.fail("The drain did not spill half of 2,000 mB: " + drain.tank.getFill()); return;
        }
        for (int tick = 0; tick < 11; tick++) drain.tick();
        if (drain.tank.getFill() != 0) {
            helper.fail("The drain did not reach 0 mB after the original 12 ticks: "
                    + drain.tank.getFill()); return;
        }

        drain.tank.setTankType(HbmFluids.OIL);
        Direction facing = drain.getBlockState().getValue(MachineDrainBlock.FACING);
        if (!drain.canConnect(HbmFluids.OIL, facing)
                || !drain.canConnect(HbmFluids.OIL, facing.getClockWise())
                || !drain.canConnect(HbmFluids.OIL, facing.getCounterClockWise())) {
            helper.fail("The drain does not accept its three original horizontal port sides"); return;
        }
        if (drain.canConnect(HbmFluids.OIL, facing.getOpposite())
                || drain.canConnect(HbmFluids.OIL, Direction.UP)
                || drain.canConnect(HbmFluids.OIL, Direction.DOWN)
                || drain.canConnect(HbmFluids.WATER, facing)) {
            helper.fail("The drain accepts a side or fluid it must refuse"); return;
        }
        if (drain.getDemand(HbmFluids.OIL, 0) != 2_000 || drain.getReceivingTanks().length != 1
                || drain.getFluidPriority() != com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority.LOW) {
            helper.fail("The drain tank demand, tank list or LOW fluid priority is wrong"); return;
        }
        if (drain.transferFluid(HbmFluids.OIL, 0, 500) != 0 || drain.tank.getFill() != 500) {
            helper.fail("A 500 mB OIL transfer did not fill the drain: " + drain.tank.getFill()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void funnelCompressesNineAndFourItems(GameTestHelper helper) {
        MachineFunnelEntity.clearRecipeCaches();
        MachineFunnelEntity funnel = place(helper, FUNNEL_POS,
                ConverterRegistration.MACHINE_FUNNEL.get(), MachineFunnelEntity.class);
        if (funnel == null) { helper.fail("The funnel was not created"); return; }

        funnel.setItem(0, new ItemStack(Items.IRON_INGOT, 9));
        funnel.tick();
        if (!funnel.getItem(9).is(Items.IRON_BLOCK) || funnel.getItem(9).getCount() != 1
                || !funnel.getItem(0).isEmpty()) {
            helper.fail("Nine iron ingots did not become one iron block: " + funnel.getItem(9)); return;
        }

        funnel.setItem(1, new ItemStack(Items.OAK_PLANKS, 4));
        funnel.tick();
        if (!funnel.getItem(10).is(Items.CRAFTING_TABLE) || funnel.getItem(10).getCount() != 1
                || !funnel.getItem(1).isEmpty()) {
            helper.fail("Four planks did not become one crafting table: " + funnel.getItem(10)); return;
        }

        funnel.setItem(2, new ItemStack(Items.IRON_INGOT, 13));
        funnel.tick();
        if (funnel.getItem(2).getCount() != 4 || funnel.getItem(11).getCount() != 1
                || !funnel.getItem(11).is(Items.IRON_BLOCK)) {
            helper.fail("A 13-ingot stack did not leave 4 ingots and one block"); return;
        }
        funnel.tick();
        if (funnel.getItem(2).getCount() != 4 || funnel.getItem(11).getCount() != 1) {
            helper.fail("The remaining 4 ingots overwrote the mismatching iron-block output"); return;
        }

        funnel.setItem(2, new ItemStack(Items.IRON_INGOT, 9));
        funnel.tick();
        if (funnel.getItem(11).getCount() != 2 || !funnel.getItem(2).isEmpty()) {
            helper.fail("The output slot did not grow from one to two iron blocks: "
                    + funnel.getItem(11).getCount()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void funnelModesSidedAccessAndMenu(GameTestHelper helper) {
        MachineFunnelEntity.clearRecipeCaches();
        MachineFunnelEntity funnel = place(helper, FUNNEL_POS,
                ConverterRegistration.MACHINE_FUNNEL.get(), MachineFunnelEntity.class);
        if (funnel == null) { helper.fail("The funnel was not created"); return; }

        funnel.setMode(MachineFunnelEntity.MODE_3x3);
        funnel.setItem(0, new ItemStack(Items.OAK_PLANKS, 4));
        funnel.tick();
        if (!funnel.getItem(9).isEmpty() || funnel.getItem(0).getCount() != 4) {
            helper.fail("3x3-only mode compressed a 2x2 recipe"); return;
        }

        funnel.setItem(0, ItemStack.EMPTY);
        funnel.setMode(MachineFunnelEntity.MODE_2x2);
        funnel.setItem(1, new ItemStack(Items.IRON_INGOT, 9));
        funnel.tick();
        Item plateIron = BuiltInRegistries.ITEM.get(ConverterRegistration.id("plate_iron"));
        if (!funnel.getItem(10).is(plateIron) || funnel.getItem(10).getCount() != 4
                || funnel.getItem(1).getCount() != 5) {
            helper.fail("2x2-only mode did not use the 2x2 iron plate recipe: output "
                    + funnel.getItem(10) + ", input " + funnel.getItem(1)); return;
        }
        funnel.setItem(1, ItemStack.EMPTY);
        funnel.setItem(0, new ItemStack(Items.OAK_PLANKS, 4));
        funnel.tick();
        if (!funnel.getItem(9).is(Items.CRAFTING_TABLE)) {
            helper.fail("2x2-only mode did not compress the four planks"); return;
        }
        funnel.setMode(MachineFunnelEntity.MODE_ALL);

        int[] bottom = funnel.getSlotsForFace(Direction.DOWN);
        int[] top = funnel.getSlotsForFace(Direction.UP);
        if (bottom.length != 9 || top.length != 9 || bottom[0] != 9 || top[0] != 0) {
            helper.fail("The funnel sided slot tables are wrong"); return;
        }
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        if (!funnel.canTakeItemThroughFace(9, iron, Direction.DOWN)
                || funnel.canTakeItemThroughFace(0, iron, Direction.DOWN)
                || funnel.canTakeItemThroughFace(0, iron, Direction.UP)
                || !funnel.canTakeItemThroughFace(0, iron, Direction.NORTH)
                || funnel.canTakeItemThroughFace(9, iron, Direction.NORTH)) {
            helper.fail("The funnel extract rules differ from canExtractItem"); return;
        }
        if (funnel.canPlaceItemThroughFace(9, iron, Direction.NORTH)
                || !funnel.canPlaceItemThroughFace(0, iron, Direction.UP)
                || funnel.canPlaceItemThroughFace(0, new ItemStack(Items.DIRT), Direction.UP)) {
            helper.fail("The funnel insert filter differs from isItemValidForSlot"); return;
        }

        Player player = helper.makeMockPlayer();
        MachineFunnelMenu menu = new MachineFunnelMenu(0, player.getInventory(), funnel, funnel.data());
        if (menu.slots.size() != 54 || menu.mode() != MachineFunnelEntity.MODE_ALL) {
            helper.fail("The funnel menu has " + menu.slots.size() + " slots or the wrong mode"); return;
        }
        if (menu.getSlot(9).mayPlace(iron) || !menu.getSlot(0).mayPlace(iron)) {
            helper.fail("The funnel menu does not keep the output take-only"); return;
        }
        if (!menu.clickMenuButton(player, MachineFunnelMenu.BUTTON_CYCLE_MODE) || menu.mode() != MachineFunnelEntity.MODE_3x3) {
            helper.fail("The first mode button click did not select 3x3"); return;
        }
        menu.clickMenuButton(player, MachineFunnelMenu.BUTTON_CYCLE_MODE);
        menu.clickMenuButton(player, MachineFunnelMenu.BUTTON_CYCLE_MODE);
        if (menu.mode() != MachineFunnelEntity.MODE_ALL) {
            helper.fail("The mode button did not wrap back to 0: " + menu.mode()); return;
        }
        if (menu.clickMenuButton(player, 99)) {
            helper.fail("An unknown menu button was accepted"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void allFourMachinesSaveTheirOriginalKeys(GameTestHelper helper) {
        ConverterHeRfEntity heRf = new ConverterHeRfEntity(BlockPos.ZERO,
                ConverterRegistration.MACHINE_CONVERTER_HE_RF.get().defaultBlockState());
        heRf.power = 4_321_000L;
        heRf.storage.setEnergyStored(654_321);
        CompoundTag heTag = heRf.saveWithFullMetadata();
        if (heTag.getLong("power") != 4_321_000L || heTag.getInt("Energy") != 654_321) {
            helper.fail("The HE to RF converter did not save power/Energy"); return;
        }
        ConverterHeRfEntity heLoaded = new ConverterHeRfEntity(BlockPos.ZERO,
                ConverterRegistration.MACHINE_CONVERTER_HE_RF.get().defaultBlockState());
        heLoaded.load(heTag);
        if (heLoaded.power != 4_321_000L || heLoaded.storage.getEnergyStored() != 654_321) {
            helper.fail("The HE to RF converter did not load power/Energy"); return;
        }

        ConverterRfHeEntity rfHe = new ConverterRfHeEntity(BlockPos.ZERO,
                ConverterRegistration.MACHINE_CONVERTER_RF_HE.get().defaultBlockState());
        rfHe.power = 1_234_567L;
        rfHe.storage.setEnergyStored(765_432);
        CompoundTag rfTag = rfHe.saveWithFullMetadata();
        ConverterRfHeEntity rfLoaded = new ConverterRfHeEntity(BlockPos.ZERO,
                ConverterRegistration.MACHINE_CONVERTER_RF_HE.get().defaultBlockState());
        rfLoaded.load(rfTag);
        if (rfLoaded.power != 1_234_567L || rfLoaded.storage.getEnergyStored() != 765_432) {
            helper.fail("The RF to HE converter did not round-trip power/Energy"); return;
        }

        MachineDrainEntity drain = new MachineDrainEntity(BlockPos.ZERO,
                ConverterRegistration.MACHINE_DRAIN.get().defaultBlockState());
        drain.tank.setTankType(HbmFluids.OIL);
        drain.tank.setFill(1_234);
        CompoundTag drainTag = drain.saveWithFullMetadata();
        if (drainTag.getInt("t") != 1_234 || drainTag.getInt("t_max") != 2_000
                || drainTag.getInt("t_type") != HbmFluids.OIL.getId() || drainTag.getShort("t_p") != 0) {
            helper.fail("The drain did not save t/t_max/t_type/t_p"); return;
        }
        MachineDrainEntity drainLoaded = new MachineDrainEntity(BlockPos.ZERO,
                ConverterRegistration.MACHINE_DRAIN.get().defaultBlockState());
        drainLoaded.load(drainTag);
        if (drainLoaded.tank.getTankType() != HbmFluids.OIL || drainLoaded.tank.getFill() != 1_234) {
            helper.fail("The drain tank did not round-trip"); return;
        }

        MachineFunnelEntity funnel = new MachineFunnelEntity(BlockPos.ZERO,
                ConverterRegistration.MACHINE_FUNNEL.get().defaultBlockState());
        funnel.setMode(MachineFunnelEntity.MODE_2x2);
        funnel.setItem(4, new ItemStack(Items.IRON_INGOT, 7));
        CompoundTag funnelTag = funnel.saveWithFullMetadata();
        if (funnelTag.getInt("mode") != 2 || funnelTag.getList("items", Tag.TAG_COMPOUND).size() != 1) {
            helper.fail("The funnel did not save mode/items"); return;
        }
        CompoundTag entry = funnelTag.getList("items", Tag.TAG_COMPOUND).getCompound(0);
        if (entry.getByte("slot") != 4) {
            helper.fail("The funnel saved the wrong slot index"); return;
        }
        MachineFunnelEntity funnelLoaded = new MachineFunnelEntity(BlockPos.ZERO,
                ConverterRegistration.MACHINE_FUNNEL.get().defaultBlockState());
        funnelLoaded.load(funnelTag);
        if (funnelLoaded.mode != MachineFunnelEntity.MODE_2x2
                || funnelLoaded.getItem(4).getCount() != 7 || !funnelLoaded.getItem(4).is(Items.IRON_INGOT)) {
            helper.fail("The funnel inventory did not round-trip"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void originalCraftingRecipesExist(GameTestHelper helper) {
        TransientCraftingContainer heRfGrid = grid();
        fillRow(heRfGrid, 0, item("circuit_capacitor"));
        fillRow(heRfGrid, 1, Items.REDSTONE);
        fillRow(heRfGrid, 2, item("ingot_steel"));
        if (!expectRecipe(helper, "machine_converter_he_rf", heRfGrid,
                ConverterRegistration.MACHINE_CONVERTER_HE_RF_ITEM.get())) return;

        TransientCraftingContainer rfHeGrid = grid();
        fillRow(rfHeGrid, 0, Items.REDSTONE);
        fillRow(rfHeGrid, 1, item("wire_fine_red_copper"));
        fillRow(rfHeGrid, 2, item("ingot_steel"));
        if (!expectRecipe(helper, "machine_converter_rf_he", rfHeGrid,
                ConverterRegistration.MACHINE_CONVERTER_RF_HE_ITEM.get())) return;

        TransientCraftingContainer funnelGrid = grid();
        Item steel = item("ingot_steel");
        for (int slot : new int[]{0, 2, 3, 5, 7}) funnelGrid.setItem(slot, new ItemStack(steel));
        funnelGrid.setItem(4, new ItemStack(Items.REDSTONE));
        if (!expectRecipe(helper, "machine_funnel", funnelGrid,
                ConverterRegistration.MACHINE_FUNNEL_ITEM.get())) return;

        TransientCraftingContainer drainGrid = grid();
        Item castSteel = item("plate_cast_steel");
        for (int slot : new int[]{0, 1, 2, 6, 7, 8}) drainGrid.setItem(slot, new ItemStack(castSteel));
        drainGrid.setItem(3, new ItemStack(item("tank_steel")));
        if (!expectRecipe(helper, "machine_drain", drainGrid,
                ConverterRegistration.MACHINE_DRAIN_ITEM.get())) return;
        helper.succeed();
    }

    /// HELPERS ///

    private static <T extends BlockEntity> T place(GameTestHelper helper, BlockPos pos, Block block, Class<T> type) {
        helper.setBlock(pos, block);
        BlockEntity entity = helper.getBlockEntity(pos);
        return type.isInstance(entity) ? type.cast(entity) : null;
    }

    private static Item item(String id) { return BuiltInRegistries.ITEM.get(ConverterRegistration.id(id)); }

    private static TransientCraftingContainer grid() {
        AbstractContainerMenu menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        return new TransientCraftingContainer(menu, 3, 3);
    }

    private static void fillRow(TransientCraftingContainer grid, int row, Item item) {
        for (int column = 0; column < 3; column++) grid.setItem(row * 3 + column, new ItemStack(item));
    }

    private static boolean expectRecipe(GameTestHelper helper, String id, TransientCraftingContainer grid, Item result) {
        var recipe = helper.getLevel().getRecipeManager().byKey(ConverterRegistration.id(id)).orElse(null);
        if (!(recipe instanceof net.minecraft.world.item.crafting.CraftingRecipe crafting)) {
            helper.fail("Recipe " + id + " is missing or not a crafting recipe"); return false;
        }
        if (!crafting.matches(grid, helper.getLevel())) {
            helper.fail("Recipe " + id + " does not match its original pattern"); return false;
        }
        if (!crafting.assemble(grid, helper.getLevel().registryAccess()).is(result)) {
            helper.fail("Recipe " + id + " does not craft " + result); return false;
        }
        return true;
    }

    private static void expectBlockId(GameTestHelper helper, Block block, String id) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(block);
        if (key == null || !key.equals(ConverterRegistration.id(id))) {
            helper.fail("Block " + id + " is registered as " + key);
        }
    }

    private static void expectItemId(GameTestHelper helper, Item item, String id) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
        if (key == null || !key.equals(ConverterRegistration.id(id))) {
            helper.fail("Item " + id + " is registered as " + key);
        }
    }

    private static void expectBlockEntityId(GameTestHelper helper, net.minecraft.world.level.block.entity.BlockEntityType<?> type,
            String id) {
        ResourceLocation key = ForgeRegistries.BLOCK_ENTITY_TYPES.getKey(type);
        if (key == null || !key.equals(ConverterRegistration.id(id))) {
            helper.fail("Block entity " + id + " is registered as " + key);
        }
    }

    private static void expectBlockValues(GameTestHelper helper, Block block, float hardness, float resistance,
            boolean pickaxe) {
        if (block.defaultDestroyTime() != hardness || block.getExplosionResistance() != resistance) {
            helper.fail(block + " does not keep the original hardness/resistance " + hardness + "/" + resistance);
            return;
        }
        if (pickaxe && !block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail(block + " is not in the pickaxe tag");
        }
    }
}
