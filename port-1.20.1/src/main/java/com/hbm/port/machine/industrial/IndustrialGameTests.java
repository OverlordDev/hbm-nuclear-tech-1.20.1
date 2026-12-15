package com.hbm.port.machine.industrial;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.energy.CableEntity;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.energy.PowerTestContent;
import com.hbm.port.energy.UniNodespace;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.machine.firebox.FireboxEntity;
import com.hbm.port.machine.firebox.FireboxRegistration;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import java.util.Arrays;
import java.util.function.UnaryOperator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the industrial boiler, the industrial generator memorial and the hydrotreater:
 * the original block properties, the exact heat/tank/power values, the water-to-steam and
 * oil-to-hot-oil conversions, the eight hydrotreating recipes and one full operation, every stop
 * condition, both NBT key sets, the multiblock footprints/ports and the 11-slot menu.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class IndustrialGameTests {
    private static final Direction FACING = Direction.NORTH;
    private static final BlockPos CORE = new BlockPos(8, 6, 8);

    @GameTest(template = "oil_layout")
    public static void blocksKeepOriginalPropertiesAndLoot(GameTestHelper helper) {
        Block[] machines = {IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER, IndustrialRegistration.MACHINE_INDUSTRIAL_GENERATOR,
                IndustrialRegistration.MACHINE_HYDROTREATER};
        Block[] parts = {IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER_PART, IndustrialRegistration.MACHINE_HYDROTREATER_PART};
        String[] names = {"machine_industrial_boiler", "machine_industrial_generator", "machine_hydrotreater",
                "machine_industrial_boiler_part", "machine_hydrotreater_part"};

        for (Block machine : machines) {
            if (machine.defaultDestroyTime() != 5.0F || machine.getExplosionResistance() != 10.0F) {
                helper.fail(machine.getDescriptionId() + " does not keep the original 5/10 strength"); return;
            }
            if (!machine.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail(machine.getDescriptionId() + " is not in the pickaxe tag"); return;
            }
        }
        for (Block part : parts) {
            if (part.defaultDestroyTime() != 5.0F || part.getExplosionResistance() != 10.0F) {
                helper.fail(part.getDescriptionId() + " does not keep the original 5/10 strength"); return;
            }
            if (!part.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail(part.getDescriptionId() + " is not in the pickaxe tag"); return;
            }
            if (!part.getLootTable().equals(BuiltInLootTables.EMPTY)) {
                helper.fail(part.getDescriptionId() + " carries a loot table"); return;
            }
        }

        for (int i = 0; i < machines.length; i++) {
            if (!BuiltInRegistries.BLOCK.getKey(machines[i]).equals(new ResourceLocation(HbmPort.MOD_ID, names[i]))) {
                helper.fail("Block id " + names[i] + " is not registered"); return;
            }
            if (!machines[i].getDescriptionId().equals("block.hbm." + names[i])) {
                helper.fail(names[i] + " does not use the block.hbm." + names[i] + " key"); return;
            }
        }

        ServerLevel level = helper.getLevel();
        for (int i = 0; i < machines.length; i++) {
            BlockPos pos = helper.absolutePos(new BlockPos(1 + i, 1, 1));
            helper.setBlock(new BlockPos(1 + i, 1, 1), machines[i]);
            List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, null);
            if (drops.size() != 1 || !drops.get(0).is(machines[i].asItem())) {
                helper.fail(names[i] + " does not drop itself exactly once"); return;
            }
        }

        if (IndustrialRegistration.catalyticConverter().getMaxStackSize() != 1) {
            helper.fail("The catalytic converter is not stack size 1"); return;
        }
        if (!IndustrialRegistration.catalyticConverter().getDescriptionId().equals("item.hbm.catalytic_converter")) {
            helper.fail("The catalytic converter does not use item.hbm.catalytic_converter"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void registrationsUseOriginalIds(GameTestHelper helper) {
        String[] blockIds = {"machine_industrial_boiler", "machine_industrial_boiler_part", "machine_industrial_generator",
                "machine_hydrotreater", "machine_hydrotreater_part"};
        Block[] blocks = {IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER, IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER_PART,
                IndustrialRegistration.MACHINE_INDUSTRIAL_GENERATOR, IndustrialRegistration.MACHINE_HYDROTREATER,
                IndustrialRegistration.MACHINE_HYDROTREATER_PART};
        for (int i = 0; i < blocks.length; i++) {
            if (!BuiltInRegistries.BLOCK.getKey(blocks[i]).equals(new ResourceLocation(HbmPort.MOD_ID, blockIds[i]))) {
                helper.fail("Missing block id hbm:" + blockIds[i]); return;
            }
        }
        String[] itemIds = {"machine_industrial_boiler", "machine_industrial_generator", "machine_hydrotreater", "catalytic_converter"};
        for (String id : itemIds) {
            if (!BuiltInRegistries.ITEM.containsKey(new ResourceLocation(HbmPort.MOD_ID, id))) {
                helper.fail("Missing item id hbm:" + id); return;
            }
        }
        String[] typeIds = {"machine_industrial_boiler", "machine_industrial_boiler_port", "machine_industrial_generator",
                "machine_hydrotreater", "machine_hydrotreater_port"};
        if (!BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER_ENTITY)
                .equals(new ResourceLocation(HbmPort.MOD_ID, typeIds[0]))
                || !BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER_PORT_ENTITY)
                .equals(new ResourceLocation(HbmPort.MOD_ID, typeIds[1]))
                || !BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(IndustrialRegistration.MACHINE_INDUSTRIAL_GENERATOR_ENTITY)
                .equals(new ResourceLocation(HbmPort.MOD_ID, typeIds[2]))
                || !BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(IndustrialRegistration.MACHINE_HYDROTREATER_ENTITY)
                .equals(new ResourceLocation(HbmPort.MOD_ID, typeIds[3]))
                || !BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(IndustrialRegistration.MACHINE_HYDROTREATER_PORT_ENTITY)
                .equals(new ResourceLocation(HbmPort.MOD_ID, typeIds[4]))) {
            helper.fail("A block entity type does not use the original id"); return;
        }
        if (!BuiltInRegistries.MENU.getKey(IndustrialRegistration.MACHINE_HYDROTREATER_MENU)
                .equals(new ResourceLocation(HbmPort.MOD_ID, "hydrotreater"))) {
            helper.fail("The hydrotreater menu is not registered as hbm:hydrotreater"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void industrialBoilerKeepsOriginalValues(GameTestHelper helper) {
        if (IndustrialBoilerEntity.MAX_HEAT != 12_800_000 || Double.compare(IndustrialBoilerEntity.DIFFUSION, 0.1D) != 0) {
            helper.fail("The industrial boiler does not keep maxHeat 12,800,000 / diffusion 0.1"); return;
        }
        if (IndustrialBoilerEntity.WATER_CAPACITY != 64_000 || IndustrialBoilerEntity.STEAM_CAPACITY != 6_400_000) {
            helper.fail("The industrial boiler tank sizes are not 64,000 / 6,400,000"); return;
        }
        if (!Arrays.equals(IndustrialBoilerLayout.DIMENSIONS, new int[]{4, 0, 1, 1, 1, 1}) || IndustrialBoilerLayout.OFFSET != 1) {
            helper.fail("The industrial boiler dimensions or offset differ from the original"); return;
        }
        if (IndustrialBoilerLayout.occupiedPositions(CORE).size() != 45 || IndustrialBoilerLayout.VOLUME != 45) {
            helper.fail("The industrial boiler footprint is not 45 cells"); return;
        }
        List<IndustrialBoilerLayout.Port> ports = IndustrialBoilerLayout.ports(CORE);
        if (!ports.get(0).equals(new IndustrialBoilerLayout.Port(CORE.offset(1, 0, 0), Direction.EAST))
                || !ports.get(1).equals(new IndustrialBoilerLayout.Port(CORE.offset(-1, 0, 0), Direction.WEST))
                || !ports.get(2).equals(new IndustrialBoilerLayout.Port(CORE.offset(0, 0, -1), Direction.NORTH))
                || !ports.get(3).equals(new IndustrialBoilerLayout.Port(CORE.offset(0, 0, 1), Direction.SOUTH))
                || !ports.get(4).equals(new IndustrialBoilerLayout.Port(CORE.above(4), Direction.UP))) {
            helper.fail("The five port definitions differ from TileEntityHeatBoilerIndustrial.getPorts()"); return;
        }

        IndustrialBoilerEntity boiler = new IndustrialBoilerEntity(BlockPos.ZERO,
                IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER.defaultBlockState());
        if (boiler.tanks[0].getTankType() != HbmFluids.WATER || boiler.tanks[0].getMaxFill() != 64_000
                || boiler.tanks[1].getTankType() != HbmFluids.STEAM || boiler.tanks[1].getMaxFill() != 6_400_000) {
            helper.fail("The constructed boiler tanks differ from the original WATER/STEAM pair"); return;
        }
        if (!IndustrialBoilerEntity.isBoilable(HbmFluids.WATER) || !IndustrialBoilerEntity.isBoilable(HbmFluids.OIL)
                || IndustrialBoilerEntity.isBoilable(HbmFluids.NONE) || IndustrialBoilerEntity.isBoilable(HbmFluids.STEAM)) {
            helper.fail("The boiler BOILER-efficiency filter accepts the wrong fluids"); return;
        }
        if (!boiler.setBoilerType(HbmFluids.OIL) || boiler.tanks[0].getTankType() != HbmFluids.OIL) {
            helper.fail("The boiler did not accept OIL, which the original heats into HOTOIL"); return;
        }
        if (boiler.setBoilerType(HbmFluids.STEAM) || boiler.tanks[0].getTankType() != HbmFluids.OIL) {
            helper.fail("The boiler accepted a fluid without a boiler heating step"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void industrialBoilerBuildsAndDismantles(GameTestHelper helper) {
        IndustrialBoilerEntity boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Industrial boiler core was not created"); return; }

        int portEntities = 0;
        for (BlockPos pos : IndustrialBoilerLayout.occupiedPositions(CORE)) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER)) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER_PART)) { helper.fail("Part block missing at " + pos); return; }
            if (!IndustrialBoilerPartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean shouldBePort = IndustrialBoilerLayout.isPortOffset(pos.getX() - CORE.getX() + 1, pos.getY() - CORE.getY(),
                    pos.getZ() - CORE.getZ() + 1);
            if (state.getValue(IndustrialBoilerPartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort) {
                portEntities++;
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof IndustrialBoilerPortEntity port)
                        || port.getFluidCore() != boiler) {
                    helper.fail("Port part at " + pos + " does not resolve to the boiler core"); return;
                }
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port part at " + pos + " carries a block entity"); return;
            }
        }
        if (portEntities != 5) { helper.fail("The boiler has " + portEntities + " port proxies instead of 5"); return; }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.above()), false);
        for (BlockPos pos : IndustrialBoilerLayout.occupiedPositions(CORE)) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void industrialBoilerConvertsWaterToSteam(GameTestHelper helper) {
        IndustrialBoilerEntity boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Industrial boiler core was not created"); return; }

        boiler.tanks[0].setTankType(HbmFluids.WATER);
        boiler.tanks[0].setFill(1_000);
        boiler.tanks[1].setFill(0);
        // One tick of decay (max(heat/1000,1) = 1) runs before conversion.
        boiler.heat = 401;
        boiler.tick();
        if (boiler.tanks[0].getFill() != 998 || boiler.tanks[1].getFill() != 200 || boiler.heat != 0 || !boiler.isOn) {
            helper.fail("400 TU did not run two 1 mB -> 100 mB operations: water=" + boiler.tanks[0].getFill()
                    + " steam=" + boiler.tanks[1].getFill() + " heat=" + boiler.heat); return;
        }

        boiler.heat = IndustrialBoilerEntity.MAX_HEAT;
        boiler.tick();
        if (boiler.tanks[0].getFill() != 0 || boiler.tanks[1].getFill() != 100_000 || boiler.heat != 12_587_600) {
            helper.fail("The remaining 998 mB did not convert at 200 TU/mB: water=" + boiler.tanks[0].getFill()
                    + " steam=" + boiler.tanks[1].getFill() + " heat=" + boiler.heat); return;
        }
        if (boiler.tanks[1].getTankType() != HbmFluids.STEAM || boiler.tanks[1].getMaxFill() != 6_400_000) {
            helper.fail("The steam tank was not derived from water's first heating step"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void industrialBoilerHeatsOilIntoHotOil(GameTestHelper helper) {
        IndustrialBoilerEntity boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Industrial boiler core was not created"); return; }

        boiler.tanks[0].setTankType(HbmFluids.OIL);
        boiler.tanks[0].setFill(1);
        boiler.heat = 11;
        boiler.tick();
        if (boiler.tanks[0].getFill() != 0 || boiler.tanks[1].getTankType() != HbmFluids.HOTOIL
                || boiler.tanks[1].getFill() != 1 || boiler.tanks[1].getMaxFill() != 64_000 || boiler.heat != 0) {
            helper.fail("OIL did not heat into HOTOIL at 10 TU per mB: " + boiler.tanks[1].getTankType().getName()
                    + "/" + boiler.tanks[1].getFill() + " heat=" + boiler.heat); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void industrialBoilerPullsHeatFromSourceBelow(GameTestHelper helper) {
        IndustrialBoilerEntity boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Industrial boiler core was not created"); return; }
        helper.setBlock(CORE.below(), FireboxRegistration.FIREBOX.get());
        BlockEntity blockEntity = helper.getBlockEntity(CORE.below());
        if (!(blockEntity instanceof FireboxEntity source)) { helper.fail("Missing heat source block entity"); return; }

        // ceil((10,000 - 0) * 0.1) = 1,000.
        source.heatEnergy = 10_000;
        boiler.heat = 0;
        boiler.tick();
        if (boiler.heat != 1_000 || source.getHeatStored() != 9_000) {
            helper.fail("0.1 diffusion did not pull 1,000 TU: boiler=" + boiler.heat + " source=" + source.getHeatStored()); return;
        }

        // The pull is capped at the remaining 5 TU of the 12,800,000 buffer.
        source.heatEnergy = IndustrialBoilerEntity.MAX_HEAT + 1_000;
        boiler.heat = IndustrialBoilerEntity.MAX_HEAT - 5;
        boiler.tick();
        if (boiler.heat != IndustrialBoilerEntity.MAX_HEAT || source.getHeatStored() != IndustrialBoilerEntity.MAX_HEAT + 995) {
            helper.fail("The heat pull was not capped at maxHeat: boiler=" + boiler.heat + " source=" + source.getHeatStored()); return;
        }

        // No source at all: max(heat/1000, 1) decay.
        helper.getLevel().removeBlock(helper.absolutePos(CORE.below()), false);
        boiler.heat = 5_000;
        boiler.tick();
        if (boiler.heat != 4_995) { helper.fail("A boiler without a source did not decay by heat/1000: " + boiler.heat); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void industrialBoilerNbtKeepsOriginalKeys(GameTestHelper helper) {
        IndustrialBoilerEntity boiler = new IndustrialBoilerEntity(BlockPos.ZERO,
                IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER.defaultBlockState());
        boiler.heat = 123_456;
        boiler.tanks[0].setFill(12_345);
        boiler.tanks[1].setFill(2_345_678);

        CompoundTag saved = boiler.saveWithFullMetadata();
        if (saved.getInt("heat") != 123_456 || saved.getInt("water") != 12_345 || saved.getInt("water_max") != 64_000
                || saved.getInt("water_type") != HbmFluids.WATER.getId() || saved.getInt("steam") != 2_345_678
                || saved.getInt("steam_max") != 6_400_000 || saved.getInt("steam_type") != HbmFluids.STEAM.getId()) {
            helper.fail("The industrial boiler NBT does not use the original water/steam/heat keys"); return;
        }

        IndustrialBoilerEntity loaded = new IndustrialBoilerEntity(BlockPos.ZERO,
                IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER.defaultBlockState());
        loaded.load(saved);
        if (loaded.heat != 123_456 || loaded.tanks[0].getFill() != 12_345 || loaded.tanks[1].getFill() != 2_345_678
                || loaded.tanks[0].getMaxFill() != 64_000 || loaded.tanks[1].getMaxFill() != 6_400_000) {
            helper.fail("The industrial boiler did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void industrialGeneratorKeepsMemorialBehaviour(GameTestHelper helper) {
        Block generator = IndustrialRegistration.MACHINE_INDUSTRIAL_GENERATOR;
        if (generator.defaultDestroyTime() != 5.0F || generator.getExplosionResistance() != 10.0F) {
            helper.fail("The industrial generator does not keep the original 5/10 strength"); return;
        }
        if (!IndustrialRegistration.MACHINE_INDUSTRIAL_GENERATOR_ENTITY.isValid(generator.defaultBlockState())) {
            helper.fail("The generator block is not bound to its block entity type"); return;
        }

        IndustrialGeneratorEntity entity = new IndustrialGeneratorEntity(BlockPos.ZERO, generator.defaultBlockState());
        if (entity.getContainerSize() != 21 || !entity.getDisplayName().getString().equals("container.hbm.iGenerator")) {
            helper.fail("The generator does not keep its 21 slots and container.iGenerator name"); return;
        }
        if (entity instanceof com.hbm.port.api.energy.IEnergyHandler || entity instanceof net.minecraft.world.MenuProvider) {
            helper.fail("The generator exposes an energy handler or a menu, which the original does not"); return;
        }
        entity.setItem(3, new ItemStack(Items.REDSTONE, 7));
        for (int tick = 0; tick < 100; tick++) entity.tick();
        if (entity.getItem(3).getCount() != 7) { helper.fail("The generator consumed its inventory"); return; }

        CompoundTag saved = entity.saveWithFullMetadata();
        if (!saved.contains("Items")) { helper.fail("The generator did not save its inventory"); return; }
        IndustrialGeneratorEntity loaded = new IndustrialGeneratorEntity(BlockPos.ZERO, generator.defaultBlockState());
        loaded.load(saved);
        if (!loaded.getItem(3).is(Items.REDSTONE) || loaded.getItem(3).getCount() != 7) {
            helper.fail("The generator inventory did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hydrotreaterKeepsOriginalValuesAndRecipes(GameTestHelper helper) {
        if (HydrotreaterEntity.MAX_POWER != 1_000_000L || HydrotreaterEntity.POWER_PER_OPERATION != 20_000
                || HydrotreaterEntity.INPUT_PER_OPERATION != 100 || HydrotreaterEntity.INVENTORY_SIZE != 11) {
            helper.fail("The hydrotreater power/operation/inventory values differ from the original"); return;
        }
        HydrotreaterEntity hydrotreater = new HydrotreaterEntity(BlockPos.ZERO,
                IndustrialRegistration.MACHINE_HYDROTREATER.defaultBlockState());
        if (hydrotreater.tanks[0].getMaxFill() != 64_000 || hydrotreater.tanks[1].getMaxFill() != 64_000
                || hydrotreater.tanks[2].getMaxFill() != 24_000 || hydrotreater.tanks[3].getMaxFill() != 24_000) {
            helper.fail("The hydrotreater tank sizes are not 64,000/64,000/24,000/24,000"); return;
        }
        if (hydrotreater.tanks[1].getPressure() != 1 || hydrotreater.tanks[0].getTankType() != HbmFluids.OIL
                || hydrotreater.tanks[2].getTankType() != HbmFluids.OIL_DS || hydrotreater.tanks[3].getTankType() != HbmFluids.SOURGAS) {
            helper.fail("The hydrotreater tank types/pressure differ from the original"); return;
        }
        if (!Arrays.equals(HydrotreaterLayout.DIMENSIONS, new int[]{6, 0, 1, 1, 1, 1}) || HydrotreaterLayout.OFFSET != 1
                || HydrotreaterLayout.VOLUME != 63 || HydrotreaterLayout.occupiedPositions(CORE).size() != 63) {
            helper.fail("The hydrotreater dimensions/footprint differ from the original"); return;
        }
        if (HydrotreaterLayout.ports(CORE).size() != 8 || HydrotreaterLayout.portPositions(CORE).size() != 4) {
            helper.fail("The hydrotreater ports do not match TilePortShapes.refinery"); return;
        }

        if (HydrotreatingRecipes.size() != 8) { helper.fail("The hydrotreating table has " + HydrotreatingRecipes.size() + " entries"); return; }
        expectRecipe(helper, HbmFluids.OIL, 5, HbmFluids.OIL_DS, 90, HbmFluids.SOURGAS, 15);
        expectRecipe(helper, HbmFluids.CRACKOIL, 5, HbmFluids.CRACKOIL_DS, 90, HbmFluids.SOURGAS, 15);
        expectRecipe(helper, HbmFluids.GAS, 5, HbmFluids.PETROLEUM, 80, HbmFluids.SOURGAS, 15);
        expectRecipe(helper, HbmFluids.DIESEL_CRACK, 10, HbmFluids.DIESEL, 80, HbmFluids.SOURGAS, 30);
        expectRecipe(helper, HbmFluids.DIESEL_CRACK_REFORM, 10, HbmFluids.DIESEL_REFORM, 80, HbmFluids.SOURGAS, 30);
        expectRecipe(helper, HbmFluids.COALOIL, 10, HbmFluids.COALGAS, 80, HbmFluids.SOURGAS, 15);
        expectRecipe(helper, HbmFluids.FLUE, 10, HbmFluids.CARBONDIOXIDE, 50, HbmFluids.SOURGAS, 30);
        expectRecipe(helper, HbmFluids.CARBONDIOXIDE, 10, HbmFluids.SPENTSTEAM, 50, HbmFluids.PETROLEUM, 25);
        if (HydrotreatingRecipes.getOutput(HbmFluids.WATER) != null) {
            helper.fail("A hydrotreating recipe was invented for WATER"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void hydrotreaterBuildsAndDismantles(GameTestHelper helper) {
        HydrotreaterEntity hydrotreater = buildHydrotreater(helper, CORE, FACING);
        if (hydrotreater == null) { helper.fail("Hydrotreater core was not created"); return; }

        int portEntities = 0;
        for (BlockPos pos : HydrotreaterLayout.occupiedPositions(CORE)) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(IndustrialRegistration.MACHINE_HYDROTREATER)) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(IndustrialRegistration.MACHINE_HYDROTREATER_PART)) { helper.fail("Part block missing at " + pos); return; }
            if (!HydrotreaterPartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean shouldBePort = HydrotreaterLayout.isPortOffset(pos.getX() - CORE.getX() + 1, pos.getY() - CORE.getY(),
                    pos.getZ() - CORE.getZ() + 1);
            if (state.getValue(HydrotreaterPartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort) {
                portEntities++;
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof HydrotreaterPortEntity port)
                        || port.getFluidCore() != hydrotreater || port.getEnergyHandler() != hydrotreater) {
                    helper.fail("Port part at " + pos + " does not resolve to the hydrotreater core"); return;
                }
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port part at " + pos + " carries a block entity"); return;
            }
        }
        if (portEntities != 4) { helper.fail("The hydrotreater has " + portEntities + " port proxies instead of 4"); return; }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.above()), false);
        for (BlockPos pos : HydrotreaterLayout.occupiedPositions(CORE)) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void hydrotreaterRunsOneRecipe(GameTestHelper helper) {
        if (helper.getLevel().getGameTime() % 2 != 0) {
            helper.runAfterDelay(1, () -> hydrotreaterRunsOneRecipe(helper));
            return;
        }
        HydrotreaterEntity hydrotreater = buildHydrotreater(helper, CORE, FACING);
        if (hydrotreater == null) { helper.fail("Hydrotreater core was not created"); return; }

        hydrotreater.tanks[0].setTankType(HbmFluids.OIL);
        hydrotreater.tanks[0].setFill(1_000);
        hydrotreater.tanks[1].setFill(5);
        hydrotreater.power = HydrotreaterEntity.POWER_PER_OPERATION;
        hydrotreater.setItem(HydrotreaterEntity.SLOT_CATALYST, new ItemStack(IndustrialRegistration.catalyticConverter()));

        tickOnReformTick(helper, hydrotreater);
        if (hydrotreater.tanks[0].getFill() != 900 || hydrotreater.tanks[1].getFill() != 0
                || hydrotreater.tanks[2].getFill() != 90 || hydrotreater.tanks[3].getFill() != 15
                || hydrotreater.power != 0 || !hydrotreater.isOn) {
            helper.fail("One OIL operation was not 100 mB + 5 H2 -> 90 OIL_DS + 15 SOURGAS for 20,000 HE: "
                    + hydrotreater.tanks[0].getFill() + "/" + hydrotreater.tanks[1].getFill() + "/"
                    + hydrotreater.tanks[2].getFill() + "/" + hydrotreater.tanks[3].getFill()
                    + " power=" + hydrotreater.power); return;
        }
        if (hydrotreater.tanks[1].getTankType() != HbmFluids.HYDROGEN || hydrotreater.tanks[1].getPressure() != 1
                || hydrotreater.tanks[2].getTankType() != HbmFluids.OIL_DS || hydrotreater.tanks[3].getTankType() != HbmFluids.SOURGAS) {
            helper.fail("The hydrotreater did not retype its hydrogen/output tanks"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void hydrotreaterStopsWithoutCatalystInputPowerOrSpace(GameTestHelper helper) {
        if (helper.getLevel().getGameTime() % 2 != 0) {
            helper.runAfterDelay(1, () -> hydrotreaterStopsWithoutCatalystInputPowerOrSpace(helper));
            return;
        }
        HydrotreaterEntity hydrotreater = buildHydrotreater(helper, CORE, FACING);
        if (hydrotreater == null) { helper.fail("Hydrotreater core was not created"); return; }

        hydrotreater.tanks[0].setTankType(HbmFluids.OIL);
        hydrotreater.tanks[0].setFill(1_000);
        hydrotreater.tanks[1].setFill(5);
        hydrotreater.power = HydrotreaterEntity.POWER_PER_OPERATION;

        // No catalyst: the outputs are still retyped, but nothing is consumed.
        tickOnReformTick(helper, hydrotreater);
        if (hydrotreater.tanks[0].getFill() != 1_000 || hydrotreater.tanks[2].getFill() != 0
                || hydrotreater.tanks[2].getTankType() != HbmFluids.OIL_DS || hydrotreater.power != 20_000L) {
            helper.fail("The hydrotreater ran without the catalytic converter"); return;
        }

        // Catalyst, but only 99 mB input.
        hydrotreater.setItem(HydrotreaterEntity.SLOT_CATALYST, new ItemStack(IndustrialRegistration.catalyticConverter()));
        hydrotreater.tanks[0].setFill(99);
        tickOnReformTick(helper, hydrotreater);
        if (hydrotreater.tanks[0].getFill() != 99 || hydrotreater.tanks[2].getFill() != 0) {
            helper.fail("99 mB was enough for a hydrotreating operation"); return;
        }

        // Exactly 100 mB input, but 19,999 HE.
        hydrotreater.tanks[0].setFill(100);
        hydrotreater.power = HydrotreaterEntity.POWER_PER_OPERATION - 1;
        tickOnReformTick(helper, hydrotreater);
        if (hydrotreater.tanks[0].getFill() != 100 || hydrotreater.tanks[2].getFill() != 0) {
            helper.fail("A hydrotreater under 20,000 HE ran anyway"); return;
        }

        // Full output tank.
        hydrotreater.power = HydrotreaterEntity.POWER_PER_OPERATION;
        hydrotreater.tanks[2].setTankType(HbmFluids.OIL_DS);
        hydrotreater.tanks[2].setFill(24_000);
        tickOnReformTick(helper, hydrotreater);
        if (hydrotreater.tanks[0].getFill() != 100 || hydrotreater.tanks[2].getFill() != 24_000) {
            helper.fail("A full OIL_DS tank did not stop the operation"); return;
        }

        // No input at all.
        hydrotreater.tanks[2].setFill(0);
        hydrotreater.tanks[0].setFill(0);
        tickOnReformTick(helper, hydrotreater);
        if (hydrotreater.tanks[2].getFill() != 0 || hydrotreater.tanks[3].getFill() != 0
                || hydrotreater.power != 20_000L) {
            helper.fail("An empty input tank still produced outputs or consumed power"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hydrotreaterNbtKeepsOriginalKeys(GameTestHelper helper) {
        HydrotreaterEntity hydrotreater = new HydrotreaterEntity(BlockPos.ZERO,
                IndustrialRegistration.MACHINE_HYDROTREATER.defaultBlockState());
        hydrotreater.power = 987_654L;
        hydrotreater.tanks[0].setFill(12_345);
        hydrotreater.tanks[1].setFill(6_789);
        hydrotreater.tanks[2].setFill(2_222);
        hydrotreater.tanks[3].setFill(3_333);
        hydrotreater.setItem(HydrotreaterEntity.SLOT_CATALYST, new ItemStack(IndustrialRegistration.catalyticConverter()));

        CompoundTag saved = hydrotreater.saveWithFullMetadata();
        if (saved.getLong("power") != 987_654L || saved.getInt("t0") != 12_345 || saved.getInt("t1") != 6_789
                || saved.getInt("t2") != 2_222 || saved.getInt("t3") != 3_333) {
            helper.fail("The hydrotreater NBT does not use the original power/t0..t3 keys"); return;
        }
        String[] prefixes = {"t0", "t1", "t2", "t3"};
        int[] max = {64_000, 64_000, 24_000, 24_000};
        for (int i = 0; i < prefixes.length; i++) {
            if (saved.getInt(prefixes[i] + "_max") != max[i]) {
                helper.fail("Tank " + i + " does not keep its original capacity in NBT"); return;
            }
        }

        HydrotreaterEntity loaded = new HydrotreaterEntity(BlockPos.ZERO,
                IndustrialRegistration.MACHINE_HYDROTREATER.defaultBlockState());
        loaded.load(saved);
        if (loaded.power != 987_654L || loaded.tanks[0].getFill() != 12_345 || loaded.tanks[1].getFill() != 6_789
                || loaded.tanks[2].getFill() != 2_222 || loaded.tanks[3].getFill() != 3_333
                || loaded.tanks[1].getPressure() != 1
                || !loaded.getItem(HydrotreaterEntity.SLOT_CATALYST).is(IndustrialRegistration.catalyticConverter())) {
            helper.fail("The hydrotreater did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hydrotreaterMenuKeepsOriginalSlotsAndValues(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        HydrotreaterEntity hydrotreater = new HydrotreaterEntity(BlockPos.ZERO,
                IndustrialRegistration.MACHINE_HYDROTREATER.defaultBlockState());
        hydrotreater.power = 900_000L;
        hydrotreater.tanks[0].setFill(64_000);
        hydrotreater.tanks[1].setFill(1_234);
        hydrotreater.tanks[2].setFill(23_999);
        hydrotreater.tanks[3].setFill(24_000);
        HydrotreaterMenu menu = (HydrotreaterMenu) hydrotreater.createMenu(0, player.getInventory(), player);

        if (menu.slots.size() != 47) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 47"); return; }
        int[][] expected = {{17, 90}, {35, 90}, {35, 108}, {53, 90}, {53, 108}, {125, 90}, {125, 108},
                {143, 90}, {143, 108}, {17, 108}, {89, 36}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.slots.get(i).x != expected[i][0] || menu.slots.get(i).y != expected[i][1]) {
                helper.fail("Machine slot " + i + " is at " + menu.slots.get(i).x + "/" + menu.slots.get(i).y
                        + " instead of " + expected[i][0] + "/" + expected[i][1]); return;
            }
        }
        for (int slot : new int[]{2, 6, 8}) {
            if (menu.slots.get(slot).mayPlace(new ItemStack(Items.BUCKET))) {
                helper.fail("Take-only slot " + slot + " accepts items"); return;
            }
        }
        for (int slot : new int[]{3, 4}) {
            if (menu.slots.get(slot).isActive() || menu.slots.get(slot).mayPlace(new ItemStack(Items.BUCKET))) {
                helper.fail("Deprecated slot " + slot + " is still interactive"); return;
            }
        }
        for (int slot : new int[]{0, 1, 5, 7, 9, 10}) {
            if (!menu.slots.get(slot).mayPlace(new ItemStack(Items.BUCKET))) {
                helper.fail("Plain slot " + slot + " rejects items"); return;
            }
        }
        if (menu.slots.get(11).x != 8 || menu.slots.get(11).y != 156 || menu.slots.get(38).x != 8 || menu.slots.get(38).y != 214) {
            helper.fail("Player inventory is not at the original 176 x 238 coordinates"); return;
        }
        if (menu.power() != 900_000L || menu.tankFill(0) != 64_000 || menu.tankFill(1) != 1_234
                || menu.tankFill(2) != 23_999 || menu.tankFill(3) != 24_000) {
            helper.fail("Menu split values do not recombine to the original amounts"); return;
        }
        if (menu.tankCapacity(0) != 64_000 || menu.tankCapacity(1) != 64_000 || menu.tankCapacity(2) != 24_000
                || menu.tankCapacity(3) != 24_000 || menu.maxPower() != 1_000_000L) {
            helper.fail("Menu tank capacities differ from the original"); return;
        }

        menu.slots.get(11).set(new ItemStack(IndustrialRegistration.catalyticConverter()));
        menu.quickMoveStack(player, 11);
        if (!menu.slots.get(10).getItem().is(IndustrialRegistration.catalyticConverter())) {
            helper.fail("Shift-clicking the player inventory did not reach the catalyst slot"); return;
        }
        menu.slots.get(12).set(new ItemStack(Items.REDSTONE, 5));
        menu.quickMoveStack(player, 12);
        if (!menu.slots.get(1).getItem().is(Items.REDSTONE) || menu.slots.get(1).getItem().getCount() != 5) {
            helper.fail("Shift-clicking the player inventory did not reach the oil canister slot"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void portSlotsReachTheFluidAndPowerNetworks(GameTestHelper helper) {
        FluidNodespace.clearAll();
        UniNodespace.clearAll();
        HydrotreaterEntity hydrotreater = buildHydrotreater(helper, CORE, FACING);
        if (hydrotreater == null) { helper.fail("Hydrotreater core was not created"); return; }
        hydrotreater.tanks[2].setFill(5_000);

        HydrotreaterLayout.Port port = HydrotreaterLayout.ports(CORE).get(2);
        BlockPos ductPos = port.pos().relative(port.side());
        BlockPos barrelPos = ductPos.relative(port.side());
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(barrelPos, BarrelRegistration.BARREL_STEEL.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        BarrelEntity barrel = (BarrelEntity) helper.getBlockEntity(barrelPos);
        if (duct == null || barrel == null) { helper.fail("Missing oil duct or barrel"); return; }
        duct.setFluidType(HbmFluids.OIL_DS);
        barrel.setTankType(HbmFluids.OIL_DS);
        barrel.tank.setFill(0);

        hydrotreater.tick();
        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        hydrotreater.tick();
        FluidNodespace.tick(helper.getLevel());
        if (barrel.tank.getFill() != 5_000 || hydrotreater.tanks[2].getFill() != 0) {
            helper.fail("OIL_DS did not flow through the port: barrel=" + barrel.tank.getFill()
                    + " hydrotreater=" + hydrotreater.tanks[2].getFill()); return;
        }
        FluidNodespace.clearAll();

        HydrotreaterLayout.Port powerPort = HydrotreaterLayout.ports(CORE).get(0);
        BlockPos cablePos = powerPort.pos().relative(powerPort.side());
        BlockPos sourcePos = cablePos.relative(powerPort.side());
        helper.setBlock(cablePos, EnergyRegistration.RED_CABLE.get());
        helper.setBlock(sourcePos, EnergyRegistration.POWER_TEST_PROVIDER.get());
        CableEntity cable = (CableEntity) helper.getBlockEntity(cablePos);
        PowerTestContent.ProviderEntity source = (PowerTestContent.ProviderEntity) helper.getBlockEntity(sourcePos);
        if (cable == null || source == null) { helper.fail("Missing power cable or source"); return; }
        source.power = 10_000L;
        hydrotreater.power = 0;

        // The cable moves 1,000 HE per pass, like the refinery test's 1,000 HE ceiling.
        for (int pass = 0; pass < 25; pass++) {
            cable.tick(helper.getLevel());
            hydrotreater.tick();
            UniNodespace.tick(helper.getLevel());
        }
        if (hydrotreater.power != 10_000L || source.power != 0L) {
            helper.fail("Power did not flow through the port: hydrotreater=" + hydrotreater.power
                    + " source=" + source.power); return;
        }
        UniNodespace.clearAll();
        helper.succeed();
    }

    private static void expectRecipe(GameTestHelper helper, HbmFluid input, int hydrogen, HbmFluid output1, int amount1,
            HbmFluid output2, int amount2) {
        HydrotreatingRecipes.Recipe recipe = HydrotreatingRecipes.getOutput(input);
        if (recipe == null) { helper.fail("Missing hydrotreating recipe for " + input.getName()); return; }
        if (!HydrotreatingRecipes.has(input) || recipe.hydrogen() != HbmFluids.HYDROGEN || recipe.hydrogenAmount() != hydrogen
                || recipe.hydrogenPressure() != 1 || recipe.output1() != output1 || recipe.output1Amount() != amount1
                || recipe.output2() != output2 || recipe.output2Amount() != amount2) {
            helper.fail("Hydrotreating recipe for " + input.getName() + " differs from the original"); return;
        }
    }

    /** Runs one tick that hits {@code getGameTime() % 2 == 0}, so {@code reform()} is invoked exactly once. */
    private static void tickOnReformTick(GameTestHelper helper, HydrotreaterEntity hydrotreater) {
        helper.assertTrue(helper.getLevel().getGameTime() % 2 == 0, "Expected an even reform tick");
        hydrotreater.tick();
    }

    private static IndustrialBoilerEntity buildBoiler(GameTestHelper helper, BlockPos core, Direction facing) {
        build(helper, IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER, core, facing,
                state -> state.setValue(IndustrialBoilerBlock.FACING, facing));
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof IndustrialBoilerEntity boiler ? boiler : null;
    }

    private static HydrotreaterEntity buildHydrotreater(GameTestHelper helper, BlockPos core, Direction facing) {
        build(helper, IndustrialRegistration.MACHINE_HYDROTREATER, core, facing,
                state -> state.setValue(HydrotreaterBlock.FACING, facing));
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof HydrotreaterEntity hydrotreater ? hydrotreater : null;
    }

    private static void build(GameTestHelper helper, Block machine, BlockPos core, Direction facing,
            UnaryOperator<BlockState> facingSetter) {
        BlockPos anchor = core.relative(facing);
        BlockState state = facingSetter.apply(machine.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        placed.getBlock().setPlacedBy(helper.getLevel(),
                helper.absolutePos(anchor), placed, helper.makeMockPlayer(), ItemStack.EMPTY);
    }
}
