package com.hbm.port.item.recipes2;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.item.bobmazon.BobmazonOffers;
import com.hbm.port.machine.assembly.AssemblyEntity;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import com.hbm.port.machine.assembly.AssemblyRecipes;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.assembly.BlueprintItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.cyclotron.CyclotronRecipes;
import com.hbm.port.machine.cyclotron.PurexRecipe;
import com.hbm.port.machine.cyclotron.PurexRecipes;
import com.hbm.port.machine.fusion.FusionForgeRecipes;
import com.hbm.port.machine.fusion.FusionMachineBlock;
import com.hbm.port.machine.fusion.FusionNodes;
import com.hbm.port.machine.fusion.FusionPlasmaForgeEntity;
import com.hbm.port.machine.fusion.FusionStage2Registration;
import com.hbm.port.machine.icf.IcfVariantItem;
import com.hbm.port.machine.mixer.MixerRecipe;
import com.hbm.port.machine.mixer.MixerRecipes;
import com.hbm.port.machine.oreproc.CrystallizerRecipe;
import com.hbm.port.machine.oreproc.OreProcRegistration;
import com.hbm.port.machine.utilmachines.CombinationRecipes;
import com.hbm.port.machine.welder.ArcWelderRecipe;
import com.hbm.port.machine.welder.ArcWelderRecipes;
import com.hbm.port.machine.workshop.SolderingRecipe;
import com.hbm.port.machine.workshop.SolderingRecipes;
import com.hbm.port.material.circuit.CircuitRegistration;
import com.hbm.port.material.circuit.CircuitType;
import com.hbm.port.material.missing.MissingItemsRegistration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the recipes2b slice: the plasma-forge ANY-group inputs and fluid output,
 * the assembly/mixer/crystallizer/combination/anvil/soldering/arc-welder slots they unblocked,
 * the cyclotron lithium series, the PUREX pile/watz rows, the new Bobmazon offers and the two
 * new upgrade items. Batch {@code recipes2b}.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Recipes2bGameTests {
    private static final BlockPos FORGE_POS = new BlockPos(3, 1, 3);
    private static final BlockPos ASSEMBLY_POS = new BlockPos(1, 1, 1);

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, id));
    }

    private static ItemStack stack(String id) { return new ItemStack(item(id)); }

    private static ItemStack stack(String id, int count) { return new ItemStack(item(id), count); }

    private static boolean ok(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(message);
        return condition;
    }

    /// PLASMA FORGE MODEL ///

    @GameTest(template = "empty", batch = "recipes2b")
    public static void plasmaAnyGroupInputModelRoundTrips(GameTestHelper helper) {
        FusionForgeRecipes.Input any = FusionForgeRecipes.Input.anyOf(
                List.of(new ItemStack(item("ingot_polymer")), new ItemStack(item("ingot_bakelite"))), 8);
        boolean pass = ok(helper, any.alternatives().size() == 2 && any.count() == 8
                        && any.stack().is(item("ingot_polymer")),
                "anyOf does not keep the group order/count")
                && ok(helper, any.matches(stack("ingot_polymer", 8)) && any.matches(stack("ingot_bakelite", 9)),
                "anyOf does not match either group member")
                && ok(helper, !any.matches(stack("ingot_polymer", 7))
                        && any.matchesIngredient(stack("ingot_polymer")), "anyOf count semantics are wrong")
                && ok(helper, !any.matches(stack("ingot_pc", 8)) && !any.matchesIngredient(stack("ingot_pc", 8)),
                "anyOf matched a non-member");
        FusionForgeRecipes.Recipe ticks = FusionForgeRecipes.byName("plsm.bronzetubes");
        pass &= ok(helper, ticks != null && ticks.hasFluidOutput()
                        && ticks.outputFluid() == HbmFluids.PERFLUOROMETHYL && ticks.outputFluidAmount() == 4_000,
                "bronzetubes fluid output did not round-trip through the model");
        FusionForgeRecipes.Recipe manual = new FusionForgeRecipes.Recipe("test.manual", 5L, 10, 20L,
                List.of(any), HbmFluids.WATER, 100, stack("ingot_polymer"), HbmFluids.STEAM, 50, null);
        pass &= ok(helper, manual.hasFluidInput() && manual.hasFluidOutput()
                        && manual.inputFluid() == HbmFluids.WATER && manual.outputFluid() == HbmFluids.STEAM
                        && manual.inputs().get(0).alternatives().size() == 2,
                "manual recipe with fluid output does not keep its fields");
        FusionForgeRecipes.Recipe plain = new FusionForgeRecipes.Recipe("test.plain", 5L, 10, 20L,
                List.of(any), null, 0, stack("ingot_polymer"), null);
        pass &= ok(helper, !plain.hasFluidOutput() && plain.outputFluid() == null && plain.outputFluidAmount() == 0,
                "the fluid-less constructor does not default the output fluid");
        if (pass) helper.succeed();
    }

    @GameTest(template = "empty", batch = "recipes2b")
    public static void plasmaRecipes2bMatchOriginal(GameTestHelper helper) {
        boolean pass = true;
        FusionForgeRecipes.Recipe dnt = FusionForgeRecipes.byName("plsm.platednt");
        pass &= check(helper, dnt != null && dnt.ignitionTemp() == 1_000_000L && dnt.duration() == 600
                && dnt.power() == 10_000_000L && dnt.inputFluid() == null && !dnt.hasFluidOutput()
                && dnt.output().is(item("plate_dineutronium")) && dnt.output().getCount() == 4
                && counts(dnt, 4, 2, 1)
                && dnt.inputs().get(0).stack().is(item("ingot_dineutronium"))
                && dnt.inputs().get(1).stack().is(item("powder_spark_mix"))
                && dnt.inputs().get(2).stack().is(item("ingot_desh")), "plsm.platednt values are wrong");
        pass &= checkForge(helper, "plsm.exheavyframe", "item_expensive_heavy_frame", 1_000_000L, 120, 100_000L,
                null, 0, 3, 8, 4, 1, 32);
        pass &= checkForge(helper, "plsm.exferroplating", "item_expensive_ferro_plating", 1_000_000L, 240, 100_000L,
                HbmFluids.UNSATURATEDS, 1_000, 3, 4, 4);
        pass &= checkForge(helper, "plsm.explastic", "item_expensive_plastic", 1_000_000L, 120, 100_000L,
                HbmFluids.SOLVENT, 1_000, 4, 16, 8);
        FusionForgeRecipes.Recipe heavy = FusionForgeRecipes.byName("plsm.exheavyframe");
        pass &= check(helper, heavy != null && heavy.inputs().get(1).alternatives().size() == 2
                && heavy.inputs().get(1).alternatives().get(0).is(item("ingot_polymer"))
                && heavy.inputs().get(1).alternatives().get(1).is(item("ingot_bakelite")),
                "exheavyframe ANY_PLASTIC group is wrong");
        FusionForgeRecipes.Recipe ferro = FusionForgeRecipes.byName("plsm.exferroplating");
        pass &= check(helper, ferro != null && ferro.inputs().get(2).alternatives().size() == 2
                && ferro.inputs().get(2).alternatives().get(0).is(item("ingot_tcalloy"))
                && ferro.inputs().get(2).alternatives().get(1).is(item("ingot_cdalloy")),
                "exferroplating ANY_RESISTANTALLOY group is wrong");
        FusionForgeRecipes.Recipe plastic = FusionForgeRecipes.byName("plsm.explastic");
        pass &= check(helper, plastic != null && plastic.inputs().get(0).alternatives().size() == 2
                && plastic.inputs().get(0).alternatives().get(0).is(item("ingot_pc"))
                && plastic.inputs().get(0).alternatives().get(1).is(item("ingot_pvc")),
                "explastic ANY_HARDPLASTIC group is wrong");
        FusionForgeRecipes.Recipe tubes = FusionForgeRecipes.byName("plsm.bronzetubes");
        pass &= check(helper, tubes != null && tubes.ignitionTemp() == 10_000_000L && tubes.duration() == 600
                && tubes.power() == 1_000_000L && tubes.inputFluid() == HbmFluids.PERFLUOROMETHYL_COLD
                && tubes.inputFluidAmount() == 4_000 && tubes.outputFluid() == HbmFluids.PERFLUOROMETHYL
                && tubes.outputFluidAmount() == 4_000 && counts(tubes, 3, 1, 4, 1)
                && tubes.inputs().get(2).alternatives().size() == 2
                && tubes.inputs().get(2).alternatives().get(0).is(item("plate_cast_bismuth_bronze"))
                && tubes.inputs().get(2).alternatives().get(1).is(item("plate_cast_arsenic_bronze"))
                && tubes.inputs().get(3).stack().is(item("plate_welded_zirconium")),
                "plsm.bronzetubes values are wrong");
        pass &= checkForge(helper, "plsm.hde", "part_generic_hde", 10_000_000L, 600, 25_000_000L,
                HbmFluids.STELLAR_FLUX, 4_000, 2, 1, 1);
        if (pass) helper.succeed();
    }

    @GameTest(template = "empty", batch = "recipes2b")
    public static void plasmaIcfGeraldAndCountsMatchOriginal(GameTestHelper helper) {
        boolean pass = true;
        pass &= checkIcf(helper, "plsm.icfcell", 2, true, 800, null, 0, new int[]{2, 4, 16});
        pass &= checkIcf(helper, "plsm.icfemitter", 3, true, 800, HbmFluids.XENON, 16_000, new int[]{4, 16});
        pass &= checkIcf(helper, "plsm.icfcapacitor", 4, true, 800, null, 0, new int[]{1, 16, 2});
        pass &= checkIcf(helper, "plsm.icfturbo", 5, true, 800, null, 0, new int[]{2, 4, 4});
        pass &= checkIcf(helper, "plsm.icfcasing", 0, true, 800, null, 0, new int[]{4, 4, 16});
        pass &= checkIcf(helper, "plsm.icfport", 1, true, 800, null, 0, new int[]{4, 16, 16});
        pass &= checkForge(helper, "plsm.icfcontroller", "icf_controller", 1_000_000L, 800, 10_000_000L,
                null, 0, 16, 4, 16, 16);
        pass &= checkIcf(helper, "plsm.icfscaffold", 0, false, 800, null, 0, new int[]{4, 2});
        pass &= checkIcf(helper, "plsm.icfvessel", 1, false, 800, null, 0, new int[]{1, 1, 2});
        pass &= checkIcf(helper, "plsm.icfstructural", 3, false, 800, null, 0, new int[]{2, 2, 1});
        pass &= checkForge(helper, "plsm.icfcore", "struct_icf_core", 1_000_000L, 3_000, 10_000_000L,
                null, 0, 16, 16, 16, 32, 32, 16);
        pass &= checkForge(helper, "plsm.icfpress", "machine_icf_press", 1_000_000L, 800, 10_000_000L,
                null, 0, 8, 4, 1);
        pass &= checkForge(helper, "plsm.gerald", "sat_gerald", 25_000_000L, 12_000, 50_000_000L, null, 0,
                64, 64, 64, 64, 64, 64, 64, 64, 64, 64, 12, 16);
        FusionForgeRecipes.Recipe capacitor = FusionForgeRecipes.byName("plsm.icfcapacitor");
        pass &= check(helper, capacitor != null && capacitor.inputs().get(0).alternatives().size() == 2
                        && capacitor.inputs().get(0).alternatives().get(0).is(item("plate_welded_tcalloy"))
                        && capacitor.inputs().get(0).alternatives().get(1).is(item("plate_welded_cdalloy")),
                "icfcapacitor ANY_RESISTANTALLOY welded group is wrong");
        pass &= check(helper, FusionForgeRecipes.all().size() == 51
                        && FusionForgeRecipes.inGroup(FusionForgeRecipes.GROUP_PLATES).size() == 11,
                "plasma forge counts are not 51/11: " + FusionForgeRecipes.all().size());
        for (String present : new String[]{"plsm.plateeuphemium", "plsm.schrabhammer", "ass.fensusan"}) {
            pass &= check(helper, FusionForgeRecipes.byName(present) != null,
                    present + " must be present since the oreproc2 slice");
        }
        if (pass) helper.succeed();
    }

    @GameTest(template = "fusion_layout", batch = "recipes2b", timeoutTicks = 400)
    public static void plasmaForgeRunsBronzeTubesWithFluidOutput(GameTestHelper helper) {
        FusionNodes.clearAll();
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(FORGE_POS);
        level.setBlock(pos, FusionStage2Registration.FUSION_PLASMA_FORGE.get().defaultBlockState()
                .setValue(FusionMachineBlock.FACING, Direction.EAST), Block.UPDATE_ALL);
        if (!(level.getBlockEntity(pos) instanceof FusionPlasmaForgeEntity forge)) {
            helper.fail("The plasma forge block entity was not created"); return;
        }
        forge.setItem(FusionPlasmaForgeEntity.SLOT_INPUT_FIRST, stack("item_expensive_heavy_frame", 3));
        forge.setItem(FusionPlasmaForgeEntity.SLOT_INPUT_FIRST + 1, stack("item_expensive_ferro_plating"));
        // The arsenic-bronze member proves the ANY_BISMOIDBRONZE cast group matches either alloy.
        forge.setItem(FusionPlasmaForgeEntity.SLOT_INPUT_FIRST + 2, stack("plate_cast_arsenic_bronze", 4));
        forge.setItem(FusionPlasmaForgeEntity.SLOT_INPUT_FIRST + 3, stack("plate_welded_zirconium"));
        forge.setItem(FusionPlasmaForgeEntity.SLOT_BOOSTER, stack("powder_at209"));
        forge.setRecipe("plsm.bronzetubes");
        forge.power = 200_000_000L;
        forge.inputTank.setTankType(HbmFluids.PERFLUOROMETHYL_COLD);
        forge.inputTank.setFill(4_000);

        int ticks = 0;
        while (forge.getItem(FusionPlasmaForgeEntity.SLOT_OUTPUT).isEmpty() && ticks < 300) {
            forge.receiveFusionPower(10_000_000L, 0D, 0F, 0F, 0F);
            forge.tick();
            ticks++;
        }
        boolean pass = ok(helper, ticks == 150,
                "bronzetubes did not finish in 150 boosted ticks: " + ticks)
                && ok(helper, forge.getItem(FusionPlasmaForgeEntity.SLOT_OUTPUT).is(item("item_expensive_bronze_tubes"))
                        && forge.getItem(FusionPlasmaForgeEntity.SLOT_OUTPUT).getCount() == 1,
                "bronzetubes did not produce one bronze-tubes item")
                && ok(helper, forge.inputTank.getFill() == 0
                        && forge.inputTank.getTankType() == HbmFluids.PERFLUOROMETHYL_COLD,
                "bronzetubes did not consume 4,000 mB cold perfluoromethyl")
                && ok(helper, forge.outputTank.getTankType() == HbmFluids.PERFLUOROMETHYL
                        && forge.outputTank.getFill() == 4_000,
                "bronzetubes did not produce 4,000 mB perfluoromethyl in the output tank");
        CompoundTag tag = forge.saveWithFullMetadata();
        pass &= ok(helper, tag.getInt("o") == 4_000 && tag.getInt("o_type") == HbmFluids.PERFLUOROMETHYL.getId(),
                "the output tank does not persist under the o NBT keys");
        FusionPlasmaForgeEntity restored = new FusionPlasmaForgeEntity(pos, forge.getBlockState());
        restored.load(tag);
        pass &= ok(helper, restored.outputTank.getTankType() == HbmFluids.PERFLUOROMETHYL
                        && restored.outputTank.getFill() == 4_000,
                "the output tank did not survive save and reload");
        if (pass) helper.succeed();
    }

    /// ASSEMBLY / MIXER / CRYSTALLIZER / COMBINATION ///

    @GameTest(template = "empty", batch = "recipes2b")
    public static void assemblyMineNavalAndRtgMatchOriginal(GameTestHelper helper) {
        boolean pass = true;
        AssemblyRecipe naval = assembly(helper, "mine_naval");
        pass &= check(helper, naval != null && naval.duration() == 300 && naval.power() == 100L
                && naval.pool() == null && naval.group() == null && naval.inputCount() == 4
                && naval.count(0) == 1 && naval.count(1) == 3 && naval.count(2) == 1 && naval.count(3) == 24
                && naval.input(0).test(stack("sphere_steel"))
                && naval.input(1).test(stack("pipes_steel"))
                && naval.input(2).test(stack("circuit_advanced"))
                && naval.input(3).test(stack("ingot_semtex")) && naval.input(3).test(stack("ingot_c4"))
                && naval.output().is(item("mine_naval")), "ass.minenaval values are wrong");
        AssemblyRecipe rtg = assembly(helper, "machine_rtg");
        pass &= check(helper, rtg != null && rtg.duration() == 200 && rtg.power() == 100L
                && rtg.pool() == null && rtg.group() == null && rtg.inputCount() == 4
                && rtg.count(0) == 3 && rtg.count(1) == 4 && rtg.count(2) == 16 && rtg.count(3) == 4
                && rtg.input(0).test(stack("rtg_unit"))
                && rtg.input(2).test(stack("wire_fine_red_copper"))
                && rtg.input(3).test(stack("ingot_polymer")) && rtg.input(3).test(stack("ingot_bakelite"))
                && rtg.output().is(item("machine_rtg")), "ass.rtg values are wrong");
        List<AssemblyRecipe> available = AssemblyRecipes.available(helper.getLevel(), AssemblyRecipes.POOL_PLATES);
        int copper = -1;
        for (int i = 0; i < available.size(); i++) {
            if (available.get(i).getId().toString().endsWith("assembly/plate_copper")) copper = i;
        }
        pass &= check(helper, AssemblyRecipes.all(helper.getLevel()).size() == 558 && available.size() == 555
                && copper == 478, "assembly counts/index are not 558/555/478");
        if (pass) helper.succeed();
    }

    @GameTest(template = "empty", batch = "recipes2b", timeoutTicks = 400)
    public static void assemblyMachineRunsMineNaval(GameTestHelper helper) {
        helper.setBlock(ASSEMBLY_POS, AssemblyRegistration.ASSEMBLY_MACHINE.get());
        if (!(helper.getBlockEntity(ASSEMBLY_POS) instanceof AssemblyEntity entity)) {
            helper.fail("The assembly machine block entity was not created"); return;
        }
        entity.setItem(AssemblyEntity.SLOT_BLUEPRINT, BlueprintItem.make(AssemblyRecipes.POOL_PLATES));
        entity.setRecipe("hbm:assembly/mine_naval");
        entity.setItem(AssemblyEntity.SLOT_INPUT, stack("sphere_steel"));
        entity.setItem(AssemblyEntity.SLOT_INPUT + 1, stack("pipes_steel", 3));
        entity.setItem(AssemblyEntity.SLOT_INPUT + 2, stack("circuit_advanced"));
        entity.setItem(AssemblyEntity.SLOT_INPUT + 3, stack("ingot_c4", 24));
        entity.setPower(100_000L);
        BlockPos pos = helper.absolutePos(ASSEMBLY_POS);
        // 300 ticks of 1/300 progress can land a hair below 1.0 in floating point, so tick
        // until the output appears (at most a few ticks past the nominal duration).
        int ticks = 0;
        while (entity.getItem(AssemblyEntity.SLOT_OUTPUT).isEmpty() && ticks < 400) {
            AssemblyEntity.serverTick(helper.getLevel(), pos, helper.getLevel().getBlockState(pos), entity);
            ticks++;
        }
        boolean pass = ok(helper, ticks >= 300 && ticks <= 302,
                "mine_naval did not complete at the nominal 300 ticks: " + ticks)
                && ok(helper, entity.getItem(AssemblyEntity.SLOT_OUTPUT).is(item("mine_naval"))
                        && entity.getItem(AssemblyEntity.SLOT_OUTPUT).getCount() == 1,
                "the assembly machine did not produce one naval mine")
                && ok(helper, entity.getItem(AssemblyEntity.SLOT_INPUT).isEmpty()
                        && entity.getItem(AssemblyEntity.SLOT_INPUT + 1).isEmpty()
                        && entity.getItem(AssemblyEntity.SLOT_INPUT + 2).isEmpty()
                        && entity.getItem(AssemblyEntity.SLOT_INPUT + 3).isEmpty(),
                "the assembly machine did not consume the exact mine_naval inputs")
                && ok(helper, entity.power() == 100_000L - (long) ticks * 100L,
                "the assembly machine did not spend 100 HE per processing tick: " + entity.power());
        if (pass) helper.succeed();
    }

    @GameTest(template = "empty", batch = "recipes2b")
    public static void capAndCentrifugeAssemblyRecipesMatchOriginal(GameTestHelper helper) {
        boolean pass = true;
        String[][] caps = {
                {"cap_nuka", "block_cap"}, {"cap_quantum", "block_cap_quantum"},
                {"cap_sparkle", "block_cap_sparkle"}, {"cap_rad", "block_cap_rad"},
                {"cap_fritz", "block_cap_fritz"}, {"cap_korl", "block_cap_korl"}};
        for (String[] cap : caps) {
            AssemblyRecipe recipe = assembly(helper, cap[1].equals("block_cap") ? "cap_nuka" : "cap_" + cap[0].substring(4));
            pass &= check(helper, recipe != null && recipe.duration() == 10 && recipe.power() == 100L
                    && recipe.inputCount() == 2 && recipe.count(0) == 64 && recipe.count(1) == 64
                    && recipe.input(0).test(stack(cap[0])) && recipe.input(1).test(stack(cap[0]))
                    && recipe.output().is(item(cap[1])), "cap assembly recipe is wrong for " + cap[1]);
        }
        AssemblyRecipe element = assembly(helper, "centrifuge_element");
        pass &= check(helper, element != null && element.duration() == 100 && element.power() == 100L
                && element.inputCount() == 3 && element.count(0) == 4 && element.count(1) == 4 && element.count(2) == 1
                && element.input(0).test(stack("plate_dura_steel"))
                && element.input(1).test(stack("plate_titanium"))
                && element.input(2).test(stack("motor"))
                && element.output().is(item("centrifuge_element")), "ass.centrifugetower values are wrong");
        if (pass) helper.succeed();
    }

    @GameTest(template = "empty", batch = "recipes2b")
    public static void mixerCrystallizerCombinationMatchOriginal(GameTestHelper helper) {
        boolean pass = true;
        MixerRecipe pheromone = mixer(helper, "pheromone_m");
        pass &= check(helper, pheromone != null && pheromone.outputFluid() == HbmFluids.PHEROMONE_M
                && pheromone.outputAmount() == 2_000 && pheromone.duration() == 10
                && pheromone.input1() != null && pheromone.input1().fluid() == HbmFluids.PHEROMONE
                && pheromone.input1().amount() == 1_500
                && pheromone.input2() != null && pheromone.input2().fluid() == HbmFluids.BLOOD
                && pheromone.input2().amount() == 500
                && pheromone.solidCount() == 1 && pheromone.solidInput().test(stack("pill_herbal")),
                "mixer PHEROMONE_M values are wrong");
        MixerRecipe bauxite = mixer(helper, "bauxite_solution");
        pass &= check(helper, bauxite != null && bauxite.outputFluid() == HbmFluids.BAUXITE_SOLUTION
                && bauxite.outputAmount() == 300 && bauxite.duration() == 80
                && bauxite.input1() != null && bauxite.input1().fluid() == HbmFluids.LYE
                && bauxite.input1().amount() == 50 && bauxite.input2() == null
                && bauxite.solidCount() == 1 && bauxite.solidInput().test(stack("stone_resource_bauxite")),
                "mixer BAUXITE_SOLUTION values are wrong");
        pass &= check(helper, MixerRecipes.all(helper.getLevel()).size() == 50
                && MixerRecipes.SKIPPED_ENTRIES.isEmpty() && MixerRecipes.SKIPPED_OUTPUTS.isEmpty(),
                "mixer counts/skip lists are wrong");
        CrystallizerRecipe quartz = crystallizer(helper, "quartz_sand");
        pass &= check(helper, quartz != null && quartz.input().test(stack("sand_mix_quartz"))
                && quartz.acid() == HbmFluids.NITROGLYCERIN && quartz.acidAmount() == 1_000
                && quartz.output().is(item("ball_dynamite")) && quartz.output().getCount() == 16
                && quartz.duration() == 20 && quartz.itemAmount() == 1
                && Float.compare(quartz.productivity(), 0F) == 0, "crystallizer quartz_sand values are wrong");
        pass &= check(helper, helper.getLevel().getRecipeManager()
                        .getAllRecipesFor(OreProcRegistration.CRYSTALLIZER_TYPE.get()).size() == 286,
                "crystallizer count is not 286 (base + quartz_sand + oreproc2 + bedrock roasts + oreworld1)");
        boolean passCombination = ok(helper, CombinationRecipes.count() == 50,
                "combination count is not 50 (base + 3 tar + sodalite + bedrock roasts)");
        var sodalite = CombinationRecipes.find(stack("gem_sodalite"));
        passCombination &= ok(helper, sodalite != null && sodalite.output().is(item("powder_sodium"))
                && sodalite.fluid() == HbmFluids.CHLORINE && sodalite.fluidAmount() == 100,
                "combination sodalite entry is wrong");
        pass &= passCombination;
        if (pass) helper.succeed();
    }

    /// ANVIL ///

    @GameTest(template = "empty", batch = "recipes2b")
    public static void anvilRecipes2bMatchOriginal(GameTestHelper helper) {
        boolean pass = true;
        pass &= checkAnvil(helper, "powder_quartz", Items.QUARTZ, 3);
        pass &= checkAnvil(helper, "powder_lapis", Items.LAPIS_LAZULI, 3);
        pass &= checkAnvil(helper, "powder_diamond", Items.DIAMOND, 3);
        pass &= checkAnvil(helper, "powder_emerald", Items.EMERALD, 3);
        var bat = com.hbm.port.machine.anvil.AnvilRecipes.getConstruction().stream()
                .filter(r -> r.input.size() == 1 && r.input.get(0).matches(stack("machine_bat9000")))
                .findFirst().orElse(null);
        pass &= check(helper, bat != null && bat.tierLower == 3 && bat.output.size() == 2
                && bat.output.get(0).stack.is(item("plate_welded_tcalloy"))
                && bat.output.get(0).stack.getCount() == 4
                && bat.output.get(1).stack.is(item("plate_steel"))
                && bat.output.get(1).stack.getCount() == 16, "bat9000 recycling is wrong");
        var heater = findAnvil(item("heater_electric"));
        pass &= check(helper, heater != null && heater.tierLower == 3 && heater.input.size() == 5
                && heater.input.get(0).matches(stack("ingot_polymer", 4))
                && heater.input.get(0).matches(stack("ingot_bakelite", 4))
                && heater.input.get(3).matches(stack("coil_tungsten", 8))
                && heater.input.get(4).matches(stack("circuit_basic")), "electric heater recipe is wrong");
        var motor = findAnvil(MissingItemsRegistration.item("motor_desh"));
        pass &= check(helper, motor != null && motor.tierLower == 3 && motor.input.size() == 4
                && motor.input.get(1).matches(stack("ingot_polymer", 2))
                && motor.input.get(3).matches(stack("wire_dense_gold")), "desh motor recipe is wrong");
        var boiler = findAnvil(item("machine_industrial_boiler"));
        pass &= check(helper, boiler != null && boiler.tierLower == 3 && boiler.input.size() == 3
                && boiler.input.get(2).matches(stack("ingot_bakelite", 4)), "industrial boiler recipe is wrong");
        var hev = findAnvil(com.hbm.port.material.missing2.MissingItems2Registration.item("plate_armor_hev"));
        pass &= check(helper, hev != null && hev.tierLower == 4 && hev.input.size() == 3
                && hev.input.get(0).matches(stack("plate_dura_steel", 4))
                && hev.input.get(2).matches(stack("wire_fine_tungsten", 8)), "HEV plate recipe is wrong");
        var deshPlate = findAnvil(MissingItemsRegistration.item("plate_desh"));
        pass &= check(helper, deshPlate != null && deshPlate.tierLower == 3
                && deshPlate.output.size() == 1 && deshPlate.output.get(0).stack.getCount() == 4
                && deshPlate.input.size() == 3
                && deshPlate.input.get(1).matches(stack("powder_polymer", 2))
                && deshPlate.input.get(1).matches(stack("powder_bakelite", 2)), "desh plate recipe is wrong");
        pass &= check(helper, com.hbm.port.machine.anvil.AnvilRecipes.getConstruction().size() == 159,
                "anvil construction count is not 159");
        if (pass) helper.succeed();
    }

    /// SOLDERING + NEW ITEMS ///

    @GameTest(template = "empty", batch = "recipes2b")
    public static void solderingUpgradeItemsAndRecipesMatchOriginal(GameTestHelper helper) {
        boolean pass = true;
        pass &= check(helper, Recipes2Registration.UPGRADE_RADIUS.get() instanceof MachineUpgradeItem radius
                && radius.type() == MachineUpgradeItem.UpgradeType.SPECIAL && radius.tier() == 0
                && radius.getMaxStackSize() == 16, "upgrade_radius item values are wrong");
        pass &= check(helper, Recipes2Registration.UPGRADE_HEALTH.get() instanceof MachineUpgradeItem health
                && health.type() == MachineUpgradeItem.UpgradeType.SPECIAL && health.tier() == 0
                && health.getMaxStackSize() == 16, "upgrade_health item values are wrong");
        pass &= check(helper, Recipes2Registration.creativeItems().size() == 2
                && Recipes2Registration.creativeItems().contains(Recipes2Registration.UPGRADE_RADIUS.get())
                && Recipes2Registration.creativeItems().contains(Recipes2Registration.UPGRADE_HEALTH.get()),
                "upgrade creative entries are wrong");
        pass &= checkSoldering(helper, "upgrade_radius", "minecraft:glowstone_dust");
        pass &= checkSoldering(helper, "upgrade_health", "hbm:powder_lithium");
        pass &= check(helper, SolderingRecipes.all(helper.getLevel()).size() == 27,
                "soldering count is not 27");
        pass &= check(helper, helper.getLevel().getRecipeManager()
                        .byKey(new ResourceLocation("hbm:soldering/rtty_card")).isEmpty(),
                "the OpenComputers-conditional rtty_card recipe must stay absent");
        if (pass) helper.succeed();
    }

    /// ARC WELDER / PUREX / CYCLOTRON ///

    @GameTest(template = "empty", batch = "recipes2b")
    public static void arcWelderMissilePartsMatchOriginal(GameTestHelper helper) {
        boolean pass = true;
        pass &= checkArc(helper, "thruster_small", 60, 1_000L, new int[]{4, 4, 4});
        pass &= checkArc(helper, "thruster_medium", 100, 2_000L, new int[]{8, 1, 8});
        pass &= checkArc(helper, "thruster_large", 200, 5_000L, new int[]{10, 1, 12});
        pass &= checkArc(helper, "fuel_tank_small", 60, 1_000L, new int[]{6, 4, 4});
        pass &= checkArc(helper, "fuel_tank_medium", 100, 2_000L, new int[]{4, 8, 12});
        pass &= checkArc(helper, "fuel_tank_large", 200, 5_000L, new int[]{8, 12, 16});
        pass &= checkArc(helper, "missile_generic", 100, 5_000L, new int[]{1, 1, 1});
        pass &= checkArc(helper, "missile_decoy", 60, 2_500L, new int[]{1, 1, 1});
        pass &= checkArc(helper, "missile_strong", 200, 10_000L, new int[]{1, 1, 1});
        pass &= checkArc(helper, "missile_buster_strong", 200, 10_000L, new int[]{1, 1, 1});
        ArcWelderRecipe tankLarge = ArcWelderRecipes.byId(helper.getLevel(),
                new ResourceLocation("hbm:arc_welder/fuel_tank_large"));
        pass &= check(helper, tankLarge != null
                && tankLarge.ingredients().get(2).ingredient().test(stack("steel_scaffold")),
                "fuel_tank_large does not take steel scaffold");
        pass &= check(helper, helper.getLevel().getRecipeManager()
                        .getAllRecipesFor(com.hbm.port.machine.welder.WelderRegistration.ARC_WELDER_TYPE.get()).size() == 30,
                "arc welder count is not 30");
        for (String absent : new String[]{"missile_anti_ballistic", "missile_emp_strong", "missile_burst",
                "missile_nuclear"}) {
            pass &= check(helper, helper.getLevel().getRecipeManager()
                            .byKey(new ResourceLocation("hbm:arc_welder/" + absent)).isEmpty(),
                    absent + " must stay absent (missile item not ported)");
        }
        if (pass) helper.succeed();
    }

    @GameTest(template = "empty", batch = "recipes2b")
    public static void purexAndCyclotronRecipes2bMatchOriginal(GameTestHelper helper) {
        boolean pass = true;
        PurexRecipe pile = PurexRecipes.byName(helper.getLevel(), "purex.pilepu239");
        pass &= check(helper, pile != null && pile.duration() == 40 && pile.power() == 100L
                && "autoswitch.pile".equals(pile.autoSwitch()) && "purex.recycle".equals(pile.nameWrapper())
                && pile.itemInput(0).ingredient().test(stack("pile_rod.pu239"))
                && pile.fluidInput(0).fluid() == HbmFluids.SULFURIC_ACID && pile.fluidInput(0).amount() == 100
                && pile.itemOutput(0).stack().is(item("billet_pu239")) && pile.itemOutput(0).stack().getCount() == 2
                && pile.itemOutput(1).stack().is(item("billet_uranium")), "purex.pilepu239 is wrong");
        // The HES326/327 and schrab/hes Watz rows output nugget_euphemium, registered by
        // the oreproc2 slice, so those four rows are present now.
        pass &= check(helper, PurexRecipes.byName(helper.getLevel(), "purex.pwrhes326") != null
                && PurexRecipes.byName(helper.getLevel(), "purex.watzschrab") != null,
                "euphemium-output PUREX rows must be present");
        PurexRecipe watz = PurexRecipes.byName(helper.getLevel(), "purex.watzmes");
        pass &= check(helper, watz != null && watz.duration() == 60 && watz.power() == 10_000L
                && "autoswitch.watz".equals(watz.autoSwitch())
                && watz.itemInput(0).ingredient().test(stack("watz_pellet_depleted_mes"))
                && watz.fluidOutput(0).fluid() == HbmFluids.WATZ && watz.fluidOutput(0).amount() == 1_000
                && watz.itemOutput(0).stack().getCount() == 12, "purex.watzmes is wrong");
        pass &= check(helper, PurexRecipes.all(helper.getLevel()).size() == 50
                && PurexRecipes.SKIPPED_NAMES.size() == 2
                && PurexRecipes.group(helper.getLevel(), "autoswitch.pile").size() == 4
                && PurexRecipes.group(helper.getLevel(), "autoswitch.pwr").size() == 15
                && PurexRecipes.group(helper.getLevel(), "autoswitch.watz").size() == 10,
                "PUREX counts/groups are wrong");
        CyclotronRecipes.Result lithium = CyclotronRecipes.getOutput(stack("powder_lithium"), stack("part_lithium"));
        pass &= check(helper, lithium != null && lithium.output().is(item("powder_beryllium"))
                && lithium.antimatter() == 50, "lithium/lithium-dust recipe is wrong");
        CyclotronRecipes.Result plutonium = CyclotronRecipes.getOutput(stack("powder_neptunium"), stack("part_lithium"));
        pass &= check(helper, plutonium != null && plutonium.output().is(item("powder_plutonium"))
                && plutonium.antimatter() == 50, "lithium/neptunium-dust recipe is wrong");
        pass &= check(helper, CyclotronRecipes.portedCount() == 40 && CyclotronRecipes.skippedCount() == 2
                && CyclotronRecipes.skippedReasons().getOrDefault("dustPhosphorus", 0) == 2,
                "cyclotron counts are not 40/2");
        if (pass) helper.succeed();
    }

    @GameTest(template = "empty", batch = "recipes2b")
    public static void bobmazonRecipes2bOffersMatchOriginal(GameTestHelper helper) {
        boolean pass = true;
        pass &= check(helper, BobmazonOffers.STANDARD.size() == 34 && BobmazonOffers.SPECIAL.size() == 53
                && BobmazonOffers.pageCount(BobmazonOffers.CatalogKind.STANDARD) == 11
                && BobmazonOffers.pageCount(BobmazonOffers.CatalogKind.SPECIAL) == 17,
                "Bobmazon counts/pages are wrong");
        int standardCaps = 0;
        int specialCaps = 0;
        for (BobmazonOffers.Offer offer : BobmazonOffers.STANDARD) {
            standardCaps += offer.cost();
            pass &= check(helper, offer.item() != Items.AIR, "unresolved standard offer item " + offer.itemId());
        }
        for (BobmazonOffers.Offer offer : BobmazonOffers.SPECIAL) {
            specialCaps += offer.cost();
            pass &= check(helper, offer.item() != Items.AIR, "unresolved special offer item " + offer.itemId());
        }
        pass &= check(helper, standardCaps == 1496 && specialCaps == 527,
                "Bobmazon cap totals are not 1496/527: " + standardCaps + "/" + specialCaps);
        pass &= check(helper, offer(BobmazonOffers.STANDARD, "hbm:plant_flower_cd0").cost() == 64
                && offer(BobmazonOffers.STANDARD, "hbm:plant_flower_cd0").requirement() == BobmazonOffers.Requirement.NUCLEAR
                && offer(BobmazonOffers.STANDARD, "hbm:plant_flower_cd0").rating() == 8
                && offer(BobmazonOffers.STANDARD, "hbm:snowglobe_prydwen").cost() == 128
                && offer(BobmazonOffers.STANDARD, "hbm:plushie_derg").rating() == 0
                && offer(BobmazonOffers.STANDARD, "hbm:concrete_colored_ext_bronze").count() == 16
                && offer(BobmazonOffers.SPECIAL, "hbm:ingot_starmetal").cost() == 8
                && offer(BobmazonOffers.SPECIAL, "hbm:struct_launcher").count() == 40
                && offer(BobmazonOffers.SPECIAL, "hbm:crate_ammo").cost() == 2,
                "recipes2b Bobmazon offer values are wrong");
        pass &= check(helper, BobmazonOffers.STANDARD_SKIPPED.isEmpty()
                && !BobmazonOffers.STANDARD_SKIPPED.stream().anyMatch(s -> s.item().equals("gun_kit_1"))
                && !BobmazonOffers.STANDARD_SKIPPED.stream().anyMatch(s -> s.item().equals("matchstick"))
                && !BobmazonOffers.STANDARD_SKIPPED.stream().anyMatch(s -> s.item().equals("vending_machine:1"))
                && BobmazonOffers.SPECIAL_SKIPPED.size() == 2
                && BobmazonOffers.SPECIAL_SKIPPED.stream().anyMatch(s -> s.sourceIndex() == 52
                        && s.reason().contains("gun_m2") && s.reason().contains("gun_autoshotgun"))
                && BobmazonOffers.SPECIAL_SKIPPED.stream().anyMatch(s -> s.sourceIndex() == 54
                        && s.reason().contains("gun_minigun_lacunae")),
                "Bobmazon skip lists are wrong");
        if (pass) helper.succeed();
    }

    /// HELPERS ///

    private static boolean check(GameTestHelper helper, boolean condition, String message) {
        return ok(helper, condition, message);
    }

    private static boolean counts(FusionForgeRecipes.Recipe recipe, int... expected) {
        if (recipe == null || recipe.inputs().size() != expected.length) return false;
        for (int i = 0; i < expected.length; i++) if (recipe.inputs().get(i).count() != expected[i]) return false;
        return true;
    }

    private static boolean checkForge(GameTestHelper helper, String name, String outputId, long ignition,
                                      int duration, long power, com.hbm.port.api.fluid.HbmFluid fluid,
                                      int fluidAmount, int... counts) {
        FusionForgeRecipes.Recipe recipe = FusionForgeRecipes.byName(name);
        boolean pass = ok(helper, recipe != null && recipe.ignitionTemp() == ignition
                        && recipe.duration() == duration && recipe.power() == power
                        && recipe.inputFluid() == fluid && recipe.inputFluidAmount() == fluidAmount
                        && !recipe.hasFluidOutput()
                        && recipe.output().is(item(outputId)) && counts(recipe, counts),
                name + " does not carry the original plasma-forge values");
        return pass;
    }

    private static boolean checkIcf(GameTestHelper helper, String name, int variant, boolean laser,
                                    int duration, com.hbm.port.api.fluid.HbmFluid fluid, int fluidAmount,
                                    int[] counts) {
        FusionForgeRecipes.Recipe recipe = FusionForgeRecipes.byName(name);
        boolean pass = ok(helper, recipe != null && recipe.ignitionTemp() == 1_000_000L
                        && recipe.duration() == duration && recipe.power() == 10_000_000L
                        && recipe.inputFluid() == fluid && recipe.inputFluidAmount() == fluidAmount
                        && IcfVariantItem.variant(recipe.output()) == variant && counts(recipe, counts),
                name + " does not carry the original ICF values");
        return pass;
    }

    private static AssemblyRecipe assembly(GameTestHelper helper, String name) {
        return (AssemblyRecipe) helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation(HbmPort.MOD_ID, "assembly/" + name)).orElse(null);
    }

    private static MixerRecipe mixer(GameTestHelper helper, String name) {
        return (MixerRecipe) helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation(HbmPort.MOD_ID, "mixer/" + name)).orElse(null);
    }

    private static CrystallizerRecipe crystallizer(GameTestHelper helper, String name) {
        return (CrystallizerRecipe) helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation(HbmPort.MOD_ID, "crystallizer/" + name)).orElse(null);
    }

    private static com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe findAnvil(Item output) {
        // Single-output construction entries win over multi-output recycling entries that
        // merely contain the item (e.g. motor_desh in the research-reactor recycling).
        for (var recipe : com.hbm.port.machine.anvil.AnvilRecipes.getConstruction()) {
            if (recipe.output.size() == 1 && recipe.output.get(0).stack.is(output)) return recipe;
        }
        for (var recipe : com.hbm.port.machine.anvil.AnvilRecipes.getConstruction()) {
            if (recipe.output.stream().anyMatch(o -> o.stack.is(output))) return recipe;
        }
        return null;
    }

    private static boolean checkAnvil(GameTestHelper helper, String powderId, Item vanilla, int tier) {
        var recipe = findAnvil(vanilla);
        return ok(helper, recipe != null && recipe.tierLower == tier && recipe.input.size() == 1
                        && recipe.input.get(0).matches(stack(powderId))
                        && recipe.output.size() == 1 && recipe.output.get(0).stack.getCount() == 1,
                "dust conversion for " + powderId + " is wrong");
    }

    private static boolean checkSoldering(GameTestHelper helper, String name, String dustId) {
        SolderingRecipe recipe = SolderingRecipes.byId(helper.getLevel(),
                new ResourceLocation(HbmPort.MOD_ID, "soldering/" + name));
        boolean pass = ok(helper, recipe != null && recipe.duration() == 200 && recipe.consumption() == 1_000L
                        && recipe.fluid() == null && recipe.output().is(item(name))
                        && recipe.toppings().size() == 2
                        && recipe.toppings().get(0).count() == 4
                        && recipe.toppings().get(0).ingredient().test(new ItemStack(CircuitRegistration.item(CircuitType.CHIP)))
                        && recipe.toppings().get(1).count() == 4
                        && recipe.toppings().get(1).ingredient().test(new ItemStack(CircuitRegistration.item(CircuitType.CAPACITOR)))
                        && recipe.pcb().size() == 2 && recipe.pcb().get(0).count() == 1
                        && recipe.pcb().get(0).ingredient().test(stack("upgrade_template"))
                        && recipe.pcb().get(1).count() == 4
                        && recipe.pcb().get(1).ingredient().test(new ItemStack(
                                BuiltInRegistries.ITEM.get(new ResourceLocation(dustId)))),
                name + " soldering recipe does not carry the original values");
        return pass;
    }

    private static boolean checkArc(GameTestHelper helper, String name, int duration, long consumption,
                                    int[] counts) {
        ArcWelderRecipe recipe = ArcWelderRecipes.byId(helper.getLevel(),
                new ResourceLocation(HbmPort.MOD_ID, "arc_welder/" + name));
        boolean pass = recipe != null && recipe.duration() == duration && recipe.consumption() == consumption
                && recipe.output().is(item(name)) && recipe.ingredients().size() == counts.length;
        if (pass) {
            for (int i = 0; i < counts.length; i++) pass &= recipe.ingredients().get(i).count() == counts[i];
        }
        return ok(helper, pass, name + " arc welder recipe does not carry the original values");
    }

    private static BobmazonOffers.Offer offer(List<BobmazonOffers.Offer> offers, String itemId) {
        for (BobmazonOffers.Offer offer : offers) if (offer.itemId().equals(itemId)) return offer;
        return new BobmazonOffers.Offer(itemId, 0, BobmazonOffers.Requirement.NONE, -1, 0, -1);
    }
}
