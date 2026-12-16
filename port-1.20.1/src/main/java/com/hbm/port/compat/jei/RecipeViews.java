package com.hbm.port.compat.jei;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.machines3.RockRecipes;
import com.hbm.port.item.ItemStamp;
import com.hbm.port.machine.ammopress.AmmoPressRecipes;
import com.hbm.port.machine.anvil.AnvilIngredient;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import com.hbm.port.machine.assembly.AssemblyRecipes;
import com.hbm.port.machine.assemblyfactory.AssemblyFactoryRegistration;
import com.hbm.port.machine.centrifuge.CentrifugeRegistration;
import com.hbm.port.machine.chemical.ChemicalPlantRegistration;
import com.hbm.port.machine.cyclotron.CyclotronRecipes;
import com.hbm.port.machine.cyclotron.CyclotronRegistration;
import com.hbm.port.machine.electrolyser.ElectrolyserMetalRecipe;
import com.hbm.port.machine.electrolyser.ElectrolyserRegistration;
import com.hbm.port.machine.epresschamber.ExposureChamberRecipes;
import com.hbm.port.machine.fluidutil.CompressorRecipes;
import com.hbm.port.machine.foundry.CrucibleRecipes;
import com.hbm.port.machine.foundry.ItemScraps;
import com.hbm.port.machine.foundry.MoltenMaterials;
import com.hbm.port.machine.foundry.MoltenStack;
import com.hbm.port.machine.fusion.FusionBreederRecipes;
import com.hbm.port.machine.fusion.FusionForgeRecipes;
import com.hbm.port.machine.fusion.FusionRecipes;
import com.hbm.port.machine.gascent.GasCentrifugeRecipes;
import com.hbm.port.machine.industrial.HydrotreatingRecipes;
import com.hbm.port.machine.mixer.MixerRegistration;
import com.hbm.port.machine.oil.CrackerRegistration;
import com.hbm.port.machine.oil.FractionRegistration;
import com.hbm.port.machine.oil.LiquefactorRegistration;
import com.hbm.port.machine.oil.RefineryRegistration;
import com.hbm.port.machine.orbusprecass.PrecAssRecipes;
import com.hbm.port.machine.oreproc.OreProcRegistration;
import com.hbm.port.machine.press.PressRecipes;
import com.hbm.port.machine.pyrocoker.PyroCokerRegistration;
import com.hbm.port.machine.rbmk.RbmkOutgasserRecipes;
import com.hbm.port.machine.reactorlegacy.BreederRecipes;
import com.hbm.port.machine.shredder.ShredderRegistration;
import com.hbm.port.machine.silex.SilexRecipes;
import com.hbm.port.machine.slopperradiolysis.RadiolysisRecipes;
import com.hbm.port.machine.turbinereformer.TurbineReformerRegistration;
import com.hbm.port.machine.utilmachines.CombinationRecipes;
import com.hbm.port.machine.welder.WelderRegistration;
import com.hbm.port.machine.workshop.RotaryMaterial;
import com.hbm.port.machine.workshop.WorkshopIngredient;
import com.hbm.port.machine.workshop.WorkshopRegistration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.Tags;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Turns every machine recipe source of the port (datapack recipe types and the tables hardcoded in
 * Java) into one display model. No recipe viewer imports here: the JEI plugin lives in
 * {@code compat.jei.plugin}, and this class also runs in game tests on the server.
 */
public final class RecipeViews {
    public record FluidAmount(HbmFluid fluid, int amount, int pressure) { }

    /** One slot: either a set of alternative stacks or a fluid. */
    public record Part(List<ItemStack> items, @Nullable FluidAmount fluid, List<Component> notes) { }

    public record View(List<Part> inputs, List<Part> outputs, List<Component> info) { }

    /** @param machines hbm block ids; the first one provides the category title and icon */
    public record Category(String id, List<String> machines, @Nullable String titleKey, List<View> views) { }

    public record Result(List<Category> categories, List<String> failures) { }

