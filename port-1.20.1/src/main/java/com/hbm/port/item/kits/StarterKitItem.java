package com.hbm.port.item.kits;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.container.ContainerRegistration;
import com.hbm.port.fluid.container.FluidContainerItem;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.special.ItemStarterKit}: the twenty original
 * {@code ModItems.*_kit} items (nineteen bomb/science kits plus {@code stealth_boy}, which is a
 * kit sharing the same class and right-click path). Every kit consumes one, plays
 * {@code item.unpack} and adds its exact original stacks in the original order; kits with a
 * hazmat set displace worn armour into item entities at eye height first. Metadata items are
 * resolved through the port's flattened ids / fluid-container NBT helpers.
 */
public class StarterKitItem extends Item {
    public enum Kind {
        NUKE_STARTER_KIT("nuke_starter_kit", true, true),
        NUKE_ADVANCED_KIT("nuke_advanced_kit", true, true),
        NUKE_COMMERCIALLY_KIT("nuke_commercially_kit", true, true),
        NUKE_ELECTRIC_KIT("nuke_electric_kit", true, false),
        GADGET_KIT("gadget_kit", true, true),
        BOY_KIT("boy_kit", true, true),
        MAN_KIT("man_kit", true, true),
        MIKE_KIT("mike_kit", true, true),
        TSAR_KIT("tsar_kit", true, true),
        MULTI_KIT("multi_kit", true, false),
        CUSTOM_KIT("custom_kit", false, false),
        FLEIJA_KIT("fleija_kit", true, true),
        PROTOTYPE_KIT("prototype_kit", true, true),
        MISSILE_KIT("missile_kit", true, false),
        EUPHEMIUM_KIT("euphemium_kit", false, false),
        SOLINIUM_KIT("solinium_kit", true, true),
        HAZMAT_KIT("hazmat_kit", false, true),
        HAZMAT_RED_KIT("hazmat_red_kit", false, false),
        HAZMAT_GREY_KIT("hazmat_grey_kit", false, false),
        STEALTH_BOY("stealth_boy", false, false);

        private final String id;
        private final boolean warnEmpty;
        private final boolean warnArmor;

        Kind(String id, boolean warnEmpty, boolean warnArmor) {
            this.id = id;
            this.warnEmpty = warnEmpty;
            this.warnArmor = warnArmor;
        }

        public String id() { return this.id; }
    }

    private final Kind kind;

