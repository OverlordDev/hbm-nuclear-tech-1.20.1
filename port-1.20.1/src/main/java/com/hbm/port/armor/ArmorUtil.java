package com.hbm.port.armor;

import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import com.hbm.port.material.armor.HbmArmorItem;
import com.hbm.port.material.armor.mask.GasMask;
import com.hbm.port.material.armor.mask.GasMaskFilters;
import com.hbm.port.material.armor.mask.MaskProtection;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of the slice of {@code com.hbm.util.ArmorUtil} that the port's systems call: set checks
 * (hazmat, asbestos, digamma, faraday), suit/filter damage with the helmet-mod recursion, and the
 * Tesla coil's crab reaction. Items are resolved by registry id, so sets the port does not have
 * yet simply never match, exactly like the fail-closed lookups already in the port.
 */
public final class ArmorUtil {
    /** {@code ArmorUtil.metals}: description fragments that count as Faraday armor. */
    public static final String[] METALS = {
            "chainmail", "iron", "silver", "gold", "platinum", "tin", "lead", "liquidator",
            "schrabidium", "euphemium", "steel", "cmb", "titanium", "alloy", "copper", "bronze",
            "electrum", "t45", "t51", "bj", "starmetal", "hazmat", "rubber", "hev", "ajr",
            "rpa", "spacesuit"};

    private ArmorUtil() { }

    /** What a Tesla coil does to a crab, by entity type id (original {@code TileEntityTesla}). */
    public enum CrabAction {
        NONE(0F, 0D), TAINT(15F, 1.25D), TESLA(10F, 1D), CYBER(0F, 0D);

        private final float heal;
        private final double targetOffsetY;

        CrabAction(float heal, double targetOffsetY) {
            this.heal = heal;
            this.targetOffsetY = targetOffsetY;
        }

        public float heal() {
            return heal;
        }

        /** Y offset of the beam target from the crab position (cyber uses the body center). */
        public double targetOffsetY() {
            return targetOffsetY;
        }
    }

