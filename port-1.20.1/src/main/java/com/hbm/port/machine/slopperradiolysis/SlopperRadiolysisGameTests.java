package com.hbm.port.machine.slopperradiolysis;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.battery.BatteryRegistration;
import com.hbm.port.machine.slopperradiolysis.RtgPellets.Pellet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests for the ore slopper + radiolysis slice: the original block values and ids, the
 * 7 x 3 x 4 and 3 x 3 x 3 multiblocks with their eight and four port proxies, the exact bedrock ore
 * conversion (1,000 mB water, 200 HE, 600 ticks, per-type amounts and the 1 + 0.1 efficiency
 * multiplier), the thirteen radiolysis recipes with the original 100 mB / 80 + 20 split, the heat
 * and power rules, the sterilization pass, the original NBT keys and both menus.
 *
 * <p>Ticks are driven directly on the block entities so the progress arithmetic is deterministic;
 * the template is the 17 x 16 x 17 all-air {@code oil_layout} with the core at relative (8, 6, 8).</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class SlopperRadiolysisGameTests {
    private static final Direction FACING = Direction.NORTH;
    private static final BlockPos CORE = new BlockPos(8, 6, 8);

    @GameTest(template = "oil_layout")
    public static void blocksKeepOriginalValuesAndIds(GameTestHelper helper) {
        BlockState slopper = SlopperRadiolysisRegistration.ORE_SLOPPER.get().defaultBlockState();
        BlockState slopperPart = SlopperRadiolysisRegistration.ORE_SLOPPER_PART.get().defaultBlockState();
        BlockState radiolysis = SlopperRadiolysisRegistration.RADIOLYSIS.get().defaultBlockState();
        BlockState radiolysisPart = SlopperRadiolysisRegistration.RADIOLYSIS_PART.get().defaultBlockState();

        if (slopper.getBlock().defaultDestroyTime() != 5.0F || slopper.getBlock().getExplosionResistance() != 10.0F) {
            helper.fail("machine_ore_slopper does not keep the original 5 / 10 strength"); return;
        }
        if (radiolysis.getBlock().defaultDestroyTime() != 10.0F || radiolysis.getBlock().getExplosionResistance() != 10.0F) {
            helper.fail("machine_radiolysis does not keep the original 10 / 10 strength"); return;
        }
        for (BlockState state : List.of(slopper, slopperPart, radiolysis, radiolysisPart)) {
            if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail(state.getBlock() + " is not in the pickaxe tag"); return;
            }
        }
        if (!slopper.getBlock().getDescriptionId().equals("block.hbm.machine_ore_slopper")
                || !radiolysis.getBlock().getDescriptionId().equals("block.hbm.machine_radiolysis")) {
            helper.fail("The machine blocks do not use their original translation keys"); return;
        }
        if (!slopper.getBlock().getLootTable().equals(SlopperRadiolysisRegistration.ORE_SLOPPER.get().getLootTable())
                || !radiolysis.getBlock().getLootTable().equals(SlopperRadiolysisRegistration.RADIOLYSIS.get().getLootTable())) {
            helper.fail("A machine core does not use its own loot table"); return;
        }
        if (!slopperPart.getBlock().getLootTable().equals(BuiltInLootTables.EMPTY)
                || !radiolysisPart.getBlock().getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("An invisible part carries a loot table"); return;
        }

        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("machine_ore_slopper", "hbm:machine_ore_slopper");
        expected.put("machine_radiolysis", "hbm:machine_radiolysis");
        expected.put("bedrock_ore", "hbm:bedrock_ore");
        expected.put("bedrock_ore_base", "hbm:bedrock_ore_base");
        expected.put("pellet_rtg_depleted", "hbm:pellet_rtg_depleted");
        expected.put("pellet_rtg", "hbm:pellet_rtg");
        expected.put("pellet_rtg_lead", "hbm:pellet_rtg_lead");
        if (!ForgeRegistries.ITEMS.getKey(SlopperRadiolysisRegistration.ORE_SLOPPER_ITEM.get()).toString().equals("hbm:machine_ore_slopper")
                || !ForgeRegistries.ITEMS.getKey(SlopperRadiolysisRegistration.RADIOLYSIS_ITEM.get()).toString().equals("hbm:machine_radiolysis")
                || !ForgeRegistries.ITEMS.getKey(SlopperRadiolysisRegistration.BEDROCK_ORE.get()).toString().equals("hbm:bedrock_ore")
                || !ForgeRegistries.ITEMS.getKey(SlopperRadiolysisRegistration.BEDROCK_ORE_BASE.get()).toString().equals("hbm:bedrock_ore_base")
                || !ForgeRegistries.ITEMS.getKey(SlopperRadiolysisRegistration.PELLET_RTG_DEPLETED.get()).toString().equals("hbm:pellet_rtg_depleted")
                || !ForgeRegistries.ITEMS.getKey(SlopperRadiolysisRegistration.pellet(Pellet.PLUTONIUM)).toString().equals("hbm:pellet_rtg")
                || !ForgeRegistries.ITEMS.getKey(SlopperRadiolysisRegistration.pellet(Pellet.LEAD)).toString().equals("hbm:pellet_rtg_lead")) {
            helper.fail("An item id differs from the original ModItems entry"); return;
        }
        if (SlopperRadiolysisRegistration.ORE_SLOPPER_MENU.get() == null
                || SlopperRadiolysisRegistration.RADIOLYSIS_MENU.get() == null) {
            helper.fail("A menu type is missing"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void buildsAndDismantlesSlopperMultiblock(GameTestHelper helper) {
        if (!java.util.Arrays.equals(OreSlopperLayout.DIMENSIONS, new int[]{3, 0, 3, 3, 1, 1})
                || OreSlopperLayout.OFFSET != 3) {
            helper.fail("The slopper dimensions or offset differ from MachineOreSlopper"); return;
        }
        List<BlockPos> occupied = OreSlopperLayout.occupiedPositions(CORE, FACING);
        if (occupied.size() != 84) { helper.fail("The slopper footprint is " + occupied.size() + " instead of 84"); return; }
        List<OreSlopperLayout.Port> ports = OreSlopperLayout.ports(CORE, FACING);
        if (ports.size() != 8) { helper.fail("The slopper has " + ports.size() + " ports instead of 8"); return; }
        if (!ports.get(0).pos().equals(CORE.relative(FACING, 3)) || ports.get(0).side() != FACING) {
            helper.fail("Port 0 is not the front end cell"); return;
        }
        if (!ports.get(1).pos().equals(CORE.relative(FACING, -3)) || ports.get(1).side() != FACING.getOpposite()) {
            helper.fail("Port 1 is not the back end cell"); return;
        }

        OreSlopperEntity slopper = buildSlopper(helper, CORE, FACING);
        if (slopper == null) { helper.fail("The slopper core was not created"); return; }
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(SlopperRadiolysisRegistration.ORE_SLOPPER.get())) { helper.fail("Core missing at " + pos); return; }
                continue;
            }
            if (!state.is(SlopperRadiolysisRegistration.ORE_SLOPPER_PART.get())) { helper.fail("Part missing at " + pos); return; }
            if (!OreSlopperPartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean port = state.getValue(OreSlopperPartBlock.PORT);
            if (port != OreSlopperLayout.portPositions(CORE, FACING).contains(pos)) { helper.fail("Wrong port flag at " + pos); return; }
            if (port && !(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof OreSlopperPartEntity)) {
                helper.fail("Port part at " + pos + " has no proxy entity"); return;
            }
            if (!port && helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port part at " + pos + " carries a block entity"); return;
            }
        }

        if (slopper.getPorts().size() != 8) { helper.fail("getPorts returned " + slopper.getPorts().size()); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(CORE.relative(FACING, 2).relative(FACING.getClockWise(), 1)), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }

        slopper = buildSlopper(helper, CORE, FACING);
        if (slopper == null) { helper.fail("The slopper core was not rebuilt"); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void buildsAndDismantlesRadiolysisMultiblock(GameTestHelper helper) {
        if (!java.util.Arrays.equals(RadiolysisLayout.DIMENSIONS, new int[]{2, 0, 1, 1, 1, 1})
                || RadiolysisLayout.OFFSET != 0) {
            helper.fail("The radiolysis dimensions or offset differ from MachineRadiolysis"); return;
        }
        List<BlockPos> occupied = RadiolysisLayout.occupiedPositions(CORE);
        if (occupied.size() != 27) { helper.fail("The radiolysis footprint is " + occupied.size() + " instead of 27"); return; }
        List<RadiolysisLayout.Port> ports = RadiolysisLayout.ports(CORE);
        if (ports.size() != 4) { helper.fail("The radiolysis has " + ports.size() + " ports instead of 4"); return; }
        if (!ports.get(0).pos().equals(CORE.relative(Direction.NORTH)) || ports.get(0).side() != Direction.NORTH) {
            helper.fail("The flare port order differs from TilePortShapes.flare"); return;
        }

        RadiolysisEntity radiolysis = buildRadiolysis(helper, CORE, FACING);
        if (radiolysis == null) { helper.fail("The radiolysis core was not created"); return; }
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(SlopperRadiolysisRegistration.RADIOLYSIS.get())) { helper.fail("Core missing at " + pos); return; }
                continue;
            }
            if (!state.is(SlopperRadiolysisRegistration.RADIOLYSIS_PART.get())) { helper.fail("Part missing at " + pos); return; }
            if (!RadiolysisPartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean port = state.getValue(RadiolysisPartBlock.PORT);
            if (port != RadiolysisLayout.portPositions(CORE).contains(pos)) { helper.fail("Wrong port flag at " + pos); return; }
            if (port && !(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof RadiolysisPartEntity)) {
                helper.fail("Port part at " + pos + " has no proxy entity"); return;
            }
        }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.relative(Direction.EAST)), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void slopperRecipeKeepsOriginalValues(GameTestHelper helper) {
        OreSlopperEntity slopper = buildSlopper(helper, CORE, FACING);
        if (slopper == null) { helper.fail("The slopper core was not created"); return; }
        if (OreSlopperEntity.MAX_POWER != 100_000L || OreSlopperEntity.WATER_USED != 1_000
                || OreSlopperEntity.CONSUMPTION_BASE != 200L || OreSlopperEntity.PROCESS_TIME != 600
                || OreSlopperEntity.TANK_CAPACITY != 16_000 || slopper.getContainerSize() != 11) {
            helper.fail("A slopper constant differs from TileEntityMachineOreSlopper"); return;
        }
        if (slopper.tanks[0].getTankType() != HbmFluids.WATER || slopper.tanks[1].getTankType() != HbmFluids.SLOP) {
            helper.fail("The slopper tanks are not water / slop"); return;
        }
        if (slopper.getFluidOutput(HbmFluids.WATER) != HbmFluids.SLOP
                || slopper.getFluidOutput(HbmFluids.OIL) != null) {
            helper.fail("getFluidOutput no longer only converts water"); return;
        }

        slopper.setItem(OreSlopperEntity.SLOT_INPUT, bedrock(3.0D, 1.0D));
        slopper.tanks[0].setFill(16_000);
        slopper.tanks[1].setFill(0);
        slopper.power = 400L;
        slopper.tick();

        if (slopper.power != 200L) { helper.fail("One tick did not consume exactly 200 HE: " + slopper.power); return; }
        if (Math.abs(slopper.progress - 1F / 600F) > 1.0E-6F) { helper.fail("Progress after one tick is " + slopper.progress); return; }
        if (!slopper.processing) { helper.fail("The slopper is not processing with water, power and input"); return; }
        if (slopper.tanks[0].getFill() != 16_000 || slopper.tanks[1].getFill() != 0) {
            helper.fail("A partial tick consumed water"); return;
        }

        slopper.progress = 0.999F;
        slopper.power = 400L;
        slopper.tick();

        if (slopper.power != 200L) { helper.fail("The completion tick did not consume one operation: " + slopper.power); return; }
        if (slopper.getItem(2).getCount() != 0) { helper.fail("The input stack was not consumed"); return; }
        if (slopper.tanks[0].getFill() != 15_000 || slopper.tanks[1].getFill() != 1_000) {
            helper.fail("The water to slop conversion is not 1000 to 1000"); return;
        }

        ItemStack light = slopper.getItem(OreSlopperEntity.SLOT_OUTPUT_FIRST);
        ItemStack heavy = slopper.getItem(OreSlopperEntity.SLOT_OUTPUT_FIRST + 1);
        if (light.getCount() != 3 || BedrockOreItem.type(light) != BedrockOreType.LIGHT_METAL) {
            helper.fail("The three light metal units were not produced: " + light); return;
        }
        if (heavy.getCount() != 1 || BedrockOreItem.type(heavy) != BedrockOreType.HEAVY_METAL) {
            helper.fail("The heavy metal unit was not produced: " + heavy); return;
        }
        for (int slot = 3; slot <= 8; slot++) {
            if (slot > 4 && !slopper.getItem(slot).isEmpty()) { helper.fail("Invented output in slot " + slot); return; }
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void slopperEffectUpgradeMultipliesOreAmounts(GameTestHelper helper) {
        OreSlopperEntity slopper = buildSlopper(helper, CORE, FACING);
        if (slopper == null) { helper.fail("The slopper core was not created"); return; }
        slopper.setItem(OreSlopperEntity.SLOT_UPGRADE_A,
                new ItemStack(AssemblyRegistration.UPGRADE_EFFECT_1.get(), 1));
        slopper.setItem(OreSlopperEntity.SLOT_INPUT, bedrock(1.0D, 0.0D));
        slopper.tanks[0].setFill(16_000);
        slopper.power = OreSlopperEntity.MAX_POWER;
        slopper.progress = 0.999F;
        slopper.tick();

        if (slopper.consumption != 400L) { helper.fail("Effect 1 should consume 400 HE/t, got " + slopper.consumption); return; }
        ItemStack output = slopper.getItem(OreSlopperEntity.SLOT_OUTPUT_FIRST);
        if (output.getCount() != 1) { helper.fail("1.0 light metal at +10% should fill one ore, got " + output); return; }

        slopper.power = OreSlopperEntity.MAX_POWER;
        slopper.progress = 0.999F;
        slopper.setItem(OreSlopperEntity.SLOT_INPUT, bedrock(1.0D, 0.0D));
        slopper.tick();
        if (slopper.getItem(OreSlopperEntity.SLOT_OUTPUT_FIRST).getCount() != 2) {
            helper.fail("The second 1.1 units did not complete the second ore"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void slopperStopsWithoutWaterPowerOrInput(GameTestHelper helper) {
        OreSlopperEntity slopper = buildSlopper(helper, CORE, FACING);
        if (slopper == null) { helper.fail("The slopper core was not created"); return; }
        slopper.setItem(OreSlopperEntity.SLOT_INPUT, bedrock(5.0D, 0.0D));
        slopper.power = OreSlopperEntity.MAX_POWER;
        slopper.tanks[0].setFill(0);
        slopper.progress = 0.5F;
        slopper.tick();
        if (slopper.progress != 0F || slopper.processing) { helper.fail("The slopper ran without water"); return; }

        slopper.tanks[0].setFill(16_000);
        slopper.power = 199L;
        slopper.tick();
        if (slopper.progress != 0F || slopper.processing) { helper.fail("The slopper ran with 199 HE"); return; }

        slopper.power = OreSlopperEntity.MAX_POWER;
        slopper.tanks[1].setFill(16_000);
        slopper.tick();
        if (slopper.progress != 0F || slopper.processing) { helper.fail("The slopper ran with a full slop tank"); return; }

        slopper.tanks[1].setFill(0);
        slopper.setItem(OreSlopperEntity.SLOT_INPUT, new ItemStack(Items.DIRT));
        slopper.tick();
        if (slopper.progress != 0F || slopper.processing) { helper.fail("The slopper ran without bedrock ore"); return; }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void radiolysisRecipesKeepOriginalValues(GameTestHelper helper) {
        if (RadiolysisRecipes.all().size() != 13) {
            helper.fail("The port has " + RadiolysisRecipes.all().size() + " radiolysis recipes instead of 13"); return;
        }
        RadiolysisRecipes.Pair water = RadiolysisRecipes.get(HbmFluids.WATER);
        if (water == null || water.left().fluid() != HbmFluids.PEROXIDE || water.left().amount() != 80
                || water.right().fluid() != HbmFluids.HYDROGEN || water.right().amount() != 20) {
            helper.fail("Water is not 80 mB peroxide + 20 mB hydrogen"); return;
        }
        if (RadiolysisRecipes.INPUT_AMOUNT != 100) { helper.fail("The radiolysis input is not 100 mB"); return; }
        RadiolysisRecipes.Pair oil = RadiolysisRecipes.get(HbmFluids.OIL);
        if (oil == null || oil.left().fluid() != HbmFluids.CRACKOIL || oil.left().amount() != 80
                || oil.right().fluid() != HbmFluids.PETROLEUM || oil.right().amount() != 20) {
            helper.fail("OIL is not 80 mB crackoil + 20 mB petroleum"); return;
        }
        RadiolysisRecipes.Pair bitumen = RadiolysisRecipes.get(HbmFluids.BITUMEN);
        if (bitumen == null || bitumen.left().fluid() != HbmFluids.OIL || bitumen.left().amount() != 80
                || bitumen.right().fluid() != HbmFluids.AROMATICS || bitumen.right().amount() != 20) {
            helper.fail("BITUMEN is not 80 mB oil + 20 mB aromatics"); return;
        }
        RadiolysisRecipes.Pair kerosene = RadiolysisRecipes.get(HbmFluids.KEROSENE);
        if (kerosene == null || kerosene.left().fluid() != HbmFluids.PETROLEUM || kerosene.left().amount() != 60
                || kerosene.right().fluid() != HbmFluids.NONE || kerosene.right().amount() != 0) {
            helper.fail("KEROSENE is not 60 mB petroleum + NONE 0"); return;
        }
        RadiolysisRecipes.Pair diesel = RadiolysisRecipes.get(HbmFluids.DIESEL);
        if (diesel == null || diesel.left().fluid() != HbmFluids.KEROSENE || diesel.left().amount() != 40
                || diesel.right().fluid() != HbmFluids.PETROLEUM || diesel.right().amount() != 30) {
            helper.fail("DIESEL is not 40 mB kerosene + 30 mB petroleum"); return;
        }
        if (RadiolysisRecipes.get(HbmFluids.NONE) != null) { helper.fail("NONE gained a radiolysis recipe"); return; }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void radiolysisHeatCracksWater(GameTestHelper helper) {
        RadiolysisEntity radiolysis = buildRadiolysis(helper, CORE, FACING);
        if (radiolysis == null) { helper.fail("The radiolysis core was not created"); return; }
        if (RadiolysisEntity.MAX_POWER != 1_000_000 || RadiolysisEntity.TANK_CAPACITY != 2_000
                || RadiolysisEntity.INVENTORY_SIZE != 15 || radiolysis.getContainerSize() != 15) {
            helper.fail("A radiolysis constant differs from TileEntityMachineRadiolysis"); return;
        }
        for (int slot = 0; slot < 10; slot++) {
            if (radiolysis.getItem(slot).getCount() != 0) { helper.fail("RTG slot " + slot + " is not empty"); return; }
        }

        ItemStack pellet = new ItemStack(SlopperRadiolysisRegistration.pellet(Pellet.LEAD));
        radiolysis.setItem(0, pellet.copy());
        radiolysis.tick();

        if (radiolysis.heat != 600) { helper.fail("A lead pellet should give 600 heat, got " + radiolysis.heat); return; }
        if (radiolysis.power != 6_000L) { helper.fail("Heat did not charge 10 HE per heat: " + radiolysis.power); return; }
        if (!radiolysis.getItem(0).is(pellet.getItem())) { helper.fail("The pellet disappeared"); return; }

        radiolysis.tanks[0].setTankType(HbmFluids.WATER);
        radiolysis.tanks[0].setFill(1_000);
        if (!radiolysis.setupTanks()) { helper.fail("setupTanks did not retype the output tanks"); return; }
        if (radiolysis.tanks[1].getTankType() != HbmFluids.PEROXIDE
                || radiolysis.tanks[2].getTankType() != HbmFluids.HYDROGEN) {
            helper.fail("setupTanks retyped the output tanks incorrectly"); return;
        }
        if (!radiolysis.crack()) { helper.fail("crack() refused a valid water operation"); return; }
        if (radiolysis.tanks[0].getFill() != 900) { helper.fail("crack() did not consume 100 mB"); return; }
        if (radiolysis.tanks[1].getFill() != 80 || radiolysis.tanks[2].getFill() != 20) {
            helper.fail("crack() did not produce 80 + 20 mB"); return;
        }

        radiolysis.tanks[1].setFill(1_930);
        radiolysis.tanks[0].setFill(1_000);
        if (radiolysis.crack()) { helper.fail("crack() ignored a full output tank"); return; }
        radiolysis.tanks[1].setFill(0);
        radiolysis.tanks[0].setFill(99);
        if (radiolysis.crack()) { helper.fail("crack() ran with 99 mB input"); return; }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void radiolysisSterilizesContagion(GameTestHelper helper) {
        RadiolysisEntity radiolysis = buildRadiolysis(helper, CORE, FACING);
        if (radiolysis == null) { helper.fail("The radiolysis core was not created"); return; }
        ItemStack food = new ItemStack(Items.COOKED_BEEF, 2);
        food.getOrCreateTag().putBoolean("ntmContagion", true);
        radiolysis.setItem(RadiolysisEntity.SLOT_STERILIZE_IN, food);

        if (!radiolysis.sterilize()) { helper.fail("sterilize() did not consume the contaminated food"); return; }
        if (!radiolysis.getItem(RadiolysisEntity.SLOT_STERILIZE_IN).isEmpty()) {
            helper.fail("The original food decrement plus the moved output should empty a stack of two"); return;
        }
        ItemStack output = radiolysis.getItem(RadiolysisEntity.SLOT_STERILIZE_OUT);
        if (output.getCount() != 1 || output.getItem() != Items.COOKED_BEEF) {
            helper.fail("The sterilized food was not moved to slot 13: " + output); return;
        }
        if (output.hasTag() && output.getTag().getBoolean("ntmContagion")) {
            helper.fail("The ntmContagion tag was not removed"); return;
        }

        ItemStack clean = new ItemStack(Items.BREAD, 1);
        radiolysis.setItem(RadiolysisEntity.SLOT_STERILIZE_IN, clean.copy());
        radiolysis.setItem(RadiolysisEntity.SLOT_STERILIZE_OUT, ItemStack.EMPTY);
        if (!radiolysis.sterilize()) {
            helper.fail("The original food decrement should still consume a clean edible item"); return;
        }
        if (!radiolysis.getItem(RadiolysisEntity.SLOT_STERILIZE_OUT).isEmpty()) {
            helper.fail("Clean food was sterilized into the output"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void radiolysisChargesBatteryAndClampsPower(GameTestHelper helper) {
        RadiolysisEntity radiolysis = buildRadiolysis(helper, CORE, FACING);
        if (radiolysis == null) { helper.fail("The radiolysis core was not created"); return; }
        for (int i = 0; i < 10; i++) {
            radiolysis.setItem(i, new ItemStack(SlopperRadiolysisRegistration.pellet(Pellet.LEAD)));
        }
        radiolysis.power = RadiolysisEntity.MAX_POWER - 1L;
        radiolysis.tick();
        if (radiolysis.power != RadiolysisEntity.MAX_POWER) {
            helper.fail("The power buffer is not clamped to 1,000,000: " + radiolysis.power); return;
        }

        ItemStack battery = new ItemStack(BatteryRegistration.CUBE_POWER.get());
        ((IBatteryItem) battery.getItem()).setCharge(battery, 0L);
        radiolysis.setItem(RadiolysisEntity.SLOT_BATTERY, battery);
        radiolysis.power = 10_000L;
        radiolysis.tick();
        ItemStack charged = radiolysis.getItem(RadiolysisEntity.SLOT_BATTERY);
        if (((IBatteryItem) charged.getItem()).getCharge(charged) != 10_000L) {
            helper.fail("The battery did not absorb the machine power"); return;
        }
        if (radiolysis.power != 60_000L) {
            helper.fail("The machine kept power after charging the battery: " + radiolysis.power); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nbtKeepsOriginalKeys(GameTestHelper helper) {
        OreSlopperEntity slopper = new OreSlopperEntity(BlockPos.ZERO,
                SlopperRadiolysisRegistration.ORE_SLOPPER.get().defaultBlockState());
        slopper.power = 12_345L;
        slopper.progress = 0.25F;
        slopper.tanks[0].setTankType(HbmFluids.WATER);
        slopper.tanks[0].setFill(4_321);
        slopper.tanks[1].setTankType(HbmFluids.SLOP);
        slopper.tanks[1].setFill(1_234);
        CompoundTag slopperTag = slopper.saveWithFullMetadata();
        for (String key : List.of("power", "progress", "water", "water_max", "water_type", "slop", "slop_max", "slop_type")) {
            if (!slopperTag.contains(key)) { helper.fail("The slopper NBT lacks the original key " + key); return; }
        }
        OreSlopperEntity loadedSlopper = new OreSlopperEntity(BlockPos.ZERO,
                SlopperRadiolysisRegistration.ORE_SLOPPER.get().defaultBlockState());
        loadedSlopper.load(slopperTag);
        if (loadedSlopper.power != 12_345L || loadedSlopper.progress != 0.25F
                || loadedSlopper.tanks[0].getFill() != 4_321 || loadedSlopper.tanks[1].getFill() != 1_234
                || loadedSlopper.tanks[0].getTankType() != HbmFluids.WATER) {
            helper.fail("The slopper NBT round trip lost a value"); return;
        }

        RadiolysisEntity radiolysis = new RadiolysisEntity(BlockPos.ZERO,
                SlopperRadiolysisRegistration.RADIOLYSIS.get().defaultBlockState());
        radiolysis.power = 987_654L;
        radiolysis.heat = 321;
        radiolysis.tanks[0].setTankType(HbmFluids.OIL);
        radiolysis.tanks[0].setFill(1_500);
        radiolysis.tanks[1].setTankType(HbmFluids.CRACKOIL);
        radiolysis.tanks[1].setFill(600);
        radiolysis.tanks[2].setTankType(HbmFluids.PETROLEUM);
        radiolysis.tanks[2].setFill(300);
        CompoundTag radiolysisTag = radiolysis.saveWithFullMetadata();
        for (String key : List.of("power", "heat", "input", "output1", "output2")) {
            if (!radiolysisTag.contains(key)) { helper.fail("The radiolysis NBT lacks the original key " + key); return; }
        }
        RadiolysisEntity loadedRadiolysis = new RadiolysisEntity(BlockPos.ZERO,
                SlopperRadiolysisRegistration.RADIOLYSIS.get().defaultBlockState());
        loadedRadiolysis.load(radiolysisTag);
        if (loadedRadiolysis.power != 987_654L || loadedRadiolysis.heat != 321
                || loadedRadiolysis.tanks[0].getFill() != 1_500 || loadedRadiolysis.tanks[1].getFill() != 600
                || loadedRadiolysis.tanks[2].getFill() != 300
                || loadedRadiolysis.tanks[2].getTankType() != HbmFluids.PETROLEUM) {
            helper.fail("The radiolysis NBT round trip lost a value"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menusKeepOriginalSlots(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        OreSlopperEntity slopper = new OreSlopperEntity(BlockPos.ZERO,
                SlopperRadiolysisRegistration.ORE_SLOPPER.get().defaultBlockState());
        OreSlopperMenu slopperMenu = new OreSlopperMenu(0, player.getInventory(), slopper, slopper.data());
        if (slopperMenu.slots.size() != 47) { helper.fail("The slopper menu has " + slopperMenu.slots.size() + " slots"); return; }
        assertSlot(helper, slopperMenu, OreSlopperEntity.SLOT_BATTERY, 8, 72);
        assertSlot(helper, slopperMenu, OreSlopperEntity.SLOT_FLUID_ID, 26, 72);
        assertSlot(helper, slopperMenu, OreSlopperEntity.SLOT_INPUT, 71, 27);
        assertSlot(helper, slopperMenu, OreSlopperEntity.SLOT_OUTPUT_FIRST, 134, 18);
        assertSlot(helper, slopperMenu, OreSlopperEntity.SLOT_OUTPUT_LAST, 152, 54);
        assertSlot(helper, slopperMenu, OreSlopperEntity.SLOT_UPGRADE_A, 62, 72);
        assertSlot(helper, slopperMenu, OreSlopperEntity.SLOT_UPGRADE_B, 80, 72);

        RadiolysisEntity radiolysis = new RadiolysisEntity(BlockPos.ZERO,
                SlopperRadiolysisRegistration.RADIOLYSIS.get().defaultBlockState());
        RadiolysisMenu radiolysisMenu = new RadiolysisMenu(0, player.getInventory(), radiolysis, radiolysis.data());
        if (radiolysisMenu.slots.size() != 51) { helper.fail("The radiolysis menu has " + radiolysisMenu.slots.size() + " slots"); return; }
        assertSlot(helper, radiolysisMenu, 0, 188, 8);
        assertSlot(helper, radiolysisMenu, 1, 188, 26);
        assertSlot(helper, radiolysisMenu, 5, 206, 8);
        assertSlot(helper, radiolysisMenu, RadiolysisEntity.SLOT_FLUID_ID_IN, 34, 17);
        assertSlot(helper, radiolysisMenu, RadiolysisEntity.SLOT_FLUID_ID_OUT, 34, 53);
        assertSlot(helper, radiolysisMenu, RadiolysisEntity.SLOT_STERILIZE_IN, 148, 17);
        assertSlot(helper, radiolysisMenu, RadiolysisEntity.SLOT_STERILIZE_OUT, 148, 53);
        assertSlot(helper, radiolysisMenu, RadiolysisEntity.SLOT_BATTERY, 8, 53);
        helper.succeed();
    }

    private static void assertSlot(GameTestHelper helper, AbstractContainerMenu menu,
            int index, int x, int y) {
        Slot slot = menu.slots.get(index);
        if (slot.x != x || slot.y != y) {
            helper.fail("Slot " + index + " is at " + slot.x + "/" + slot.y + " instead of " + x + "/" + y);
        }
    }

    private static ItemStack bedrock(double light, double heavy) {
        Map<BedrockOreType, Double> amounts = new LinkedHashMap<>();
        amounts.put(BedrockOreType.LIGHT_METAL, light);
        amounts.put(BedrockOreType.HEAVY_METAL, heavy);
        return BedrockOreBaseItem.make(amounts);
    }

    private static OreSlopperEntity buildSlopper(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos anchor = core.relative(facing, OreSlopperLayout.OFFSET);
        BlockState state = SlopperRadiolysisRegistration.ORE_SLOPPER.get().defaultBlockState()
                .setValue(OreSlopperBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((OreSlopperBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof OreSlopperEntity slopper
                ? slopper : null;
    }

    private static RadiolysisEntity buildRadiolysis(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockState state = SlopperRadiolysisRegistration.RADIOLYSIS.get().defaultBlockState()
                .setValue(RadiolysisBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(core), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(core));
        ((RadiolysisBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(core), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof RadiolysisEntity radiolysis
                ? radiolysis : null;
    }
}