    public StarterKitItem(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() { return this.kind; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            this.apply(level, player, stack);
            HbmSounds.playAt(player, "item.unpack", 1.0F, 1.0F);
            stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private void apply(Level level, Player player, ItemStack stack) {
        switch (this.kind) {
            case NUKE_STARTER_KIT -> {
                give(player, "ingot_uranium", 32);
                give(player, "powder_yellowcake", 32);
                give(player, "machine_press", 1);
                give(player, "machine_blast_furnace", 1);
                give(player, "machine_gascent", 1);
                give(player, "machine_assembly_machine", 1);
                give(player, "machine_chemical_plant", 1);
                give(player, "machine_industrial_turbine", 2);
                give(player, "radaway", 8);
                give(player, "radx", 2);
                give(player, "stamp_titanium_flat", 3);
                give(player, "ingot_steel", 64);
                give(player, "ingot_lead", 64);
                give(player, "ingot_copper", 64);
                give(player, "gas_mask_m65", 1);
                give(player, "geiger_counter", 1);
                giveHaz(level, player, 1);
            }
            case NUKE_ADVANCED_KIT -> {
                give(player, "powder_yellowcake", 64);
                give(player, "powder_plutonium", 64);
                give(player, "ingot_steel", 64);
                give(player, "ingot_copper", 64);
                give(player, "ingot_tungsten", 64);
                give(player, "ingot_lead", 64);
                give(player, "ingot_polymer", 64);
                give(player, "machine_blast_furnace", 3);
                give(player, "machine_gascent", 3);
                give(player, "machine_centrifuge", 2);
                give(player, "machine_uf6_tank", 2);
                give(player, "machine_puf6_tank", 2);
                give(player, "pile_brick", 64);
                give(player, "pile_brick", 61);
                give(player, "machine_industrial_turbine", 4);
                give(player, "machine_radgen", 1);
                give(player, "machine_rtg", 1);
                give(player, "machine_assembly_machine", 3);
                give(player, "machine_chemical_plant", 2);
                give(player, "machine_fluidtank", 1);
                give(player, "pellet_rtg", 3);
                give(player, "pellet_rtg_weak", 3);
                give(player, "cell_empty", 32);
                give(player, "rod_empty", 32);
                give(player, barrel(HbmFluids.COOLANT), 4);
                give(player, "radaway_strong", 4);
                give(player, "radx", 4);
                give(player, "pill_iodine", 1);
                give(player, "geiger_counter", 1);
                give(player, "survey_scanner", 1);
                give(player, "gas_mask_m65", 1);
                giveHaz(level, player, 2);
            }
            case NUKE_COMMERCIALLY_KIT -> {
                give(player, "pile_brick", 64);
                give(player, "pile_brick", 61);
                give(player, "machine_fluidtank", 8);
                give(player, "billet_pu238be", 40);
                give(player, "ingot_u233", 40);
                give(player, "ingot_uranium_fuel", 32);
                give(player, "ingot_plutonium_fuel", 16);
                give(player, "ingot_mox_fuel", 8);
                give(player, "inf_water_mk2", 1);
                give(player, "inf_water_mk2", 1);
                give(player, "inf_water_mk2", 1);
                give(player, "rod_empty", 64);
                give(player, "rod_dual_empty", 64);
                give(player, "rod_quad_empty", 64);
                give(player, "fluid_tank_lead_empty", 64);
                give(player, "fluid_barrel_empty", 64);
                give(player, "barrel_steel", 16);
                give(player, "plate_iron", 64);
                give(player, new ItemStack(Items.INK_SAC, 64));
                give(player, "radaway_flush", 8);
                give(player, "iv_blood", 8);
                give(player, "pill_iodine", 8);
                give(player, "gas_mask_filter_combo", 3);
                giveHaz(level, player, 2);
            }
            case NUKE_ELECTRIC_KIT -> {
                give(player, "coil_copper", 16);
                give(player, "coil_gold", 8);
                give(player, "coil_tungsten", 8);
                give(player, "motor", 4);
                give(player, "circuit_vacuum_tube", 16);
                give(player, "circuit_capacitor", 16);
                give(player, "circuit_basic", 16);
                give(player, "wiring_red_copper", 1);
                give(player, "magnetron", 5);
                give(player, "piston_selenium", 3);
                give(player, canister(HbmFluids.DIESEL), 16);
                give(player, canister(HbmFluids.BIOFUEL), 16);
                give(player, "battery_potato", 1);
                give(player, "screwdriver", 1);
                give(player, "machine_excavator", 1);
                give(player, "machine_diesel", 2);
                give(player, "red_cable", 64);
                give(player, "red_wire_coated", 16);
                give(player, "red_pylon", 8);
                give(player, "machine_battery_socket", 4);
                give(player, "battery_pack_battery_lead", 4);
                give(player, "machine_converter_he_rf", 1);
                give(player, "machine_converter_rf_he", 1);
            }
            case GADGET_KIT -> {
                give(player, "nuke_gadget", 1);
                give(player, "early_explosive_lenses", 4);
                give(player, "gadget_wireing", 1);
                give(player, "gadget_core", 1);
                giveHaz(level, player, 0);
            }
            case BOY_KIT -> {
                give(player, "nuke_boy", 1);
                give(player, "boy_shielding", 1);
                give(player, "boy_target", 1);
                give(player, "boy_bullet", 1);
                give(player, "boy_propellant", 1);
                give(player, "boy_igniter", 1);
                giveHaz(level, player, 0);
            }
            case MAN_KIT -> {
                give(player, "nuke_man", 1);
                give(player, "early_explosive_lenses", 4);
                give(player, "man_igniter", 1);
                give(player, "man_core", 1);
                giveHaz(level, player, 0);
            }
            case MIKE_KIT -> {
                give(player, "nuke_mike", 1);
                give(player, "explosive_lenses", 4);
                give(player, "man_core", 1);
                give(player, "mike_core", 1);
                give(player, "mike_deut", 1);
                give(player, "mike_cooling_unit", 1);
                giveHaz(level, player, 0);
            }
            case TSAR_KIT -> {
                give(player, "nuke_tsar", 1);
                give(player, "explosive_lenses", 4);
                give(player, "man_core", 1);
                give(player, "tsar_core", 1);
                giveHaz(level, player, 0);
            }
            case MULTI_KIT -> {
                give(player, "bomb_multi", 6);
                give(player, new ItemStack(Items.TNT, 26));
                give(player, new ItemStack(Items.GUNPOWDER, 2));
                give(player, "pellet_cluster", 2);
                give(player, "powder_fire", 2);
                give(player, "powder_poison", 2);
                give(player, "pellet_gas", 2);
            }
            case CUSTOM_KIT -> {
                give(player, "nuke_custom", 1);
                give(player, "custom_tnt", 6);
                give(player, "custom_nuke", 4);
                give(player, "custom_hydro", 2);
                give(player, "custom_amat", 2);
                give(player, "custom_dirty", 3);
                give(player, "custom_schrab", 1);
                give(player, "custom_fall", 1);
            }
            case FLEIJA_KIT -> {
                give(player, "nuke_fleija", 1);
                give(player, "fleija_igniter", 2);
                give(player, "fleija_propellant", 3);
                give(player, "fleija_core", 6);
                giveHaz(level, player, 2);
            }
            case PROTOTYPE_KIT -> {
                give(player, "nuke_prototype", 1);
                give(player, "igniter", 1);
                give(player, "cell_sas3", 4);
                give(player, "rod_quad_uranium", 4);
                give(player, "rod_quad_lead", 4);
                give(player, "rod_quad_np237", 2);
                giveHaz(level, player, 2);
            }
            case MISSILE_KIT -> {
                give(player, "launch_pad", 1);
                give(player, "designator", 1);
                give(player, "designator_range", 1);
                give(player, "designator_manual", 1);
                for (String missile : List.of("missile_generic", "missile_strong", "missile_burst",
                        "missile_incendiary", "missile_incendiary_strong", "missile_inferno",
                        "missile_cluster", "missile_cluster_strong", "missile_rain", "missile_buster",
                        "missile_buster_strong", "missile_drill", "missile_nuclear",
                        "missile_nuclear_cluster", "missile_volcano", "missile_doomsday",
                        "missile_taint", "missile_micro", "missile_bhole", "missile_schrabidium",
                        "missile_emp")) {
                    give(player, missile, 1);
                }
            }
            case EUPHEMIUM_KIT -> {
                for (String piece : List.of("euphemium_helmet", "euphemium_plate", "euphemium_legs",
                        "euphemium_boots", "statue_elb_f")) {
                    give(player, piece, 1);
                }
            }
            case SOLINIUM_KIT -> {
                give(player, "nuke_solinium", 1);
                give(player, "solinium_igniter", 4);
                give(player, "solinium_propellant", 4);
                give(player, "solinium_core", 1);
                giveHaz(level, player, 1);
            }
            case HAZMAT_KIT -> giveHaz(level, player, 0);
            case HAZMAT_RED_KIT -> giveHaz(level, player, 1);
            case HAZMAT_GREY_KIT -> giveHaz(level, player, 2);
            case STEALTH_BOY -> player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY,
                    30 * 20, 1, true, true, true));
        }
    }

