package com.hbm.port.machine.assembly;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.shredder.ShredderRegistration;
import com.hbm.port.material.Components;
import com.hbm.port.material.circuit.CircuitRegistration;
import com.hbm.port.material.circuit.CircuitType;
import com.hbm.port.material.parts.PartsRegistration;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Data-side checks for the assembly recipes ported from {@code AssemblyMachineRecipes}: the material
 * plates (including the gold and bismuth additions) and the shredder/assembler machine recipes. The
 * six plate recipes that predate this slice are checked here as well, together with the documented
 * skipped recipes that must stay absent.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class AssemblyDataGameTests {
    private static final String[] PLATES = {"aluminium", "copper", "iron", "lead", "steel", "titanium"};

    @GameTest(template = "empty")
    public static void portedRecipesLoadAndCarryOriginalValues(GameTestHelper helper) {
        // Sixteen recipes predate the excavator slice (machine + ten drill bits -> 558); fxentities1
        // restores ass_stealthmissile and ass_shuttlemissile -> 560, plate pool 557.
        if (AssemblyRecipes.all(helper.getLevel()).size() != 560) {
            helper.fail("Expected 560 assembly recipes, got " + AssemblyRecipes.all(helper.getLevel()).size());
            return;
        }
        if (AssemblyRecipes.available(helper.getLevel(), AssemblyRecipes.POOL_PLATES).size() != 557) {
            helper.fail("The plate blueprint pool does not expose all 557 available recipes");
            return;
        }

        AssemblyRecipe shredder = recipe(helper, "machine_shredder");
        if (shredder.duration() != 100 || shredder.power() != 100L || shredder.pool() != null || shredder.group() != null) {
            helper.fail("machine_shredder does not carry the original duration/power/pool/group values");
            return;
        }
        if (shredder.inputCount() != 3 || shredder.count(0) != 8 || shredder.count(1) != 4 || shredder.count(2) != 2) {
            helper.fail("machine_shredder does not carry the original input counts");
            return;
        }
        if (!shredder.output().is(ShredderRegistration.SHREDDER_ITEM.get()) || shredder.output().getCount() != 1) {
            helper.fail("machine_shredder does not output one shredder");
            return;
        }

        AssemblyRecipe assembler = recipe(helper, "machine_assembly_machine");
        if (assembler.duration() != 200 || assembler.power() != 100L || assembler.pool() != null || assembler.group() != null) {
            helper.fail("machine_assembly_machine does not carry the original duration/power/pool/group values");
            return;
        }
        if (assembler.inputCount() != 4 || assembler.count(0) != 4 || assembler.count(1) != 4
                || assembler.count(2) != 2 || assembler.count(3) != 1) {
            helper.fail("machine_assembly_machine does not carry the original input counts");
            return;
        }
        if (!assembler.output().is(AssemblyRegistration.ASSEMBLY_MACHINE_ITEM.get()) || assembler.output().getCount() != 1) {
            helper.fail("machine_assembly_machine does not output one assembly machine");
            return;
        }

        AssemblyRecipe iron = recipe(helper, "plate_iron");
        if (iron.duration() != 60 || iron.power() != 100L || !AssemblyRecipes.POOL_PLATES.equals(iron.pool())
                || !AssemblyRecipes.GROUP_PLATES.equals(iron.group()) || iron.inputCount() != 1 || iron.count(0) != 1) {
            helper.fail("plate_iron does not carry the original duration/power/pool/group values");
            return;
        }
        if (!iron.output().is(Components.PLATE_IRON.get()) || iron.output().getCount() != 1) {
            helper.fail("plate_iron does not output one iron plate");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void portedRecipesMatchTheExactInputGrid(GameTestHelper helper) {
        AssemblyRecipe shredder = recipe(helper, "machine_shredder");
        if (!shredder.input(0).test(new ItemStack(HbmPort.PLATE_STEEL.get()))
                || !shredder.input(1).test(new ItemStack(HbmPort.PLATE_COPPER.get()))
                || !shredder.input(2).test(new ItemStack(PartsRegistration.item("motor")))) {
            helper.fail("machine_shredder inputs do not resolve to the original stacks");
            return;
        }
        if (!matches(shredder, helper, stack(HbmPort.PLATE_STEEL.get(), 8), stack(HbmPort.PLATE_COPPER.get(), 4),
                stack(PartsRegistration.item("motor"), 2))) {
            helper.fail("machine_shredder did not match its exact input grid");
            return;
        }
        if (matches(shredder, helper, stack(HbmPort.PLATE_STEEL.get(), 7), stack(HbmPort.PLATE_COPPER.get(), 4),
                stack(PartsRegistration.item("motor"), 2))) {
            helper.fail("machine_shredder matched with one steel plate short");
            return;
        }
        if (matches(shredder, helper, stack(Items.DIRT, 1), stack(HbmPort.PLATE_COPPER.get(), 4),
                stack(PartsRegistration.item("motor"), 2))) {
            helper.fail("machine_shredder matched with dirt in the first slot");
            return;
        }

        AssemblyRecipe assembler = recipe(helper, "machine_assembly_machine");
        if (!assembler.input(0).test(new ItemStack(HbmPort.INGOT_STEEL.get()))
                || !assembler.input(1).test(new ItemStack(HbmPort.PLATE_COPPER.get()))
                || !assembler.input(2).test(new ItemStack(PartsRegistration.item("motor")))
                || !assembler.input(3).test(new ItemStack(CircuitRegistration.item(CircuitType.BASIC)))) {
            helper.fail("machine_assembly_machine inputs do not resolve to the original stacks");
            return;
        }
        if (!matches(assembler, helper, stack(HbmPort.INGOT_STEEL.get(), 4), stack(HbmPort.PLATE_COPPER.get(), 4),
                stack(PartsRegistration.item("motor"), 2), stack(CircuitRegistration.item(CircuitType.BASIC), 1))) {
            helper.fail("machine_assembly_machine did not match its exact input grid");
            return;
        }
        if (matches(assembler, helper, stack(HbmPort.INGOT_STEEL.get(), 4), stack(HbmPort.PLATE_COPPER.get(), 3),
                stack(PartsRegistration.item("motor"), 2), stack(CircuitRegistration.item(CircuitType.BASIC), 1))) {
            helper.fail("machine_assembly_machine matched with one copper plate short");
            return;
        }

        AssemblyRecipe iron = recipe(helper, "plate_iron");
        if (!iron.input(0).test(new ItemStack(Items.IRON_INGOT))) {
            helper.fail("plate_iron does not accept the forge:ingots/iron tag");
            return;
        }
        if (!matches(iron, helper, stack(Items.IRON_INGOT, 1))) {
            helper.fail("plate_iron did not match an iron ingot");
            return;
        }
        if (matches(iron, helper, stack(HbmPort.INGOT_STEEL.get(), 1))) {
            helper.fail("plate_iron matched a steel ingot");
            return;
        }

        SimpleContainer spare = grid(stack(HbmPort.INGOT_STEEL.get(), 4), stack(HbmPort.PLATE_COPPER.get(), 4),
                stack(PartsRegistration.item("motor"), 2), stack(CircuitRegistration.item(CircuitType.BASIC), 1));
        spare.setItem(8, new ItemStack(Items.DIRT));
        if (!assembler.matches(spare, helper.getLevel())) {
            helper.fail("Items outside the recipe input range must not block a match");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void preExistingPlateRecipesStillWork(GameTestHelper helper) {
        for (int i = 0; i < PLATES.length; i++) {
            String material = PLATES[i];
            AssemblyRecipe plate = recipe(helper, "plate_" + material);
            Item ingot = material.equals("iron") ? Items.IRON_INGOT
                    : BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "ingot_" + material));
            Item output = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "plate_" + material));
            if (ingot == Items.AIR || output == Items.AIR) {
                helper.fail("Missing registered ingot or plate item for " + material);
                return;
            }
            if (plate.duration() != 60 || plate.power() != 100L || !AssemblyRecipes.POOL_PLATES.equals(plate.pool())
                    || !AssemblyRecipes.GROUP_PLATES.equals(plate.group()) || plate.inputCount() != 1 || plate.count(0) != 1) {
                helper.fail("plate_" + material + " does not carry the original duration/power/pool/group values");
                return;
            }
            if (!plate.output().is(output) || plate.output().getCount() != 1) {
                helper.fail("plate_" + material + " does not output one plate");
                return;
            }
            if (!plate.input(0).test(new ItemStack(ingot)) || !matches(plate, helper, stack(ingot, 1))) {
                helper.fail("plate_" + material + " no longer matches its ingot");
                return;
            }
            if (matches(plate, helper, stack(Items.DIRT, 1))) {
                helper.fail("plate_" + material + " matched dirt");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void machineRtgRecipeIsPortedWithOriginalValues(GameTestHelper helper) {
        // ass.rtg was the last documented assembly skip: its output block and every input
        // (rtg units, steel plates, mingrade fine wire, any-plastic ingots) now exist.
        AssemblyRecipe rtg = recipe(helper, "machine_rtg");
        java.util.function.Function<String, ItemStack> byName = name -> new ItemStack(
                BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, name)));
        if (rtg.duration() != 200 || rtg.power() != 100L || rtg.pool() != null || rtg.group() != null
                || rtg.inputCount() != 4 || rtg.count(0) != 3 || rtg.count(1) != 4 || rtg.count(2) != 16
                || rtg.count(3) != 4 || !rtg.input(0).test(byName.apply("rtg_unit"))
                || !rtg.input(3).test(byName.apply("ingot_polymer")) || !rtg.input(3).test(byName.apply("ingot_bakelite"))
                || !rtg.output().is(byName.apply("machine_rtg").getItem())) {
            helper.fail("machine_rtg does not carry the ass.rtg values");
            return;
        }
        if (AssemblyRecipes.all(helper.getLevel()).size() != 560) {
            helper.fail("Unexpected assembly recipe count: " + AssemblyRecipes.all(helper.getLevel()).size());
            return;
        }
        helper.succeed();
    }

    private static AssemblyRecipe recipe(GameTestHelper helper, String name) {
        return (AssemblyRecipe) helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("hbm", "assembly/" + name))
                .filter(candidate -> candidate instanceof AssemblyRecipe)
                .orElseThrow(() -> new IllegalStateException("Missing assembly recipe " + name));
    }

    private static boolean matches(AssemblyRecipe recipe, GameTestHelper helper, ItemStack... inputs) {
        SimpleContainer container = grid(inputs);
        return recipe.matches(container, helper.getLevel()) && recipe.matchesInputs(container);
    }

    private static SimpleContainer grid(ItemStack... inputs) {
        SimpleContainer container = new SimpleContainer(AssemblyEntity.INPUT_COUNT);
        for (int i = 0; i < inputs.length; i++) container.setItem(i, inputs[i]);
        return container;
    }

    private static ItemStack stack(Item item, int count) {
        return new ItemStack(item, count);
    }
}

