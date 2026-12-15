package com.hbm.port.material.uf6;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FT_Corrosive;
import com.hbm.port.api.fluid.trait.FT_VentRadiation;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Gaseous;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Liquid;
import com.hbm.port.machine.chemical.ChemicalPlantBlock;
import com.hbm.port.machine.chemical.ChemicalPlantEntity;
import com.hbm.port.machine.chemical.ChemicalPlantRecipe;
import com.hbm.port.machine.chemical.ChemicalPlantRecipes;
import com.hbm.port.machine.chemical.ChemicalPlantRegistration;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the yellowcake -> UF6/PUF6 slice: the plain {@code powder_yellowcake} item and
 * its original texture, the appended UF6/PUF6 fluid types with their exact colour, temperature and
 * traits, the three original chemical plant recipes with every input, output, count, duration and
 * power, one full uranium hexafluoride operation in a placed plant, and the skip-list probes that
 * must stay absent after the three names moved out of {@code SKIPPED_NAMES}.
 *
 * <p>All tests use the 3 x 3 x 3 all-air {@code empty} template; the core sits at relative
 * (1, 0, 1) so the original 3 x 3 x 3 footprint (core at the bottom centre, two blocks above) fits
 * the template exactly.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Uf6GameTests {
    private static final Direction FACING = Direction.NORTH;
    private static final BlockPos CORE = new BlockPos(1, 0, 1);
    private static final String YELLOWCAKE_RECIPE = "hbm:chemical_plant/chem_yellowcake";
    private static final String UF6_RECIPE = "hbm:chemical_plant/chem_uf6";
    private static final String PUF6_RECIPE = "hbm:chemical_plant/chem_puf6";

    @GameTest(template = "empty")
    public static void yellowcakeKeepsOriginalItemProperties(GameTestHelper helper) {
        Item item = item(Uf6Registration.POWDER_YELLOWCAKE_NAME);
        if (item == Items.AIR) { helper.fail("Missing item hbm:powder_yellowcake"); return; }
        if (!Uf6Registration.POWDER_YELLOWCAKE.isPresent() || Uf6Registration.POWDER_YELLOWCAKE.get() != item) {
            helper.fail("powder_yellowcake is not the registered Uf6Registration item"); return;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if (!id.equals(new ResourceLocation(HbmPort.MOD_ID, "powder_yellowcake"))) {
            helper.fail("powder_yellowcake is registered as " + id); return;
        }
        if (!item.getDescriptionId().equals("item.hbm.powder_yellowcake")) {
            helper.fail("powder_yellowcake does not use item.hbm.powder_yellowcake: " + item.getDescriptionId()); return;
        }
        if (new ItemStack(item).getMaxStackSize() != 64) {
            helper.fail("powder_yellowcake does not keep the original stack size 64"); return;
        }
        if (!hasResource("/assets/hbm/textures/item/powder_yellowcake.png")) {
            helper.fail("The original powder_yellowcake texture is missing"); return;
        }
        if (!hasResource("/assets/hbm/models/item/powder_yellowcake.json")) {
            helper.fail("powder_yellowcake has no item model"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void uf6AndPuf6KeepOriginalTraits(GameTestHelper helper) {
        HbmFluid uf6 = HbmFluids.UF6;
        HbmFluid puf6 = HbmFluids.PUF6;
        if (uf6.getId() != 30 || !uf6.getName().equals("UF6") || uf6.getColor() != 0xD1CEBE
                || uf6.getTemperature() != HbmFluid.ROOM_TEMPERATURE || uf6.isAcid()
                || !uf6.hasTrait(FT_Gaseous.class) || uf6.hasTrait(FT_Liquid.class)) {
            helper.fail("UF6 does not keep the original colour/temperature/gaseous state"); return;
        }
        FT_VentRadiation uf6Radiation = uf6.getTrait(FT_VentRadiation.class);
        FT_Corrosive uf6Corrosive = uf6.getTrait(FT_Corrosive.class);
        if (uf6Radiation == null || Float.compare(uf6Radiation.getRadPerMB(), 0.2F) != 0
                || uf6Corrosive == null || uf6Corrosive.getRating() != 15) {
            helper.fail("UF6 does not keep FT_VentRadiation(0.2) and FT_Corrosive(15)"); return;
        }
        if (puf6.getId() != 31 || !puf6.getName().equals("PUF6") || puf6.getColor() != 0x4C4C4C
                || puf6.getTemperature() != HbmFluid.ROOM_TEMPERATURE || puf6.isAcid()
                || !puf6.hasTrait(FT_Gaseous.class) || puf6.hasTrait(FT_Liquid.class)) {
            helper.fail("PUF6 does not keep the original colour/temperature/gaseous state"); return;
        }
        FT_VentRadiation puf6Radiation = puf6.getTrait(FT_VentRadiation.class);
        FT_Corrosive puf6Corrosive = puf6.getTrait(FT_Corrosive.class);
        if (puf6Radiation == null || Float.compare(puf6Radiation.getRadPerMB(), 0.1F) != 0
                || puf6Corrosive == null || puf6Corrosive.getRating() != 15) {
            helper.fail("PUF6 does not keep FT_VentRadiation(0.1) and FT_Corrosive(15)"); return;
        }
        if (!uf6.getUnlocalizedName().equals("hbmfluid.uf6") || !puf6.getUnlocalizedName().equals("hbmfluid.puf6")) {
            helper.fail("UF6/PUF6 do not use the original lang keys"); return;
        }
        if (HbmFluids.fromName("UF6") != uf6 || HbmFluids.fromId(30) != uf6
                || HbmFluids.fromName("PUF6") != puf6 || HbmFluids.fromId(31) != puf6) {
            helper.fail("UF6/PUF6 cannot be resolved by name or id"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void uf6RecipesKeepOriginalValues(GameTestHelper helper) {
        List<ChemicalPlantRecipe> loaded = ChemicalPlantRecipes.all(helper.getLevel());
        if (loaded.size() != 81) { helper.fail("The port loaded " + loaded.size() + " chemical plant recipes instead of 81"); return; }
        for (String skipped : new String[]{"chem.yellowcake", "chem.uf6", "chem.puf6"}) {
            if (ChemicalPlantRecipes.SKIPPED_NAMES.contains(skipped)) {
                helper.fail("Ported recipe " + skipped + " is still on the skip list"); return;
            }
        }
        if (stack("sulfur").isEmpty() || !stack("sulfur").is(tag("dusts/sulfur"))) {
            helper.fail("forge:dusts/sulfur does not resolve to hbm:sulfur"); return;
        }
        if (stack("fluorite").isEmpty() || !stack("fluorite").is(tag("dusts/fluorite"))) {
            helper.fail("forge:dusts/fluorite does not resolve to hbm:fluorite"); return;
        }
        if (stack("powder_plutonium").isEmpty() || !stack("powder_plutonium").is(tag("dusts/plutonium"))) {
            helper.fail("forge:dusts/plutonium does not resolve to hbm:powder_plutonium"); return;
        }

        ChemicalPlantRecipe yellowcake = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.yellowcake");
        if (yellowcake == null) { helper.fail("chem.yellowcake is not loaded"); return; }
        if (!yellowcake.getId().toString().equals(YELLOWCAKE_RECIPE)) {
            helper.fail("chem.yellowcake has id " + yellowcake.getId()); return;
        }
        if (yellowcake.itemInputCount() != 2 || yellowcake.itemInput(0).count() != 2
                || !yellowcake.itemInput(0).ingredient().test(stack("billet_uranium"))
                || yellowcake.itemInput(1).count() != 2
                || !yellowcake.itemInput(1).ingredient().test(stack("sulfur"))
                || yellowcake.itemInput(1).ingredient().test(stack("powder_uranium"))) {
            helper.fail("chem.yellowcake is not 2 uranium billets + 2 sulfur dust"); return;
        }
        if (yellowcake.fluidInputCount() != 1 || yellowcake.fluidInput(0).fluid() != HbmFluids.PEROXIDE
                || yellowcake.fluidInput(0).amount() != 500 || yellowcake.fluidInput(0).pressure() != 0) {
            helper.fail("chem.yellowcake is not 500 mB PEROXIDE at pressure 0"); return;
        }
        if (yellowcake.itemOutputCount() != 1 || !yellowcake.itemOutput(0).stack().is(item("powder_yellowcake"))
                || yellowcake.itemOutput(0).stack().getCount() != 1 || yellowcake.fluidOutputCount() != 0) {
            helper.fail("chem.yellowcake is not one powder_yellowcake"); return;
        }
        if (yellowcake.duration() != 250 || yellowcake.power() != 500L || yellowcake.pool() != null) {
            helper.fail("chem.yellowcake does not keep 250 ticks / 500 HE/t"); return;
        }

        ChemicalPlantRecipe uf6 = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.uf6");
        if (uf6 == null) { helper.fail("chem.uf6 is not loaded"); return; }
        if (!uf6.getId().toString().equals(UF6_RECIPE)) { helper.fail("chem.uf6 has id " + uf6.getId()); return; }
        if (uf6.itemInputCount() != 2 || uf6.itemInput(0).count() != 1
                || !uf6.itemInput(0).ingredient().test(stack("powder_yellowcake"))
                || uf6.itemInput(1).count() != 4
                || !uf6.itemInput(1).ingredient().test(stack("fluorite"))) {
            helper.fail("chem.uf6 is not 1 yellowcake + 4 fluorite"); return;
        }
        if (uf6.fluidInputCount() != 1 || uf6.fluidInput(0).fluid() != HbmFluids.WATER
                || uf6.fluidInput(0).amount() != 1_000 || uf6.fluidInput(0).pressure() != 0) {
            helper.fail("chem.uf6 is not 1000 mB WATER at pressure 0"); return;
        }
        if (uf6.itemOutputCount() != 1 || !uf6.itemOutput(0).stack().is(item("sulfur"))
                || uf6.itemOutput(0).stack().getCount() != 2 || uf6.fluidOutputCount() != 1
                || uf6.fluidOutput(0).fluid() != HbmFluids.UF6 || uf6.fluidOutput(0).amount() != 1_200) {
            helper.fail("chem.uf6 is not 2 sulfur + 1200 mB UF6"); return;
        }
        if (uf6.duration() != 100 || uf6.power() != 500L || uf6.pool() != null) {
            helper.fail("chem.uf6 does not keep 100 ticks / 500 HE/t"); return;
        }

        ChemicalPlantRecipe puf6 = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.puf6");
        if (puf6 == null) { helper.fail("chem.puf6 is not loaded"); return; }
        if (!puf6.getId().toString().equals(PUF6_RECIPE)) { helper.fail("chem.puf6 has id " + puf6.getId()); return; }
        if (puf6.itemInputCount() != 2 || puf6.itemInput(0).count() != 1
                || !puf6.itemInput(0).ingredient().test(stack("powder_plutonium"))
                || puf6.itemInput(1).count() != 3
                || !puf6.itemInput(1).ingredient().test(stack("fluorite"))) {
            helper.fail("chem.puf6 is not 1 plutonium dust + 3 fluorite"); return;
        }
        if (puf6.fluidInputCount() != 1 || puf6.fluidInput(0).fluid() != HbmFluids.WATER
                || puf6.fluidInput(0).amount() != 1_000 || puf6.fluidInput(0).pressure() != 0) {
            helper.fail("chem.puf6 is not 1000 mB WATER at pressure 0"); return;
        }
        if (puf6.itemOutputCount() != 0 || puf6.fluidOutputCount() != 1
                || puf6.fluidOutput(0).fluid() != HbmFluids.PUF6 || puf6.fluidOutput(0).amount() != 900) {
            helper.fail("chem.puf6 is not 900 mB PUF6"); return;
        }
        if (puf6.duration() != 200 || puf6.power() != 500L || puf6.pool() != null) {
            helper.fail("chem.puf6 does not keep 200 ticks / 500 HE/t"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void uf6RecipeCompletesWithOriginalEnergy(GameTestHelper helper) {
        ChemicalPlantEntity plant = build(helper);
        if (plant == null) { helper.fail("Chemical plant core was not created"); return; }
        plant.setRecipe(UF6_RECIPE, false);
        plant.setItem(ChemicalPlantEntity.SLOT_ITEM_INPUT, new ItemStack(item("powder_yellowcake")));
        plant.setItem(ChemicalPlantEntity.SLOT_ITEM_INPUT + 1, new ItemStack(item("fluorite"), 4));
        plant.inputTanks[0].setTankType(HbmFluids.WATER);
        plant.inputTanks[0].setFill(1_000);
        plant.power = ChemicalPlantEntity.BASE_MAX_POWER;

        for (int tick = 0; tick < 99; tick++) plant.tick();
        if (plant.progress < 0.989D || plant.progress > 0.991D) {
            helper.fail("99 ticks of the 100-tick UF6 recipe reached progress " + plant.progress); return;
        }
        plant.tick();
        if (!plant.getItem(ChemicalPlantEntity.SLOT_ITEM_INPUT).isEmpty()
                || !plant.getItem(ChemicalPlantEntity.SLOT_ITEM_INPUT + 1).isEmpty()) {
            helper.fail("The yellowcake or fluorite was not consumed"); return;
        }
        if (plant.inputTanks[0].getFill() != 0) {
            helper.fail("The water was not consumed: " + plant.inputTanks[0].getFill()); return;
        }
        if (!plant.getItem(ChemicalPlantEntity.SLOT_ITEM_OUTPUT).is(item("sulfur"))
                || plant.getItem(ChemicalPlantEntity.SLOT_ITEM_OUTPUT).getCount() != 2) {
            helper.fail("chem.uf6 did not produce 2 sulfur: " + plant.getItem(ChemicalPlantEntity.SLOT_ITEM_OUTPUT)); return;
        }
        if (plant.outputTanks[0].getTankType() != HbmFluids.UF6 || plant.outputTanks[0].getFill() != 1_200) {
            helper.fail("chem.uf6 did not produce 1200 mB UF6: " + plant.outputTanks[0].getTankType()
                    + "/" + plant.outputTanks[0].getFill()); return;
        }
        if (plant.outputTanks[1].getTankType() != HbmFluids.NONE || plant.outputTanks[2].getTankType() != HbmFluids.NONE) {
            helper.fail("chem.uf6 retyped an unused output tank"); return;
        }
        if (plant.power != ChemicalPlantEntity.BASE_MAX_POWER - 100L * 500L) {
            helper.fail("chem.uf6 cost " + (ChemicalPlantEntity.BASE_MAX_POWER - plant.power) + " HE"); return;
        }
        if (plant.progress != 0D || !plant.didProcess) {
            helper.fail("The UF6 operation did not end in the processed state"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void portedAndSkippedProbesStayCorrect(GameTestHelper helper) {
        if (ChemicalPlantRecipes.SKIPPED_NAMES.size() != 1) {
            helper.fail("The skip list has " + ChemicalPlantRecipes.SKIPPED_NAMES.size() + " entries instead of 1"); return;
        }
        for (String name : new String[]{"chem.yellowcake", "chem.uf6", "chem.puf6"}) {
            if (ChemicalPlantRecipes.SKIPPED_NAMES.contains(name)) {
                helper.fail(name + " is still on the skip list"); return;
            }
        }
        if (ChemicalPlantRecipes.byId(helper.getLevel(), YELLOWCAKE_RECIPE) == null
                || ChemicalPlantRecipes.byId(helper.getLevel(), UF6_RECIPE) == null
                || ChemicalPlantRecipes.byId(helper.getLevel(), PUF6_RECIPE) == null) {
            helper.fail("One of the three uranium fuel chain recipes is not in the recipe manager"); return;
        }
        for (String name : new String[]{"chem.mutateanthrax"}) {
            if (ChemicalPlantRecipes.byName(helper.getLevel(), name) != null) {
                helper.fail("Skipped recipe " + name + " was loaded anyway"); return;
            }
        }
        if (ChemicalPlantRecipes.byId(helper.getLevel(), "hbm:chemical_plant/chem_mutateanthrax") != null) {
            helper.fail("A skipped recipe id exists in the recipe manager"); return;
        }
        // chem.mutateanthrax stays skipped because its weighted ChanceOutputMulti pick cannot be
        // expressed exactly; chem.c4/tarsand/concrete and the other former probes are loaded now,
        // which the recipe count above covers.
        helper.succeed();
    }

    private static ChemicalPlantEntity build(GameTestHelper helper) {
        BlockPos anchor = CORE.relative(FACING);
        BlockState state = ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT.get().defaultBlockState()
                .setValue(ChemicalPlantBlock.FACING, FACING);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((ChemicalPlantBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(CORE)) instanceof ChemicalPlantEntity plant ? plant : null;
    }

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, name));
    }

    private static ItemStack stack(String name) {
        Item item = item(name);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, new ResourceLocation("forge", path));
    }

    private static boolean hasResource(String path) {
        try (InputStream stream = Uf6GameTests.class.getResourceAsStream(path)) {
            return stream != null;
        } catch (IOException exception) {
            return false;
        }
    }
}