    private static void giveHaz(Level level, Player player, int tier) {
        String[] pieces = switch (tier) {
            case 0 -> new String[]{"hazmat_boots", "hazmat_legs", "hazmat_plate", "hazmat_helmet"};
            case 1 -> new String[]{"hazmat_boots_red", "hazmat_legs_red", "hazmat_plate_red", "hazmat_helmet_red"};
            default -> new String[]{"hazmat_boots_grey", "hazmat_legs_grey", "hazmat_plate_grey", "hazmat_helmet_grey"};
        };
        for (int i = 0; i < 4; i++) {
            ItemStack old = player.getInventory().armor.get(i);
            if (!old.isEmpty()) {
                ItemEntity drop = new ItemEntity(level, player.getX(), player.getY() + player.getEyeHeight(),
                        player.getZ(), old.copy());
                level.addFreshEntity(drop);
                player.getInventory().armor.set(i, ItemStack.EMPTY);
            }
            player.getInventory().armor.set(i, new ItemStack(KitRegistration.item(pieces[i])));
        }
    }

    private static ItemStack barrel(HbmFluid fluid) {
        return FluidContainerItem.create(ContainerRegistration.FLUID_BARREL_FULL, fluid);
    }

    private static ItemStack canister(HbmFluid fluid) {
        return FluidContainerItem.create(ContainerRegistration.FLUID_CANISTER_FULL, fluid);
    }

    private static void give(Player player, ItemStack stack) {
        give(player, stack, stack.getCount());
    }

    private static void give(Player player, String id, int count) {
        give(player, new ItemStack(KitRegistration.item(id)), count);
    }

    private static void give(Player player, ItemStack stack, int count) {
        if (stack.isEmpty()) return;
        stack.setCount(count);
        player.getInventory().add(stack);
        if (!stack.isEmpty()) player.drop(stack, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        if (this.kind.warnEmpty) tooltip.add(Component.literal("Please empty inventory before opening!"));
        if (this.kind.warnArmor) tooltip.add(Component.literal("Armor will be displaced by hazmat suit."));
    }
}
