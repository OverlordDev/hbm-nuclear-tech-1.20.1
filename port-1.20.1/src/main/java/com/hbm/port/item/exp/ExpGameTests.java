package com.hbm.port.item.exp;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.pa.Particle;
import com.hbm.port.item.bobmazon.BobmazonOffers;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import com.hbm.port.machine.assembly.AssemblyRecipes;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.chemical.ChemicalPlantEntity;
import com.hbm.port.machine.chemical.ChemicalPlantRecipe;
import com.hbm.port.machine.chemical.ChemicalPlantRecipes;
import com.hbm.port.machine.chemical.ChemicalPlantRegistration;
import com.hbm.port.machine.fusion.FusionForgeRecipes;
import com.hbm.port.machine.orbusprecass.PrecAssRecipe;
import com.hbm.port.machine.orbusprecass.PrecAssRecipes;
import com.hbm.port.machine.workshop.SolderingRecipe;
import com.hbm.port.machine.workshop.SolderingRecipes;
import io.netty.buffer.Unpooled;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the exp1 slice: the expensive-mode items, singularities, orbital assembly
 * parts, legendary parts, blueprint folder and fortune upgrades, plus every recipe they unblock
 * (assembly, crafting, precision assembler, plasma forge, soldering, particle accelerator and
 * the weighted {@code chem.mutateanthrax}).
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ExpGameTests {
    private static final String[] EXPENSIVE = {"steel_plating", "heavy_frame", "circuit", "lead_plating",
            "ferro_plating", "computer", "bronze_tubes", "plastic", "gold_dust", "degenerate_matter", "cmb_tubes"};

    @GameTest(template = "empty", batch = "exp1")
    public static void expensiveItemsKeepOriginalValues(GameTestHelper helper) throws Exception {
        List<String> ids = ExpRegistration.ids();
        if (ids.size() != 24) {
            helper.fail("Expected 24 exp1 items, got " + ids.size()); return;
        }
        for (int i = 0; i < EXPENSIVE.length; i++) {
            String id = "item_expensive_" + EXPENSIVE[i];
            Item item = ExpRegistration.item(id);
            if (!ids.get(i).equals(id) || !(item instanceof ExpensiveItem)
                    || new ItemStack(item).getMaxStackSize() != 64
                    || !item.getDescriptionId().equals("item.hbm." + id)
                    || !ExpRegistration.creativeItems().contains(item)) {
                helper.fail(id + " is not the flattened " + EXPENSIVE[i] + " expensive item"); return;
            }
            if (!checkAsset(helper, id)) return;
        }
        if (!sha("/assets/hbm/textures/item/item_expensive_circuit.png")
                .equals("20b91eb020af3ab920485bb21e3f8ea69a840cf8b5493081cba956ebb9718964")) {
            helper.fail("item_expensive_circuit texture is not byte-identical to the original"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "exp1")
    public static void singularityOrbitalLegendaryFolderAndFortuneItems(GameTestHelper helper) throws Exception {
        for (String variant : new String[]{"proto", "standard", "bhole", "spark"}) {
            Item item = ExpRegistration.item("singularity_" + variant);
            if (!(item instanceof SingularityItem) || new ItemStack(item).getMaxStackSize() != 1
                    || !item.hasCraftingRemainingItem(new ItemStack(item))
                    || !item.getCraftingRemainingItem(new ItemStack(item)).is(item("nuclear_waste"))
                    || !checkAsset(helper, "singularity_" + variant)) {
                helper.fail("singularity_" + variant + " lost its stack-1 / nuclear-waste remainder values"); return;
            }
        }
        if (!sha("/assets/hbm/textures/item/singularity_proto.png")
                .equals("956748291b4f153617220353dda8d649f6fc3e1fdc1faef9e8767a5f2000762b")) {
            helper.fail("singularity_proto texture is not byte-identical"); return;
        }
        for (String id : new String[]{"orbital_assembly_crystal_circuit", "orbital_assembly_singularity"}) {
            Item item = ExpRegistration.item(id);
            if (item == null || new ItemStack(item).getMaxStackSize() != 64 || !checkAsset(helper, id)) {
                helper.fail(id + " is not the flattened orbital assembly item"); return;
            }
        }
        for (int tier = 1; tier <= 3; tier++) {
            String id = "parts_legendary_tier" + tier;
            Item item = ExpRegistration.item(id);
            if (item == null || new ItemStack(item).getMaxStackSize() != 64 || !checkAsset(helper, id)) {
                helper.fail(id + " is not the flattened legendary part"); return;
            }
        }
        Item folder = ExpRegistration.item("blueprint_folder");
        if (folder == null || new ItemStack(folder).getMaxStackSize() != 1 || !checkAsset(helper, "blueprint_folder")
                || item("blueprint_folder_discover") == null) {
            helper.fail("blueprint_folder (subtype 0) or the existing discover folder is wrong"); return;
        }
        for (int tier = 1; tier <= 3; tier++) {
            Item item = ExpRegistration.item("upgrade_fortune_" + tier);
            if (!(item instanceof MachineUpgradeItem upgrade)
                    || upgrade.type() != MachineUpgradeItem.UpgradeType.FORTUNE || upgrade.tier() != tier
                    || new ItemStack(item).getMaxStackSize() != 1 || !checkAsset(helper, "upgrade_fortune_" + tier)) {
                helper.fail("upgrade_fortune_" + tier + " is not ItemMachineUpgrade(FORTUNE, " + tier + ")"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "exp1")
    public static void expensiveAssemblyRecipesMatchOriginal(GameTestHelper helper) {
        checkAsm(helper, "item_expensive_steel_plating", 200, 400L, new int[]{4, 4, 16}, 0);
        checkAsm(helper, "item_expensive_heavy_frame", 600, 800L, new int[]{3, 8, 4, 1, 32}, 0);
        checkAsm(helper, "item_expensive_circuit", 400, 4_000L, new int[]{12, 8, 4}, 1);
        checkAsm(helper, "item_expensive_lead_plating", 400, 4_000L, new int[]{2, 8, 2, 32}, 1);
        checkAsm(helper, "item_expensive_ferro_plating", 1_200, 10_000L, new int[]{3, 4, 4}, 1);
        checkAsm(helper, "item_expensive_computer", 1_200, 16_000L, new int[]{3, 4, 4, 8}, 1);
        checkAsm(helper, "item_expensive_bronze_tubes", 3_000, 250_000L, new int[]{3, 1, 4, 1}, 2);
        checkAsm(helper, "item_expensive_plastic", 600, 20_000L, new int[]{4, 16, 8}, 1);
        checkAsm(helper, "item_expensive_gold_dust", 600, 10_000L, new int[]{64, 64}, 0);
        AssemblyRecipe circuit = asm(helper, "item_expensive_circuit");
        if (circuit == null || !circuit.input(0).test(stack("circuit_basic"))
                || !circuit.input(1).test(stack("circuit_capacitor")) || circuit.inputFluid() != HbmFluids.SULFURIC_ACID
                || circuit.inputFluidAmount() != 1_000) {
            helper.fail("ass.excircuit inputs/fluid are wrong"); return;
        }
        AssemblyRecipe tubes = asm(helper, "item_expensive_bronze_tubes");
        if (tubes == null || tubes.inputFluid() != HbmFluids.PERFLUOROMETHYL_COLD || tubes.inputFluidAmount() != 4_000
                || tubes.outputFluid() != HbmFluids.PERFLUOROMETHYL || tubes.outputFluidAmount() != 4_000
                || !tubes.input(2).test(new ItemStack(item("plate_cast_bismuth_bronze")))) {
            helper.fail("ass.bronzetubes fluids/inputs are wrong"); return;
        }
        AssemblyRecipe lenses = asm(helper, "early_explosive_lenses");
        if (lenses == null || lenses.duration() != 400 || lenses.power() != 100L || lenses.inputCount() != 5
                || lenses.count(1) != 8 || !lenses.input(1).test(stack("det_cord"))
                || !lenses.input(2).test(stack("plate_saturnite")) || lenses.count(3) != 20
                || !lenses.output().is(item("early_explosive_lenses"))) {
            helper.fail("ass.explosivelenses1 does not carry the original values"); return;
        }
        List<AssemblyRecipe> available = AssemblyRecipes.available(helper.getLevel(), AssemblyRecipes.POOL_PLATES);
        if (AssemblyRecipes.all(helper.getLevel()).size() != 563 || available.size() != 560) {
            helper.fail("Assembly counts are not 563/560"); return;
        }
        int copper = -1;
        for (int i = 0; i < available.size(); i++) {
            if (available.get(i).getId().toString().endsWith("assembly/plate_copper")) copper = i;
        }
        if (copper != 480) {
            helper.fail("plate_copper index is " + copper + " instead of 480"); return;
        }
        if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", "assembly/mine_naval")).isEmpty()) {
            helper.fail("ass.minenaval is missing (ported by recipes2b)"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "exp1")
    public static void padlockRuneAndLegendaryCraftingRecipes(GameTestHelper helper) {
        var manager = helper.getLevel().getRecipeManager();
        for (String id : new String[]{"padlock_unbreakable", "rune_dagaz", "rune_hagalaz", "rune_jera",
                "rune_thurisaz", "parts_legendary_tier1_from_tier2", "parts_legendary_tier2_from_tier3"}) {
            if (manager.byKey(new ResourceLocation("hbm", id)).isEmpty()) {
                helper.fail("Missing crafting recipe hbm:" + id); return;
            }
        }
        // kits1: ingot_chainsteel and the five inert micro missiles now exist, so the original
        // dns armor and missile_bhole/micro/emp recipes are present.
        for (String id : new String[]{"dns_plate", "dns_helmet", "dns_legs", "dns_boots", "missile_bhole",
                "missile_micro", "missile_emp"}) {
            if (manager.byKey(new ResourceLocation("hbm", id)).isEmpty()) {
                helper.fail("Missing restored crafting recipe hbm:" + id); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "exp1")
    public static void precassExp1RecipesMatchOriginal(GameTestHelper helper) {
        checkPair(helper, "precass.crystalcircuit", 600, 20_000L, new int[]{4, 4, 16, 32}, 50, 100);
        checkPair(helper, "precass.singularity", 600, 20_000L, new int[]{1, 32, 8, 16}, 50, 100);
        checkPair(helper, "precass.upgrade_fortune_ii", 300, 10_000L, new int[]{8, 4, 1, 4}, 50, 75);
        checkPair(helper, "precass.upgrade_fortune_iii", 400, 25_000L, new int[]{16, 16, 1, 4}, 25, 75);
        PrecAssRecipe crystal = PrecAssRecipes.byName("precass.crystalcircuit");
        if (crystal == null || !crystal.output(0).candidates().get(0).stack().is(item("orbital_assembly_crystal_circuit"))
                || !crystal.itemInput(0).test(stack("circuit_chip_quantum"), true)) {
            helper.fail("precass.crystalcircuit output/inputs are wrong"); return;
        }
        PrecAssRecipe singularity = PrecAssRecipes.byName("precass.singularity");
        if (singularity == null || !singularity.itemInput(0).test(stack("singularity_proto"), true)
                || !singularity.itemInput(2).test(stack("plate_welded_tcalloy"), true)
                || !singularity.itemInput(2).test(stack("plate_welded_cdalloy"), true)) {
            helper.fail("precass.singularity inputs are wrong"); return;
        }
        PrecAssRecipe blueprints = PrecAssRecipes.byName("precass.blueprints");
        if (blueprints == null || blueprints.duration() != 3_600 || blueprints.power() != 20_000L
                || blueprints.outputCount() != 1 || blueprints.output(0).candidates().size() != 2
                || blueprints.output(0).candidates().get(0).weight() != 10
                || !blueprints.output(0).candidates().get(0).stack().is(item("blueprint_folder"))
                || blueprints.output(0).candidates().get(1).weight() != 90
                || !blueprints.output(0).candidates().get(1).stack().is(Items.PAPER)
                || blueprints.output(0).candidates().get(1).stack().getCount() != 16
                || !blueprints.itemInput(2).test(new ItemStack(Items.PUFFERFISH), true)) {
            helper.fail("precass.blueprints values are wrong"); return;
        }
        PrecAssRecipe beige = PrecAssRecipes.byName("precass.beigeprints");
        if (beige == null || beige.duration() != 3_600 || beige.power() != 50_000L
                || beige.output(0).candidates().get(0).weight() != 5
                || !beige.output(0).candidates().get(0).stack().is(item("blueprint_folder_discover"))
                || beige.output(0).candidates().get(1).weight() != 95
                || !beige.itemInput(1).test(stack("cinnebar"), true)) {
            helper.fail("precass.beigeprints values are wrong"); return;
        }
        checkPlain(helper, "precass.rpahelmet", "rpa_helmet", new int[]{12, 4, 4, 8});
        checkPlain(helper, "precass.rpaplate", "rpa_plate", new int[]{24, 8, 8, 8, 16, 1});
        checkPlain(helper, "precass.rpalegs", "rpa_legs", new int[]{24, 8, 8, 16});
        checkPlain(helper, "precass.rpaboots", "rpa_boots", new int[]{12, 4, 8});
        PrecAssRecipe plate = PrecAssRecipes.byName("precass.rpaplate");
        if (plate == null || !plate.itemInput(2).test(stack("saturnite_mechanism"), true)
                || !plate.itemInput(5).test(stack("parts_legendary_tier2"), true)
                || !plate.itemInput(1).test(stack("plate_cast_saturnite"), true)) {
            helper.fail("precass.rpaplate saturnite/legendary inputs are wrong"); return;
        }
        if (!PrecAssRecipes.SKIPPED.isEmpty() || PrecAssRecipes.all().size() != 50) {
            helper.fail("PrecAss skip list is not empty or the table is not 50 entries: "
                    + PrecAssRecipes.all().size()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "exp1")
    public static void plasmaForgeExp1RecipesMatchOriginal(GameTestHelper helper) {
        checkForge(helper, "plsm.bhole", "singularity_bhole", 10_000_000L, 1_200, 10_000_000L, HbmFluids.STELLAR_FLUX, 16_000, new int[]{1});
        checkForge(helper, "plsm.sparksing", "singularity_spark", 10_000_000L, 1_200, 10_000_000L, HbmFluids.ASCHRAB, 4_000, new int[]{1, 24, 1});
        checkForge(helper, "plsm.exsteelplating", "item_expensive_steel_plating", 1_000_000L, 40, 100_000L, null, 0, new int[]{4, 4, 16});
        checkForge(helper, "plsm.excircuit", "item_expensive_circuit", 1_000_000L, 80, 100_000L, HbmFluids.SULFURIC_ACID, 1_000, new int[]{12, 8, 4});
        checkForge(helper, "plsm.exleadplating", "item_expensive_lead_plating", 1_000_000L, 80, 100_000L, HbmFluids.LUBRICANT, 1_000, new int[]{2, 8, 2, 32});
        checkForge(helper, "plsm.excomputer", "item_expensive_computer", 1_000_000L, 240, 100_000L, HbmFluids.PERFLUOROMETHYL, 2_000, new int[]{3, 4, 4, 8});
        checkForge(helper, "plsm.exgold", "item_expensive_gold_dust", 1_000_000L, 120, 100_000L, null, 0, new int[]{64, 64});
        checkForge(helper, "plsm.cmbtubes", "item_expensive_cmb_tubes", 12_500_000L, 6_000, 10_000_000L, HbmFluids.REFORMGAS, 4_000, new int[]{3, 4, 12});
        checkForge(helper, "plsm.dfccore", "dfc_core", 50_000_000L, 12_000, 100_000_000L, HbmFluids.STELLAR_FLUX, 12_000, new int[]{16, 16, 12, 1, 64});
        checkForge(helper, "plsm.dfccoresing", "ams_core_sing", 50_000_000L, 1_200, 10_000_000L, null, 0, new int[]{1, 16, 16});
        checkForge(helper, "plsm.dfccorewormhole", "ams_core_wormhole", 50_000_000L, 1_200, 10_000_000L, HbmFluids.ASCHRAB, 16_000, new int[]{1, 32, 16});
        checkForge(helper, "plsm.dfccoreeoh", "ams_core_eyeofharmony", 50_000_000L, 1_200, 10_000_000L, HbmFluids.ASCHRAB, 16_000, new int[]{1, 32, 64, 32});
        checkForge(helper, "plsm.dfccorespark", "ams_core_thingy", 50_000_000L, 1_200, 10_000_000L, HbmFluids.STELLAR_FLUX, 64_000, new int[]{1, 64, 64, 32, 64});
        // The four ANY-group / fluid-output recipes joined the table in the recipes2b slice;
        // Recipes2bGameTests verifies their exact values.
        for (String ported : new String[]{"plsm.exheavyframe", "plsm.exferroplating", "plsm.explastic", "plsm.bronzetubes"}) {
            if (FusionForgeRecipes.byName(ported) == null) {
                helper.fail(ported + " is missing (ported by recipes2b)"); return;
            }
        }
        if (FusionForgeRecipes.all().size() != 51
                || FusionForgeRecipes.inGroup(FusionForgeRecipes.GROUP_PLATES).size() != 11) {
            helper.fail("Plasma forge table/group counts are not 51/11"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "exp1")
    public static void solderingFortuneRecipesMatchOriginal(GameTestHelper helper) {
        SolderingRecipe one = SolderingRecipes.byId(helper.getLevel(), new ResourceLocation("hbm:soldering/upgrade_fortune_1"));
        if (one == null || one.duration() != 200 || one.consumption() != 1_000L || one.fluid() != null
                || !one.output().is(item("upgrade_fortune_1"))
                || !one.pcb().get(1).ingredient().test(new ItemStack(item("powder_niobium")))) {
            helper.fail("soldering upgrade_fortune_1 values are wrong"); return;
        }
        SolderingRecipe two = SolderingRecipes.byId(helper.getLevel(), new ResourceLocation("hbm:soldering/upgrade_fortune_2"));
        if (two == null || two.duration() != 300 || two.consumption() != 10_000L || two.fluid() != null
                || !two.toppings().get(0).ingredient().test(new ItemStack(item("circuit_chip")))
                || !two.toppings().get(1).ingredient().test(new ItemStack(item("circuit_capacitor")))) {
            helper.fail("soldering upgrade_fortune_2 values are wrong"); return;
        }
        SolderingRecipe three = SolderingRecipes.byId(helper.getLevel(), new ResourceLocation("hbm:soldering/upgrade_fortune_3"));
        if (three == null || three.duration() != 400 || three.consumption() != 25_000L
                || three.fluid() != HbmFluids.SOLVENT || three.fluidAmount() != 500
                || !three.pcb().get(0).ingredient().test(new ItemStack(item("upgrade_fortune_2")))) {
            helper.fail("soldering upgrade_fortune_3 values are wrong"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "exp1")
    public static void particleAcceleratorExp1Collisions(GameTestHelper helper) throws Exception {
        checkCollision(helper, "particle_copper", "billet_u238", 10_000, "singularity_proto", "nuclear_waste_tiny");
        checkCollision(helper, "item_expensive_gold_dust", "ingot_schrabidium", 10_000, "item_expensive_degenerate_matter", null);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "exp1")
    public static void chemMutateAnthraxWeightedOutput(GameTestHelper helper) {
        ChemicalPlantRecipe recipe = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.mutateanthrax");
        if (recipe == null || recipe.duration() != 600 || recipe.power() != 2_000L || recipe.pool() != null
                || recipe.itemInputCount() != 3 || recipe.fluidInputCount() != 1
                || recipe.fluidInput(0).fluid() != HbmFluids.WATER || recipe.fluidInput(0).amount() != 4_000
                || !recipe.itemInput(0).ingredient().test(stack("bacteria_anthrax_inert"))
                || !recipe.itemInput(1).ingredient().test(stack("bacteria_agar"))
                || !recipe.itemInput(2).ingredient().test(stack("nugget_co60"))
                || recipe.weightedOutputCount() != 3 || recipe.weightedTotal() != 100
                || !recipe.weightedOutput(0).stack().is(item("bacteria_anthrax_mutated")) || recipe.weightedOutput(0).weight() != 1
                || !recipe.weightedOutput(1).stack().is(item("bacteria_anthrax_dead")) || recipe.weightedOutput(1).weight() != 79
                || !recipe.weightedOutput(2).stack().is(item("bacteria_anthrax_inert")) || recipe.weightedOutput(2).weight() != 20
                || recipe.itemOutputCount() != 1 || !recipe.itemOutput(0).stack().is(item("nuclear_waste_tiny"))
                || recipe.itemOutput(0).chance() != 1F) {
            helper.fail("chem.mutateanthrax does not carry the original weighted values"); return;
        }
        int mutated = 0, dead = 0, inert = 0, other = 0;
        RandomSource random = RandomSource.create(12345L);
        for (int i = 0; i < 3_000; i++) {
            ItemStack rolled = recipe.collapseWeighted(random);
            if (rolled.getCount() != 1) other++;
            else if (rolled.is(item("bacteria_anthrax_mutated"))) mutated++;
            else if (rolled.is(item("bacteria_anthrax_dead"))) dead++;
            else if (rolled.is(item("bacteria_anthrax_inert"))) inert++;
            else other++;
        }
        if (other != 0 || mutated == 0 || inert == 0 || dead <= inert) {
            helper.fail("Weighted pick distribution is wrong: " + mutated + "/" + dead + "/" + inert); return;
        }
        // Network round-trip keeps the weighted group.
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        ChemicalPlantRegistration.CHEMICAL_PLANT_SERIALIZER.get().toNetwork(buffer, recipe);
        ChemicalPlantRecipe copy = ChemicalPlantRegistration.CHEMICAL_PLANT_SERIALIZER.get().fromNetwork(recipe.getId(), buffer);
        if (copy.weightedOutputCount() != 3 || copy.weightedOutput(1).weight() != 79
                || !copy.weightedOutput(1).stack().is(item("bacteria_anthrax_dead"))) {
            helper.fail("chem.mutateanthrax weighted group did not survive the network round-trip"); return;
        }
        // The weighted slot must be empty for the machine to run (original canFitOutput rule).
        ChemicalPlantEntity entity = new ChemicalPlantEntity(BlockPos.ZERO,
                ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT.get().defaultBlockState());
        entity.setItem(ChemicalPlantEntity.SLOT_ITEM_INPUT, stack("bacteria_anthrax_inert"));
        entity.setItem(ChemicalPlantEntity.SLOT_ITEM_INPUT + 1, stack("bacteria_agar"));
        entity.setItem(ChemicalPlantEntity.SLOT_ITEM_INPUT + 2, stack("nugget_co60"));
        entity.inputTanks[0].setTankType(HbmFluids.WATER);
        entity.inputTanks[0].setFill(4_000);
        entity.power = 100_000L;
        if (!entity.canProcess(recipe, 1D, 1D)) {
            helper.fail("chem.mutateanthrax cannot run with an empty weighted slot"); return;
        }
        entity.setItem(ChemicalPlantEntity.SLOT_ITEM_OUTPUT, stack("bacteria_anthrax_dead"));
        if (entity.canProcess(recipe, 1D, 1D)) {
            helper.fail("chem.mutateanthrax ran with an occupied weighted slot"); return;
        }
        if (ChemicalPlantRecipes.all(helper.getLevel()).size() != 82 || !ChemicalPlantRecipes.SKIPPED_NAMES.isEmpty()) {
            helper.fail("Chemical plant counts are not 82 loaded / 0 skipped"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "exp1")
    public static void bobmazonFolderOffersAndStillSkipped(GameTestHelper helper) {
        BobmazonOffers.Offer folder = BobmazonOffers.STANDARD.get(6);
        BobmazonOffers.Offer discover = BobmazonOffers.STANDARD.get(7);
        if (!folder.itemId().equals("hbm:blueprint_folder") || folder.count() != 1
                || folder.requirement() != BobmazonOffers.Requirement.ASSEMBLY || folder.cost() != 64
                || folder.sourceIndex() != 6 || folder.item() == null) {
            helper.fail("blueprint_folder Bobmazon offer is wrong"); return;
        }
        if (!discover.itemId().equals("hbm:blueprint_folder_discover") || discover.count() != 1
                || discover.requirement() != BobmazonOffers.Requirement.OIL || discover.cost() != 256
                || discover.sourceIndex() != 7) {
            helper.fail("blueprint_folder_discover Bobmazon offer is wrong"); return;
        }
        if (BobmazonOffers.originalCount(BobmazonOffers.CatalogKind.STANDARD) != 34) {
            helper.fail("Original standard offer total changed"); return;
        }
        helper.succeed();
    }

    private static void checkAsm(GameTestHelper helper, String path, int duration, long power, int[] counts, int fluids) {
        AssemblyRecipe recipe = asm(helper, path);
        boolean ok = recipe != null && recipe.duration() == duration && recipe.power() == power
                && recipe.inputCount() == counts.length && recipe.output().is(item(path));
        if (ok) {
            for (int i = 0; i < counts.length; i++) ok &= recipe.count(i) == counts[i];
        }
        ok &= (recipe != null && recipe.inputFluid() != null) == (fluids >= 1);
        ok &= (recipe != null && recipe.outputFluid() != null) == (fluids >= 2);
        helper.assertTrue(ok, "assembly/" + path + " does not carry the original values");
    }

    private static void checkPair(GameTestHelper helper, String name, int duration, long power, int[] counts, int chance, int reclaim) {
        PrecAssRecipe recipe = PrecAssRecipes.byName(name);
        boolean ok = recipe != null && recipe.duration() == duration && recipe.power() == power
                && recipe.itemInputCount() == counts.length && recipe.outputCount() == 1;
        if (ok) {
            for (int i = 0; i < counts.length; i++) ok &= recipe.itemInput(i).count() == counts[i];
            var candidates = recipe.output(0).candidates();
            ok &= candidates.size() == 2 && candidates.get(0).weight() == chance
                    && candidates.get(1).weight() == 100 - chance && candidates.get(1).brokenOf() != null;
        }
        PrecAssRecipe recycle = PrecAssRecipes.byName(name + ".recycle");
        ok &= recycle != null && recycle.outputCount() == counts.length;
        if (ok) {
            for (int i = 0; i < counts.length; i++) {
                ok &= Math.abs(recycle.output(i).candidates().get(0).chance() - reclaim / 100F) < 0.001F;
            }
        }
        helper.assertTrue(ok, name + " does not carry the original pair values");
    }

    private static void checkPlain(GameTestHelper helper, String name, String outputId, int[] counts) {
        PrecAssRecipe recipe = PrecAssRecipes.byName(name);
        boolean ok = recipe != null && recipe.duration() != 0 && recipe.duration() == 3_600
                && recipe.power() == 25_000L && "discover.rpa".equals(recipe.pool())
                && recipe.itemInputCount() == counts.length && recipe.outputCount() == 1
                && !recipe.enable528() && recipe.output(0).candidates().size() == 1
                && recipe.output(0).candidates().get(0).stack().is(item(outputId));
        if (ok) {
            for (int i = 0; i < counts.length; i++) ok &= recipe.itemInput(i).count() == counts[i];
        }
        helper.assertTrue(ok, name + " does not carry the original plain values");
    }

    private static void checkForge(GameTestHelper helper, String name, String outputId, long ignition, int duration,
                                   long power, com.hbm.port.api.fluid.HbmFluid fluid, int fluidAmount, int[] counts) {
        FusionForgeRecipes.Recipe recipe = FusionForgeRecipes.byName(name);
        boolean ok = recipe != null && recipe.ignitionTemp() == ignition && recipe.duration() == duration
                && recipe.power() == power && recipe.inputFluid() == fluid && recipe.inputFluidAmount() == fluidAmount
                && recipe.inputs().size() == counts.length && recipe.output().is(item(outputId));
        if (ok) {
            for (int i = 0; i < counts.length; i++) ok &= recipe.inputs().get(i).count() == counts[i];
        }
        helper.assertTrue(ok, name + " does not carry the original plasma-forge values");
    }

    private static void checkCollision(GameTestHelper helper, String first, String second, int momentum,
                                       String output1, String output2) throws Exception {
        Class<?> recipeClass = Class.forName("com.hbm.port.block.pa.Particle$Recipe");
        Method match = recipeClass.getDeclaredMethod("match", Particle.class);
        match.setAccessible(true);
        Particle particle = new Particle(null, BlockPos.ZERO, Direction.NORTH, stack(first), stack(second));
        Object matched = match.invoke(null, particle);
        helper.assertTrue(matched != null, "No PA collision for " + first + " + " + second);
        int actualMomentum = (Integer) accessor(recipeClass, "momentum").invoke(matched);
        Object out1 = accessor(recipeClass, "output1").invoke(matched);
        Object out2 = accessor(recipeClass, "output2").invoke(matched);
        helper.assertTrue(actualMomentum == momentum && output1.equals(out1)
                && (output2 == null ? out2 == null : output2.equals(out2)),
                "PA collision " + first + " + " + second + " values are wrong");
    }

    private static Method accessor(Class<?> type, String name) throws Exception {
        Method method = type.getDeclaredMethod(name);
        method.setAccessible(true);
        return method;
    }

    private static AssemblyRecipe asm(GameTestHelper helper, String path) {
        return helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", "assembly/" + path))
                .filter(recipe -> recipe instanceof AssemblyRecipe).map(recipe -> (AssemblyRecipe) recipe).orElse(null);
    }

    private static boolean checkAsset(GameTestHelper helper, String id) throws Exception {
        String model = new String(readAsset("/assets/hbm/models/item/" + id + ".json"), StandardCharsets.UTF_8);
        if (!model.contains("\"hbm:item/" + id + "\"")) {
            helper.fail("Item model for " + id + " does not reference its texture"); return false;
        }
        if (readAsset("/assets/hbm/textures/item/" + id + ".png").length == 0) {
            helper.fail("Missing item texture " + id); return false;
        }
        return true;
    }

    private static byte[] readAsset(String path) throws Exception {
        try (InputStream stream = ExpGameTests.class.getResourceAsStream(path)) {
            if (stream == null) throw new IllegalStateException("Missing asset " + path);
            return stream.readAllBytes();
        }
    }

    private static String sha(String path) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(readAsset(path));
        StringBuilder out = new StringBuilder();
        for (byte b : digest) out.append(String.format("%02x", b));
        return out.toString();
    }

    private static Item item(String id) {
        String pair = id.contains(":") ? id : "hbm:" + id;
        return BuiltInRegistries.ITEM.get(new ResourceLocation(pair));
    }

    private static ItemStack stack(String id) {
        return new ItemStack(item(id));
    }
}
