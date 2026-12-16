package com.hbm.port.machine.oreproc;

import com.hbm.port.machine.battery.BatteryRegistration;
import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.foundry.FoundryRegistration;
import com.hbm.port.machine.foundry.ItemMold;
import com.hbm.port.machine.foundry.MoltenMaterials;
import com.hbm.port.machine.foundry.MoltenShapes;
import com.hbm.port.machine.foundry.MoltenStack;
import com.hbm.port.machine.foundry.FoundryBasinEntity;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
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

/**
 * Contract tests for the ore-processing slice: the original multiblock footprints, the crystallizer
 * and arc furnace constants, one exact recipe per machine, the stop conditions, the electrode wear,
 * the molten bath, NBT round-trips and the menu rules.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class OreProcGameTests {
    private static final String TEMPLATE = "oreproc_layout";
    private static final BlockPos CRYSTALLIZER_ANCHOR = new BlockPos(4, 2, 5);
    private static final BlockPos ARC_ANCHOR = new BlockPos(9, 2, 10);

    @GameTest(template = TEMPLATE)
    public static void blocksKeepOriginalPropertiesAndRegistration(GameTestHelper helper) {
        for (Block block : new Block[]{OreProcRegistration.MACHINE_CRYSTALLIZER.get(), OreProcRegistration.MACHINE_CRYSTALLIZER_PART.get(),
                OreProcRegistration.MACHINE_ARC_FURNACE.get(), OreProcRegistration.MACHINE_ARC_FURNACE_PART.get()}) {
            if (block.defaultDestroyTime() != 5.0F) { helper.fail("An ore-processing block lost the original hardness 5"); return; }
            if (block.getExplosionResistance() != 10.0F) { helper.fail("An ore-processing block lost the original resistance 10"); return; }
        }
        if (!OreProcRegistration.MACHINE_CRYSTALLIZER_PART.get().getLootTable().equals(BuiltInLootTables.EMPTY)
                || !OreProcRegistration.MACHINE_ARC_FURNACE_PART.get().getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("An invisible shell block carries a loot table"); return;
        }
        TagKey<Block> mineable = BlockTags.create(new ResourceLocation(HbmPort.MOD_ID, "oreproc_mineable"));
        for (Block block : new Block[]{OreProcRegistration.MACHINE_CRYSTALLIZER.get(), OreProcRegistration.MACHINE_CRYSTALLIZER_PART.get(),
                OreProcRegistration.MACHINE_ARC_FURNACE.get(), OreProcRegistration.MACHINE_ARC_FURNACE_PART.get()}) {
            if (!block.builtInRegistryHolder().is(mineable)) { helper.fail("An ore-processing block is missing from hbm:oreproc_mineable"); return; }
        }
        if (!OreProcRegistration.MACHINE_CRYSTALLIZER.get().getDescriptionId().equals("block.hbm.machine_crystallizer")
                || !OreProcRegistration.MACHINE_ARC_FURNACE.get().getDescriptionId().equals("block.hbm.machine_arc_furnace")) {
            helper.fail("The machines do not use the original block keys"); return;
        }

        if (CrystallizerEntity.MAX_POWER != 1_000_000L || CrystallizerEntity.DEMAND != 1_000
                || CrystallizerEntity.BASE_DURATION != 600 || CrystallizerEntity.TANK_CAPACITY != 8_000
                || CrystallizerEntity.INVENTORY_SIZE != 8) {
            helper.fail("Crystallizer constants differ from TileEntityMachineCrystallizer"); return;
        }
        if (ArcFurnaceEntity.MAX_POWER != 2_500_000L || ArcFurnaceEntity.INVENTORY_SIZE != 30
                || ArcFurnaceEntity.MAX_LIQUID != 82_944) {
            helper.fail("Arc furnace constants differ from TileEntityMachineArcFurnaceLarge"); return;
        }
        if (!net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(OreProcRegistration.MACHINE_CRYSTALLIZER_ENTITY.get()).equals(new ResourceLocation(HbmPort.MOD_ID, "machine_crystallizer"))
                || !net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(OreProcRegistration.MACHINE_ARC_FURNACE_ENTITY.get()).equals(new ResourceLocation(HbmPort.MOD_ID, "machine_arc_furnace"))) {
            helper.fail("The block entities are not registered under the machine ids"); return;
        }
        if (net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(OreProcRegistration.CRYSTALLIZER_MENU.get()) == null
                || net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(OreProcRegistration.ARC_FURNACE_MENU.get()) == null) {
            helper.fail("A machine menu is missing from the menu registry"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void crystallizerBuildsOriginalMultiblock(GameTestHelper helper) {
        if (!java.util.Arrays.equals(CrystallizerLayout.DIMENSIONS, new int[]{5, 0, 1, 1, 1, 1})
                || CrystallizerLayout.OFFSET != 1 || CrystallizerLayout.VOLUME != 54) {
            helper.fail("The crystallizer dimensions or placement offset differ from MachineCrystallizer"); return;
        }
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            List<BlockPos> ports = CrystallizerLayout.portPositions(BlockPos.ZERO, facing);
            if (ports.size() != 4) { helper.fail("The crystallizer does not have four distinct port cells for " + facing); return; }
            for (BlockPos port : ports) {
                if (Math.abs(port.getX()) != 1 || port.getY() != 0 || Math.abs(port.getZ()) != 1) {
                    helper.fail("A crystallizer port is not a core-level corner"); return;
                }
            }
        }

        Placed<CrystallizerEntity> placed = placeCrystallizer(helper, CRYSTALLIZER_ANCHOR);
        if (placed == null || placed.entity() == null) { helper.fail("The crystallizer item did not assemble a core"); return; }

        List<BlockPos> occupied = CrystallizerLayout.occupiedPositions(placed.core());
        if (occupied.size() != 54) { helper.fail("The crystallizer footprint is " + occupied.size() + " instead of 54"); return; }
        int parts = 0;
        for (BlockPos pos : occupied) {
            if (pos.equals(placed.core())) continue;
            BlockState state = helper.getLevel().getBlockState(pos);
            if (!state.is(OreProcRegistration.MACHINE_CRYSTALLIZER_PART.get())
                    || !CrystallizerPartBlock.core(pos, state).equals(placed.core())) {
                helper.fail("A crystallizer shell is missing or points to another core"); return;
            }
            parts++;
        }
        if (parts != 53) { helper.fail("The crystallizer assembled " + parts + " shells instead of 53"); return; }

        BlockPos shell = occupied.get(10);
        helper.getLevel().destroyBlock(shell, false);
        if (!helper.getLevel().getBlockState(placed.core()).isAir()) {
            helper.fail("Breaking a crystallizer shell did not destroy the core"); return;
        }
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(pos).isAir()) { helper.fail("Breaking a shell left a crystallizer block behind"); return; }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void arcFurnaceBuildsOriginalMultiblock(GameTestHelper helper) {
        if (!java.util.Arrays.equals(ArcFurnaceLayout.DIMENSIONS, new int[]{4, 0, 2, 2, 2, 2})
                || !java.util.Arrays.equals(ArcFurnaceLayout.EXTRA_DIMENSIONS, new int[]{4, 0, 3, -2, 1, 1})
                || ArcFurnaceLayout.OFFSET != 2 || ArcFurnaceLayout.VOLUME != 140) {
            helper.fail("The arc furnace dimensions, offset or volume differ from MachineArcFurnaceLarge"); return;
        }

        Placed<ArcFurnaceEntity> placed = placeArcFurnace(helper, ARC_ANCHOR);
        if (placed == null || placed.entity() == null) { helper.fail("The arc furnace item did not assemble a core"); return; }

        List<BlockPos> occupied = ArcFurnaceLayout.occupiedPositions(placed.core(), placed.facing());
        if (occupied.size() != 140) { helper.fail("The arc furnace footprint is " + occupied.size() + " instead of 140"); return; }
        BlockPos annex = placed.core().relative(placed.facing().getOpposite(), 3);
        if (!occupied.contains(annex)) { helper.fail("The arc furnace rear annex is missing"); return; }

        int parts = 0;
        for (BlockPos pos : occupied) {
            if (pos.equals(placed.core())) continue;
            BlockState state = helper.getLevel().getBlockState(pos);
            if (!state.is(OreProcRegistration.MACHINE_ARC_FURNACE_PART.get())
                    || !ArcFurnacePartBlock.core(pos, state).equals(placed.core())) {
                helper.fail("An arc furnace shell is missing or points to another core"); return;
            }
            parts++;
        }
        if (parts != 139) { helper.fail("The arc furnace assembled " + parts + " shells instead of 139"); return; }

        if (ArcFurnaceLayout.portPositions(placed.core(), placed.facing()).size() != 6) {
            helper.fail("The arc furnace does not have six port cells"); return;
        }

        helper.getLevel().destroyBlock(annex, false);
        if (!helper.getLevel().getBlockState(placed.core()).isAir()) {
            helper.fail("Breaking the rear annex did not destroy the arc furnace core"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void crystallizerRecipeCoverageIsExact(GameTestHelper helper) {
        List<CrystallizerRecipe> recipes = helper.getLevel().getRecipeManager()
                .getAllRecipesFor(OreProcRegistration.CRYSTALLIZER_TYPE.get());
        if (recipes.size() != 329) { helper.fail("Expected 329 ported crystallizer recipes (5 + 56 oreproc2 + 222 bedrock + 3 oreworld1 + 43 miscitems1), got " + recipes.size()); return; }

        CrystallizerRecipe mustardwillow = crystallizerRecipe(helper, "mustardwillow_to_cadmium");
        if (mustardwillow == null || !mustardwillow.input().test(new ItemStack(
                net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, "plant_item_mustardwillow"))))
                || !mustardwillow.output().is(com.hbm.port.material.missing.MissingItemsRegistration.item("powder_cadmium"))
                || mustardwillow.output().getCount() != 100 || mustardwillow.acid() != HbmFluids.RADIOSOLVENT
                || mustardwillow.acidAmount() != 250 || mustardwillow.duration() != 100
                || mustardwillow.itemAmount() != 10 || Float.compare(mustardwillow.productivity(), 0F) != 0) {
            helper.fail("mustardwillow_to_cadmium does not keep the original values"); return;
        }

        CrystallizerRecipe redstone = crystallizerRecipe(helper, "redstone_block_to_mercury");
        if (redstone == null || !redstone.input().test(new ItemStack(Items.REDSTONE_BLOCK))
                || !redstone.output().is(com.hbm.port.material.MiscMaterials.item("ingot_mercury"))
                || redstone.output().getCount() != 1 || redstone.duration() != 600
                || Float.compare(redstone.productivity(), 0.25F) != 0) {
            helper.fail("redstone_block_to_mercury does not keep the original values"); return;
        }

        CrystallizerRecipe cinnebar = crystallizerRecipe(helper, "cinnebar_to_mercury");
        if (cinnebar == null || !cinnebar.input().test(new ItemStack(com.hbm.port.material.MiscMaterials.item("cinnebar")))
                || !cinnebar.output().is(com.hbm.port.material.MiscMaterials.item("ingot_mercury"))
                || cinnebar.output().getCount() != 3 || cinnebar.duration() != 600
                || Float.compare(cinnebar.productivity(), 0.25F) != 0) {
            helper.fail("cinnebar_to_mercury does not keep the original values"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void crystallizerRecipeAndOperationAreExact(GameTestHelper helper) {
        CrystallizerRecipe recipe = crystallizerRecipe(helper);
        if (recipe == null) { helper.fail("hbm:crystallizer/rotten_flesh_to_leather is missing"); return; }
        if (recipe.acid() != HbmFluids.PEROXIDE || recipe.acidAmount() != 500 || recipe.duration() != 100
                || recipe.itemAmount() != 1 || Float.compare(recipe.productivity(), 0.25F) != 0
                || !recipe.output().is(Items.LEATHER) || recipe.output().getCount() != 1) {
            helper.fail("The ported crystallizer recipe does not keep the original values"); return;
        }

        CrystallizerEntity entity = placeCrystallizerEntity(helper);
        entity.setPower(500_000L);
        entity.tank.setFill(8_000);
        entity.setItem(CrystallizerEntity.SLOT_INPUT, new ItemStack(Items.ROTTEN_FLESH));

        for (int tick = 0; tick < 100; tick++) entity.tick();
        if (!entity.getItem(CrystallizerEntity.SLOT_OUTPUT).isEmpty() || entity.progress != 100) {
            helper.fail("The crystallizer finished before the 101st tick"); return;
        }
        entity.tick();
        if (!entity.getItem(CrystallizerEntity.SLOT_OUTPUT).is(Items.LEATHER) || entity.getItem(CrystallizerEntity.SLOT_OUTPUT).getCount() != 1
                || !entity.getItem(CrystallizerEntity.SLOT_INPUT).isEmpty() || entity.progress != 0) {
            helper.fail("The crystallizer did not produce one leather from the rotten flesh"); return;
        }
        if (entity.tank.getFill() != 7_500) { helper.fail("The crystallizer did not consume the original 500 mB of peroxide"); return; }
        if (entity.power != 399_000L) { helper.fail("The crystallizer did not spend 1,000 HE for 101 ticks (power=" + entity.power + ")"); return; }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void crystallizerStopsWithoutPowerAndWithFullOutput(GameTestHelper helper) {
        CrystallizerEntity entity = placeCrystallizerEntity(helper);
        entity.tank.setFill(8_000);
        entity.setItem(CrystallizerEntity.SLOT_INPUT, new ItemStack(Items.ROTTEN_FLESH));
        for (int tick = 0; tick < 200; tick++) entity.tick();
        if (entity.progress != 0 || !entity.getItem(CrystallizerEntity.SLOT_OUTPUT).isEmpty() || entity.getItem(CrystallizerEntity.SLOT_INPUT).isEmpty()) {
            helper.fail("The crystallizer ran without energy"); return;
        }

        entity.setPower(500_000L);
        entity.setItem(CrystallizerEntity.SLOT_OUTPUT, new ItemStack(Items.STONE, 64));
        for (int tick = 0; tick < 200; tick++) entity.tick();
        if (entity.progress != 0 || entity.getItem(CrystallizerEntity.SLOT_INPUT).isEmpty()) {
            helper.fail("The crystallizer ran with an occupied output slot"); return;
        }

        entity.setItem(CrystallizerEntity.SLOT_OUTPUT, new ItemStack(Items.LEATHER, 64));
        for (int tick = 0; tick < 200; tick++) entity.tick();
        if (entity.progress != 0 || entity.getItem(CrystallizerEntity.SLOT_INPUT).isEmpty()) {
            helper.fail("The crystallizer overfilled a full output stack"); return;
        }

        entity.setItem(CrystallizerEntity.SLOT_OUTPUT, new ItemStack(Items.LEATHER, 63));
        for (int tick = 0; tick < 101; tick++) entity.tick();
        if (entity.getItem(CrystallizerEntity.SLOT_OUTPUT).getCount() != 64 || !entity.getItem(CrystallizerEntity.SLOT_INPUT).isEmpty()) {
            helper.fail("The crystallizer did not fill the last free output slot"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void crystallizerNbtRoundTrips(GameTestHelper helper) {
        CrystallizerEntity entity = placeCrystallizerEntity(helper);
        entity.setPower(123_456L);
        entity.tank.setFill(4_321);
        entity.setItem(CrystallizerEntity.SLOT_INPUT, new ItemStack(Items.ROTTEN_FLESH, 5));
        entity.setItem(CrystallizerEntity.SLOT_OUTPUT, new ItemStack(Items.LEATHER, 2));
        entity.setItem(CrystallizerEntity.SLOT_UPGRADE_A, new ItemStack(upgradeItem(UpgradeType.SPEED, 2)));

        CompoundTag tag = entity.saveWithoutMetadata();
        CrystallizerEntity loaded = new CrystallizerEntity(helper.absolutePos(CRYSTALLIZER_ANCHOR), entity.getBlockState());
        loaded.load(tag);

        if (loaded.power != 123_456L || loaded.tank.getFill() != 4_321 || loaded.tank.getTankType() != HbmFluids.PEROXIDE
                || !loaded.getItem(CrystallizerEntity.SLOT_INPUT).is(Items.ROTTEN_FLESH)
                || loaded.getItem(CrystallizerEntity.SLOT_INPUT).getCount() != 5
                || !loaded.getItem(CrystallizerEntity.SLOT_OUTPUT).is(Items.LEATHER)
                || loaded.getItem(CrystallizerEntity.SLOT_OUTPUT).getCount() != 2
                || loaded.upgradeLevel(UpgradeType.SPEED) != 2) {
            helper.fail("The crystallizer NBT did not round-trip"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void crystallizerMenuAndSidedRules(GameTestHelper helper) {
        CrystallizerEntity entity = placeCrystallizerEntity(helper);
        CrystallizerMenu menu = new CrystallizerMenu(0, helper.makeMockPlayer().getInventory(), entity, entity.data());
        if (!menu.getSlot(CrystallizerEntity.SLOT_INPUT).mayPlace(new ItemStack(Items.ROTTEN_FLESH))) {
            helper.fail("The crystallizer input slot rejected a rotten flesh with a peroxide tank"); return;
        }
        if (menu.getSlot(CrystallizerEntity.SLOT_INPUT).mayPlace(new ItemStack(Items.DIRT))) {
            helper.fail("The crystallizer input slot accepted dirt (recipe="
                    + CrystallizerRecipes.getOutput(helper.getLevel(), new ItemStack(Items.DIRT), HbmFluids.PEROXIDE)
                    + ", container=" + menu.getSlot(CrystallizerEntity.SLOT_INPUT).container + ")"); return;
        }
        if (menu.getSlot(CrystallizerEntity.SLOT_OUTPUT).mayPlace(new ItemStack(Items.LEATHER))) {
            helper.fail("The crystallizer output slot accepted an item"); return;
        }
        if (menu.getSlot(CrystallizerEntity.SLOT_BATTERY).mayPlace(new ItemStack(Items.REDSTONE))) {
            helper.fail("The crystallizer battery slot accepted an item without IBatteryItem"); return;
        }
        if (!menu.getSlot(CrystallizerEntity.SLOT_BATTERY).mayPlace(new ItemStack(BatteryRegistration.BATTERY_POTATO.get()))) {
            helper.fail("The crystallizer battery slot rejected a battery item"); return;
        }
        if (!menu.getSlot(CrystallizerEntity.SLOT_FLUID_ID).mayPlace(ItemFluidIdentifier.create(HbmFluids.PEROXIDE, HbmFluids.WATER))) {
            helper.fail("The crystallizer identifier slot rejected an identifier"); return;
        }
        ItemStack upgrade = new ItemStack(upgradeItem(UpgradeType.SPEED, 1));
        if (!menu.getSlot(CrystallizerEntity.SLOT_UPGRADE_A).mayPlace(upgrade)) {
            helper.fail("The crystallizer upgrade slot rejected " + upgrade); return;
        }

        if (!java.util.Arrays.equals(entity.getSlotsForFace(Direction.NORTH), new int[]{0, 2})
                || entity.canPlaceItemThroughFace(1, new ItemStack(Items.REDSTONE), Direction.NORTH)
                || !entity.canTakeItemThroughFace(2, new ItemStack(Items.LEATHER), Direction.NORTH)
                || entity.canTakeItemThroughFace(0, new ItemStack(Items.ROTTEN_FLESH), Direction.NORTH)) {
            helper.fail("The crystallizer sided inventory rules differ from the original"); return;
        }

        entity.setItem(CrystallizerEntity.SLOT_FLUID_ID, ItemFluidIdentifier.create(HbmFluids.WATER, HbmFluids.PEROXIDE));
        entity.tick();
        if (entity.tank.getTankType() != HbmFluids.WATER) { helper.fail("The fluid identifier did not retype the crystallizer tank"); return; }
        if (entity.canPlaceItem(CrystallizerEntity.SLOT_INPUT, new ItemStack(Items.ROTTEN_FLESH))) {
            helper.fail("The crystallizer accepted a peroxide recipe with a water tank"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void arcFurnaceRecipeAndOperationAreExact(GameTestHelper helper) {
        ArcFurnaceRecipe recipe = arcRecipe(helper, "netherrack");
        if (recipe == null) { helper.fail("hbm:arc_furnace/netherrack is missing"); return; }
        if (!recipe.hasSolid() || recipe.hasLiquid() || !recipe.solidOutput().is(Items.NETHER_BRICK) || recipe.solidOutput().getCount() != 1) {
            helper.fail("The ported arc furnace recipe does not keep the original values"); return;
        }

        ArcFurnaceEntity entity = placeArcFurnaceEntity(helper);
        equipGraphiteElectrodes(entity);
        entity.setPower(1_000_000L);
        entity.setItem(ArcFurnaceEntity.SLOT_INPUT_START, new ItemStack(Items.NETHERRACK));

        int ticks = 0;
        while (!entity.getItem(ArcFurnaceEntity.SLOT_INPUT_START).is(Items.NETHER_BRICK) && ticks < 600) {
            entity.tick();
            ticks++;
        }
        if (!entity.getItem(ArcFurnaceEntity.SLOT_INPUT_START).is(Items.NETHER_BRICK)) {
            helper.fail("The arc furnace did not produce a nether brick"); return;
        }
        if (ticks != 400 && ticks != 401) { helper.fail("The arc furnace took " + ticks + " ticks instead of 400/401"); return; }
        if (entity.power != 1_000_000L - ticks * 1_000L) {
            helper.fail("The arc furnace did not spend 1,000 HE per tick (power=" + entity.power + ", ticks=" + ticks + ")"); return;
        }
        if (ArcElectrodeItem.getDurability(entity.getItem(0)) != 1) {
            helper.fail("The arc furnace did not wear the electrodes by one point"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void arcFurnaceStopsWithoutPowerOrWithBath(GameTestHelper helper) {
        ArcFurnaceEntity entity = placeArcFurnaceEntity(helper);
        equipGraphiteElectrodes(entity);
        entity.setItem(ArcFurnaceEntity.SLOT_INPUT_START, new ItemStack(Items.NETHERRACK));
        for (int tick = 0; tick < 300; tick++) entity.tick();
        if (entity.progress != 0F || !entity.getItem(ArcFurnaceEntity.SLOT_INPUT_START).is(Items.NETHERRACK)) {
            helper.fail("The arc furnace processed without energy"); return;
        }

        entity.setPower(1_000_000L);
        entity.addToStack(new MoltenStack(MoltenMaterials.IRON, 72));
        for (int tick = 0; tick < 300; tick++) entity.tick();
        if (entity.progress != 0F || !entity.getItem(ArcFurnaceEntity.SLOT_INPUT_START).is(Items.NETHERRACK)) {
            helper.fail("The arc furnace processed while its molten bath was not empty"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void arcFurnaceLiquidModeAndCapacity(GameTestHelper helper) {
        ArcFurnaceEntity entity = placeArcFurnaceEntity(helper);
        equipGraphiteElectrodes(entity);
        ArcFurnaceMenu menu = new ArcFurnaceMenu(0, helper.makeMockPlayer().getInventory(), entity, entity.data());
        if (!menu.clickMenuButton(null, 0) || !entity.liquidMode) { helper.fail("The liquid-mode menu button did not toggle the furnace"); return; }

        ArcFurnaceRecipe autogen = ArcFurnaceRecipes.findLiquid(helper.getLevel(), new ItemStack(Items.IRON_INGOT));
        if (autogen == null || !autogen.hasLiquid() || autogen.fluidOutput().size() != 1
                || autogen.fluidOutput().get(0).material != MoltenMaterials.IRON
                || autogen.fluidOutput().get(0).amount != MoltenShapes.INGOT.q(1)) {
            helper.fail("The liquid autogen did not map an iron ingot to 72 quanta of iron"); return;
        }

        entity.setPower(1_000_000L);
        entity.setItem(ArcFurnaceEntity.SLOT_INPUT_START, new ItemStack(Items.IRON_INGOT));
        int ticks = 0;
        while (entity.liquids.isEmpty() && ticks < 600) {
            entity.tick();
            ticks++;
        }
        if (entity.liquids.size() != 1 || entity.liquids.get(0).material != MoltenMaterials.IRON || entity.liquids.get(0).amount != 72) {
            helper.fail("The liquid-mode arc furnace did not produce 72 quanta of molten iron"); return;
        }
        if (!entity.getItem(ArcFurnaceEntity.SLOT_INPUT_START).isEmpty()) { helper.fail("The arc furnace did not consume the liquid input"); return; }
        if (entity.power != 1_000_000L - ticks * 1_000L) { helper.fail("Liquid mode spent the wrong amount of energy"); return; }

        entity.liquids.clear();
        entity.addToStack(new MoltenStack(MoltenMaterials.IRON, ArcFurnaceEntity.MAX_LIQUID));
        entity.setItem(ArcFurnaceEntity.SLOT_INPUT_START, new ItemStack(Items.IRON_INGOT));
        for (int tick = 0; tick < 100; tick++) entity.tick();
        if (entity.liquids.size() != 1 || entity.liquids.get(0).amount != ArcFurnaceEntity.MAX_LIQUID
                || entity.getItem(ArcFurnaceEntity.SLOT_INPUT_START).isEmpty()) {
            helper.fail("A full molten bath did not stop the arc furnace"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void arcFurnacePoursIntoFoundryAndShovelDrains(GameTestHelper helper) {
        ArcFurnaceEntity entity = placeArcFurnaceEntity(helper);
        equipGraphiteElectrodes(entity);
        entity.toggleLiquidMode();
        BlockPos basinPos = entity.getBlockPos().offset(entity.getBlockState().getValue(ArcFurnaceBlock.FACING).getStepX() * 3, 0,
                entity.getBlockState().getValue(ArcFurnaceBlock.FACING).getStepZ() * 3);
        helper.getLevel().setBlockAndUpdate(basinPos, FoundryRegistration.FOUNDRY_BASIN.defaultBlockState());
        if (!(helper.getLevel().getBlockEntity(basinPos) instanceof FoundryBasinEntity basin)) {
            helper.fail("The test basin did not create its block entity"); return;
        }
        basin.setItem(0, ItemMold.stackFor(ItemMold.moldById(10)));

        entity.setPower(1_000_000L);
        entity.setItem(ArcFurnaceEntity.SLOT_INPUT_START, new ItemStack(Items.IRON_INGOT, 2));
        for (int tick = 0; tick < 700 && basin.amount < 144; tick++) entity.tick();
        if (basin.amount != 144 || basin.type != MoltenMaterials.IRON) {
            helper.fail("The arc furnace did not pour its 144 quanta into the basin (amount=" + basin.amount + ")"); return;
        }

        entity.addToStack(new MoltenStack(MoltenMaterials.COPPER, 72));
        Player player = helper.makeMockPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SHOVEL));
        BlockState state = helper.getLevel().getBlockState(entity.getBlockPos());
        state.use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(entity.getBlockPos()), Direction.UP, entity.getBlockPos(), false));
        if (!entity.liquids.isEmpty()) { helper.fail("The shovel did not drain the arc furnace bath"); return; }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void arcFurnaceElectrodeWearIsExact(GameTestHelper helper) {
        ArcFurnaceEntity entity = placeArcFurnaceEntity(helper);
        equipGraphiteElectrodes(entity);
        for (int i = 0; i < 10; i++) entity.process();
        for (int i = 0; i < 3; i++) {
            ItemStack electrode = entity.getItem(i);
            if (!ArcFurnaceEntity.isBurntElectrode(electrode) || electrode.getDamageValue() != ArcElectrodeItem.GRAPHITE) {
                helper.fail("A graphite electrode did not burn out after 10 operations"); return;
            }
        }

        ItemStack lanthanium = new ItemStack(OreProcRegistration.ARC_ELECTRODE.get());
        lanthanium.setDamageValue(ArcElectrodeItem.LANTHANIUM);
        for (int i = 0; i < 3; i++) entity.setItem(i, lanthanium.copy());
        for (int i = 0; i < 10; i++) entity.process();
        if (!ArcFurnaceEntity.isElectrode(entity.getItem(0)) || ArcElectrodeItem.getDurability(entity.getItem(0)) != 10
                || ArcElectrodeItem.getMaxDurability(entity.getItem(0)) != 100) {
            helper.fail("The lanthanium electrode did not keep its original 100 points"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void arcFurnaceNbtRoundTrips(GameTestHelper helper) {
        ArcFurnaceEntity entity = placeArcFurnaceEntity(helper);
        entity.setPower(777_777L);
        entity.liquidMode = true;
        entity.progress = 0.5F;
        entity.lid = 0.25F;
        entity.delay = 42;
        entity.addToStack(new MoltenStack(MoltenMaterials.IRON, 100));
        entity.addToStack(new MoltenStack(MoltenMaterials.COPPER, 50));
        entity.setItem(ArcFurnaceEntity.SLOT_ELECTRODE_0, new ItemStack(OreProcRegistration.ARC_ELECTRODE.get()));

        CompoundTag tag = entity.saveWithoutMetadata();
        ArcFurnaceEntity loaded = new ArcFurnaceEntity(entity.getBlockPos(), entity.getBlockState());
        loaded.load(tag);

        if (loaded.power != 777_777L || !loaded.liquidMode || Math.abs(loaded.progress - 0.5F) > 1.0E-6F
                || Math.abs(loaded.lid - 0.25F) > 1.0E-6F || loaded.delay != 42 || loaded.liquids.size() != 2
                || loaded.liquids.get(0).material != MoltenMaterials.IRON || loaded.liquids.get(0).amount != 100
                || loaded.liquids.get(1).material != MoltenMaterials.COPPER || loaded.liquids.get(1).amount != 50
                || !ArcFurnaceEntity.isElectrode(loaded.getItem(ArcFurnaceEntity.SLOT_ELECTRODE_0))) {
            helper.fail("The arc furnace NBT did not round-trip"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void arcFurnaceUpgradeAndInputRulesAreExact(GameTestHelper helper) {
        ArcFurnaceEntity entity = placeArcFurnaceEntity(helper);
        ArcFurnaceMenu menu = new ArcFurnaceMenu(0, helper.makeMockPlayer().getInventory(), entity, entity.data());
        if (!menu.getSlot(0).mayPlace(new ItemStack(OreProcRegistration.ARC_ELECTRODE.get()))
                || menu.getSlot(0).mayPlace(new ItemStack(Items.IRON_INGOT))
                || menu.getSlot(ArcFurnaceEntity.SLOT_INPUT_START).mayPlace(new ItemStack(Items.IRON_INGOT))
                || !menu.getSlot(ArcFurnaceEntity.SLOT_INPUT_START).mayPlace(new ItemStack(Items.NETHERRACK))
                || !menu.getSlot(ArcFurnaceEntity.SLOT_QUEUE_START).mayPlace(new ItemStack(Items.NETHERRACK))) {
            helper.fail("The arc furnace menu slot rules differ from ContainerMachineArcFurnaceLarge"); return;
        }

        entity.setItem(ArcFurnaceEntity.SLOT_UPGRADE, new ItemStack(upgradeItem(UpgradeType.SPEED, 3)));
        entity.tick();
        if (entity.upgradeLevel(UpgradeType.SPEED) != 3 || entity.getMaxInputSize() != 16) {
            helper.fail("The speed upgrade did not raise the arc furnace input size to 16"); return;
        }
        if (CrystallizerEntity.getCycleCount(3) != 7 || CrystallizerEntity.getCycleCount(2) != 5 || CrystallizerEntity.getCycleCount(0) != 1) {
            helper.fail("The overdrive cycle count formula differs from the original"); return;
        }

        CrystallizerEntity crystallizer = placeCrystallizerEntity(helper);
        if (crystallizer.getPowerRequired(1, 0) != 2_000 || crystallizer.getPowerRequired(0, 1) != 3_000
                || crystallizer.getPowerRequired(3, 3) != 10_000) {
            helper.fail("The crystallizer power formula differs from the original"); return;
        }
        helper.succeed();
    }

    /// HELPERS ///

    private record Placed<T extends BlockEntity>(@Nullable T entity, BlockPos core, Direction facing) { }

    @Nullable
    private static Placed<CrystallizerEntity> placeCrystallizer(GameTestHelper helper, BlockPos anchorRelative) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer();
        BlockPos anchor = helper.absolutePos(anchorRelative);
        ItemStack stack = new ItemStack(OreProcRegistration.MACHINE_CRYSTALLIZER_ITEM.get());
        BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(anchor), Direction.UP, anchor, false));
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = CrystallizerLayout.coreFromAnchor(anchor, facing);
        if (!((BlockItem) stack.getItem()).place(context).consumesAction()) return null;
        BlockEntity entity = level.getBlockEntity(core);
        return new Placed<>(entity instanceof CrystallizerEntity crystallizer ? crystallizer : null, core, facing);
    }

    private static CrystallizerEntity placeCrystallizerEntity(GameTestHelper helper) {
        Placed<CrystallizerEntity> placed = placeCrystallizer(helper, CRYSTALLIZER_ANCHOR);
        if (placed == null || placed.entity() == null) throw new IllegalStateException("Crystallizer placement failed");
        return placed.entity();
    }

    @Nullable
    private static Placed<ArcFurnaceEntity> placeArcFurnace(GameTestHelper helper, BlockPos anchorRelative) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer();
        BlockPos anchor = helper.absolutePos(anchorRelative);
        ItemStack stack = new ItemStack(OreProcRegistration.MACHINE_ARC_FURNACE_ITEM.get());
        BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(anchor), Direction.UP, anchor, false));
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = ArcFurnaceLayout.coreFromAnchor(anchor, facing);
        if (!((BlockItem) stack.getItem()).place(context).consumesAction()) return null;
        BlockEntity entity = level.getBlockEntity(core);
        return new Placed<>(entity instanceof ArcFurnaceEntity furnace ? furnace : null, core, facing);
    }

    private static ArcFurnaceEntity placeArcFurnaceEntity(GameTestHelper helper) {
        Placed<ArcFurnaceEntity> placed = placeArcFurnace(helper, ARC_ANCHOR);
        if (placed == null || placed.entity() == null) throw new IllegalStateException("Arc furnace placement failed");
        return placed.entity();
    }

    private static void equipGraphiteElectrodes(ArcFurnaceEntity entity) {
        for (int i = 0; i < 3; i++) {
            ItemStack electrode = new ItemStack(OreProcRegistration.ARC_ELECTRODE.get());
            electrode.setDamageValue(ArcElectrodeItem.GRAPHITE);
            entity.setItem(i, electrode);
        }
    }

    private static net.minecraft.world.item.Item upgradeItem(UpgradeType type, int tier) {
        String id = "upgrade_" + type.name().toLowerCase(java.util.Locale.US) + "_" + tier;
        for (var entry : net.minecraft.core.registries.BuiltInRegistries.ITEM.entrySet()) {
            if (!entry.getKey().location().getNamespace().equals(HbmPort.MOD_ID) || !entry.getKey().location().getPath().equals(id)) continue;
            return entry.getValue();
        }
        throw new IllegalStateException("Missing upgrade item " + id);
    }

    @Nullable
    private static CrystallizerRecipe crystallizerRecipe(GameTestHelper helper) {
        return crystallizerRecipe(helper, "rotten_flesh_to_leather");
    }

    @Nullable
    private static CrystallizerRecipe crystallizerRecipe(GameTestHelper helper, String path) {
        return helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, "crystallizer/" + path))
                .filter(CrystallizerRecipe.class::isInstance).map(CrystallizerRecipe.class::cast).orElse(null);
    }

    @Nullable
    private static ArcFurnaceRecipe arcRecipe(GameTestHelper helper, String path) {
        return helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, "arc_furnace/" + path))
                .filter(ArcFurnaceRecipe.class::isInstance).map(ArcFurnaceRecipe.class::cast).orElse(null);
    }

}
