package com.hbm.port.radiation;

import com.hbm.port.HbmPort;
import com.hbm.port.config.HbmConfig;
import com.hbm.port.item.leftovers.LeftoversRegistration;
import com.hbm.port.radiation.source.HazardRegistry;
import java.util.List;
import com.hbm.port.block.gases.GasExposure;
import com.hbm.port.block.gases.GasProtection;
import com.hbm.port.block.rad2.Digamma;
import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import net.minecraft.ChatFormatting;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The part of {@code HazardSystem} that touches the holder: {@code updatePlayerInventory} ran every player tick and
 * {@code HazardTypeRadiation} / {@code HazardTypeHot} acted on every stack in the main inventory and the armor slots.
 *
 * <p>Radiation is {@code level * count / 20} per tick through the normal contamination path (armor still applies). The
 * reacher cuts it to {@code squirt(x)} ({@code x / 49} in 528 mode) and, outside 528, also stops hot items from
 * setting the holder on fire. Hot items ignite a dry holder for {@code ceil(level)} seconds.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ItemHazards {
    private ItemHazards() { }

    /** {@code HazardRegistry} HOT entries that map onto port ids. */
    public static float hot(ItemStack stack) {
        if (HbmConfig.disableHot()) return 0F;
        if (stack.getItem() instanceof com.hbm.port.machine.rbmk.RbmkFuelRodItem rod) return rod.hot(stack);
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (key == null || !HbmPort.MOD_ID.equals(key.getNamespace())) return 0F;
        String path = key.getPath();
        if (path.startsWith("pwr_fuel_hot_")) return 5F;
        return switch (path) {
            case "debris_graphite", "debris_fuel" -> 5F;
            case "billet_flashlead" -> 7F;
            case "billet_au198" -> 2.5F;
            case "billet_co60" -> 0.5F;
            case "billet_pb209" -> 3.5F;
            case "billet_polonium" -> 1.5F;
            case "billet_pu238" -> 1.5F;
            case "billet_sr90" -> 0.5F;
            case "nugget_au198" -> 0.5F;
            case "nugget_co60" -> 0.1F;
            case "nugget_pb209" -> 0.7F;
            case "nugget_polonium" -> 0.3F;
            case "nugget_pu238" -> 0.3F;
            case "nugget_sr90" -> 0.1F;
            case "crystal_phosphorus" -> 20F;
            // Powder hazards from OreDictManager: the HOT level is multiplied by the dust
            // shape factor (3 for dust, 0.3 for dustSmall), like every other hazard entry.
            case "powder_caesium" -> 3F;
            case "powder_at209" -> 60F;
            case "powder_au198" -> 15F;
            case "powder_co60" -> 3F;
            case "powder_cs137" -> 9F;
            case "powder_cs137_tiny" -> 0.9F;
            case "powder_i131" -> 3F;
            case "powder_i131_tiny" -> 0.3F;
            case "powder_polonium" -> 9F;
            case "powder_sr90" -> 3F;
            case "powder_sr90_tiny" -> 0.3F;
            case "powder_strontium" -> 3F;
            case "powder_xe135" -> 30F;
            case "powder_xe135_tiny" -> 3F;
            default -> 0F;
        };
    }


    /** The non-radiation, non-hot {@code HazardRegistry} entries that map onto port ids. */
    public enum Kind { ASBESTOS, COAL, BLINDING, DIGAMMA, HYDROACTIVE, EXPLOSIVE }

    private static final java.util.Map<String, java.util.Map<Kind, Float>> TABLE = new java.util.HashMap<>();

    private static void put(String id, Kind kind, float level) {
        TABLE.computeIfAbsent(id, k -> new java.util.EnumMap<>(Kind.class)).put(kind, level);
    }

    static {
        // ItemHazards levels: powder = 3, powder_tiny = 0.3, crystal = 10, ingot = 1, nugget = 0.1, billet = 0.5, block = 10.
        put("minecraft:gunpowder", Kind.EXPLOSIVE, 1F);
        put("minecraft:tnt", Kind.EXPLOSIVE, 4F);
        put("minecraft:pumpkin_pie", Kind.EXPLOSIVE, 1F);
        put("ball_dynamite", Kind.EXPLOSIVE, 2F);
        put("stick_dynamite", Kind.EXPLOSIVE, 1F);
        put("stick_tnt", Kind.EXPLOSIVE, 1.5F);
        put("stick_semtex", Kind.EXPLOSIVE, 2.5F);
        put("stick_c4", Kind.EXPLOSIVE, 2.5F);
        put("cordite", Kind.EXPLOSIVE, 2F);
        put("ballistite", Kind.EXPLOSIVE, 1F);
        put("boy_propellant", Kind.EXPLOSIVE, 2F);
        put("fleija_propellant", Kind.EXPLOSIVE, 8F);
        put("solinium_propellant", Kind.EXPLOSIVE, 10F);
        put("powder_coal", Kind.COAL, 3F);
        put("powder_lignite", Kind.COAL, 3F);
        put("powder_coal_tiny", Kind.COAL, 0.3F);
        put("powder_lignite_tiny", Kind.COAL, 0.3F);
        // OreDictManager.ASBESTOS: ingot/ore = 1, dust = 3, block = 10.
        put("ingot_asbestos", Kind.ASBESTOS, 1F);
        put("powder_asbestos", Kind.ASBESTOS, 3F);
        put("block_asbestos", Kind.ASBESTOS, 10F);
        put("ore_asbestos", Kind.ASBESTOS, 1F);
        put("ore_gneiss_asbestos", Kind.ASBESTOS, 1F);
        put("ore_basalt_asbestos", Kind.ASBESTOS, 1F);
        put("stone_resource_asbestos", Kind.ASBESTOS, 1F);
        put("tile_lab_broken", Kind.ASBESTOS, 1F);
        put("powder_coltan_ore", Kind.ASBESTOS, 3F);
        // OreDictManager: these four materials carry blinding(50), scaled by item shape.
        // Refined crystals have their own radiation-only entries in HazardRegistry.
        for (String material : List.of("schrabidium", "solinium")) {
            put("nugget_" + material, Kind.BLINDING, 5F);
            put("billet_" + material, Kind.BLINDING, 25F);
            put("ingot_" + material, Kind.BLINDING, 50F);
            put("block_" + material, Kind.BLINDING, 500F);
        }
        put("powder_schrabidium", Kind.BLINDING, 150F);
        put("plate_schrabidium", Kind.BLINDING, 50F);
        put("ingot_schrabidate", Kind.BLINDING, 50F);
        put("powder_schrabidate", Kind.BLINDING, 150F);
        put("block_schrabidate", Kind.BLINDING, 500F);
        put("ingot_schraranium", Kind.BLINDING, 50F);
        put("block_schraranium", Kind.BLINDING, 500F);
        for (String ore : List.of("ore_schrabidium", "ore_nether_schrabidium", "ore_gneiss_schrabidium",
                "ore_sellafield_schrabidium")) {
            put(ore, Kind.BLINDING, 50F);
        }
        put("cell_sas3", Kind.BLINDING, 60F);
        put("rod_zirnox_les_fuel_depleted", Kind.BLINDING, 20F);
        put("nugget_schrabidium_fuel", Kind.BLINDING, 0.5F);
        put("billet_schrabidium_fuel", Kind.BLINDING, 2.5F);
        put("ingot_schrabidium_fuel", Kind.BLINDING, 5F);
        put("block_schrabidium_fuel", Kind.BLINDING, 50F);
        put("fleija_propellant", Kind.BLINDING, 50F);
        put("solinium_core", Kind.BLINDING, 45F);
        put("powder_caesium", Kind.HYDROACTIVE, 1F);
        // OreDictManager hydro(1) on LI, NA, SR and SR90, hydro(3) on CS137, scaled by the
        // dust shape factor (3 for dust, 0.3 for dustSmall).
        put("powder_lithium", Kind.HYDROACTIVE, 3F);
        put("powder_lithium_tiny", Kind.HYDROACTIVE, 0.3F);
        put("powder_sodium", Kind.HYDROACTIVE, 3F);
        put("powder_strontium", Kind.HYDROACTIVE, 3F);
        put("powder_sr90", Kind.HYDROACTIVE, 3F);
        put("powder_sr90_tiny", Kind.HYDROACTIVE, 0.3F);
        put("powder_cs137", Kind.HYDROACTIVE, 9F);
        put("powder_cs137_tiny", Kind.HYDROACTIVE, 0.9F);
        // LI/NA hydro(1) on the other item shapes: ingot = 1, block = 10, ore = 1.
        put("lithium", Kind.HYDROACTIVE, 1F);
        put("block_lithium", Kind.HYDROACTIVE, 10F);
        put("ore_gneiss_lithium", Kind.HYDROACTIVE, 1F);
        put("crystal_lithium", Kind.HYDROACTIVE, 10F);
        // Billet hazards from the material entries (shape factor 0.5).
        put("billet_pb209", Kind.BLINDING, 25F);
        put("billet_schrabidium", Kind.BLINDING, 25F);
        put("billet_schrabidium_fuel", Kind.BLINDING, 2.5F);
        put("billet_solinium", Kind.BLINDING, 25F);
        put("billet_sr90", Kind.HYDROACTIVE, 0.5F);
        // Nugget hazards from the material entries (shape factor 0.1).
        put("nugget_pb209", Kind.BLINDING, 5F);
        put("nugget_schrabidium", Kind.BLINDING, 5F);
        put("nugget_schrabidium_fuel", Kind.BLINDING, 0.5F);
        put("nugget_solinium", Kind.BLINDING, 5F);
        put("nugget_sr90", Kind.HYDROACTIVE, 0.1F);
        put("nuke_fstbmb", Kind.DIGAMMA, 0.01F);
        put("holotape_damaged", Kind.DIGAMMA, 1_000F);
        put("rbmk_fuel_drx", Kind.DIGAMMA, 1F / 3F);
    }

    /** Level of one of the extra hazards on a stack (0 when it has none). */
    public static float level(ItemStack stack, Kind kind) {
        // RBMK pellets keep their digamma in the pellet type, like their radiation.
        if (kind == Kind.DIGAMMA && stack.getItem() instanceof com.hbm.port.item.rbmkpellet.RbmkPelletItem pellet) {
            return pellet.type().digamma;
        }
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (key == null) return 0F;
        String id = HbmPort.MOD_ID.equals(key.getNamespace()) ? key.getPath() : key.toString();
        java.util.Map<Kind, Float> entry = TABLE.get(id);
        return entry == null ? 0F : entry.getOrDefault(kind, 0F);
    }

    /** Exposure from this stack before protection and recovery; integer rounding matches the original. */
    public static int dustExposurePerTick(ItemStack stack, Kind kind) {
        if (stack.isEmpty()) return 0;
        float strength = level(stack, kind);
        return switch (kind) {
            case COAL -> (int) Math.min(strength * stack.getCount(), 10F);
            case ASBESTOS -> (int) Math.min(strength, 10F);
            default -> 0;
        };
    }

    /** {@code HazardTypeAsbestos/Coal/Blinding/Digamma/Explosive/Hydroactive.onUpdate} for one stack; may shrink it. */
    static void applyExtras(Player player, ItemStack stack) {
        float level = level(stack, Kind.ASBESTOS);
        if (level > 0F && !HbmConfig.disableAsbestos()) {
            if (!GasProtection.hasProtection(player, HazardClass.PARTICLE_FINE)) GasExposure.incrementAsbestos(player, dustExposurePerTick(stack, Kind.ASBESTOS));
            else GasProtection.damageGasMaskFilter(player, (int) level);
        }
        level = level(stack, Kind.COAL);
        if (level > 0F && !HbmConfig.disableCoal()) {
            if (!GasProtection.hasProtection(player, HazardClass.PARTICLE_COARSE)) {
                GasExposure.incrementBlackLung(player, dustExposurePerTick(stack, Kind.COAL));
            } else if (player.getRandom().nextInt(Math.max(65 - stack.getCount(), 1)) == 0) {
                GasProtection.damageGasMaskFilter(player, (int) level);
            }
        }
        level = level(stack, Kind.BLINDING);
        if (level > 0F && !HbmConfig.disableBlinding() && !GasProtection.hasProtection(player, HazardClass.LIGHT)) {
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, (int) Math.ceil(level), 0));
        }
        level = level(stack, Kind.DIGAMMA);
        if (level > 0F) Digamma.applyData(player, level / 20F);
        level = level(stack, Kind.EXPLOSIVE);
        if (level > 0F && !HbmConfig.disableExplosive() && player.isOnFire()) blowUp(player, stack, level);
        level = level(stack, Kind.HYDROACTIVE);
        if (level > 0F && !HbmConfig.disableHydroactive() && player.isInWaterRainOrBubble()) blowUp(player, stack, level);
    }

    private static void blowUp(Player player, ItemStack stack, float power) {
        if (stack.isEmpty()) return;
        stack.setCount(0);
        player.level().explode(null, player.getX(), player.getEyeY(), player.getZ(), power, Level.ExplosionInteraction.TNT);
    }

    /** {@code BobMathUtil.squirt}. */
    public static double squirt(double x) {
        return Math.sqrt(x + 1D / ((x + 2D) * (x + 2D))) - 1D / (x + 2D);
    }

    public static boolean hasReacher(Player player) {
        return player.getInventory().contains(new ItemStack(LeftoversRegistration.REACHER.get()));
    }

    /** Radiation a stack deals to a holder this tick. */
    public static float radiationPerTick(ItemStack stack, boolean reacher) {
        float level = HazardRegistry.getRadiation(stack) * stack.getCount();
        if (level <= 0F) return 0F;
        float rad = level / 20F;
        if (reacher) rad = HbmConfig.enable528() ? rad / 49F : (float) squirt(rad);
        return rad;
    }

    /** {@code HazardSystem.updatePlayerInventory} for one player. */
    public static void applyInventory(Player player) {
        boolean reacher = hasReacher(player);
        float rad = 0F;
        int fire = 0;
        for (List<ItemStack> list : List.of(player.getInventory().items, player.getInventory().armor,
                player.getInventory().offhand)) {
            for (ItemStack stack : list) {
                if (stack.isEmpty()) continue;
                applyExtras(player, stack);
                if (stack.isEmpty()) continue;
                rad += radiationPerTick(stack, reacher);
                fire = Math.max(fire, (int) Math.ceil(hot(stack)));
            }
        }
        if (rad > 0F) RadiationContamination.contaminate(player, RadiationContamination.ContaminationType.CREATIVE, rad);
        boolean fireproofed = reacher && !HbmConfig.enable528();
        if (fire > 0 && !fireproofed && !player.isInWaterRainOrBubble()) player.setSecondsOnFire(fire);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        applyInventory(player);
    }

    /** {@code addHazardInformation}: the green [Radioactive] header with the RAD/s of the stack and its whole stack. */
    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> lines = event.getToolTip();
        float rad = HazardRegistry.getRadiation(stack);
        if (rad >= 1e-5F) {
            lines.add(Component.literal("[").append(Component.translatable("trait.radioactive")).append("]").withStyle(ChatFormatting.GREEN));
            lines.add(Component.literal((Math.floor(rad * 1000) / 1000) + "RAD/s").withStyle(ChatFormatting.YELLOW));
            if (stack.getCount() > 1) {
                lines.add(Component.literal("Stack: " + (Math.floor(rad * 1000 * stack.getCount()) / 1000) + "RAD/s").withStyle(ChatFormatting.YELLOW));
            }
            if (ItemRadiation.get(stack) > 0F) {
                lines.add(Component.translatable("hazard.item.radiation_added", number(ItemRadiation.get(stack)))
                        .withStyle(ChatFormatting.YELLOW));
            }
        }
        addTag(lines, stack, Kind.ASBESTOS, "trait.asbestos", ChatFormatting.WHITE);
        addDustInformation(lines, stack, Kind.ASBESTOS);
        addTag(lines, stack, Kind.BLINDING, "trait.blinding", ChatFormatting.DARK_AQUA);
        addTag(lines, stack, Kind.COAL, "trait.coal", ChatFormatting.DARK_GRAY);
        addDustInformation(lines, stack, Kind.COAL);
        addTag(lines, stack, Kind.EXPLOSIVE, "trait.explosive", ChatFormatting.RED);
        addTag(lines, stack, Kind.HYDROACTIVE, "trait.hydro", ChatFormatting.RED);
        float digamma = level(stack, Kind.DIGAMMA);
        if (digamma > 0F) {
            lines.add(Component.literal("[").append(Component.translatable("trait.digamma")).append("]").withStyle(ChatFormatting.RED));
            lines.add(Component.literal((Math.floor(digamma * 10000F) / 10F) + "mDRX/s").withStyle(ChatFormatting.DARK_RED));
            if (stack.getCount() > 1) {
                lines.add(Component.literal("Stack: " + (Math.floor(digamma * 10000F * stack.getCount()) / 10F) + "mDRX/s").withStyle(ChatFormatting.DARK_RED));
            }
        }
        if (hot(stack) > 0F) {
            lines.add(Component.literal("[").append(Component.translatable("trait.hot")).append("]").withStyle(ChatFormatting.GOLD));
        }
    }

    private static void addTag(List<Component> lines, ItemStack stack, Kind kind, String key, ChatFormatting color) {
        if (level(stack, kind) > 0F) lines.add(Component.literal("[").append(Component.translatable(key)).append("]").withStyle(color));
    }

    private static void addDustInformation(List<Component> lines, ItemStack stack, Kind kind) {
        if (level(stack, kind) <= 0F) return;
        boolean coal = kind == Kind.COAL;
        if (coal ? HbmConfig.disableCoal() : HbmConfig.disableAsbestos()) {
            lines.add(Component.translatable("hazard.item.disabled").withStyle(ChatFormatting.GRAY));
            return;
        }
        lines.add(Component.translatable(coal ? "hazard.item.coal_rate" : "hazard.item.asbestos_rate",
                dustExposurePerTick(stack, kind) * 20).withStyle(ChatFormatting.YELLOW));
        lines.add(Component.translatable("hazard.item.exposure_basis").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(coal ? "hazard.item.coal_protection" : "hazard.item.asbestos_protection")
                .withStyle(ChatFormatting.GRAY));
    }

    private static String number(float value) {
        return java.math.BigDecimal.valueOf((double) value).setScale(3, java.math.RoundingMode.DOWN)
                .stripTrailingZeros().toPlainString();
    }
}
