package com.hbm.port.machine.anvil;

import com.hbm.port.HbmPort;
import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.block.deco4.Deco4Registration;
import com.hbm.port.block.deco2.PropRecycling;
import com.hbm.port.block.machines3.Machines3Registration;
import com.hbm.port.block.machines7.Machines7Registration;
import com.hbm.port.block.reactorleft.ReactorLeftRegistration;
import com.hbm.port.entity.glyphid.GlyphidRegistration;
import com.hbm.port.item.HbmStamps;
import com.hbm.port.item.exotic.ExoticRegistration;
import com.hbm.port.item.food.FoodRegistration;
import com.hbm.port.item.oreproc2.OreProc2Registration;
import com.hbm.port.item.partsauto.AdditionalShellMaterial;
import com.hbm.port.item.partsauto.PartsAutoRegistration;
import com.hbm.port.item.pipes.PipeMaterial;
import com.hbm.port.item.pipes.PipesRegistration;
import com.hbm.port.machine.annihilator.AnnihilatorRegistration;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.autosawicf.AutosawIcfRegistration;
import com.hbm.port.machine.boiler.BoilerRegistration;
import com.hbm.port.machine.deuterium.DeuteriumRegistration;
import com.hbm.port.machine.firebox.FireboxRegistration;
import com.hbm.port.machine.fluidutil.FluidUtilRegistration;
import com.hbm.port.machine.foundry.FoundryRegistration;
import com.hbm.port.machine.fusion.FusionRegistration;
import com.hbm.port.machine.oven.OvenRegistration;
import com.hbm.port.machine.rbmk.RbmkAuxRegistration;
import com.hbm.port.machine.rbmk.RbmkRegistration;
import com.hbm.port.machine.rbmk.RbmkStage3Registration;
import com.hbm.port.machine.reactorlegacy.ReactorLegacyRegistration;
import com.hbm.port.machine.sawmill.SawmillRegistration;
import com.hbm.port.machine.steelfurnace.SteelFurnaceRegistration;
import com.hbm.port.machine.utilmachines.UtilMachinesRegistration;
import com.hbm.port.machine.workshop.WorkshopRegistration;
import com.hbm.port.material.Components;
import com.hbm.port.material.ExtraMaterialsRegistration;
import com.hbm.port.material.NuclearMaterials;
import com.hbm.port.material.circuit.CircuitRegistration;
import com.hbm.port.material.circuit.CircuitType;
import com.hbm.port.material.missing.MissingItemsRegistration;
import com.hbm.port.material.missing2.MissingItems2Registration;
import com.hbm.port.material.parts.PartsRegistration;
import com.hbm.port.material.parts2.Parts2Registration;
import com.hbm.port.material.zirc.ZirconiumRegistration;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of the anvil recipe registry ({@code com.hbm.inventory.recipes.anvil.AnvilRecipes}).
 * Only recipes whose ingredients and outputs exist in the port are registered here; the
 * hot, rename, mold, desh and remaining construction recipes whose inputs or outputs are
 * not ported are deliberately absent.
 */
public final class AnvilRecipes {
    private static final List<AnvilSmithingRecipe> SMITHING = new ArrayList<>();
    private static final List<AnvilConstructionRecipe> CONSTRUCTION = new ArrayList<>();
    private static boolean registered;

    private AnvilRecipes() { }

    public static List<AnvilSmithingRecipe> getSmithing() {
        ensureRegistered();
        return SMITHING;
    }

    public static List<AnvilConstructionRecipe> getConstruction() {
        ensureRegistered();
        return CONSTRUCTION;
    }

    public static List<AnvilSmithingRecipe> smithing() {
        return getSmithing();
    }

    public static List<AnvilConstructionRecipe> construction() {
        return getConstruction();
    }

    /** Append optional block recycling after the original catalog so packet indices stay stable. */
    public static List<AnvilConstructionRecipe> availableRecipes() {
        return Available.RECIPES;
    }

    private static final class Available {
        static final List<AnvilConstructionRecipe> RECIPES = combine();
        static final List<AnvilConstructionRecipe> SELECTABLE = withMachines();

        private static List<AnvilConstructionRecipe> combine() {
            List<AnvilConstructionRecipe> recipes = new ArrayList<>(getConstruction());
            recipes.addAll(PropRecycling.recipes());
            return List.copyOf(recipes);
        }

        private static List<AnvilConstructionRecipe> withMachines() {
            List<AnvilConstructionRecipe> recipes = new ArrayList<>(RECIPES);
            recipes.add(com.hbm.port.block.machines3.Machines3Registration.thresherRecipe());
            recipes.addAll(com.hbm.port.block.pile.PileRegistration.anvilRecipes());
            com.hbm.port.block.powergen2.EngineRecipes.appendTo(recipes);
            com.hbm.port.block.machines5.Machines5Registration.appendTowers(recipes);
            com.hbm.port.energy.wiring2.Wiring2Registration.appendRecipes(recipes);
            com.hbm.port.block.ducts.DuctsRegistration.appendRecipes(recipes);
            com.hbm.port.block.deco6.Deco6Registration.appendRecipes(recipes);
            return List.copyOf(recipes);
        }
    }

    /** Shared by the screen and server. Machine recipes follow all legacy packet indices. */
    public static List<AnvilConstructionRecipe> selectableRecipes() {
        return Available.SELECTABLE;
    }

    public static int indexOf(AnvilConstructionRecipe recipe) {
        return selectableRecipes().indexOf(recipe);
    }

    public static void register() {
        if (registered) return;
        SMITHING.clear();
        CONSTRUCTION.clear();
        registerSmithing();
        registerConstruction();
        registered = true;
    }

