package com.hbm.port.machine.assembly;

import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_NoContainer;
import com.hbm.port.fluid.container.ContainerRegistration;
import com.hbm.port.fluid.container.FluidContainerItem;
import com.hbm.port.machine.orbusprecass.BrokenItem;
import com.hbm.port.machine.orbusprecass.OrbusPrecassRegistration;
import com.hbm.port.machine.orbusprecass.PrecAssEntity;
import com.hbm.port.machine.orbusprecass.PrecAssRecipe;
import com.hbm.port.machine.orbusprecass.PrecAssRecipes;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * asmfluid1 contract tests: the {@code hbm:assembly} fluid fields (normal and expensive-alt),
 * the original fluid recipes unblocked by them, the package/unpackage templates, the real
 * assembly-machine tanks, and the precision-assembler fluid pairs.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class AssemblyFluidGameTests {
    private static final BlockPos ANCHOR = new BlockPos(1, 1, 1);

    @GameTest(template = "empty", batch = "asmfluid1")
    public static void serializerRoundTripCarriesFluids(GameTestHelper helper) {
        NonNullList<Ingredient> inputs = NonNullList.withSize(1, Ingredient.EMPTY);
        inputs.set(0, Ingredient.of(HbmPort.INGOT_COPPER.get()));
        AssemblyRecipe recipe = new AssemblyRecipe(new ResourceLocation("hbm", "test_fluid"), inputs, new int[]{2},
                new ItemStack(HbmPort.PLATE_COPPER.get()), 100, 100_000L, null, null,
                HbmFluids.PERFLUOROMETHYL_COLD, 8_000, HbmFluids.PERFLUOROMETHYL, 8_000, HbmFluids.SOLVENT, 500);
        AssemblyRecipe.Serializer serializer = (AssemblyRecipe.Serializer) AssemblyRegistration.ASSEMBLY_SERIALIZER.get();
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        serializer.toNetwork(buffer, recipe);
        AssemblyRecipe copy = serializer.fromNetwork(recipe.getId(), buffer);
        if (buffer.readableBytes() != 0 || copy.inputFluid() != HbmFluids.PERFLUOROMETHYL_COLD
                || copy.inputFluidAmount() != 8_000 || copy.outputFluid() != HbmFluids.PERFLUOROMETHYL
                || copy.outputFluidAmount() != 8_000 || copy.inputFluidEx() != HbmFluids.SOLVENT
                || copy.inputFluidExAmount() != 500 || copy.duration() != 100 || copy.power() != 100_000L
                || copy.count(0) != 2) {
            helper.fail("Network round-trip lost the assembly fluid fields");
            return;
        }
        String json = "{\"type\":\"hbm:assembly\",\"inputs\":[{\"ingredient\":{\"item\":\"hbm:ingot_copper\"},\"count\":2}],"
                + "\"output\":{\"item\":\"hbm:plate_copper\"},\"duration\":100,\"power\":100000,"
                + "\"fluid_input\":{\"fluid\":\"PERFLUOROMETHYL_COLD\",\"amount\":8000},"
                + "\"fluid_output\":{\"fluid\":\"PERFLUOROMETHYL\",\"amount\":8000},"
                + "\"fluid_input_ex\":{\"fluid\":\"SOLVENT\",\"amount\":500}}";
        AssemblyRecipe parsed = serializer.fromJson(new ResourceLocation("hbm", "test_fluid_json"),
                JsonParser.parseString(json).getAsJsonObject());
        if (parsed.inputFluid() != HbmFluids.PERFLUOROMETHYL_COLD || parsed.inputFluidAmount() != 8_000
                || parsed.outputFluid() != HbmFluids.PERFLUOROMETHYL || parsed.outputFluidAmount() != 8_000
                || parsed.inputFluidEx() != HbmFluids.SOLVENT || parsed.inputFluidExAmount() != 500
                || !parsed.input(0).test(new ItemStack(HbmPort.INGOT_COPPER.get()))) {
            helper.fail("JSON round-trip lost the assembly fluid fields");
            return;
        }
        AssemblyRecipe plain = new AssemblyRecipe(new ResourceLocation("hbm", "test_plain"), inputs, new int[]{1},
                new ItemStack(HbmPort.PLATE_COPPER.get()), 20, 10L, null, null);
        if (plain.inputFluid() != null || plain.inputFluidAmount() != 0 || plain.outputFluid() != null
                || plain.outputFluidAmount() != 0 || plain.inputFluidEx() != null || plain.inputFluidExAmount() != 0) {
            helper.fail("The fluid-less constructor must default every fluid field");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "asmfluid1")
    public static void namedFluidRecipesCarryOriginalValues(GameTestHelper helper) {
        AssemblyRecipe kit = recipe(helper, "entanglement_kit");
        if (!check(helper, kit, 200, 100, HbmFluids.XENON, 8_000, null, 0, "entanglement_kit", 1)
                || kit.count(0) != 4 || kit.count(1) != 24 || kit.count(2) != 16
                || !kit.input(0).test(stack("plate_cast_dura_steel")) || !kit.input(1).test(stack("plate_copper"))
                || !kit.input(2).test(stack("wire_dense_gold"))) {
            helper.fail("ass.entanglementkit values are wrong");
            return;
        }
        AssemblyRecipe spark = recipe(helper, "battery_pack_capacitor_spark");
        if (!check(helper, spark, 100, 100_000, HbmFluids.PERFLUOROMETHYL_COLD, 8_000,
                HbmFluids.PERFLUOROMETHYL, 8_000, "battery_pack_capacitor_spark", 1)
                || spark.count(0) != 12 || spark.count(1) != 32 || spark.count(2) != 32 || spark.count(3) != 16
                || !spark.input(0).test(stack("plate_cast_combine_steel"))
                || !spark.input(1).test(stack("powder_spark_mix")) || !spark.input(2).test(stack("pellet_charged"))
                || !spark.input(3).test(stack("circuit_chip_quantum"))) {
            helper.fail("ass.capacitorspark values are wrong");
            return;
        }
        AssemblyRecipe deut = recipe(helper, "mike_deut");
        if (!check(helper, deut, 600, 100, HbmFluids.DEUTERIUM, 10_000, null, 0, "mike_deut", 1)
                || deut.count(0) != 16 || deut.count(1) != 16
                || !deut.input(0).test(stack("plate_weaponsteel")) || !deut.input(1).test(stack("plate_titanium"))) {
            helper.fail("ass.mikedeut values are wrong");
            return;
        }
        AssemblyRecipe mirv = recipe(helper, "warhead_mirv");
        if (!check(helper, mirv, 600, 100, HbmFluids.DEUTERIUM, 4_000, null, 0, "warhead_mirv", 1)
                || mirv.count(0) != 12 || mirv.count(1) != 6 || mirv.count(2) != 8 || mirv.count(3) != 12
                || mirv.count(4) != 2 || !mirv.input(0).test(stack("plate_cast_titanium"))
                || !mirv.input(1).test(stack("plate_cast_lead")) || !mirv.input(2).test(stack("billet_pu239"))
                || !mirv.input(3).test(stack("ball_tatb")) || !mirv.input(4).test(stack("circuit_controller_advanced"))) {
            helper.fail("ass.warheadthermonuke values are wrong");
            return;
        }
        String[][] shells = {
            {"ammo_arty_chlorine", "CHLORINE"}, {"ammo_arty_phosgene", "PHOSGENE"}, {"ammo_arty_mustard_gas", "MUSTARDGAS"}};
        for (String[] shell : shells) {
            AssemblyRecipe gas = recipe(helper, shell[0]);
            HbmFluid fluid = HbmFluids.fromName(shell[1]);
            if (!check(helper, gas, 100, 1_000, fluid, 4_000, null, 0, shell[0], 1)
                    || gas.count(0) != 1 || gas.count(1) != 1 || !gas.input(0).test(stack("ammo_arty"))
                    || !gas.input(1).test(stack("ingot_polymer")) || !gas.input(1).test(stack("ingot_bakelite"))) {
                helper.fail("Gas-shell recipe " + shell[0] + " values are wrong");
                return;
            }
        }
        AssemblyRecipe heatex = recipe(helper, "pwr_heatex");
        if (heatex.inputFluid() != null || heatex.outputFluid() != null
                || heatex.inputFluidEx() != HbmFluids.PERFLUOROMETHYL || heatex.inputFluidExAmount() != 4_000) {
            helper.fail("ass.pwrheatex must carry only the expensive-alt perfluoromethyl field");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "asmfluid1")
    public static void packageTemplatesCoverEveryContainerFluid(GameTestHelper helper) {
        int packages = 0;
        int unpackages = 0;
        for (HbmFluid fluid : HbmFluids.all()) {
            if (fluid.isNone() || fluid.hasTrait(FT_NoContainer.class)) continue;
            String lower = fluid.getName().toLowerCase(java.util.Locale.US);
            AssemblyRecipe pack = recipeOrNull(helper, "fluid_pack_full_" + lower);
            AssemblyRecipe unpack = recipeOrNull(helper, "fluid_pack_unpackage_" + lower);
            if (pack == null || unpack == null || pack.duration() != 40 || pack.power() != 100L
                    || pack.inputFluid() != fluid || pack.inputFluidAmount() != 32_000 || pack.outputFluid() != null
                    || pack.output().getItem() != ContainerRegistration.FLUID_PACK_FULL
                    || FluidContainerItem.getFluid(pack.output()) != fluid
                    || pack.inputCount() != 1 || pack.count(0) != 1 || !pack.input(0).test(new ItemStack(ContainerRegistration.FLUID_PACK_EMPTY))
                    || unpack.duration() != 40 || unpack.power() != 100L || unpack.inputFluid() != null
                    || unpack.outputFluid() != fluid || unpack.outputFluidAmount() != 32_000
                    || unpack.output().getItem() != ContainerRegistration.FLUID_PACK_EMPTY
                    || unpack.inputCount() != 1 || !unpack.input(0).test(FluidContainerItem.create(ContainerRegistration.FLUID_PACK_FULL, fluid))) {
                helper.fail("Package template for " + fluid.getName() + " is missing or wrong");
                return;
            }
            packages++;
            unpackages++;
        }
        if (packages != 138 || unpackages != 138) {
            helper.fail("Expected 138 package and 138 unpackage recipes, got " + packages + "/" + unpackages);
            return;
        }
        if (recipeOrNull(helper, "fluid_pack_full_spentsteam") != null
                || recipeOrNull(helper, "fluid_pack_unpackage_smoke") != null) {
            helper.fail("No-container fluids must not get package templates");
            return;
        }
        AssemblyRecipe water = recipe(helper, "fluid_pack_unpackage_water");
        if (!water.matchesInput(0, FluidContainerItem.create(ContainerRegistration.FLUID_PACK_FULL, HbmFluids.WATER), false)
                || water.matchesInput(0, FluidContainerItem.create(ContainerRegistration.FLUID_PACK_FULL, HbmFluids.STEAM), false)
                || water.matchesInput(0, new ItemStack(ContainerRegistration.FLUID_PACK_FULL), false)) {
            helper.fail("Unpackage must accept only the pack carrying its own fluid");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "asmfluid1", timeoutTicks = 200)
    public static void machinePackagesFluidOncePerOperation(GameTestHelper helper) {
        AssemblyEntity entity = setup(helper);
        entity.setRecipe("hbm:assembly/fluid_pack_full_water");
        entity.setItem(AssemblyEntity.SLOT_INPUT, new ItemStack(ContainerRegistration.FLUID_PACK_EMPTY));
        entity.setPower(100_000L);

        tick(helper, entity);
        if (entity.inputTank.getTankType() != HbmFluids.WATER || entity.inputTank.getMaxFill() != 64_000
                || entity.inputTank.getFill() != 0 || entity.progress() != 0D || entity.power() != 100_000L) {
            helper.fail("The input tank was not conformed and resized to 64,000 mB of water");
            return;
        }
        entity.inputTank.setFill(31_999);
        tick(helper, entity);
        if (entity.progress() != 0D || entity.power() != 100_000L || entity.inputTank.getFill() != 31_999) {
            helper.fail("The machine processed with one mB of water missing");
            return;
        }
        entity.inputTank.setFill(32_000);
        tick(helper, entity);
        if (entity.progress() == 0D || entity.power() != 99_900L || entity.inputTank.getFill() != 32_000
                || entity.getItem(AssemblyEntity.SLOT_INPUT).isEmpty() || !entity.getItem(AssemblyEntity.SLOT_OUTPUT).isEmpty()) {
            helper.fail("The first processing tick drained fluid or items early");
            return;
        }
        for (int i = 0; i < 39; i++) tick(helper, entity);
        ItemStack output = entity.getItem(AssemblyEntity.SLOT_OUTPUT);
        if (entity.inputTank.getFill() != 0 || !entity.getItem(AssemblyEntity.SLOT_INPUT).isEmpty()
                || output.getItem() != ContainerRegistration.FLUID_PACK_FULL || output.getCount() != 1
                || FluidContainerItem.getFluid(output) != HbmFluids.WATER
                || entity.outputTank.getTankType() != HbmFluids.NONE) {
            helper.fail("Completion did not consume 32,000 mB and one empty pack for one full water pack");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "asmfluid1", timeoutTicks = 200)
    public static void machineUnpackagesFluidAndRejectsWrongPack(GameTestHelper helper) {
        AssemblyEntity entity = setup(helper);
        entity.setRecipe("hbm:assembly/fluid_pack_unpackage_water");
        ItemStack wrong = FluidContainerItem.create(ContainerRegistration.FLUID_PACK_FULL, HbmFluids.STEAM);
        ItemStack right = FluidContainerItem.create(ContainerRegistration.FLUID_PACK_FULL, HbmFluids.WATER);
        if (entity.canPlaceItem(AssemblyEntity.SLOT_INPUT, wrong) || !entity.canPlaceItem(AssemblyEntity.SLOT_INPUT, right)) {
            helper.fail("The unpackage input slot must reject a pack of the wrong fluid");
            return;
        }
        entity.setItem(AssemblyEntity.SLOT_INPUT, right);
        entity.setPower(100_000L);
        for (int i = 0; i < 40; i++) tick(helper, entity);
        ItemStack output = entity.getItem(AssemblyEntity.SLOT_OUTPUT);
        if (!entity.getItem(AssemblyEntity.SLOT_INPUT).isEmpty()
                || output.getItem() != ContainerRegistration.FLUID_PACK_EMPTY || output.getCount() != 1
                || entity.outputTank.getTankType() != HbmFluids.WATER || entity.outputTank.getFill() != 32_000
                || entity.outputTank.getMaxFill() != 64_000 || entity.inputTank.getTankType() != HbmFluids.NONE) {
            helper.fail("Completion did not produce one empty pack and 32,000 mB of water");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "asmfluid1")
    public static void saveLoadKeepsTanksAndCountsStayExact(GameTestHelper helper) {
        if (AssemblyRecipes.all(helper.getLevel()).size() != 537
                || AssemblyRecipes.available(helper.getLevel(), AssemblyRecipes.POOL_PLATES).size() != 534) {
            helper.fail("Assembly counts are " + AssemblyRecipes.all(helper.getLevel()).size() + "/"
                    + AssemblyRecipes.available(helper.getLevel(), AssemblyRecipes.POOL_PLATES).size()
                    + " instead of 537/534 (exp1 added the nine expensive recipes)");
            return;
        }
        int expensiveOutputs = 0;
        for (AssemblyRecipe candidate : AssemblyRecipes.all(helper.getLevel())) {
            String outputId = BuiltInRegistries.ITEM.getKey(candidate.output().getItem()).toString();
            if (outputId.contains("item_expensive")) expensiveOutputs++;
        }
        if (expensiveOutputs != 9) {
            helper.fail("Expected the nine exp1 expensive-output assembly recipes, got " + expensiveOutputs);
            return;
        }
        if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", "assembly/machine_rtg")).isPresent()) {
            helper.fail("machine_rtg must stay absent");
            return;
        }

        AssemblyEntity entity = setup(helper);
        entity.inputTank.setTankType(HbmFluids.DEUTERIUM);
        entity.inputTank.setFill(1_234);
        entity.outputTank.setTankType(HbmFluids.PETROLEUM);
        entity.outputTank.setFill(567);
        CompoundTag tag = entity.saveWithFullMetadata();
        if (tag.getInt("i") != 1_234 || tag.getInt("i_type") != HbmFluids.DEUTERIUM.getId()
                || tag.getInt("o") != 567 || tag.getInt("o_type") != HbmFluids.PETROLEUM.getId()) {
            helper.fail("Tank NBT does not use the original i/o keys");
            return;
        }
        AssemblyEntity restored = new AssemblyEntity(helper.absolutePos(ANCHOR), entity.getBlockState());
        restored.load(tag);
        if (restored.inputTank.getTankType() != HbmFluids.DEUTERIUM || restored.inputTank.getFill() != 1_234
                || restored.outputTank.getTankType() != HbmFluids.PETROLEUM || restored.outputTank.getFill() != 567) {
            helper.fail("Tanks did not survive save and reload");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout", batch = "asmfluid1", timeoutTicks = 400)
    public static void precisionAssemblerFluidRecipesAndMachineRun(GameTestHelper helper) {
        checkPrec(helper, "precass.chip_bismoid", 200, 1_000, "528.chip_bismoid", HbmFluids.PERFLUOROMETHYL, 500, 75, 375);
        checkPrec(helper, "precass.chip_quantum", 300, 20_000, "528.chip_quantum", HbmFluids.HELIUM4, 250, 90, 188);
        checkPrec(helper, "precass.controller", 400, 15_000, null, HbmFluids.PERFLUOROMETHYL, 1_000, 75, 900);
        checkPrec(helper, "precass.controller_advanced", 600, 25_000, null, HbmFluids.PERFLUOROMETHYL, 4_000, 50, 3_000);
        checkPrec(helper, "precass.controller_quantum", 600, 250_000, null, HbmFluids.PERFLUOROMETHYL_COLD, 6_000, 75, 4_500);
        checkPrec(helper, "precass.upgrade_speed_iii", 400, 25_000, null, HbmFluids.SOLVENT, 500, 25, 375);
        checkPrec(helper, "precass.upgrade_ab_iii", 400, 25_000, null, HbmFluids.SOLVENT, 500, 25, 375);
        PrecAssRecipe clock = PrecAssRecipes.byName("precass.atomic_clock");
        if (clock == null || clock.duration() != 200 || clock.power() != 2_000L || !"528.strontium".equals(clock.pool())
                || clock.fluidInput() != null || !clock.itemInput(2).test(stack("wire_fine_zirconium"), true)
                || !clock.itemInput(3).test(stack("powder_strontium"), true)) {
            helper.fail("precass.atomic_clock values are wrong");
            return;
        }
        for (String ported : new String[]{"precass.upgrade_fortune_ii", "precass.upgrade_fortune_iii",
                "precass.crystalcircuit", "precass.singularity"}) {
            if (PrecAssRecipes.byName(ported) == null || PrecAssRecipes.SKIPPED.contains(ported)) {
                helper.fail("Exp1 precision recipe " + ported + " bookkeeping is wrong");
                return;
            }
        }

        BlockPos core = new BlockPos(1, 1, 1);
        PrecAssEntity entity = buildPrecAss(helper, core);
        if (entity == null) { helper.fail("PrecAss core was not created"); return; }
        entity.setItem(PrecAssEntity.SLOT_BLUEPRINT, BlueprintItem.make("528.chip_bismoid"));
        entity.setRecipe("precass.chip_bismoid", false);
        PrecAssRecipe recipe = entity.getRecipe();
        for (int i = 0; i < recipe.itemInputCount(); i++) {
            ItemStack inputStack = recipe.itemInput(i).accepted().get(0).copy();
            inputStack.setCount(recipe.itemInput(i).count());
            entity.setItem(PrecAssEntity.SLOT_ITEM_INPUT + i, inputStack);
        }
        entity.power = 1_000_000L;
        tickPrec(helper, core, entity);
        if (entity.inputTank.getTankType() != HbmFluids.PERFLUOROMETHYL || entity.inputTank.getFill() != 0
                || entity.progress != 0D) {
            helper.fail("The precision input tank was not conformed to perfluoromethyl");
            return;
        }
        entity.inputTank.setFill(500);
        for (int i = 0; i < recipe.duration(); i++) tickPrec(helper, core, entity);
        if (entity.inputTank.getFill() != 0) {
            helper.fail("The completed cycle did not consume 500 mB of perfluoromethyl");
            return;
        }
        for (int i = 0; i < recipe.itemInputCount(); i++) {
            if (!entity.getItem(PrecAssEntity.SLOT_ITEM_INPUT + i).isEmpty()) {
                helper.fail("Precision input " + i + " was not consumed");
                return;
            }
        }
        ItemStack output = entity.getItem(PrecAssEntity.SLOT_ITEM_OUTPUT);
        ItemStack real = stack("circuit_chip_bismoid");
        if (output.getCount() != 1 || (!output.is(real.getItem()) && !BrokenItem.isBrokenOf(output, real))) {
            helper.fail("The finished precision cycle yielded no chip or its broken counterpart");
            return;
        }
        helper.succeed();
    }

    private static void checkPrec(GameTestHelper helper, String name, int duration, long power, String pool,
                                  HbmFluid fluid, int amount, int chance, int recycleAmount) {
        PrecAssRecipe recipe = PrecAssRecipes.byName(name);
        if (recipe == null || recipe.duration() != duration || recipe.power() != power
                || (pool == null ? recipe.pool() != null : !pool.equals(recipe.pool())) || !recipe.enable528()
                || recipe.fluidInput() == null || recipe.fluidInput().fluid() != fluid
                || recipe.fluidInput().amount() != amount || recipe.fluidInput().pressure() != 0
                || recipe.fluidOutput() != null || recipe.outputCount() != 1 || !recipe.output(0).multi()
                || recipe.output(0).candidates().size() != 2
                || recipe.output(0).candidates().get(0).weight() != chance
                || recipe.output(0).candidates().get(1).weight() != 100 - chance) {
            helper.fail(name + " does not carry the original duration/power/pool/fluid/chance values");
            return;
        }
        PrecAssRecipe recycle = PrecAssRecipes.byName(name + ".recycle");
        if (recycle == null || recycle.fluidInput() != null || recycle.fluidOutput() == null
                || recycle.fluidOutput().fluid() != fluid || recycle.fluidOutput().amount() != recycleAmount
                || recycle.fluidOutput().pressure() != 0) {
            helper.fail(name + ".recycle does not return the reclaimed fluid share");
        }
    }

    private static boolean check(GameTestHelper helper, AssemblyRecipe recipe, int duration, long power,
                                 HbmFluid inputFluid, int inputAmount, HbmFluid outputFluid, int outputAmount,
                                 String outputId, int outputCount) {
        return recipe != null && recipe.duration() == duration && recipe.power() == power && recipe.pool() == null
                && recipe.group() == null && recipe.inputFluid() == inputFluid
                && recipe.inputFluidAmount() == inputAmount && recipe.outputFluid() == outputFluid
                && recipe.outputFluidAmount() == outputAmount && recipe.inputFluidEx() == null
                && recipe.output().is(item(outputId)) && recipe.output().getCount() == outputCount;
    }

    private static AssemblyRecipe recipe(GameTestHelper helper, String name) {
        AssemblyRecipe recipe = recipeOrNull(helper, name);
        if (recipe == null) throw new IllegalStateException("Missing assembly recipe " + name);
        return recipe;
    }

    private static AssemblyRecipe recipeOrNull(GameTestHelper helper, String name) {
        return helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", "assembly/" + name))
                .filter(candidate -> candidate instanceof AssemblyRecipe)
                .map(candidate -> (AssemblyRecipe) candidate)
                .orElse(null);
    }

    private static AssemblyEntity setup(GameTestHelper helper) {
        helper.setBlock(ANCHOR, AssemblyRegistration.ASSEMBLY_MACHINE.get());
        AssemblyEntity entity = (AssemblyEntity) helper.getBlockEntity(ANCHOR);
        if (entity == null) throw new IllegalStateException("Missing assembly machine block entity");
        entity.setItem(AssemblyEntity.SLOT_BLUEPRINT, BlueprintItem.make(AssemblyRecipes.POOL_PLATES));
        return entity;
    }

    private static void tick(GameTestHelper helper, AssemblyEntity entity) {
        BlockPos pos = helper.absolutePos(ANCHOR);
        AssemblyEntity.serverTick(helper.getLevel(), pos, helper.getLevel().getBlockState(pos), entity);
    }

    private static PrecAssEntity buildPrecAss(GameTestHelper helper, BlockPos core) {
        BlockPos anchor = core.relative(Direction.NORTH);
        BlockState state = OrbusPrecassRegistration.MACHINE_PRECASS.get().defaultBlockState()
                .setValue(com.hbm.port.machine.orbusprecass.PrecAssBlock.FACING, Direction.NORTH);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((com.hbm.port.machine.orbusprecass.PrecAssBlock) placed.getBlock()).setPlacedBy(helper.getLevel(),
                helper.absolutePos(anchor), placed, helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof PrecAssEntity precAss ? precAss : null;
    }

    private static void tickPrec(GameTestHelper helper, BlockPos core, PrecAssEntity entity) {
        BlockPos absolute = helper.absolutePos(core);
        PrecAssEntity.serverTick(helper.getLevel(), absolute, helper.getLevel().getBlockState(absolute), entity);
    }

    private static Item item(String id) { return BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", id)); }
    private static ItemStack stack(String id) { return new ItemStack(item(id)); }
}
