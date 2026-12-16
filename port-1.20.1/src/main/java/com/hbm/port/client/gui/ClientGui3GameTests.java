package com.hbm.port.client.gui;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.client.gui.MoltenColumnSpec.Segment;
import com.hbm.port.client.gui.MoltenColumnSpec.Stack;
import com.hbm.port.machine.assembly.AssemblyEntity;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import com.hbm.port.machine.assembly.AssemblyRecipes;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.assemblyfactory.AssemblyFactoryEntity;
import com.hbm.port.machine.assemblyfactory.AssemblyFactoryMenu;
import com.hbm.port.machine.assemblyfactory.AssemblyFactoryRecipe;
import com.hbm.port.machine.assemblyfactory.AssemblyFactoryRecipes;
import com.hbm.port.machine.chemical.ChemicalPlantEntity;
import com.hbm.port.machine.chemical.ChemicalPlantMenu;
import com.hbm.port.machine.chemical.ChemicalPlantRecipe;
import com.hbm.port.machine.chemical.ChemicalPlantRecipes;
import com.hbm.port.machine.chemfactory.GhostItems;
import com.hbm.port.machine.cyclotron.PurexEntity;
import com.hbm.port.machine.cyclotron.PurexRecipe;
import com.hbm.port.machine.cyclotron.PurexRecipes;
import com.hbm.port.machine.foundry.CrucibleEntity;
import com.hbm.port.machine.foundry.CrucibleMenu;
import com.hbm.port.machine.foundry.CrucibleRecipes;
import com.hbm.port.machine.foundry.MatsFormat;
import com.hbm.port.machine.foundry.MoltenMaterial;
import com.hbm.port.machine.foundry.MoltenMaterials;
import com.hbm.port.machine.foundry.MoltenStack;
import com.hbm.port.machine.fusion.FusionForgeRecipes;
import com.hbm.port.machine.fusion.FusionPlasmaForgeEntity;
import com.hbm.port.machine.fusion.FusionPlasmaForgeMenu;
import com.hbm.port.machine.orbusprecass.PrecAssEntity;
import com.hbm.port.machine.orbusprecass.PrecAssRecipe;
import com.hbm.port.machine.orbusprecass.PrecAssRecipes;
import com.hbm.port.machine.oreproc.ArcFurnaceEntity;
import com.hbm.port.machine.oreproc.ArcFurnaceMenu;
import com.hbm.port.machine.pyrocoker.PyroOvenEntity;
import com.hbm.port.machine.pyrocoker.PyroOvenMenu;
import com.hbm.port.machine.silex.SilexDisplay;
import com.hbm.port.machine.silex.SilexEntity;
import com.hbm.port.machine.silex.SilexMenu;
import com.hbm.port.machine.silex.SilexRecipes;
import com.hbm.port.machine.welder.ArcWelderEntity;
import com.hbm.port.machine.welder.ArcWelderMenu;
import com.hbm.port.machine.workshop.SolderingStationEntity;
import com.hbm.port.machine.workshop.SolderingStationMenu;
import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the clientgui3 slice: every ghost-recipe machine screen, the upgrade info
 * panels (dynamic {@code getUpgradeInfo} and static texts), the exact {@code drawStack} molten
 * geometry, the SILEX frame/wave data, screen class-byte pins, texture hashes, lang fragments,
 * server-safe loading and recipe counts.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ClientGui3GameTests {
    private static final Path ROOT = Files.isDirectory(Path.of("merge")) ? Path.of("") : Path.of("..");
    private static final BlockPos POS = new BlockPos(2, 1, 2);

    @GameTest(template = "empty", batch = "clientgui3")
    public static void ghostCyclingAndRecipeIndexSync(GameTestHelper helper) {
        // Cycling over an ingredient list and over a concrete extractForNEI stack list.
        var ingredient = net.minecraft.world.item.crafting.Ingredient.of(Items.IRON_INGOT, Items.COPPER_INGOT);
        ItemStack cycle0 = GhostItems.cyclingStack(ingredient, 3, 0L);
        if (!cycle0.is(Items.IRON_INGOT) || cycle0.getCount() != 3) {
            helper.fail("Ghost ingredient cycle at t=0 should be 3x iron ingot"); return;
        }
        ItemStack cycle1 = GhostItems.cyclingStack(ingredient, 2, 1_000L);
        if (!cycle1.is(Items.COPPER_INGOT) || cycle1.getCount() != 2) {
            helper.fail("Ghost ingredient cycle at t=1000 should be 2x copper ingot"); return;
        }
        List<ItemStack> stacks = List.of(new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.DIAMOND));
        if (!GhostItems.cyclingStack(stacks, 1, 999L).is(Items.GOLD_INGOT)
                || !GhostItems.cyclingStack(stacks, 1, 1_000L).is(Items.DIAMOND)
                || !GhostItems.cyclingStack(stacks, 1, 2_000L).is(Items.GOLD_INGOT)) {
            helper.fail("Ghost stack-list cycling does not follow the 20-tick phase"); return;
        }
        if (GhostItems.templateFolder().isEmpty()) {
            helper.fail("template_folder must exist for the recipe-box fallback"); return;
        }

        // Menu data round-trip: client-side synced ContainerData -> recipe index accessors.
        var inv = helper.makeMockPlayer().getInventory();
        SimpleContainerData chem = new SimpleContainerData(ChemicalPlantEntity.DATA_COUNT);
        chem.set(ChemicalPlantEntity.DATA_RECIPE_INDEX, 5);
        ChemicalPlantMenu chemMenu = new ChemicalPlantMenu(0, inv, new SimpleContainer(ChemicalPlantEntity.INVENTORY_SIZE), chem);
        if (chemMenu.recipeIndex() != 5) { helper.fail("Chemical plant recipe index sync mismatch"); return; }

        SimpleContainerData forge = new SimpleContainerData(35);
        forge.set(20, 3); // Fusion2Data.PF_RECIPE
        FusionPlasmaForgeMenu forgeMenu = new FusionPlasmaForgeMenu(0, inv, new SimpleContainer(FusionPlasmaForgeEntity.INVENTORY_SIZE), forge);
        if (forgeMenu.recipeIndex() != 3 || forgeMenu.recipeIndex() - 1 != 2) {
            helper.fail("Fusion plasma forge recipe index sync mismatch"); return;
        }
        SimpleContainerData factory = new SimpleContainerData(AssemblyFactoryEntity.DATA_COUNT);
        factory.set(AssemblyFactoryEntity.DATA_MODULE_RECIPE, 4);
        factory.set(AssemblyFactoryEntity.DATA_MODULE_RECIPE + 3, 9);
        AssemblyFactoryMenu factoryMenu = new AssemblyFactoryMenu(0, inv, new SimpleContainer(AssemblyFactoryEntity.INVENTORY_SIZE), factory);
        if (factoryMenu.moduleRecipeIndex(0) != 4 || factoryMenu.moduleRecipeIndex(3) != 9) {
            helper.fail("Assembly factory module recipe index sync mismatch"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientgui3")
    public static void ghostInputsExistForEveryRecipeMachine(GameTestHelper helper) {
        // Chemical plant: first recipe with an item input.
        boolean chem = false;
        for (ChemicalPlantRecipe recipe : ChemicalPlantRecipes.available(helper.getLevel(), null)) {
            if (recipe.itemInputCount() == 0) continue;
            ChemicalPlantRecipe.ItemInput input = recipe.itemInput(0);
            ItemStack ghost = GhostItems.cyclingStack(input.ingredient(), input.count(), 0L);
            if (ghost.isEmpty() || ghost.getCount() != Math.max(1, input.count())) {
                helper.fail("Chemical plant ghost input is empty or has the wrong count"); return;
            }
            chem = true;
            break;
        }
        if (!chem) { helper.fail("No chemical plant recipe with item inputs"); return; }

        // Assembly machine + factory share the Ingredient/count shape.
        boolean assembly = false;
        for (AssemblyRecipe recipe : AssemblyRecipes.all(helper.getLevel())) {
            if (recipe.inputCount() == 0) continue;
            if (GhostItems.cyclingStack(recipe.input(0), recipe.count(0), 0L).isEmpty()) {
                helper.fail("Assembly ghost input is empty"); return;
            }
            assembly = true;
            break;
        }
        if (!assembly) { helper.fail("No assembly recipe with item inputs"); return; }
        boolean factory = false;
        for (AssemblyFactoryRecipe recipe : AssemblyFactoryRecipes.all(helper.getLevel())) {
            if (recipe.inputCount() == 0) continue;
            if (GhostItems.cyclingStack(recipe.input(0), recipe.count(0), 0L).isEmpty()) {
                helper.fail("Assembly factory ghost input is empty"); return;
            }
            factory = true;
            break;
        }
        if (!factory) { helper.fail("No assembly factory recipe with item inputs"); return; }

        // Precise assembler accepted-stack list (or BrokenItem fallback).
        boolean prec = false;
        for (PrecAssRecipe recipe : PrecAssRecipes.all()) {
            if (recipe.itemInputCount() == 0) continue;
            PrecAssRecipe.ItemInput input = recipe.itemInput(0);
            ItemStack ghost = GhostItems.cyclingStack(input.accepted(), input.count(), 0L);
            if (ghost.isEmpty()) { helper.fail("Precise assembler ghost input is empty"); return; }
            prec = true;
            break;
        }
        if (!prec) { helper.fail("No precise assembler recipe with item inputs"); return; }

        // PUREX Ingredient inputs.
        boolean purex = false;
        for (PurexRecipe recipe : PurexRecipes.all(helper.getLevel())) {
            if (recipe.itemInputCount() == 0) continue;
            PurexRecipe.ItemInput input = recipe.itemInput(0);
            if (GhostItems.cyclingStack(input.ingredient(), input.count(), 0L).isEmpty()) {
                helper.fail("PUREX ghost input is empty"); return;
            }
            purex = true;
            break;
        }
        if (!purex) { helper.fail("No PUREX recipe with item inputs"); return; }

        // Plasma forge Input record.
        boolean plasma = false;
        for (FusionForgeRecipes.Recipe recipe : FusionForgeRecipes.all()) {
            if (recipe.inputs().isEmpty()) continue;
            FusionForgeRecipes.Input input = recipe.inputs().get(0);
            ItemStack ghost = input.alternatives().isEmpty()
                    ? input.stack().copyWithCount(Math.max(1, input.count()))
                    : GhostItems.cyclingStack(input.alternatives(), input.count(), 0L);
            if (ghost.isEmpty() || ghost.getCount() != Math.max(1, input.count())) {
                helper.fail("Plasma forge ghost input count mismatch"); return;
            }
            plasma = true;
            break;
        }
        if (!plasma) { helper.fail("No plasma forge recipe with item inputs"); return; }

        // Rock mill ghost item ids resolve to registered items (the recipe table itself is package-private).
        boolean mill = false;
        for (String key : List.of("minecraft:cobblestone", "minecraft:gravel", "minecraft:sand", "minecraft:netherrack",
                "minecraft:soul_sand", "stone_gneiss", "basalt")) {
            String id = key;
            if (!key.contains(":")) id = "hbm:" + key;
            if (net.minecraft.core.registries.BuiltInRegistries.ITEM.get(new net.minecraft.resources.ResourceLocation(id)) == Items.AIR) {
                helper.fail("Rock mill ghost input item is missing: " + id); return;
            }
            mill = true;
        }
        if (!mill) { helper.fail("No rock mill ghost input items"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientgui3")
    public static void upgradeInfoLinesExact(GameTestHelper helper) {
        var inv = helper.makeMockPlayer().getInventory();
        String title = IUpgradeInfoProvider.resolveKey("upgrade.gui.title");

        ArcWelderEntity welder = new ArcWelderEntity(POS, Blocks.AIR.defaultBlockState());
        ContainerData welderCopy = copy(welder.data());
        ArcWelderMenu welderMenu = new ArcWelderMenu(0, inv, welder, welderCopy);
        List<String> welderExpected = List.of(title,
                IUpgradeInfoProvider.resolveKey("upgrade.gui.speed", 3),
                IUpgradeInfoProvider.resolveKey("upgrade.gui.power", 3),
                IUpgradeInfoProvider.resolveKey("upgrade.gui.overdrive", 3));
        if (!welderMenu.upgradeInfoLines().equals(welderExpected)
                || !IUpgradeInfoProvider.getUpgradeInfo(welder).equals(welderExpected)) {
            helper.fail("Arc welder upgrade info lines differ: " + welderMenu.upgradeInfoLines()); return;
        }
        int[] welderLevels = IUpgradeInfoProvider.infoLevels(welder);
        if (welderLevels[UpgradeType.SPEED.ordinal()] != 3 || welderLevels[UpgradeType.POWER.ordinal()] != 3
                || welderLevels[UpgradeType.OVERDRIVE.ordinal()] != 3
                || welderLevels[UpgradeType.EFFECT.ordinal()] != -1
                || welderLevels[UpgradeType.FORTUNE.ordinal()] != -1) {
            helper.fail("Arc welder upgrade level caps are wrong"); return;
        }

        SolderingStationEntity station = new SolderingStationEntity(POS, Blocks.AIR.defaultBlockState());
        SolderingStationMenu stationMenu = new SolderingStationMenu(0, inv, station, copy(station.data()));
        if (!stationMenu.upgradeInfoLines().equals(welderExpected)) {
            helper.fail("Soldering station upgrade info lines differ"); return;
        }

        PyroOvenEntity oven = new PyroOvenEntity(POS, Blocks.AIR.defaultBlockState());
        PyroOvenMenu ovenMenu = new PyroOvenMenu(0, inv, oven, copy(oven.data()));
        List<String> ovenExpected = List.of(title,
                IUpgradeInfoProvider.resolveKey("upgrade.gui.speed", 3),
                IUpgradeInfoProvider.resolveKey("upgrade.gui.power", 3));
        if (!ovenMenu.upgradeInfoLines().equals(ovenExpected)
                || !IUpgradeInfoProvider.getUpgradeInfo(oven).equals(ovenExpected)) {
            helper.fail("Pyro oven upgrade info lines differ: " + ovenMenu.upgradeInfoLines()); return;
        }
        if (IUpgradeInfoProvider.infoLevels(oven)[UpgradeType.OVERDRIVE.ordinal()] != -1) {
            helper.fail("Pyro oven must not report the overdrive panel line"); return;
        }
        if (!IUpgradeInfoProvider.getUpgradeInfo(new Object()).isEmpty()
                || !IUpgradeInfoProvider.getUpgradeInfo((int[]) null).isEmpty()) {
            helper.fail("Non-provider upgrade info must be empty"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientgui3")
    public static void upgradePanelSpecsMatchOriginals(GameTestHelper helper) {
        checkPanel(helper, UpgradePanelSpec.ARC_WELDER, 78, 67, 8, 8, true, 78, 67);
        checkPanel(helper, UpgradePanelSpec.SOLDERING_STATION, 78, 67, 8, 8, true, 78, 67);
        checkPanel(helper, UpgradePanelSpec.PYRO_OVEN, 108, 76, 8, 8, true, 108, 76);
        checkPanel(helper, UpgradePanelSpec.MIXER, 152, 55, 8, 8, false, 0, 0);
        checkPanel(helper, UpgradePanelSpec.CRYSTALLIZER, 117, 22, 8, 8, false, 200, 45);
        checkPanel(helper, UpgradePanelSpec.CENTRIFUGE, 160, 16, 8, 8, false, 0, 0);
        checkPanel(helper, UpgradePanelSpec.CYCLOTRON, 49, 85, 8, 8, false, 0, 0);
        checkPanel(helper, UpgradePanelSpec.ELECTRIC_FURNACE, 115, 19, 8, 8, false, 0, 0);
        checkPanel(helper, UpgradePanelSpec.OIL_WELL, 160, 21, 8, 8, false, 0, 0);
        checkPanel(helper, UpgradePanelSpec.MINING_LASER, 87, 31, 8, 8, false, 141, 55);
        checkPanel(helper, UpgradePanelSpec.SHREDDER_WARNING, -16, 36, 16, 6, false, -8, 52);

        if (!List.of(UpgradePanelSpec.MIXER.keys()).equals(List.of(
                "desc.gui.upgrade", "desc.gui.upgrade.speed", "desc.gui.upgrade.power", "desc.gui.upgrade.overdrive"))) {
            helper.fail("Mixer panel keys differ from GUIMixer"); return;
        }
        if (!List.of(UpgradePanelSpec.CRYSTALLIZER.keys()).equals(List.of(
                "desc.gui.upgrade", "desc.gui.upgrade.speed", "desc.gui.upgrade.effectiveness", "desc.gui.upgrade.overdrive"))) {
            helper.fail("Crystallizer panel keys differ from GUICrystallizer"); return;
        }
        if (!List.of(UpgradePanelSpec.CENTRIFUGE.keys()).equals(List.of(
                "desc.gui.upgrade", "desc.gui.upgrade.speed", "desc.gui.upgrade.power", "desc.gui.upgrade.overdrive"))
                || !List.of(UpgradePanelSpec.CYCLOTRON.keys()).equals(List.of(
                "desc.gui.upgrade", "desc.gui.upgrade.speed", "desc.gui.upgrade.effectiveness", "desc.gui.upgrade.power"))
                || !List.of(UpgradePanelSpec.ELECTRIC_FURNACE.keys()).equals(List.of(
                "desc.gui.upgrade", "desc.gui.upgrade.speed", "desc.gui.upgrade.power"))
                || !List.of(UpgradePanelSpec.OIL_WELL.keys()).equals(List.of(
                "desc.gui.upgrade", "desc.gui.upgrade.speed", "desc.gui.upgrade.power",
                "desc.gui.upgrade.afterburner", "desc.gui.upgrade.overdrive"))) {
            helper.fail("A static upgrade panel key list differs from its original GUI"); return;
        }
        if (UpgradePanelSpec.MINING_LASER_LINES.length != 10
                || !UpgradePanelSpec.MINING_LASER_LINES[0].equals("Acceptable upgrades:")
                || !UpgradePanelSpec.MINING_LASER_LINES[9].equals(" -Nullifier")) {
            helper.fail("Mining laser literal tooltip lines differ from GUIMiningLaser"); return;
        }
        if (!UpgradePanelSpec.SHREDDER_WARNING.literalLines()[0].equals("Error: Shredder blades are broken or missing!")) {
            helper.fail("Shredder warning text differs from GUIMachineShredder"); return;
        }
        List<Component> mixerLines = UpgradePanelSpec.MIXER.lines();
        if (mixerLines.size() != 4 || !(mixerLines.get(0).getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc)
                || !tc.getKey().equals("desc.gui.upgrade")) {
            helper.fail("Static panel lines must be translatable components"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientgui3")
    public static void moltenColumnGeometrySpecs(GameTestHelper helper) {
        List<Stack> crucibleStacks = List.of(
                new Stack(100, false, 0x112233),
                new Stack(200, true, 0x445566),
                new Stack(0, false, 0x778899),
                new Stack(700, false, 0xABCDEF));
        List<Segment> crucible = MoltenColumnSpec.crucible(crucibleStacks, 1_000, 62);
        if (crucible.size() != 3) { helper.fail("Crucible stack should collapse to 3 segments, got " + crucible.size()); return; }
        assertSegment(helper, crucible.get(0), 62, 90, 176, 82, 34, 7, 0x112233);
        assertSegment(helper, crucible.get(1), 62, 74, 210, 66, 34, 16, 0x445566);
        assertSegment(helper, crucible.get(2), 62, 18, 176, 10, 34, 56, 0xABCDEF);
        if (!MoltenColumnSpec.crucible(List.of(), 1_000, 62).isEmpty()
                || !MoltenColumnSpec.crucible(crucibleStacks, 0, 62).isEmpty()) {
            helper.fail("Crucible empty stack / zero capacity must yield no segments"); return;
        }

        List<Segment> arc = MoltenColumnSpec.arc(List.of(
                new Stack(300, false, 0x101010), new Stack(400, false, 0x202020)), 1_000);
        if (arc.size() != 2) { helper.fail("Arc furnace stack should have 2 segments"); return; }
        assertSegment(helper, arc.get(0), 152, 85, 208, 49, 16, 21, 0x101010);
        assertSegment(helper, arc.get(1), 152, 57, 208, 21, 16, 28, 0x202020);
        if (!MoltenColumnSpec.arc(List.of(), 1_000).isEmpty()) {
            helper.fail("Arc furnace empty stack must yield no segments"); return;
        }

        Segment two = MoltenColumnSpec.rotary(500, 10_368, 0x303030);
        if (two == null) { helper.fail("Rotary output must produce a segment"); return; }
        assertSegment(helper, two, 98, 68, 176, 74, 16, 2, 0x303030);
        Segment full = MoltenColumnSpec.rotary(10_368, 10_368, 0x404040);
        if (full == null) { helper.fail("Rotary full output must produce a segment"); return; }
        assertSegment(helper, full, 98, 18, 176, 24, 16, 52, 0x404040);
        if (MoltenColumnSpec.rotary(0, 10_368, 0) != null || MoltenColumnSpec.rotary(100, 0, 0) != null) {
            helper.fail("Rotary zero amount / zero capacity must yield null"); return;
        }
        if (MoltenColumnSpec.OVERLAY_ALPHA != 0.3F
                || MoltenColumnSpec.CRUCIBLE_U_ADDITIVE != 210 || MoltenColumnSpec.ARC_U != 208) {
            helper.fail("Molten column constants changed"); return;
        }
        if (!MatsFormat.amount(144, true).equals("288mB") || !MatsFormat.amount(144, false).equals("2 ingots")
                || !MatsFormat.amount(648, false).equals("1 block")) {
            helper.fail("Molten tooltip amount formatting differs"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientgui3")
    public static void moltenStackSyncDecodesBothLists(GameTestHelper helper) {
        var inv = helper.makeMockPlayer().getInventory();
        CrucibleEntity crucible = new CrucibleEntity(POS, Blocks.AIR.defaultBlockState());
        List<MoltenMaterial> mats = MoltenMaterials.ordered();
        for (int i = 0; i < 8; i++) {
            crucible.recipeStack.add(new MoltenStack(mats.get(i), 100 + i * 37));
            crucible.wasteStack.add(new MoltenStack(mats.get(mats.size() - 1 - i), 10_000 - i * 11));
        }
        ContainerData copy = copy(crucible.data());
        if (copy.getCount() != CrucibleEntity.DATA_COUNT
                || copy.get(CrucibleEntity.DATA_RECIPE_STACKS) != mats.get(0).id() + 1) {
            helper.fail("Crucible stack data layout is wrong"); return;
        }
        CrucibleMenu menu = new CrucibleMenu(0, inv, crucible, copy);
        List<MoltenStack> recipe = menu.recipeStacks();
        List<MoltenStack> waste = menu.wasteStacks();
        if (recipe.size() != 8 || waste.size() != 8) {
            helper.fail("Crucible menu did not decode both 8-stack lists"); return;
        }
        for (int i = 0; i < 8; i++) {
            if (recipe.get(i).material != mats.get(i) || recipe.get(i).amount != 100 + i * 37
                    || waste.get(i).material != mats.get(mats.size() - 1 - i)
                    || waste.get(i).amount != 10_000 - i * 11) {
                helper.fail("Crucible stack entry " + i + " differs after sync"); return;
            }
        }

        ArcFurnaceEntity furnace = new ArcFurnaceEntity(POS, Blocks.AIR.defaultBlockState());
        for (int i = 0; i < 8; i++) furnace.liquids.add(new MoltenStack(mats.get(i), 500 + i * 111));
        ArcFurnaceMenu arcMenu = new ArcFurnaceMenu(0, inv, furnace, copy(furnace.data()));
        List<MoltenStack> liquids = arcMenu.liquids();
        if (ArcFurnaceEntity.MAX_SYNCED_LIQUIDS != 64 || liquids.size() != 8) {
            helper.fail("Arc furnace synced liquid list is truncated: " + liquids.size()); return;
        }
        for (int i = 0; i < 8; i++) {
            if (liquids.get(i).material != mats.get(i) || liquids.get(i).amount != 500 + i * 111) {
                helper.fail("Arc furnace liquid entry " + i + " differs after sync"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientgui3")
    public static void silexFrameAndConversionData(GameTestHelper helper) {
        if (SilexEntity.DATA_COUNT != 8) { helper.fail("SILEX data count changed from 8"); return; }
        if (SilexDisplay.frameRow(0, HbmFluids.PEROXIDE) != -1
                || SilexDisplay.frameRow(1, HbmFluids.PEROXIDE) != 118
                || SilexDisplay.frameRow(1, HbmFluids.WATER) != 109) {
            helper.fail("SILEX frame row selection differs"); return;
        }
        for (var fluid : List.of(HbmFluids.PEROXIDE, HbmFluids.UF6, HbmFluids.PUF6, HbmFluids.DEATH,
                HbmFluids.VITRIOL, HbmFluids.REDMUD, HbmFluids.FULLERENE)) {
            if (SilexDisplay.frameRow(5, fluid) != SilexDisplay.FRAME_V_ACCEPTED) {
                helper.fail("SILEX fluid should use the accepted frame row: " + fluid.getName()); return;
            }
        }
        for (var fluid : List.of(HbmFluids.WATER, HbmFluids.NONE, HbmFluids.HELIUM4)) {
            if (SilexDisplay.frameRow(5, fluid) != SilexDisplay.FRAME_V_PLAIN) {
                helper.fail("SILEX fluid should use the plain frame row: " + fluid.getName()); return;
            }
        }
        // The original getOutput(fluid_icon) lookup: item translations for UF6/PUF6, direct fluid recipes otherwise.
        if (SilexRecipes.getOutputFluid(HbmFluids.UF6) == null
                || SilexRecipes.getOutputFluid(HbmFluids.UF6).fluidProduced != 900
                || SilexRecipes.getOutputFluid(HbmFluids.DEATH) == null
                || SilexRecipes.getOutputFluid(HbmFluids.DEATH).fluidProduced != 1_000
                || SilexRecipes.getOutputFluid(HbmFluids.VITRIOL) == null
                || SilexRecipes.getOutputFluid(HbmFluids.REDMUD) == null
                || SilexRecipes.getOutputFluid(HbmFluids.FULLERENE) == null
                || SilexRecipes.getOutputFluid(HbmFluids.WATER) != null) {
            helper.fail("SILEX fluid conversion lookup is wrong"); return;
        }
        if (SilexRecipes.portedCount() != 295 || SilexRecipes.skippedCount() != 0) {
            helper.fail("SILEX recipe counts changed: " + SilexRecipes.portedCount() + "/" + SilexRecipes.skippedCount()); return;
        }

        var inv = helper.makeMockPlayer().getInventory();
        SilexEntity silex = new SilexEntity(POS, Blocks.AIR.defaultBlockState());
        silex.tank.setTankType(HbmFluids.PUF6);
        silex.tank.setFill(1_234);
        SilexMenu menu = new SilexMenu(0, inv, silex, copy(silex.data()));
        if (!menu.frameAccepted() || menu.frameRow() != 118 || menu.tankFill() != 1_234
                || menu.tankType() != HbmFluids.PUF6) {
            helper.fail("SILEX menu sync of frame flag / tank values failed"); return;
        }
        silex.tank.setTankType(HbmFluids.WATER);
        silex.tank.setFill(500);
        SilexMenu plainMenu = new SilexMenu(0, inv, silex, copy(silex.data()));
        if (plainMenu.frameAccepted() || plainMenu.frameRow() != 109) {
            helper.fail("SILEX plain frame row sync failed"); return;
        }
        silex.tank.setFill(0);
        SilexMenu emptyMenu = new SilexMenu(0, inv, silex, copy(silex.data()));
        if (emptyMenu.frameRow() != -1) { helper.fail("Empty SILEX tank must draw no frame"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientgui3")
    public static void silexWaveGeometry(GameTestHelper helper) {
        if (Math.abs(SilexDisplay.waveFrequency(com.hbm.port.machine.fel.FelWavelength.IR) - 0.2F) > 1e-6F
                || Math.abs(SilexDisplay.waveFrequency(com.hbm.port.machine.fel.FelWavelength.VISIBLE) - 0.4F) > 1e-6F
                || Math.abs(SilexDisplay.waveFrequency(com.hbm.port.machine.fel.FelWavelength.UV) - 0.8F) > 1e-6F) {
            helper.fail("SILEX wave frequency is not 0.1 * 2^ordinal"); return;
        }
        if (SilexDisplay.waveSegments() != 167) {
            helper.fail("SILEX wave should have 167 line segments, got " + SilexDisplay.waveSegments()); return;
        }
        var uv = com.hbm.port.machine.fel.FelWavelength.UV;
        var visible = com.hbm.port.machine.fel.FelWavelength.VISIBLE;
        if (SilexDisplay.waveColor(uv, 0L) != uv.guiColor
                || SilexDisplay.waveColor(visible, 100L) != (Color.HSBtoRGB(2F, 0.5F, 1F) & 0xFFFFFF)) {
            helper.fail("SILEX wave colour differs from GUISILEX"); return;
        }
        double[] first = SilexDisplay.waveSegment(visible, 123L, 1);
        double[] last = SilexDisplay.waveSegment(visible, 123L, 167);
        if (Math.abs(first[0] - 81.5D) > 1e-6D || Math.abs(first[2] - 82.0D) > 1e-6D
                || Math.abs(last[0] - 164.5D) > 1e-6D || Math.abs(last[2] - 165.0D) > 1e-6D) {
            helper.fail("SILEX wave x geometry differs"); return;
        }
        if (first[1] < 38D || first[1] > 54D || first[3] < 38D || first[3] > 54D) {
            helper.fail("SILEX wave amplitude exceeds the 16 px band"); return;
        }
        float expectedOffset = (float) (123L % (4D * Math.PI / (0.1F * 4F)));
        if (Math.abs(SilexDisplay.waveOffset(visible, 123L) - expectedOffset) > 1e-5F) {
            helper.fail("SILEX wave offset differs"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientgui3")
    public static void screenClassBytesPresent(GameTestHelper helper) throws IOException {
        String ghost = "com/hbm/port/machine/chemfactory/GhostItems";
        String[] ghostScreens = {
                "/com/hbm/port/machine/assemblyfactory/AssemblyFactoryScreen.class",
                "/com/hbm/port/machine/chemical/ChemicalPlantScreen.class",
                "/com/hbm/port/machine/fusion/FusionPlasmaForgeScreen.class",
                "/com/hbm/port/machine/fusion/FusionTorusScreen.class",
                "/com/hbm/port/machine/orbusprecass/PrecAssScreen.class",
                "/com/hbm/port/machine/cyclotron/PurexScreen.class",
                "/com/hbm/port/machine/assembly/AssemblyScreen.class",
                "/com/hbm/port/block/machines3/MachineScreen.class",
                "/com/hbm/port/block/machines7/MachineScreen.class",
                "/com/hbm/port/machine/foundry/CrucibleScreen.class",
                "/com/hbm/port/machine/chemfactory/ChemFactoryScreen.class"
        };
        for (String screen : ghostScreens) {
            if (!classBytesContain(screen, ghost)) { helper.fail(screen + " does not reference GhostItems"); return; }
        }
        String molten = "com/hbm/port/client/gui/MoltenColumnRenderer";
        String spec = "com/hbm/port/client/gui/MoltenColumnSpec";
        for (String screen : List.of("/com/hbm/port/machine/foundry/CrucibleScreen.class",
                "/com/hbm/port/machine/oreproc/ArcFurnaceScreen.class",
                "/com/hbm/port/machine/workshop/RotaryFurnaceScreen.class")) {
            if (!classBytesContain(screen, molten) || !classBytesContain(screen, spec)) {
                helper.fail(screen + " does not use the molten renderer/spec"); return;
            }
        }
        String panel = "com/hbm/port/client/gui/UpgradePanelSpec";
        for (String screen : List.of(
                "/com/hbm/port/machine/welder/ArcWelderScreen.class",
                "/com/hbm/port/machine/workshop/SolderingStationScreen.class",
                "/com/hbm/port/machine/pyrocoker/PyroOvenScreen.class",
                "/com/hbm/port/machine/mixer/MixerScreen.class",
                "/com/hbm/port/machine/oreproc/CrystallizerScreen.class",
                "/com/hbm/port/machine/centrifuge/CentrifugeScreen.class",
                "/com/hbm/port/machine/cyclotron/CyclotronScreen.class",
                "/com/hbm/port/machine/electricfurnace/ElectricFurnaceScreen.class",
                "/com/hbm/port/machine/oil/PumpjackScreen.class",
                "/com/hbm/port/machine/utilmachines/FrackingTowerScreen.class",
                "/com/hbm/port/block/utility/UtilityScreen.class",
                "/com/hbm/port/machine/mininglaser/MiningLaserScreen.class",
                "/com/hbm/port/machine/shredder/ShredderScreen.class")) {
            if (!classBytesContain(screen, panel) || !classBytesContain(screen, "com/hbm/port/client/gui/GuiInfoPanels")) {
                helper.fail(screen + " does not draw its upgrade panel"); return;
            }
        }
        if (!classBytesContain("/com/hbm/port/machine/turbinereformer/LargeTurbineScreen.class", "com/hbm/port/client/gui/GuiInfoPanels")) {
            helper.fail("LargeTurbineScreen still uses the fake warning square"); return;
        }
        if (!classBytesContain("/com/hbm/port/machine/silex/SilexScreen.class", "com/hbm/port/machine/silex/SilexDisplay")
                || !classBytesContain("/com/hbm/port/machine/silex/SilexScreen.class", "drawWave")) {
            helper.fail("SilexScreen does not implement the frame/wave additions"); return;
        }
        if (!classBytesContain("/com/hbm/port/machine/press/PressScreen.class", "drawNeedle")
                || !classBytesContain("/com/hbm/port/block/legacy3/CustomMachineScreen.class", "drawHeatNeedle")
                || !classBytesContain("/com/hbm/port/machine/fusion/FusionPlasmaForgeScreen.class", "drawNeedle")) {
            helper.fail("A smooth-gauge screen still uses the simple bar"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientgui3")
    public static void texturesPinnedToOriginalBytes(GameTestHelper helper) throws Exception {
        Map<String, String> expected = new HashMap<>();
        expected.put("textures/gui/gui_utility.png", "113e46ab132ed2e6be38bc67c96423c27a8aa455dbafbff7df3255418ffbe45b");
        expected.put("textures/gui/processing/gui_crucible.png", "e277a4be55c1f9742efa217766f0ec4cce49a22df44e4612f66c6488dd1fc254");
        expected.put("textures/gui/processing/gui_arc_furnace.png", "1915c77e3aaba15b4ac17987a712f41cad322ee27975f08de9b1b8d9fe4089a1");
        expected.put("textures/gui/processing/gui_rotary_furnace.png", "406d0e4a0b5c2e48df4e2d6ac0dcd4d7d0620dd1af78694986644f6de1f53b70");
        expected.put("textures/gui/processing/gui_silex.png", "00a660227f430fcaaa0077899b8ef6cb93807d8ba67829f6b7c12206a424e2cd");
        expected.put("textures/gui/processing/gui_arc_welder.png", "627e4ee693c129b8446a18c982505f36137c120d6e84fd3097688d7dab65b4a2");
        expected.put("textures/gui/processing/gui_soldering_station.png", "66ded551b9eb19c81b7e3a0528efe029cf48a4f9e51d1edf2c5660067b3c1a0f");
        expected.put("textures/gui/processing/gui_pyrooven.png", "642de0bdba2251fc1a1a9be082e669c9c7279cfc68cf7237247d407e5f593465");
        expected.put("textures/gui/processing/gui_crystallizer_alt.png", "6224570c1496833e1b717a9108721f8386c1df0f04ebc274f202b4138eb64fb9");
        expected.put("textures/gui/processing/gui_centrifuge.png", "6bc9ff5447e7c53fb2cea47bbf5241a01d9885eff83028896de3878b10397d2a");
        expected.put("textures/gui/machine/gui_cyclotron.png", "9e3f6b8ab3665abd5b909c575b258af940ab78022fa41c7f08845ceff5e73470");
        expected.put("textures/gui/processing/gui_electric_furnace.png", "b5f9801923c0b441c457bfdeab9b39f79b4003b0972583d4d8b496690b3d80bc");
        expected.put("textures/gui/machine/gui_well.png", "2ffa804003148be0a08044361ce256fdde88ff44e577caa1a4cea8d1a2aebbd0");
        expected.put("textures/gui/processing/gui_mixer.png", "75a34cad20202ed6eeade7181fe726ef07f17b722459d8333db6e5ff6119eef5");
        expected.put("textures/gui/machine/gui_laser_miner.png", "7682c75f9892e30134f45cf0bcb865e2bb55735f95667916070a25f03a50efff");
        expected.put("textures/gui/processing/gui_shredder.png", "c1cc8ab585554cc0338f36067a5fa503ad9c3c0c6c2d35af4276addaaaa22539");
        expected.put("textures/gui/generators/gui_turbine_large.png", "f6186688ea1aad11f5fbc2628d0ed59572b407afedb47da3bb4ee049156287c0");
        expected.put("textures/gui/processing/gui_press.png", "c5ae666505cc6da59f4480f908ab7a3b80cb6bdcba82d4feb945a1f9cc117347");
        expected.put("textures/gui/reactors/gui_fusion_plasmaforge.png", "fb119dece401954f8e1d2f9351ee73ba3f1fd14482605c4cf787cde9edbd6197");
        expected.put("textures/gui/processing/gui_assembly_factory.png", "df027d21a1d67761ca9d1c202b7e08035915f920d9d23f1f8502440cbcb9fd10");
        expected.put("textures/gui/processing/gui_chemplant.png", "b6e74a171a48855b03a97974bf8f6512e9ab35a52eb1aa140eb0d6503176c483");
        expected.put("textures/gui/processing/gui_precass.png", "1f06f17089a1d52937b040b23d22f4d037bb7c94ad524951c0ab3daba25541fa");
        expected.put("textures/gui/processing/gui_purex.png", "e43d7c0ee56e89f4f3d57fcc7f68d101cbfbe5edb77491e6c2c78fd7218734a8");
        expected.put("textures/gui/processing/gui_rockmill.png", "b817c05ca609fe283765b47d6983e60675ae6c7c1d2b47f7f912229f6d1af772");
        expected.put("textures/gui/processing/gui_supercomputer.png", "372c6f8c503c8f2b6202c9b5ed18a520ccfab22d929d5fbf26efbfc26305a41b");
        expected.put("textures/gui/processing/gui_assembly_machine.png", "34572bde30e5372afc3bb29555dad72104eed3525a08cb40ddbd144859229cc1");
        expected.put("textures/gui/processing/gui_custom.png", "237fa4a221282fb890f76c5691706258780fa7a5fdaf616f06621f43b9df8059");
        for (Map.Entry<String, String> entry : expected.entrySet()) {
            Path file = ROOT.resolve("src/main/resources/assets/hbm").resolve(entry.getKey());
            if (!Files.isRegularFile(file)) { helper.fail("Missing GUI texture " + entry.getKey()); return; }
            String actual = hex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)));
            if (!actual.equals(entry.getValue())) {
                helper.fail("GUI texture is not byte-identical to the original: " + entry.getKey()); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientgui3")
    public static void langFragmentsAndServerSafeLoad(GameTestHelper helper) throws IOException {
        String[] codes = {"de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"};
        String[] keys = {"desc.gui.upgrade", "desc.gui.upgrade.afterburner", "desc.gui.upgrade.effectiveness",
                "desc.gui.upgrade.overdrive", "desc.gui.upgrade.power", "desc.gui.upgrade.speed"};
        String[] enValues = {"\u00a7lAcceptable Upgrades:\u00a7r",
                " * \u00a7dAfterburner\u00a7r: Stacks to level 3",
                " * \u00a7aEffectiveness\u00a7r: Stacks to level 3",
                " * \u00a77Overdrive\u00a7r: Stacks to level 3",
                " * \u00a71Power-Saving\u00a7r: Stacks to level 3",
                " * \u00a74Speed\u00a7r: Stacks to level 3"};
        for (String code : codes) {
            Path file = ROOT.resolve("merge/clientgui3/lang_" + code + ".json");
            if (!Files.isRegularFile(file)) { helper.fail("Missing lang fragment " + code); return; }
            JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            if (json.size() != keys.length) { helper.fail("Lang fragment " + code + " has " + json.size() + " keys"); return; }
            for (int i = 0; i < keys.length; i++) {
                if (!json.has(keys[i])) { helper.fail("Lang fragment " + code + " lacks " + keys[i]); return; }
                if (code.equals("en_us") && !json.get(keys[i]).getAsString().equals(enValues[i])) {
                    helper.fail("English fragment value differs for " + keys[i]); return;
                }
            }
        }
        // Server-safe helper classes must not reference client-only packages.
        for (String safe : List.of("/com/hbm/port/client/gui/MoltenColumnSpec.class",
                "/com/hbm/port/client/gui/UpgradePanelSpec.class",
                "/com/hbm/port/machine/silex/SilexDisplay.class",
                "/com/hbm/port/machine/chemfactory/GhostItems.class",
                "/com/hbm/port/machine/foundry/MatsFormat.class")) {
            if (classBytesContain(safe, "net/minecraft/client")) {
                helper.fail(safe + " must stay server-safe"); return;
            }
        }
        if (!classBytesContain("/com/hbm/port/client/gui/MoltenColumnRenderer.class", "net/minecraft/client")
                || !classBytesContain("/com/hbm/port/client/gui/UpgradePanelSpec.class", "desc.gui.upgrade.speed")) {
            helper.fail("Client helper sanity checks failed"); return;
        }
        if (MoltenColumnSpec.crucible(List.of(), 1, 0).size() != 0
                || UpgradePanelSpec.MIXER.lines().isEmpty()
                || GhostItems.cyclingStack(List.of(new ItemStack(Items.STONE)), 1, 0L).isEmpty()
                || SilexDisplay.waveSegments() != 167) {
            helper.fail("Server-safe helper classes did not load correctly"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientgui3")
    public static void recipeCountsUnchanged(GameTestHelper helper) {
        var level = helper.getLevel();
        if (ChemicalPlantRecipes.all(level).size() != 82) {
            helper.fail("Chemical plant recipe count changed from 82"); return;
        }
        if (AssemblyRecipes.all(level).size() != 561) {
            helper.fail("Assembly recipe count changed from 561"); return;
        }
        if (AssemblyFactoryRecipes.all(level).size() != 35) {
            helper.fail("Assembly factory recipe count changed from 35"); return;
        }
        if (FusionForgeRecipes.all().size() != 51 || FusionForgeRecipes.inGroup(FusionForgeRecipes.GROUP_PLATES).size() != 11) {
            helper.fail("Plasma forge counts changed from 51/11"); return;
        }
        if (CrucibleRecipes.ALL.size() != 13 || CrucibleRecipes.SKIPPED.length != 0) {
            helper.fail("Crucible recipe count changed from 13/0"); return;
        }
        if (PurexRecipes.all(level).size() != 50 || PurexRecipes.SKIPPED_NAMES.size() != 2) {
            helper.fail("PUREX counts changed from 50/2 skipped"); return;
        }
        if (PrecAssRecipes.all().isEmpty() || PrecAssRecipes.SKIPPED.size() != 0) {
            helper.fail("Precise assembler recipe table changed"); return;
        }
        if (SilexRecipes.entries().size() != 295 || SilexRecipes.skippedCount() != 0) {
            helper.fail("SILEX counts changed from 295/0"); return;
        }
        helper.succeed();
    }

    private static ContainerData copy(ContainerData source) {
        SimpleContainerData copy = new SimpleContainerData(source.getCount());
        for (int i = 0; i < source.getCount(); i++) copy.set(i, source.get(i));
        return copy;
    }

    private static void checkPanel(GameTestHelper helper, UpgradePanelSpec.Panel panel, int x, int y,
            int size, int type, boolean dynamic, int anchorX, int anchorY) {
        if (panel.iconX() != x || panel.iconY() != y || panel.size() != size || panel.type() != type
                || panel.dynamic() != dynamic || panel.anchorX() != anchorX || panel.anchorY() != anchorY) {
            helper.fail("Upgrade panel spec differs: " + panel);
        }
    }

    private static void assertSegment(GameTestHelper helper, Segment segment, int x, int y, int u, int v,
            int w, int h, int color) {
        if (segment.destX() != x || segment.destY() != y || segment.u() != u || segment.v() != v
                || segment.w() != w || segment.h() != h || segment.color() != color) {
            helper.fail("Molten segment differs: " + segment);
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) builder.append(Character.forDigit((value >> 4) & 15, 16)).append(Character.forDigit(value & 15, 16));
        return builder.toString();
    }

    private static boolean classBytesContain(String resource, String needle) throws IOException {
        try (InputStream stream = ClientGui3GameTests.class.getResourceAsStream(resource)) {
            if (stream == null) throw new IOException("Missing class resource " + resource);
            return new String(stream.readAllBytes(), StandardCharsets.ISO_8859_1).contains(needle);
        }
    }
}