    private static void registerSmithing() {
        Block[] anvils = {AnvilRegistration.ANVIL_IRON.get(), AnvilRegistration.ANVIL_LEAD.get()};
        for (Block anvil : anvils) {
            SMITHING.add(new AnvilSmithingRecipe(1, new ItemStack(AnvilRegistration.ANVIL_STEEL.get()),
                    new AnvilIngredient(new ItemStack(anvil)), AnvilIngredient.tag("forge:ingots/steel", 10)));
            SMITHING.add(new AnvilSmithingRecipe(1, new ItemStack(AnvilRegistration.ANVIL_DESH.get()),
                    new AnvilIngredient(new ItemStack(anvil)), AnvilIngredient.tag("forge:ingots/desh", 10)));
            SMITHING.add(new AnvilSmithingRecipe(1, new ItemStack(AnvilRegistration.ANVIL_SATURNITE.get()),
                    new AnvilIngredient(new ItemStack(anvil)), AnvilIngredient.tag("forge:ingots/saturnite", 10)));
            SMITHING.add(new AnvilSmithingRecipe(1, new ItemStack(AnvilRegistration.ANVIL_FERROURANIUM.get()),
                    new AnvilIngredient(new ItemStack(anvil)), new AnvilIngredient(new ItemStack(FoundryRegistration.INGOT_FERROURANIUM, 10))));
            SMITHING.add(new AnvilSmithingRecipe(1, new ItemStack(AnvilRegistration.ANVIL_BISMUTH_BRONZE.get()),
                    new AnvilIngredient(new ItemStack(anvil)), AnvilIngredient.tag("forge:ingots/bismuth_bronze", 10)));
            SMITHING.add(new AnvilSmithingRecipe(1, new ItemStack(AnvilRegistration.ANVIL_ARSENIC_BRONZE.get()),
                    new AnvilIngredient(new ItemStack(anvil)), AnvilIngredient.tag("forge:ingots/arsenic_bronze", 10)));
            SMITHING.add(new AnvilSmithingRecipe(1, new ItemStack(AnvilRegistration.ANVIL_SCHRABIDATE.get()),
                    new AnvilIngredient(new ItemStack(anvil)), AnvilIngredient.tag("forge:ingots/schrabidate", 10)));
            SMITHING.add(new AnvilSmithingRecipe(1, new ItemStack(AnvilRegistration.ANVIL_DNT.get()),
                    new AnvilIngredient(new ItemStack(anvil)), AnvilIngredient.tag("forge:ingots/dineutronium", 10)));
            SMITHING.add(new AnvilSmithingRecipe(1, new ItemStack(AnvilRegistration.ANVIL_OSMIRIDIUM.get()),
                    new AnvilIngredient(new ItemStack(anvil)), AnvilIngredient.tag("forge:ingots/osmiridium", 10)));
        }
        // AnvilRecipes line 95: wings_limp + particle_tachyon -> wings_murk (original tier 1916169).
        SMITHING.add(new AnvilSmithingRecipe(1916169, new ItemStack(itemById("wings_murk")),
                new AnvilIngredient(new ItemStack(itemById("wings_limp"))),
                new AnvilIngredient(new ItemStack(itemById("particle_tachyon")))));
        // Miscitems1: the three meteorite hot-smithing rows (original AnvilSmithingHotRecipe, tier 3).
        Item meteorite = com.hbm.port.item.miscitems.MiscItemsRegistration.item("ingot_meteorite");
        Item forged = com.hbm.port.item.miscitems.MiscItemsRegistration.item("ingot_meteorite_forged");
        Item blade = com.hbm.port.item.miscitems.MiscItemsRegistration.item("blade_meteorite");
        Item seared = com.hbm.port.item.miscitems.MiscItemsRegistration.item("meteorite_sword_seared");
        Item reforged = com.hbm.port.item.miscitems.MiscItemsRegistration.item("meteorite_sword_reforged");
        SMITHING.add(new AnvilSmithingHotRecipe(3, new ItemStack(forged),
                new AnvilIngredient(new ItemStack(meteorite)), new AnvilIngredient(new ItemStack(meteorite))));
        SMITHING.add(new AnvilSmithingHotRecipe(3, new ItemStack(blade),
                new AnvilIngredient(new ItemStack(forged)), new AnvilIngredient(new ItemStack(forged))));
        SMITHING.add(new AnvilSmithingHotRecipe(3, new ItemStack(reforged),
                new AnvilIngredient(new ItemStack(seared)), new AnvilIngredient(new ItemStack(forged))));
        // AnvilRecipes lines 76-82: two hot dusted steel ingots forge into the next level, the last one into chainsteel.
        for (int i = 0; i < 9; i++) {
            Item from = com.hbm.port.item.simple4.SimpleItems4.item(com.hbm.port.item.simple4.SimpleItems4.dustedId(i));
            Item to = com.hbm.port.item.simple4.SimpleItems4.item(com.hbm.port.item.simple4.SimpleItems4.dustedId(i + 1));
            SMITHING.add(new AnvilSmithingHotRecipe(3, new ItemStack(to),
                    new AnvilIngredient(new ItemStack(from)), new AnvilIngredient(new ItemStack(from))));
        }
        Item lastDusted = com.hbm.port.item.simple4.SimpleItems4.item(com.hbm.port.item.simple4.SimpleItems4.dustedId(9));
        SMITHING.add(new AnvilSmithingHotRecipe(3, new ItemStack(itemById("ingot_chainsteel")),
                new AnvilIngredient(new ItemStack(lastDusted)), new AnvilIngredient(new ItemStack(lastDusted))));
        // AnvilRecipes lines 89-93: every cobalt tool + a meteorite ingot -> its decorated version (hot, tier 3).
        for (String kind : new String[] {"sword", "pickaxe", "axe", "shovel", "hoe"}) {
            SMITHING.add(new AnvilSmithingHotRecipe(3, new ItemStack(itemById("cobalt_decorated_" + kind)),
                    new AnvilIngredient(new ItemStack(itemById("cobalt_" + kind))),
                    new AnvilIngredient(new ItemStack(meteorite))));
        }
        // AnvilRecipes line 96: gem_alexandrite + bottle_nuka -> flask_infusion (SHIELD, tier 4).
        SMITHING.add(new AnvilSmithingRecipe(4, new ItemStack(itemById("flask_infusion_shield")),
                new AnvilIngredient(new ItemStack(itemById("gem_alexandrite"))),
                new AnvilIngredient(new ItemStack(itemById("bottle_nuka")))));
        // AnvilRecipes lines 100-128, for the molds the foundry port has (no pipe items yet).
        mold(0, AnvilIngredient.tag("forge:nuggets", 1));
        mold(1, sample("billet_uranium", 1));
        mold(2, AnvilIngredient.tag("forge:ingots", 1));
        mold(3, sample("plate_iron", 1));
        mold(19, sample("plate_cast_iron", 1));
        mold(13, sample("plate_cast_iron", 3));
        mold(4, sample("wire_fine_copper", 1));
        mold(8, sample("shell_steel", 1));
        mold(10, AnvilIngredient.tag("forge:ingots", 9));
        mold(11, sample("plate_iron", 9));
        mold(12, new AnvilIngredient(new ItemStack(Items.IRON_BLOCK)));
        mold(20, sample("wire_dense_red_copper", 1));
        mold(21, sample("wire_dense_red_copper", 9));
    }

    private static AnvilIngredient sample(String id, int count) {
        return new AnvilIngredient(new ItemStack(itemById(id)), count);
    }

    private static void mold(int id, AnvilIngredient sample) {
        SMITHING.add(new AnvilSmithingMold(id, sample));
    }

