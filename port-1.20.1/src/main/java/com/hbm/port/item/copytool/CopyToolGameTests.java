package com.hbm.port.item.copytool;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.ducts.DuctEntity;
import com.hbm.port.block.ducts.DuctsRegistration;
import com.hbm.port.block.fluidvalves.FluidValveEntity;
import com.hbm.port.block.fluidvalves.FluidValvesRegistration;
import com.hbm.port.machine.deuterium.DeuteriumExtractorEntity;
import com.hbm.port.machine.deuterium.DeuteriumRegistration;
import com.hbm.port.machine.electrolyser.ElectrolyserEntity;
import com.hbm.port.machine.electrolyser.ElectrolyserRegistration;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import com.hbm.port.machine.storage.MachineFluidTankEntity;
import com.hbm.port.machine.storage.TankRegistration;
import com.hbm.port.machine.workshop.SolderingStationEntity;
import com.hbm.port.machine.workshop.WorkshopRegistration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Game tests of the settings tool ({@code ItemSettingsTool} port) and the
 * {@code IFluidCopiable} wiring. Interactions go through the real item {@code useOn} path
 * with a mock player; every expected value is the original 1.7.10 behaviour.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class CopyToolGameTests {

    private static final BlockPos A = new BlockPos(1, 1, 1);
    private static final BlockPos B = new BlockPos(3, 1, 1);
    private static final BlockPos C = new BlockPos(1, 1, 3);

    private static void check(GameTestHelper helper, boolean condition, String what) {
        if (!condition) helper.fail(what);
    }

    private static ItemStack tool() {
        return new ItemStack(CopyToolRegistration.SETTINGS_TOOL.get());
    }

    private static InteractionResult use(GameTestHelper helper, BlockPos rel, Player player) {
        BlockPos abs = helper.absolutePos(rel);
        var hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        return player.getItemInHand(InteractionHand.MAIN_HAND)
                .useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }

    private static BlockEntity place(GameTestHelper helper, BlockPos rel, net.minecraft.world.level.block.Block block) {
        helper.setBlock(rel, block);
        return helper.getBlockEntity(rel);
    }

    /// REGISTRATION, RECIPE, ASSETS ///

    @GameTest(template = "empty", batch = "copytool1")
    public static void registrationRecipeAndAssetsMatchOriginal(GameTestHelper helper) {
        check(helper, ForgeRegistries.ITEMS.getKey(CopyToolRegistration.SETTINGS_TOOL.get())
                .equals(new ResourceLocation(HbmPort.MOD_ID, "settings_tool")), "item id settings_tool");
        check(helper, CopyToolRegistration.SETTINGS_TOOL.get().getMaxStackSize() == 1, "stack size 1");
        check(helper, CopyToolGameTests.class.getResourceAsStream("/assets/hbm/models/item/settings_tool.json") != null,
                "item model present");
        check(helper, CopyToolGameTests.class.getResourceAsStream("/assets/hbm/textures/item/settings_tool.png") != null,
                "item texture present");

        var recipe = helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation(HbmPort.MOD_ID, "settings_tool")).orElseThrow();
        check(helper, recipe.getResultItem(helper.getLevel().registryAccess())
                .is(CopyToolRegistration.SETTINGS_TOOL.get()), "recipe result");
        check(helper, recipe.getResultItem(helper.getLevel().registryAccess()).getCount() == 1, "recipe count 1");
        var ingredients = recipe.getIngredients();
        check(helper, ingredients.size() == 9, "3x3 pattern");
        String[] expected = {null, "plate_iron", null, "plate_iron", "circuit_analog", "plate_iron",
                "plate_polymer", "plate_polymer", "plate_polymer"};
        for (int i = 0; i < expected.length; i++) {
            if (expected[i] == null) {
                check(helper, ingredients.get(i).isEmpty(), "slot " + i + " empty");
            } else {
                var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, expected[i]));
                check(helper, item != null && ingredients.get(i).test(new ItemStack(item)),
                        "slot " + i + " is " + expected[i]);
            }
        }
        helper.succeed();
    }

    /// COPY/PASTE ROUND TRIPS ///

    @GameTest(template = "empty", batch = "copytool1")
    public static void copyPasteRoundTripOnBarrelsAndMachines(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        BarrelEntity source = (BarrelEntity) place(helper, A, BarrelRegistration.BARREL_STEEL.get());
        BarrelEntity dest = (BarrelEntity) place(helper, B, BarrelRegistration.BARREL_STEEL.get());
        MachineFluidTankEntity tank = (MachineFluidTankEntity) place(helper, C, TankRegistration.MACHINE_FLUIDTANK.get());
        source.tank.setTankType(HbmFluids.WATER);

        ItemStack stack = tool();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setShiftKeyDown(true);
        InteractionResult copyResult = use(helper, A, player);
        check(helper, copyResult == InteractionResult.CONSUME, "barrel copy consumed, was " + copyResult);
        check(helper, stack.hasTag() && stack.getTag().getIntArray("fluidID").length == 1
                && stack.getTag().getIntArray("fluidID")[0] == HbmFluids.WATER.getId(), "copied water id");
        check(helper, "block.hbm.barrel_steel".equals(stack.getTag().getString("tileName")), "tileName stored");
        check(helper, stack.getTag().getInt("copyIndex") == 0 && stack.getTag().getInt("inputDelay") == 0,
                "copyIndex/inputDelay reset");
        var display = stack.getTag().getList("displayInfo", 10);
        check(helper, display.size() == 1 && "hbmfluid.water".equals(display.getCompound(0).getString("info")),
                "displayInfo water line");
        player.setShiftKeyDown(false);

        check(helper, use(helper, B, player) == InteractionResult.CONSUME, "barrel paste consumed");
        check(helper, dest.tank.getTankType() == HbmFluids.WATER, "barrel B retyped to WATER");
        check(helper, use(helper, C, player) == InteractionResult.CONSUME, "tank paste consumed");
        check(helper, tank.getAllTanks()[0].getTankType() == HbmFluids.WATER, "fluid tank retyped to WATER");

        // electrolyser override: paste targets tanks[0], not the second receiving tank tanks[3]
        ElectrolyserEntity electrolyser = (ElectrolyserEntity) place(helper, new BlockPos(3, 1, 3),
                ElectrolyserRegistration.MACHINE_ELECTROLYSER.get());
        check(helper, use(helper, new BlockPos(3, 1, 3), player) == InteractionResult.CONSUME, "electrolyser paste");
        check(helper, electrolyser.getAllTanks()[0].getTankType() == HbmFluids.WATER, "electrolyser tanks[0] is WATER");
        check(helper, electrolyser.getAllTanks()[3].getTankType() != HbmFluids.WATER, "electrolyser tanks[3] untouched");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "copytool1")
    public static void multiTankAltIndexAndKeyCycling(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        DeuteriumExtractorEntity source = (DeuteriumExtractorEntity) place(helper, A,
                DeuteriumRegistration.MACHINE_DEUTERIUM_EXTRACTOR.get());
        BarrelEntity dest = (BarrelEntity) place(helper, B, BarrelRegistration.BARREL_STEEL.get());
        check(helper, source.getAllTanks()[0].getTankType() == HbmFluids.WATER
                && source.getAllTanks()[1].getTankType() == HbmFluids.HEAVYWATER, "extractor tanks WATER/HEAVYWATER");

        ItemStack stack = tool();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setShiftKeyDown(true);
        use(helper, A, player);
        player.setShiftKeyDown(false);
        int[] ids = stack.getTag().getIntArray("fluidID");
        check(helper, ids.length == 2 && ids[0] == HbmFluids.WATER.getId()
                && ids[1] == HbmFluids.HEAVYWATER.getId(), "copied both ids in tank order");

        // index 0 paste
        use(helper, B, player);
        check(helper, dest.tank.getTankType() == HbmFluids.WATER, "index 0 pastes WATER");

        // alt cycle through the real inventory tick
        var toolItem = (ItemSettingsTool) stack.getItem();
        CopyToolKeys.set(player, true, false);
        for (int i = 0; i < 6; i++) toolItem.inventoryTick(stack, helper.getLevel(), player, 0, true);
        CopyToolKeys.set(player, false, false);
        check(helper, stack.getTag().getInt("copyIndex") == 1, "alt cycling advanced copyIndex to 1");

        use(helper, B, player);
        check(helper, dest.tank.getTankType() == HbmFluids.HEAVYWATER, "index 1 pastes HEAVYWATER");
        helper.succeed();
    }

    /// INFO, SOURCE STRINGS ///

    @GameTest(template = "empty", batch = "copytool1")
    public static void infoForDisplayAndSourceStrings(GameTestHelper helper) {
        DeuteriumExtractorEntity extractor = (DeuteriumExtractorEntity) place(helper, A,
                DeuteriumRegistration.MACHINE_DEUTERIUM_EXTRACTOR.get());
        String[] info = extractor.infoForDisplay(helper.getLevel(), helper.absolutePos(A));
        check(helper, info != null && info.length == 2
                && "hbmfluid.water".equals(info[0]) && "hbmfluid.heavywater".equals(info[1]),
                "extractor info lines");
        check(helper, "block.hbm.machine_deuterium_extractor".equals(
                extractor.getSettingsSourceID(DeuteriumRegistration.MACHINE_DEUTERIUM_EXTRACTOR.get())),
                "source id is the description id");
        check(helper, !extractor.getSettingsSourceDisplay(
                DeuteriumRegistration.MACHINE_DEUTERIUM_EXTRACTOR.get()).isEmpty(), "source display resolves");
        helper.succeed();
    }

    /// PIPES / VALVES ///

    @GameTest(template = "empty", batch = "copytool1")
    public static void pipePasteAndCtrlRecursion(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        BarrelEntity source = (BarrelEntity) place(helper, new BlockPos(1, 1, 3), BarrelRegistration.BARREL_STEEL.get());
        source.tank.setTankType(HbmFluids.OIL);
        DuctEntity ductA = (DuctEntity) place(helper, new BlockPos(2, 1, 1), DuctsRegistration.BOX.get());
        DuctEntity ductB = (DuctEntity) place(helper, new BlockPos(3, 1, 1), DuctsRegistration.BOX.get());
        FluidValveEntity valve = (FluidValveEntity) place(helper, new BlockPos(1, 1, 1),
                FluidValvesRegistration.FLUID_VALVE.get());
        ductA.setFluidType(HbmFluids.WATER);
        ductB.setFluidType(HbmFluids.WATER);

        ItemStack stack = tool();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setShiftKeyDown(true);
        use(helper, new BlockPos(1, 1, 3), player);
        player.setShiftKeyDown(false);
        check(helper, stack.hasTag() && stack.getTag().getIntArray("fluidID")[0] == HbmFluids.OIL.getId(),
                "copied OIL");

        // plain paste retypes only the clicked duct
        use(helper, new BlockPos(2, 1, 1), player);
        check(helper, ductA.getFluidType() == HbmFluids.OIL, "duct A retyped OIL");
        check(helper, ductB.getFluidType() == HbmFluids.WATER, "duct B untouched without ctrl");
        ductA.setFluidType(HbmFluids.WATER);

        // ctrl paste retypes the matching run recursively (64 loops)
        CopyToolKeys.set(player, false, true);
        use(helper, new BlockPos(2, 1, 1), player);
        CopyToolKeys.set(player, false, false);
        check(helper, ductA.getFluidType() == HbmFluids.OIL && ductB.getFluidType() == HbmFluids.OIL,
                "ctrl paste recursed over both ducts");

        // valve paste follows the same pipe semantics
        use(helper, new BlockPos(1, 1, 1), player);
        check(helper, valve.getFluidType() == HbmFluids.OIL, "valve retyped OIL");
        helper.succeed();
    }

    /// NON-COPIABLE AND RECEIVER-ONLY QUIRKS ///

    @GameTest(template = "empty", batch = "copytool1")
    public static void nonCopiableAndReceiverOnlyTargetsBehaveAsOriginal(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        helper.setBlock(A, Blocks.STONE);
        BarrelEntity source = (BarrelEntity) place(helper, B, BarrelRegistration.BARREL_STEEL.get());
        source.tank.setTankType(HbmFluids.WATER);
        SolderingStationEntity station = (SolderingStationEntity) place(helper, C,
                WorkshopRegistration.SOLDERING_STATION.get());
        HbmFluid stationBefore = station.getAllTanks()[0].getTankType();

        ItemStack stack = tool();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setShiftKeyDown(true);
        check(helper, use(helper, A, player) == InteractionResult.PASS, "stone copy passes through");
        check(helper, !stack.hasTag(), "stone copy stores nothing");
        player.setShiftKeyDown(false);

        // copy a real snapshot, then paste onto the receiver-only station: original no-op
        player.setShiftKeyDown(true);
        use(helper, B, player);
        player.setShiftKeyDown(false);
        check(helper, stack.hasTag(), "barrel copy stored");
        use(helper, C, player);
        check(helper, station.getAllTanks()[0].getTankType() == stationBefore,
                "receiver-only paste is a no-op");

        // empty-hand tool use on a copiable block without a snapshot does nothing
        ItemStack fresh = tool();
        player.setItemInHand(InteractionHand.MAIN_HAND, fresh);
        InteractionResult pasteResult = use(helper, B, player);
        check(helper, pasteResult == InteractionResult.CONSUME, "empty paste consumed, was " + pasteResult);
        check(helper, source.tank.getTankType() == HbmFluids.WATER, "empty paste changed nothing");
        check(helper, List.of(stack, fresh).stream().allMatch(s -> s.getItem() == CopyToolRegistration.SETTINGS_TOOL.get()),
                "tool identity");
        helper.succeed();
    }
}
