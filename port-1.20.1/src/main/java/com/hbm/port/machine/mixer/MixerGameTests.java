package com.hbm.port.machine.mixer;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FT_Corrosive;
import com.hbm.port.api.fluid.trait.FT_Poison;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Liquid;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Viscous;
import com.hbm.port.energy.CableEntity;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.energy.PowerTestContent;
import com.hbm.port.energy.UniNodespace;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the industrial mixer slice: the original 1 x 3 x 1 multiblock with its six
 * port connections, the 48 ported {@code hbm:mixer} recipes and the two-entry skip list, the
 * 20-tick FRACKSOL operation with its 50 HE/t draw and its stops, the original NBT keys, both port
 * networks, the FRACKSOL traits and the five-slot menu.
 *
 * <p>The template is the 3 x 3 x 3 all-air {@code empty} structure whose volume starts one block
 * above the structure block, so the core sits at {@code (0, 1, 0)} and the two shells at
 * {@code (0, 2, 0)} and {@code (0, 3, 0)}. That leaves {@code x = 1..2} at the core level for a
 * duct/barrel or cable/provider pair. Ticks are driven directly on the block entity so the
 * operation is deterministic.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class MixerGameTests {
    private static final BlockPos CORE = new BlockPos(0, 1, 0);
    private static final String FRACKSOL = "hbm:mixer/fracksol";

    @GameTest(template = "empty")
    public static void blocksKeepOriginalPropertiesAndLoot(GameTestHelper helper) {
        BlockState machine = MixerRegistration.MACHINE_MIXER.get().defaultBlockState();
        BlockState part = MixerRegistration.MACHINE_MIXER_PART.get().defaultBlockState();

        if (machine.getBlock().defaultDestroyTime() != 5.0F || part.getBlock().defaultDestroyTime() != 5.0F) {
            helper.fail("Mixer blocks do not keep the original hardness 5"); return;
        }
        if (machine.getBlock().getExplosionResistance() != 30.0F || part.getBlock().getExplosionResistance() != 30.0F) {
            helper.fail("Mixer blocks do not keep the original blast resistance 30"); return;
        }
        if (!machine.is(BlockTags.MINEABLE_WITH_PICKAXE) || !part.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail("Mixer blocks are not in the pickaxe tag"); return;
        }
        if (!machine.getBlock().getLootTable().equals(new ResourceLocation(HbmPort.MOD_ID, "blocks/machine_mixer"))) {
            helper.fail("machine_mixer does not use hbm:blocks/machine_mixer: " + machine.getBlock().getLootTable()); return;
        }
        if (!part.getBlock().getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("The invisible part carries a loot table"); return;
        }
        if (!machine.getBlock().getDescriptionId().equals("block.hbm.machine_mixer")) {
            helper.fail("The mixer does not use the block.hbm.machine_mixer key"); return;
        }

        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(1, 1, 1), MixerRegistration.MACHINE_MIXER.get());
        List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, null);
        if (drops.size() != 1 || !drops.get(0).is(MixerRegistration.MACHINE_MIXER_ITEM.get())) {
            helper.fail("machine_mixer does not drop itself exactly once"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void buildsAndDismantlesMultiblock(GameTestHelper helper) {
        if (!Arrays.equals(MixerLayout.DIMENSIONS, new int[]{2, 0, 0, 0, 0, 0}) || MixerLayout.OFFSET != 0) {
            helper.fail("The mixer dimensions or placement offset differ from MachineMixer"); return;
        }
        List<BlockPos> occupied = MixerLayout.occupiedPositions(CORE);
        if (occupied.size() != 3) { helper.fail("The mixer footprint is " + occupied.size() + " instead of 3"); return; }

        List<MixerLayout.Port> literalPorts = List.of(
                new MixerLayout.Port(CORE, Direction.EAST),
                new MixerLayout.Port(CORE, Direction.WEST),
                new MixerLayout.Port(CORE, Direction.SOUTH),
                new MixerLayout.Port(CORE, Direction.NORTH),
                new MixerLayout.Port(CORE, Direction.DOWN),
                new MixerLayout.Port(CORE.above(2), Direction.UP));
        if (!MixerLayout.ports(CORE).equals(literalPorts)) {
            helper.fail("The six port definitions differ from TilePortShapes.mixer"); return;
        }
        if (MixerLayout.portPositions(CORE).size() != 2) { helper.fail("The ports do not share two cells"); return; }

        Player player = helper.makeMockPlayer();
        player.setYRot(0F);
        player.setYHeadRot(0F);
        BlockPos anchor = helper.absolutePos(CORE);

        BlockPlaceContext blocked = placementContext(player, anchor);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(CORE.above(2)), Blocks.STONE.defaultBlockState());
        if (MixerRegistration.MACHINE_MIXER.get().getStateForPlacement(blocked) != null) {
            helper.fail("Placement accepted an obstructed shell"); return;
        }
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(CORE.above(2)), Blocks.AIR.defaultBlockState());

        if (!((BlockItem) MixerRegistration.MACHINE_MIXER_ITEM.get()).place(placementContext(player, anchor)).consumesAction()) {
            helper.fail("Placement failed at " + CORE); return;
        }
        BlockState coreState = helper.getLevel().getBlockState(anchor);
        if (!coreState.is(MixerRegistration.MACHINE_MIXER.get())) { helper.fail("Core block missing at " + CORE); return; }
        if (coreState.getValue(MixerBlock.FACING) != Direction.NORTH) {
            helper.fail("The placement rotation is " + coreState.getValue(MixerBlock.FACING) + " instead of NORTH"); return;
        }

        for (BlockPos pos : occupied) {
            if (pos.equals(CORE)) continue;
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (!state.is(MixerRegistration.MACHINE_MIXER_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!MixerPartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            int dy = pos.getY() - CORE.getY();
            boolean shouldBePort = MixerLayout.isPortOffset(dy);
            if (state.getValue(MixerPartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof MixerPartEntity)) {
                    helper.fail("Port part at " + pos + " has no proxy entity"); return;
                }
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port part at " + pos + " carries a block entity"); return;
            }
        }

        MixerEntity mixer = helper.getLevel().getBlockEntity(anchor) instanceof MixerEntity found ? found : null;
        if (mixer == null) { helper.fail("Mixer core was not created at " + CORE); return; }
        List<MixerLayout.Port> actual = mixer.getPorts();
        if (actual.size() != 6) { helper.fail("getPorts returned " + actual.size() + " entries"); return; }
        for (int i = 0; i < 6; i++) {
            MixerLayout.Port expected = literalPorts.get(i);
            MixerLayout.Port found = actual.get(i);
            if (!found.pos().equals(helper.absolutePos(expected.pos())) || found.side() != expected.side()) {
                helper.fail("getPorts entry " + i + " does not match the original position/direction"); return;
            }
        }

        MixerPartBlock partBlock = (MixerPartBlock) MixerRegistration.MACHINE_MIXER_PART.get();
        if (partBlock.defaultBlockState().getValue(MixerPartBlock.DY) != 0) { helper.fail("The part state default is not DY 0"); return; }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.above()), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }

        build(helper, CORE);
        if (!(helper.getLevel().getBlockEntity(anchor) instanceof MixerEntity)) { helper.fail("The mixer core was not rebuilt"); return; }
        helper.getLevel().destroyBlock(anchor, false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void portedRecipeKeepsOriginalValues(GameTestHelper helper) {
        List<MixerRecipe> loaded = MixerRecipes.all(helper.getLevel());
        if (loaded.size() != 48) { helper.fail("The port loaded " + loaded.size() + " mixer recipes instead of 48"); return; }
        MixerRecipe recipe = loaded.stream().filter(r -> r.getId().toString().equals(FRACKSOL)).findFirst().orElse(null);
        if (recipe == null) { helper.fail("Missing the ported FRACKSOL recipe"); return; }
        if (!recipe.getId().toString().equals(FRACKSOL)) { helper.fail("The ported recipe id is " + recipe.getId()); return; }
        if (recipe.outputFluid() != HbmFluids.FRACKSOL || recipe.outputAmount() != 1_000) {
            helper.fail("The ported recipe is not 1000 mB FRACKSOL"); return;
        }
        if (recipe.duration() != 20) { helper.fail("The FRACKSOL recipe takes " + recipe.duration() + " ticks instead of 20"); return; }
        if (recipe.input1() == null || recipe.input1().fluid() != HbmFluids.WATER || recipe.input1().amount() != 1_000) {
            helper.fail("input1 is not 1000 mB WATER"); return;
        }
        if (recipe.input2() == null || recipe.input2().fluid() != HbmFluids.PETROLEUM || recipe.input2().amount() != 100) {
            helper.fail("input2 is not 100 mB PETROLEUM"); return;
        }
        if (recipe.solidInput() == null || recipe.solidCount() != 1 || !recipe.solidInput().test(new ItemStack(HbmPort.SULFUR.get()))) {
            helper.fail("The solid input is not one sulfur dust"); return;
        }
        if (recipe.solidInput().test(new ItemStack(Items.DIRT))) { helper.fail("The solid input accepts dirt"); return; }

        ResourceLocation typeId = net.minecraft.core.registries.BuiltInRegistries.RECIPE_TYPE.getKey(MixerRegistration.MIXER_TYPE.get());
        if (typeId == null || !typeId.equals(new ResourceLocation(HbmPort.MOD_ID, "mixer"))) {
            helper.fail("The recipe type is not registered as hbm:mixer"); return;
        }
        if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation(FRACKSOL)).isEmpty()) {
            helper.fail("The ported mixer recipe is not in the recipe manager"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void fracksolRecipeCompletesWithOriginalEnergy(GameTestHelper helper) {
        MixerEntity mixer = build(helper, CORE);
        if (mixer == null) { helper.fail("Mixer core was not created"); return; }
        prepareFracksol(mixer);
        mixer.power = MixerEntity.MAX_POWER;

        for (int tick = 0; tick < 19; tick++) mixer.tick();
        if (mixer.progress != 19 || mixer.processTime != 20) {
            helper.fail("19 ticks reached progress " + mixer.progress + "/" + mixer.processTime + " instead of 19/20"); return;
        }
        if (mixer.tanks[2].getFill() != 0 || mixer.getItem(MixerEntity.SLOT_ITEM_INPUT).getCount() != 1) {
            helper.fail("The operation completed before the twentieth tick"); return;
        }
        if (mixer.power != MixerEntity.MAX_POWER - 19L * 50L) {
            helper.fail("19 ticks cost " + (MixerEntity.MAX_POWER - mixer.power) + " HE instead of 950"); return;
        }
        if (mixer.getConsumption() != 50) { helper.fail("The base consumption is " + mixer.getConsumption() + " instead of 50"); return; }

        mixer.tick();
        if (mixer.tanks[0].getFill() != 0) { helper.fail("The water was not consumed: " + mixer.tanks[0].getFill()); return; }
        if (mixer.tanks[1].getFill() != 0) { helper.fail("The petroleum was not consumed: " + mixer.tanks[1].getFill()); return; }
        if (!mixer.getItem(MixerEntity.SLOT_ITEM_INPUT).isEmpty()) { helper.fail("The sulfur dust was not consumed"); return; }
        if (mixer.tanks[2].getTankType() != HbmFluids.FRACKSOL || mixer.tanks[2].getFill() != 1_000) {
            helper.fail("The output tank is not 1000 mB FRACKSOL: " + mixer.tanks[2].getTankType() + "/" + mixer.tanks[2].getFill()); return;
        }
        if (mixer.power != MixerEntity.MAX_POWER - 20L * 50L) {
            helper.fail("The operation cost " + (MixerEntity.MAX_POWER - mixer.power) + " HE instead of 1000"); return;
        }
        if (mixer.progress != 0) { helper.fail("Progress did not reset after the operation: " + mixer.progress); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void insufficientPowerStopsProcessing(GameTestHelper helper) {
        MixerEntity mixer = build(helper, CORE);
        if (mixer == null) { helper.fail("Mixer core was not created"); return; }
        prepareFracksol(mixer);
        mixer.power = 49L;

        for (int tick = 0; tick < 20; tick++) mixer.tick();
        if (mixer.power != 49L || mixer.progress != 0 || mixer.tanks[2].getFill() != 0) {
            helper.fail("A mixer under 50 HE processed anyway: power=" + mixer.power + " progress=" + mixer.progress
                    + " fracksol=" + mixer.tanks[2].getFill()); return;
        }
        if (!mixer.getItem(MixerEntity.SLOT_ITEM_INPUT).is(HbmPort.SULFUR.get())) { helper.fail("The idle mixer consumed its sulfur"); return; }

        mixer.power = 50L;
        mixer.tick();
        if (mixer.power != 0L || mixer.progress != 1) {
            helper.fail("Exactly 50 HE did not start the operation: power=" + mixer.power + " progress=" + mixer.progress); return;
        }
        mixer.tick();
        if (mixer.progress != 0) { helper.fail("Running out of power did not reset progress"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void insufficientInputStopsProcessing(GameTestHelper helper) {
        MixerEntity mixer = build(helper, CORE);
        if (mixer == null) { helper.fail("Mixer core was not created"); return; }
        prepareFracksol(mixer);
        mixer.tanks[0].setFill(999);
        mixer.power = MixerEntity.MAX_POWER;

        for (int tick = 0; tick < 20; tick++) mixer.tick();
        if (mixer.progress != 0 || mixer.tanks[2].getFill() != 0 || mixer.getItem(MixerEntity.SLOT_ITEM_INPUT).getCount() != 1) {
            helper.fail("999 mB of water was enough for an operation"); return;
        }

        mixer.tanks[0].setFill(1_000);
        mixer.tanks[1].setFill(99);
        for (int tick = 0; tick < 20; tick++) mixer.tick();
        if (mixer.progress != 0 || mixer.tanks[2].getFill() != 0 || mixer.tanks[0].getFill() != 1_000) {
            helper.fail("99 mB of petroleum was enough for an operation"); return;
        }

        mixer.tanks[1].setFill(100);
        mixer.setItem(MixerEntity.SLOT_ITEM_INPUT, ItemStack.EMPTY);
        for (int tick = 0; tick < 20; tick++) mixer.tick();
        if (mixer.progress != 0 || mixer.tanks[2].getFill() != 0 || mixer.tanks[0].getFill() != 1_000) {
            helper.fail("A missing sulfur item did not stop the operation"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void fullOutputStopsProcessing(GameTestHelper helper) {
        MixerEntity mixer = build(helper, CORE);
        if (mixer == null) { helper.fail("Mixer core was not created"); return; }
        prepareFracksol(mixer);
        mixer.power = MixerEntity.MAX_POWER;
        mixer.tanks[2].setFill(23_001);

        mixer.tick();
        if (mixer.progress != 0 || mixer.tanks[2].getFill() != 23_001 || mixer.power != MixerEntity.MAX_POWER) {
            helper.fail("A nearly full FRACKSOL tank did not stop the operation"); return;
        }

        mixer.tanks[2].setFill(23_000);
        for (int tick = 0; tick < 20; tick++) mixer.tick();
        if (mixer.tanks[2].getFill() != 24_000) {
            helper.fail("The operation did not fill the output to 24000: " + mixer.tanks[2].getFill()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void savesAndLoadsOriginalKeys(GameTestHelper helper) {
        MixerEntity mixer = new MixerEntity(BlockPos.ZERO, MixerRegistration.MACHINE_MIXER.get().defaultBlockState());
        mixer.power = 9_876L;
        mixer.progress = 13;
        mixer.processTime = 20;
        mixer.recipeIndex = 2;
        mixer.tanks[0].setTankType(HbmFluids.WATER);
        mixer.tanks[0].setFill(1_234);
        mixer.tanks[1].setTankType(HbmFluids.PETROLEUM);
        mixer.tanks[1].setFill(567);
        mixer.tanks[2].setTankType(HbmFluids.FRACKSOL);
        mixer.tanks[2].setFill(8_910);
        mixer.setItem(MixerEntity.SLOT_ITEM_INPUT, new ItemStack(HbmPort.SULFUR.get(), 7));

        CompoundTag saved = mixer.saveWithFullMetadata();
        if (saved.getLong("power") != 9_876L || saved.getInt("progress") != 13
                || saved.getInt("processTime") != 20 || saved.getInt("recipe") != 2) {
            helper.fail("The mixer NBT does not use the original power/progress/processTime/recipe keys"); return;
        }
        String[] prefixes = {"0", "1", "2"};
        int[] fills = {1_234, 567, 8_910};
        int[] types = {HbmFluids.WATER.getId(), HbmFluids.PETROLEUM.getId(), HbmFluids.FRACKSOL.getId()};
        int[] capacities = {16_000, 16_000, 24_000};
        for (int i = 0; i < 3; i++) {
            if (saved.getInt(prefixes[i]) != fills[i] || saved.getInt(prefixes[i] + "_max") != capacities[i]
                    || saved.getInt(prefixes[i] + "_type") != types[i] || !saved.contains(prefixes[i] + "_p")) {
                helper.fail("Tank " + i + " does not use the original " + prefixes[i] + " NBT keys"); return;
            }
        }

        MixerEntity loaded = new MixerEntity(BlockPos.ZERO, MixerRegistration.MACHINE_MIXER.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.power != 9_876L || loaded.progress != 13 || loaded.processTime != 20 || loaded.recipeIndex != 2) {
            helper.fail("Power, progress, process time or recipe index did not survive save and reload"); return;
        }
        if (loaded.getItem(MixerEntity.SLOT_ITEM_INPUT).getCount() != 7
                || !loaded.getItem(MixerEntity.SLOT_ITEM_INPUT).is(HbmPort.SULFUR.get())) {
            helper.fail("Items did not survive save and reload"); return;
        }
        if (loaded.tanks[0].getTankType() != HbmFluids.WATER || loaded.tanks[0].getFill() != 1_234
                || loaded.tanks[1].getTankType() != HbmFluids.PETROLEUM || loaded.tanks[1].getFill() != 567
                || loaded.tanks[2].getTankType() != HbmFluids.FRACKSOL || loaded.tanks[2].getFill() != 8_910) {
            helper.fail("The three tanks did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void portsConnectThroughFluidNodespace(GameTestHelper helper) {
        FluidNodespace.clearAll();
        MixerEntity mixer = build(helper, CORE);
        if (mixer == null) { helper.fail("Mixer core was not created"); return; }
        mixer.tanks[2].setTankType(HbmFluids.FRACKSOL);
        mixer.tanks[2].setFill(5_000);

        MixerLayout.Port port = MixerLayout.ports(CORE).get(0);
        BlockPos ductPos = port.pos().relative(port.side());
        BlockPos barrelPos = ductPos.relative(port.side());
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(barrelPos, BarrelRegistration.BARREL_STEEL.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        BarrelEntity barrel = (BarrelEntity) helper.getBlockEntity(barrelPos);
        if (duct == null || barrel == null) { helper.fail("Missing fluid duct or barrel"); return; }
        duct.setFluidType(HbmFluids.FRACKSOL);
        barrel.setTankType(HbmFluids.FRACKSOL);
        barrel.tank.setFill(0);

        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(CORE.above(2))) instanceof MixerPartEntity part)
                || part.getFluidCore() != mixer || part.getEnergyHandler() != mixer) {
            helper.fail("The top shell proxy does not resolve to the mixer core"); return;
        }

        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        if (barrel.tank.getFill() != 5_000 || mixer.tanks[2].getFill() != 0) {
            helper.fail("FRACKSOL did not flow through the east port: barrel=" + barrel.tank.getFill()
                    + " mixer=" + mixer.tanks[2].getFill()); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 150)
    public static void portsAcceptPowerFromCables(GameTestHelper helper) {
        UniNodespace.clearAll();
        MixerEntity mixer = build(helper, CORE);
        if (mixer == null) { helper.fail("Mixer core was not created"); return; }

        MixerLayout.Port port = MixerLayout.ports(CORE).get(0);
        BlockPos cablePos = port.pos().relative(port.side());
        BlockPos sourcePos = cablePos.relative(port.side());
        helper.setBlock(cablePos, EnergyRegistration.RED_CABLE.get());
        helper.setBlock(sourcePos, EnergyRegistration.POWER_TEST_PROVIDER.get());
        CableEntity cable = (CableEntity) helper.getBlockEntity(cablePos);
        PowerTestContent.ProviderEntity source = (PowerTestContent.ProviderEntity) helper.getBlockEntity(sourcePos);
        if (cable == null || source == null) { helper.fail("Missing power cable or source"); return; }
        source.power = 150_000L;
        mixer.power = 0L;

        for (int tick = 0; tick < 20; tick++) {
            cable.tick(helper.getLevel());
            UniNodespace.tick(helper.getLevel());
        }
        if (mixer.power != MixerEntity.MAX_POWER || source.power != 150_000L - MixerEntity.MAX_POWER) {
            helper.fail("Power did not flow through the east port up to the 10000 HE ceiling: mixer="
                    + mixer.power + " source=" + source.power); return;
        }
        UniNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fracksolTraitsMatchTheOriginal(GameTestHelper helper) {
        HbmFluid fluid = HbmFluids.FRACKSOL;
        if (fluid.getId() != 17) { helper.fail("FRACKSOL has id " + fluid.getId() + " instead of 17"); return; }
        if (!fluid.getName().equals("FRACKSOL") || HbmFluids.fromName("FRACKSOL") != fluid) {
            helper.fail("FRACKSOL is not registered under its original name"); return;
        }
        if (fluid.getColor() != 0x798A6B) { helper.fail("FRACKSOL colour is not 0x798A6B: " + Integer.toHexString(fluid.getColor())); return; }
        if (fluid.getTemperature() != HbmFluid.ROOM_TEMPERATURE) { helper.fail("FRACKSOL is not at room temperature"); return; }
        if (!fluid.isAcid()) { helper.fail("FRACKSOL lost the ACID symbol"); return; }
        if (fluid.getTraits().size() != 4) { helper.fail("FRACKSOL has " + fluid.getTraits().size() + " traits instead of 4"); return; }
        if (!fluid.hasTrait(FT_Liquid.class) || !fluid.hasTrait(FT_Viscous.class) || !fluid.hasTrait(FT_Corrosive.class) || !fluid.hasTrait(FT_Poison.class)) {
            helper.fail("FRACKSOL does not carry LIQUID/VISCOUS/FT_Corrosive/FT_Poison"); return;
        }
        FT_Corrosive corrosive = fluid.getTrait(FT_Corrosive.class);
        if (corrosive.getRating() != 15) { helper.fail("FRACKSOL corrosive rating is " + corrosive.getRating() + " instead of 15"); return; }
        FT_Poison poison = fluid.getTrait(FT_Poison.class);
        if (poison.isWithering() || poison.getLevel() != 0) { helper.fail("FRACKSOL poison is not the original (false, 0)"); return; }
        if (!fluid.getUnlocalizedName().equals("hbmfluid.fracksol")) { helper.fail("FRACKSOL lang key is " + fluid.getUnlocalizedName()); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void skippedRecipesAreAbsent(GameTestHelper helper) {
        if (MixerRecipes.all(helper.getLevel()).size() != 48) {
            helper.fail("The port loaded " + MixerRecipes.all(helper.getLevel()).size() + " mixer recipes instead of 48"); return;
        }
        if (MixerRecipes.SKIPPED_ENTRIES.size() != 2) {
            helper.fail("The entry skip list has " + MixerRecipes.SKIPPED_ENTRIES.size() + " entries instead of 2"); return;
        }
        if (MixerRecipes.SKIPPED_OUTPUTS.size() != 2) {
            helper.fail("The output skip list has " + MixerRecipes.SKIPPED_OUTPUTS.size() + " entries instead of 2"); return;
        }
        for (String name : MixerRecipes.SKIPPED_OUTPUTS) {
            HbmFluid fluid = HbmFluids.fromName(name);
            if (!MixerRecipes.forOutput(helper.getLevel(), fluid).isEmpty()) {
                helper.fail("Skipped output " + name + " has a loaded recipe"); return;
            }
        }
        if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm:mixer/pheromone_m")).isPresent()
                || helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm:mixer/bauxite_solution")).isPresent()) {
            helper.fail("A skipped recipe id exists in the recipe manager"); return;
        }
        // The two skipped outputs are registered fluid types; the SKIPPED_OUTPUTS loop above
        // still finds no recipe for any of them. The three leaded fuels now load (chemblk
        // registered fuel_additive_antiknock), which the recipe count above covers.
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menuKeepsOriginalSlotsAndValues(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        MixerEntity mixer = build(helper, CORE);
        if (mixer == null) { helper.fail("Mixer core was not created"); return; }
        mixer.power = 9_999L;
        mixer.progress = 13;
        mixer.processTime = 20;
        mixer.wasOn = true;
        mixer.tanks[0].setTankType(HbmFluids.WATER);
        mixer.tanks[0].setFill(1_000);
        mixer.tanks[1].setTankType(HbmFluids.PETROLEUM);
        mixer.tanks[1].setFill(100);
        mixer.tanks[2].setTankType(HbmFluids.FRACKSOL);
        mixer.tanks[2].setFill(500);
        MixerMenu menu = (MixerMenu) mixer.createMenu(0, player.getInventory(), player);

        if (!mixer.getDisplayName().equals(Component.translatable("container.hbm.machineMixer"))) {
            helper.fail("The menu title is not container.hbm.machineMixer"); return;
        }
        if (menu.slots.size() != 41) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 41"); return; }
        int[][] expected = {{12, 72}, {52, 72}, {126, 72}, {148, 18}, {148, 36}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.slots.get(i).x != expected[i][0] || menu.slots.get(i).y != expected[i][1]) {
                helper.fail("Machine slot " + i + " is at " + menu.slots.get(i).x + "/" + menu.slots.get(i).y
                        + " instead of " + expected[i][0] + "/" + expected[i][1]); return;
            }
        }
        if (menu.slots.get(5).x != 8 || menu.slots.get(5).y != 122 || menu.slots.get(23).x != 8
                || menu.slots.get(23).y != 158 || menu.slots.get(32).x != 8 || menu.slots.get(32).y != 180) {
            helper.fail("Player inventory is not at the original 176 x 204 coordinates"); return;
        }
        if (menu.power() != 9_999L || menu.maxPower() != 10_000L) { helper.fail("Menu power values are wrong"); return; }
        if (menu.progress() != 13 || menu.processTime() != 20 || !menu.wasOn() || menu.recipeIndex() != 0 || menu.recipeCount() != 2) {
            helper.fail("Menu progress/process/recipe values are wrong"); return;
        }
        int[] fills = {1_000, 100, 500};
        HbmFluid[] types = {HbmFluids.WATER, HbmFluids.PETROLEUM, HbmFluids.FRACKSOL};
        for (int i = 0; i < 3; i++) {
            if (menu.tankFill(i) != fills[i] || menu.tankTypeId(i) != types[i].getId()
                    || menu.tankCapacity(i) != mixer.tanks[i].getMaxFill()) {
                helper.fail("Menu tank " + i + " does not mirror the block entity"); return;
            }
        }

        menu.slots.get(5).set(new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()));
        menu.quickMoveStack(player, 5);
        if (!menu.slots.get(3).getItem().is(AssemblyRegistration.UPGRADE_SPEED_1.get())) {
            helper.fail("Shift-clicking an upgrade did not reach upgrade slot 3"); return;
        }
        menu.slots.get(6).set(new ItemStack(HbmPort.SULFUR.get(), 2));
        menu.quickMoveStack(player, 6);
        if (!menu.slots.get(1).getItem().is(HbmPort.SULFUR.get()) || menu.slots.get(1).getItem().getCount() != 2) {
            helper.fail("Shift-clicking sulfur did not reach the solid input slot"); return;
        }
        menu.slots.get(7).set(new ItemStack(Items.DIRT, 1));
        menu.quickMoveStack(player, 7);
        if (!menu.slots.get(7).getItem().is(Items.DIRT)) { helper.fail("Shift-clicking dirt was accepted by the mixer"); return; }
        helper.succeed();
    }

    private static void prepareFracksol(MixerEntity mixer) {
        mixer.tanks[2].setTankType(HbmFluids.FRACKSOL);
        mixer.tanks[0].setTankType(HbmFluids.WATER);
        mixer.tanks[0].setFill(1_000);
        mixer.tanks[1].setTankType(HbmFluids.PETROLEUM);
        mixer.tanks[1].setFill(100);
        mixer.setItem(MixerEntity.SLOT_ITEM_INPUT, new ItemStack(HbmPort.SULFUR.get(), 1));
    }

    private static MixerEntity build(GameTestHelper helper, BlockPos core) {
        BlockState state = MixerRegistration.MACHINE_MIXER.get().defaultBlockState().setValue(MixerBlock.FACING, Direction.NORTH);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(core), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(core));
        ((MixerBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(core), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof MixerEntity mixer ? mixer : null;
    }

    private static BlockPlaceContext placementContext(Player player, BlockPos pos) {
        return new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(MixerRegistration.MACHINE_MIXER_ITEM.get()),
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }
}