    private static void registerConstruction() {
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(Items.STONE_BRICKS), 4),
                new AnvilIngredient(new ItemStack(HbmPort.INGOT_FIREBRICK.get()), 32),
                AnvilIngredient.tag("forge:plates/copper", 8)
        }, new AnvilOutput(new ItemStack(HbmPort.BLAST_FURNACE_ITEM.get()))).setTier(1));

        // AnvilRecipes lines 259-264 of the original: vanilla furnace, 8 steel plates, 8 copper ingots.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(Items.FURNACE), 1),
                AnvilIngredient.tag("forge:plates/steel", 8),
                AnvilIngredient.tag("forge:ingots/copper", 8)
        }, new AnvilOutput(new ItemStack(FireboxRegistration.FIREBOX_ITEM.get()))).setTier(2));

        // AnvilRecipes lines 266-270: 16 firebricks, 4 steel plates, 8 copper ingots.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(HbmPort.INGOT_FIREBRICK.get()), 16),
                AnvilIngredient.tag("forge:plates/steel", 4),
                AnvilIngredient.tag("forge:ingots/copper", 8)
        }, new AnvilOutput(new ItemStack(OvenRegistration.HEATER_OVEN_ITEM.get()))).setTier(2));

        // AnvilRecipes lines 273-277: 8 stone, 2 steel plates, 4 iron ingots.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(Items.STONE), 8),
                AnvilIngredient.tag("forge:plates/steel", 2),
                AnvilIngredient.tag("forge:ingots/iron", 4)
        }, new AnvilOutput(new ItemStack(OvenRegistration.ASHPIT_ITEM.get()))).setTier(2));

        // AnvilRecipes lines 305-312: 16 stone bricks, 4 iron ingots, 16 steel plates, 8 copper ingots, 16 grates.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(Items.STONE_BRICKS), 16),
                AnvilIngredient.tag("forge:ingots/iron", 4),
                AnvilIngredient.tag("forge:plates/steel", 16),
                AnvilIngredient.tag("forge:ingots/copper", 8),
                new AnvilIngredient(new ItemStack(SteelFurnaceRegistration.STEEL_GRATE.get()), 16)
        }, new AnvilOutput(new ItemStack(SteelFurnaceRegistration.STEEL_FURNACE_ITEM.get()))).setTier(2));

        // AnvilRecipes lines 357-364: 16 planks, 6 steel plates, 8 copper ingots, 4 iron ingots, 1 sawblade.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                AnvilIngredient.tag("minecraft:planks", 16),
                AnvilIngredient.tag("forge:plates/steel", 6),
                AnvilIngredient.tag("forge:ingots/copper", 8),
                AnvilIngredient.tag("forge:ingots/iron", 4),
                new AnvilIngredient(new ItemStack(SawmillRegistration.SAWBLADE.get()), 1)
        }, new AnvilOutput(new ItemStack(SawmillRegistration.SAWMILL_ITEM.get()))).setTier(2));

        // Values and tiers are the original registerConstructionStamps entries.
        stamp(HbmStamps.STAMP_STONE_FLAT.get(), HbmStamps.STAMP_STONE_PLATE.get(), 1);
        stamp(HbmStamps.STAMP_IRON_FLAT.get(), HbmStamps.STAMP_IRON_PLATE.get(), 1);
        stamp(HbmStamps.STAMP_STEEL_FLAT.get(), HbmStamps.STAMP_STEEL_PLATE.get(), 2);
        stamp(HbmStamps.STAMP_TITANIUM_FLAT.get(), HbmStamps.STAMP_TITANIUM_PLATE.get(), 2);
        stamp(HbmStamps.STAMP_OBSIDIAN_FLAT.get(), HbmStamps.STAMP_OBSIDIAN_PLATE.get(), 2);

        registerMaterialConstruction();
        registerPortedMachineConstruction();
        registerPortedRecycling();
        registerPortedShellConstruction();
        registerPortedRbmkRecycling();
        registerRemainingConstruction();
        registerPipesConstruction();
        registerPartsShellConstruction();
        registerRecipes2Construction();
        registerRecipeUnblockConstruction();
        registerMiscItemsConstruction();
        registerToasterRecycling();
    }

    /**
     * Miscitems1 anvil rows appended last so existing packet indices stay stable. The wings_limp
     * row already comes from the kits1 slice; only the demon core and fau plate rows are new here.
     */
    private static void registerMiscItemsConstruction() {
        Item core = com.hbm.port.item.miscitems.MiscItemsRegistration.item("demon_core_open");
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(itemById("man_core")), 1),
                AnvilIngredient.tag("forge:ingots/beryllium", 4),
                new AnvilIngredient(new ItemStack(itemById("screwdriver")), 1)
        }, new AnvilOutput(new ItemStack(core))).setTier(3));
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(
                        com.hbm.port.item.miscitems.MiscItemsRegistration.item("ingot_meteorite_forged")), 4),
                AnvilIngredient.tag("forge:ingots/desh", 1),
                new AnvilIngredient(new ItemStack(itemById("billet_yharonite")), 1)
        }, new AnvilOutput(new ItemStack(itemById("plate_armor_fau")))).setTier(6));
    }

    /**
     * Recipes2b entries appended last so existing packet indices stay stable: the four
     * dust-to-item conversions (the powder items exist directly; the port has no dust tags for
     * them), the bat9000 recycling (welded TC-alloy plate now exists), and the construction
     * recipes that were blocked only by the missing ANY_PLASTIC ingot/dust tags, which the
     * {@code forge:ingots/plastic} and {@code forge:dusts/plastic} tags now provide. The
     * deuterium tower stays absent: its sour-gas fluid-dict ingredient cannot be expressed.
     */
    private static void registerRecipes2Construction() {
        // AnvilRecipes lines 159-162: quartz, lapis, diamond and emerald dust back to the item, tier 3.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(MissingItemsRegistration.item("powder_quartz"))),
                new AnvilOutput(new ItemStack(Items.QUARTZ))).setTier(3));
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(MissingItemsRegistration.item("powder_lapis"))),
                new AnvilOutput(new ItemStack(Items.LAPIS_LAZULI))).setTier(3));
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(MissingItemsRegistration.item("powder_diamond"))),
                new AnvilOutput(new ItemStack(Items.DIAMOND))).setTier(3));
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(MissingItemsRegistration.item("powder_emerald"))),
                new AnvilOutput(new ItemStack(Items.EMERALD))).setTier(3));

        // Lines 733-739: bat9000 recycling, tier 3.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(itemById("machine_bat9000")), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(ExoticRegistration.item("plate_welded_tcalloy"), 4)),
                        new AnvilOutput(new ItemStack(HbmPort.PLATE_STEEL.get(), 16))
                }).setTier(3));

        // Lines 288-295: electric heater, tier 3.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                AnvilIngredient.tag("forge:ingots/plastic", 4),
                AnvilIngredient.tag("forge:ingots/copper", 8),
                AnvilIngredient.tag("forge:plates/steel", 8),
                new AnvilIngredient(new ItemStack(PartsRegistration.item("coil_tungsten")), 8),
                new AnvilIngredient(new ItemStack(CircuitRegistration.item(CircuitType.BASIC)), 1)
        }, new AnvilOutput(new ItemStack(itemById("heater_electric")))).setTier(3));

        // Lines 212-214: desh motor, tier 3.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(PartsRegistration.item("motor")), 1),
                AnvilIngredient.tag("forge:ingots/plastic", 2),
                AnvilIngredient.tag("forge:ingots/desh", 2),
                new AnvilIngredient(new ItemStack(Parts2Registration.item("wire_dense_gold")), 1)
        }, new AnvilOutput(new ItemStack(MissingItemsRegistration.item("motor_desh")))).setTier(3));

        // Lines 396-401: industrial boiler, tier 3.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                AnvilIngredient.tag("forge:plates/cast_steel", 8),
                AnvilIngredient.tag("forge:ingots/copper", 8),
                AnvilIngredient.tag("forge:ingots/plastic", 4)
        }, new AnvilOutput(new ItemStack(itemById("machine_industrial_boiler")))).setTier(3));

        // Lines 540-542: HEV armor plate, tier 4 (DuraSteel plate item directly, as in the pipe loop).
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(MissingItemsRegistration.item("plate_dura_steel")), 4),
                new AnvilIngredient(new ItemStack(MissingItems2Registration.item("plate_armor_titanium")), 1),
                new AnvilIngredient(new ItemStack(PartsRegistration.item("wire_fine_tungsten")), 8)
        }, new AnvilOutput(new ItemStack(MissingItems2Registration.item("plate_armor_hev")))).setTier(4));

        // Lines 527-529: four desh plates, tier 3.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                AnvilIngredient.tag("forge:ingots/desh", 4),
                AnvilIngredient.tag("forge:dusts/plastic", 2),
                AnvilIngredient.tag("forge:ingots/durasteel", 1)
        }, new AnvilOutput(new ItemStack(MissingItemsRegistration.item("plate_desh"), 4))).setTier(3));

        // Lines 636-648: chunk_rare recycling, tier 2 (appended last by the oreproc2 slice,
        // now that chunk_rare is registered; chances are the original per-output rolls).
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(itemById("chunk_rare"))),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(itemById("fragment_boron"))),
                        new AnvilOutput(new ItemStack(itemById("fragment_boron")), 0.5F),
                        new AnvilOutput(new ItemStack(itemById("fragment_lanthanium")), 0.1F),
                        new AnvilOutput(new ItemStack(itemById("fragment_cobalt"))),
                        new AnvilOutput(new ItemStack(itemById("fragment_cobalt")), 0.5F),
                        new AnvilOutput(new ItemStack(itemById("fragment_cerium")), 0.1F),
                        new AnvilOutput(new ItemStack(itemById("fragment_neodymium")), 0.5F),
                        new AnvilOutput(new ItemStack(itemById("fragment_niobium")), 0.5F)
                }).setTier(2));

        // Lines 445-450: 16 bones, 4 leather, 24 feathers -> wings_limp, tier 2.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(Items.BONE), 16),
                new AnvilIngredient(new ItemStack(Items.LEATHER), 4),
                new AnvilIngredient(new ItemStack(Items.FEATHER), 24)
        }, new AnvilOutput(new ItemStack(itemById("wings_limp")))).setTier(2));
    }

    /**
     * Entries that became expressible after later slices ported their items, blocks and tags,
     * appended last so every earlier packet index stays stable: the remaining six ingot-to-plate
     * loop materials (the iron/gold/copper/steel/lead/titanium/aluminium rows were already
     * present), the depth DNT construction, the arc welder, substation and industrial chimney
     * constructions, vitrified barrel construction/recycling, the lunar armor plate, the doomsday
     * missile, RBMK storage recycling and the twenty siren track cassettes. The original recipe
     * lines are 143-150, 187-189, 388-394, 481-488, 498-505, 513-518, 543-545, 553-559, 626-630,
     * 918-922 and 969-974. Rows still blocked by absent items, blocks or fluid-dictionary inputs
     * stay out (yellow barrel, open demon core, fau plate, deuterium tower, toaster recycling
     * because fusion_core is absent, ammo stamps and molds 16/17/22-28). The wings_limp
     * construction (line 445-450) is appended at the end since the kits1 slice.
     */
    private static void registerRecipeUnblockConstruction() {
        // Lines 143-150: ingot -> plate loop material remainder, tier 3.
        plate("forge:ingots/durasteel", "plate_dura_steel");
        plateItem("ingot_combine_steel", "plate_combine_steel");
        plateItem("ingot_gunmetal", "plate_gunmetal");
        plateItem("ingot_schrabidium", "plate_schrabidium");
        plateItem("ingot_weaponsteel", "plate_weaponsteel");
        plate("forge:ingots/saturnite", "plate_saturnite");

        // Lines 187-189: iron/lead bombs and bricks -> depth DNT, original tier 1916169.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(itemById("ingot_dineutronium")), 4),
                new AnvilIngredient(new ItemStack(itemById("depth_brick")), 1)
        }, new AnvilOutput(new ItemStack(itemById("depth_dnt")))).setTier(1916169));

        // Lines 388-394: 4 cast steel plates, 8 tungsten ingots, transformer, 2 arc electrodes.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                AnvilIngredient.tag("forge:plates/cast_steel", 4),
                AnvilIngredient.tag("forge:ingots/tungsten", 8),
                new AnvilIngredient(new ItemStack(itemById("machine_transformer")), 1),
                new AnvilIngredient(new ItemStack(itemById("arc_electrode")), 2)
        }, new AnvilOutput(new ItemStack(itemById("machine_arc_welder")))).setTier(2));

        // Lines 481-488: 8 any-concrete, 8 steel ingots, 12 polymer plates, 8 copper coils -> 2 substations.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                AnvilIngredient.tag("hbm:machines3_concrete", 8),
                AnvilIngredient.tag("forge:ingots/steel", 8),
                new AnvilIngredient(new ItemStack(Components.PLATE_POLYMER.get()), 12),
                new AnvilIngredient(new ItemStack(PartsRegistration.item("coil_copper")), 8)
        }, new AnvilOutput(new ItemStack(itemById("substation"), 2))).setTier(2));

        // Lines 498-505: 16 steel plates, 64 any-concrete, 4 steel grates, 4 coal filters.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                AnvilIngredient.tag("forge:plates/steel", 16),
                AnvilIngredient.tag("hbm:machines3_concrete", 64),
                new AnvilIngredient(new ItemStack(SteelFurnaceRegistration.STEEL_GRATE.get()), 4),
                new AnvilIngredient(new ItemStack(itemById("filter_coal")), 4)
        }, new AnvilOutput(new ItemStack(itemById("chimney_industrial")))).setTier(3));

        // Lines 513-518: steel tank, 2 lead plates, 10 vitrified waste -> vitrified barrel.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(Components.TANK_STEEL.get()), 1),
                AnvilIngredient.tag("forge:plates/lead", 2),
                new AnvilIngredient(new ItemStack(OreProc2Registration.item("nuclear_waste_vitrified")), 10)
        }, new AnvilOutput(new ItemStack(itemById("vitrified_barrel")))).setTier(3));

        // Lines 543-545: 4 weapon steel plates, 1 starmetal ingot, 8 magnetized tungsten fine wires.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(itemById("plate_weaponsteel")), 4),
                new AnvilIngredient(new ItemStack(itemById("ingot_starmetal")), 1),
                AnvilIngredient.tag("forge:wires/fine/magnetizedtungsten", 8)
        }, new AnvilOutput(new ItemStack(itemById("plate_armor_lunar")))).setTier(4));

        // Lines 553-559: rusted doomsday missile, 8 hard-plastic ingots, 2 welded aluminium plates,
        // 3 Pu-239 billets -> doomsday missile.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(itemById("missile_doomsday_rusted")), 1),
                AnvilIngredient.tag("forge:ingots/hardplastic", 8),
                AnvilIngredient.tag("forge:plates/welded/aluminum", 2),
                new AnvilIngredient(new ItemStack(itemById("billet_pu239")), 3)
        }, new AnvilOutput(new ItemStack(itemById("missile_doomsday")))).setTier(5));

        // Lines 969-974: vitrified barrel recycling, tier 3.
        CONSTRUCTION.add(new AnvilConstructionRecipe(
                new AnvilIngredient(new ItemStack(itemById("vitrified_barrel")), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(Components.TANK_STEEL.get(), 1)),
                        new AnvilOutput(new ItemStack(HbmPort.PLATE_LEAD.get(), 2)),
                        new AnvilOutput(new ItemStack(OreProc2Registration.item("nuclear_waste_vitrified"), 10))
                }).setTier(3));

        // Lines 918-922: RBMK storage recycling, tier 4.
        CONSTRUCTION.add(new AnvilConstructionRecipe(
                new AnvilIngredient(new ItemStack(RbmkAuxRegistration.RBMK_STORAGE_ITEM.get()), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(RbmkRegistration.RBMK_BLANK_ITEM.get(), 1)),
                        new AnvilOutput(new ItemStack(itemById("crate_steel"), 2))
                }).setTier(4));

        // Lines 626-630: 1 steel plate plus 1 polymer plate -> each siren track cassette (metadata
        // 1..20 in the original, matching Track.values() order in the port), tier 2, construction overlay.
        for (String siren : Machines7Registration.sirenTrackIds()) {
            CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                    AnvilIngredient.tag("forge:plates/steel", 1),
                    new AnvilIngredient(new ItemStack(Components.PLATE_POLYMER.get()), 1)
            }, new AnvilOutput(new ItemStack(itemById(siren)))).setTier(2).setOverlay(OverlayType.CONSTRUCTION));
        }
    }

    /**
     * AnvilRecipes lines 143-162: the material driven 1:1 conversions. The ingot-to-plate loop
     * covers every ported material that has both tags; the wire loop covers every ported fine
     * wire material, including the gold wire added with the parts2 slice; only the coal dust
     * entry of the five dust-to-item recipes has its tag.
     */
    private static void registerMaterialConstruction() {
        plate("forge:ingots/iron", Components.PLATE_IRON.get());
        plate("forge:ingots/copper", HbmPort.PLATE_COPPER.get());
        plate("forge:ingots/steel", HbmPort.PLATE_STEEL.get());
        plate("forge:ingots/lead", HbmPort.PLATE_LEAD.get());
        plate("forge:ingots/titanium", HbmPort.PLATE_TITANIUM.get());
        plate("forge:ingots/aluminum", HbmPort.PLATE_ALUMINIUM.get());
        plate("forge:ingots/gold", ExtraMaterialsRegistration.item("plate_gold"));

        wire("forge:ingots/copper", "wire_fine_copper");
        wire("forge:ingots/mingrade", "wire_fine_red_copper");
        wire("forge:ingots/steel", "wire_fine_steel");
        wire("forge:ingots/lead", "wire_fine_lead");
        wire("forge:ingots/aluminum", "wire_fine_aluminium");
        wire("forge:ingots/tungsten", "wire_fine_tungsten");
        // Gold fine wires come from the parts2 slice; the shared wire helper only knows the parts chain.
        CONSTRUCTION.add(new AnvilConstructionRecipe(AnvilIngredient.tag("forge:ingots/gold", 1),
                new AnvilOutput(new ItemStack(Parts2Registration.item("wire_fine_gold"), 8))).setTier(4));
        // Exotic fine wires (exotic1 slice); carbon takes the graphite ingot directly, as
        // ingotCarbon in 1.7.10, and schrabidium/magnetized tungsten have no ingot Forge tag.
        exoticWire(new AnvilIngredient(new ItemStack(itemById("ingot_graphite"))), "wire_fine_carbon");
        exoticWire(new AnvilIngredient(new ItemStack(itemById("ingot_schrabidium"))), "wire_fine_schrabidium");
        exoticWire(AnvilIngredient.tag("forge:ingots/zirconium", 1), "wire_fine_zirconium");
        exoticWire(new AnvilIngredient(new ItemStack(itemById("ingot_magnetized_tungsten"))), "wire_fine_magnetized_tungsten");

        CONSTRUCTION.add(new AnvilConstructionRecipe(AnvilIngredient.tag("forge:dusts/coal", 1),
                new AnvilOutput(new ItemStack(Items.COAL))).setTier(3));
    }

    /** AnvilRecipes lines 202-211, 234-240 and 373-378: parts, assembly machine and heat boiler. */
    private static void registerPortedMachineConstruction() {
        // The original overrides the single-input smithing overlay with construction here.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(PartsRegistration.item("coil_copper")), 2),
                new AnvilOutput(new ItemStack(PartsRegistration.item("coil_copper_torus"))))
                .setTier(1).setOverlay(OverlayType.CONSTRUCTION));

        // AnvilRecipes lines 205-207: two gold coils to one ring coil, tier 1, construction overlay.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(Parts2Registration.item("coil_gold")), 2),
                new AnvilOutput(new ItemStack(Parts2Registration.item("coil_gold_torus"))))
                .setTier(1).setOverlay(OverlayType.CONSTRUCTION));

        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                AnvilIngredient.tag("forge:plates/iron", 2),
                new AnvilIngredient(new ItemStack(PartsRegistration.item("coil_copper")), 1),
                new AnvilIngredient(new ItemStack(PartsRegistration.item("coil_copper_torus")), 1)
        }, new AnvilOutput(new ItemStack(PartsRegistration.item("motor"), 2))).setTier(1));

        // Default GeneralConfig.enableExpensiveMode is false, so the original picks vacuum tubes.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                AnvilIngredient.tag("forge:ingots/steel", 8),
                AnvilIngredient.tag("forge:plates/copper", 4),
                new AnvilIngredient(new ItemStack(PartsRegistration.item("motor")), 2),
                new AnvilIngredient(new ItemStack(CircuitRegistration.item(CircuitType.VACUUM_TUBE)), 4)
        }, new AnvilOutput(new ItemStack(AssemblyRegistration.ASSEMBLY_MACHINE_ITEM.get()))).setTier(2));

        // AnvilRecipes lines 530-532: 2 bismuth nuggets, 2 U-238 billets, 1 niobium dust.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(ExtraMaterialsRegistration.item("nugget_bismuth")), 2),
                new AnvilIngredient(new ItemStack(NuclearMaterials.item("billet_u238")), 2),
                AnvilIngredient.tag("forge:dusts/niobium", 1)
        }, new AnvilOutput(new ItemStack(ExtraMaterialsRegistration.item("plate_bismuth")))).setTier(4));

        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                AnvilIngredient.tag("forge:ingots/steel", 4),
                AnvilIngredient.tag("forge:plates/copper", 16),
                new AnvilIngredient(new ItemStack(Components.PLATE_POLYMER.get()), 8)
        }, new AnvilOutput(new ItemStack(BoilerRegistration.MACHINE_BOILER_ITEM.get()))).setTier(2));

        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(Items.STONE_BRICKS), 8),
                new AnvilIngredient(new ItemStack(HbmPort.INGOT_FIREBRICK.get()), 16),
                AnvilIngredient.tag("forge:ingots/iron", 4),
                AnvilIngredient.tag("forge:plates/copper", 8)
        }, new AnvilOutput(new ItemStack(WorkshopRegistration.ROTARY_FURNACE_ITEM.get()))).setTier(2));

        // AnvilRecipes lines 366-371: 20 firebricks, 8 copper ingots, 8 steel plates.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(HbmPort.INGOT_FIREBRICK.get()), 20),
                AnvilIngredient.tag("forge:ingots/copper", 8),
                AnvilIngredient.tag("forge:plates/steel", 8)
        }, new AnvilOutput(new ItemStack(FoundryRegistration.MACHINE_CRUCIBLE_ITEM))).setTier(2));

        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                AnvilIngredient.tag("forge:plates/cast_steel", 2),
                new AnvilIngredient(new ItemStack(PartsRegistration.item("coil_copper")), 4),
                new AnvilIngredient(new ItemStack(Parts2Registration.item("bolt_tungsten")), 4),
                new AnvilIngredient(new ItemStack(CircuitRegistration.item(CircuitType.VACUUM_TUBE)), 2)
        }, new AnvilOutput(new ItemStack(WorkshopRegistration.SOLDERING_STATION_ITEM.get()))).setTier(2));
    }

    /** AnvilRecipes lines 661-675 and 707-722: the recycling entries whose outputs are all ported. */
    private static void registerPortedRecycling() {
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(FireboxRegistration.FIREBOX_ITEM.get()), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(HbmPort.PLATE_STEEL.get(), 8)),
                        new AnvilOutput(new ItemStack(HbmPort.INGOT_COPPER.get(), 6))
                }).setTier(2));

        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(OvenRegistration.HEATER_OVEN_ITEM.get()), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(HbmPort.INGOT_FIREBRICK.get(), 16)),
                        new AnvilOutput(new ItemStack(HbmPort.INGOT_COPPER.get(), 8))
                }).setTier(2));

        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(Components.GEAR_LARGE_STEEL.get()), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(HbmPort.PLATE_STEEL.get(), 8)),
                        new AnvilOutput(new ItemStack(HbmPort.INGOT_TITANIUM.get(), 1))
                }).setTier(2));

        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(Components.GEAR_LARGE.get()), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(Components.PLATE_IRON.get(), 8)),
                        new AnvilOutput(new ItemStack(HbmPort.INGOT_COPPER.get(), 1))
                }).setTier(2));
    }

    /** AnvilRecipes lines 191-193: four plates of every ported shell material to one shell, tier 1. */
    private static void registerPortedShellConstruction() {
        shell("copper", Parts2Registration.item("shell_copper"));
        shell("steel", Parts2Registration.item("shell_steel"));
        shell("aluminum", Parts2Registration.item("shell_aluminium"));
        shell("titanium", Parts2Registration.item("shell_titanium"));
    }

    /** AnvilRecipes lines 911-948: the RBMK recycling entries whose outputs are all ported. */
    private static void registerPortedRbmkRecycling() {
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(RbmkAuxRegistration.RBMK_OUTGASSER_ITEM.get()), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(RbmkRegistration.RBMK_BLANK_ITEM.get(), 1)),
                        new AnvilOutput(new ItemStack(SteelFurnaceRegistration.STEEL_GRATE.get(), 6)),
                        new AnvilOutput(new ItemStack(Components.TANK_STEEL.get(), 1)),
                        new AnvilOutput(new ItemStack(Items.HOPPER, 1))
                }).setTier(4));

        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(RbmkAuxRegistration.RBMK_COOLER_ITEM.get()), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(RbmkRegistration.RBMK_BLANK_ITEM.get(), 1)),
                        new AnvilOutput(new ItemStack(SteelFurnaceRegistration.STEEL_GRATE.get(), 4)),
                        new AnvilOutput(new ItemStack(Components.PLATE_POLYMER.get(), 4))
                }).setTier(4));

        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(RbmkRegistration.RBMK_ROD_ITEM.get()), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(RbmkRegistration.RBMK_BLANK_ITEM.get(), 1)),
                        new AnvilOutput(new ItemStack(Parts2Registration.item("shell_steel"), 2))
                }).setTier(4));

        // AnvilRecipes 354-361: deuterium extractor, tier 2, 12 sulfur, 4 steel shells,
        // 6 cast copper plates and 2 basic circuits. The tower recipe (line 463) also needs
        // 16 steel scaffolds, which the port does not have, so it stays creative-only.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(HbmPort.SULFUR.get()), 12),
                new AnvilIngredient(new ItemStack(Parts2Registration.item("shell_steel"), 4)),
                new AnvilIngredient(new ItemStack(Parts2Registration.item("plate_cast_copper"), 6)),
                new AnvilIngredient(new ItemStack(CircuitRegistration.item(CircuitType.BASIC)), 2)
        }, new AnvilOutput(new ItemStack(DeuteriumRegistration.MACHINE_DEUTERIUM_EXTRACTOR_ITEM.get()))).setTier(2));
    }

    /**
     * Remaining construction and recycling entries whose inputs and outputs all exist in the port.
     * Appended after every earlier recipe so first-match lookups keep resolving to the original
     * entries. Ore-dictionary inputs keep their forge tag; entries needing a missing item, block,
     * tag or pipe stay absent (see {@code merge/anvil2/NOTES.md}).
     */
    private static void registerRemainingConstruction() {
        // AnvilRecipes lines 191-193: four plates to one shell. The first steel shell comes from here.
        for (String material : new String[] {"aluminium", "copper", "saturnite", "steel", "titanium", "weaponsteel"}) {
            CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(new ItemStack(itemById("plate_" + material)), 4),
                    new AnvilOutput(new ItemStack(itemById("shell_" + material)))).setTier(1));
        }
        // AnvilRecipes lines 174-176: 16 stone bricks, 16 firebricks, 8 iron ingots, 8 copper ingots.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(Items.STONE_BRICKS), 16),
                new AnvilIngredient(new ItemStack(HbmPort.INGOT_FIREBRICK.get()), 16),
                AnvilIngredient.tag("forge:ingots/iron", 8),
                AnvilIngredient.tag("forge:ingots/copper", 8)
        }, new AnvilOutput(new ItemStack(AnnihilatorRegistration.MACHINE_ANNIHILATOR_ITEM.get()))).setTier(2));

        // Lines 178-185: one plate or ingot to four deco blocks, tier 1, construction overlay.
        decoBlock("forge:plates/iron", Deco4Registration.PLATEMETAL.get());
        decoBlock("forge:ingots/aluminum", DecoRegistration.DECO_ALUMINIUM.get());
        decoBlock("forge:ingots/beryllium", DecoRegistration.DECO_BERYLLIUM.get());
        decoBlock("forge:ingots/lead", DecoRegistration.DECO_LEAD.get());
        decoBlock("forge:ingots/mingrade", DecoRegistration.DECO_RED_COPPER.get());
        decoBlock("forge:ingots/steel", DecoRegistration.DECO_STEEL.get());
        decoBlock("forge:ingots/titanium", DecoRegistration.DECO_TITANIUM.get());
        decoBlock("forge:ingots/tungsten", DecoRegistration.DECO_TUNGSTEN.get());

        // Lines 314-320: 8 stone bricks, 16 logs, 2 cast copper plates, 16 bricks. KEY_BRICK is minecraft:brick in the port.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(Items.STONE_BRICKS), 8),
                AnvilIngredient.tag("minecraft:logs", 16),
                AnvilIngredient.tag("forge:plates/cast_copper", 2),
                new AnvilIngredient(new ItemStack(Items.BRICK), 16)
        }, new AnvilOutput(new ItemStack(UtilMachinesRegistration.FURNACE_COMBINATION_ITEM.get()))).setTier(2));

        // Lines 403-410: 4 steel plates, 12 iron ingots, 2 copper ingots, 2 vacuum tubes, 1 sawblade.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                AnvilIngredient.tag("forge:plates/steel", 4),
                AnvilIngredient.tag("forge:ingots/iron", 12),
                AnvilIngredient.tag("forge:ingots/copper", 2),
                new AnvilIngredient(new ItemStack(CircuitRegistration.item(CircuitType.VACUUM_TUBE)), 2),
                new AnvilIngredient(new ItemStack(SawmillRegistration.SAWBLADE.get()), 1)
        }, new AnvilOutput(new ItemStack(AutosawIcfRegistration.MACHINE_AUTOSAW_ITEM.get()))).setTier(2));

        // Lines 490-496: 4 steel plates, 16 bricks, 2 steel grates.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                AnvilIngredient.tag("forge:plates/steel", 4),
                new AnvilIngredient(new ItemStack(Items.BRICKS), 16),
                new AnvilIngredient(new ItemStack(SteelFurnaceRegistration.STEEL_GRATE.get()), 2)
        }, new AnvilOutput(new ItemStack(UtilMachinesRegistration.CHIMNEY_BRICK_ITEM.get()))).setTier(2));

        // Lines 534-539: titanium armor plate, then the niobium ajr plate.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                AnvilIngredient.tag("forge:plates/titanium", 2),
                AnvilIngredient.tag("forge:ingots/steel", 1),
                AnvilIngredient.tag("forge:bolts/steel", 4)
        }, new AnvilOutput(new ItemStack(MissingItems2Registration.item("plate_armor_titanium")))).setTier(2));
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                AnvilIngredient.tag("forge:plates/iron", 6),
                AnvilIngredient.tag("forge:ingots/niobium", 1),
                new AnvilIngredient(new ItemStack(MissingItems2Registration.item("plate_armor_titanium")), 1)
        }, new AnvilOutput(new ItemStack(MissingItems2Registration.item("plate_armor_ajr"), 2))).setTier(3));

        // Lines 549-551: 4 dineutronium plates, 1 sparkticle, 6 fau armor plates.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(MissingItemsRegistration.item("plate_dineutronium")), 4),
                new AnvilIngredient(new ItemStack(MissingItems2Registration.item("particle_sparkticle")), 1),
                new AnvilIngredient(new ItemStack(MissingItems2Registration.item("plate_armor_fau")), 6)
        }, new AnvilOutput(new ItemStack(MissingItems2Registration.item("plate_armor_dnt")))).setTier(7));

        // Lines 579-605: the wire and circuit stamp conversions, plus the desh stamps.
        stamp(HbmStamps.STAMP_STONE_FLAT.get(), HbmStamps.STAMP_STONE_WIRE.get(), 1);
        stamp(HbmStamps.STAMP_STONE_FLAT.get(), HbmStamps.STAMP_STONE_CIRCUIT.get(), 1);
        stamp(HbmStamps.STAMP_IRON_FLAT.get(), HbmStamps.STAMP_IRON_WIRE.get(), 1);
        stamp(HbmStamps.STAMP_IRON_FLAT.get(), HbmStamps.STAMP_IRON_CIRCUIT.get(), 1);
        stamp(HbmStamps.STAMP_STEEL_FLAT.get(), HbmStamps.STAMP_STEEL_WIRE.get(), 2);
        stamp(HbmStamps.STAMP_STEEL_FLAT.get(), HbmStamps.STAMP_STEEL_CIRCUIT.get(), 2);
        stamp(HbmStamps.STAMP_TITANIUM_FLAT.get(), HbmStamps.STAMP_TITANIUM_WIRE.get(), 2);
        stamp(HbmStamps.STAMP_TITANIUM_FLAT.get(), HbmStamps.STAMP_TITANIUM_CIRCUIT.get(), 2);
        stamp(HbmStamps.STAMP_OBSIDIAN_FLAT.get(), HbmStamps.STAMP_OBSIDIAN_WIRE.get(), 2);
        stamp(HbmStamps.STAMP_OBSIDIAN_FLAT.get(), HbmStamps.STAMP_OBSIDIAN_CIRCUIT.get(), 2);
        stamp(HbmStamps.STAMP_DESH_FLAT.get(), HbmStamps.STAMP_DESH_PLATE.get(), 3);
        stamp(HbmStamps.STAMP_DESH_FLAT.get(), HbmStamps.STAMP_DESH_WIRE.get(), 3);
        stamp(HbmStamps.STAMP_DESH_FLAT.get(), HbmStamps.STAMP_DESH_CIRCUIT.get(), 3);

        // Lines 650-657: four deco blocks (eight rusty steel) back to one ingot, tier 1.
        decoRecycling(DecoRegistration.DECO_TITANIUM.get(), 4, HbmPort.INGOT_TITANIUM.get());
        decoRecycling(DecoRegistration.DECO_RED_COPPER.get(), 4, HbmPort.INGOT_RED_COPPER.get());
        decoRecycling(DecoRegistration.DECO_TUNGSTEN.get(), 4, HbmPort.INGOT_TUNGSTEN.get());
        decoRecycling(DecoRegistration.DECO_ALUMINIUM.get(), 4, HbmPort.INGOT_ALUMINIUM.get());
        decoRecycling(DecoRegistration.DECO_STEEL.get(), 4, HbmPort.INGOT_STEEL.get());
        decoRecycling(DecoRegistration.DECO_RUSTY_STEEL.get(), 8, HbmPort.INGOT_STEEL.get());
        decoRecycling(DecoRegistration.DECO_LEAD.get(), 4, HbmPort.INGOT_LEAD.get());
        decoRecycling(DecoRegistration.DECO_BERYLLIUM.get(), 4, HbmPort.INGOT_BERYLLIUM.get());
        decoRecycling(Deco4Registration.PLATEMETAL.get(), 4, Components.PLATE_IRON.get());

        registerRemainingRbmkRecycling();

        // Lines 976-982: glyphid egg to meat, bone and experience bottles, tier 1.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(GlyphidRegistration.EGG_GLYPHID.get()), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(FoodRegistration.item("glyphid_meat"), 2)),
                        new AnvilOutput(new ItemStack(FoodRegistration.item("glyphid_meat"), 1), 0.5F),
                        new AnvilOutput(new ItemStack(Items.BONE, 1), 0.75F),
                        new AnvilOutput(new ItemStack(Items.EXPERIENCE_BOTTLE, 1), 0.5F)
                }).setTier(1));
    }

    /** AnvilRecipes lines 871-880, 881-888, 893-904 and 949-959: the remaining RBMK recycling entries. */
    private static void registerRemainingRbmkRecycling() {
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(RbmkRegistration.RBMK_ABSORBER_ITEM.get()), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(RbmkRegistration.RBMK_BLANK_ITEM.get(), 1)),
                        new AnvilOutput(new ItemStack(MissingItemsRegistration.item("ingot_boron"), 8))
                }).setTier(4));

        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(RbmkRegistration.RBMK_REFLECTOR_ITEM.get()), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(RbmkRegistration.RBMK_BLANK_ITEM.get(), 1)),
                        new AnvilOutput(new ItemStack(MissingItemsRegistration.item("neutron_reflector"), 8))
                }).setTier(4));

        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(RbmkRegistration.RBMK_CONTROL_ITEM.get()), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(RbmkRegistration.RBMK_ABSORBER_ITEM.get(), 1)),
                        new AnvilOutput(new ItemStack(MissingItemsRegistration.item("ingot_graphite"), 2)),
                        new AnvilOutput(new ItemStack(PartsRegistration.item("motor"), 2))
                }).setTier(4));

        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(RbmkStage3Registration.RBMK_CONTROL_AUTO_ITEM.get()), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(RbmkRegistration.RBMK_CONTROL_ITEM.get(), 1)),
                        new AnvilOutput(new ItemStack(CircuitRegistration.item(CircuitType.ADVANCED), 1)),
                        new AnvilOutput(new ItemStack(Parts2Registration.item("crt_display"), 1))
                }).setTier(4));

        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(RbmkStage3Registration.RBMK_ROD_REASIM_ITEM.get()), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(RbmkRegistration.RBMK_BLANK_ITEM.get(), 1)),
                        new AnvilOutput(new ItemStack(ZirconiumRegistration.item("ingot_zirconium"), 4)),
                        new AnvilOutput(new ItemStack(Parts2Registration.item("shell_steel"), 2))
                }).setTier(4));

        // The research reactor block is machine_reactor_small in the port.
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(ReactorLegacyRegistration.MACHINE_REACTOR_SMALL_ITEM.get()), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(HbmPort.INGOT_STEEL.get(), 8)),
                        new AnvilOutput(new ItemStack(FoundryRegistration.INGOT_TCALLOY, 4)),
                        new AnvilOutput(new ItemStack(MissingItemsRegistration.item("motor_desh"), 2)),
                        new AnvilOutput(new ItemStack(MissingItemsRegistration.item("ingot_boron"), 5)),
                        new AnvilOutput(new ItemStack(HbmPort.PLATE_LEAD.get(), 8)),
                        new AnvilOutput(new ItemStack(Parts2Registration.item("crt_display"), 3)),
                        new AnvilOutput(new ItemStack(CircuitRegistration.item(CircuitType.BASIC), 1)),
                        new AnvilOutput(new ItemStack(CircuitRegistration.item(CircuitType.BASIC), 1), 0.5F)
                }).setTier(4));
    }

    /**
     * Pipe-blocked entries from the original (lines 194-200, 226-232, 242-257, 280-303,
     * 937-942 and 984-995), appended last. Plate inputs use their forge plate tag; DuraSteel
     * and rubber have no such port tag, so their plate/ingot items are used directly, as in
     * the assembly recipes. The electric heater joined in {@link #registerRecipes2Construction}
     * once the ANY_PLASTIC ingot tag existed; the deuterium tower (sour-gas fluid-dict
     * ingredient) stays absent.
     */
    private static void registerPipesConstruction() {
        for (PipeMaterial material : PipeMaterial.values()) {
            AnvilIngredient input = switch (material) {
                case DURA -> new AnvilIngredient(new ItemStack(MissingItemsRegistration.item("plate_dura_steel")), 3);
                case RUBBER -> new AnvilIngredient(new ItemStack(MissingItems2Registration.item("ingot_rubber")), 3);
                default -> AnvilIngredient.tag("forge:plates/" + material.tagName(), 3);
            };
            CONSTRUCTION.add(new AnvilConstructionRecipe(input,
                    new AnvilOutput(new ItemStack(PipesRegistration.item(material)))).setTier(1));
        }

        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                AnvilIngredient.tag("forge:stone", 16),
                AnvilIngredient.tag("forge:plates/steel", 4),
                AnvilIngredient.tag("forge:pipes/copper", 1),
                new AnvilIngredient(new ItemStack(PartsRegistration.item("motor")), 1)
        }, new AnvilOutput(new ItemStack(Machines3Registration.MILL.get()))).setTier(2));

        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                AnvilIngredient.tag("forge:cobblestone", 8),
                AnvilIngredient.tag("minecraft:planks", 16),
                AnvilIngredient.tag("forge:plates/copper", 8),
                AnvilIngredient.tag("forge:pipes/lead", 2)
        }, new AnvilOutput(new ItemStack(FluidUtilRegistration.PUMP_STEAM_ITEM.get()))).setTier(2));

        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(Items.STONE_BRICKS), 8),
                AnvilIngredient.tag("forge:plates/steel", 16),
                AnvilIngredient.tag("forge:pipes/lead", 4),
                new AnvilIngredient(new ItemStack(PartsRegistration.item("motor")), 2),
                new AnvilIngredient(new ItemStack(CircuitRegistration.item(CircuitType.VACUUM_TUBE)), 4)
        }, new AnvilOutput(new ItemStack(FluidUtilRegistration.PUMP_ELECTRIC_ITEM.get()))).setTier(3));

        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(Components.TANK_STEEL.get()), 4),
                AnvilIngredient.tag("forge:pipes/steel", 3),
                AnvilIngredient.tag("forge:ingots/titanium", 12),
                AnvilIngredient.tag("forge:ingots/copper", 8)
        }, new AnvilOutput(new ItemStack(itemById("heater_oilburner")))).setTier(2));

        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient[] {
                new AnvilIngredient(new ItemStack(MissingItems2Registration.item("ingot_rubber")), 4),
                AnvilIngredient.tag("forge:ingots/copper", 16),
                AnvilIngredient.tag("forge:plates/steel", 16),
                AnvilIngredient.tag("forge:pipes/steel", 3)
        }, new AnvilOutput(new ItemStack(itemById("heater_heatex")))).setTier(3));

        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(RbmkAuxRegistration.RBMK_BOILER_ITEM.get()), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(RbmkRegistration.RBMK_BLANK_ITEM.get(), 1)),
                        new AnvilOutput(new ItemStack(PipesRegistration.item(PipeMaterial.COPPER), 6)),
                        new AnvilOutput(new ItemStack(Parts2Registration.item("shell_copper"), 2))
                }).setTier(4));

        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(ReactorLeftRegistration.HEATER.get()), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(PipesRegistration.item(PipeMaterial.STEEL), 4)),
                        new AnvilOutput(new ItemStack(PipesRegistration.item(PipeMaterial.COPPER), 2)),
                        new AnvilOutput(new ItemStack(CircuitRegistration.item(CircuitType.ANALOG), 1), 0.5F)
                }).setTier(1));

        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                new ItemStack(FusionRegistration.FUSION_HATCH_ITEM.get()), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(PipesRegistration.item(PipeMaterial.STEEL), 4)),
                        new AnvilOutput(new ItemStack(PipesRegistration.item(PipeMaterial.COPPER), 4)),
                        new AnvilOutput(new ItemStack(CircuitRegistration.item(CircuitType.ANALOG), 1), 0.75F)
                }).setTier(1));
    }

    /**
     * AnvilRecipes lines 191-193, the two shell materials the parts2 slice could not port
     * (weapon steel, saturnite): four plates to one shell, tier 1, appended last. The port
     * has no {@code forge:plates/weaponsteel} or {@code forge:plates/saturnite} tag, so the
     * plate items are used directly, as for DuraSteel in the pipe loop.
     */
    private static void registerPartsShellConstruction() {
        for (AdditionalShellMaterial material : AdditionalShellMaterial.values()) {
            String plateId = switch (material) {
                case WEAPONSTEEL -> "plate_weaponsteel";
                case SATURNITE -> "plate_saturnite";
            };
            CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(
                    new ItemStack(MissingItems2Registration.item(plateId)), 4),
                    new AnvilOutput(new ItemStack(PartsAutoRegistration.item(material)))).setTier(1));
        }
    }

    /** AnvilRecipes lines 758-800: the three toasters come apart into their parts and, rarely, a fusion core. */
    private static void registerToasterRecycling() {
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(new ItemStack(itemById("deco_toaster")), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(itemById("plate_iron"), 3)),
                        new AnvilOutput(new ItemStack(itemById("scrap"), 1)),
                        new AnvilOutput(new ItemStack(itemById("coil_tungsten"), 1)),
                        new AnvilOutput(new ItemStack(Items.BREAD, 1), 0.5F),
                        new AnvilOutput(new ItemStack(itemById("fusion_core"), 1), 0.01F)
                }).setTier(2));
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(new ItemStack(itemById("deco_toaster_steel")), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(itemById("plate_steel"), 3)),
                        new AnvilOutput(new ItemStack(itemById("scrap"), 1)),
                        new AnvilOutput(new ItemStack(itemById("coil_tungsten"), 2)),
                        new AnvilOutput(new ItemStack(Items.BREAD, 1), 0.5F),
                        new AnvilOutput(new ItemStack(itemById("battery_sc_ra226"), 1), 0.1F),
                        new AnvilOutput(new ItemStack(itemById("fusion_core"), 1), 0.05F)
                }).setTier(2));
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(new ItemStack(itemById("deco_toaster_wood")), 1),
                new AnvilOutput[] {
                        new AnvilOutput(new ItemStack(itemById("powder_sawdust"), 4)),
                        new AnvilOutput(new ItemStack(itemById("scrap"), 1)),
                        new AnvilOutput(new ItemStack(itemById("coil_tungsten"), 4)),
                        new AnvilOutput(new ItemStack(Items.BREAD, 1), 0.5F),
                        new AnvilOutput(new ItemStack(itemById("fusion_core"), 1), 0.5F),
                        new AnvilOutput(new ItemStack(itemById("fusion_core"), 1), 0.5F),
                        new AnvilOutput(new ItemStack(itemById("gem_alexandrite"), 1), 0.25F),
                        new AnvilOutput(new ItemStack(itemById("flame_pony"), 1), 0.01F)
                }).setTier(2));
    }

    private static Item itemById(String id) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
    }

    private static void decoBlock(String ingotTag, Block block) {
        CONSTRUCTION.add(new AnvilConstructionRecipe(AnvilIngredient.tag(ingotTag, 1),
                new AnvilOutput(new ItemStack(block, 4))).setTier(1).setOverlay(OverlayType.CONSTRUCTION));
    }

    private static void decoRecycling(Block block, int count, Item ingot) {
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(new ItemStack(block), count),
                new AnvilOutput[] {new AnvilOutput(new ItemStack(ingot, 1))}).setTier(1));
    }

    private static void shell(String plateMaterial, Item shell) {
        CONSTRUCTION.add(new AnvilConstructionRecipe(AnvilIngredient.tag("forge:plates/" + plateMaterial, 4),
                new AnvilOutput(new ItemStack(shell))).setTier(1));
    }

    private static void plate(String ingotTag, Item plate) {
        CONSTRUCTION.add(new AnvilConstructionRecipe(AnvilIngredient.tag(ingotTag, 1),
                new AnvilOutput(new ItemStack(plate))).setTier(3));
    }

    /** Ingot-tag to direct plate item id, for plates without a forge plate tag. */
    private static void plate(String ingotTag, String plateId) {
        CONSTRUCTION.add(new AnvilConstructionRecipe(AnvilIngredient.tag(ingotTag, 1),
                new AnvilOutput(new ItemStack(itemById(plateId)))).setTier(3));
    }

    /** Direct ingot item to direct plate item, for materials with neither forge tag. */
    private static void plateItem(String ingotId, String plateId) {
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(new ItemStack(itemById(ingotId)), 1),
                new AnvilOutput(new ItemStack(itemById(plateId)))).setTier(3));
    }

    private static void wire(String ingotTag, String wire) {
        CONSTRUCTION.add(new AnvilConstructionRecipe(AnvilIngredient.tag(ingotTag, 1),
                new AnvilOutput(new ItemStack(PartsRegistration.item(wire), 8))).setTier(4));
    }

    /** AnvilRecipes lines 152-156 for the exotic1 fine wires: one ingot to eight wires, tier 4. */
    private static void exoticWire(AnvilIngredient input, String wire) {
        CONSTRUCTION.add(new AnvilConstructionRecipe(input,
                new AnvilOutput(new ItemStack(ExoticRegistration.item(wire), 8))).setTier(4));
    }

    private static void stamp(Item flat, Item plate, int tier) {
        CONSTRUCTION.add(new AnvilConstructionRecipe(new AnvilIngredient(new ItemStack(flat), 1),
                new AnvilOutput(new ItemStack(plate))).setTier(tier));
    }

    private static void ensureRegistered() {
        register();
    }

    public static class AnvilConstructionRecipe {
        public List<AnvilIngredient> input = new ArrayList<>();
        public List<AnvilOutput> output = new ArrayList<>();
        public int tierLower = 0;
        public int tierUpper = -1;
        OverlayType overlay = OverlayType.NONE;

        public AnvilConstructionRecipe(AnvilIngredient input, AnvilOutput output) {
            this.input.add(input);
            this.output.add(output);
            this.setOverlay(OverlayType.SMITHING);
        }

        public AnvilConstructionRecipe(AnvilIngredient[] input, AnvilOutput output) {
            for (AnvilIngredient stack : input) this.input.add(stack);
            this.output.add(output);
            this.setOverlay(OverlayType.CONSTRUCTION);
        }

        public AnvilConstructionRecipe(AnvilIngredient input, AnvilOutput[] output) {
            this.input.add(input);
            for (AnvilOutput out : output) this.output.add(out);
            this.setOverlay(OverlayType.RECYCLING);
        }

        public AnvilConstructionRecipe(AnvilIngredient[] input, AnvilOutput[] output) {
            for (AnvilIngredient stack : input) this.input.add(stack);
            for (AnvilOutput out : output) this.output.add(out);
            this.setOverlay(OverlayType.NONE);
        }

        public AnvilConstructionRecipe setTier(int tier) {
            this.tierLower = tier;
            return this;
        }

        public AnvilConstructionRecipe setTierRange(int lower, int upper) {
            this.tierLower = lower;
            this.tierUpper = upper;
            return this;
        }

        public boolean isTierValid(int tier) {
            if (this.tierUpper == -1) return tier >= this.tierLower;
            return tier >= this.tierLower && tier <= this.tierUpper;
        }

        public AnvilConstructionRecipe setOverlay(OverlayType overlay) {
            this.overlay = overlay;
            return this;
        }

        public OverlayType getOverlay() {
            return this.overlay;
        }

        public ItemStack getDisplay() {
            switch (this.overlay) {
                case RECYCLING:
                    for (AnvilIngredient stack : this.input) {
                        if (stack.isItem()) return stack.displayStack();
                    }
                    return this.output.get(0).stack.copy();
                case NONE:
                case CONSTRUCTION:
                case SMITHING:
                default:
                    return this.output.get(0).stack.copy();
            }
        }
    }

    public static class AnvilOutput {
        public ItemStack stack;
        public float chance;

        public AnvilOutput(ItemStack stack) {
            this(stack, 1F);
        }

        public AnvilOutput(ItemStack stack, float chance) {
            this.stack = stack;
            this.chance = chance;
        }
    }

    /** Ordinals are used directly for the texture atlas (18 + 18 * ordinal), as in GUIAnvil. */
    public enum OverlayType {
        NONE,
        CONSTRUCTION,
        RECYCLING,
        SMITHING
    }
}
