package com.hbm.port.machine.ammopress;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code AmmoPressRecipes}.
 *
 * <p>The original table has 92 entries; all 92 are ported. The 79 entries skipped by the earlier
 * ammo press slice are restored now that the casing, secret round, CT round and flare/40mm/10ga
 * items exist. Six of the 92 rows use an original fluid-dictionary ingredient ({@code diesel},
 * {@code gas} or {@code balefire}, 1000 mB): those are matched against the port's universal
 * {@code fluid_tank_full} item carrying the original {@code Fluid} NBT id
 * ({@code Data/forge:partial_nbt}-style matching), and the remaining item ids are matched by
 * item. The earlier note counting only three fluid rows missed the {@code G40_INC} and two
 * {@code ROCKET_INC} rows that also required diesel; the corrected count is recorded in
 * {@code merge/weapons1/NOTES.md}.</p>
 *
 * <p>Original ore-dictionary ingredients are expanded to the concrete port items that belonged to
 * the same dictionary: {@code ANY_PLASTIC.ingot()} is polymer or bakelite, {@code ANY_SMOKELESS.dust()}
 * is ballistite or cordite and {@code ANY_HIGHEXPLOSIVE.ingot()} is {@code ball_tnt} or
 * {@code ball_tatb}. Matching is by item (plus the optional fluid NBT) only, exactly like
 * {@code AStack.matchesRecipe(stack, false)}, and the ingredient count is only consumed, never
 * used to reject a partial stack — the original {@code hasIngredients} did the same.</p>
 */
public final class AmmoPressRecipes {
    public static final int INPUT_SLOTS = 9;

    /**
     * One press slot: any of the item ids, plus the original required count. Fluid-dictionary
     * ingredients ({@code Fluids.X.getDict(1000)}) are matched by the universal 1000 mB tank item
     * carrying the original {@code Fluid} NBT id.
     */
    public record Ingredient(int count, String nbtKey, int nbtValue, String... ids) {
        public Ingredient(int count, String... ids) {
            this(count, null, 0, ids);
        }

        private static Item resolve(String id) {
            ResourceLocation key = id.indexOf(':') >= 0 ? new ResourceLocation(id) : new ResourceLocation("hbm", id);
            return ForgeRegistries.ITEMS.getValue(key);
        }

        public boolean matches(ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (this.nbtKey != null && (stack.getTag() == null || stack.getTag().getInt(this.nbtKey) != this.nbtValue)) {
                return false;
            }
            for (String id : ids) {
                Item item = resolve(id);
                if (item != null && item != net.minecraft.world.item.Items.AIR && stack.is(item)) return true;
            }
            return false;
        }

        public ItemStack display() {
            for (String id : ids) {
                Item item = resolve(id);
                if (item != null && item != net.minecraft.world.item.Items.AIR) {
                    ItemStack stack = new ItemStack(item, Math.max(1, count));
                    if (this.nbtKey != null) stack.getOrCreateTag().putInt(this.nbtKey, this.nbtValue);
                    return stack;
                }
            }
            return ItemStack.EMPTY;
        }
    }

    /** One recipe: the output item id and count, and the nine original input slots. */
    public record Recipe(String output, int outputCount, Ingredient[] input) {
        public Ingredient ingredient(int slot) {
            return slot < 0 || slot >= INPUT_SLOTS ? null : input[slot];
        }
    }