    private final Level level;
    private final List<Category> categories = new ArrayList<>();
    private final List<String> failures = new ArrayList<>();

    private RecipeViews(Level level) {
        this.level = level;
    }

    public static Result build(Level level) {
        RecipeViews views = new RecipeViews(level);
        views.addAll();
        return new Result(List.copyOf(views.categories), List.copyOf(views.failures));
    }

    private void category(String id, @Nullable String titleKey, List<String> machines, Consumer<List<View>> fill) {
        List<View> views = new ArrayList<>();
        try {
            fill.accept(views);
        } catch (Throwable t) {
            HbmPort_log(id, t);
            failures.add(id + ": " + t);
            return;
        }
        if (!views.isEmpty()) categories.add(new Category(id, machines, titleKey, List.copyOf(views)));
    }

    private static void HbmPort_log(String id, Throwable t) {
        com.mojang.logging.LogUtils.getLogger().error("Could not build JEI recipes for {}", id, t);
    }

    private <C extends Container, T extends Recipe<C>> List<T> datapack(RecipeType<T> type) {
        return level.getRecipeManager().getAllRecipesFor(type);
    }

    private void addAll() {
        List<String> anvils = ForgeRegistries.BLOCKS.getKeys().stream()
                .filter(id -> id.getNamespace().equals(HbmPort.MOD_ID) && id.getPath().startsWith("anvil_"))
                .map(ResourceLocation::getPath).sorted().toList();
        List<String> anvilsIronFirst = new ArrayList<>(anvils);
        if (anvilsIronFirst.remove("anvil_iron")) anvilsIronFirst.add(0, "anvil_iron");

        category("anvil_construction", "hbm_jei.anvil.construction", anvilsIronFirst, out -> {
            for (var r : AnvilRecipes.construction()) {
                Builder b = new Builder();
                for (AnvilIngredient in : r.input) b.in(in.displayStacks());
                for (AnvilRecipes.AnvilOutput o : r.output) b.out(o.stack, o.chance);
                b.info(r.tierUpper == -1 ? text("tier", r.tierLower) : text("tier_range", r.tierLower, r.tierUpper));
                out.add(b.build());
            }
        });
        category("anvil_smithing", "hbm_jei.anvil.smithing", anvilsIronFirst, out -> {
            for (var r : AnvilRecipes.smithing()) {
                out.add(new Builder().in(r.left().displayStacks()).in(r.right().displayStacks())
                        .out(r.getSimpleOutput()).info(text("tier", r.tier)).build());
            }
        });
        category("press", null, List.of("machine_press", "machine_epress", "machine_conveyor_press"), out -> {
            for (var r : PressRecipes.displayRecipes()) {
                List<ItemStack> stamps = ForgeRegistries.ITEMS.getValues().stream()
                        .filter(i -> i instanceof ItemStamp stamp && stamp.stampType() == r.type())
                        .map(ItemStack::new).toList();
                out.add(new Builder().in(r.input(), 1).in(stamps).out(r.output()).build());
            }
        });
        category("blast_furnace", null, List.of("machine_blast_furnace"), out -> {
            for (var r : datapack(HbmPort.BLAST_RECIPE_TYPE.get())) {
                out.add(new Builder().in(r.getIngredients().get(0), r.firstInputCount())
                        .in(r.getIngredients().get(1), r.secondInputCount())
                        .out(r.getResultItem(level.registryAccess())).out(r.byproduct())
                        .time(r.duration()).build());
            }
        });
        category("assembly", null, List.of("machine_assembly_machine"), out -> {
            List<AssemblyRecipe> all = new ArrayList<>(AssemblyRecipes.all(level));
            all.addAll(level.getRecipeManager().getAllRecipesFor(
                    com.hbm.port.block.pile.PileRegistration.ASSEMBLY.get()));
            for (AssemblyRecipe r : all) {
                Builder b = new Builder();
                for (int i = 0; i < r.inputCount(); i++) b.in(r.input(i), r.count(i));
                b.in(r.inputFluid(), r.inputFluidAmount());
                b.out(r.output()).out(r.outputFluid(), r.outputFluidAmount());
                b.time(r.duration()).power(r.power()).blueprint(r.pool());
                out.add(b.build());
            }
        });
        category("assembly_factory", null, List.of("machine_assembly_factory"), out -> {
            for (var r : datapack(AssemblyFactoryRegistration.FACTORY_TYPE.get())) {
                Builder b = new Builder();
                for (int i = 0; i < r.inputCount(); i++) b.in(r.input(i), r.count(i));
                b.in(r.inputFluid(), r.inputFluidAmount());
                b.out(r.output()).out(r.outputFluid(), r.outputFluidAmount());
                b.time(r.duration()).power(r.power()).blueprint(r.pool());
                out.add(b.build());
            }
        });
        category("shredder", null, List.of("machine_shredder"), out -> {
            for (var r : datapack(ShredderRegistration.SHREDDER_TYPE.get())) {
                Builder b = new Builder().in(r.input(), 1);
                for (ItemStack stack : r.copyOutputs()) b.out(stack);
                out.add(b.build());
            }
        });
        category("centrifuge", null, List.of("machine_centrifuge"), out -> {
            for (var r : datapack(CentrifugeRegistration.CENTRIFUGE_TYPE.get())) {
                Builder b = new Builder().in(r.input(), 1);
                for (ItemStack stack : r.copyOutputs()) b.out(stack);
                out.add(b.build());
            }
        });
        category("crystallizer", null, List.of("machine_crystallizer"), out -> {
            for (var r : datapack(OreProcRegistration.CRYSTALLIZER_TYPE.get())) {
                Builder b = new Builder().in(r.input(), r.itemAmount()).in(r.acid(), r.acidAmount())
                        .out(r.output()).time(r.duration());
                if (r.productivity() > 0) b.info(text("productivity", percent(r.productivity())));
                out.add(b.build());
            }
        });
        category("chemical_plant", null, List.of("machine_chemical_plant", "machine_chemical_factory"), out -> {
            for (var r : datapack(ChemicalPlantRegistration.CHEMICAL_PLANT_TYPE.get())) {
                Builder b = new Builder();
                for (int i = 0; i < r.itemInputCount(); i++) b.in(r.itemInput(i).ingredient(), r.itemInput(i).count());
                for (int i = 0; i < r.fluidInputCount(); i++) {
                    var f = r.fluidInput(i);
                    b.in(f.fluid(), f.amount(), f.pressure());
                }
                for (int i = 0; i < r.itemOutputCount(); i++) b.out(r.itemOutput(i).stack(), r.itemOutput(i).chance());
                for (int i = 0; i < r.weightedOutputCount(); i++) {
                    b.weighted(r.weightedOutput(i).stack(), r.weightedOutput(i).weight(), r.weightedTotal());
                }
                for (int i = 0; i < r.fluidOutputCount(); i++) {
                    var f = r.fluidOutput(i);
                    b.out(f.fluid(), f.amount(), f.pressure());
                }
                out.add(b.time(r.duration()).power(r.power()).build());
            }
        });
        category("mixer", null, List.of("machine_mixer"), out -> {
            for (var r : datapack(MixerRegistration.MIXER_TYPE.get())) {
                Builder b = new Builder();
                if (r.solidInput() != null) b.in(r.solidInput(), r.solidCount());
                if (r.input1() != null) b.in(r.input1().fluid(), r.input1().amount());
                if (r.input2() != null) b.in(r.input2().fluid(), r.input2().amount());
                out.add(b.out(r.outputFluid(), r.outputAmount()).time(r.duration()).build());
            }
        });
        category("refinery", null, List.of("machine_refinery"), out -> {
            for (var r : datapack(RefineryRegistration.REFINERY_TYPE.get())) {
                Builder b = new Builder().in(r.input(), r.inputAmount());
                for (var f : r.outputs()) b.out(f.fluid(), f.amount());
                out.add(b.out(r.solid()).build());
            }
        });
        category("fraction", null, List.of("machine_fraction_tower"), out -> {
            for (var r : datapack(FractionRegistration.FRACTION_TYPE.get())) {
                out.add(new Builder().in(r.input(), r.inputAmount())
                        .out(r.output1().fluid(), r.output1().amount())
                        .out(r.output2().fluid(), r.output2().amount()).build());
            }
        });
        category("cracking", null, List.of("machine_catalytic_cracker"), out -> {
            for (var r : datapack(CrackerRegistration.CRACKING_TYPE.get())) {
                out.add(new Builder().in(r.input(), 100).in(HbmFluids.STEAM, 200)
                        .out(r.output1().fluid(), r.output1().amount())
                        .out(r.output2().fluid(), r.output2().amount()).build());
            }
        });
        category("reforming", null, List.of("machine_catalytic_reformer"), out -> {
            for (var r : datapack(TurbineReformerRegistration.REFORMING_TYPE.get())) {
                out.add(new Builder().in(r.input(), 100)
                        .out(r.output1().fluid(), r.output1().amount())
                        .out(r.output2().fluid(), r.output2().amount())
                        .out(r.output3().fluid(), r.output3().amount()).build());
            }
        });
        category("hydrotreating", null, List.of("machine_hydrotreater"), out -> {
            for (HbmFluid input : HydrotreatingRecipes.inputs()) {
                var r = HydrotreatingRecipes.getOutput(input);
                out.add(new Builder().in(input, 100).in(r.hydrogen(), r.hydrogenAmount(), r.hydrogenPressure())
                        .out(r.output1(), r.output1Amount()).out(r.output2(), r.output2Amount()).build());
            }
        });
        category("coker", null, List.of("machine_coker"), out -> {
            for (var r : datapack(PyroCokerRegistration.COKER_TYPE.get())) {
                Builder b = new Builder().in(r.input(), r.inputAmount()).out(r.output());
                if (r.hasByproduct()) b.out(r.byproduct().fluid(), r.byproduct().amount());
                out.add(b.build());
            }
        });
        category("pyro_oven", null, List.of("machine_pyrooven"), out -> {
            for (var r : datapack(PyroCokerRegistration.PYRO_OVEN_TYPE.get())) {
                Builder b = new Builder();
                if (r.hasInputItem()) b.in(r.inputItem(), r.inputItemCount());
                if (r.hasInputFluid()) b.in(r.inputFluid().fluid(), r.inputFluid().amount());
                b.out(r.outputItem());
                if (r.hasOutputFluid()) b.out(r.outputFluid().fluid(), r.outputFluid().amount());
                out.add(b.time(r.duration()).build());
            }
        });
        category("liquefactor", null, List.of("machine_liquefactor"), out -> {
            for (var r : datapack(LiquefactorRegistration.LIQUEFACTOR_TYPE.get())) {
                out.add(new Builder().in(r.input(), 1).out(r.fluid(), r.amount()).build());
            }
        });
        category("solidifier", null, List.of("machine_solidifier"), out -> {
            for (var r : datapack(LiquefactorRegistration.SOLIDIFIER_TYPE.get())) {
                out.add(new Builder().in(r.input(), r.amount()).out(r.output()).build());
            }
        });
        category("arc_welder", null, List.of("machine_arc_welder"), out -> {
            for (var r : datapack(WelderRegistration.ARC_WELDER_TYPE.get())) {
                Builder b = new Builder();
                for (var in : r.ingredients()) b.in(in.ingredient(), in.count());
                b.in(r.fluid(), r.fluidAmount());
                out.add(b.out(r.output()).time(r.duration()).power(r.consumption()).build());
            }
        });
        category("soldering", null, List.of("machine_soldering_station"), out -> {
            for (var r : datapack(WorkshopRegistration.SOLDERING_TYPE.get())) {
                Builder b = new Builder();
                for (WorkshopIngredient in : r.toppings()) b.in(in.ingredient(), in.count());
                for (WorkshopIngredient in : r.pcb()) b.in(in.ingredient(), in.count());
                for (WorkshopIngredient in : r.solder()) b.in(in.ingredient(), in.count());
                b.in(r.fluid(), r.fluidAmount());
                out.add(b.out(r.output()).time(r.duration()).power(r.consumption()).build());
            }
        });
        category("rotary_furnace", null, List.of("machine_rotary_furnace"), out -> {
            for (var r : datapack(WorkshopRegistration.ROTARY_FURNACE_TYPE.get())) {
                Builder b = new Builder();
                for (WorkshopIngredient in : r.ingredients()) b.in(in.ingredient(), in.count());
                b.in(r.fluid(), r.fluidAmount());
                // several rotary alloys have no molten material, so the output is shown as the ingot it casts into
                int ingots = Math.max(1, Math.min(64, r.outputAmount() / RotaryMaterial.INGOT_UNITS));
                b.out(new ItemStack(item("ingot_" + r.output().name().toLowerCase(Locale.ROOT)), ingots));
                b.time(r.duration()).info(text("molten", RotaryMaterial.format(r.outputAmount())));
                out.add(b.build());
            }
        });
        category("arc_furnace", null, List.of("machine_arc_furnace"), out -> {
            for (var r : datapack(OreProcRegistration.ARC_FURNACE_TYPE.get())) {
                Builder b = new Builder().in(r.input(), 1).out(r.solidOutput());
                for (MoltenStack m : r.fluidOutput()) b.molten(m, false);
                out.add(b.build());
            }
        });
        category("crucible", null, List.of("machine_crucible"), out -> {
            for (var r : CrucibleRecipes.ALL) {
                Builder b = new Builder();
                for (MoltenStack m : r.input) b.molten(m, true);
                for (MoltenStack m : r.output) b.molten(m, false);
                out.add(b.build());
            }
        });
        category("electrolyser_fluid", "hbm_jei.electrolyser.fluid", List.of("machine_electrolyser"), out -> {
            for (var r : datapack(ElectrolyserRegistration.ELECTROLYSER_FLUID_TYPE.get())) {
                Builder b = new Builder().in(r.input(), r.inputAmount());
                if (r.output1() != null) b.out(r.output1().fluid(), r.output1().amount());
                if (r.output2() != null) b.out(r.output2().fluid(), r.output2().amount());
                for (ItemStack stack : r.byproducts()) b.out(stack);
                out.add(b.time(r.duration()).build());
            }
        });
        category("electrolyser_metal", "hbm_jei.electrolyser.metal", List.of("machine_electrolyser"), out -> {
            for (var r : datapack(ElectrolyserRegistration.ELECTROLYSER_METAL_TYPE.get())) {
                Builder b = new Builder().in(r.input(), 1);
                for (ElectrolyserMetalRecipe.MaterialOutput o : new ElectrolyserMetalRecipe.MaterialOutput[] {r.output1(), r.output2()}) {
                    if (o == null) continue;
                    var material = MoltenMaterials.byName(o.material());
                    if (material == null) throw new IllegalStateException("no molten material " + o.material());
                    b.molten(new MoltenStack(material, o.amount()), false);
                }
                for (ItemStack stack : r.byproducts()) b.out(stack);
                out.add(b.time(r.duration()).build());
            }
        });
        category("purex", null, List.of("machine_purex"), out -> {
            for (var r : datapack(CyclotronRegistration.PUREX_TYPE.get())) {
                Builder b = new Builder();
                for (int i = 0; i < r.itemInputCount(); i++) b.in(r.itemInput(i).ingredient(), r.itemInput(i).count());
                for (int i = 0; i < r.fluidInputCount(); i++) b.in(r.fluidInput(i).fluid(), r.fluidInput(i).amount());
                for (int i = 0; i < r.itemOutputCount(); i++) b.out(r.itemOutput(i).stack(), r.itemOutput(i).chance());
                for (int i = 0; i < r.fluidOutputCount(); i++) b.out(r.fluidOutput(i).fluid(), r.fluidOutput(i).amount());
                out.add(b.time(r.duration()).power(r.power()).build());
            }
        });
        category("cyclotron", null, List.of("machine_cyclotron"), out -> {
            for (var e : CyclotronRecipes.entries()) {
                out.add(new Builder().in(new ItemStack(e.particle())).in(e.target(), 1).out(e.output())
                        .info(text("antimatter", e.antimatter())).build());
            }
        });
        category("silex", null, List.of("machine_silex"), out -> {
            for (var e : SilexRecipes.entries()) {
                Builder b = new Builder();
                if (e.key().isFluid()) b.in(e.key().fluid(), e.recipe().fluidConsumed);
                else b.in(e.key().stack());
                int total = e.recipe().totalWeight();
                for (var o : e.recipe().outputs) b.weighted(o.stack(), o.weight(), total);
                out.add(b.info(text("laser", e.recipe().laserStrength.name())).build());
            }
        });
        category("gas_centrifuge", null, List.of("machine_gascent"), out -> {
            for (var r : GasCentrifugeRecipes.displayRecipes()) {
                Builder b = new Builder().in(r.input(), r.inputAmount());
                for (var o : r.outputs()) b.out(GasCentrifugeRecipes.stack(o.item(), o.count()));
                b.info(text("centrifuges", r.centrifuges()));
                if (r.highSpeed()) b.info(text("high_speed"));
                out.add(b.build());
            }
        });
        category("exposure_chamber", null, List.of("machine_exposure_chamber"), out -> {
            for (var r : ExposureChamberRecipes.recipes()) {
                Builder b = new Builder().in(new ItemStack(ForgeRegistries.ITEMS.getValue(r.particle())));
                if (r.ingredientTag() != null) b.in(Ingredient.of(r.ingredientTag()), 1);
                else b.in(new ItemStack(ForgeRegistries.ITEMS.getValue(r.ingredientItem())));
                out.add(b.out(ExposureChamberRecipes.output(r)).build());
            }
        });
        category("compressor", null, List.of("machine_compressor"), out -> {
            for (var e : CompressorRecipes.RECIPES.entrySet()) {
                var r = e.getValue();
                out.add(new Builder().in(e.getKey().type(), r.inputAmount(), e.getKey().pressure())
                        .out(r.outputType(), r.outputAmount(), r.outputPressure()).time(r.duration()).build());
            }
        });
        category("radiolysis", null, List.of("machine_radiolysis"), out -> {
            for (var e : RadiolysisRecipes.all().entrySet()) {
                var p = e.getValue();
                Builder b = new Builder().in(e.getKey(), RadiolysisRecipes.INPUT_AMOUNT);
                if (p.left() != null) b.out(p.left().fluid(), p.left().amount());
                if (p.right() != null) b.out(p.right().fluid(), p.right().amount());
                out.add(b.build());
            }
        });
        category("combination", null, List.of("furnace_combination"), out -> {
            for (var r : CombinationRecipes.all()) {
                out.add(new Builder().in(r.input(), 1).out(r.output()).out(r.fluid(), r.fluidAmount()).build());
            }
        });
        category("rock_mill", null, List.of("machine_rockmill"), out -> {
            for (RockRecipes r : RockRecipes.ALL) {
                Builder b = new Builder();
                if (r.count() > 0) b.in(switch (r.input()) {
                    case "minecraft:cobblestone" -> Ingredient.of(Tags.Items.COBBLESTONE);
                    case "minecraft:sand" -> Ingredient.of(ItemTags.SAND);
                    default -> Ingredient.of(item(r.input()));
                }, r.count());
                b.in(r.yield() > 0 ? HbmFluids.WATER : HbmFluids.COLLOID, r.fluid());
                int total = r.drops().stream().mapToInt(RockRecipes.Drop::weight).sum();
                for (RockRecipes.Drop drop : r.drops()) {
                    b.weighted(new ItemStack(item(drop.item()), r.count() == 2 ? 4 : 1), drop.weight(), total);
                }
                out.add(b.out(r.result(), r.yield()).time(r.duration()).build());
            }
        });
        category("precision_assembly", null, List.of("machine_precass"), out -> {
            for (var r : PrecAssRecipes.all()) {
                Builder b = new Builder();
                for (int i = 0; i < r.itemInputCount(); i++) {
                    var in = r.itemInput(i);
                    b.in(in.accepted().stream().map(s -> s.copyWithCount(in.count())).toList());
                }
                if (r.fluidInput() != null) b.in(r.fluidInput().fluid(), r.fluidInput().amount(), r.fluidInput().pressure());
                for (int i = 0; i < r.outputCount(); i++) {
                    var slot = r.output(i);
                    int total = slot.candidates().stream().mapToInt(c -> c.weight()).sum();
                    for (var c : slot.candidates()) {
                        if (slot.multi()) b.weighted(c.display(), c.weight(), total);
                        else b.out(c.display(), c.chance());
                    }
                }
                if (r.fluidOutput() != null) b.out(r.fluidOutput().fluid(), r.fluidOutput().amount(), r.fluidOutput().pressure());
                out.add(b.time(r.duration()).power(r.power()).blueprint(r.pool()).build());
            }
        });
        category("ammo_press", null, List.of("machine_ammo_press"), out -> {
            for (var r : AmmoPressRecipes.recipes()) {
                Builder b = new Builder();
                for (int i = 0; i < AmmoPressRecipes.INPUT_SLOTS; i++) {
                    if (r.ingredient(i) != null) b.in(AmmoPressRecipes.displayIngredient(r, i));
                }
                out.add(b.out(AmmoPressRecipes.output(r)).build());
            }
        });
        category("breeding_reactor", null, List.of("machine_reactor"), out -> {
            for (Map.Entry<Item, BreederRecipes.Recipe> e : BreederRecipes.all().entrySet()) {
                out.add(new Builder().in(new ItemStack(e.getKey())).out(new ItemStack(e.getValue().output()))
                        .info(text("flux", e.getValue().flux())).build());
            }
        });
        category("rbmk_outgasser", null, List.of("rbmk_outgasser"), out -> {
            for (var r : RbmkOutgasserRecipes.all()) {
                out.add(new Builder().in(r.input()).out(r.solidOutput()).out(r.fluidOutput(), r.fluidAmount()).build());
            }
        });
        category("fusion", null, List.of("fusion_torus"), out -> {
            for (var r : FusionRecipes.all()) {
                Builder b = new Builder();
                for (int i = 0; i < r.inputFluids.length; i++) b.in(r.inputFluids[i], r.inputAmounts[i]);
                b.out(r.outputItem()).out(r.outputFluid, r.outputAmount);
                out.add(b.info(text("ignition", r.ignitionTemp)).build());
            }
        });
        category("fusion_breeder", null, List.of("fusion_breeder"), out -> {
            for (var r : FusionBreederRecipes.all()) {
                out.add(new Builder().in(r.input(), r.inputAmount()).out(r.output(), r.outputAmount()).build());
            }
        });
        category("plasma_forge", null, List.of("fusion_plasma_forge"), out -> {
            for (var r : FusionForgeRecipes.all()) {
                Builder b = new Builder();
                for (var in : r.inputs()) {
                    List<ItemStack> stacks = in.alternatives().isEmpty() ? List.of(in.stack()) : in.alternatives();
                    b.in(stacks.stream().map(s -> s.copyWithCount(in.count())).toList());
                }
                b.in(r.inputFluid(), r.inputFluidAmount());
                b.out(r.output()).out(r.outputFluid(), r.outputFluidAmount());
                out.add(b.time(r.duration()).power(r.power()).info(text("ignition", r.ignitionTemp())).build());
            }
        });
    }

