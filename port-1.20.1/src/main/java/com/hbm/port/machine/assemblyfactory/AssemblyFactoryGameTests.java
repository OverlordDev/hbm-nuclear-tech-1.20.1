package com.hbm.port.machine.assemblyfactory;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.assembly.BlueprintItem;
import com.hbm.port.material.Components;
import com.hbm.port.material.NuclearMaterials;
import com.hbm.port.material.circuit.CircuitRegistration;
import com.hbm.port.material.circuit.CircuitType;
import com.hbm.port.material.missing2.MissingItems2Registration;
import com.hbm.port.material.parts2.Parts2Registration;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class AssemblyFactoryGameTests {
    private static final BlockPos ANCHOR = new BlockPos(1, 1, 1);
    private static final BlockPos LAYOUT_CORE = new BlockPos(4, 1, 4);
    private static final String RECIPE_COPPER = "hbm:assembly_factory/plate_copper";
    private static final String RECIPE_IRON = "hbm:assembly_factory/plate_iron";

    @GameTest(template = "empty")
    public static void registrationsAndRecipeType(GameTestHelper helper) {
        if (AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY.get() == null
                || AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY_ITEM.get() == null
                || AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY_PART.get() == null
                || AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY_ENTITY.get() == null
                || AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY_PART_ENTITY.get() == null
                || AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY_MENU.get() == null) {
            helper.fail("The assembly factory registrations are incomplete");
            return;
        }

        AssemblyFactoryEntity probe = new AssemblyFactoryEntity(BlockPos.ZERO, AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY.get().defaultBlockState());
        if (probe.getType() != AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY_ENTITY.get() || probe.getContainerSize() != 60) {
            helper.fail("The assembly factory block entity type or slot count is wrong");
            return;
        }
        if (probe.canCool() || probe.water.getFill() != 0 || probe.steam.getFill() != 0
                || probe.getAllTanks().length != 10 || probe.getReceivingTanks().length != 5 || probe.getSendingTanks().length != 5) {
            helper.fail("The fresh factory tanks are wrong");
            return;
        }
        if (!"hbm:assembly_factory".equals(AssemblyFactoryRegistration.FACTORY_TYPE.get().toString())) {
            helper.fail("The factory recipe type is not hbm:assembly_factory");
            return;
        }
        AssemblyFactoryRecipe copper = recipe(helper, RECIPE_COPPER);
        if (copper.getType() != AssemblyFactoryRegistration.FACTORY_TYPE.get() || copper.getSerializer() != AssemblyFactoryRegistration.FACTORY_SERIALIZER.get()) {
            helper.fail("The factory recipe is not an hbm:assembly_factory recipe");
            return;
        }
        if (AssemblyFactoryRecipes.all(helper.getLevel()).size() != 35) {
            helper.fail("Expected the thirty-five ported factory recipes, got " + AssemblyFactoryRecipes.all(helper.getLevel()).size());
            return;
        }
        if (AssemblyFactoryRecipes.inGroup(helper.getLevel(), AssemblyFactoryRecipes.GROUP_CYCLOTRON).size() != 4) {
            helper.fail("The cyclotron auto-switch group is incomplete");
            return;
        }
        if (!Arrays.equals(AssemblyFactoryLayout.DIMENSIONS, new int[]{2, 0, 2, 2, 2, 2}) || AssemblyFactoryLayout.VOLUME != 75
                || AssemblyFactoryLayout.OFFSET != 2 || AssemblyFactoryLayout.RADIUS != 2
                || AssemblyFactoryLayout.occupiedPositions(BlockPos.ZERO).size() != 75
                || AssemblyFactoryLayout.portPositions(BlockPos.ZERO).size() != 16) {
            helper.fail("The original multiblock dimensions, offset or ports were not kept");
            return;
        }
        helper.succeed();
    }

    /** The exact original {@code ass.platecopper} entry and one full process cycle at Speed III. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void exactFactoryRecipeAndCompletion(GameTestHelper helper) {
        AssemblyFactoryRecipe copper = recipe(helper, RECIPE_COPPER);
        if (copper.duration() != 60 || copper.power() != 100L || copper.inputCount() != 1 || copper.count(0) != 1
                || !AssemblyFactoryRecipes.POOL_PLATES.equals(copper.pool()) || !AssemblyFactoryRecipes.GROUP_PLATES.equals(copper.group())
                || !copper.output().is(HbmPort.PLATE_COPPER.get())) {
            helper.fail("plate_copper does not carry the original duration/power/pool/group/output values");
            return;
        }

        AssemblyFactoryEntity entity = setup(helper);
        entity.module(0).setRecipe(RECIPE_COPPER, false);
        entity.setItem(AssemblyFactoryEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get()));
        entity.setItem(AssemblyFactoryEntity.SLOT_UPGRADE, new ItemStack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        entity.water.setFill(4_000);
        entity.setPower(100_000L);

        for (int tick = 0; tick < 15; tick++) tick(helper, entity);
        if (!entity.getItem(AssemblyFactoryEntity.SLOT_OUTPUT).isEmpty() || entity.module(0).progress() <= 0.99D) {
            helper.fail("Speed III produced before the original double-precision completion tick");
            return;
        }
        if (entity.getPower() != 88_000L || entity.water.getFill() != 2_500 || entity.steam.getFill() != 1_500) {
            helper.fail("The first fifteen Speed III ticks used the wrong power or coolant");
            return;
        }

        tick(helper, entity);
        ItemStack output = entity.getItem(AssemblyFactoryEntity.SLOT_OUTPUT);
        if (!output.is(HbmPort.PLATE_COPPER.get()) || output.getCount() != 1 || entity.module(0).progress() != 0D) {
            helper.fail("The sixteenth tick did not produce one copper plate");
            return;
        }
        if (!entity.getItem(AssemblyFactoryEntity.SLOT_INPUT).isEmpty() || entity.getPower() != 87_200L
                || entity.water.getFill() != 2_400 || entity.steam.getFill() != 1_600) {
            helper.fail("The completion no longer matches the original consumption");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void noPowerMeansNoProgress(GameTestHelper helper) {
        AssemblyFactoryEntity entity = setup(helper);
        entity.module(0).setRecipe(RECIPE_COPPER, false);
        entity.setItem(AssemblyFactoryEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get()));
        entity.water.setFill(4_000);
        entity.setPower(199L);

        for (int tick = 0; tick < 20; tick++) tick(helper, entity);
        if (entity.module(0).progress() != 0D || entity.getPower() != 199L || entity.module(0).didProcess()
                || !entity.getItem(AssemblyFactoryEntity.SLOT_OUTPUT).isEmpty()) {
            helper.fail("The factory processed below the doubled recipe power draw");
            return;
        }
        if (entity.water.getFill() != 4_000 || entity.steam.getFill() != 0) {
            helper.fail("The factory consumed coolant without processing");
            return;
        }

        entity.setPower(200L);
        tick(helper, entity);
        if (entity.getPower() != 0L || Math.abs(entity.module(0).progress() - 2D / 60D) > 1E-9 || !entity.module(0).didProcess()) {
            helper.fail("The factory did not start at exactly twice the recipe power draw");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fullOutputMeansNoProgress(GameTestHelper helper) {
        AssemblyFactoryEntity entity = setup(helper);
        entity.module(0).setRecipe(RECIPE_COPPER, false);
        entity.setItem(AssemblyFactoryEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get()));
        entity.setItem(AssemblyFactoryEntity.SLOT_OUTPUT, new ItemStack(Items.DIRT));
        entity.water.setFill(4_000);
        entity.setPower(100_000L);

        for (int tick = 0; tick < 10; tick++) tick(helper, entity);
        if (entity.module(0).progress() != 0D || entity.getPower() != 100_000L || !entity.getItem(AssemblyFactoryEntity.SLOT_OUTPUT).is(Items.DIRT)) {
            helper.fail("An incompatible output did not block the module");
            return;
        }

        entity.setItem(AssemblyFactoryEntity.SLOT_OUTPUT, new ItemStack(HbmPort.PLATE_COPPER.get(), 63));
        tick(helper, entity);
        if (entity.module(0).progress() <= 0D) {
            helper.fail("A 63/64 output did not accept one more plate");
            return;
        }

        entity.setItem(AssemblyFactoryEntity.SLOT_OUTPUT, new ItemStack(HbmPort.PLATE_COPPER.get(), 64));
        tick(helper, entity);
        if (entity.module(0).progress() != 0D || entity.getPower() != 99_800L) {
            helper.fail("A full output stack did not block the module");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void speedAndPowerUpgradeMath(GameTestHelper helper) {
        AssemblyFactoryEntity entity = setup(helper);
        entity.module(0).setRecipe(RECIPE_COPPER, false);
        entity.setItem(AssemblyFactoryEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get()));
        entity.setItem(AssemblyFactoryEntity.SLOT_UPGRADE, new ItemStack(AssemblyRegistration.UPGRADE_POWER_3.get()));
        entity.water.setFill(4_000);
        entity.setPower(100_000L);

        for (int tick = 0; tick < 30; tick++) tick(helper, entity);
        if (!entity.getItem(AssemblyFactoryEntity.SLOT_OUTPUT).isEmpty() || entity.module(0).progress() <= 0.99D) {
            helper.fail("Power III finished before the original completion tick");
            return;
        }
        tick(helper, entity);
        if (!entity.getItem(AssemblyFactoryEntity.SLOT_OUTPUT).is(HbmPort.PLATE_COPPER.get()) || entity.getPower() != 98_450L
                || entity.water.getFill() != 900 || entity.steam.getFill() != 3_100) {
            helper.fail("Power III did not use the original x0.5 power and x2 speed values");
            return;
        }

        entity.clearContent();
        entity.water.setFill(4_000);
        entity.steam.setFill(0);
        entity.setItem(AssemblyFactoryEntity.SLOT_TEMPLATE, BlueprintItem.make(AssemblyFactoryRecipes.POOL_PLATES));
        entity.module(0).setRecipe(RECIPE_COPPER, false);
        entity.setItem(AssemblyFactoryEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get()));
        entity.setItem(AssemblyFactoryEntity.SLOT_UPGRADE, new ItemStack(AssemblyRegistration.UPGRADE_OVERDRIVE_1.get()));
        entity.setPower(100_000L);
        for (int tick = 0; tick < 15; tick++) tick(helper, entity);
        if (!entity.getItem(AssemblyFactoryEntity.SLOT_OUTPUT).isEmpty()) {
            helper.fail("Overdrive I finished before the original completion tick");
            return;
        }
        tick(helper, entity);
        if (!entity.getItem(AssemblyFactoryEntity.SLOT_OUTPUT).is(HbmPort.PLATE_COPPER.get()) || entity.getPower() != 86_144L) {
            helper.fail("Overdrive I did not use the original speed/power values");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fluidRecipeUsesTheModuleTank(GameTestHelper helper) {
        AssemblyFactoryRecipe mirv = recipe(helper, "hbm:assembly_factory/warhead_mirv");
        if (mirv.duration() != 600 || mirv.power() != 100L || mirv.inputFluid() != HbmFluids.DEUTERIUM
                || mirv.inputFluidAmount() != 4_000 || mirv.outputFluid() != null
                || mirv.inputCount() != 5 || mirv.count(0) != 12 || mirv.count(2) != 8) {
            helper.fail("warhead_mirv does not carry the original 600 t / 100 HE / 4000 mB deuterium values");
            return;
        }

        AssemblyFactoryEntity entity = setup(helper);
        entity.module(0).setRecipe("hbm:assembly_factory/warhead_mirv", false);
        entity.setItem(AssemblyFactoryEntity.SLOT_INPUT, new ItemStack(Parts2Registration.item("plate_cast_titanium"), 12));
        entity.setItem(AssemblyFactoryEntity.SLOT_INPUT + 1, new ItemStack(Parts2Registration.item("plate_cast_lead"), 6));
        entity.setItem(AssemblyFactoryEntity.SLOT_INPUT + 2, new ItemStack(NuclearMaterials.item("billet_pu239"), 8));
        entity.setItem(AssemblyFactoryEntity.SLOT_INPUT + 3, new ItemStack(MissingItems2Registration.item("ball_tatb"), 12));
        entity.setItem(AssemblyFactoryEntity.SLOT_INPUT + 4, new ItemStack(CircuitRegistration.item(CircuitType.CONTROLLER_ADVANCED), 2));
        entity.water.setFill(4_000);
        entity.setPower(100_000L);

        tick(helper, entity);
        if (entity.module(0).progress() != 0D || entity.module(0).didProcess() || entity.getPower() != 100_000L
                || entity.inputTanks[0].getTankType() != HbmFluids.DEUTERIUM || entity.inputTanks[0].getMaxFill() != 8_000) {
            helper.fail("The module tank was not conformed to the recipe fluid");
            return;
        }

        entity.inputTanks[0].setFill(3_999);
        tick(helper, entity);
        if (entity.module(0).progress() != 0D || entity.getPower() != 100_000L) {
            helper.fail("The module processed with one mB of deuterium missing");
            return;
        }

        entity.inputTanks[0].setFill(4_000);
        tick(helper, entity);
        if (entity.module(0).progress() <= 0D || !entity.module(0).didProcess() || entity.getPower() != 99_800L
                || entity.inputTanks[0].getFill() != 4_000) {
            helper.fail("The module did not start with a full fluid tank");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void noCoolantMeansNoProgress(GameTestHelper helper) {
        AssemblyFactoryEntity entity = setup(helper);
        entity.module(0).setRecipe(RECIPE_COPPER, false);
        entity.setItem(AssemblyFactoryEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get()));
        entity.setPower(100_000L);

        for (int tick = 0; tick < 10; tick++) tick(helper, entity);
        if (entity.module(0).progress() != 0D || entity.getPower() != 100_000L || entity.module(0).didProcess()) {
            helper.fail("The factory processed without water");
            return;
        }

        entity.water.setFill(100);
        tick(helper, entity);
        if (entity.module(0).progress() <= 0D || entity.getPower() != 99_800L || entity.water.getFill() != 0 || entity.steam.getFill() != 100) {
            helper.fail("One processing tick did not consume exactly 100 mB of water");
            return;
        }
        tick(helper, entity);
        if (entity.module(0).progress() != 0D || entity.getPower() != 99_800L) {
            helper.fail("The module kept running without water");
            return;
        }

        entity.water.setFill(4_000);
        entity.steam.setFill(3_950);
        tick(helper, entity);
        if (entity.getPower() != 99_800L) {
            helper.fail("The module processed while the steam tank was nearly full");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void fourModulesRunIndependently(GameTestHelper helper) {
        AssemblyFactoryEntity entity = setup(helper);
        entity.module(0).setRecipe(RECIPE_COPPER, false);
        entity.setItem(AssemblyFactoryEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get()));
        int ironTemplate = AssemblyFactoryEntity.SLOT_TEMPLATE + AssemblyFactoryEntity.MODULE_SLOTS;
        int ironInput = AssemblyFactoryEntity.SLOT_INPUT + AssemblyFactoryEntity.MODULE_SLOTS;
        entity.setItem(ironTemplate, BlueprintItem.make(AssemblyFactoryRecipes.POOL_PLATES));
        entity.module(1).setRecipe(RECIPE_IRON, false);
        entity.setItem(ironInput, new ItemStack(Items.IRON_INGOT));
        entity.setItem(AssemblyFactoryEntity.SLOT_UPGRADE, new ItemStack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        entity.water.setFill(4_000);
        entity.setPower(1_000_000L);

        for (int tick = 0; tick < 16; tick++) tick(helper, entity);
        if (!entity.getItem(AssemblyFactoryEntity.SLOT_OUTPUT).is(HbmPort.PLATE_COPPER.get())
                || !entity.getItem(AssemblyFactoryEntity.SLOT_OUTPUT + AssemblyFactoryEntity.MODULE_SLOTS).is(Components.PLATE_IRON.get())) {
            helper.fail("Two modules did not produce their own recipes");
            return;
        }
        if (entity.module(2).progress() != 0D || entity.module(3).progress() != 0D
                || entity.getMaxPower() != AssemblyFactoryEntity.BASE_MAX_POWER) {
            helper.fail("Idle modules or the energy buffer floor are wrong");
            return;
        }
        if (entity.getPower() != 1_000_000L - 16L * 800L * 2L || entity.water.getFill() != 4_000 - 16 * 200 || entity.steam.getFill() != 16 * 200) {
            helper.fail("Two modules did not consume the original per-module power and coolant");
            return;
        }

        int[] expected = {5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17,
                19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31,
                33, 34, 35, 36, 37, 38, 39, 40, 41, 42, 43, 44, 45,
                47, 48, 49, 50, 51, 52, 53, 54, 55, 56, 57, 58, 59};
        for (Direction side : Direction.values()) {
            if (!Arrays.equals(entity.getSlotsForFace(side), expected)) {
                helper.fail("The accessible slot list is wrong on side " + side);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blueprintPoolGatesEachModule(GameTestHelper helper) {
        AssemblyFactoryEntity entity = setup(helper);
        entity.clearContent();
        entity.module(0).setRecipe(RECIPE_COPPER, false);
        entity.setItem(AssemblyFactoryEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get()));
        entity.water.setFill(4_000);
        entity.setPower(100_000L);
        tick(helper, entity);
        if (RECIPE_COPPER.equals(entity.module(0).recipeId()) || entity.module(0).progress() != 0D) {
            helper.fail("A pooled recipe ran without a blueprint");
            return;
        }

        entity.setItem(AssemblyFactoryEntity.SLOT_TEMPLATE, BlueprintItem.make("alt.other"));
        entity.module(0).setRecipe(RECIPE_COPPER, false);
        tick(helper, entity);
        if (RECIPE_COPPER.equals(entity.module(0).recipeId())) {
            helper.fail("A recipe from another blueprint pool was accepted");
            return;
        }

        entity.setItem(AssemblyFactoryEntity.SLOT_TEMPLATE, BlueprintItem.make(AssemblyFactoryRecipes.POOL_PLATES));
        tick(helper, entity);
        if (!entity.module(0).recipeId().equals(firstAvailable(helper))) {
            helper.fail("A matching blueprint did not select the first available recipe");
            return;
        }
        entity.module(1).setRecipe(RECIPE_IRON, false);
        int ironTemplate = AssemblyFactoryEntity.SLOT_TEMPLATE + AssemblyFactoryEntity.MODULE_SLOTS;
        int ironInput = AssemblyFactoryEntity.SLOT_INPUT + AssemblyFactoryEntity.MODULE_SLOTS;
        entity.setItem(ironTemplate, BlueprintItem.make(AssemblyFactoryRecipes.POOL_PLATES));
        entity.setItem(ironInput, new ItemStack(Items.IRON_INGOT));
        tick(helper, entity);
        if (entity.module(1).progress() <= 0D || !entity.module(1).didProcess()) {
            helper.fail("The matching blueprint pool did not unlock the module");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menuKeepsOriginalSlotsAndData(GameTestHelper helper) {
        AssemblyFactoryEntity entity = setup(helper);
        entity.module(0).setRecipe(RECIPE_COPPER, false);
        entity.setItem(AssemblyFactoryEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get()));
        entity.water.setFill(4_000);
        entity.setPower(54_321L);
        for (int tick = 0; tick < 20; tick++) tick(helper, entity);

        Player player = helper.makeMockPlayer();
        AssemblyFactoryMenu menu = new AssemblyFactoryMenu(0, player.getInventory(), entity, entity.data());
        if (menu.slots.size() != 96) {
            helper.fail("The menu has " + menu.slots.size() + " slots instead of 96");
            return;
        }
        int[][] expected = {{0, 234, 112}, {1, 214, 149}, {2, 214, 167}, {3, 214, 185}, {4, 25, 54}, {5, 7, 20},
                {10, 87, 20}, {11, 7, 36}, {16, 87, 36}, {17, 87, 54}, {18, 134, 54}, {32, 25, 110}, {46, 134, 110},
                {59, 196, 110}, {60, 33, 158}, {68, 177, 158}, {69, 33, 176}, {86, 177, 194}, {87, 33, 216},
                {95, 177, 216}};
        for (int[] entry : expected) {
            if (menu.getSlot(entry[0]).x != entry[1] || menu.getSlot(entry[0]).y != entry[2]) {
                helper.fail("Slot " + entry[0] + " is at the wrong position");
                return;
            }
        }
        if (!menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT)) || menu.getSlot(1).mayPlace(new ItemStack(Items.DIRT))) {
            helper.fail("Battery or upgrade slot validation is wrong");
            return;
        }
        if (!menu.getSlot(4).mayPlace(BlueprintItem.make(AssemblyFactoryRecipes.POOL_PLATES))
                || !menu.getSlot(5).mayPlace(new ItemStack(HbmPort.INGOT_COPPER.get()))
                || menu.getSlot(17).mayPlace(new ItemStack(HbmPort.PLATE_COPPER.get()))) {
            helper.fail("Module slot validation is wrong");
            return;
        }
        if (menu.power() != 50_321L || menu.moduleProgress(0) != 667 || !menu.moduleActive(0) || !menu.canCool()
                || menu.waterFill() != 2_000 || menu.steamFill() != 2_000) {
            helper.fail("The menu data slots do not mirror the original fields");
            return;
        }
        entity.module(0).setRecipe(null, false);
        if (!menu.clickMenuButton(player, 0) || !entity.module(0).recipeId().equals(firstAvailable(helper)) || menu.moduleRecipeIndex(0) != 0) {
            helper.fail("The module selector button did not cycle the recipe");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void saveAndLoadKeepsEverything(GameTestHelper helper) {
        AssemblyFactoryEntity entity = setup(helper);
        entity.module(0).setRecipe(RECIPE_COPPER, false);
        entity.module(2).setRecipe(RECIPE_IRON, false);
        int ironTemplate = AssemblyFactoryEntity.SLOT_TEMPLATE + 2 * AssemblyFactoryEntity.MODULE_SLOTS;
        entity.setItem(ironTemplate, BlueprintItem.make(AssemblyFactoryRecipes.POOL_PLATES));
        entity.setItem(AssemblyFactoryEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get(), 3));
        entity.water.setFill(1_234);
        entity.steam.setFill(567);
        entity.setPower(54_321L);
        for (int tick = 0; tick < 7; tick++) tick(helper, entity);
        entity.inputTanks[1].setTankType(HbmFluids.STEAM);
        entity.inputTanks[1].setFill(111);
        entity.outputTanks[1].setTankType(HbmFluids.STEAM);
        entity.outputTanks[1].setFill(222);

        BlockPos pos = helper.absolutePos(ANCHOR);
        CompoundTag tag = entity.saveWithFullMetadata();
        AssemblyFactoryEntity restored = new AssemblyFactoryEntity(pos, entity.getBlockState());
        restored.load(tag);

        if (restored.getPower() != 52_921L || restored.getMaxPower() != AssemblyFactoryEntity.BASE_MAX_POWER
                || Math.abs(restored.module(0).progress() - 7D / 30D) > 1E-9) {
            helper.fail("Power, maxPower or module progress did not survive save and reload");
            return;
        }
        if (!RECIPE_COPPER.equals(restored.module(0).recipeId()) || !RECIPE_IRON.equals(restored.module(2).recipeId())) {
            helper.fail("The module recipes did not survive save and reload");
            return;
        }
        if (restored.getItem(AssemblyFactoryEntity.SLOT_INPUT).getCount() != 3
                || !AssemblyFactoryRecipes.POOL_PLATES.equals(BlueprintItem.pool(restored.getItem(AssemblyFactoryEntity.SLOT_TEMPLATE)))) {
            helper.fail("Items or the blueprint did not survive save and reload");
            return;
        }
        if (restored.water.getFill() != 534 || restored.steam.getFill() != 1_267
                || restored.inputTanks[1].getFill() != 111 || restored.outputTanks[1].getFill() != 222
                || restored.inputTanks[1].getTankType() != HbmFluids.STEAM) {
            helper.fail("Tanks did not survive save and reload");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "assemblyfactory_layout", timeoutTicks = 200)
    public static void multiblockPlacementAndRemoval(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        BlockPos core = helper.absolutePos(LAYOUT_CORE);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            place(helper, player, core, facing);
            int parts = 0;
            int ports = 0;
            for (BlockPos pos : AssemblyFactoryLayout.occupiedPositions(core)) {
                if (pos.equals(core)) continue;
                BlockState partState = helper.getLevel().getBlockState(pos);
                if (!partState.is(AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY_PART.get())
                        || !AssemblyFactoryPartBlock.core(pos, partState).equals(core)) {
                    helper.fail("Missing or misplaced factory part at " + pos + " for " + facing);
                    return;
                }
                parts++;
                if (partState.getValue(AssemblyFactoryPartBlock.PORT)) ports++;
            }
            if (parts != 74 || ports != 16) {
                helper.fail("The factory assembled " + parts + " parts and " + ports + " ports");
                return;
            }

            BlockPos portPos = core.offset(2, 0, 0);
            if (!AssemblyFactoryLayout.portPositions(core).contains(portPos)
                    || !(helper.getLevel().getBlockEntity(portPos) instanceof AssemblyFactoryPartEntity part)
                    || part.getEnergyHandler() != helper.getLevel().getBlockEntity(core)
                    || part.getFluidCore() != helper.getLevel().getBlockEntity(core)) {
                helper.fail("A ring port does not resolve the factory core");
                return;
            }
            if (helper.getLevel().getBlockEntity(core.offset(0, 2, 0)) != null) {
                helper.fail("A non-port shell unexpectedly owns a block entity");
                return;
            }
            if (AssemblyFactoryLayout.coolantPositions(core, facing).size() != 4
                    || AssemblyFactoryLayout.ioPositions(core, facing).size() != 4) {
                helper.fail("The original coolant or IO port count is wrong");
                return;
            }
            clear(helper, core);
        }

        place(helper, player, core, Direction.NORTH);
        helper.getLevel().destroyBlock(core.offset(0, 2, 0), false);
        for (BlockPos pos : AssemblyFactoryLayout.occupiedPositions(core)) {
            if (helper.getLevel().getBlockState(pos).is(AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY.get())
                    || helper.getLevel().getBlockState(pos).is(AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY_PART.get())) {
                helper.fail("Breaking a shell left the factory behind");
                return;
            }
        }
        helper.succeed();
    }

    private static void place(GameTestHelper helper, Player player, BlockPos core, Direction facing) {
        BlockPos anchor = core.relative(facing, 2);
        player.setYRot(yawFor(facing));
        player.setYHeadRot(yawFor(facing));
        ItemStack stack = new ItemStack(AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY_ITEM.get());
        BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(anchor), Direction.UP, anchor, false));
        InteractionResult result = ((BlockItem) AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY_ITEM.get()).place(context);
        if (!result.consumesAction() || !helper.getLevel().getBlockState(core).is(AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY.get())) {
            throw new IllegalStateException("The factory did not assemble for facing " + facing);
        }
        if (helper.getLevel().getBlockState(core).getValue(AssemblyFactoryBlock.FACING) != facing) {
            throw new IllegalStateException("The factory facing is wrong for " + facing);
        }
    }

    private static void clear(GameTestHelper helper, BlockPos core) {
        for (BlockPos pos : AssemblyFactoryLayout.occupiedPositions(core)) {
            helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
    }

    private static AssemblyFactoryEntity setup(GameTestHelper helper) {
        helper.setBlock(ANCHOR, AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY.get());
        AssemblyFactoryEntity entity = (AssemblyFactoryEntity) helper.getBlockEntity(ANCHOR);
        if (entity == null) throw new IllegalStateException("Missing assembly factory block entity");
        entity.setItem(AssemblyFactoryEntity.SLOT_TEMPLATE, BlueprintItem.make(AssemblyFactoryRecipes.POOL_PLATES));
        return entity;
    }

    private static AssemblyFactoryRecipe recipe(GameTestHelper helper, String id) {
        return (AssemblyFactoryRecipe) helper.getLevel().getRecipeManager().byKey(new ResourceLocation(id))
                .orElseThrow(() -> new IllegalStateException("Missing recipe " + id));
    }

    /** Id of the first recipe the plate blueprint exposes, i.e. the module's auto-selection. */
    private static String firstAvailable(GameTestHelper helper) {
        return AssemblyFactoryRecipes.available(helper.getLevel(), AssemblyFactoryRecipes.POOL_PLATES).get(0).getId().toString();
    }

    private static void tick(GameTestHelper helper, AssemblyFactoryEntity entity) {
        BlockPos pos = entity.getBlockPos();
        AssemblyFactoryEntity.serverTick(helper.getLevel(), pos, helper.getLevel().getBlockState(pos), entity);
    }

    private static float yawFor(Direction facing) {
        return switch (facing) {
            case NORTH -> 0F;
            case EAST -> 90F;
            case SOUTH -> 180F;
            case WEST -> 270F;
            default -> 0F;
        };
    }
}
