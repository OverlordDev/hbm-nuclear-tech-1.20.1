package com.hbm.port.machine.oil;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FT_Flammable;
import com.hbm.port.api.fluid.trait.FT_Polluting;
import com.hbm.port.api.fluid.trait.FluidTrait;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Liquid;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Viscous;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.fluid.FluidTestContent;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the fractioning tower slice: the BITUMEN/SMEAR fluid values, the
 * 3 x 3 x 3 multiblock and its four fluid ports, the {@code hbm:fraction} recipe and its
 * 30:70 split, the ten-tick 100 mB operation and its stops, the linked two-tower transfer, the
 * original NBT keys, the fluid network and the absence of a GUI (the original has none).
 *
 * <p>The template is the 17 x 16 x 17 all-air {@code oil_layout}; the core sits at relative y 6 so
 * a stacked second tower (core at y 9) also fits. Ticks are driven directly on the block entities,
 * which makes the ten-tick cadence and the two-tower transfer deterministic.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class FractionGameTests {
    private static final Direction FACING = Direction.NORTH;
    private static final BlockPos CORE = new BlockPos(8, 6, 8);

    @GameTest(template = "empty")
    public static void fluidsKeepOriginalValues(GameTestHelper helper) {
        if (HbmFluids.BITUMEN.getId() != 18 || HbmFluids.SMEAR.getId() != 19) {
            helper.fail("BITUMEN/SMEAR were not appended as ids 18/19: "
                    + HbmFluids.BITUMEN.getId() + "/" + HbmFluids.SMEAR.getId()); return;
        }
        if (!HbmFluids.BITUMEN.getName().equals("BITUMEN") || !HbmFluids.SMEAR.getName().equals("SMEAR")
                || HbmFluids.fromId(18) != HbmFluids.BITUMEN || HbmFluids.fromName("SMEAR") != HbmFluids.SMEAR) {
            helper.fail("BITUMEN/SMEAR are not registered under their original names and ids"); return;
        }
        if (HbmFluids.BITUMEN.getColor() != 0x1F2426 || HbmFluids.SMEAR.getColor() != 0x190F01) {
            helper.fail("BITUMEN/SMEAR colours differ from the original table"); return;
        }
        if (HbmFluids.BITUMEN.getTemperature() != HbmFluid.ROOM_TEMPERATURE
                || HbmFluids.SMEAR.getTemperature() != HbmFluid.ROOM_TEMPERATURE) {
            helper.fail("BITUMEN/SMEAR are not at the original room temperature"); return;
        }
        if (!HbmFluids.BITUMEN.getUnlocalizedName().equals("hbmfluid.bitumen")
                || !HbmFluids.SMEAR.getUnlocalizedName().equals("hbmfluid.smear")) {
            helper.fail("BITUMEN/SMEAR do not use the original hbmfluid.* keys"); return;
        }

        expectTraitSet(helper, HbmFluids.BITUMEN, FT_Liquid.class, FT_Viscous.class, FT_Polluting.class);
        expectTraitSet(helper, HbmFluids.SMEAR, FT_Flammable.class, FT_Liquid.class, FT_Viscous.class, FT_Polluting.class);
        expectFlammable(helper, HbmFluids.SMEAR, 50_000L);
        if (HbmFluids.BITUMEN.hasTrait(FT_Flammable.class)) {
            helper.fail("BITUMEN got a flammable trait the original does not have"); return;
        }
        expectPollution(helper, HbmFluids.BITUMEN);
        expectPollution(helper, HbmFluids.SMEAR);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blockKeepsOriginalPropertiesAndLoot(GameTestHelper helper) {
        Block machine = FractionRegistration.MACHINE_FRACTION_TOWER.get();
        Block part = FractionRegistration.MACHINE_FRACTION_TOWER_PART.get();
        BlockState machineState = machine.defaultBlockState();
        BlockState partState = part.defaultBlockState();

        if (machine.defaultDestroyTime() != 5.0F || part.defaultDestroyTime() != 5.0F) {
            helper.fail("Fractioning tower blocks do not keep the original hardness 5"); return;
        }
        if (machine.getExplosionResistance() != 10.0F || part.getExplosionResistance() != 10.0F) {
            helper.fail("Fractioning tower blocks do not keep the original blast resistance 10"); return;
        }
        if (!machineState.is(BlockTags.MINEABLE_WITH_PICKAXE) || !partState.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail("Fractioning tower blocks are not in the pickaxe tag"); return;
        }
        if (!machine.getLootTable().equals(new ResourceLocation(HbmPort.MOD_ID, "blocks/machine_fraction_tower"))) {
            helper.fail("machine_fraction_tower does not use hbm:blocks/machine_fraction_tower: " + machine.getLootTable()); return;
        }
        if (!part.getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("The invisible part carries a loot table"); return;
        }
        if (!machine.getDescriptionId().equals("block.hbm.machine_fraction_tower")) {
            helper.fail("The tower does not use the block.hbm.machine_fraction_tower key"); return;
        }

        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(1, 1, 1), machine);
        List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, null);
        if (drops.size() != 1 || !drops.get(0).is(FractionRegistration.MACHINE_FRACTION_TOWER_ITEM.get())) {
            helper.fail("machine_fraction_tower does not drop itself exactly once"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void buildsAndDismantlesMultiblock(GameTestHelper helper) {
        if (!Arrays.equals(FractionLayout.DIMENSIONS, new int[]{2, 0, 1, 1, 1, 1}) || FractionLayout.OFFSET != 1) {
            helper.fail("The tower dimensions or placement offset differ from MachineFractionTower"); return;
        }
        List<BlockPos> occupied = FractionLayout.occupiedPositions(CORE);
        if (occupied.size() != 27 || FractionLayout.VOLUME != 27) {
            helper.fail("The tower footprint is " + occupied.size() + " instead of 27"); return;
        }

        List<FractionLayout.Port> literalPorts = List.of(
                new FractionLayout.Port(CORE.offset(0, 0, -1), Direction.NORTH),
                new FractionLayout.Port(CORE.offset(1, 0, 0), Direction.EAST),
                new FractionLayout.Port(CORE.offset(0, 0, 1), Direction.SOUTH),
                new FractionLayout.Port(CORE.offset(-1, 0, 0), Direction.WEST));
        if (!FractionLayout.ports(CORE).equals(literalPorts)) {
            helper.fail("The four port definitions differ from TilePortShapes.flare"); return;
        }
        if (FractionLayout.portPositions(CORE).size() != 4) { helper.fail("The ports do not share four cells"); return; }

        FractionTowerEntity tower = buildTower(helper, CORE, FACING);
        if (tower == null) { helper.fail("Tower core was not created at " + CORE); return; }

        int portEntities = 0;
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(FractionRegistration.MACHINE_FRACTION_TOWER.get())) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(FractionRegistration.MACHINE_FRACTION_TOWER_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!FractionTowerPartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean shouldBePort = FractionLayout.isPortOffset(pos.getX() - CORE.getX() + 1, pos.getY() - CORE.getY(), pos.getZ() - CORE.getZ() + 1);
            if (state.getValue(FractionTowerPartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof FractionTowerPartEntity port)
                        || port.getFluidCore() != tower) {
                    helper.fail("Port part at " + pos + " does not resolve to the tower core"); return;
                }
                portEntities++;
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port part at " + pos + " carries a block entity"); return;
            }
        }
        if (portEntities != 4) { helper.fail("Expected four port entities, found " + portEntities); return; }

        List<FractionLayout.Port> actual = tower.getPorts();
        BlockPos absoluteCore = helper.absolutePos(CORE);
        if (actual.size() != 4) { helper.fail("getPorts returned " + actual.size() + " entries"); return; }
        for (int i = 0; i < 4; i++) {
            FractionLayout.Port expected = literalPorts.get(i);
            FractionLayout.Port found = actual.get(i);
            if (!found.pos().equals(absoluteCore.offset(expected.pos().getX() - CORE.getX(),
                    expected.pos().getY() - CORE.getY(), expected.pos().getZ() - CORE.getZ()))
                    || found.side() != expected.side()) {
                helper.fail("getPorts entry " + i + " does not match the original position/direction"); return;
            }
        }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.offset(0, 2, 0)), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }

        tower = buildTower(helper, CORE, FACING);
        if (tower == null) { helper.fail("Tower core was not rebuilt"); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fractionRecipeKeepsOriginalSplit(GameTestHelper helper) {
        FractionRecipe recipe = FractionRecipes.find(helper.getLevel(), HbmFluids.HEAVYOIL);
        if (recipe == null) { helper.fail("No hbm:fraction recipe for HEAVYOIL was loaded"); return; }
        if (recipe.input() != HbmFluids.HEAVYOIL || recipe.inputAmount() != 100) {
            helper.fail("The recipe input is not 100 mB HEAVYOIL"); return;
        }
        if (recipe.output1().fluid() != HbmFluids.BITUMEN || recipe.output1().amount() != 30
                || recipe.output2().fluid() != HbmFluids.SMEAR || recipe.output2().amount() != 70) {
            helper.fail("The recipe is not the original 30 mB BITUMEN + 70 mB SMEAR"); return;
        }
        if (recipe.output1().amount() + recipe.output2().amount() != 100) {
            helper.fail("The two fractions do not add up to the consumed 100 mB"); return;
        }
        ResourceLocation typeId = net.minecraft.core.registries.BuiltInRegistries.RECIPE_TYPE.getKey(FractionRegistration.FRACTION_TYPE.get());
        if (typeId == null || !typeId.equals(new ResourceLocation(HbmPort.MOD_ID, "fraction"))) {
            helper.fail("The recipe type is not registered as hbm:fraction"); return;
        }
        if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, "fraction/heavyoil")).isEmpty()) {
            helper.fail("The ported fraction recipe is not in the recipe manager"); return;
        }

        int count = 0;
        for (Recipe<?> loaded : helper.getLevel().getRecipeManager().getRecipes()) {
            if (loaded instanceof FractionRecipe) count++;
        }
        if (count != 19) { helper.fail(count + " hbm:fraction recipes are loaded instead of 19"); return; }
        // pyrofluids1 slice: SMEAR/NAPHTHA/LIGHTOIL gained their original entries; OIL still has none.
        if (FractionRecipes.find(helper.getLevel(), HbmFluids.OIL) != null) {
            helper.fail("A fraction recipe was invented for OIL, which the original table does not fractionate"); return;
        }

        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        FractionRecipe.Serializer serializer = new FractionRecipe.Serializer();
        serializer.toNetwork(buffer, recipe);
        FractionRecipe copy = serializer.fromNetwork(recipe.getId(), buffer);
        if (copy.input() != recipe.input() || copy.output1().fluid() != HbmFluids.BITUMEN
                || copy.output1().amount() != 30 || copy.output2().fluid() != HbmFluids.SMEAR
                || copy.output2().amount() != 70) {
            helper.fail("The fraction recipe did not survive a network round trip"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void heavyOilConvertsIntoOriginalFractions(GameTestHelper helper) {
        FractionTowerEntity tower = buildTower(helper, CORE, FACING);
        if (tower == null) { helper.fail("Tower core was not created"); return; }
        tower.tanks[0].setFill(1_000);

        for (int tick = 0; tick < 9; tick++) tower.tick();
        if (tower.tanks[0].getFill() != 1_000 || tower.tanks[1].getFill() != 0 || tower.tanks[2].getFill() != 0) {
            helper.fail("The tower converted before the tenth tick"); return;
        }
        if (tower.tanks[1].getTankType() != HbmFluids.BITUMEN || tower.tanks[2].getTankType() != HbmFluids.SMEAR) {
            helper.fail("The output tank types were not derived from the HEAVYOIL recipe"); return;
        }

        tower.tick();
        if (tower.tanks[0].getFill() != 900 || tower.tanks[1].getFill() != 30 || tower.tanks[2].getFill() != 70) {
            helper.fail("One operation did not consume 100 mB into 30 BITUMEN + 70 SMEAR: "
                    + tower.tanks[0].getFill() + "/" + tower.tanks[1].getFill() + "/" + tower.tanks[2].getFill()); return;
        }

        for (int tick = 0; tick < 10; tick++) tower.tick();
        if (tower.tanks[0].getFill() != 800 || tower.tanks[1].getFill() != 60 || tower.tanks[2].getFill() != 140) {
            helper.fail("A second ten-tick period did not run exactly one operation: "
                    + tower.tanks[0].getFill() + "/" + tower.tanks[1].getFill() + "/" + tower.tanks[2].getFill()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void insufficientInputStopsFractionating(GameTestHelper helper) {
        FractionTowerEntity tower = buildTower(helper, CORE, FACING);
        if (tower == null) { helper.fail("Tower core was not created"); return; }
        tower.tanks[0].setFill(99);

        for (int tick = 0; tick < 10; tick++) tower.tick();
        if (tower.tanks[0].getFill() != 99 || tower.tanks[1].getFill() != 0 || tower.tanks[2].getFill() != 0) {
            helper.fail("99 mB was enough for an operation"); return;
        }

        tower.tanks[0].setFill(100);
        for (int tick = 0; tick < 10; tick++) tower.tick();
        if (tower.tanks[0].getFill() != 0 || tower.tanks[1].getFill() != 30 || tower.tanks[2].getFill() != 70) {
            helper.fail("Exactly 100 mB did not run one operation: "
                    + tower.tanks[0].getFill() + "/" + tower.tanks[1].getFill() + "/" + tower.tanks[2].getFill()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void fullOutputStopsFractionating(GameTestHelper helper) {
        FractionTowerEntity tower = buildTower(helper, CORE, FACING);
        if (tower == null) { helper.fail("Tower core was not created"); return; }
        tower.tanks[0].setFill(1_000);
        tower.tanks[1].setFill(3_971);

        for (int tick = 0; tick < 10; tick++) tower.tick();
        if (tower.tanks[0].getFill() != 1_000 || tower.tanks[1].getFill() != 3_971) {
            helper.fail("A BITUMEN tank with only 29 mB of room did not stop the operation"); return;
        }

        tower.tanks[1].setFill(3_970);
        for (int tick = 0; tick < 10; tick++) tower.tick();
        if (tower.tanks[0].getFill() != 900 || tower.tanks[1].getFill() != 4_000 || tower.tanks[2].getFill() != 70) {
            helper.fail("The operation did not run once the BITUMEN tank had exactly 30 mB of room: "
                    + tower.tanks[0].getFill() + "/" + tower.tanks[1].getFill() + "/" + tower.tanks[2].getFill()); return;
        }

        tower.tanks[0].setFill(1_000);
        tower.tanks[1].setFill(0);
        tower.tanks[2].setFill(3_931);
        for (int tick = 0; tick < 10; tick++) tower.tick();
        if (tower.tanks[0].getFill() != 1_000 || tower.tanks[2].getFill() != 3_931) {
            helper.fail("A SMEAR tank with only 69 mB of room did not stop the operation"); return;
        }

        tower.tanks[2].setFill(3_930);
        for (int tick = 0; tick < 10; tick++) tower.tick();
        if (tower.tanks[0].getFill() != 900 || tower.tanks[1].getFill() != 30 || tower.tanks[2].getFill() != 4_000) {
            helper.fail("The operation did not run once the SMEAR tank had exactly 70 mB of room: "
                    + tower.tanks[0].getFill() + "/" + tower.tanks[1].getFill() + "/" + tower.tanks[2].getFill()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void unportedInputVoidsTheTanks(GameTestHelper helper) {
        FractionTowerEntity tower = buildTower(helper, CORE, FACING);
        if (tower == null) { helper.fail("Tower core was not created"); return; }
        tower.tanks[0].setTankType(HbmFluids.OIL);
        tower.tanks[0].setFill(1_000);

        tower.tick();
        if (tower.tanks[0].getTankType() != HbmFluids.NONE || tower.tanks[0].getFill() != 0
                || tower.tanks[1].getTankType() != HbmFluids.NONE || tower.tanks[2].getTankType() != HbmFluids.NONE) {
            helper.fail("An input without a fraction recipe did not reset all three tanks to NONE"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void stackedTowerSharesInputAndFractions(GameTestHelper helper) {
        FractionTowerEntity lower = buildTower(helper, CORE, FACING);
        if (lower == null) { helper.fail("Lower tower core was not created"); return; }
        FractionTowerEntity upper = buildTower(helper, CORE.above(3), FACING);
        if (upper == null) { helper.fail("Upper tower core was not created"); return; }

        lower.tanks[0].setFill(1_000);
        lower.tick();
        if (lower.tanks[0].getFill() != 0 || upper.tanks[0].getFill() != 1_000) {
            helper.fail("The lower tower did not pump its input into the tower three blocks above: "
                    + lower.tanks[0].getFill() + "/" + upper.tanks[0].getFill()); return;
        }
        for (int i = 0; i < 3; i++) {
            if (upper.tanks[i].getTankType() != lower.tanks[i].getTankType()) {
                helper.fail("The upper tower did not copy tank type " + i + " from the lower tower"); return;
            }
        }

        for (int tick = 0; tick < 10; tick++) upper.tick();
        if (upper.tanks[0].getFill() != 900 || upper.tanks[1].getFill() != 30 || upper.tanks[2].getFill() != 70) {
            helper.fail("The upper tower did not fractionate its received oil: "
                    + upper.tanks[0].getFill() + "/" + upper.tanks[1].getFill() + "/" + upper.tanks[2].getFill()); return;
        }

        lower.tick();
        if (lower.tanks[1].getFill() != 30 || lower.tanks[2].getFill() != 70
                || upper.tanks[1].getFill() != 0 || upper.tanks[2].getFill() != 0) {
            helper.fail("The lower tower did not pull the fractions down: lower="
                    + lower.tanks[1].getFill() + "/" + lower.tanks[2].getFill()
                    + " upper=" + upper.tanks[1].getFill() + "/" + upper.tanks[2].getFill()); return;
        }
        if (upper.tanks[0].getFill() != 900) {
            helper.fail("The transfer down changed the upper input tank: " + upper.tanks[0].getFill()); return;
        }

        lower.tanks[0].setFill(100);
        lower.tick();
        for (int tick = 0; tick < 10; tick++) upper.tick();
        lower.tick();
        if (lower.tanks[1].getFill() != 60 || lower.tanks[2].getFill() != 140
                || upper.tanks[0].getFill() != 900) {
            helper.fail("A second linked operation did not accumulate 60 BITUMEN + 140 SMEAR in the lower tower: "
                    + lower.tanks[1].getFill() + "/" + lower.tanks[2].getFill() + " upper input=" + upper.tanks[0].getFill()); return;
        }

        Player player = helper.makeMockPlayer();
        upper.tanks[0].setTankType(HbmFluids.HEAVYOIL);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemFluidIdentifier.create(HbmFluids.LIGHTOIL, HbmFluids.NONE));
        InteractionResult result = useAt(helper, CORE.above(3), player);
        if (!result.consumesAction() || upper.tanks[0].getTankType() != HbmFluids.HEAVYOIL) {
            helper.fail("The upper segment accepted a fluid type change"); return;
        }
        result = useAt(helper, CORE, player);
        if (!result.consumesAction() || lower.tanks[0].getTankType() != HbmFluids.LIGHTOIL) {
            helper.fail("The lower segment did not accept the fluid type change"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void savesAndLoadsOriginalKeys(GameTestHelper helper) {
        FractionTowerEntity tower = new FractionTowerEntity(BlockPos.ZERO, FractionRegistration.MACHINE_FRACTION_TOWER.get().defaultBlockState());
        tower.tanks[0].setFill(1_234);
        tower.tanks[1].setFill(3_567);
        tower.tanks[2].setFill(3_210);

        CompoundTag saved = tower.saveWithFullMetadata();
        HbmFluid[] types = {HbmFluids.HEAVYOIL, HbmFluids.BITUMEN, HbmFluids.SMEAR};
        int[] fills = {1_234, 3_567, 3_210};
        for (int i = 0; i < 3; i++) {
            if (saved.getInt("tank" + i) != fills[i] || saved.getInt("tank" + i + "_max") != 4_000
                    || saved.getInt("tank" + i + "_type") != types[i].getId()) {
                helper.fail("Tank " + i + " does not use the original tank" + i + " NBT keys"); return;
            }
        }

        FractionTowerEntity loaded = new FractionTowerEntity(BlockPos.ZERO, FractionRegistration.MACHINE_FRACTION_TOWER.get().defaultBlockState());
        loaded.load(saved);
        for (int i = 0; i < 3; i++) {
            if (loaded.tanks[i].getTankType() != types[i] || loaded.tanks[i].getFill() != fills[i]
                    || loaded.tanks[i].getMaxFill() != 4_000) {
                helper.fail("Tank " + i + " did not survive save and reload"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void portsConnectThroughFluidNodespace(GameTestHelper helper) {
        FluidNodespace.clearAll();
        FractionTowerEntity tower = buildTower(helper, CORE, FACING);
        if (tower == null) { helper.fail("Tower core was not created"); return; }
        tower.tanks[1].setFill(3_000);

        FractionLayout.Port port = FractionLayout.ports(CORE).get(1);
        BlockPos ductPos = port.pos().relative(port.side());
        BlockPos barrelPos = ductPos.relative(port.side());
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(barrelPos, BarrelRegistration.BARREL_STEEL.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        BarrelEntity barrel = (BarrelEntity) helper.getBlockEntity(barrelPos);
        if (duct == null || barrel == null) { helper.fail("Missing BITUMEN duct or barrel"); return; }
        duct.setFluidType(HbmFluids.BITUMEN);
        barrel.setTankType(HbmFluids.BITUMEN);
        barrel.tank.setFill(0);

        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(port.pos())) instanceof FractionTowerPartEntity part)
                || part.getFluidCore() != tower) {
            helper.fail("The east port part does not resolve to the tower core"); return;
        }

        tower.tick();
        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        tower.tick();
        FluidNodespace.tick(helper.getLevel());
        if (barrel.tank.getFill() != 3_000 || tower.tanks[1].getFill() != 0) {
            helper.fail("BITUMEN did not flow through the port into the barrel: barrel=" + barrel.tank.getFill()
                    + " tower=" + tower.tanks[1].getFill()); return;
        }

        FluidNodespace.clearAll();
        FractionLayout.Port inputPort = FractionLayout.ports(CORE).get(3);
        BlockPos inputDuctPos = inputPort.pos().relative(inputPort.side());
        BlockPos providerPos = inputDuctPos.relative(inputPort.side());
        helper.setBlock(inputDuctPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(providerPos, FluidRegistration.FLUID_TEST_PROVIDER.get());
        FluidDuctEntity inputDuct = (FluidDuctEntity) helper.getBlockEntity(inputDuctPos);
        FluidTestContent.ProviderEntity provider = (FluidTestContent.ProviderEntity) helper.getBlockEntity(providerPos);
        if (inputDuct == null || provider == null) { helper.fail("Missing HEAVYOIL duct or provider"); return; }
        inputDuct.setFluidType(HbmFluids.HEAVYOIL);
        provider.tank.setTankType(HbmFluids.HEAVYOIL);
        provider.tank.setFill(800);
        tower.tanks[0].setTankType(HbmFluids.HEAVYOIL);
        tower.tanks[0].setFill(0);

        tower.tick();
        inputDuct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        tower.tick();
        FluidNodespace.tick(helper.getLevel());
        if (tower.tanks[0].getFill() != 800 || provider.tank.getFill() != 0) {
            helper.fail("HEAVYOIL did not flow through the west port into the input tank: " + tower.tanks[0].getFill()); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void noGuiMatchesTheOriginal(GameTestHelper helper) {
        Block machine = FractionRegistration.MACHINE_FRACTION_TOWER.get();
        if (machine instanceof MenuProvider) { helper.fail("The original fractioning tower has no GUI, but the block is a MenuProvider"); return; }

        FractionTowerEntity built = buildTower(helper, CORE, FACING);
        if (built == null) { helper.fail("Tower core was not created"); return; }

        Player player = helper.makeMockPlayer();
        InteractionResult result = useAt(helper, CORE, player);
        if (result.consumesAction()) { helper.fail("A right click without a fluid identifier was consumed"); return; }

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemFluidIdentifier.create(HbmFluids.BITUMEN, HbmFluids.NONE));
        result = useAt(helper, CORE, player);
        if (!result.consumesAction() || built.tanks[0].getTankType() != HbmFluids.BITUMEN) {
            helper.fail("The identifier did not retype the input tank on the core"); return;
        }
        helper.succeed();
    }

    private static FractionTowerEntity buildTower(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos anchor = core.relative(facing);
        BlockState state = FractionRegistration.MACHINE_FRACTION_TOWER.get().defaultBlockState().setValue(FractionTowerBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((FractionTowerBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof FractionTowerEntity tower ? tower : null;
    }

    private static InteractionResult useAt(GameTestHelper helper, BlockPos relative, Player player) {
        BlockPos absolute = helper.absolutePos(relative);
        BlockState state = helper.getLevel().getBlockState(absolute);
        return state.use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));
    }

    @SafeVarargs
    private static void expectTraitSet(GameTestHelper helper, HbmFluid fluid, Class<? extends FluidTrait>... classes) {
        List<Class<? extends FluidTrait>> expected = Arrays.asList(classes);
        if (fluid.getTraits().size() != expected.size()) {
            helper.fail(fluid.getName() + " has " + fluid.getTraits().size() + " traits, expected " + expected); return;
        }
        for (Class<? extends FluidTrait> clazz : classes) {
            if (!fluid.hasTrait(clazz)) {
                helper.fail(fluid.getName() + " is missing " + clazz.getSimpleName()); return;
            }
        }
    }

    private static void expectFlammable(GameTestHelper helper, HbmFluid fluid, long energy) {
        FT_Flammable trait = fluid.getTrait(FT_Flammable.class);
        if (trait == null || trait.getHeatEnergy() != energy) {
            helper.fail(fluid.getName() + " flammable energy is not " + energy); return;
        }
    }

    private static void expectPollution(GameTestHelper helper, HbmFluid fluid) {
        FT_Polluting trait = fluid.getTrait(FT_Polluting.class);
        if (trait == null) { helper.fail(fluid.getName() + " has no pollution trait"); return; }
        Float burn = trait.burnMap.get(PollutionType.SOOT);
        Float release = trait.releaseMap.get(PollutionType.POISON);
        if (burn == null || Float.compare(burn, 0.004F) != 0 || release == null || Float.compare(release, 0.00005F) != 0) {
            helper.fail(fluid.getName() + " pollution does not match the original P_OIL"); return;
        }
    }
}