    private static final List<Recipe> RECIPES = List.of(
            /* 1: M357_BP */
            recipe("ammo_m357_bp", 16,
                    null, ing(2, "ingot_lead"), null,
                    null, ing(1, "minecraft:gunpowder"), null,
                    null, ing(1, "casing_small"), null),
            /* 2: M357_SP */
            recipe("ammo_m357_sp", 8,
                    null, ing(1, "ingot_lead"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small"), null),
            /* 3: M357_FMJ */
            recipe("ammo_m357_fmj", 8,
                    null, ing(1, "ingot_steel"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small"), null),
            /* 4: M357_JHP */
            recipe("ammo_m357_jhp", 8,
                    ing(1, "ingot_polymer", "ingot_bakelite"), ing(1, "ingot_copper"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small"), null),
            /* 5: M357_AP */
            recipe("ammo_m357_ap", 8,
                    null, ing(1, "ingot_weaponsteel"), null,
                    null, ing(2, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small_steel"), null),
            /* 6: M357_EXPRESS */
            recipe("ammo_m357_express", 8,
                    null, ing(1, "ingot_steel"), null,
                    null, ing(3, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small"), null),
            /* 7: M44_BP */
            recipe("ammo_m44_bp", 12,
                    null, ing(2, "ingot_lead"), null,
                    null, ing(1, "minecraft:gunpowder"), null,
                    null, ing(1, "casing_small"), null),
            /* 8: M44_SP */
            recipe("ammo_m44_sp", 6,
                    null, ing(1, "ingot_lead"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small"), null),
            /* 9: M44_FMJ */
            recipe("ammo_m44_fmj", 6,
                    null, ing(1, "ingot_steel"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small"), null),
            /* 10: M44_JHP */
            recipe("ammo_m44_jhp", 6,
                    ing(1, "ingot_polymer", "ingot_bakelite"), ing(1, "ingot_copper"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small"), null),
            /* 11: M44_AP */
            recipe("ammo_m44_ap", 6,
                    null, ing(1, "ingot_weaponsteel"), null,
                    null, ing(2, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small_steel"), null),
            /* 12: M44_EXPRESS */
            recipe("ammo_m44_express", 6,
                    null, ing(1, "ingot_steel"), null,
                    null, ing(3, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small"), null),
            /* 13: P22_SP */
            recipe("ammo_p22_sp", 24,
                    null, ing(1, "ingot_lead"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small"), null),
            /* 14: P22_FMJ */
            recipe("ammo_p22_fmj", 24,
                    null, ing(1, "ingot_steel"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small"), null),
            /* 15: P22_JHP */
            recipe("ammo_p22_jhp", 24,
                    ing(1, "ingot_polymer", "ingot_bakelite"), ing(1, "ingot_copper"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small"), null),
            /* 16: P22_AP */
            recipe("ammo_p22_ap", 24,
                    null, ing(1, "ingot_weaponsteel"), null,
                    null, ing(2, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small_steel"), null),
            /* 17: P9_SP */
            recipe("ammo_p9_sp", 12,
                    null, ing(1, "ingot_lead"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small"), null),
            /* 18: P9_FMJ */
            recipe("ammo_p9_fmj", 12,
                    null, ing(1, "ingot_steel"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small"), null),
            /* 19: P9_JHP */
            recipe("ammo_p9_jhp", 12,
                    ing(1, "ingot_polymer", "ingot_bakelite"), ing(1, "ingot_copper"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small"), null),
            /* 20: P9_AP */
            recipe("ammo_p9_ap", 12,
                    null, ing(1, "ingot_weaponsteel"), null,
                    null, ing(2, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small_steel"), null),
            /* 21: P45_SP */
            recipe("ammo_p45_sp", 8,
                    null, ing(1, "ingot_lead"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small"), null),
            /* 22: P45_FMJ */
            recipe("ammo_p45_fmj", 8,
                    null, ing(1, "ingot_steel"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small"), null),
            /* 23: P45_JHP */
            recipe("ammo_p45_jhp", 8,
                    ing(1, "ingot_polymer", "ingot_bakelite"), ing(1, "ingot_copper"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small"), null),
            /* 24: P45_AP */
            recipe("ammo_p45_ap", 8,
                    null, ing(1, "ingot_weaponsteel"), null,
                    null, ing(2, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small_steel"), null),
            /* 25: P45_DU */
            recipe("ammo_p45_du", 8,
                    null, ing(1, "ingot_u238"), null,
                    null, ing(2, "ballistite", "cordite"), null,
                    null, ing(1, "casing_small_steel"), null),
            /* 26: R556_SP */
            recipe("ammo_r556_sp", 16,
                    null, ing(2, "ingot_lead"), null,
                    null, ing(2, "ballistite", "cordite"), null,
                    null, ing(2, "casing_small"), null),
            /* 27: R556_FMJ */
            recipe("ammo_r556_fmj", 16,
                    null, ing(2, "ingot_steel"), null,
                    null, ing(2, "ballistite", "cordite"), null,
                    null, ing(2, "casing_small"), null),
            /* 28: R556_JHP */
            recipe("ammo_r556_jhp", 16,
                    ing(1, "ingot_polymer", "ingot_bakelite"), ing(2, "ingot_copper"), null,
                    null, ing(2, "ballistite", "cordite"), null,
                    null, ing(2, "casing_small"), null),
            /* 29: R556_AP */
            recipe("ammo_r556_ap", 16,
                    null, ing(2, "ingot_weaponsteel"), null,
                    null, ing(4, "ballistite", "cordite"), null,
                    null, ing(2, "casing_small_steel"), null),
            /* 30: R762_SP */
            recipe("ammo_r762_sp", 12,
                    null, ing(2, "ingot_lead"), null,
                    null, ing(2, "ballistite", "cordite"), null,
                    null, ing(2, "casing_small"), null),
            /* 31: R762_FMJ */
            recipe("ammo_r762_fmj", 12,
                    null, ing(2, "ingot_steel"), null,
                    null, ing(2, "ballistite", "cordite"), null,
                    null, ing(2, "casing_small"), null),
            /* 32: R762_JHP */
            recipe("ammo_r762_jhp", 12,
                    ing(1, "ingot_polymer", "ingot_bakelite"), ing(2, "ingot_copper"), null,
                    null, ing(2, "ballistite", "cordite"), null,
                    null, ing(2, "casing_small"), null),
            /* 33: R762_AP */
            recipe("ammo_r762_ap", 12,
                    null, ing(2, "ingot_weaponsteel"), null,
                    null, ing(4, "ballistite", "cordite"), null,
                    null, ing(2, "casing_small_steel"), null),
            /* 34: R762_DU */
            recipe("ammo_r762_du", 12,
                    null, ing(2, "ingot_u238"), null,
                    null, ing(4, "ballistite", "cordite"), null,
                    null, ing(2, "casing_small_steel"), null),
            /* 35: R762_HE */
            recipe("ammo_r762_he", 12,
                    ing(1, "ball_tnt", "ball_tatb"), ing(1, "ingot_ferrouranium"), null,
                    null, ing(4, "ballistite", "cordite"), null,
                    null, ing(2, "casing_small_steel"), null),
            /* 36: BMG50_SP */
            recipe("ammo_bmg50_sp", 12,
                    null, ing(2, "ingot_lead"), null,
                    null, ing(3, "ballistite", "cordite"), null,
                    null, ing(1, "casing_large"), null),
            /* 37: BMG50_FMJ */
            recipe("ammo_bmg50_fmj", 12,
                    null, ing(2, "ingot_steel"), null,
                    null, ing(3, "ballistite", "cordite"), null,
                    null, ing(1, "casing_large"), null),
            /* 38: BMG50_JHP */
            recipe("ammo_bmg50_jhp", 12,
                    ing(1, "ingot_polymer", "ingot_bakelite"), ing(2, "ingot_copper"), null,
                    null, ing(3, "ballistite", "cordite"), null,
                    null, ing(1, "casing_large"), null),
            /* 39: BMG50_AP */
            recipe("ammo_bmg50_ap", 12,
                    null, ing(2, "ingot_weaponsteel"), null,
                    null, ing(6, "ballistite", "cordite"), null,
                    null, ing(1, "casing_large_steel"), null),
            /* 40: BMG50_DU */
            recipe("ammo_bmg50_du", 12,
                    null, ing(2, "ingot_u238"), null,
                    null, ing(6, "ballistite", "cordite"), null,
                    null, ing(1, "casing_large_steel"), null),
            /* 41: BMG50_HE */
            recipe("ammo_bmg50_he", 12,
                    ing(1, "ball_tnt", "ball_tatb"), ing(1, "ingot_ferrouranium"), null,
                    null, ing(6, "ballistite", "cordite"), null,
                    null, ing(1, "casing_large_steel"), null),
            /* 42: G12_BP */
            recipe("ammo_g12_bp", 6,
                    null, ing(6, "nugget_lead"), null,
                    null, ing(1, "minecraft:gunpowder"), null,
                    null, ing(1, "casing_shotshell"), null),
            /* 43: G12_BP_MAGNUM */
            recipe("ammo_g12_bp_magnum", 6,
                    null, ing(8, "nugget_lead"), null,
                    null, ing(1, "minecraft:gunpowder"), null,
                    null, ing(1, "casing_shotshell"), null),
            /* 44: G12_BP_SLUG */
            recipe("ammo_g12_bp_slug", 6,
                    null, ing(1, "ingot_lead"), null,
                    null, ing(1, "minecraft:gunpowder"), null,
                    null, ing(1, "casing_shotshell"), null),
            /* 45: G12 */
            recipe("ammo_g12", 6,
                    null, ing(6, "nugget_lead"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_buckshot"), null),
            /* 46: G12_SLUG */
            recipe("ammo_g12_slug", 6,
                    null, ing(1, "ingot_lead"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_buckshot"), null),
            /* 47: G12_FLECHETTE */
            recipe("ammo_g12_flechette", 6,
                    null, ing(12, "bolt_lead"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_buckshot"), null),
            /* 48: G12_MAGNUM */
            recipe("ammo_g12_magnum", 6,
                    null, ing(8, "nugget_lead"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_buckshot_advanced"), null),
            /* 49: G12_EXPLOSIVE */
            recipe("ammo_g12_explosive", 6,
                    null, ing(1, "ball_tnt", "ball_tatb"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_buckshot_advanced"), null),
            /* 50: G12_PHOSPHORUS */
            recipe("ammo_g12_phosphorus", 6,
                    null, ing(1, "ingot_phosphorus"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_buckshot_advanced"), null),
            /* 51: G12_ANTHRAX */
            recipe("ammo_g12_anthrax", 6,
                    null, ing(1, "bacteria_anthrax_mutated"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_buckshot_advanced"), null),
            /* 52: G10 */
            recipe("ammo_g10", 4,
                    null, ing(8, "nugget_lead"), null,
                    null, ing(2, "ballistite", "cordite"), null,
                    null, ing(1, "casing_buckshot_advanced"), null),
            /* 53: G10_SHRAPNEL */
            recipe("ammo_g10_shrapnel", 4,
                    ing(1, "ingot_polymer", "ingot_bakelite"), ing(8, "nugget_lead"), null,
                    null, ing(2, "ballistite", "cordite"), null,
                    null, ing(1, "casing_buckshot_advanced"), null),
            /* 54: G10_DU */
            recipe("ammo_g10_du", 4,
                    null, ing(1, "ingot_u238"), null,
                    null, ing(2, "ballistite", "cordite"), null,
                    null, ing(1, "casing_buckshot_advanced"), null),
            /* 55: G10_SLUG */
            recipe("ammo_g10_slug", 4,
                    null, ing(1, "ingot_lead"), null,
                    null, ing(2, "ballistite", "cordite"), null,
                    null, ing(1, "casing_buckshot_advanced"), null),
            /* 56: G10_EXPLOSIVE */
            recipe("ammo_g10_explosive", 4,
                    ing(1, "ball_tnt", "ball_tatb"), ing(1, "ingot_ferrouranium"), null,
                    null, ing(2, "ballistite", "cordite"), null,
                    null, ing(1, "casing_buckshot_advanced"), null),
            /* 57: G26_FLARE */
            recipe("ammo_g26_flare", 4,
                    null, ing(1, "powder_fire"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_large"), null),
            /* 58: G40_HE */
            recipe("ammo_g40_he", 4,
                    null, ing(1, "ball_dynamite"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_large"), null),
            /* 59: G40_HEAT */
            recipe("ammo_g40_heat", 4,
                    ing(1, "plate_copper"), ing(1, "ball_tnt", "ball_tatb"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_large"), null),
            /* 60: G40_DEMO */
            recipe("ammo_g40_demo", 4,
                    null, ing(2, "ball_tnt", "ball_tatb"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_large"), null),
            /* 61: G40_INC */
            recipe("ammo_g40_inc", 4,
                    fluidIng(1, HbmFluids.DIESEL, "fluid_tank_full"), ing(1, "ball_dynamite"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_large"), null),
            /* 62: G40_PHOSPHORUS */
            recipe("ammo_g40_phosphorus", 4,
                    ing(1, "ingot_phosphorus"), ing(1, "ball_tnt", "ball_tatb"), null,
                    null, ing(1, "ballistite", "cordite"), null,
                    null, ing(1, "casing_large"), null),
            /* 63: ROCKET_HE */
            recipe("ammo_rocket_he", 2,
                    null, ing(1, "ball_dynamite"), null,
                    null, ing(1, "casing_large"), null,
                    null, ing(3, "ballistite", "cordite"), null),
            /* 64: ROCKET_HE */
            recipe("ammo_rocket_he", 2,
                    null, ing(1, "ball_dynamite"), null,
                    null, ing(1, "casing_large"), null,
                    null, ing(1, "rocket_fuel"), null),
            /* 65: ROCKET_HEAT */
            recipe("ammo_rocket_heat", 2,
                    ing(1, "plate_copper"), ing(1, "ball_tnt", "ball_tatb"), null,
                    null, ing(1, "casing_large"), null,
                    null, ing(3, "ballistite", "cordite"), null),
            /* 66: ROCKET_HEAT */
            recipe("ammo_rocket_heat", 2,
                    ing(1, "plate_copper"), ing(1, "ball_tnt", "ball_tatb"), null,
                    null, ing(1, "casing_large"), null,
                    null, ing(1, "rocket_fuel"), null),
            /* 67: ROCKET_DEMO */
            recipe("ammo_rocket_demo", 2,
                    null, ing(2, "ball_tnt", "ball_tatb"), null,
                    null, ing(1, "casing_large"), null,
                    null, ing(3, "ballistite", "cordite"), null),
            /* 68: ROCKET_DEMO */
            recipe("ammo_rocket_demo", 2,
                    null, ing(2, "ball_tnt", "ball_tatb"), null,
                    null, ing(1, "casing_large"), null,
                    null, ing(1, "rocket_fuel"), null),
            /* 69: ROCKET_INC */
            recipe("ammo_rocket_inc", 2,
                    fluidIng(1, HbmFluids.DIESEL, "fluid_tank_full"), ing(1, "ball_dynamite"), null,
                    null, ing(1, "casing_large"), null,
                    null, ing(3, "ballistite", "cordite"), null),
            /* 70: ROCKET_INC */
            recipe("ammo_rocket_inc", 2,
                    fluidIng(1, HbmFluids.DIESEL, "fluid_tank_full"), ing(1, "ball_dynamite"), null,
                    null, ing(1, "casing_large"), null,
                    null, ing(1, "rocket_fuel"), null),
            /* 71: ROCKET_PHOSPHORUS */
            recipe("ammo_rocket_phosphorus", 2,
                    ing(1, "ingot_phosphorus"), ing(1, "ball_tnt", "ball_tatb"), null,
                    null, ing(1, "casing_large"), null,
                    null, ing(3, "ballistite", "cordite"), null),
            /* 72: ROCKET_PHOSPHORUS */
            recipe("ammo_rocket_phosphorus", 2,
                    ing(1, "ingot_phosphorus"), ing(1, "ball_tnt", "ball_tatb"), null,
                    null, ing(1, "casing_large"), null,
                    null, ing(1, "rocket_fuel"), null),
            /* 73: ROCKET_MICRO */
            recipe("ammo_rocket_micro", 9,
                    null, ing(1, "ball_dynamite"), null,
                    null, ing(1, "casing_large"), null,
                    null, ing(2, "ballistite", "cordite"), null),
            /* 74: FLAME_DIESEL */
            recipe("ammo_flame_diesel", 1,
                    null, ing(1, "plate_steel"), null,
                    null, fluidIng(1, HbmFluids.DIESEL, "fluid_tank_full"), null,
                    null, ing(1, "plate_steel"), null),
            /* 75: FLAME_NAPALM */
            recipe("ammo_flame_napalm", 1,
                    null, ing(1, "plate_steel"), null,
                    null, ing(1, "canister_napalm"), null,
                    null, ing(1, "plate_steel"), null),
            /* 76: FLAME_GAS */
            recipe("ammo_flame_gas", 1,
                    null, ing(1, "plate_steel"), null,
                    null, fluidIng(1, HbmFluids.GAS, "fluid_tank_full"), null,
                    null, ing(1, "plate_steel"), null),
            /* 77: FLAME_BALEFIRE */
            recipe("ammo_flame_balefire", 1,
                    null, ing(1, "plate_steel"), null,
                    null, fluidIng(1, HbmFluids.BALEFIRE, "fluid_tank_full"), null,
                    null, ing(1, "plate_steel"), null),
            /* 78: CAPACITOR */
            recipe("ammo_capacitor", 4,
                    null, ing(1, "ingot_polymer", "ingot_bakelite"), null,
                    null, ing(4, "billet_silicon"), null,
                    null, ing(1, "ingot_polymer", "ingot_bakelite"), null),
            /* 79: CAPACITOR_OVERCHARGE */
            recipe("ammo_capacitor_overcharge", 4,
                    null, ing(1, "ingot_polymer", "ingot_bakelite"), null,
                    null, ing(6, "billet_silicon"), null,
                    null, ing(1, "ingot_polymer", "ingot_bakelite"), null),
            /* 80: CAPACITOR_IR */
            recipe("ammo_capacitor_ir", 4,
                    null, ing(1, "ingot_polymer", "ingot_bakelite"), null,
                    null, ing(1, "ingot_niobium"), null,
                    null, ing(1, "ingot_polymer", "ingot_bakelite"), null),
            /* 81: TAU_URANIUM */
            recipe("ammo_tau_uranium", 16,
                    null, ing(1, "plate_lead"), null,
                    null, ing(1, "ingot_u238"), null,
                    null, ing(1, "plate_lead"), null),
            /* 82: COIL_TUNGSTEN */
            recipe("ammo_coil_tungsten", 4,
                    null, null, null,
                    null, ing(1, "ingot_tungsten"), null,
                    null, null, null),
            /* 83: COIL_FERROURANIUM */
            recipe("ammo_coil_ferrouranium", 4,
                    null, null, null,
                    null, ing(1, "ingot_ferrouranium"), null,
                    null, null, null),
            /* 84: NUKE_STANDARD */
            recipe("ammo_nuke_standard", 1,
                    null, ing(1, "nugget_pu239"), null,
                    null, ing(1, "assembly_nuke"), null,
                    null, null, null),
            /* 85: NUKE_DEMO */
            recipe("ammo_nuke_demo", 1,
                    null, ing(2, "nugget_pu239"), null,
                    null, ing(1, "assembly_nuke"), null,
                    null, null, null),
            /* 86: NUKE_HIGH */
            recipe("ammo_nuke_high", 1,
                    null, ing(4, "nugget_pu239"), null,
                    null, ing(1, "assembly_nuke"), null,
                    null, null, null),
            /* 87: NUKE_TOTS */
            recipe("ammo_nuke_tots", 1,
                    null, ing(2, "nugget_pu239"), null,
                    null, ing(2, "ball_tatb"), null,
                    null, ing(4, "plate_steel"), null),
            /* 88: NUKE_HIVE */
            recipe("ammo_nuke_hive", 1,
                    null, ing(8, "ball_tnt", "ball_tatb"), null,
                    null, ing(2, "casing_large_steel"), null,
                    null, ing(4, "plate_steel"), null),
            /* 89: NUKE_BALEFIRE */
            recipe("ammo_nuke_balefire", 1,
                    null, ing(1, "egg_balefire_shard"), null,
                    null, ing(1, "assembly_nuke"), null,
                    null, null, null),
            /* 90: CT_HOOK */
            recipe("ammo_ct_hook", 16,
                    null, ing(1, "ingot_steel"), null,
                    null, ing(1, "pipes_steel"), null,
                    null, ing(1, "ballistite", "cordite"), null),
            /* 91: CT_MORTAR */
            recipe("ammo_ct_mortar", 4,
                    null, ing(4, "ball_tnt", "ball_tatb"), null,
                    null, ing(1, "pipes_steel"), null,
                    null, ing(1, "ballistite", "cordite"), null),
            /* 92: DGK */
            recipe("ammo_dgk", 1,
                    null, ing(5, "ingot_steel"), null,
                    null, ing(5, "ballistite", "cordite"), null,
                    null, ing(5, "plate_gunmetal"), null)
    );

    private AmmoPressRecipes() { }

    private static Ingredient ing(int count, String... ids) {
        return new Ingredient(count, ids);
    }

    private static Ingredient fluidIng(int count, HbmFluid fluid, String... ids) {
        return new Ingredient(count, "Fluid", fluid.getId(), ids);
    }

    private static Recipe recipe(String output, int outputCount, Ingredient... input) {
        if (input.length != INPUT_SLOTS) throw new IllegalArgumentException("Ammo press recipe " + output + " needs 9 slots");
        return new Recipe(output, outputCount, input);
    }

    public static List<Recipe> recipes() { return RECIPES; }

    public static int recipeCount() { return RECIPES.size(); }

    public static Recipe get(int index) {
        return index < 0 || index >= RECIPES.size() ? null : RECIPES.get(index);
    }

    public static int indexOf(String outputId) {
        for (int i = 0; i < RECIPES.size(); i++) if (RECIPES.get(i).output().equals(outputId)) return i;
        return -1;
    }

    public static ItemStack output(Recipe recipe) {
        if (recipe == null) return ItemStack.EMPTY;
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", recipe.output()));
        return item == null ? ItemStack.EMPTY : new ItemStack(item, recipe.outputCount());
    }

    public static boolean matches(Recipe recipe, int slot, ItemStack stack) {
        Ingredient ingredient = recipe == null ? null : recipe.ingredient(slot);
        return ingredient != null && ingredient.matches(stack);
    }

    /** Original {@code hasIngredients}: empty slots must stay empty, filled slots only match the item. */
    public static boolean hasIngredients(Recipe recipe, Container container) {
        if (recipe == null) return false;
        for (int i = 0; i < INPUT_SLOTS; i++) {
            Ingredient ingredient = recipe.input()[i];
            ItemStack stack = container.getItem(i);
            if (ingredient == null) {
                if (!stack.isEmpty()) return false;
            } else if (!ingredient.matches(stack)) {
                return false;
            }
        }
        return true;
    }

    /** Original {@code produceAmmo} decrement loop; {@code shrink} clamps exactly like {@code decrStackSize}. */
    public static void consume(Recipe recipe, Container container) {
        if (recipe == null) return;
        for (int i = 0; i < INPUT_SLOTS; i++) {
            Ingredient ingredient = recipe.input()[i];
            if (ingredient == null) continue;
            ItemStack stack = container.getItem(i);
            stack.shrink(ingredient.count());
            if (stack.isEmpty()) container.setItem(i, ItemStack.EMPTY);
        }
        container.setChanged();
    }

    public static ItemStack displayIngredient(Recipe recipe, int slot) {
        Ingredient ingredient = recipe == null ? null : recipe.ingredient(slot);
        return ingredient == null ? ItemStack.EMPTY : ingredient.display();
    }
}
