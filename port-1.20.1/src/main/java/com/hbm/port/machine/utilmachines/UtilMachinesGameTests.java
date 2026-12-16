package com.hbm.port.machine.utilmachines;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FT_Corrosive;
import com.hbm.port.api.fluid.trait.FT_Flammable;
import com.hbm.port.api.fluid.trait.FT_Poison;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Liquid;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Viscous;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.energy.CableEntity;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.energy.PowerTestContent;
import com.hbm.port.energy.UniNodespace;
import com.hbm.port.fluid.FluidTestContent;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.ashpit.AshpitEntity;
import com.hbm.port.machine.firebox.FireboxEntity;
import com.hbm.port.machine.firebox.FireboxRegistration;
import com.hbm.port.machine.oil.OilRegistration;
import com.hbm.port.machine.oven.OvenRegistration;
import com.hbm.port.material.missing.MissingItemsRegistration;
import com.hbm.port.material.missing2.MissingItems2Registration;
import com.hbm.port.machine.powergen.PowerGenRegistration;
import com.hbm.port.machine.pyrocoker.PyroCokerRegistration;
import com.hbm.port.pollution.PollutionHandler;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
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
 * Contract tests for the utility-machine slice: the four blocks with their original ids, values and
 * loot, the three multiblock footprints and port tables, the sixteen combination recipes, the exact
 * heat/power/fluid arithmetic of the combination oven and the fracking tower, the smokestack
 * smoke-to-pollution conversion, NBT round-trips, both menus and the real fluid networks.
 *
 * <p>The template is the 17 x 40 x 17 all-air {@code utilmachines_layout}: the combination oven core
 * sits at (2, 2, 2), the brick smokestack at (6, 2, 2), the industrial stack at (13, 2, 2) and the
 * fracking tower at (8, 10, 8), whose 33-block column fits the template. Ticks are driven directly
 * on the block entities so the arithmetic is deterministic.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class UtilMachinesGameTests {
    private static final Direction FACING = Direction.NORTH;
    private static final BlockPos OVEN_CORE = new BlockPos(2, 2, 2);
    private static final BlockPos BRICK_CORE = new BlockPos(6, 2, 2);
    private static final BlockPos INDUSTRIAL_CORE = new BlockPos(13, 2, 2);
    private static final BlockPos TOWER_CORE = new BlockPos(8, 10, 8);

    @GameTest(template = "empty")
    public static void registrationsKeepOriginalIdsAndValues(GameTestHelper helper) {
        expectId(helper, UtilMachinesRegistration.FURNACE_COMBINATION.get(), "furnace_combination");
        expectId(helper, UtilMachinesRegistration.FURNACE_COMBINATION_PART.get(), "furnace_combination_part");
        expectId(helper, UtilMachinesRegistration.MACHINE_FRACKING_TOWER.get(), "machine_fracking_tower");
        expectId(helper, UtilMachinesRegistration.MACHINE_FRACKING_TOWER_PART.get(), "machine_fracking_tower_part");
        expectId(helper, UtilMachinesRegistration.CHIMNEY_BRICK.get(), "chimney_brick");
        expectId(helper, UtilMachinesRegistration.CHIMNEY_BRICK_PART.get(), "chimney_brick_part");
        expectId(helper, UtilMachinesRegistration.CHIMNEY_INDUSTRIAL.get(), "chimney_industrial");
        expectId(helper, UtilMachinesRegistration.CHIMNEY_INDUSTRIAL_PART.get(), "chimney_industrial_part");

        expectItemId(helper, UtilMachinesRegistration.FURNACE_COMBINATION_ITEM.get(), "furnace_combination");
        expectItemId(helper, UtilMachinesRegistration.MACHINE_FRACKING_TOWER_ITEM.get(), "machine_fracking_tower");
        expectItemId(helper, UtilMachinesRegistration.CHIMNEY_BRICK_ITEM.get(), "chimney_brick");
        expectItemId(helper, UtilMachinesRegistration.CHIMNEY_INDUSTRIAL_ITEM.get(), "chimney_industrial");
        for (String part : List.of("furnace_combination_part", "machine_fracking_tower_part", "chimney_brick_part", "chimney_industrial_part")) {
            if (ForgeRegistries.ITEMS.containsKey(UtilMachinesRegistration.id(part))) {
                helper.fail("The invisible shell " + part + " got an item of its own"); return;
            }
        }

        expectBlockValues(helper, UtilMachinesRegistration.FURNACE_COMBINATION.get(), 5.0F, 10.0F);
        expectBlockValues(helper, UtilMachinesRegistration.FURNACE_COMBINATION_PART.get(), 5.0F, 10.0F);
        expectBlockValues(helper, UtilMachinesRegistration.MACHINE_FRACKING_TOWER.get(), 5.0F, 20.0F);
        expectBlockValues(helper, UtilMachinesRegistration.MACHINE_FRACKING_TOWER_PART.get(), 5.0F, 20.0F);
        expectBlockValues(helper, UtilMachinesRegistration.CHIMNEY_BRICK.get(), 5.0F, 100.0F);
        expectBlockValues(helper, UtilMachinesRegistration.CHIMNEY_BRICK_PART.get(), 5.0F, 100.0F);
        expectBlockValues(helper, UtilMachinesRegistration.CHIMNEY_INDUSTRIAL.get(), 5.0F, 100.0F);
        expectBlockValues(helper, UtilMachinesRegistration.CHIMNEY_INDUSTRIAL_PART.get(), 5.0F, 100.0F);

        if (!UtilMachinesRegistration.FURNACE_COMBINATION.get().getDescriptionId().equals("block.hbm.furnace_combination")
                || !UtilMachinesRegistration.MACHINE_FRACKING_TOWER.get().getDescriptionId().equals("block.hbm.machine_fracking_tower")
                || !UtilMachinesRegistration.CHIMNEY_BRICK.get().getDescriptionId().equals("block.hbm.chimney_brick")
                || !UtilMachinesRegistration.CHIMNEY_INDUSTRIAL.get().getDescriptionId().equals("block.hbm.chimney_industrial")) {
            helper.fail("A block description id differs from block.hbm.<id>"); return;
        }
        if (!UtilMachinesRegistration.FURNACE_COMBINATION.get().getLootTable().equals(UtilMachinesRegistration.id("blocks/furnace_combination"))
                || !UtilMachinesRegistration.MACHINE_FRACKING_TOWER.get().getLootTable().equals(UtilMachinesRegistration.id("blocks/machine_fracking_tower"))
                || !UtilMachinesRegistration.CHIMNEY_BRICK.get().getLootTable().equals(UtilMachinesRegistration.id("blocks/chimney_brick"))
                || !UtilMachinesRegistration.CHIMNEY_INDUSTRIAL.get().getLootTable().equals(UtilMachinesRegistration.id("blocks/chimney_industrial"))) {
            helper.fail("A machine loot table is not hbm:blocks/<id>"); return;
        }
        for (Block part : List.of(UtilMachinesRegistration.FURNACE_COMBINATION_PART.get(),
                UtilMachinesRegistration.MACHINE_FRACKING_TOWER_PART.get(),
                UtilMachinesRegistration.CHIMNEY_BRICK_PART.get(), UtilMachinesRegistration.CHIMNEY_INDUSTRIAL_PART.get())) {
            if (!part.getLootTable().equals(BuiltInLootTables.EMPTY)) {
                helper.fail("The shell " + part + " carries a loot table"); return;
            }
        }

        if (UtilMachinesRegistration.machines().size() != 4) {
            helper.fail("The slice does not expose exactly four core blocks"); return;
        }
        ResourceLocation menu = BuiltInRegistries.MENU.getKey(UtilMachinesRegistration.FURNACE_COMBINATION_MENU.get());
        if (menu == null || !menu.equals(UtilMachinesRegistration.id("furnace_combination"))) {
            helper.fail("The combination oven menu id is wrong"); return;
        }
        menu = BuiltInRegistries.MENU.getKey(UtilMachinesRegistration.MACHINE_FRACKING_TOWER_MENU.get());
        if (menu == null || !menu.equals(UtilMachinesRegistration.id("fracking_tower"))) {
            helper.fail("The fracking tower menu id is wrong"); return;
        }

        if (HbmFluids.COALCREOSOTE.getId() != 54 || HbmFluids.WOODOIL.getId() != 55
                || HbmFluids.MERCURY.getId() != 56 || HbmFluids.LYE.getId() != 57
                || HbmFluids.SODIUM.getId() != 58 || HbmFluids.ETHANOL.getId() != 59) {
            helper.fail("The six combination byproducts are not the appended ids 54..59"); return;
        }
        if (HbmFluids.COALCREOSOTE.getColor() != 0x51694F || HbmFluids.WOODOIL.getColor() != 0x847D54
                || HbmFluids.MERCURY.getColor() != 0x808080 || HbmFluids.LYE.getColor() != 0xFFECCC
                || HbmFluids.SODIUM.getColor() != 0xCCD4D5 || HbmFluids.ETHANOL.getColor() != 0xE0FFFF) {
            helper.fail("A combination byproduct colour differs from the original Fluids table"); return;
        }
        if (!HbmFluids.COALCREOSOTE.hasTrait(FT_Liquid.class) || !HbmFluids.COALCREOSOTE.hasTrait(FT_Viscous.class)
                || !HbmFluids.WOODOIL.hasTrait(FT_Viscous.class) || !HbmFluids.MERCURY.hasTrait(FT_Poison.class)
                || !HbmFluids.LYE.hasTrait(FT_Corrosive.class) || !HbmFluids.LYE.isAcid()
                || HbmFluids.SODIUM.getTemperature() != 400
                || !HbmFluids.ETHANOL.hasTrait(FT_Flammable.class)) {
            helper.fail("A combination byproduct trait differs from the original constructor table"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void combinationRecipeTableIsExact(GameTestHelper helper) {
        if (CombinationRecipes.count() != 53) {
            helper.fail("The ported combination table has " + CombinationRecipes.count() + " entries instead of 53 (base + 3 tar + sodalite + 30 bedrock roasts + 3 briquettes)"); return;
        }
        expectRecipe(helper, new ItemStack(Items.COAL), PyroCokerRegistration.COKE_COAL.get(), HbmFluids.COALCREOSOTE, 100);
        expectRecipe(helper, new ItemStack(HbmPort.POWDER_COAL.get()), PyroCokerRegistration.COKE_COAL.get(), HbmFluids.COALCREOSOTE, 100);
        expectRecipe(helper, new ItemStack(HbmPort.LIGNITE.get()), PyroCokerRegistration.COKE_LIGNITE.get(), HbmFluids.COALCREOSOTE, 50);
        expectRecipe(helper, new ItemStack(HbmPort.POWDER_LIGNITE.get()), PyroCokerRegistration.COKE_LIGNITE.get(), HbmFluids.COALCREOSOTE, 50);
        expectRecipe(helper, new ItemStack(missingItem("powder_chlorocalcite")), missingItem("powder_calcium"), HbmFluids.CHLORINE, 250);
        expectRecipe(helper, new ItemStack(missingItem("powder_molysite")), Items.IRON_INGOT, HbmFluids.CHLORINE, 250);
        expectRecipe(helper, new ItemStack(missingItem("crystal_cinnebar")), HbmPort.SULFUR.get(), HbmFluids.MERCURY, 100);
        expectRecipe(helper, new ItemStack(Items.GLOWSTONE_DUST), HbmPort.SULFUR.get(), HbmFluids.CHLORINE, 100);
        expectRecipe(helper, new ItemStack(MissingItems2Registration.item("gem_sodalite")), missingItem("powder_sodium"), HbmFluids.CHLORINE, 100);
        expectRecipe(helper, new ItemStack(HbmPort.CHUNK_CRYOLITE.get()), HbmPort.POWDER_ALUMINIUM.get(), HbmFluids.LYE, 150);
        expectFluidOnly(helper, new ItemStack(missingItem("powder_sodium")), HbmFluids.SODIUM, 100);
        expectRecipe(helper, new ItemStack(missingItem("powder_limestone")), missingItem("powder_calcium"), HbmFluids.CARBONDIOXIDE, 50);
        expectItemOnly(helper, new ItemStack(OilRegistration.OIL_TAR.get()), PyroCokerRegistration.COKE_PETROLEUM.get());
        expectRecipe(helper, new ItemStack(Items.SUGAR_CANE), Items.SUGAR, HbmFluids.ETHANOL, 50, 2);
        expectItemOnly(helper, new ItemStack(Items.CLAY), Items.BRICKS);
        expectRecipe(helper, new ItemStack(Items.OAK_LOG), Items.CHARCOAL, HbmFluids.WOODOIL, 250);
        expectRecipe(helper, new ItemStack(Items.OAK_SAPLING), HbmPort.ASH_WOOD.get(), HbmFluids.WOODOIL, 50);

        if (CombinationRecipes.find(new ItemStack(Items.DIAMOND)) != null) {
            helper.fail("A diamond matched a combination recipe"); return;
        }
        if (CombinationRecipes.find(ItemStack.EMPTY) != null) {
            helper.fail("An empty stack matched a combination recipe"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "utilmachines_layout")
    public static void combinationOvenRunsOneExactRecipe(GameTestHelper helper) {
        CombinationOvenEntity oven = buildOven(helper, OVEN_CORE);
        if (oven == null) { helper.fail("The combination oven core was not created"); return; }

        oven.setItem(CombinationOvenEntity.SLOT_INPUT, new ItemStack(Items.COAL));
        for (int tick = 0; tick < 20; tick++) {
            oven.heat = CombinationOvenEntity.MAX_HEAT;
            oven.tick();
        }

        ItemStack output = oven.getItem(CombinationOvenEntity.SLOT_OUTPUT);
        if (output.getCount() != 1 || !output.is(PyroCokerRegistration.COKE_COAL.get())) {
            helper.fail("One coal did not become one coal coke: " + output); return;
        }
        if (oven.tank.getTankType() != HbmFluids.COALCREOSOTE || oven.tank.getFill() != 100) {
            helper.fail("The oven tank is not 100 mB COALCREOSOTE: " + oven.tank.getTankType() + " " + oven.tank.getFill()); return;
        }
        if (!oven.getItem(CombinationOvenEntity.SLOT_INPUT).isEmpty()) {
            helper.fail("The input was not consumed"); return;
        }
        if (oven.progress != 0) {
            helper.fail("The progress did not wrap around at 20,000 TU: " + oven.progress); return;
        }

        oven.setItem(CombinationOvenEntity.SLOT_OUTPUT, ItemStack.EMPTY);
        oven.setItem(CombinationOvenEntity.SLOT_INPUT, new ItemStack(HbmPort.LIGNITE.get()));
        for (int tick = 0; tick < 20; tick++) {
            oven.heat = CombinationOvenEntity.MAX_HEAT;
            oven.tick();
        }
        if (!oven.getItem(CombinationOvenEntity.SLOT_OUTPUT).is(PyroCokerRegistration.COKE_LIGNITE.get())) {
            helper.fail("Lignite did not become lignite coke"); return;
        }
        if (oven.tank.getTankType() != HbmFluids.COALCREOSOTE || oven.tank.getFill() != 150) {
            helper.fail("The lignite run did not add 50 mB to the same tank: " + oven.tank.getFill()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "utilmachines_layout")
    public static void combinationOvenNeedsHeatAndInputs(GameTestHelper helper) {
        CombinationOvenEntity oven = buildOven(helper, OVEN_CORE);
        if (oven == null) { helper.fail("The combination oven core was not created"); return; }

        oven.setItem(CombinationOvenEntity.SLOT_INPUT, new ItemStack(Items.COAL));
        for (int tick = 0; tick < 5; tick++) oven.tick();
        if (oven.progress != 0 || !oven.getItem(CombinationOvenEntity.SLOT_OUTPUT).isEmpty()) {
            helper.fail("The oven progressed without heat"); return;
        }

        oven.setItem(CombinationOvenEntity.SLOT_INPUT, new ItemStack(Items.DIAMOND));
        for (int tick = 0; tick < 5; tick++) {
            oven.heat = CombinationOvenEntity.MAX_HEAT;
            oven.tick();
        }
        if (oven.progress != 0) { helper.fail("The oven progressed without a recipe"); return; }

        oven.setItem(CombinationOvenEntity.SLOT_INPUT, new ItemStack(Items.COAL));
        oven.setItem(CombinationOvenEntity.SLOT_OUTPUT, new ItemStack(Items.SUGAR));
        for (int tick = 0; tick < 5; tick++) {
            oven.heat = CombinationOvenEntity.MAX_HEAT;
            oven.tick();
        }
        if (oven.progress != 0) { helper.fail("The oven progressed into an occupied, mismatching output slot"); return; }

        oven.setItem(CombinationOvenEntity.SLOT_OUTPUT, ItemStack.EMPTY);
        oven.tank.setTankType(HbmFluids.WATER);
        oven.tank.setFill(1_000);
        for (int tick = 0; tick < 5; tick++) {
            oven.heat = CombinationOvenEntity.MAX_HEAT;
            oven.tick();
        }
        if (oven.progress != 0) { helper.fail("The oven progressed with a foreign fluid in its tank"); return; }

        oven.tank.setTankType(HbmFluids.COALCREOSOTE);
        oven.tank.setFill(CombinationOvenEntity.TANK_CAPACITY);
        for (int tick = 0; tick < 5; tick++) {
            oven.heat = CombinationOvenEntity.MAX_HEAT;
            oven.tick();
        }
        if (oven.progress != 0) { helper.fail("The oven progressed with a full byproduct tank"); return; }
        helper.succeed();
    }

    @GameTest(template = "utilmachines_layout")
    public static void combinationOvenPullsHeatAtOriginalRate(GameTestHelper helper) {
        CombinationOvenEntity oven = buildOven(helper, OVEN_CORE);
        if (oven == null) { helper.fail("The combination oven core was not created"); return; }
        helper.setBlock(OVEN_CORE.below(), FireboxRegistration.FIREBOX.get());
        FireboxEntity source = (FireboxEntity) helper.getBlockEntity(OVEN_CORE.below());
        if (source == null) { helper.fail("Missing heat source below the oven"); return; }

        // ceil((10,000 - 0) * 0.25) = 2,500; the empty input keeps canSmelt false.
        source.heatEnergy = 10_000;
        oven.heat = 0;
        oven.tick();
        if (oven.heat != 2_500 || source.getHeatStored() != 7_500) {
            helper.fail("0.25 diffusion did not pull 2,500 TU: oven=" + oven.heat + " source=" + source.getHeatStored()); return;
        }

        source.heatEnergy = 1_234;
        oven.heat = 1_234;
        oven.tick();
        if (oven.heat != 1_234) { helper.fail("Equal source and oven heat decayed the buffer"); return; }

        source.heatEnergy = 1_000;
        oven.heat = 5_000;
        oven.tick();
        if (oven.heat != 4_995 || source.getHeatStored() != 1_000) {
            helper.fail("A colder source did not fall through to decay: " + oven.heat); return;
        }

        source.heatEnergy = CombinationOvenEntity.MAX_HEAT + 1_000;
        oven.heat = CombinationOvenEntity.MAX_HEAT - 5;
        oven.tick();
        if (oven.heat != CombinationOvenEntity.MAX_HEAT
                || source.getHeatStored() != CombinationOvenEntity.MAX_HEAT + 748) {
            helper.fail("The pull was not clamped at maxHeat: oven=" + oven.heat + " source=" + source.getHeatStored()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "utilmachines_layout")
    public static void combinationOvenPollutesThroughItsSmokeBuffer(GameTestHelper helper) {
        PollutionHandler.clear(helper.getLevel());
        CombinationOvenEntity oven = buildOven(helper, OVEN_CORE);
        if (oven == null) { helper.fail("The combination oven core was not created"); return; }

        oven.setItem(CombinationOvenEntity.SLOT_INPUT, new ItemStack(Items.COAL, 5));
        for (int tick = 0; tick < 100; tick++) {
            oven.heat = CombinationOvenEntity.MAX_HEAT;
            oven.tick();
        }

        if (oven.smoke.getFill() != 50) {
            helper.fail("The 50 mB smoke buffer holds " + oven.smoke.getFill() + " mB after five 12 mB calls"); return;
        }
        float soot = PollutionHandler.getPollution(helper.getLevel(), helper.absolutePos(OVEN_CORE).getX(),
                helper.absolutePos(OVEN_CORE).getY(), helper.absolutePos(OVEN_CORE).getZ(), PollutionType.SOOT);
        if (Math.abs(soot - 0.1F) > 1.0E-4F) {
            helper.fail("The oven vented " + soot + " SOOT instead of the 10 mB overflow / 100"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "utilmachines_layout")
    public static void combinationOvenBuildsItsSixteenPorts(GameTestHelper helper) {
        CombinationOvenEntity oven = buildOven(helper, OVEN_CORE);
        if (oven == null) { helper.fail("The combination oven core was not created"); return; }

        List<BlockPos> occupied = CombinationOvenLayout.SHAPE.occupiedPositions(OVEN_CORE);
        if (occupied.size() != CombinationOvenLayout.VOLUME || occupied.size() != 18) {
            helper.fail("The oven volume is " + occupied.size() + " instead of 18"); return;
        }
        int ports = 0;
        for (BlockPos pos : occupied) {
            if (pos.equals(OVEN_CORE)) continue;
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (!state.is(UtilMachinesRegistration.FURNACE_COMBINATION_PART.get())) {
                helper.fail("Missing oven shell at " + pos); return;
            }
            BlockPos relative = pos.subtract(OVEN_CORE);
            boolean port = CombinationOvenLayout.SHAPE.isPort(relative);
            if (state.getValue(CombinationOvenPartBlock.PORT) != port) {
                helper.fail("Wrong port flag at " + pos); return;
            }
            BlockEntity partEntity = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
            if (!(partEntity instanceof CombinationOvenPartEntity part) || part.getFluidCore() != oven) {
                helper.fail("The shell at " + pos + " does not resolve to the oven core"); return;
            }
            if (port) {
                ports++;
            } else if (!part.hasInventoryFlag() || !part.hasFluidFlag()
                    || part.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER, Direction.NORTH).resolve() == null) {
                // Original FurnaceCombination: every dummy below core meta carries
                // TileEntityProxyCombo().inventory().fluid(), the top centre included.
                helper.fail("The non-port shell at " + pos + " is not an inventory+fluid proxy"); return;
            }
        }
        if (ports != CombinationOvenLayout.PORT_COUNT) {
            helper.fail("The oven has " + ports + " port shells instead of 16"); return;
        }

        helper.getLevel().destroyBlock(helper.absolutePos(OVEN_CORE.offset(1, 0, 0)), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking an oven shell left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void combinationOvenSavesOriginalKeys(GameTestHelper helper) {
        CombinationOvenEntity oven = new CombinationOvenEntity(BlockPos.ZERO,
                UtilMachinesRegistration.FURNACE_COMBINATION.get().defaultBlockState());
        oven.progress = 12_345;
        oven.heat = 54_321;
        oven.tank.setTankType(HbmFluids.COALCREOSOTE);
        oven.tank.setFill(1_234);
        oven.smoke.setFill(17);
        oven.setItem(CombinationOvenEntity.SLOT_INPUT, new ItemStack(Items.COAL, 3));

        CompoundTag saved = oven.saveWithFullMetadata();
        if (saved.getInt("prog") != 12_345 || saved.getInt("heat") != 54_321
                || saved.getInt("tank") != 1_234 || saved.getInt("tank_max") != CombinationOvenEntity.TANK_CAPACITY
                || saved.getInt("tank_type") != HbmFluids.COALCREOSOTE.getId() || saved.getInt("smoke0") != 17) {
            helper.fail("The oven NBT does not use the original prog/heat/tank/smoke0 keys"); return;
        }

        CombinationOvenEntity loaded = new CombinationOvenEntity(BlockPos.ZERO,
                UtilMachinesRegistration.FURNACE_COMBINATION.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.progress != 12_345 || loaded.heat != 54_321 || loaded.tank.getTankType() != HbmFluids.COALCREOSOTE
                || loaded.tank.getFill() != 1_234 || loaded.tank.getMaxFill() != CombinationOvenEntity.TANK_CAPACITY
                || loaded.smoke.getFill() != 17 || loaded.getItem(CombinationOvenEntity.SLOT_INPUT).getCount() != 3) {
            helper.fail("The oven data did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "utilmachines_layout")
    public static void combinationOvenMenuKeepsOriginalSlots(GameTestHelper helper) {
        CombinationOvenEntity oven = buildOven(helper, OVEN_CORE);
        if (oven == null) { helper.fail("The combination oven core was not created"); return; }

        Player player = helper.makeMockPlayer();
        BlockPos core = helper.absolutePos(OVEN_CORE);
        player.setPos(core.getX() + 0.5D, core.getY() + 0.5D, core.getZ() + 0.5D);
        CombinationOvenMenu menu = (CombinationOvenMenu) oven.createMenu(0, player.getInventory(), player);

        if (menu.slots.size() != 40) { helper.fail("The oven menu has " + menu.slots.size() + " slots instead of 40"); return; }
        int[][] expected = {{26, 36}, {89, 36}, {136, 18}, {136, 54}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.slots.get(i).x != expected[i][0] || menu.slots.get(i).y != expected[i][1]) {
                helper.fail("Oven slot " + i + " is not at the original position"); return;
            }
        }
        if (menu.slots.get(1).mayPlace(new ItemStack(Items.COAL)) || menu.slots.get(3).mayPlace(new ItemStack(Items.BUCKET))) {
            helper.fail("An oven output slot accepts items"); return;
        }
        boolean acceptsCoal = menu.slots.get(0).mayPlace(new ItemStack(Items.COAL));
        boolean acceptsDiamond = menu.slots.get(0).mayPlace(new ItemStack(Items.DIAMOND));
        if (!acceptsCoal || acceptsDiamond) {
            helper.fail("The oven input slot does not filter by the combination table"); return;
        }

        oven.setItem(CombinationOvenEntity.SLOT_INPUT, new ItemStack(Items.COAL, 2));
        menu.quickMoveStack(player, CombinationOvenEntity.SLOT_INPUT);
        if (!oven.getItem(CombinationOvenEntity.SLOT_INPUT).isEmpty() || player.getInventory().countItem(Items.COAL) == 0) {
            helper.fail("Shift clicking the oven input did not move the coal into the player inventory"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "utilmachines_layout")
    public static void frackingTowerBuildsAndDismantles(GameTestHelper helper) {
        FrackingTowerEntity tower = buildTower(helper, TOWER_CORE);
        if (tower == null) { helper.fail("The fracking tower core was not created"); return; }

        List<BlockPos> occupied = FrackingTowerLayout.SHAPE.occupiedPositions(TOWER_CORE);
        if (occupied.size() != FrackingTowerLayout.CELL_COUNT || occupied.size() != 445) {
            helper.fail("The fracking tower occupies " + occupied.size() + " cells instead of 445"); return;
        }
        if (FrackingTowerLayout.SHAPE.partCount() != 444 || FrackingTowerLayout.SHAPE.ports().size() != 1) {
            helper.fail("The fracking tower part or port count is wrong"); return;
        }
        for (BlockPos pos : occupied) {
            if (pos.equals(TOWER_CORE)) continue;
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).is(UtilMachinesRegistration.MACHINE_FRACKING_TOWER_PART.get())) {
                helper.fail("Missing fracking tower shell at " + pos); return;
            }
            if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("A fracking tower shell at " + pos + " carries a block entity"); return;
            }
        }

        helper.getLevel().destroyBlock(helper.absolutePos(TOWER_CORE.above(20)), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a fracking tower shell left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "utilmachines_layout")
    public static void frackingTowerFracksOneDeposit(GameTestHelper helper) {
        FrackingTowerEntity tower = buildTower(helper, TOWER_CORE);
        if (tower == null) { helper.fail("The fracking tower core was not created"); return; }

        BlockPos deposit = TOWER_CORE.below();
        helper.setBlock(deposit, OilRegistration.ORE_OIL.get());
        tower.power = FrackingTowerEntity.MAX_POWER;
        tower.tanks[2].setFill(10);

        for (int tick = 0; tick < 20; tick++) tower.tick();

        if (tower.tanks[0].getFill() != 1_000) {
            helper.fail("The tower produced " + tower.tanks[0].getFill() + " mB OIL instead of 1,000"); return;
        }
        if (tower.tanks[1].getFill() < 100 || tower.tanks[1].getFill() > 500) {
            helper.fail("The tower produced " + tower.tanks[1].getFill() + " mB GAS outside 100..500"); return;
        }
        if (tower.tanks[2].getFill() != 0) {
            helper.fail("The tower did not consume exactly 10 mB FRACKSOL: " + tower.tanks[2].getFill()); return;
        }
        if (tower.power != FrackingTowerEntity.MAX_POWER - 20L * FrackingTowerEntity.CONSUMPTION) {
            helper.fail("Twenty active ticks cost " + (FrackingTowerEntity.MAX_POWER - tower.power) + " HE instead of 100,000"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "utilmachines_layout")
    public static void frackingTowerNeedsPowerAndSolution(GameTestHelper helper) {
        FrackingTowerEntity tower = buildTower(helper, TOWER_CORE);
        if (tower == null) { helper.fail("The fracking tower core was not created"); return; }

        BlockPos deposit = TOWER_CORE.below();
        helper.setBlock(deposit, OilRegistration.ORE_OIL.get());
        tower.tanks[2].setFill(0);
        for (int tick = 0; tick < 25; tick++) {
            tower.power = FrackingTowerEntity.MAX_POWER;
            tower.tick();
        }
        if (tower.tanks[0].getFill() != 0) { helper.fail("The tower fracked without fracking solution"); return; }
        if (tower.indicator != 3) { helper.fail("The missing-solution indicator is " + tower.indicator + " instead of 3"); return; }
        if (!helper.getLevel().getBlockState(helper.absolutePos(deposit)).is(OilRegistration.ORE_OIL.get())) {
            helper.fail("The deposit was consumed without solution"); return;
        }

        tower.tanks[2].setFill(10);
        tower.power = FrackingTowerEntity.CONSUMPTION - 1;
        for (int tick = 0; tick < 25; tick++) tower.tick();
        if (tower.tanks[0].getFill() != 0 || tower.indicator != 2) {
            helper.fail("The tower ran below 5,000 HE/t: indicator " + tower.indicator); return;
        }
        helper.succeed();
    }

    @GameTest(template = "utilmachines_layout")
    public static void frackingTowerUpgradeMathMatchesOriginal(GameTestHelper helper) {
        FrackingTowerEntity tower = buildTower(helper, TOWER_CORE);
        if (tower == null) { helper.fail("The fracking tower core was not created"); return; }

        if (tower.getPowerReqEff() != 5_000 || tower.getDelayEff() != 20) {
            helper.fail("The level-0 tower is not 5,000 HE / 20 ticks"); return;
        }

        tower.setItem(FrackingTowerEntity.SLOT_UPGRADE_A, new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()));
        tower.tick();
        if (tower.getPowerReqEff() != 6_250 || tower.getDelayEff() != 15) {
            helper.fail("Speed 1 gives " + tower.getPowerReqEff() + " HE / " + tower.getDelayEff() + " ticks"); return;
        }

        tower.clearContent();
        tower.setItem(FrackingTowerEntity.SLOT_UPGRADE_A, new ItemStack(AssemblyRegistration.UPGRADE_POWER_1.get()));
        tower.tick();
        if (tower.getPowerReqEff() != 3_750 || tower.getDelayEff() != 22) {
            helper.fail("Power 1 gives " + tower.getPowerReqEff() + " HE / " + tower.getDelayEff() + " ticks"); return;
        }

        tower.clearContent();
        tower.setItem(FrackingTowerEntity.SLOT_UPGRADE_A, new ItemStack(AssemblyRegistration.UPGRADE_OVERDRIVE_1.get()));
        tower.tick();
        if (tower.getPowerReqEff() != 10_000 || tower.getDelayEff() != 10) {
            helper.fail("Overdrive 1 gives " + tower.getPowerReqEff() + " HE / " + tower.getDelayEff() + " ticks"); return;
        }

        tower.clearContent();
        tower.setItem(FrackingTowerEntity.SLOT_UPGRADE_A, new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()));
        tower.setItem(FrackingTowerEntity.SLOT_UPGRADE_A + 1, new ItemStack(AssemblyRegistration.UPGRADE_OVERDRIVE_1.get()));
        tower.tick();
        if (tower.getPowerReqEff() != 12_500 || tower.getDelayEff() != 7) {
            helper.fail("Speed 1 + overdrive 1 gives " + tower.getPowerReqEff() + " HE / " + tower.getDelayEff() + " ticks"); return;
        }

        tower.clearContent();
        tower.setItem(FrackingTowerEntity.SLOT_UPGRADE_A, new ItemStack(AssemblyRegistration.UPGRADE_EFFECT_1.get()));
        tower.tick();
        // TileEntityOilDrillBase.getValidUpgrades has no EFFECT entry, so the manager ignores it (level 0).
        if (tower.upgradeLevel(UpgradeType.EFFECT) != 0 || tower.getPowerReqEff() != 5_000 || tower.getDelayEff() != 20) {
            helper.fail("An EFFECT upgrade changed the fracking tower formula"); return;
        }

        tower.clearContent();
        tower.setItem(FrackingTowerEntity.SLOT_UPGRADE_A, new ItemStack(PowerGenRegistration.UPGRADE_AFTERBURN_2.get()));
        tower.tanks[1].setFill(1_000);
        tower.power = 0L;
        tower.tick();
        if (tower.power != 100L || tower.tanks[1].getFill() != 980) {
            helper.fail("Afterburn 2 did not burn 20 mB GAS for 100 HE: " + tower.power + " HE " + tower.tanks[1].getFill() + " mB"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void frackingTowerSavesOriginalKeys(GameTestHelper helper) {
        FrackingTowerEntity tower = new FrackingTowerEntity(BlockPos.ZERO,
                UtilMachinesRegistration.MACHINE_FRACKING_TOWER.get().defaultBlockState());
        tower.power = 4_321_000L;
        tower.tanks[0].setFill(1_111);
        tower.tanks[1].setFill(2_222);
        tower.tanks[2].setFill(3_333);
        tower.setItem(1, new ItemStack(Items.BUCKET, 2));

        CompoundTag saved = tower.saveWithFullMetadata();
        if (saved.getLong("power") != 4_321_000L || saved.getInt("t0") != 1_111 || saved.getInt("t1") != 2_222
                || saved.getInt("t2") != 3_333 || saved.getInt("t0_max") != 64_000) {
            helper.fail("The tower NBT does not use the original power/t0/t1/t2 keys"); return;
        }

        FrackingTowerEntity loaded = new FrackingTowerEntity(BlockPos.ZERO,
                UtilMachinesRegistration.MACHINE_FRACKING_TOWER.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.power != 4_321_000L || loaded.tanks[0].getFill() != 1_111 || loaded.tanks[1].getFill() != 2_222
                || loaded.tanks[2].getFill() != 3_333 || loaded.tanks[2].getTankType() != HbmFluids.FRACKSOL
                || loaded.getItem(1).getCount() != 2) {
            helper.fail("The tower data did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "utilmachines_layout")
    public static void frackingTowerMenuKeepsOriginalSlots(GameTestHelper helper) {
        FrackingTowerEntity tower = buildTower(helper, TOWER_CORE);
        if (tower == null) { helper.fail("The fracking tower core was not created"); return; }

        Player player = helper.makeMockPlayer();
        BlockPos core = helper.absolutePos(TOWER_CORE);
        player.setPos(core.getX() + 0.5D, core.getY() + 0.5D, core.getZ() + 0.5D);
        FrackingTowerMenu menu = (FrackingTowerMenu) tower.createMenu(0, player.getInventory(), player);

        if (menu.slots.size() != 43) { helper.fail("The tower menu has " + menu.slots.size() + " slots instead of 43"); return; }
        int[][] expected = {{8, 58}, {94, 22}, {94, 58}, {130, 22}, {130, 58}, {156, 36}, {156, 54}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.slots.get(i).x != expected[i][0] || menu.slots.get(i).y != expected[i][1]) {
                helper.fail("Tower slot " + i + " is not at the original position"); return;
            }
        }
        if (menu.slots.get(2).mayPlace(new ItemStack(Items.BUCKET)) || menu.slots.get(4).mayPlace(new ItemStack(Items.BUCKET))) {
            helper.fail("A tower output slot accepts items"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chimneyCapacityAndModifiersMatchOriginal(GameTestHelper helper) {
        ChimneyBrickEntity brick = new ChimneyBrickEntity(BlockPos.ZERO,
                UtilMachinesRegistration.CHIMNEY_BRICK.get().defaultBlockState());
        ChimneyIndustrialEntity industrial = new ChimneyIndustrialEntity(BlockPos.ZERO,
                UtilMachinesRegistration.CHIMNEY_INDUSTRIAL.get().defaultBlockState());

        if (brick.tanks.length != 3 || industrial.tanks.length != 3) {
            helper.fail("A smokestack does not have the original three smoke tanks"); return;
        }
        for (ChimneyEntity chimney : List.of(brick, industrial)) {
            if (chimney.tanks[0].getMaxFill() != 1_000_000 || chimney.tanks[1].getMaxFill() != 1_000_000
                    || chimney.tanks[2].getMaxFill() != 1_000_000) {
                helper.fail("A smoke tank is not 1,000,000 mB"); return;
            }
            if (chimney.tanks[0].getTankType() != HbmFluids.SMOKE || chimney.tanks[1].getTankType() != HbmFluids.SMOKE_LEADED
                    || chimney.tanks[2].getTankType() != HbmFluids.SMOKE_POISON) {
                helper.fail("The smoke tank types are wrong"); return;
            }
            if (chimney.getDemand(HbmFluids.SMOKE, 0) != 1_000_000) {
                helper.fail("The stack demand is not the original 1,000,000"); return;
            }
            if (!chimney.canConnect(HbmFluids.SMOKE, Direction.NORTH) || chimney.canConnect(HbmFluids.SMOKE, Direction.UP)
                    || chimney.canConnect(HbmFluids.WATER, Direction.NORTH)) {
                helper.fail("canConnect is not restricted to the four horizontals and the three smoke types"); return;
            }
        }
        if (brick.getPollutionMod() != 0.25D || !brick.capturesAsh() || brick.capturesSoot()) {
            helper.fail("The brick stack is not 0.25 / ash / no soot"); return;
        }
        if (industrial.getPollutionMod() != 0.1D || !industrial.capturesAsh() || !industrial.capturesSoot()) {
            helper.fail("The industrial stack is not 0.1 / ash + soot"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "utilmachines_layout")
    public static void chimneyConvertsSmokeIntoPollution(GameTestHelper helper) {
        PollutionHandler.clear(helper.getLevel());
        ChimneyBrickEntity brick = buildBrickChimney(helper, BRICK_CORE);
        if (brick == null) { helper.fail("The brick smokestack core was not created"); return; }

        if (brick.transferFluid(HbmFluids.SMOKE, 0, 1_000) != 0) {
            helper.fail("The brick stack did not accept the full smoke batch"); return;
        }
        float soot = pollution(helper, BRICK_CORE, PollutionType.SOOT);
        if (Math.abs(soot - 2.5F) > 1.0E-4F) {
            helper.fail("1,000 mB SMOKE became " + soot + " SOOT instead of 2.5"); return;
        }
        if (brick.ashTick != 1_000 || brick.sootTick != 0 || brick.onTicks != 20) {
            helper.fail("The brick stack counters are ash=" + brick.ashTick + " soot=" + brick.sootTick + " on=" + brick.onTicks); return;
        }
        if (brick.transferFluid(HbmFluids.SMOKE_LEADED, 0, 1_000) != 0
                || Math.abs(pollution(helper, BRICK_CORE, PollutionType.HEAVYMETAL) - 2.5F) > 1.0E-4F) {
            helper.fail("SMOKE_LEADED did not become 2.5 HEAVYMETAL"); return;
        }
        if (brick.transferFluid(HbmFluids.SMOKE_POISON, 0, 1_000) != 0
                || Math.abs(pollution(helper, BRICK_CORE, PollutionType.POISON) - 2.5F) > 1.0E-4F) {
            helper.fail("SMOKE_POISON did not become 2.5 POISON"); return;
        }
        if (brick.transferFluid(HbmFluids.WATER, 0, 500) != 500) {
            helper.fail("The stack consumed a non-smoke fluid"); return;
        }
        if (brick.transferFluid(HbmFluids.SMOKE, 0, 3) != 0 || Math.abs(pollution(helper, BRICK_CORE, PollutionType.SOOT) - 2.5F) > 1.0E-4F) {
            helper.fail("The 3 mB batch was not truncated to zero pollution like the original long cast"); return;
        }

        PollutionHandler.clear(helper.getLevel());
        ChimneyIndustrialEntity industrial = buildIndustrialChimney(helper, INDUSTRIAL_CORE);
        if (industrial == null) { helper.fail("The industrial smokestack core was not created"); return; }
        industrial.transferFluid(HbmFluids.SMOKE, 0, 1_000);
        if (Math.abs(pollution(helper, INDUSTRIAL_CORE, PollutionType.SOOT) - 1.0F) > 1.0E-4F) {
            helper.fail("The industrial stack did not convert at 0.1"); return;
        }
        if (industrial.ashTick != 1_000 || industrial.sootTick != 1_000) {
            helper.fail("The industrial stack does not capture ash and soot"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "utilmachines_layout")
    public static void chimneyConsumesSmokeFromTheNetworkAndFeedsTheAshpit(GameTestHelper helper) {
        PollutionHandler.clear(helper.getLevel());
        FluidNodespace.clearAll();
        ChimneyBrickEntity chimney = buildBrickChimney(helper, BRICK_CORE);
        if (chimney == null) { helper.fail("The brick smokestack core was not created"); return; }

        helper.setBlock(BRICK_CORE.below(), OvenRegistration.ASHPIT.get());
        BlockPos ductPos = BRICK_CORE.offset(2, 0, 0);
        BlockPos providerPos = BRICK_CORE.offset(3, 0, 0);
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(providerPos, FluidRegistration.FLUID_TEST_PROVIDER.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        FluidTestContent.ProviderEntity provider = (FluidTestContent.ProviderEntity) helper.getBlockEntity(providerPos);
        if (duct == null || provider == null) { helper.fail("Missing the smoke duct or provider"); return; }
        duct.setFluidType(HbmFluids.SMOKE);
        provider.tank.setTankType(HbmFluids.SMOKE);
        provider.tank.setFill(800);

        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        if (provider.tank.getFill() != 0) {
            helper.fail("The stack did not consume the 800 mB smoke batch: " + provider.tank.getFill()); return;
        }
        if (Math.abs(pollution(helper, BRICK_CORE, PollutionType.SOOT) - 2.0F) > 1.0E-4F) {
            helper.fail("800 mB SMOKE became the wrong soot amount"); return;
        }
        if (chimney.ashTick != 800) {
            helper.fail("The stack ash counter is " + chimney.ashTick + " instead of 800"); return;
        }

        chimney.tick();
        if (chimney.ashTick != 0 || chimney.sootTick != 0) {
            helper.fail("The stack kept its ash counters after the transfer"); return;
        }
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(BRICK_CORE.below())) instanceof AshpitEntity ashpit)
                || ashpit.ashLevelFly != 800 || ashpit.ashLevelSoot != 0) {
            helper.fail("The ash pit below the stack did not receive the 800 fly ash"); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "utilmachines_layout")
    public static void ovenSmokeReachesTheChimneyThroughTheSharedDuct(GameTestHelper helper) {
        PollutionHandler.clear(helper.getLevel());
        FluidNodespace.clearAll();
        CombinationOvenEntity oven = buildOven(helper, OVEN_CORE);
        ChimneyBrickEntity chimney = buildBrickChimney(helper, BRICK_CORE);
        if (oven == null || chimney == null) { helper.fail("The oven or the chimney core was not created"); return; }

        // Oven east port (3, 2, 2) and chimney west port (5, 2, 2) share the duct at (4, 2, 2).
        BlockPos ductPos = new BlockPos(4, 2, 2);
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        if (duct == null) { helper.fail("Missing the smoke duct"); return; }
        duct.setFluidType(HbmFluids.SMOKE);
        oven.smoke.setFill(50);

        oven.tick();
        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        oven.tick();
        FluidNodespace.tick(helper.getLevel());
        if (oven.smoke.getFill() != 0) {
            helper.fail("The oven kept " + oven.smoke.getFill() + " mB of smoke"); return;
        }
        if (Math.abs(pollution(helper, BRICK_CORE, PollutionType.SOOT) - 0.12F) > 1.0E-4F) {
            helper.fail("The oven smoke did not reach the chimney at 0.25: "
                    + pollution(helper, BRICK_CORE, PollutionType.SOOT)); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "utilmachines_layout")
    public static void frackingTowerTakesPowerThroughItsCorePort(GameTestHelper helper) {
        UniNodespace.clearAll();
        FrackingTowerEntity tower = buildTower(helper, TOWER_CORE);
        if (tower == null) { helper.fail("The fracking tower core was not created"); return; }

        BlockPos cablePos = TOWER_CORE.offset(-1, 0, 0);
        BlockPos providerPos = TOWER_CORE.offset(-2, 0, 0);
        helper.setBlock(cablePos, EnergyRegistration.RED_CABLE.get());
        helper.setBlock(providerPos, EnergyRegistration.POWER_TEST_PROVIDER.get());
        CableEntity cable = (CableEntity) helper.getBlockEntity(cablePos);
        PowerTestContent.ProviderEntity provider = (PowerTestContent.ProviderEntity) helper.getBlockEntity(providerPos);
        if (cable == null || provider == null) { helper.fail("Missing the cable or the power provider"); return; }
        provider.power = 1_000L;
        tower.power = 0L;

        tower.tick();
        cable.tick(helper.getLevel());
        UniNodespace.tick(helper.getLevel());
        tower.tick();
        UniNodespace.tick(helper.getLevel());
        if (tower.power != 1_000L || provider.power != 0L) {
            helper.fail("Power did not flow into the tower core: tower=" + tower.power + " provider=" + provider.power); return;
        }
        if (cable.getNode() == null || cable.getNode().net.receiverCount() != 1) {
            helper.fail("The core port did not subscribe the tower as exactly one receiver"); return;
        }
        UniNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "utilmachines_layout")
    public static void frackingTowerSendsOilThroughItsCorePort(GameTestHelper helper) {
        FluidNodespace.clearAll();
        FrackingTowerEntity tower = buildTower(helper, TOWER_CORE);
        if (tower == null) { helper.fail("The fracking tower core was not created"); return; }

        BlockPos ductPos = TOWER_CORE.offset(1, 0, 0);
        BlockPos receiverPos = TOWER_CORE.offset(2, 0, 0);
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(receiverPos, FluidRegistration.FLUID_TEST_RECEIVER.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        FluidTestContent.ReceiverEntity receiver = (FluidTestContent.ReceiverEntity) helper.getBlockEntity(receiverPos);
        if (duct == null || receiver == null) { helper.fail("Missing the oil duct or receiver"); return; }
        duct.setFluidType(HbmFluids.OIL);
        receiver.tank.setTankType(HbmFluids.OIL);
        tower.tanks[0].setFill(4_000);

        tower.tick();
        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        tower.tick();
        FluidNodespace.tick(helper.getLevel());
        if (receiver.tank.getFill() != 1_000 || tower.tanks[0].getFill() != 3_000) {
            helper.fail("OIL did not flow out of the core port: receiver " + receiver.tank.getFill()
                    + " tower " + tower.tanks[0].getFill()); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    /// HELPERS ///

    private static CombinationOvenEntity buildOven(GameTestHelper helper, BlockPos core) {
        return build(helper, core, UtilMachinesRegistration.FURNACE_COMBINATION.get(), CombinationOvenEntity.class);
    }

    private static FrackingTowerEntity buildTower(GameTestHelper helper, BlockPos core) {
        return build(helper, core, UtilMachinesRegistration.MACHINE_FRACKING_TOWER.get(), FrackingTowerEntity.class);
    }

    private static ChimneyBrickEntity buildBrickChimney(GameTestHelper helper, BlockPos core) {
        return build(helper, core, UtilMachinesRegistration.CHIMNEY_BRICK.get(), ChimneyBrickEntity.class);
    }

    private static ChimneyIndustrialEntity buildIndustrialChimney(GameTestHelper helper, BlockPos core) {
        return build(helper, core, UtilMachinesRegistration.CHIMNEY_INDUSTRIAL.get(), ChimneyIndustrialEntity.class);
    }

    private static <T extends BlockEntity> T build(GameTestHelper helper, BlockPos core, Block block, Class<T> type) {
        BlockPos anchor = core.relative(FACING, ((UtilMachineBlock) block).shape().offset());
        BlockState state = block.defaultBlockState().setValue(UtilMachineBlock.FACING, FACING);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((UtilMachineBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        BlockEntity entity = helper.getLevel().getBlockEntity(helper.absolutePos(core));
        return type.isInstance(entity) ? type.cast(entity) : null;
    }

    private static void expectId(GameTestHelper helper, Block block, String id) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(block);
        if (key == null || !key.equals(UtilMachinesRegistration.id(id))) {
            helper.fail("Block " + id + " is registered as " + key);
        }
    }

    private static void expectItemId(GameTestHelper helper, Item item, String id) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
        if (key == null || !key.equals(UtilMachinesRegistration.id(id))) {
            helper.fail("Item " + id + " is registered as " + key);
        }
    }

    private static void expectBlockValues(GameTestHelper helper, Block block, float hardness, float resistance) {
        if (block.defaultDestroyTime() != hardness || block.getExplosionResistance() != resistance) {
            helper.fail(block + " does not keep the original hardness/resistance " + hardness + "/" + resistance); return;
        }
        if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail(block + " is not in the pickaxe tag"); return;
        }
    }

    private static Item missingItem(String name) {
        Item item = MissingItemsRegistration.item(name);
        if (item == null) throw new IllegalStateException("Missing test item " + name);
        return item;
    }

        private static void expectRecipe(GameTestHelper helper, ItemStack input, Item output,
            HbmFluid fluid, int amount) {
        expectRecipe(helper, input, output, fluid, amount, 1);
    }

    private static void expectRecipe(GameTestHelper helper, ItemStack input, Item output,
            HbmFluid fluid, int amount, int count) {
        CombinationRecipe recipe = CombinationRecipes.find(input);
        if (recipe == null) { helper.fail("No combination recipe for " + input); return; }
        if (!recipe.output().is(output) || recipe.output().getCount() != count) {
            helper.fail("Wrong combination item output for " + input + ": " + recipe.output()); return;
        }
        if (recipe.fluid() != fluid || recipe.fluidAmount() != amount) {
            helper.fail("Wrong combination fluid output for " + input + ": " + recipe.fluid() + " " + recipe.fluidAmount()); return;
        }
    }

    private static void expectItemOnly(GameTestHelper helper, ItemStack input, Item output) {
        CombinationRecipe recipe = CombinationRecipes.find(input);
        if (recipe == null || !recipe.output().is(output) || recipe.hasFluid()) {
            helper.fail("Wrong item-only combination recipe for " + input); return;
        }
    }

    private static void expectFluidOnly(GameTestHelper helper, ItemStack input, HbmFluid fluid, int amount) {
        CombinationRecipe recipe = CombinationRecipes.find(input);
        if (recipe == null || recipe.hasOutput() || recipe.fluid() != fluid || recipe.fluidAmount() != amount) {
            helper.fail("Wrong fluid-only combination recipe for " + input); return;
        }
    }

    private static float pollution(GameTestHelper helper, BlockPos relative, PollutionType type) {
        BlockPos pos = helper.absolutePos(relative);
        return PollutionHandler.getPollution(helper.getLevel(), pos.getX(), pos.getY(), pos.getZ(), type);
    }
}