    private static Item item(String id) {
        ResourceLocation key = id.contains(":") ? new ResourceLocation(id) : new ResourceLocation(HbmPort.MOD_ID, id);
        Item item = ForgeRegistries.ITEMS.getValue(key);
        if (item == null || item == Items.AIR) throw new IllegalStateException("unknown item " + key);
        return item;
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("hbm_jei." + key, args);
    }

    private static String percent(float fraction) {
        float value = fraction * 100F;
        return value == Math.rint(value) ? Integer.toString((int) value) : String.format(Locale.ROOT, "%.1f", value);
    }

    private static final class Builder {
        private final List<Part> inputs = new ArrayList<>();
        private final List<Part> outputs = new ArrayList<>();
        private final List<Component> info = new ArrayList<>();

        Builder in(Ingredient ingredient, int count) {
            List<ItemStack> stacks = new ArrayList<>();
            for (ItemStack stack : ingredient.getItems()) stacks.add(stack.copyWithCount(Math.max(1, count)));
            return in(stacks);
        }

        Builder in(List<ItemStack> alternatives) {
            List<ItemStack> stacks = alternatives.stream().filter(s -> !s.isEmpty()).map(ItemStack::copy).toList();
            if (!stacks.isEmpty()) inputs.add(new Part(stacks, null, List.of()));
            return this;
        }