    public static CrabAction crabAction(LivingEntity entity) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (id == null) return CrabAction.NONE;
        return switch (id.toString()) {
            case "hbm:entity_taint_crab" -> CrabAction.TAINT;
            case "hbm:entity_tesla_crab" -> CrabAction.TESLA;
            case "hbm:entity_cyber_crab" -> CrabAction.CYBER;
            default -> CrabAction.NONE;
        };
    }

    public static boolean checkArmor(LivingEntity entity, Item... armor) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < 4; i++) {
            if (!entity.getItemBySlot(slots[i]).is(armor[i])) return false;
        }
        return true;
    }

    public static boolean checkArmorPiece(LivingEntity entity, @Nullable Item armor, EquipmentSlot slot) {
        return armor != null && entity.getItemBySlot(slot).is(armor);
    }

    public static boolean checkArmorNull(LivingEntity entity, EquipmentSlot slot) {
        return entity.getItemBySlot(slot).isEmpty();
    }

    /** {@code ArmorUtil.checkArmor} with registry ids; missing items never match. */
    public static boolean checkArmorById(LivingEntity entity, String helmet, String plate,
            String legs, String boots) {
        Item[] items = {item(helmet), item(plate), item(legs), item(boots)};
        for (Item piece : items) if (piece == null) return false;
        return checkArmor(entity, items);
    }

    /** {@code ArmorUtil.damageSuit}: damages the piece in a slot, clearing it once destroyed. */
    public static void damageSuit(LivingEntity entity, EquipmentSlot slot, int amount) {
        ItemStack stack = entity.getItemBySlot(slot);
        if (stack.isEmpty()) return;
        stack.hurtAndBreak(amount, entity, living -> living.setItemSlot(slot, ItemStack.EMPTY));
    }

    /** {@code ArmorUtil.checkForHazmat} (deprecated in the original, kept for callers). */
    public static boolean checkForHazmat(LivingEntity entity) {
        return checkArmorById(entity, "hazmat_helmet", "hazmat_plate", "hazmat_legs", "hazmat_boots")
                || checkArmorById(entity, "hazmat_helmet_red", "hazmat_plate_red", "hazmat_legs_red", "hazmat_boots_red")
                || checkArmorById(entity, "hazmat_helmet_grey", "hazmat_plate_grey", "hazmat_legs_grey", "hazmat_boots_grey")
                || checkArmorById(entity, "schrabidium_helmet", "schrabidium_plate", "schrabidium_legs", "schrabidium_boots")
                || checkForHaz2(entity)
                || hasMutation(entity);
    }

    /** {@code ArmorUtil.checkForHaz2}. */
    public static boolean checkForHaz2(LivingEntity entity) {
        return checkArmorById(entity, "hazmat_paa_helmet", "hazmat_paa_plate", "hazmat_paa_legs", "hazmat_paa_boots")
                || checkArmorById(entity, "liquidator_helmet", "liquidator_plate", "liquidator_legs", "liquidator_boots")
                || checkArmorById(entity, "euphemium_helmet", "euphemium_plate", "euphemium_legs", "euphemium_boots")
                || checkArmorById(entity, "rpa_helmet", "rpa_plate", "rpa_legs", "rpa_boots")
                || checkArmorById(entity, "fau_helmet", "fau_plate", "fau_legs", "fau_boots")
                || checkArmorById(entity, "dns_helmet", "dns_plate", "dns_legs", "dns_boots");
    }

    /** {@code ArmorUtil.checkForAsbestos}: the full asbestos set (FIRE 10/0.9 in the DR table). */
    public static boolean checkForAsbestos(LivingEntity entity) {
        return checkArmorById(entity, "asbestos_helmet", "asbestos_plate", "asbestos_legs", "asbestos_boots");
    }

    /** {@code ArmorUtil.checkForDigamma}: full fau or dns suit, or the stability effect. */
    public static boolean checkForDigamma(Player player) {
        if (checkArmorById(player, "fau_helmet", "fau_plate", "fau_legs", "fau_boots")) return true;
        if (checkArmorById(player, "dns_helmet", "dns_plate", "dns_legs", "dns_boots")) return true;
        MobEffect stability = effect("stability");
        return stability != null && player.hasEffect(stability);
    }

    /**
     * {@code ArmorUtil.checkForDigamma2}: full robes plus stability, no non-iron-cladding mod on
     * any piece, and max health below 3.
     */
    public static boolean checkForDigamma2(Player player) {
        if (!checkArmorById(player, "robes_helmet", "robes_plate", "robes_legs", "robes_boots")) return false;
        MobEffect stability = effect("stability");
        if (stability == null || !player.hasEffect(stability)) return false;
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack armor = player.getItemBySlot(slot);
            if (ArmorModHandler.hasMods(armor)) {
                ItemStack cladding = ArmorModHandler.pryMods(armor)[ArmorModHandler.cladding];
                if (cladding == null || !(cladding.getItem() instanceof IronCladdingItem)) return false;
            }
        }
        return player.getMaxHealth() < 3F;
    }

    /** {@code ArmorUtil.checkForFaraday}: every piece is Faraday armor. */
    public static boolean checkForFaraday(Player player) {
        for (ItemStack stack : player.getArmorSlots()) {
            if (!isFaradayArmor(stack)) return false;
        }
        return true;
    }

    /** {@code ArmorUtil.isFaradayArmor}: metal name match, or positive {@code hfr_cladding}. */
    public static boolean isFaradayArmor(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.hasTag() && stack.getTag().getFloat("hfr_cladding") > 0F) return true;
        String name = stack.getDescriptionId().toLowerCase(Locale.US);
        for (String metal : METALS) if (name.contains(metal)) return true;
        return false;
    }

    /**
     * {@code ArmorUtil.getGasMaskFilterRecursively}: the helmet's own filter, else the filter of
     * its helmet-only attachment mod.
     */
    @Nullable
    public static ItemStack getGasMaskFilterRecursively(ItemStack mask) {
        ItemStack filter = GasMaskFilters.get(mask);
        if (filter != null) return filter;
        ItemStack attachment = helmetAttachment(mask);
        return attachment == null ? null : GasMaskFilters.get(attachment);
    }

    /** The helmet-only mod of a stack when it is a gas mask, else {@code null}. */
    @Nullable
    public static ItemStack helmetAttachment(ItemStack stack) {
        if (!ArmorModHandler.hasMods(stack)) return null;
        ItemStack mod = ArmorModHandler.pryMod(stack, ArmorModHandler.helmet_only);
        return mod != null && mod.getItem() instanceof GasMask ? mod : null;
    }

    /** {@code ArmorUtil.damageGasMaskFilter(entity, damage)} including the attachment recursion. */
    public static void damageGasMaskFilter(LivingEntity entity, int damage) {
        ItemStack helmet = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (helmet.isEmpty()) return;
        if (helmet.getItem() instanceof GasMask mask) {
            mask.damageFilter(helmet, damage);
            return;
        }
        ItemStack attachment = helmetAttachment(helmet);
        if (attachment != null) {
            ((GasMask) attachment.getItem()).damageFilter(attachment, damage);
            ArmorModHandler.applyMod(helmet, attachment);
        }
    }

    /**
     * {@code ArmorUtil.resetFlightTime}: the original reflected the 1.7.10 server handler's
     * {@code floatingTickCount} back to zero for jetpack wearers. 1.20.1's anti-fly check is
     * time-based with no equivalent counter to reset (the same conclusion as
     * {@code PoweredArmorHandler}), so this is a documented no-op kept for call-site parity.
     */
    public static void resetFlightTime(Player player) { }

    /** {@code ArmorUtil.checkForFiend}: jackt chestplate and a held shimmer sledge. */
    public static boolean checkForFiend(Player player) {
        return checkArmorPiece(player, item("jackt"), EquipmentSlot.CHEST)
                && checkForHeld(player, item("shimmer_sledge"));
    }

    /** {@code ArmorUtil.checkForFiend2}: jackt2 chestplate and a held shimmer axe. */
    public static boolean checkForFiend2(Player player) {
        return checkArmorPiece(player, item("jackt2"), EquipmentSlot.CHEST)
                && checkForHeld(player, item("shimmer_axe"));
    }

    /** {@code Library.checkForHeld}; a missing item (shimmer weapons are not ported) never matches. */
    private static boolean checkForHeld(Player player, @Nullable Item item) {
        return item != null && player.getMainHandItem().is(item);
    }

    /** Helmet protection of {@code ArmorRegistry.hasAllProtection} through the mask recursion. */
    public static boolean hasAllProtection(LivingEntity living, HazardClass... hazards) {
        ItemStack helmet = living.getItemBySlot(EquipmentSlot.HEAD);
        if (helmet.isEmpty()) return false;
        Set<HazardClass> protection = EnumSet.noneOf(HazardClass.class);
        protection.addAll(MaskProtection.getProtection(helmet));
        if (helmet.getItem() instanceof HbmArmorItem armor) {
            protection.addAll(armor.getAbilities().hazardClasses());
        }
        return protection.containsAll(Set.of(hazards));
    }

    /**
     * {@code FT_Toxin.ToxinEntry.isProtected} for a lung hazard: a protected wearer spends one
     * filter point instead of taking the toxin damage (used by the bomb-multi chlorine scan).
     */
    public static boolean isProtectedFromToxin(LivingEntity living, HazardClass hazard) {
        if (hasAllProtection(living, hazard)) {
            damageGasMaskFilter(living, 1);
            return true;
        }
        return false;
    }

    private static Item item(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", id));
        return item == null || item == Items.AIR ? null : item;
    }

    private static MobEffect effect(String id) {
        return BuiltInRegistries.MOB_EFFECT.get(new ResourceLocation("hbm", id));
    }

    private static boolean hasMutation(LivingEntity entity) {
        MobEffect mutation = effect("mutation");
        return mutation != null && entity.hasEffect(mutation);
    }
}