        Builder in(ItemStack stack) {
            return in(List.of(stack));
        }

        Builder in(@Nullable HbmFluid fluid, int amount) {
            return in(fluid, amount, 0);
        }

        Builder in(@Nullable HbmFluid fluid, int amount, int pressure) {
            if (fluid != null && !fluid.isNone() && amount > 0) {
                inputs.add(new Part(List.of(), new FluidAmount(fluid, amount, pressure), List.of()));
            }
            return this;
        }

        Builder out(@Nullable ItemStack stack) {
            return out(stack, 1F);
        }

        Builder out(@Nullable ItemStack stack, float chance) {
            if (stack == null || stack.isEmpty()) return this;
            outputs.add(new Part(List.of(stack.copy()), null,
                    chance < 1F ? List.of(text("chance", percent(chance))) : List.of()));
            return this;
        }

        Builder weighted(ItemStack stack, int weight, int total) {
            if (stack == null || stack.isEmpty()) return this;
            outputs.add(new Part(List.of(stack.copy()), null,
                    total > weight ? List.of(text("chance", percent(weight / (float) total))) : List.of()));
            return this;
        }

        Builder out(@Nullable HbmFluid fluid, int amount) {
            return out(fluid, amount, 0);
        }

        Builder out(@Nullable HbmFluid fluid, int amount, int pressure) {
            if (fluid != null && !fluid.isNone() && amount > 0) {
                outputs.add(new Part(List.of(), new FluidAmount(fluid, amount, pressure), List.of()));
            }
            return this;
        }

        Builder molten(MoltenStack stack, boolean input) {
            Part part = new Part(List.of(ItemScraps.create(stack.copy(), true)), null, List.of());
            (input ? inputs : outputs).add(part);
            return this;
        }

        Builder time(int ticks) {
            if (ticks > 0) info.add(text("time", ticks % 20 == 0 ? Integer.toString(ticks / 20)
                    : String.format(Locale.ROOT, "%.1f", ticks / 20F)));
            return this;
        }

        Builder power(long perTick) {
            if (perTick > 0) info.add(text("power", String.format(Locale.ROOT, "%,d", perTick)));
            return this;
        }

        Builder blueprint(@Nullable String pool) {
            if (pool != null && !pool.isEmpty()) info.add(text("blueprint"));
            return this;
        }

        Builder info(Component line) {
            info.add(line);
            return this;
        }

        View build() {
            return new View(List.copyOf(inputs), List.copyOf(outputs), List.copyOf(info));
        }
    }
}
